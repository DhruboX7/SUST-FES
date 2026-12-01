import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import {
  validateUploadedImageBuffer,
  sanitizeHttpUrl,
} from '../server/security.ts';
import {
  extractCanonicalBinomial,
  parseWfoPlacementForAccepted,
  extractMorphologyAndEcologyFromText,
} from '../server/taxonomyAndEnricher.ts';
import { buildIdentificationConsensus } from '../server/identifyProviders.ts';
import { createApiApp } from '../server/app.ts';
import type { BotanicalProfile, TaxonomicResolution } from '../src/types/botanical.ts';

function makeStubProfile(canonicalName: string, override?: Partial<BotanicalProfile>): BotanicalProfile {
  return {
    taxonomy: {
      acceptedScientificName: `${canonicalName} Author`,
      canonicalName,
      authorship: 'Author',
      family: 'Meliaceae',
      genus: canonicalName.split(' ')[0],
      species: canonicalName,
      rank: 'SPECIES',
      taxonomicStatus: 'ACCEPTED',
      isSynonymResolved: false,
      resolvedFromName: null,
      synonyms: [],
      gbifKey: 12345,
      wfoId: 'wfo-0000000001',
      inatTaxonId: 99999,
      powoId: null,
      wikidataId: null,
    },
    names: {
      englishNames: ['Toon Tree'],
      banglaNames: ['তুন'],
    },
    morphology: {
      leaf: {
        complexity: 'Compound',
        compoundType: 'Pinnate',
        arrangement: 'Alternate',
        shape: 'Lanceolate',
        margin: 'Entire',
        apexAndBase: 'Acuminate apex',
        venation: 'Pinnate',
        summary: 'Leaves pinnately compound, leaflets alternate and lanceolate.',
      },
      other: {
        bark: 'Greyish-brown fissured bark.',
        flowers: 'Small white fragrant flowers in panicles.',
        fruits: 'Woody capsule.',
        seeds: 'Winged seeds.',
        heightAndHabit: 'Deciduous tree reaching 25 m.',
      },
    },
    ecology: {
      habitat: 'Moist deciduous and hill forests.',
      geographicDistribution: 'Bangladesh; India; Myanmar',
      bangladeshOccurrence: {
        presentInGbif: true,
        gbifOccurrenceCount: 14,
        presentInInat: true,
        inatObservationCount: 5,
        inatEstablishmentMeans: 'native',
        wcvpBangladeshStatus: 'native',
        summary: 'Listed in distribution records (native). 14 GBIF occurrence record(s) in Bangladesh. 5 iNaturalist observation(s) in Bangladesh.',
      },
      nativeOrIntroducedStatus: 'Native (iNaturalist Bangladesh)',
      ecologicalImportance: 'Canopy timber tree supporting forest birds and watershed cover.',
    },
    forestryAndEconomic: {
      timberValue: 'Valued reddish furniture timber.',
      medicinalUses: 'Bark used as astringent in traditional remedies.',
      commercialUses: 'Plywood, cabinetry, and agroforestry timber.',
      environmentalBenefits: 'Reforestation and soil conservation.',
      conservationStatus: {
        iucnCategory: 'LEAST CONCERN',
        iucnCode: 'LC',
        iucnTaxonId: null,
        summary: 'IUCN Red List: LEAST CONCERN (LC)',
      },
    },
    media: {
      primaryImageUrl: null,
      imageAttribution: null,
    },
    sources: [],
    fetchedAt: new Date().toISOString(),
    ...override,
  };
}

function makeFakeJpeg(bytes = 1024): Buffer {
  const buf = Buffer.alloc(bytes, 0x11);
  buf[0] = 0xff;
  buf[1] = 0xd8;
  buf[2] = 0xff;
  buf[3] = 0xe0;
  return buf;
}

function makeFakePng(bytes = 1024): Buffer {
  const buf = Buffer.alloc(bytes, 0x22);
  buf[0] = 0x89;
  buf[1] = 0x50;
  buf[2] = 0x4e;
  buf[3] = 0x47;
  buf[4] = 0x0d;
  buf[5] = 0x0a;
  buf[6] = 0x1a;
  buf[7] = 0x0a;
  return buf;
}

test('validateUploadedImageBuffer validates magic bytes and rejects spoofed/invalid uploads', () => {
  assert.equal(validateUploadedImageBuffer(makeFakeJpeg()).detectedMime, 'image/jpeg');
  assert.equal(validateUploadedImageBuffer(makeFakePng()).detectedMime, 'image/png');

  const webp = Buffer.alloc(1024, 0x00);
  webp.write('RIFF', 0, 'ascii');
  webp.write('WEBP', 8, 'ascii');
  assert.equal(validateUploadedImageBuffer(webp).detectedMime, 'image/webp');

  const spoofedText = Buffer.from('A'.repeat(900), 'utf8');
  assert.equal(validateUploadedImageBuffer(spoofedText, 'leaf.jpg').valid, false);

  const tooSmall = Buffer.from([0xff, 0xd8, 0xff, 0xe0]);
  assert.equal(validateUploadedImageBuffer(tooSmall, 'tiny.jpg').valid, false);
});

test('sanitizeHttpUrl rejects javascript/data URIs and allows https', () => {
  assert.equal(sanitizeHttpUrl('https://powo.science.kew.org/taxon/123'), 'https://powo.science.kew.org/taxon/123');
  assert.equal(sanitizeHttpUrl('javascript:alert(1)'), null);
  assert.equal(sanitizeHttpUrl('data:text/html,hi'), null);
});

test('extractCanonicalBinomial and parseWfoPlacementForAccepted handle synonym notation', () => {
  assert.equal(extractCanonicalBinomial('Cedrela toona Roxb. ex Rottler'), 'Cedrela toona');

  const wfoSyn = parseWfoPlacementForAccepted('Code/Plantae/Sapindales/Meliaceae/Toona/ciliata$Cedrela/toona');
  assert.equal(wfoSyn.isSynonymInWfo, true);
  assert.equal(wfoSyn.acceptedCanonical, 'Toona ciliata');
  assert.equal(wfoSyn.family, 'Meliaceae');

  const wfoAcc = parseWfoPlacementForAccepted('Code/Plantae/Sapindales/Meliaceae/Toona/ciliata');
  assert.equal(wfoAcc.isSynonymInWfo, false);
  assert.equal(wfoAcc.acceptedCanonical, 'Toona ciliata');
});

test('extractMorphologyAndEcologyFromText parses leaf morphology without inventing missing traits', () => {
  const sampleText =
    '== Description ==\nShorea robusta is a deciduous tree up to 35 m tall. The bark is dark brown and longitudinally fissured. Leaves are simple, alternate, ovate-oblong with an entire margin and acuminate apex. Flowers are yellowish-white in panicles.\n== Ecology ==\nGrows in moist deciduous Sal forests across Bangladesh and northern India.';
  const extracted = extractMorphologyAndEcologyFromText(sampleText, {
    description:
      'Shorea robusta is a deciduous tree up to 35 m tall. The bark is dark brown and longitudinally fissured. Leaves are simple, alternate, ovate-oblong with an entire margin and acuminate apex. Flowers are yellowish-white in panicles.',
    ecology: 'Grows in moist deciduous Sal forests across Bangladesh and northern India.',
  });

  assert.equal(extracted.leaf.complexity, 'Simple');
  assert.equal(extracted.leaf.arrangement, 'Alternate');
  assert.equal(extracted.leaf.margin, 'Entire');
  assert.equal(extracted.leaf.apexAndBase, 'Acuminate apex');
  assert.equal(extracted.leaf.venation, null); // Undocumented remains null
  assert.ok(extracted.other.bark?.includes('dark brown'));
  assert.ok(extracted.habitat?.includes('Sal forests'));
});

test('buildIdentificationConsensus merges taxonomic synonyms across independent providers into High Certainty', async () => {
  const fakeResolution = async (name: string): Promise<TaxonomicResolution> => {
    const isSyn = name.toLowerCase().includes('cedrela');
    return {
      inputName: name,
      acceptedScientificName: 'Toona ciliata M.Roem.',
      canonicalName: 'Toona ciliata',
      authorship: 'M.Roem.',
      family: 'Meliaceae',
      genus: 'Toona',
      species: 'Toona ciliata',
      rank: 'SPECIES',
      taxonomicStatus: 'ACCEPTED',
      isSynonymResolved: isSyn,
      synonyms: ['Cedrela toona'],
      gbifKey: 3190512,
      wfoId: 'wfo-0000412405',
      wfoStatus: 'ACCEPTED',
      inatTaxonId: 192312,
      wikidataId: 'Q3274411',
      powoId: null,
    };
  };

  const out = await buildIdentificationConsensus(
    [
      {
        provider: 'plantnet',
        providerLabel: 'Pl@ntNet',
        rawScientificName: 'Cedrela toona',
        confidence: 0.72,
        commonNames: ['Toon'],
        similarImages: [],
      },
      {
        provider: 'plantid',
        providerLabel: 'Plant.id',
        rawScientificName: 'Toona ciliata',
        confidence: 0.81,
        commonNames: ['Red Cedar'],
        similarImages: [],
      },
    ],
    [
      { provider: 'plantnet', label: 'Pl@ntNet', status: 'success', durationMs: 210, candidateCount: 1 },
      { provider: 'plantid', label: 'Plant.id', status: 'success', durationMs: 280, candidateCount: 1, isPlantProbability: 0.99 },
      { provider: 'inaturalist', label: 'iNaturalist Computer Vision', status: 'unconfigured', durationMs: 0, candidateCount: 0 },
    ],
    {
      resolveFn: fakeResolution,
      enrichFn: async (canonical) => makeStubProfile(canonical),
    }
  );

  assert.equal(out.rankedClusters.length, 1);
  assert.equal(out.rankedClusters[0].canonicalName, 'Toona ciliata');
  assert.equal(out.rankedClusters[0].synonymMerged, true);
  assert.equal(out.rankedClusters[0].providers.length, 2);
  assert.equal(out.consensus.certaintyLevel, 'high');
  assert.equal(out.consensus.providerAgreement.agreedProviders, 2);
  assert.equal(out.consensus.taxonomicVerification.synonymClustersMerged, 1);
});

test('buildIdentificationConsensus classifies unclear / non-plant images as insufficient_evidence with guidance', async () => {
  const out = await buildIdentificationConsensus(
    [
      {
        provider: 'plantid',
        providerLabel: 'Plant.id',
        rawScientificName: 'Ficus religiosa',
        confidence: 0.19,
        commonNames: [],
        similarImages: [],
      },
    ],
    [
      { provider: 'plantnet', label: 'Pl@ntNet', status: 'error', durationMs: 120, candidateCount: 0, message: 'Timeout' },
      { provider: 'plantid', label: 'Plant.id', status: 'success', durationMs: 200, candidateCount: 1, isPlantProbability: 0.12 },
    ],
    {
      resolveFn: async (name) => ({
        inputName: name,
        acceptedScientificName: name,
        canonicalName: name,
        authorship: null,
        family: 'Moraceae',
        genus: 'Ficus',
        species: name,
        rank: 'SPECIES',
        taxonomicStatus: 'ACCEPTED',
        isSynonymResolved: false,
        synonyms: [],
        gbifKey: 5361899,
        wfoId: null,
        wfoStatus: null,
        inatTaxonId: null,
        wikidataId: null,
        powoId: null,
      }),
      enrichFn: async (canonical) => makeStubProfile(canonical),
    }
  );

  assert.equal(out.consensus.certaintyLevel, 'insufficient_evidence');
  assert.ok(out.consensus.imageQualityAdvisory && out.consensus.imageQualityAdvisory.length > 20);
});

test('buildIdentificationConsensus handles missing API credentials honestly without mock output', async () => {
  const out = await buildIdentificationConsensus([], [
    { provider: 'plantnet', label: 'Pl@ntNet', status: 'unconfigured', durationMs: 0, candidateCount: 0 },
    { provider: 'plantid', label: 'Plant.id', status: 'unconfigured', durationMs: 0, candidateCount: 0 },
    { provider: 'inaturalist', label: 'iNaturalist Computer Vision', status: 'unconfigured', durationMs: 0, candidateCount: 0 },
  ]);

  assert.equal(out.consensus.certaintyLevel, 'insufficient_evidence');
  assert.equal(out.rankedClusters.length, 0);
  assert.equal(out.primaryProfile, null);
});

test('Express API routes validate uploads, report health, and serve comparison data', async () => {
  const app = createApiApp({
    runPlantNet: async () => ({
      status: { provider: 'plantnet', label: 'Pl@ntNet', status: 'unconfigured', durationMs: 0, candidateCount: 0 },
      candidates: [],
    }),
    runPlantId: async () => ({
      status: { provider: 'plantid', label: 'Plant.id', status: 'unconfigured', durationMs: 0, candidateCount: 0 },
      candidates: [],
    }),
    runInaturalistCv: async () => ({
      status: { provider: 'inaturalist', label: 'iNaturalist Computer Vision', status: 'unconfigured', durationMs: 0, candidateCount: 0 },
      candidates: [],
    }),
    searchSpecies: async (q) => [
      {
        canonicalName: 'Shorea robusta',
        acceptedScientificName: 'Shorea robusta C.F.Gaertn.',
        authorship: 'C.F.Gaertn.',
        family: 'Dipterocarpaceae',
        genus: 'Shorea',
        englishNames: ['Sal Tree'],
        banglaNames: ['শাল', 'গজারি'],
        matchedQueryName: q,
        isSynonymResolved: false,
        gbifKey: 3189649,
        inatTaxonId: 344061,
        thumbnailUrl: null,
        sourceLabel: 'GBIF Backbone',
      },
    ],
    getSpeciesProfile: async (name) => makeStubProfile(name),
  });

  const server = http.createServer(app);
  await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', () => resolve()));
  const addr = server.address() as { port: number };
  const baseUrl = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Health endpoint
    const healthRes = await fetch(`${baseUrl}/api/health`);
    assert.equal(healthRes.status, 200);
    const healthJson = (await healthRes.json()) as { ok: boolean; verificationApis: string[] };
    assert.equal(healthJson.ok, true);
    assert.ok(healthJson.verificationApis.includes('World Flora Online (WFO)'));

    // 2. Spoofed image upload is rejected with HTTP 400
    const badForm = new FormData();
    badForm.append('images', new Blob([Buffer.from('not-an-image-'.repeat(60))], { type: 'image/jpeg' }), 'fake.jpg');
    const badIdentify = await fetch(`${baseUrl}/api/identify`, { method: 'POST', body: badForm });
    assert.equal(badIdentify.status, 400);

    // 3. Valid JPEG upload reaches providers & reports unconfigured status cleanly
    const goodForm = new FormData();
    goodForm.append('images', new Blob([new Uint8Array(makeFakeJpeg())], { type: 'image/jpeg' }), 'leaf.jpg');
    goodForm.append('organs', 'leaf');
    const goodIdentify = await fetch(`${baseUrl}/api/identify`, { method: 'POST', body: goodForm });
    assert.equal(goodIdentify.status, 200);
    const identifyJson = (await goodIdentify.json()) as { ok: boolean; consensus: { certaintyLevel: string } };
    assert.equal(identifyJson.ok, true);
    assert.equal(identifyJson.consensus.certaintyLevel, 'insufficient_evidence');

    // 4. Compare search endpoint works with Bangla query
    const searchRes = await fetch(`${baseUrl}/api/compare/search?q=${encodeURIComponent('শাল')}`);
    assert.equal(searchRes.status, 200);
    const searchJson = (await searchRes.json()) as { ok: boolean; results: Array<{ canonicalName: string }> };
    assert.equal(searchJson.ok, true);
    assert.equal(searchJson.results[0].canonicalName, 'Shorea robusta');

    // 5. Compare species batch endpoint
    const spRes = await fetch(`${baseUrl}/api/compare/species?names=${encodeURIComponent('Shorea robusta,Tectona grandis')}`);
    assert.equal(spRes.status, 200);
    const spJson = (await spRes.json()) as { ok: boolean; profiles: BotanicalProfile[] };
    assert.equal(spJson.ok, true);
    assert.equal(spJson.profiles.length, 2);
  } finally {
    await new Promise<void>((resolve) => server.close(() => resolve()));
  }
});
