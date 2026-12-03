import fs from 'node:fs';
import path from 'node:path';

const SPECIES_PATH = path.resolve('public/data/species.json');
const PLANTNET_DATASET_KEY = '7a3679ef-5582-4aaa-81f0-8c2545cafc81';
const PREFERRED_COUNTRIES = new Set(['BD', 'IN', 'NP', 'LK', 'MM', 'TH', 'MY', 'ID', 'KH', 'VN', 'LA']);

const TAXONOMIC_ALIASES = {
  'albizia saman': ['Samanea saman'],
  'albizia richardiana': ['Albizia richardiana', 'Falcataria falcata'],
  'elaeocarpus robustus': ['Elaeocarpus serratus', 'Elaeocarpus floribundus'],
  'neolamarckia cadamba': ['Neolamarckia cadamba', 'Anthocephalus chinensis'],
  'magnolia champaca': ['Magnolia champaca', 'Michelia champaca'],
  'artocarpus chaplasha': ['Artocarpus chama', 'Artocarpus chaplasha'],
  'aquilaria malaccensis': ['Aquilaria malaccensis', 'Aquilaria agallocha'],
  'lannea grandis': ['Lannea coromandelica', 'Lannea grandis'],
  'phyllanthus emblica': ['Phyllanthus emblica', 'Emblica officinalis'],
  'toona ciliata': ['Toona ciliata', 'Cedrela toona'],
  'ceriops decandra': ['Ceriops decandra', 'Ceriops roxburghiana'],
  'pongamia pinnata': ['Millettia pinnata', 'Pongamia pinnata'],
  'syzygium grande': ['Syzygium grande', 'Eugenia grandis'],
  'terminalia bellirica': ['Terminalia bellirica', 'Terminalia bellerica'],
};

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function fetchJson(url, retries = 3) {
  for (let attempt = 1; attempt <= retries; attempt++) {
    try {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 12000);
      const res = await fetch(url, {
        signal: controller.signal,
        headers: {
          'User-Agent': 'SUST-FES-Academic-Library/1.0 (https://alpha.sust.edu/dept/fes)',
          Accept: 'application/json',
        },
      });
      clearTimeout(timer);
      if (res.status === 429 || res.status >= 500) {
        await sleep(1200 * attempt);
        continue;
      }
      if (!res.ok) return null;
      return await res.json();
    } catch {
      await sleep(500 * attempt);
    }
  }
  return null;
}

async function verifyImageUrl(url) {
  try {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 8000);
    const res = await fetch(url, {
      method: 'HEAD',
      signal: controller.signal,
      headers: { 'User-Agent': 'Mozilla/5.0' },
    });
    clearTimeout(timer);
    if (!res.ok) return false;
    const ct = (res.headers.get('content-type') || '').toLowerCase();
    return ct.startsWith('image/');
  } catch {
    return false;
  }
}

function mapPlantNetOrganTag(text = '') {
  const lower = text.toLowerCase();
  if (lower.includes(': flower') || lower.includes('flower')) return 'flower';
  if (lower.includes(': fruit') || lower.includes('fruit')) return 'fruit';
  if (lower.includes(': leaf') || lower.includes('leaf')) return 'leaf';
  if (lower.includes(': bark') || lower.includes('bark')) return 'bark';
  if (lower.includes(': habit') || lower.includes('habit')) return 'habit';
  return 'general';
}

function shortLicenseLabel(lic = '') {
  const l = lic.toLowerCase();
  if (l.includes('by-nc-sa')) return 'CC BY-NC-SA';
  if (l.includes('by-nc')) return 'CC BY-NC';
  if (l.includes('by-sa')) return 'CC BY-SA';
  if (l.includes('by/4.0') || l.includes('by/3.0') || l === 'cc-by') return 'CC BY';
  if (l.includes('zero') || l === 'cc0') return 'CC0';
  return '';
}

function getQueryNames(scientificName) {
  const base = scientificName.trim();
  const aliases = TAXONOMIC_ALIASES[base.toLowerCase()] || [];
  return [...new Set([base, ...aliases])];
}

async function fetchPlantNetPhotos(sp) {
  const candidates = [];
  const seenUrls = new Set();
  const names = getQueryNames(sp.scientificName);

  for (const qName of names) {
    if (candidates.length >= 16) break;
    const url =
      `https://api.gbif.org/v1/occurrence/search?datasetKey=${PLANTNET_DATASET_KEY}` +
      `&scientificName=${encodeURIComponent(qName)}&mediaType=StillImage&limit=40`;
    const data = await fetchJson(url);
    if (!data?.results?.length) continue;

    const sorted = [...data.results].sort((a, b) => {
      const aBd = a.countryCode === 'BD' ? 2 : PREFERRED_COUNTRIES.has(a.countryCode) ? 1 : 0;
      const bBd = b.countryCode === 'BD' ? 2 : PREFERRED_COUNTRIES.has(b.countryCode) ? 1 : 0;
      return bBd - aBd;
    });

    for (const occ of sorted) {
      const obsUrl =
        typeof occ.references === 'string' && occ.references.startsWith('http')
          ? occ.references
          : 'https://plantnet.org/';
      const lic = shortLicenseLabel(occ.license || '');
      const country = occ.countryCode ? ` · ${occ.countryCode}` : '';

      for (const m of occ.media || []) {
        const imgUrl = (m.identifier || '').trim();
        if (!imgUrl || !imgUrl.includes('bs.plantnet.org/image/')) continue;
        const canonicalUrl = imgUrl.replace(/\/image\/[sm]\//, '/image/o/');
        if (seenUrls.has(canonicalUrl)) continue;
        seenUrls.add(canonicalUrl);

        const organ = mapPlantNetOrganTag(m.title || m.description || '');
        const author = (m.rightsHolder || occ.recordedBy || '').trim();
        const creditParts = ['Pl@ntNet'];
        if (author) creditParts.push(author);
        if (lic) creditParts.push(`(${lic})`);

        candidates.push({
          url: canonicalUrl,
          tag: organ,
          caption: `${sp.commonName} (${sp.banglaName}) - ${organ !== 'general' ? organ.charAt(0).toUpperCase() + organ.slice(1) : 'Botanical'} Specimen${country} via Pl@ntNet`,
          credit: creditParts.join(' · '),
          sourceUrl: obsUrl,
          source: 'plantnet',
        });
      }
    }
  }

  const picked = [];
  const usedTags = new Set();
  for (const c of candidates) {
    if (!usedTags.has(c.tag) && c.tag !== 'general') {
      picked.push(c);
      usedTags.add(c.tag);
    }
    if (picked.length >= 5) break;
  }
  for (const c of candidates) {
    if (picked.length >= 6) break;
    if (!picked.some((p) => p.url === c.url)) {
      picked.push(c);
    }
  }
  return picked;
}

function mapInatPhotoUrl(url, size = 'large') {
  if (!url) return '';
  return url.replace(/\/(square|small|medium|large|original)\./i, `/${size}.`);
}

function mapInatPhenologyTag(annotations = []) {
  for (const ann of annotations) {
    if (ann.controlled_attribute_id === 12) {
      if (ann.controlled_value_id === 13 || ann.controlled_value_id === 15) return 'flower';
      if (ann.controlled_value_id === 14) return 'fruit';
    }
  }
  return 'habit';
}

async function fetchInaturalistPhotos(sp) {
  const candidates = [];
  const seenPhotoUrls = new Set();
  const names = getQueryNames(sp.scientificName);

  let matchedTaxon = null;
  for (const qName of names) {
    const taxaUrl = `https://api.inaturalist.org/v1/taxa?q=${encodeURIComponent(qName)}&rank=species&per_page=3`;
    const taxaRes = await fetchJson(taxaUrl);
    await sleep(350);
    if (taxaRes?.results?.length) {
      matchedTaxon =
        taxaRes.results.find((t) => t.name?.toLowerCase() === qName.toLowerCase()) ||
        taxaRes.results[0];
      if (matchedTaxon) break;
    }
  }

  if (!matchedTaxon?.id) return [];
  const taxonId = matchedTaxon.id;

  // Single research-grade observations query (ordered by community votes)
  const obsUrl = `https://api.inaturalist.org/v1/observations?taxon_id=${taxonId}&quality_grade=research&photos=true&per_page=20&order_by=votes`;
  const obsData = await fetchJson(obsUrl);
  await sleep(350);

  if (obsData?.results?.length) {
    // Prefer Bangladesh / South Asia observations first
    const sortedObs = [...obsData.results].sort((a, b) => {
      const aBd = (a.place_guess || '').toLowerCase().includes('bangladesh') ? 1 : 0;
      const bBd = (b.place_guess || '').toLowerCase().includes('bangladesh') ? 1 : 0;
      return bBd - aBd;
    });

    for (const obs of sortedObs) {
      const obsPage = obs.uri || `https://www.inaturalist.org/observations/${obs.id}`;
      const observer = obs.user?.name || obs.user?.login || 'Community Observer';
      const place = obs.place_guess ? ` · ${obs.place_guess.split(',')[0].trim()}` : '';
      const phenTag = mapInatPhenologyTag(obs.annotations || []);

      for (let pi = 0; pi < Math.min((obs.photos || []).length, 2); pi++) {
        const ph = obs.photos[pi];
        const largeUrl = mapInatPhotoUrl(ph.url, 'large');
        if (!largeUrl || seenPhotoUrls.has(largeUrl)) continue;
        if (largeUrl.includes('copyright-violation')) continue;
        seenPhotoUrls.add(largeUrl);

        const lic = shortLicenseLabel(ph.license_code || '');
        const tag = pi === 0 ? phenTag : 'leaf';
        const tagLabel = tag.charAt(0).toUpperCase() + tag.slice(1);

        candidates.push({
          url: largeUrl,
          tag,
          caption: `${sp.commonName} (${sp.banglaName}) - ${tagLabel} Observation${place} via iNaturalist`,
          credit: `iNaturalist · ${observer}${lic ? ` (${lic})` : ''}`,
          sourceUrl: obsPage,
          source: 'inaturalist',
        });
      }
    }
  }

  // Fallback to taxon reference photos if observations were scarce
  if (candidates.length < 3) {
    const taxonDetail = await fetchJson(`https://api.inaturalist.org/v1/taxa/${taxonId}`);
    await sleep(350);
    const tPhotos = taxonDetail?.results?.[0]?.taxon_photos || [];
    for (const tp of tPhotos.slice(0, 6)) {
      const p = tp?.photo;
      const rawUrl = p?.large_url || p?.medium_url || p?.url;
      if (!rawUrl) continue;
      const largeUrl = mapInatPhotoUrl(rawUrl, 'large');
      if (seenPhotoUrls.has(largeUrl)) continue;
      seenPhotoUrls.add(largeUrl);

      const lic = shortLicenseLabel(p?.license_code || '');
      const attr = (p?.attribution || '').replace(/\s+/g, ' ').trim();
      candidates.push({
        url: largeUrl,
        tag: candidates.length === 0 ? 'habit' : 'general',
        caption: `${sp.commonName} (${sp.banglaName}) - Reference Specimen via iNaturalist`,
        credit: attr ? `iNaturalist · ${attr}` : `iNaturalist Reference${lic ? ` (${lic})` : ''}`,
        sourceUrl: `https://www.inaturalist.org/taxa/${taxonId}`,
        source: 'inaturalist',
      });
    }
  }

  const picked = [];
  const usedTags = new Set();
  for (const c of candidates) {
    if (!usedTags.has(c.tag)) {
      picked.push(c);
      usedTags.add(c.tag);
    }
    if (picked.length >= 4) break;
  }
  for (const c of candidates) {
    if (picked.length >= 6) break;
    if (!picked.some((p) => p.url === c.url)) {
      picked.push(c);
    }
  }
  return picked;
}

async function main() {
  const speciesList = JSON.parse(fs.readFileSync(SPECIES_PATH, 'utf8'));
  console.log(`Loaded ${speciesList.length} species from ${SPECIES_PATH}`);

  // Pre-fetch all unique Pl@ntNet GBIF records concurrently (4 workers)
  const uniqueSpecies = [];
  const seenKey = new Set();
  for (const sp of speciesList) {
    const k = sp.scientificName.trim().toLowerCase();
    if (!seenKey.has(k)) {
      seenKey.add(k);
      uniqueSpecies.push(sp);
    }
  }

  console.log(`Fetching Pl@ntNet + iNaturalist photos for ${uniqueSpecies.length} unique taxa...`);

  const pnCache = new Map();
  let pnIdx = 0;
  async function pnWorker() {
    while (pnIdx < uniqueSpecies.length) {
      const cur = uniqueSpecies[pnIdx++];
      const key = cur.scientificName.trim().toLowerCase();
      pnCache.set(key, await fetchPlantNetPhotos(cur));
    }
  }

  // Run Pl@ntNet workers concurrently while iNaturalist runs politely at ~1 species/sec
  const pnWorkersPromise = Promise.all([pnWorker(), pnWorker(), pnWorker(), pnWorker()]);
  const inatCache = new Map();
  for (let i = 0; i < uniqueSpecies.length; i++) {
    const sp = uniqueSpecies[i];
    const key = sp.scientificName.trim().toLowerCase();
    inatCache.set(key, await fetchInaturalistPhotos(sp));
  }
  await pnWorkersPromise;

  // Verify all candidate image URLs in parallel batches of 12
  const verifiedCache = new Map();
  for (const sp of uniqueSpecies) {
    const key = sp.scientificName.trim().toLowerCase();
    const candidates = [...(pnCache.get(key) || []), ...(inatCache.get(key) || [])];
    const verified = [];
    for (let b = 0; b < candidates.length; b += 12) {
      const slice = candidates.slice(b, b + 12);
      const checks = await Promise.all(slice.map((c) => verifyImageUrl(c.url)));
      slice.forEach((c, idx) => {
        if (checks[idx]) verified.push(c);
      });
    }
    verifiedCache.set(key, {
      plantnet: verified.filter((v) => v.source === 'plantnet'),
      inaturalist: verified.filter((v) => v.source === 'inaturalist'),
    });
  }

  let totalAddedPlantNet = 0;
  let totalAddedInat = 0;
  let enrichedSpeciesCount = 0;

  for (let i = 0; i < speciesList.length; i++) {
    const sp = speciesList[i];
    const key = sp.scientificName.trim().toLowerCase();
    const fetched = verifiedCache.get(key) || { plantnet: [], inaturalist: [] };

    const existingPrimary = (sp.imageUrl || '').trim();
    const existingMore = Array.isArray(sp.morePhotos) ? [...sp.morePhotos] : [];
    const seenUrls = new Set(
      [existingPrimary, ...existingMore.map((p) => (p?.url || '').trim())].filter(Boolean)
    );

    const isSparse = existingMore.length <= 3;
    const maxPn = isSparse ? 5 : 3;
    const maxInat = isSparse ? 5 : 3;

    let addedPn = 0;
    for (const item of fetched.plantnet) {
      if (addedPn >= maxPn) break;
      if (seenUrls.has(item.url)) continue;
      seenUrls.add(item.url);
      existingMore.push({
        url: item.url,
        caption: item.caption,
        tag: item.tag,
        credit: item.credit,
        sourceUrl: item.sourceUrl,
      });
      addedPn++;
    }

    let addedInat = 0;
    for (const item of fetched.inaturalist) {
      if (addedInat >= maxInat) break;
      if (seenUrls.has(item.url)) continue;
      seenUrls.add(item.url);
      existingMore.push({
        url: item.url,
        caption: item.caption,
        tag: item.tag,
        credit: item.credit,
        sourceUrl: item.sourceUrl,
      });
      addedInat++;
    }

    sp.morePhotos = existingMore;
    if (addedPn > 0 || addedInat > 0) enrichedSpeciesCount++;
    totalAddedPlantNet += addedPn;
    totalAddedInat += addedInat;

    console.log(
      `[${String(i + 1).padStart(2)}/${speciesList.length}] ${sp.scientificName.padEnd(28)} -> +${addedPn} Pl@ntNet, +${addedInat} iNat (total plates: ${existingMore.length + (existingPrimary ? 1 : 0)})`
    );
  }

  const syncTargets = [
    SPECIES_PATH,
    path.resolve('dist/data/species.json'),
    path.resolve('app/src/main/assets/data/species.json'),
  ];
  const serialized = JSON.stringify(speciesList, null, 2) + '\n';
  for (const target of syncTargets) {
    if (fs.existsSync(path.dirname(target))) {
      fs.writeFileSync(target, serialized, 'utf8');
    }
  }
  console.log('\n=== Botanical Photo Enrichment Complete ===');
  console.log(`Species enriched: ${enrichedSpeciesCount}/${speciesList.length}`);
  console.log(`New Pl@ntNet plates added: ${totalAddedPlantNet}`);
  console.log(`New iNaturalist plates added: ${totalAddedInat}`);
}

main().catch((err) => {
  console.error('Fatal enrichment error:', err);
  process.exit(1);
});
