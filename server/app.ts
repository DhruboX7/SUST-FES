import express from 'express';
import multer from 'multer';
import type {
  BotanicalOrgan,
  HealthApiResponse,
  IdentifyApiResponse,
} from '../src/types/botanical.ts';
import {
  createRateLimiter,
  MAX_IMAGE_BYTES,
  MAX_IMAGE_FILES,
  validateUploadedImageBuffer,
} from './security.ts';
import {
  buildIdentificationConsensus,
  identifyWithInaturalistCv,
  identifyWithPlantId,
  identifyWithPlantNet,
  type ProviderRunResult,
  type UploadedImageInput,
} from './identifyProviders.ts';

const ALLOWED_ORGANS = new Set<BotanicalOrgan>([
  'auto',
  'leaf',
  'flower',
  'fruit',
  'bark',
  'habit',
  'other',
]);

export interface ApiAppDependencies {
  runPlantNet?: (images: UploadedImageInput[]) => Promise<ProviderRunResult>;
  runPlantId?: (images: UploadedImageInput[]) => Promise<ProviderRunResult>;
  runInaturalistCv?: (primary: UploadedImageInput) => Promise<ProviderRunResult>;
}

function normalizeOrgan(value: unknown): BotanicalOrgan {
  const str = typeof value === 'string' ? value.trim().toLowerCase() : 'auto';
  return ALLOWED_ORGANS.has(str as BotanicalOrgan) ? (str as BotanicalOrgan) : 'auto';
}

export function createApiRouter(deps: ApiAppDependencies = {}) {
  const router = express.Router();

  const allowedOrigins = new Set([
    'https://localhost',
    'http://localhost',
    'http://localhost:3000',
    'capacitor://localhost',
    'https://dhrubox7.github.io',
    ...(process.env.CORS_ORIGIN
      ? process.env.CORS_ORIGIN.split(',').map((o) => o.trim()).filter(Boolean)
      : []),
  ]);
  router.use((req, res, next) => {
    const origin = req.headers.origin;
    if (origin && allowedOrigins.has(origin)) {
      res.setHeader('Access-Control-Allow-Origin', origin);
      res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
      res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
      res.setHeader('Vary', 'Origin');
    }
    if (req.method === 'OPTIONS') {
      res.status(204).end();
      return;
    }
    next();
  });

  const upload = multer({
    storage: multer.memoryStorage(),
    limits: {
      files: MAX_IMAGE_FILES,
      fileSize: MAX_IMAGE_BYTES,
    },
  });

  const identifyLimiter = createRateLimiter({
    windowMs: 60_000,
    maxRequests: 15,
    keyPrefix: 'identify',
  });

  const runPlantNet =
    deps.runPlantNet ||
    ((images: UploadedImageInput[]) =>
      identifyWithPlantNet(images, process.env.PLANTNET_API_KEY));
  const runPlantId =
    deps.runPlantId ||
    ((images: UploadedImageInput[]) =>
      identifyWithPlantId(images, process.env.PLANT_ID_API_KEY));
  const runInatCv =
    deps.runInaturalistCv ||
    ((img: UploadedImageInput) =>
      identifyWithInaturalistCv(img, process.env.INATURALIST_API_TOKEN));

  router.get('/health', (_req, res) => {
    const payload: HealthApiResponse = {
      ok: true,
      providers: {
        plantnet: Boolean(process.env.PLANTNET_API_KEY?.trim()),
        plantid: Boolean(process.env.PLANT_ID_API_KEY?.trim()),
        inaturalistCv: Boolean(process.env.INATURALIST_API_TOKEN?.trim()),
      },
      verificationApis: [
        'GBIF Backbone & Occurrences',
        'World Flora Online (WFO)',
        'iNaturalist Taxa & Bangladesh Observations',
        'Wikidata & Wikipedia Botanical Corpus',
      ],
      externalReferences: [
        'POWO (Royal Botanic Gardens, Kew)',
        'Bangladesh Forest Information System (BFIS)',
        'Bangladesh National Herbarium eFlora',
        'PROSEA (Plant Resources of South-East Asia)',
      ],
    };
    res.json(payload);
  });

  router.post(
    '/identify',
    identifyLimiter,
    (req, res, next) => {
      upload.array('images', MAX_IMAGE_FILES)(req, res, (err: unknown) => {
        if (err) {
          const message =
            err instanceof multer.MulterError
              ? err.code === 'LIMIT_FILE_SIZE'
                ? 'One or more images exceed the 8 MB upload size limit.'
                : err.code === 'LIMIT_FILE_COUNT'
                ? `A maximum of ${MAX_IMAGE_FILES} photographs can be analyzed at once.`
                : err.message
              : 'Failed to process uploaded image form data.';
          res.status(400).json({ ok: false, error: message });
          return;
        }
        next();
      });
    },
    async (req, res) => {
      try {
        const files = (req.files as Express.Multer.File[] | undefined) || [];
        if (files.length === 0) {
          res.status(400).json({
            ok: false,
            error: 'Please upload at least one plant photograph (JPEG, PNG, or WebP).',
          });
          return;
        }

        const rawOrgans = req.body?.organs;
        const organsList: unknown[] = Array.isArray(rawOrgans)
          ? rawOrgans
          : rawOrgans !== undefined
          ? [rawOrgans]
          : [];

        const validatedImages: UploadedImageInput[] = [];
        for (let i = 0; i < files.length; i++) {
          const file = files[i];
          const check = validateUploadedImageBuffer(file.buffer, file.originalname);
          if (!check.valid || !check.detectedMime || !check.extension) {
            res.status(400).json({
              ok: false,
              error: check.error || `Invalid photograph "${file.originalname}".`,
            });
            return;
          }
          validatedImages.push({
            buffer: file.buffer,
            mimeType: check.detectedMime,
            extension: check.extension,
            originalName: file.originalname,
            organ: normalizeOrgan(organsList[i]),
          });
        }

        const [plantNetRes, plantIdRes, inatRes] = await Promise.all([
          runPlantNet(validatedImages),
          runPlantId(validatedImages),
          runInatCv(validatedImages[0]),
        ]);

        const providerStatuses = [
          plantNetRes.status,
          plantIdRes.status,
          inatRes.status,
        ];
        const rawCandidates = [
          ...plantNetRes.candidates,
          ...plantIdRes.candidates,
          ...inatRes.candidates,
        ];

        const { consensus, rankedClusters, primaryProfile, alternateProfiles } =
          await buildIdentificationConsensus(rawCandidates, providerStatuses);

        const responsePayload: IdentifyApiResponse = {
          ok: true,
          uploadedImagesCount: validatedImages.length,
          organsSubmitted: validatedImages.map((v) => v.organ),
          providerStatuses,
          consensus,
          rankedClusters,
          primaryProfile,
          alternateProfiles,
          timestamp: new Date().toISOString(),
        };

        res.json(responsePayload);
      } catch (err) {
        res.status(500).json({
          ok: false,
          error:
            err instanceof Error
              ? err.message
              : 'Unexpected error while analyzing plant photographs.',
        });
      }
    }
  );

  return router;
}

export function createApiApp(deps: ApiAppDependencies = {}) {
  const app = express();
  app.disable('x-powered-by');
  app.use((_req, res, next) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
    next();
  });
  app.use('/api', createApiRouter(deps));
  return app;
}
