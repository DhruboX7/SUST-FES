import type {
  BotanicalOrgan,
  BotanicalProfile,
  CertaintyLevel,
  ConsensusCluster,
  ConsensusSummary,
  ProviderCandidate,
  ProviderExecutionStatus,
  ProviderId,
  TaxonomicResolution,
} from '../src/types/botanical.ts';
import { fetchWithTimeout, sanitizeHttpUrl } from './security.ts';
import {
  extractCanonicalBinomial,
  fetchFullBotanicalProfile,
  resolveTaxonName,
} from './taxonomyAndEnricher.ts';

export interface UploadedImageInput {
  buffer: Buffer;
  mimeType: 'image/jpeg' | 'image/png' | 'image/webp';
  extension: 'jpg' | 'png' | 'webp';
  originalName: string;
  organ: BotanicalOrgan;
}

export interface RawProviderCandidate {
  provider: ProviderId;
  providerLabel: string;
  rawScientificName: string;
  authorship?: string;
  family?: string;
  genus?: string;
  confidence: number;
  commonNames: string[];
  matchedOrgan?: string;
  similarImages: string[];
  taxonUrl?: string;
}

export interface ProviderRunResult {
  status: ProviderExecutionStatus;
  candidates: RawProviderCandidate[];
}

function mapOrganForPlantNet(organ: BotanicalOrgan): 'leaf' | 'flower' | 'fruit' | 'bark' | 'auto' {
  if (organ === 'leaf' || organ === 'flower' || organ === 'fruit' || organ === 'bark') {
    return organ;
  }
  // Pl@ntNet v2 officially accepts leaf, flower, fruit, bark, auto
  return 'auto';
}

/**
 * Queries Pl@ntNet Identification API v2 (multi-image + organ hints).
 * Docs: https://my.plantnet.org/
 */
export async function identifyWithPlantNet(
  images: UploadedImageInput[],
  apiKey?: string
): Promise<ProviderRunResult> {
  const started = Date.now();
  if (!apiKey || !apiKey.trim()) {
    return {
      status: {
        provider: 'plantnet',
        label: 'Pl@ntNet',
        status: 'unconfigured',
        durationMs: 0,
        message: 'PLANTNET_API_KEY is not configured on the server.',
        candidateCount: 0,
      },
      candidates: [],
    };
  }

  try {
    const form = new FormData();
    const subset = images.slice(0, 5);
    for (let i = 0; i < subset.length; i++) {
      const img = subset[i];
      const blob = new Blob([new Uint8Array(img.buffer)], { type: img.mimeType });
      form.append('images', blob, `plant-${i + 1}.${img.extension}`);
      form.append('organs', mapOrganForPlantNet(img.organ));
    }

    const endpoint = `https://my-api.plantnet.org/v2/identify/all?api-key=${encodeURIComponent(
      apiKey.trim()
    )}&include-related-images=true&lang=en`;

    const res = await fetchWithTimeout(endpoint, { method: 'POST', body: form }, 15_000);
    const durationMs = Date.now() - started;

    if (res.status === 404) {
      return {
        status: {
          provider: 'plantnet',
          label: 'Pl@ntNet',
          status: 'success',
          durationMs,
          message: 'No matching plant species identified in Pl@ntNet visual index.',
          candidateCount: 0,
        },
        candidates: [],
      };
    }

    if (!res.ok) {
      return {
        status: {
          provider: 'plantnet',
          label: 'Pl@ntNet',
          status: 'error',
          durationMs,
          message: `Pl@ntNet returned HTTP ${res.status}.`,
          candidateCount: 0,
        },
        candidates: [],
      };
    }

    const payload = (await res.json()) as {
      results?: Array<{
        score?: number;
        species?: {
          scientificNameWithoutAuthor?: string;
          scientificNameAuthorship?: string;
          scientificName?: string;
          genus?: { scientificNameWithoutAuthor?: string };
          family?: { scientificNameWithoutAuthor?: string };
          commonNames?: string[];
        };
        images?: Array<{ url?: { m?: string; s?: string } }>;
        gbif?: { id?: string };
      }>;
    };

    const candidates: RawProviderCandidate[] = (payload.results || [])
      .slice(0, 5)
      .filter((r) => Boolean(r.species?.scientificNameWithoutAuthor || r.species?.scientificName))
      .map((r) => {
        const sci =
          r.species?.scientificNameWithoutAuthor ||
          extractCanonicalBinomial(r.species?.scientificName || '');
        const imgs = (r.images || [])
          .map((im) => sanitizeHttpUrl(im.url?.m || im.url?.s || null))
          .filter((u): u is string => Boolean(u))
          .slice(0, 3);
        return {
          provider: 'plantnet',
          providerLabel: 'Pl@ntNet',
          rawScientificName: sci,
          authorship: r.species?.scientificNameAuthorship,
          family: r.species?.family?.scientificNameWithoutAuthor,
          genus: r.species?.genus?.scientificNameWithoutAuthor,
          confidence: Math.max(0, Math.min(1, Number(r.score || 0))),
          commonNames: (r.species?.commonNames || []).slice(0, 5),
          similarImages: imgs,
          taxonUrl: r.gbif?.id
            ? `https://www.gbif.org/species/${encodeURIComponent(r.gbif.id)}`
            : undefined,
        };
      });

    return {
      status: {
        provider: 'plantnet',
        label: 'Pl@ntNet',
        status: 'success',
        durationMs,
        candidateCount: candidates.length,
      },
      candidates,
    };
  } catch (err) {
    return {
      status: {
        provider: 'plantnet',
        label: 'Pl@ntNet',
        status: 'error',
        durationMs: Date.now() - started,
        message: err instanceof Error ? err.message : 'Pl@ntNet request failed.',
        candidateCount: 0,
      },
      candidates: [],
    };
  }
}

/**
 * Queries Plant.id v3 Identification API (multi-image support).
 * Docs: https://plant.id/
 */
export async function identifyWithPlantId(
  images: UploadedImageInput[],
  apiKey?: string
): Promise<ProviderRunResult> {
  const started = Date.now();
  if (!apiKey || !apiKey.trim()) {
    return {
      status: {
        provider: 'plantid',
        label: 'Plant.id',
        status: 'unconfigured',
        durationMs: 0,
        message: 'PLANT_ID_API_KEY is not configured on the server.',
        candidateCount: 0,
      },
      candidates: [],
    };
  }

  try {
    const encodedImages = images
      .slice(0, 5)
      .map((img) => `data:${img.mimeType};base64,${img.buffer.toString('base64')}`);

    const endpoint = 'https://plant.id/api/v3/identification?details=common_names,url';
    const res = await fetchWithTimeout(
      endpoint,
      {
        method: 'POST',
        headers: {
          'Api-Key': apiKey.trim(),
          'Content-Type': 'application/json',
          Accept: 'application/json',
        },
        body: JSON.stringify({
          images: encodedImages,
          classification_level: 'species',
          similar_images: true,
        }),
      },
      15_000
    );

    const durationMs = Date.now() - started;

    if (!res.ok) {
      return {
        status: {
          provider: 'plantid',
          label: 'Plant.id',
          status: 'error',
          durationMs,
          message: `Plant.id returned HTTP ${res.status}.`,
          candidateCount: 0,
        },
        candidates: [],
      };
    }

    const payload = (await res.json()) as {
      result?: {
        is_plant?: { probability?: number; binary?: boolean };
        classification?: {
          suggestions?: Array<{
            name?: string;
            probability?: number;
            similar_images?: Array<{ url?: string; url_small?: string }>;
            details?: {
              common_names?: string[];
              url?: string;
            };
          }>;
        };
      };
    };

    const isPlantProb =
      typeof payload.result?.is_plant?.probability === 'number'
        ? payload.result.is_plant.probability
        : null;

    const suggestions = payload.result?.classification?.suggestions || [];
    const candidates: RawProviderCandidate[] = suggestions
      .slice(0, 5)
      .filter((s) => Boolean(s.name))
      .map((s) => {
        const imgs = (s.similar_images || [])
          .map((im) => sanitizeHttpUrl(im.url_small || im.url || null))
          .filter((u): u is string => Boolean(u))
          .slice(0, 3);
        return {
          provider: 'plantid',
          providerLabel: 'Plant.id',
          rawScientificName: extractCanonicalBinomial(s.name || ''),
          confidence: Math.max(0, Math.min(1, Number(s.probability || 0))),
          commonNames: (s.details?.common_names || []).slice(0, 5),
          similarImages: imgs,
          taxonUrl: sanitizeHttpUrl(s.details?.url || null) || undefined,
        };
      });

    return {
      status: {
        provider: 'plantid',
        label: 'Plant.id',
        status: 'success',
        durationMs,
        candidateCount: candidates.length,
        isPlantProbability: isPlantProb,
        message:
          isPlantProb !== null && isPlantProb < 0.25
            ? 'Plant.id flagged a low plant-presence probability for the uploaded image.'
            : undefined,
      },
      candidates,
    };
  } catch (err) {
    return {
      status: {
        provider: 'plantid',
        label: 'Plant.id',
        status: 'error',
        durationMs: Date.now() - started,
        message: err instanceof Error ? err.message : 'Plant.id request failed.',
        candidateCount: 0,
      },
      candidates: [],
    };
  }
}

/**
 * Queries iNaturalist Computer Vision `score_image` endpoint when an authenticated
 * API token is configured. Never misrepresents iNaturalist observation search as photo identification.
 * Docs: https://api.inaturalist.org/v1/docs/#!/Computer_Vision/post_computervision_score_image
 */
export async function identifyWithInaturalistCv(
  primaryImage: UploadedImageInput,
  apiToken?: string
): Promise<ProviderRunResult> {
  const started = Date.now();
  if (!apiToken || !apiToken.trim()) {
    return {
      status: {
        provider: 'inaturalist',
        label: 'iNaturalist Computer Vision',
        status: 'unconfigured',
        durationMs: 0,
        message:
          'INATURALIST_API_TOKEN is not configured; iNaturalist observation search is used only for taxonomic and Bangladesh geographic verification.',
        candidateCount: 0,
      },
      candidates: [],
    };
  }

  try {
    const form = new FormData();
    const blob = new Blob([new Uint8Array(primaryImage.buffer)], { type: primaryImage.mimeType });
    form.append('image', blob, `inat.${primaryImage.extension}`);
    form.append('taxon_id', '47126'); // Plantae
    form.append('place_id', '7154'); // Bangladesh geographic prior

    const res = await fetchWithTimeout(
      'https://api.inaturalist.org/v1/computervision/score_image',
      {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${apiToken.trim()}`,
          Accept: 'application/json',
        },
        body: form,
      },
      15_000
    );

    const durationMs = Date.now() - started;
    if (!res.ok) {
      return {
        status: {
          provider: 'inaturalist',
          label: 'iNaturalist Computer Vision',
          status: 'error',
          durationMs,
          message: `iNaturalist Computer Vision returned HTTP ${res.status}.`,
          candidateCount: 0,
        },
        candidates: [],
      };
    }

    const payload = (await res.json()) as {
      results?: Array<{
        combined_score?: number;
        vision_score?: number;
        taxon?: {
          id?: number;
          name?: string;
          preferred_common_name?: string;
          default_photo?: { medium_url?: string };
        };
      }>;
    };

    const candidates: RawProviderCandidate[] = (payload.results || [])
      .slice(0, 5)
      .filter((r) => Boolean(r.taxon?.name && r.taxon.name.includes(' ')))
      .map((r) => {
        const rawScore = Number(r.combined_score ?? r.vision_score ?? 0);
        const normalized = rawScore > 1 ? rawScore / 100 : rawScore;
        const imgUrl = sanitizeHttpUrl(r.taxon?.default_photo?.medium_url || null);
        return {
          provider: 'inaturalist',
          providerLabel: 'iNaturalist Computer Vision',
          rawScientificName: extractCanonicalBinomial(r.taxon?.name || ''),
          confidence: Math.max(0, Math.min(1, normalized)),
          commonNames: r.taxon?.preferred_common_name ? [r.taxon.preferred_common_name] : [],
          similarImages: imgUrl ? [imgUrl] : [],
          taxonUrl: r.taxon?.id
            ? `https://www.inaturalist.org/taxa/${r.taxon.id}`
            : undefined,
        };
      });

    return {
      status: {
        provider: 'inaturalist',
        label: 'iNaturalist Computer Vision',
        status: 'success',
        durationMs,
        candidateCount: candidates.length,
      },
      candidates,
    };
  } catch (err) {
    return {
      status: {
        provider: 'inaturalist',
        label: 'iNaturalist Computer Vision',
        status: 'error',
        durationMs: Date.now() - started,
        message: err instanceof Error ? err.message : 'iNaturalist CV request failed.',
        candidateCount: 0,
      },
      candidates: [],
    };
  }
}

export interface ConsensusDeps {
  resolveFn?: (name: string) => Promise<TaxonomicResolution>;
  enrichFn?: (name: string) => Promise<BotanicalProfile>;
}

/**
 * Resolves synonyms across providers, clusters identical accepted taxa,
 * evaluates multi-source scientific certainty without averaging incompatible scores,
 * and returns enriched botanical profiles for top matches.
 */
export async function buildIdentificationConsensus(
  rawCandidates: RawProviderCandidate[],
  providerStatuses: ProviderExecutionStatus[],
  deps: ConsensusDeps = {}
): Promise<{
  consensus: ConsensusSummary;
  rankedClusters: ConsensusCluster[];
  primaryProfile: BotanicalProfile | null;
  alternateProfiles: BotanicalProfile[];
}> {
  const resolveFn = deps.resolveFn || resolveTaxonName;
  const enrichFn = deps.enrichFn || fetchFullBotanicalProfile;

  const activeSuccessProviders = providerStatuses.filter((p) => p.status === 'success');
  const unconfiguredCount = providerStatuses.filter((p) => p.status === 'unconfigured').length;
  const errorCount = providerStatuses.filter((p) => p.status === 'error').length;

  const lowPlantProbStatus = providerStatuses.find(
    (p) => typeof p.isPlantProbability === 'number' && p.isPlantProbability < 0.25
  );

  // Deduplicate raw names for fast synonym resolution
  const uniqueRawNames = Array.from(
    new Set(rawCandidates.map((c) => c.rawScientificName.trim()).filter(Boolean))
  );

  const resolutionMap = new Map<string, TaxonomicResolution>();
  await Promise.all(
    uniqueRawNames.map(async (rawName) => {
      const res = await resolveFn(rawName);
      resolutionMap.set(rawName, res);
    })
  );

  const resolvedCandidates: ProviderCandidate[] = rawCandidates.map((raw) => {
    const res = resolutionMap.get(raw.rawScientificName.trim());
    const canonicalName = res?.canonicalName || extractCanonicalBinomial(raw.rawScientificName);
    const acceptedScientificName = res?.acceptedScientificName || canonicalName;
    return {
      ...raw,
      canonicalName,
      acceptedScientificName,
      authorship: raw.authorship || res?.authorship || undefined,
      family: raw.family || res?.family || undefined,
      genus: raw.genus || res?.genus || undefined,
      confidencePercent: Math.round(raw.confidence * 1000) / 10,
      isSynonymResolved: Boolean(
        res?.isSynonymResolved ||
          canonicalName.toLowerCase() !== extractCanonicalBinomial(raw.rawScientificName).toLowerCase()
      ),
    };
  });

  // Group into accepted species clusters
  const clusterMap = new Map<string, ConsensusCluster>();
  let synonymClustersMerged = 0;

  for (const cand of resolvedCandidates) {
    const key = cand.canonicalName.toLowerCase();
    const existing = clusterMap.get(key);
    if (!existing) {
      clusterMap.set(key, {
        canonicalName: cand.canonicalName,
        acceptedScientificName: cand.acceptedScientificName,
        authorship: cand.authorship,
        family: cand.family,
        genus: cand.genus,
        providers: [cand.provider],
        rawNamesMatched: [cand.rawScientificName],
        synonymMerged: cand.isSynonymResolved,
        providerScores: [
          {
            provider: cand.provider,
            providerLabel: cand.providerLabel,
            confidence: cand.confidence,
            confidencePercent: cand.confidencePercent,
            rawScientificName: cand.rawScientificName,
          },
        ],
        maxConfidence: cand.confidence,
        commonNames: [...cand.commonNames],
        similarImages: [...cand.similarImages],
      });
    } else {
      if (!existing.providers.includes(cand.provider)) {
        existing.providers.push(cand.provider);
      }
      if (
        !existing.rawNamesMatched.some(
          (n) => n.toLowerCase() === cand.rawScientificName.toLowerCase()
        )
      ) {
        existing.rawNamesMatched.push(cand.rawScientificName);
        existing.synonymMerged = true;
      }
      if (cand.isSynonymResolved) {
        existing.synonymMerged = true;
      }
      const prevScoreForProvider = existing.providerScores.find(
        (s) => s.provider === cand.provider
      );
      if (!prevScoreForProvider) {
        existing.providerScores.push({
          provider: cand.provider,
          providerLabel: cand.providerLabel,
          confidence: cand.confidence,
          confidencePercent: cand.confidencePercent,
          rawScientificName: cand.rawScientificName,
        });
      } else if (cand.confidence > prevScoreForProvider.confidence) {
        prevScoreForProvider.confidence = cand.confidence;
        prevScoreForProvider.confidencePercent = cand.confidencePercent;
        prevScoreForProvider.rawScientificName = cand.rawScientificName;
      }
      if (cand.confidence > existing.maxConfidence) {
        existing.maxConfidence = cand.confidence;
      }
      for (const cn of cand.commonNames) {
        if (!existing.commonNames.includes(cn)) existing.commonNames.push(cn);
      }
      for (const img of cand.similarImages) {
        if (!existing.similarImages.includes(img) && existing.similarImages.length < 4) {
          existing.similarImages.push(img);
        }
      }
    }
  }

  const rankedClusters = Array.from(clusterMap.values()).sort((a, b) => {
    // Primary sort: count of independent agreeing providers, then strongest individual provider confidence
    if (b.providers.length !== a.providers.length) {
      return b.providers.length - a.providers.length;
    }
    return b.maxConfidence - a.maxConfidence;
  });

  for (const cl of rankedClusters) {
    if (cl.synonymMerged) synonymClustersMerged += 1;
  }

  // Handle zero-candidate / unconfigured case
  if (rankedClusters.length === 0) {
    const reasoning: string[] = [];
    if (unconfiguredCount === providerStatuses.length) {
      reasoning.push(
        'No vision identification provider API keys (PLANTNET_API_KEY, PLANT_ID_API_KEY, or INATURALIST_API_TOKEN) are currently configured on the server.'
      );
    } else if (errorCount > 0 && activeSuccessProviders.length === 0) {
      reasoning.push(
        'Configured identification providers encountered upstream errors or timeouts and returned no matches.'
      );
    } else {
      reasoning.push(
        'Identification providers could not match the uploaded photograph(s) to any known plant taxon.'
      );
    }

    if (lowPlantProbStatus) {
      reasoning.push(
        `Plant.id reported very low botanical content likelihood (${Math.round(
          (lowPlantProbStatus.isPlantProbability || 0) * 100
        )}%).`
      );
    }

    return {
      consensus: {
        certaintyLevel: 'insufficient_evidence',
        certaintyLabel: 'Insufficient Evidence',
        reasoning,
        aiConfidenceSummary: 'No actionable species score returned.',
        providerAgreement: {
          agreedProviders: 0,
          activeProviders: activeSuccessProviders.length,
          detail:
            activeSuccessProviders.length === 0
              ? '0 active identification providers responded.'
              : `0 species candidates matched across ${activeSuccessProviders.length} active provider(s).`,
        },
        taxonomicVerification: {
          verifiedByGbif: false,
          verifiedByWfo: false,
          synonymClustersMerged: 0,
          detail: 'No candidate taxon available for verification.',
        },
        geographicCorroboration: {
          documentedInBangladesh: null,
          evidenceSummary: 'Not evaluated because no taxon matched.',
        },
        imageQualityAdvisory:
          unconfiguredCount === providerStatuses.length
            ? null
            : 'Please upload clearer, well-lit close-up photographs showing leaf arrangement, margin, venation, bark texture, or reproductive parts (flowers/fruits).',
      },
      rankedClusters: [],
      primaryProfile: null,
      alternateProfiles: [],
    };
  }

  // Enrich top 3 clusters in parallel with full botanical & Bangladesh verification
  const topClusters = rankedClusters.slice(0, 3);
  const enrichedProfiles = await Promise.all(
    topClusters.map((cluster) => enrichFn(cluster.canonicalName))
  );

  const primaryCluster = topClusters[0];
  const primaryProfile = enrichedProfiles[0] || null;
  const alternateProfiles = enrichedProfiles.slice(1);
  const primaryTax = resolutionMap.get(primaryCluster.rawNamesMatched[0] || primaryCluster.canonicalName);

  const agreedProviders = primaryCluster.providers.length;
  const activeProviders = activeSuccessProviders.length;
  const topProviderConf = primaryCluster.maxConfidence;
  const verifiedByGbif = Boolean(primaryProfile?.taxonomy.gbifKey || primaryTax?.gbifKey);
  const verifiedByWfo = Boolean(primaryProfile?.taxonomy.wfoId || primaryTax?.wfoId);
  const verifiedTaxonomy = verifiedByGbif || verifiedByWfo;

  const bdGbif = primaryProfile?.ecology.bangladeshOccurrence.presentInGbif;
  const bdInat = primaryProfile?.ecology.bangladeshOccurrence.presentInInat;
  const documentedInBangladesh =
    bdGbif === true || bdInat === true
      ? true
      : bdGbif === false && bdInat === false
      ? false
      : null;

  // Determine overall scientific certainty transparently without averaging incompatible scores
  let certaintyLevel: CertaintyLevel;
  let certaintyLabel: string;
  const reasoning: string[] = [];

  if (lowPlantProbStatus) {
    certaintyLevel = 'insufficient_evidence';
    certaintyLabel = 'Insufficient Evidence (Non-Plant or Unclear Image)';
    reasoning.push(
      `Plant.id flagged low probability (${Math.round(
        (lowPlantProbStatus.isPlantProbability || 0) * 100
      )}%) that the image contains identifiable plant structures.`
    );
  } else if (topProviderConf < 0.15) {
    certaintyLevel = 'insufficient_evidence';
    certaintyLabel = 'Insufficient Evidence';
    reasoning.push(
      `Strongest AI prediction score (${Math.round(topProviderConf * 100)}%) is below minimum diagnostic threshold.`
    );
  } else if (agreedProviders >= 2 && topProviderConf >= 0.45 && verifiedTaxonomy) {
    certaintyLevel = 'high';
    certaintyLabel = 'High Scientific Certainty';
    reasoning.push(
      `${agreedProviders} independent visual recognition providers converged on ${primaryCluster.canonicalName} (up to ${Math.round(
        topProviderConf * 100
      )}% native provider score).`
    );
  } else if (
    (agreedProviders >= 2 && topProviderConf >= 0.25) ||
    (agreedProviders === 1 && topProviderConf >= 0.6 && verifiedTaxonomy)
  ) {
    certaintyLevel = 'moderate';
    certaintyLabel = 'Moderate Confidence (Requires Verification)';
    if (agreedProviders === 1) {
      reasoning.push(
        `Single active provider (${primaryCluster.providerScores[0]?.providerLabel}) reported ${Math.round(
          topProviderConf * 100
        )}% visual confidence; independent multi-provider corroboration is unavailable or disagreed.`
      );
    } else {
      reasoning.push(
        `${agreedProviders} providers matched ${primaryCluster.canonicalName} with moderate visual confidence (top ${Math.round(
          topProviderConf * 100
        )}%).`
      );
    }
  } else {
    certaintyLevel = 'low';
    certaintyLabel = 'Low Confidence (Diagnostic Review Needed)';
    reasoning.push(
      `Visual confidence is low (${Math.round(
        topProviderConf * 100
      )}%) or providers proposed divergent taxa.`
    );
  }

  if (primaryCluster.synonymMerged) {
    reasoning.push(
      `Taxonomic synonym resolution merged ${primaryCluster.rawNamesMatched.join(
        ' & '
      )} under accepted taxon ${primaryCluster.acceptedScientificName}.`
    );
  }

  if (verifiedTaxonomy) {
    const dbNames = [verifiedByGbif ? 'GBIF Backbone' : null, verifiedByWfo ? 'World Flora Online' : null]
      .filter(Boolean)
      .join(' & ');
    reasoning.push(`Taxonomy verified against ${dbNames}.`);
  } else {
    reasoning.push('Candidate name could not be corroborated in live GBIF/WFO backbone queries.');
  }

  if (documentedInBangladesh === true) {
    reasoning.push(
      `Geographic corroboration positive: ${primaryProfile?.ecology.bangladeshOccurrence.summary}`
    );
  } else if (documentedInBangladesh === false) {
    reasoning.push(
      'Geographic note: No verified Bangladesh occurrence records returned by GBIF or iNaturalist for this taxon — inspect diagnostic traits carefully if photographed locally.'
    );
  }

  let imageQualityAdvisory: string | null = null;
  if (lowPlantProbStatus || topProviderConf < 0.35 || certaintyLevel === 'low') {
    imageQualityAdvisory =
      'Visual evidence is limited or ambiguous. For stronger botanical determination, upload sharp photographs of multiple organs: upper/lower leaf surface showing venation and margin, leaf attachment on twig, bark texture, and flowers or fruits.';
  }

  const aiConfidenceSummary = primaryCluster.providerScores
    .map((s) => `${s.providerLabel}: ${s.confidencePercent}%`)
    .join(' · ');

  return {
    consensus: {
      certaintyLevel,
      certaintyLabel,
      reasoning,
      aiConfidenceSummary,
      providerAgreement: {
        agreedProviders,
        activeProviders,
        detail:
          agreedProviders >= 2
            ? `${agreedProviders} of ${activeProviders} responding providers converged on the same accepted species.`
            : activeProviders >= 2
            ? `Providers disagreed (${rankedClusters.length} distinct taxa proposed across ${activeProviders} active providers).`
            : `${agreedProviders} of ${activeProviders} active provider(s) matched this taxon.`,
      },
      taxonomicVerification: {
        verifiedByGbif,
        verifiedByWfo,
        synonymClustersMerged,
        detail: verifiedTaxonomy
          ? `Accepted name confirmed${verifiedByGbif ? ' in GBIF' : ''}${
              verifiedByWfo ? (verifiedByGbif ? ' & WFO' : ' in WFO') : ''
            }${synonymClustersMerged > 0 ? ` (${synonymClustersMerged} synonym group merged)` : ''}.`
          : 'Accepted name could not be confirmed against GBIF or WFO.',
      },
      geographicCorroboration: {
        documentedInBangladesh,
        evidenceSummary:
          primaryProfile?.ecology.bangladeshOccurrence.summary ||
          'Bangladesh distribution records unavailable.',
      },
      imageQualityAdvisory,
    },
    rankedClusters,
    primaryProfile,
    alternateProfiles,
  };
}
