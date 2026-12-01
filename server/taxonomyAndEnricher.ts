import type {
  BotanicalProfile,
  BotanicalSourceEntry,
  CompareSearchItem,
  TaxonomicResolution,
} from '../src/types/botanical.ts';
import { fetchWithTimeout, sanitizeHttpUrl } from './security.ts';

const INAT_BANGLADESH_PLACE_ID = 7154;
const CACHE_TTL_MS = 30 * 60 * 1000;
const MAX_CACHE_SIZE = 150;

interface CacheEntry<T> {
  expiresAt: number;
  value: T;
}

const resolutionCache = new Map<string, CacheEntry<TaxonomicResolution>>();
const profileCache = new Map<string, CacheEntry<BotanicalProfile>>();

function setBoundedCache<T>(map: Map<string, CacheEntry<T>>, key: string, value: T) {
  if (map.size >= MAX_CACHE_SIZE) {
    const oldestKey = map.keys().next().value;
    if (oldestKey) map.delete(oldestKey);
  }
  map.set(key, { expiresAt: Date.now() + CACHE_TTL_MS, value });
}

function getBoundedCache<T>(map: Map<string, CacheEntry<T>>, key: string): T | null {
  const entry = map.get(key);
  if (!entry) return null;
  if (Date.now() > entry.expiresAt) {
    map.delete(key);
    return null;
  }
  return entry.value;
}

/**
 * Strips author citations or rank markers down to a clean binomial if needed.
 */
export function extractCanonicalBinomial(raw: string): string {
  const cleaned = raw
    .replace(/\([^)]*\)/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  const tokens = cleaned.split(' ').filter(Boolean);
  if (tokens.length >= 2) {
    const genus = tokens[0].replace(/[^A-Za-z-]/g, '');
    const epithet = tokens[1].replace(/[^A-Za-z-]/g, '').toLowerCase();
    if (genus && epithet && /^[a-z-]+$/.test(epithet)) {
      return `${genus[0].toUpperCase()}${genus.slice(1).toLowerCase()} ${epithet}`;
    }
  }
  return cleaned;
}

/**
 * Parses WFO placement path strings like:
 * "Code/Plantae/.../Meliaceae/Toona/ciliata$Cedrela/toona"
 * When `$` appears, the segment before `$` holds the accepted taxon.
 */
export function parseWfoPlacementForAccepted(placement?: string | null): {
  acceptedCanonical: string | null;
  isSynonymInWfo: boolean;
  family: string | null;
} {
  if (!placement || typeof placement !== 'string') {
    return { acceptedCanonical: null, isSynonymInWfo: false, family: null };
  }
  const hasSynonymMarker = placement.includes('$');
  const acceptedSide = hasSynonymMarker ? placement.split('$')[0] : placement;
  const parts = acceptedSide.split('/').filter(Boolean);

  const family = parts.find((p) => /aceae$/i.test(p)) || null;

  let acceptedCanonical: string | null = null;
  if (parts.length >= 2) {
    const last = parts[parts.length - 1];
    const prev = parts[parts.length - 2];
    const prev2 = parts[parts.length - 3];
    // Often WFO ends in .../Genus/epithet or .../Genus/Genus/epithet
    if (last && prev && /^[a-z-]+$/.test(last) && /^[A-Z][a-z-]+$/.test(prev)) {
      acceptedCanonical = `${prev} ${last}`;
    } else if (last && prev2 && /^[a-z-]+$/.test(last) && /^[A-Z][a-z-]+$/.test(prev2)) {
      acceptedCanonical = `${prev2} ${last}`;
    }
  }

  return { acceptedCanonical, isSynonymInWfo: hasSynonymMarker, family };
}

async function fetchJsonSafe<T>(url: string, timeoutMs = 8000): Promise<T | null> {
  try {
    const res = await fetchWithTimeout(
      url,
      { headers: { Accept: 'application/json' } },
      timeoutMs
    );
    if (!res.ok) return null;
    return (await res.json()) as T;
  } catch {
    return null;
  }
}

interface GbifMatchPayload {
  usageKey?: number;
  acceptedUsageKey?: number;
  scientificName?: string;
  canonicalName?: string;
  rank?: string;
  status?: string;
  kingdom?: string;
  family?: string;
  genus?: string;
  species?: string;
  speciesKey?: number;
  matchType?: string;
}

interface GbifSpeciesDetail {
  key: number;
  scientificName?: string;
  canonicalName?: string;
  authorship?: string;
  taxonomicStatus?: string;
  acceptedKey?: number;
  accepted?: string;
  family?: string;
  genus?: string;
  species?: string;
  rank?: string;
}

interface WfoMatchResponse {
  match?: {
    wfo_id?: string;
    full_name_plain?: string;
    placement?: string;
  } | null;
  candidates?: Array<{
    wfo_id?: string;
    full_name_plain?: string;
    placement?: string;
  }>;
}

/**
 * Resolves any scientific name or botanical synonym against GBIF Backbone Taxonomy
 * and World Flora Online (WFO), merging taxonomic synonyms to a canonical accepted name.
 */
export async function resolveTaxonName(rawInputName: string): Promise<TaxonomicResolution> {
  const trimmed = rawInputName.trim();
  const cacheKey = trimmed.toLowerCase();
  const cached = getBoundedCache(resolutionCache, cacheKey);
  if (cached) return cached;

  const binomialGuess = extractCanonicalBinomial(trimmed);

  const [gbifMatch, wfoData] = await Promise.all([
    fetchJsonSafe<GbifMatchPayload>(
      `https://api.gbif.org/v1/species/match?kingdom=Plantae&name=${encodeURIComponent(binomialGuess)}`
    ),
    fetchJsonSafe<WfoMatchResponse>(
      `https://list.worldfloraonline.org/matching_rest.php?input_string=${encodeURIComponent(binomialGuess)}`
    ),
  ]);

  let gbifKey: number | null = gbifMatch?.speciesKey || gbifMatch?.usageKey || null;
  let canonicalName = gbifMatch?.canonicalName || binomialGuess;
  let acceptedScientificName = gbifMatch?.scientificName || canonicalName;
  let authorship: string | null = null;
  let family = gbifMatch?.family || null;
  let genus = gbifMatch?.genus || canonicalName.split(' ')[0] || null;
  let species = gbifMatch?.species || canonicalName;
  let rank = gbifMatch?.rank || null;
  let taxonomicStatus = gbifMatch?.status || 'UNVERIFIED';
  let isSynonymResolved = false;

  // 1. Follow GBIF synonym -> acceptedUsageKey
  if (
    gbifMatch &&
    (gbifMatch.status === 'SYNONYM' ||
      gbifMatch.status === 'HETEROTYPIC_SYNONYM' ||
      gbifMatch.status === 'HOMOTYPIC_SYNONYM') &&
    gbifMatch.acceptedUsageKey
  ) {
    const acceptedDetail = await fetchJsonSafe<GbifSpeciesDetail>(
      `https://api.gbif.org/v1/species/${gbifMatch.acceptedUsageKey}`
    );
    if (acceptedDetail?.canonicalName) {
      gbifKey = acceptedDetail.key;
      canonicalName = acceptedDetail.canonicalName;
      acceptedScientificName = acceptedDetail.scientificName || canonicalName;
      authorship = acceptedDetail.authorship || null;
      family = acceptedDetail.family || family;
      genus = acceptedDetail.genus || canonicalName.split(' ')[0] || genus;
      species = acceptedDetail.species || canonicalName;
      rank = acceptedDetail.rank || rank;
      taxonomicStatus = acceptedDetail.taxonomicStatus || 'ACCEPTED';
      isSynonymResolved = canonicalName.toLowerCase() !== binomialGuess.toLowerCase();
    }
  } else if (gbifKey) {
    const detail = await fetchJsonSafe<GbifSpeciesDetail>(
      `https://api.gbif.org/v1/species/${gbifKey}`
    );
    if (detail) {
      authorship = detail.authorship || null;
      if (detail.acceptedKey && detail.acceptedKey !== detail.key) {
        const acceptedDetail = await fetchJsonSafe<GbifSpeciesDetail>(
          `https://api.gbif.org/v1/species/${detail.acceptedKey}`
        );
        if (acceptedDetail?.canonicalName) {
          gbifKey = acceptedDetail.key;
          canonicalName = acceptedDetail.canonicalName;
          acceptedScientificName = acceptedDetail.scientificName || canonicalName;
          authorship = acceptedDetail.authorship || authorship;
          family = acceptedDetail.family || family;
          genus = acceptedDetail.genus || genus;
          species = acceptedDetail.species || canonicalName;
          taxonomicStatus = acceptedDetail.taxonomicStatus || 'ACCEPTED';
          isSynonymResolved = true;
        }
      }
    }
  }

  // 2. Check World Flora Online match & synonym placement
  const wfoEntry = wfoData?.match || wfoData?.candidates?.[0] || null;
  let wfoId = wfoEntry?.wfo_id || null;
  const wfoParsed = parseWfoPlacementForAccepted(wfoEntry?.placement);
  let wfoStatus: string | null = wfoEntry
    ? wfoParsed.isSynonymInWfo
      ? 'SYNONYM'
      : 'ACCEPTED'
    : null;

  // If WFO identifies the input as a synonym (e.g. Cedrela toona -> Toona ciliata),
  // reconcile to the accepted WFO species and refresh GBIF key to match.
  if (
    wfoParsed.isSynonymInWfo &&
    wfoParsed.acceptedCanonical &&
    wfoParsed.acceptedCanonical.toLowerCase() !== canonicalName.toLowerCase()
  ) {
    const [reconciledGbif, reconciledWfo] = await Promise.all([
      fetchJsonSafe<GbifMatchPayload>(
        `https://api.gbif.org/v1/species/match?kingdom=Plantae&name=${encodeURIComponent(wfoParsed.acceptedCanonical)}`
      ),
      fetchJsonSafe<WfoMatchResponse>(
        `https://list.worldfloraonline.org/matching_rest.php?input_string=${encodeURIComponent(wfoParsed.acceptedCanonical)}`
      ),
    ]);
    if (reconciledGbif?.canonicalName) {
      gbifKey = reconciledGbif.speciesKey || reconciledGbif.usageKey || gbifKey;
      canonicalName = reconciledGbif.canonicalName;
      acceptedScientificName = reconciledGbif.scientificName || canonicalName;
      family = reconciledGbif.family || wfoParsed.family || family;
      genus = reconciledGbif.genus || canonicalName.split(' ')[0] || genus;
      species = reconciledGbif.species || canonicalName;
      taxonomicStatus = reconciledGbif.status || 'ACCEPTED';
      isSynonymResolved = true;
      if (gbifKey) {
        const detail = await fetchJsonSafe<GbifSpeciesDetail>(
          `https://api.gbif.org/v1/species/${gbifKey}`
        );
        if (detail?.authorship) authorship = detail.authorship;
      }
    } else {
      canonicalName = wfoParsed.acceptedCanonical;
      acceptedScientificName =
        reconciledWfo?.match?.full_name_plain || wfoParsed.acceptedCanonical;
      family = wfoParsed.family || family;
      genus = canonicalName.split(' ')[0] || genus;
      species = canonicalName;
      isSynonymResolved = true;
    }
    if (reconciledWfo?.match?.wfo_id) {
      wfoId = reconciledWfo.match.wfo_id;
      wfoStatus = 'ACCEPTED';
    }
  }

  if (!family && wfoParsed.family) {
    family = wfoParsed.family;
  }

  const result: TaxonomicResolution = {
    inputName: trimmed,
    acceptedScientificName,
    canonicalName,
    authorship,
    family,
    genus,
    species,
    rank,
    taxonomicStatus,
    isSynonymResolved,
    synonyms: [],
    gbifKey,
    wfoId,
    wfoStatus,
    inatTaxonId: null,
    wikidataId: null,
    powoId: null,
  };

  setBoundedCache(resolutionCache, cacheKey, result);
  return result;
}

interface WikiSearchResult {
  query?: {
    search?: Array<{ title: string }>;
  };
}

interface WikiPageQuery {
  query?: {
    pages?: Record<
      string,
      {
        title?: string;
        extract?: string;
        pageprops?: { wikibase_item?: string };
        thumbnail?: { source?: string };
      }
    >;
  };
}

interface WikidataEntityResponse {
  entities?: Record<
    string,
    {
      labels?: Record<string, { value: string }>;
      aliases?: Record<string, Array<{ value: string }>>;
      sitelinks?: Record<string, { title: string }>;
      claims?: Record<
        string,
        Array<{
          mainsnak?: {
            datavalue?: {
              value?: string | { id?: string };
            };
          };
        }>
      >;
    }
  >;
}

function getClaimString(
  claims: Record<string, Array<{ mainsnak?: { datavalue?: { value?: unknown } } }>> | undefined,
  prop: string
): string | null {
  const val = claims?.[prop]?.[0]?.mainsnak?.datavalue?.value;
  return typeof val === 'string' ? val : null;
}

/**
 * Searches external live botanical sources (GBIF, iNaturalist, Wikipedia & Wikidata)
 * supporting scientific names, English common names, and Bangla script names.
 */
export async function searchExternalSpecies(rawQuery: string): Promise<CompareSearchItem[]> {
  const query = rawQuery.trim();
  if (query.length < 2) return [];

  const hasBangla = /[\u0980-\u09FF]/.test(query);

  const [gbifRes, inatRes, enWikiRes, bnWikiRes] = await Promise.all([
    fetchJsonSafe<{
      results?: Array<{
        key?: number;
        nubKey?: number;
        scientificName?: string;
        canonicalName?: string;
        authorship?: string;
        family?: string;
        genus?: string;
        taxonomicStatus?: string;
        vernacularNames?: Array<{ vernacularName?: string; language?: string }>;
      }>;
    }>(
      `https://api.gbif.org/v1/species/search?q=${encodeURIComponent(query)}&highertaxonKey=6&rank=SPECIES&limit=8`
    ),
    fetchJsonSafe<{
      results?: Array<{
        id: number;
        name: string;
        preferred_common_name?: string;
        default_photo?: { medium_url?: string; square_url?: string };
        matched_term?: string;
      }>;
    }>(
      `https://api.inaturalist.org/v1/taxa?q=${encodeURIComponent(query)}&taxon_id=47126&rank=species&per_page=8`
    ),
    fetchJsonSafe<WikiSearchResult>(
      `https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encodeURIComponent(query + ' tree plant')}&format=json&srlimit=4`
    ),
    hasBangla
      ? fetchJsonSafe<WikiSearchResult>(
          `https://bn.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encodeURIComponent(query)}&format=json&srlimit=5`
        )
      : Promise.resolve(null),
  ]);

  const candidateNames = new Map<
    string,
    {
      rawName: string;
      englishNames: Set<string>;
      banglaNames: Set<string>;
      inatTaxonId: number | null;
      thumbnailUrl: string | null;
      sourceLabel: string;
    }
  >();

  const addCandidate = (
    sciName: string,
    info: {
      english?: string[];
      bangla?: string[];
      inatId?: number | null;
      thumb?: string | null;
      source: string;
    }
  ) => {
    const canonical = extractCanonicalBinomial(sciName);
    if (!canonical || !canonical.includes(' ')) return;
    const key = canonical.toLowerCase();
    const existing = candidateNames.get(key) || {
      rawName: canonical,
      englishNames: new Set<string>(),
      banglaNames: new Set<string>(),
      inatTaxonId: null,
      thumbnailUrl: null,
      sourceLabel: info.source,
    };
    info.english?.forEach((n) => n && existing.englishNames.add(n));
    info.bangla?.forEach((n) => n && existing.banglaNames.add(n));
    if (info.inatId && !existing.inatTaxonId) existing.inatTaxonId = info.inatId;
    if (info.thumb && !existing.thumbnailUrl) existing.thumbnailUrl = sanitizeHttpUrl(info.thumb);
    candidateNames.set(key, existing);
  };

  // Resolve Bangla / English Wikipedia hits via Wikidata P225 (taxon name)
  const wikiLookups: Array<Promise<void>> = [];

  if (bnWikiRes?.query?.search?.length) {
    const titles = bnWikiRes.query.search.slice(0, 4).map((s) => s.title).join('|');
    wikiLookups.push(
      (async () => {
        const pageData = await fetchJsonSafe<WikiPageQuery>(
          `https://bn.wikipedia.org/w/api.php?action=query&prop=pageprops|pageimages&piprop=thumbnail&pithumbsize=240&titles=${encodeURIComponent(titles)}&format=json`
        );
        const pages = Object.values(pageData?.query?.pages || {});
        await Promise.all(
          pages.map(async (pg) => {
            const qid = pg.pageprops?.wikibase_item;
            if (!qid) return;
            const wd = await fetchJsonSafe<WikidataEntityResponse>(
              `https://www.wikidata.org/wiki/Special:EntityData/${qid}.json`
            );
            const ent = wd?.entities?.[qid];
            const taxonName = getClaimString(ent?.claims, 'P225');
            if (!taxonName) return;
            const bnNames = [
              ent?.labels?.bn?.value,
              ...(ent?.aliases?.bn || []).map((a) => a.value),
            ].filter((v): v is string => Boolean(v));
            const enNames = [
              ent?.labels?.en?.value,
              ...(ent?.aliases?.en || []).map((a) => a.value),
            ]
              .filter((v): v is string => Boolean(v))
              .filter((v) => v.toLowerCase() !== taxonName.toLowerCase());
            addCandidate(taxonName, {
              english: enNames.slice(0, 3),
              bangla: bnNames.slice(0, 4),
              thumb: pg.thumbnail?.source || null,
              source: 'Bangla Wikipedia / Wikidata',
            });
          })
        );
      })()
    );
  }

  if (enWikiRes?.query?.search?.length) {
    const titles = enWikiRes.query.search.slice(0, 3).map((s) => s.title).join('|');
    wikiLookups.push(
      (async () => {
        const pageData = await fetchJsonSafe<WikiPageQuery>(
          `https://en.wikipedia.org/w/api.php?action=query&prop=pageprops|pageimages&piprop=thumbnail&pithumbsize=240&titles=${encodeURIComponent(titles)}&format=json`
        );
        const pages = Object.values(pageData?.query?.pages || {});
        await Promise.all(
          pages.map(async (pg) => {
            const qid = pg.pageprops?.wikibase_item;
            if (!qid) return;
            const wd = await fetchJsonSafe<WikidataEntityResponse>(
              `https://www.wikidata.org/wiki/Special:EntityData/${qid}.json`
            );
            const ent = wd?.entities?.[qid];
            const taxonName = getClaimString(ent?.claims, 'P225');
            if (!taxonName) return;
            const bnNames = [
              ent?.labels?.bn?.value,
              ...(ent?.aliases?.bn || []).map((a) => a.value),
            ].filter((v): v is string => Boolean(v));
            const enNames = [
              ent?.labels?.en?.value,
              ...(ent?.aliases?.en || []).map((a) => a.value),
            ]
              .filter((v): v is string => Boolean(v))
              .filter((v) => v.toLowerCase() !== taxonName.toLowerCase());
            addCandidate(taxonName, {
              english: enNames.slice(0, 3),
              bangla: bnNames.slice(0, 3),
              thumb: pg.thumbnail?.source || null,
              source: 'Wikipedia / Wikidata',
            });
          })
        );
      })()
    );
  }

  await Promise.all(wikiLookups);

  for (const r of inatRes?.results || []) {
    if (!r.name || !r.name.includes(' ')) continue;
    addCandidate(r.name, {
      english: r.preferred_common_name ? [r.preferred_common_name] : [],
      inatId: r.id,
      thumb: r.default_photo?.square_url || r.default_photo?.medium_url || null,
      source: 'iNaturalist',
    });
  }

  for (const r of gbifRes?.results || []) {
    const sci = r.canonicalName || r.scientificName;
    if (!sci || !sci.includes(' ')) continue;
    const enVern = (r.vernacularNames || [])
      .filter((v) => !v.language || v.language === 'eng')
      .map((v) => v.vernacularName || '')
      .filter(Boolean);
    const bnVern = (r.vernacularNames || [])
      .filter((v) => v.language === 'ben')
      .map((v) => v.vernacularName || '')
      .filter(Boolean);
    addCandidate(sci, {
      english: enVern.slice(0, 3),
      bangla: bnVern.slice(0, 3),
      source: 'GBIF Backbone',
    });
  }

  // Resolve top 8 unique candidates against GBIF/WFO so synonyms collapse cleanly
  const topRaw = Array.from(candidateNames.values()).slice(0, 8);
  const resolvedList = await Promise.all(
    topRaw.map(async (cand) => {
      const tax = await resolveTaxonName(cand.rawName);
      return { cand, tax };
    })
  );

  const deduped = new Map<string, CompareSearchItem>();
  for (const { cand, tax } of resolvedList) {
    const key = tax.canonicalName.toLowerCase();
    const prev = deduped.get(key);
    const enSet = new Set<string>([...(prev?.englishNames || []), ...cand.englishNames]);
    const bnSet = new Set<string>([...(prev?.banglaNames || []), ...cand.banglaNames]);
    deduped.set(key, {
      canonicalName: tax.canonicalName,
      acceptedScientificName: tax.acceptedScientificName,
      authorship: tax.authorship,
      family: tax.family,
      genus: tax.genus,
      englishNames: Array.from(enSet).slice(0, 4),
      banglaNames: Array.from(bnSet).slice(0, 4),
      matchedQueryName: cand.rawName,
      isSynonymResolved: tax.isSynonymResolved || prev?.isSynonymResolved || false,
      gbifKey: tax.gbifKey ?? prev?.gbifKey ?? null,
      inatTaxonId: cand.inatTaxonId ?? prev?.inatTaxonId ?? null,
      thumbnailUrl: prev?.thumbnailUrl || cand.thumbnailUrl,
      sourceLabel: prev ? `${prev.sourceLabel}, ${cand.sourceLabel}` : cand.sourceLabel,
    });
  }

  return Array.from(deduped.values()).slice(0, 8);
}

// ============================================================================
// Live External Botanical Morphology & Ecology Extractor
// ============================================================================

function splitSentences(text: string): string[] {
  return text
    .replace(/\s+/g, ' ')
    .split(/(?<=[.!?])\s+(?=[A-Z0-9(])/)
    .map((s) => s.trim())
    .filter((s) => s.length > 15);
}

function parseWikiSections(extract: string): Record<string, string> {
  const sections: Record<string, string> = { intro: '' };
  const lines = extract.split('\n');
  let current = 'intro';
  for (const line of lines) {
    const h = line.match(/^={2,4}\s*([^=]+?)\s*={2,4}$/);
    if (h) {
      current = h[1].trim().toLowerCase();
      if (!sections[current]) sections[current] = '';
    } else if (line.trim()) {
      sections[current] = sections[current] ? `${sections[current]} ${line.trim()}` : line.trim();
    }
  }
  return sections;
}

function pickSectionText(sections: Record<string, string>, keywords: string[]): string {
  const matches: string[] = [];
  for (const [heading, body] of Object.entries(sections)) {
    if (keywords.some((kw) => heading.includes(kw)) && body.trim()) {
      matches.push(body.trim());
    }
  }
  return matches.join(' ');
}

function collectMatchingSentences(text: string, regex: RegExp, maxSentences = 2): string | null {
  if (!text) return null;
  const sentences = splitSentences(text);
  const hits = sentences.filter((s) => regex.test(s));
  if (hits.length === 0) return null;
  return hits.slice(0, maxSentences).join(' ');
}

function extractTermLabels(text: string, patterns: Array<[RegExp, string]>): string | null {
  if (!text) return null;
  const found: string[] = [];
  for (const [re, label] of patterns) {
    if (re.test(text) && !found.includes(label)) {
      found.push(label);
    }
  }
  return found.length > 0 ? found.join(', ') : null;
}

export function extractMorphologyAndEcologyFromText(fullText: string, sections: Record<string, string>) {
  const descText =
    pickSectionText(sections, ['description', 'morphology', 'botany', 'characteristics']) ||
    fullText;
  const leafSentences = collectMatchingSentences(
    descText,
    /\b(leaf|leaves|foliage|leaflet|leaflets|petiole|frond|stipule)\b/i,
    3
  );
  const leafContext = leafSentences || descText;

  const complexity = extractTermLabels(leafContext, [
    [/\bbipinnate|tripinnate|pinnately compound|palmately compound|compound leaves?|compound leaf|leaflets?\b|\bleaves?\s+(?:are|is)\s+compound\b/i, 'Compound'],
    [/\bsimple leaves?|simple leaf|unifoliolate\b|\bleaves?\s+(?:are|is)\s+(?:\w+\s+)?simple\b|\bsimple,\s*(?:alternate|opposite|ovate|oblong|elliptic|entire)/i, 'Simple'],
  ]);

  const compoundType = extractTermLabels(leafContext, [
    [/\bbipinnate\b/i, 'Bipinnate'],
    [/\btripinnate\b/i, 'Tripinnate'],
    [/\bimparipinnate\b/i, 'Imparipinnate'],
    [/\bparipinnate\b/i, 'Paripinnate'],
    [/\bpinnate(?:ly)?\b/i, 'Pinnate'],
    [/\bpalmate(?:ly)?|digitate\b/i, 'Palmate'],
    [/\btrifoliolate\b/i, 'Trifoliolate'],
  ]);

  const arrangement = extractTermLabels(leafContext, [
    [/\balternate(?:ly)?\b/i, 'Alternate'],
    [/\bopposite\b/i, 'Opposite'],
    [/\bwhorled|verticillate\b/i, 'Whorled'],
    [/\bspiral(?:ly)?\b/i, 'Spiral'],
  ]);

  const shape = extractTermLabels(leafContext, [
    [/\bovate-elliptic\b/i, 'Ovate-elliptic'],
    [/\bobovate\b/i, 'Obovate'],
    [/\bovate\b/i, 'Ovate'],
    [/\belliptic(?:al)?\b/i, 'Elliptic'],
    [/\blanceolate\b/i, 'Lanceolate'],
    [/\boblong\b/i, 'Oblong'],
    [/\bcordate|heart-shaped\b/i, 'Cordate'],
    [/\blinear\b/i, 'Linear'],
    [/\borbicular|rounded\b/i, 'Orbicular / Rounded'],
    [/\bpalmately lobed|lobed\b/i, 'Lobed'],
  ]);

  const margin = extractTermLabels(leafContext, [
    [/\bentire\b|\bsmooth margin/i, 'Entire'],
    [/\bserrate|toothed\b/i, 'Serrate / Toothed'],
    [/\bcrenate\b/i, 'Crenate'],
    [/\bdentate\b/i, 'Dentate'],
    [/\bundulate|wavy\b/i, 'Undulate'],
    [/\blobed\b/i, 'Lobed'],
  ]);

  const apexAndBase = extractTermLabels(leafContext, [
    [/\bacuminate\b/i, 'Acuminate apex'],
    [/\bacute\b/i, 'Acute apex'],
    [/\bobtuse|blunt\b/i, 'Obtuse apex'],
    [/\bemarginate\b/i, 'Emarginate apex'],
    [/\bcordate base|rounded base\b/i, 'Cordate / rounded base'],
    [/\bcuneate|wedge-shaped\b/i, 'Cuneate base'],
  ]);

  const venation = extractTermLabels(leafContext, [
    [/\breticulate|net-veined\b/i, 'Reticulate'],
    [/\bpinnate(?:ly)? veined|lateral veins|secondary veins\b/i, 'Pinnate'],
    [/\bpalmate(?:ly)? veined\b/i, 'Palmate'],
    [/\bparallel veins?\b/i, 'Parallel'],
  ]);

  const bark = collectMatchingSentences(descText, /\b(bark|trunk|bole|stem|buttress)\b/i, 2);
  const flowers = collectMatchingSentences(
    descText,
    /\b(flower|flowers|inflorescence|panicle|raceme|corolla|petals|calyx|bloom|blossom)\b/i,
    2
  );
  const fruits = collectMatchingSentences(
    descText,
    /\b(fruit|fruits|pod|capsule|drupe|berry|samara|nut|achene)\b/i,
    2
  );
  const seeds = collectMatchingSentences(descText, /\b(seed|seeds|kernel|cotyledon|germinat)\b/i, 2);
  const heightAndHabit = collectMatchingSentences(
    descText || sections.intro || '',
    /\b(m\s*\(|metres?|meters?|feet|ft\b|tall|evergreen|deciduous|semi-evergreen|shrub|canopy|crown)\b/i,
    2
  );

  const ecologySection = pickSectionText(sections, ['ecology', 'habitat', 'distribution', 'range', 'conservation']);
  const habitat =
    collectMatchingSentences(
      ecologySection || fullText,
      /\b(habitat|grows in|found in|forests?|swamp|mangrove|wetland|soil|elevation|rainfall|climate|moist|deciduous|evergreen|tropical|subtropical)\b/i,
      2
    ) || null;
  const distributionText =
    collectMatchingSentences(
      ecologySection || fullText,
      /\b(native to|distributed|distribution|indigenous to|occurs in|ranges? from|bangladesh|india|myanmar|southeast asia|south asia)\b/i,
      2
    ) || null;
  const ecologicalImportance = collectMatchingSentences(
    ecologySection || fullText,
    /\b(ecosystem|pollinat|erosion|nitrogen|carbon|wildlife|shade|nurse|watershed|biodiversity|keystone|dominant|pioneer|soil fertility)\b/i,
    2
  );

  const usesSection = pickSectionText(sections, ['use', 'timber', 'wood', 'econom', 'medic', 'cultivat', 'ethnobotany', 'phytochem']);
  const usesText = usesSection || fullText;
  const timberValue = collectMatchingSentences(
    usesText,
    /\b(timber|wood|heartwood|sapwood|furniture|construction|veneer|plywood|boat|shipbuilding|railway|carpentry|hardwood|lumber|durable)\b/i,
    2
  );
  const medicinalUses = collectMatchingSentences(
    usesText,
    /\b(medicinal|medicine|ayurved|traditional medicine|bark extract|antimicrobial|anti-inflammatory|astringent|poultice|fever|wound|remedy|herbal)\b/i,
    2
  );
  const commercialUses = collectMatchingSentences(
    usesText,
    /\b(commercial|resin|gum|oil|tannin|dye|fodder|fuelwood|charcoal|paper|pulp|agroforestry|ornamental|edible|spice|fruit|latex|fiber)\b/i,
    2
  );
  const environmentalBenefits = collectMatchingSentences(
    usesText + ' ' + ecologySection,
    /\b(afforestation|reforestation|soil conservation|erosion|windbreak|shelterbelt|shade tree|carbon|agroforestry|reclamation)\b/i,
    2
  );

  return {
    leaf: {
      complexity,
      compoundType,
      arrangement,
      shape,
      margin,
      apexAndBase,
      venation,
      summary: leafSentences,
    },
    other: {
      bark,
      flowers,
      fruits,
      seeds,
      heightAndHabit,
    },
    habitat,
    distributionText,
    ecologicalImportance,
    timberValue,
    medicinalUses,
    commercialUses,
    environmentalBenefits,
  };
}

/**
 * Fetches full verified botanical profile from live public scientific APIs:
 * GBIF, World Flora Online, iNaturalist, Wikidata, and Wikipedia (EN + BN).
 * Never fabricates missing traits.
 */
export async function fetchFullBotanicalProfile(rawScientificName: string): Promise<BotanicalProfile> {
  const resolution = await resolveTaxonName(rawScientificName);
  const canonical = resolution.canonicalName;
  const cacheKey = canonical.toLowerCase();

  const cached = getBoundedCache(profileCache, cacheKey);
  if (cached) {
    if (resolution.isSynonymResolved && cached.taxonomy.resolvedFromName !== resolution.inputName) {
      return {
        ...cached,
        taxonomy: {
          ...cached.taxonomy,
          isSynonymResolved: resolution.isSynonymResolved,
          resolvedFromName: resolution.inputName,
        },
      };
    }
    return cached;
  }

  const gbifKey = resolution.gbifKey;

  const [
    gbifVernaculars,
    gbifSynonyms,
    gbifDistributions,
    gbifIucn,
    gbifBdOcc,
    inatSearch,
    wikiSearchData,
  ] = await Promise.all([
    gbifKey
      ? fetchJsonSafe<{ results?: Array<{ vernacularName?: string; language?: string }> }>(
          `https://api.gbif.org/v1/species/${gbifKey}/vernacularNames?limit=60`
        )
      : Promise.resolve(null),
    gbifKey
      ? fetchJsonSafe<{ results?: Array<{ scientificName?: string; canonicalName?: string }> }>(
          `https://api.gbif.org/v1/species/${gbifKey}/synonyms?limit=40`
        )
      : Promise.resolve(null),
    gbifKey
      ? fetchJsonSafe<{
          results?: Array<{
            locality?: string;
            locationId?: string;
            establishmentMeans?: string;
            source?: string;
          }>;
        }>(`https://api.gbif.org/v1/species/${gbifKey}/distributions?limit=80`)
      : Promise.resolve(null),
    gbifKey
      ? fetchJsonSafe<{ category?: string; code?: string; iucnTaxonID?: string }>(
          `https://api.gbif.org/v1/species/${gbifKey}/iucnRedListCategory`
        )
      : Promise.resolve(null),
    gbifKey
      ? fetchJsonSafe<{ count?: number }>(
          `https://api.gbif.org/v1/occurrence/search?taxonKey=${gbifKey}&country=BD&limit=0`
        )
      : Promise.resolve(null),
    fetchJsonSafe<{
      results?: Array<{
        id: number;
        name: string;
        preferred_common_name?: string;
        wikipedia_url?: string;
        default_photo?: { medium_url?: string; attribution?: string };
      }>;
    }>(
      `https://api.inaturalist.org/v1/taxa?q=${encodeURIComponent(canonical)}&taxon_id=47126&per_page=3`
    ),
    fetchJsonSafe<WikiPageQuery>(
      `https://en.wikipedia.org/w/api.php?action=query&prop=extracts|pageprops|pageimages&explaintext=1&redirects=1&piprop=thumbnail&pithumbsize=640&titles=${encodeURIComponent(canonical)}&format=json`
    ),
  ]);

  // Identify matching iNaturalist taxon
  const inatMatch =
    inatSearch?.results?.find((t) => t.name.toLowerCase() === canonical.toLowerCase()) ||
    inatSearch?.results?.[0] ||
    null;

  const [inatDetail, inatBdObs] = await Promise.all([
    inatMatch
      ? fetchJsonSafe<{
          results?: Array<{
            id: number;
            preferred_common_name?: string;
            wikipedia_url?: string;
            conservation_status?: { status_name?: string; status?: string };
            establishment_means?: { establishment_means?: string };
            names?: Array<{ name: string; locale: string }>;
            default_photo?: { medium_url?: string; attribution?: string };
          }>;
        }>(
          `https://api.inaturalist.org/v1/taxa/${inatMatch.id}?preferred_place_id=${INAT_BANGLADESH_PLACE_ID}`
        )
      : Promise.resolve(null),
    inatMatch
      ? fetchJsonSafe<{ total_results?: number }>(
          `https://api.inaturalist.org/v1/observations?taxon_id=${inatMatch.id}&place_id=${INAT_BANGLADESH_PLACE_ID}&per_page=0`
        )
      : Promise.resolve(null),
  ]);

  // If Wikipedia lookup by canonical binomial didn't return a page, try iNaturalist wikipedia_url title
  let wikiPage = Object.values(wikiSearchData?.query?.pages || {})[0];
  if ((!wikiPage || !wikiPage.extract) && inatDetail?.results?.[0]?.wikipedia_url) {
    const slug = inatDetail.results[0].wikipedia_url.split('/wiki/')[1];
    if (slug) {
      const retryWiki = await fetchJsonSafe<WikiPageQuery>(
        `https://en.wikipedia.org/w/api.php?action=query&prop=extracts|pageprops|pageimages&explaintext=1&redirects=1&piprop=thumbnail&pithumbsize=640&titles=${encodeURIComponent(decodeURIComponent(slug))}&format=json`
      );
      wikiPage = Object.values(retryWiki?.query?.pages || {})[0];
    }
  }

  const qid = wikiPage?.pageprops?.wikibase_item || null;
  const wikidata = qid
    ? await fetchJsonSafe<WikidataEntityResponse>(
        `https://www.wikidata.org/wiki/Special:EntityData/${qid}.json`
      )
    : null;
  const wdEntity = qid ? wikidata?.entities?.[qid] : undefined;

  const powoId = getClaimString(wdEntity?.claims, 'P5037');
  const wfoFromWd = getClaimString(wdEntity?.claims, 'P7715');
  const iucnIdFromWd = getClaimString(wdEntity?.claims, 'P627');
  const wfoId = resolution.wfoId || wfoFromWd || null;

  // Names (English & Bangla)
  const enNames = new Set<string>();
  const bnNames = new Set<string>();

  if (inatMatch?.preferred_common_name) enNames.add(inatMatch.preferred_common_name);
  for (const n of inatDetail?.results?.[0]?.names || []) {
    if (n.locale?.startsWith('en') && n.name) enNames.add(n.name);
    if (n.locale?.startsWith('bn') && n.name) bnNames.add(n.name);
  }
  for (const v of gbifVernaculars?.results || []) {
    if (!v.vernacularName) continue;
    if (v.language === 'eng') enNames.add(v.vernacularName);
    if (v.language === 'ben') bnNames.add(v.vernacularName);
  }
  if (wdEntity?.labels?.en?.value && wdEntity.labels.en.value.toLowerCase() !== canonical.toLowerCase()) {
    enNames.add(wdEntity.labels.en.value);
  }
  for (const a of wdEntity?.aliases?.en || []) {
    if (a.value && a.value.toLowerCase() !== canonical.toLowerCase()) enNames.add(a.value);
  }
  if (wdEntity?.labels?.bn?.value) bnNames.add(wdEntity.labels.bn.value);
  for (const a of wdEntity?.aliases?.bn || []) {
    if (a.value) bnNames.add(a.value);
  }

  // Synonyms
  const synonymSet = new Set<string>();
  for (const s of gbifSynonyms?.results || []) {
    const name = s.scientificName || s.canonicalName;
    if (name && !name.toLowerCase().startsWith(canonical.toLowerCase())) {
      synonymSet.add(name);
    }
  }
  if (
    resolution.isSynonymResolved &&
    resolution.inputName.toLowerCase() !== canonical.toLowerCase()
  ) {
    synonymSet.add(resolution.inputName);
  }

  // Extract structured morphology & ecology from live Wikipedia extract
  const extractText = wikiPage?.extract || '';
  const sections = parseWikiSections(extractText);
  const parsed = extractMorphologyAndEcologyFromText(extractText, sections);

  // Distributions & Bangladesh Occurrence
  const distResults = gbifDistributions?.results || [];
  const localities: string[] = [];
  let wcvpBangladeshStatus: string | null = null;
  for (const d of distResults) {
    if (d.locality && !localities.includes(d.locality)) {
      localities.push(d.locality);
    }
    if (
      d.locality &&
      (/\bbangladesh\b/i.test(d.locality) || d.locationId === 'TDWG:BAN')
    ) {
      wcvpBangladeshStatus = d.establishmentMeans || d.source || 'Documented in Bangladesh';
    }
  }

  const gbifBdCount = typeof gbifBdOcc?.count === 'number' ? gbifBdOcc.count : null;
  const inatBdCount =
    typeof inatBdObs?.total_results === 'number' ? inatBdObs.total_results : null;
  const inatEstMeans =
    inatDetail?.results?.[0]?.establishment_means?.establishment_means || null;

  const presentInGbif = gbifBdCount !== null ? gbifBdCount > 0 || Boolean(wcvpBangladeshStatus) : null;
  const presentInInat = inatBdCount !== null ? inatBdCount > 0 : null;

  const bdParts: string[] = [];
  if (wcvpBangladeshStatus) bdParts.push(`Listed in distribution records (${wcvpBangladeshStatus}).`);
  if (gbifBdCount !== null) bdParts.push(`${gbifBdCount} GBIF occurrence record(s) in Bangladesh.`);
  if (inatBdCount !== null) bdParts.push(`${inatBdCount} iNaturalist observation(s) in Bangladesh.`);
  const bdSummary =
    bdParts.length > 0
      ? bdParts.join(' ')
      : 'No Bangladesh occurrence records returned by queried APIs.';

  let nativeOrIntroducedStatus: string | null = inatEstMeans
    ? `${inatEstMeans.charAt(0).toUpperCase()}${inatEstMeans.slice(1)} (iNaturalist Bangladesh)`
    : null;
  if (!nativeOrIntroducedStatus && wcvpBangladeshStatus) {
    nativeOrIntroducedStatus = wcvpBangladeshStatus;
  }
  if (!nativeOrIntroducedStatus && parsed.distributionText) {
    if (/native to[^.]*\bbangladesh\b/i.test(parsed.distributionText)) {
      nativeOrIntroducedStatus = 'Native to Bangladesh (reported in botanical literature)';
    } else if (/introduced|cultivated|naturalised|naturalized/i.test(parsed.distributionText)) {
      nativeOrIntroducedStatus = 'Introduced / Cultivated in parts of range';
    }
  }

  const geographicDistribution =
    localities.length > 0
      ? localities.slice(0, 12).join('; ') + (localities.length > 12 ? '; ...' : '')
      : parsed.distributionText;

  // Conservation status
  const iucnCategoryRaw =
    gbifIucn?.category ||
    inatDetail?.results?.[0]?.conservation_status?.status_name ||
    null;
  const iucnCode =
    gbifIucn?.code || inatDetail?.results?.[0]?.conservation_status?.status || null;
  const iucnTaxonId = gbifIucn?.iucnTaxonID || iucnIdFromWd || null;
  const iucnCategory = iucnCategoryRaw
    ? iucnCategoryRaw.replace(/_/g, ' ')
    : null;
  const conservationSummary = iucnCategory
    ? `IUCN Red List: ${iucnCategory}${iucnCode ? ` (${iucnCode})` : ''}`
    : 'Not assessed or not returned via GBIF IUCN endpoint';

  const primaryImageUrl = sanitizeHttpUrl(
    inatDetail?.results?.[0]?.default_photo?.medium_url ||
      wikiPage?.thumbnail?.source ||
      null
  );

  // Authoritative Sources & Honest External References
  const powoUrl = powoId
    ? `https://powo.science.kew.org/taxon/${encodeURIComponent(powoId)}`
    : `https://powo.science.kew.org/results?q=${encodeURIComponent(canonical)}`;
  const wfoUrl = wfoId
    ? `https://list.worldfloraonline.org/${encodeURIComponent(wfoId)}`
    : `https://list.worldfloraonline.org/`;
  const gbifUrl = gbifKey
    ? `https://www.gbif.org/species/${gbifKey}`
    : `https://www.gbif.org/species/search?q=${encodeURIComponent(canonical)}`;
  const inatUrl = inatMatch
    ? `https://www.inaturalist.org/taxa/${inatMatch.id}`
    : `https://www.inaturalist.org/taxa/search?q=${encodeURIComponent(canonical)}`;

  const sources: BotanicalSourceEntry[] = [
    {
      id: 'gbif',
      name: 'GBIF Backbone & Occurrences',
      kind: 'live_api',
      status: gbifKey ? 'verified' : 'unavailable',
      url: gbifUrl,
      note: gbifKey
        ? `Live API verified (Key ${gbifKey}; ${gbifBdCount ?? 0} BD records)`
        : 'No exact GBIF match returned',
    },
    {
      id: 'wfo',
      name: 'World Flora Online (WFO)',
      kind: 'live_api',
      status: wfoId ? 'verified' : 'unavailable',
      url: wfoUrl,
      note: wfoId
        ? `Live API verified (${wfoId}${resolution.wfoStatus ? ` · ${resolution.wfoStatus}` : ''})`
        : 'No exact WFO match returned',
    },
    {
      id: 'inaturalist',
      name: 'iNaturalist Taxa & Bangladesh Observations',
      kind: 'live_api',
      status: inatMatch ? 'verified' : 'unavailable',
      url: inatUrl,
      note: inatMatch
        ? `Live API verified (${inatBdCount ?? 0} BD observations)`
        : 'No iNaturalist taxon match returned',
    },
    {
      id: 'wikipedia_wikidata',
      name: 'Wikidata & Wikipedia Botanical Corpus',
      kind: 'live_api',
      status: extractText ? 'verified' : qid ? 'partial' : 'unavailable',
      url: wikiPage?.title
        ? `https://en.wikipedia.org/wiki/${encodeURIComponent(wikiPage.title.replace(/ /g, '_'))}`
        : `https://www.wikidata.org/`,
      note: extractText
        ? 'Morphology, habitat, and vernacular names extracted live'
        : 'Limited descriptive text available via Wikipedia API',
    },
    {
      id: 'powo',
      name: 'POWO (Royal Botanic Gardens, Kew)',
      kind: 'external_reference',
      status: wcvpBangladeshStatus ? 'partial' : 'reference_only',
      url: powoUrl,
      note: wcvpBangladeshStatus
        ? 'Kew WCVP distribution data retrieved via GBIF; direct POWO link for full herbarium sheets'
        : 'External reference link (POWO web portal blocks automated API scraping)',
    },
    {
      id: 'bfis',
      name: 'Bangladesh Forest Information System (BFIS)',
      kind: 'external_reference',
      status: 'reference_only',
      url: 'https://bfis.bforest.gov.bd/TreeInfo/public/',
      note: 'External reference portal (Bangladesh Forest Department; no public REST API)',
    },
    {
      id: 'bnh_eflora',
      name: 'Bangladesh National Herbarium eFlora',
      kind: 'external_reference',
      status: 'reference_only',
      url: 'https://plantsp-eflora.bnh.gov.bd/',
      note: 'External reference portal (Bangladesh National Herbarium; no public REST API)',
    },
    {
      id: 'prosea',
      name: 'PROSEA (Plant Resources of South-East Asia)',
      kind: 'external_reference',
      status: 'reference_only',
      url: `https://prosea.prota4u.org/`,
      note: 'External reference portal for timber, silviculture, and economic botany',
    },
  ];

  const profile: BotanicalProfile = {
    taxonomy: {
      acceptedScientificName: resolution.acceptedScientificName,
      canonicalName: canonical,
      authorship: resolution.authorship,
      family: resolution.family,
      genus: resolution.genus,
      species: resolution.species,
      rank: resolution.rank,
      taxonomicStatus: resolution.taxonomicStatus,
      isSynonymResolved: resolution.isSynonymResolved,
      resolvedFromName: resolution.isSynonymResolved ? resolution.inputName : null,
      synonyms: Array.from(synonymSet).slice(0, 12),
      gbifKey,
      wfoId,
      inatTaxonId: inatMatch?.id || null,
      powoId,
      wikidataId: qid,
    },
    names: {
      englishNames: Array.from(enNames).slice(0, 8),
      banglaNames: Array.from(bnNames).slice(0, 8),
    },
    morphology: {
      leaf: parsed.leaf,
      other: parsed.other,
    },
    ecology: {
      habitat: parsed.habitat,
      geographicDistribution,
      bangladeshOccurrence: {
        presentInGbif,
        gbifOccurrenceCount: gbifBdCount,
        presentInInat,
        inatObservationCount: inatBdCount,
        inatEstablishmentMeans: inatEstMeans,
        wcvpBangladeshStatus,
        summary: bdSummary,
      },
      nativeOrIntroducedStatus,
      ecologicalImportance: parsed.ecologicalImportance,
    },
    forestryAndEconomic: {
      timberValue: parsed.timberValue,
      medicinalUses: parsed.medicinalUses,
      commercialUses: parsed.commercialUses,
      environmentalBenefits: parsed.environmentalBenefits,
      conservationStatus: {
        iucnCategory,
        iucnCode,
        iucnTaxonId,
        summary: conservationSummary,
      },
    },
    media: {
      primaryImageUrl,
      imageAttribution: inatDetail?.results?.[0]?.default_photo?.attribution || null,
    },
    sources,
    fetchedAt: new Date().toISOString(),
  };

  setBoundedCache(profileCache, cacheKey, profile);
  return profile;
}
