export type BotanicalOrgan = 'auto' | 'leaf' | 'flower' | 'fruit' | 'bark' | 'habit' | 'other';

export type ProviderId = 'plantnet' | 'plantid' | 'inaturalist';

export type CertaintyLevel = 'high' | 'moderate' | 'low' | 'insufficient_evidence';

export interface ProviderCandidate {
  provider: ProviderId;
  providerLabel: string;
  rawScientificName: string;
  canonicalName: string;
  acceptedScientificName: string;
  authorship?: string;
  family?: string;
  genus?: string;
  confidence: number; // 0..1 native probability reported by provider
  confidencePercent: number; // 0..100 rounded display value
  isSynonymResolved: boolean;
  commonNames: string[];
  matchedOrgan?: string;
  similarImages: string[];
  taxonUrl?: string;
}

export interface ProviderExecutionStatus {
  provider: ProviderId;
  label: string;
  status: 'success' | 'unconfigured' | 'error' | 'skipped';
  durationMs: number;
  message?: string;
  candidateCount: number;
  isPlantProbability?: number | null;
}

export interface TaxonomicResolution {
  inputName: string;
  acceptedScientificName: string;
  canonicalName: string;
  authorship: string | null;
  family: string | null;
  genus: string | null;
  species: string | null;
  rank: string | null;
  taxonomicStatus: string;
  isSynonymResolved: boolean;
  synonyms: string[];
  gbifKey: number | null;
  wfoId: string | null;
  wfoStatus: string | null;
  inatTaxonId: number | null;
  wikidataId: string | null;
  powoId: string | null;
}

export interface LeafMorphologyProfile {
  complexity: string | null;
  compoundType: string | null;
  arrangement: string | null;
  shape: string | null;
  margin: string | null;
  apexAndBase: string | null;
  venation: string | null;
  summary: string | null;
}

export interface OtherMorphologyProfile {
  bark: string | null;
  flowers: string | null;
  fruits: string | null;
  seeds: string | null;
  heightAndHabit: string | null;
}

export interface BangladeshOccurrenceProfile {
  presentInGbif: boolean | null;
  gbifOccurrenceCount: number | null;
  presentInInat: boolean | null;
  inatObservationCount: number | null;
  inatEstablishmentMeans: string | null;
  wcvpBangladeshStatus: string | null;
  summary: string;
}

export interface ConservationStatusProfile {
  iucnCategory: string | null;
  iucnCode: string | null;
  iucnTaxonId: string | null;
  summary: string;
}

export interface BotanicalSourceEntry {
  id: string;
  name: string;
  kind: 'live_api' | 'external_reference';
  status: 'verified' | 'partial' | 'reference_only' | 'unavailable';
  url: string;
  note: string;
}

export interface BotanicalProfile {
  taxonomy: {
    acceptedScientificName: string;
    canonicalName: string;
    authorship: string | null;
    family: string | null;
    genus: string | null;
    species: string | null;
    rank: string | null;
    taxonomicStatus: string;
    isSynonymResolved: boolean;
    resolvedFromName: string | null;
    synonyms: string[];
    gbifKey: number | null;
    wfoId: string | null;
    inatTaxonId: number | null;
    powoId: string | null;
    wikidataId: string | null;
  };
  names: {
    englishNames: string[];
    banglaNames: string[];
  };
  morphology: {
    leaf: LeafMorphologyProfile;
    other: OtherMorphologyProfile;
  };
  ecology: {
    habitat: string | null;
    geographicDistribution: string | null;
    bangladeshOccurrence: BangladeshOccurrenceProfile;
    nativeOrIntroducedStatus: string | null;
    ecologicalImportance: string | null;
  };
  forestryAndEconomic: {
    timberValue: string | null;
    medicinalUses: string | null;
    commercialUses: string | null;
    environmentalBenefits: string | null;
    conservationStatus: ConservationStatusProfile;
  };
  media: {
    primaryImageUrl: string | null;
    imageAttribution: string | null;
  };
  sources: BotanicalSourceEntry[];
  fetchedAt: string;
}

export interface ConsensusCluster {
  canonicalName: string;
  acceptedScientificName: string;
  authorship?: string;
  family?: string;
  genus?: string;
  providers: ProviderId[];
  rawNamesMatched: string[];
  synonymMerged: boolean;
  providerScores: Array<{
    provider: ProviderId;
    providerLabel: string;
    confidence: number;
    confidencePercent: number;
    rawScientificName: string;
  }>;
  maxConfidence: number;
  commonNames: string[];
  similarImages: string[];
}

export interface ConsensusSummary {
  certaintyLevel: CertaintyLevel;
  certaintyLabel: string;
  reasoning: string[];
  aiConfidenceSummary: string;
  providerAgreement: {
    agreedProviders: number;
    activeProviders: number;
    detail: string;
  };
  taxonomicVerification: {
    verifiedByGbif: boolean;
    verifiedByWfo: boolean;
    synonymClustersMerged: number;
    detail: string;
  };
  geographicCorroboration: {
    documentedInBangladesh: boolean | null;
    evidenceSummary: string;
  };
  imageQualityAdvisory: string | null;
}

export interface IdentifyApiResponse {
  ok: boolean;
  uploadedImagesCount: number;
  organsSubmitted: BotanicalOrgan[];
  providerStatuses: ProviderExecutionStatus[];
  consensus: ConsensusSummary;
  rankedClusters: ConsensusCluster[];
  primaryProfile: BotanicalProfile | null;
  alternateProfiles: BotanicalProfile[];
  timestamp: string;
}

export interface CompareSearchItem {
  canonicalName: string;
  acceptedScientificName: string;
  authorship: string | null;
  family: string | null;
  genus: string | null;
  englishNames: string[];
  banglaNames: string[];
  matchedQueryName: string;
  isSynonymResolved: boolean;
  gbifKey: number | null;
  inatTaxonId: number | null;
  thumbnailUrl: string | null;
  sourceLabel: string;
}

export interface CompareSearchResponse {
  ok: boolean;
  query: string;
  results: CompareSearchItem[];
  timestamp: string;
}

export interface CompareSpeciesResponse {
  ok: boolean;
  queryName: string;
  profile: BotanicalProfile;
}

export interface HealthApiResponse {
  ok: boolean;
  providers: {
    plantnet: boolean;
    plantid: boolean;
    inaturalistCv: boolean;
  };
  verificationApis: string[];
  externalReferences: string[];
}
