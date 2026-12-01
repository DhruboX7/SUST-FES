import { jsPDF } from 'jspdf';
import type { BotanicalProfile } from '../types/botanical';

const COMPARE_PROFILES_STORAGE_KEY = 'sust_fes_compare_profiles_v1';
export const MAX_COMPARE_SPECIES = 4;

export function getStoredCompareProfiles(): BotanicalProfile[] {
  if (typeof window === 'undefined') return [];
  try {
    const raw = sessionStorage.getItem(COMPARE_PROFILES_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter((item): item is BotanicalProfile => Boolean(item?.taxonomy?.canonicalName))
      .slice(0, MAX_COMPARE_SPECIES);
  } catch {
    return [];
  }
}

export function saveStoredCompareProfiles(profiles: BotanicalProfile[]): void {
  if (typeof window === 'undefined') return;
  try {
    sessionStorage.setItem(
      COMPARE_PROFILES_STORAGE_KEY,
      JSON.stringify(profiles.slice(0, MAX_COMPARE_SPECIES))
    );
  } catch {
    // Ignore storage quota errors
  }
}

export function upsertCompareProfile(profile: BotanicalProfile): BotanicalProfile[] {
  const current = getStoredCompareProfiles();
  const key = profile.taxonomy.canonicalName.toLowerCase();
  const existingIdx = current.findIndex(
    (p) => p.taxonomy.canonicalName.toLowerCase() === key
  );
  let next: BotanicalProfile[];
  if (existingIdx >= 0) {
    next = [...current];
    next[existingIdx] = profile;
  } else if (current.length >= MAX_COMPARE_SPECIES) {
    next = [...current.slice(0, MAX_COMPARE_SPECIES - 1), profile];
  } else {
    next = [...current, profile];
  }
  saveStoredCompareProfiles(next);
  return next;
}

export function removeCompareProfile(canonicalName: string): BotanicalProfile[] {
  const key = canonicalName.toLowerCase();
  const next = getStoredCompareProfiles().filter(
    (p) => p.taxonomy.canonicalName.toLowerCase() !== key
  );
  saveStoredCompareProfiles(next);
  return next;
}

export interface ComparisonTraitRow {
  id: string;
  section:
    | 'Taxonomy'
    | 'Leaf Morphology'
    | 'Other Morphology'
    | 'Ecology'
    | 'Forestry & Economic Importance';
  label: string;
  getValue: (p: BotanicalProfile) => string | null;
}

export const COMPARISON_TRAIT_ROWS: ComparisonTraitRow[] = [
  // Taxonomy
  {
    id: 'accepted_name',
    section: 'Taxonomy',
    label: 'Accepted Scientific Name',
    getValue: (p) => p.taxonomy.acceptedScientificName || p.taxonomy.canonicalName,
  },
  {
    id: 'family_genus',
    section: 'Taxonomy',
    label: 'Family & Genus',
    getValue: (p) => {
      const parts = [p.taxonomy.family, p.taxonomy.genus].filter(Boolean);
      return parts.length > 0 ? parts.join(' / ') : null;
    },
  },
  {
    id: 'common_names',
    section: 'Taxonomy',
    label: 'English & Bangla Names',
    getValue: (p) => {
      const en = p.names.englishNames.slice(0, 3).join(', ');
      const bn = p.names.banglaNames.slice(0, 3).join(', ');
      const parts = [en ? `EN: ${en}` : null, bn ? `BN: ${bn}` : null].filter(Boolean);
      return parts.length > 0 ? parts.join(' · ') : null;
    },
  },
  {
    id: 'synonyms',
    section: 'Taxonomy',
    label: 'Synonyms',
    getValue: (p) =>
      p.taxonomy.synonyms.length > 0 ? p.taxonomy.synonyms.slice(0, 6).join('; ') : null,
  },

  // Leaf morphology
  {
    id: 'leaf_complexity',
    section: 'Leaf Morphology',
    label: 'Simple or Compound',
    getValue: (p) => p.morphology.leaf.complexity,
  },
  {
    id: 'leaf_compound_type',
    section: 'Leaf Morphology',
    label: 'Pinnate / Bipinnate / Palmate',
    getValue: (p) => p.morphology.leaf.compoundType,
  },
  {
    id: 'leaf_arrangement',
    section: 'Leaf Morphology',
    label: 'Arrangement',
    getValue: (p) => p.morphology.leaf.arrangement,
  },
  {
    id: 'leaf_shape',
    section: 'Leaf Morphology',
    label: 'Shape',
    getValue: (p) => p.morphology.leaf.shape,
  },
  {
    id: 'leaf_margin',
    section: 'Leaf Morphology',
    label: 'Margin',
    getValue: (p) => p.morphology.leaf.margin,
  },
  {
    id: 'leaf_apex_base',
    section: 'Leaf Morphology',
    label: 'Apex & Base',
    getValue: (p) => p.morphology.leaf.apexAndBase,
  },
  {
    id: 'leaf_venation',
    section: 'Leaf Morphology',
    label: 'Venation',
    getValue: (p) => p.morphology.leaf.venation,
  },

  // Other morphology
  {
    id: 'bark',
    section: 'Other Morphology',
    label: 'Bark',
    getValue: (p) => p.morphology.other.bark,
  },
  {
    id: 'flowers',
    section: 'Other Morphology',
    label: 'Flowers',
    getValue: (p) => p.morphology.other.flowers,
  },
  {
    id: 'fruits',
    section: 'Other Morphology',
    label: 'Fruits',
    getValue: (p) => p.morphology.other.fruits,
  },
  {
    id: 'seeds',
    section: 'Other Morphology',
    label: 'Seeds',
    getValue: (p) => p.morphology.other.seeds,
  },
  {
    id: 'height_habit',
    section: 'Other Morphology',
    label: 'Tree Height & Growth Habit',
    getValue: (p) => p.morphology.other.heightAndHabit,
  },

  // Ecology
  {
    id: 'habitat',
    section: 'Ecology',
    label: 'Habitat',
    getValue: (p) => p.ecology.habitat,
  },
  {
    id: 'geographic_distribution',
    section: 'Ecology',
    label: 'Geographical Distribution',
    getValue: (p) => p.ecology.geographicDistribution,
  },
  {
    id: 'bangladesh_occurrence',
    section: 'Ecology',
    label: 'Bangladesh Occurrence',
    getValue: (p) => p.ecology.bangladeshOccurrence.summary || null,
  },
  {
    id: 'native_introduced',
    section: 'Ecology',
    label: 'Native or Introduced Status',
    getValue: (p) => p.ecology.nativeOrIntroducedStatus,
  },
  {
    id: 'ecological_importance',
    section: 'Ecology',
    label: 'Ecological Importance',
    getValue: (p) => p.ecology.ecologicalImportance,
  },

  // Forestry and economic importance
  {
    id: 'timber_value',
    section: 'Forestry & Economic Importance',
    label: 'Timber Value',
    getValue: (p) => p.forestryAndEconomic.timberValue,
  },
  {
    id: 'medicinal_uses',
    section: 'Forestry & Economic Importance',
    label: 'Medicinal Uses',
    getValue: (p) => p.forestryAndEconomic.medicinalUses,
  },
  {
    id: 'commercial_uses',
    section: 'Forestry & Economic Importance',
    label: 'Commercial Uses',
    getValue: (p) => p.forestryAndEconomic.commercialUses,
  },
  {
    id: 'environmental_benefits',
    section: 'Forestry & Economic Importance',
    label: 'Environmental Benefits',
    getValue: (p) => p.forestryAndEconomic.environmentalBenefits,
  },
  {
    id: 'conservation_status',
    section: 'Forestry & Economic Importance',
    label: 'Conservation Status (IUCN)',
    getValue: (p) => p.forestryAndEconomic.conservationStatus.summary || null,
  },
];

export type RowComparisonStatus = 'similar' | 'differs' | 'partial';

export function evaluateRowComparison(
  values: Array<string | null>
): RowComparisonStatus {
  const normalized = values
    .map((v) => (v ? v.trim().toLowerCase() : null))
    .filter((v): v is string => Boolean(v));
  if (normalized.length < 2) return 'partial';
  const first = normalized[0];
  return normalized.every((v) => v === first) ? 'similar' : 'differs';
}

function escapeCsvCell(text: string): string {
  const safe = text.replace(/\r?\n/g, ' ');
  if (safe.includes(',') || safe.includes('"')) {
    return `"${safe.replace(/"/g, '""')}"`;
  }
  return safe;
}

export function buildComparisonCsv(profiles: BotanicalProfile[]): string {
  const header = [
    'Section',
    'Characteristic',
    'Comparison Status',
    ...profiles.map((p) => p.taxonomy.canonicalName),
  ];
  const lines = [header.map(escapeCsvCell).join(',')];

  for (const row of COMPARISON_TRAIT_ROWS) {
    const rawValues = profiles.map((p) => row.getValue(p));
    const status = evaluateRowComparison(rawValues);
    const cells = [
      row.section,
      row.label,
      status === 'similar' ? 'Similar' : status === 'differs' ? 'Differs' : 'Partial Data',
      ...rawValues.map((v) => v || 'Not documented in retrieved sources'),
    ];
    lines.push(cells.map(escapeCsvCell).join(','));
  }

  return lines.join('\n');
}

export function downloadComparisonCsv(profiles: BotanicalProfile[]): void {
  const csv = '\uFEFF' + buildComparisonCsv(profiles);
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `sust-fes-species-comparison-${new Date().toISOString().slice(0, 10)}.csv`;
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  URL.revokeObjectURL(url);
}

export function downloadComparisonPdf(profiles: BotanicalProfile[]): void {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  const margin = 14;
  let y = 16;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(13);
  doc.setTextColor(25, 56, 43);
  doc.text('SUST Forestry & Environmental Science — Species Comparison Report', margin, y);
  y += 6;

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9);
  doc.setTextColor(66, 104, 77);
  doc.text(
    `Species compared: ${profiles.map((p) => p.taxonomy.canonicalName).join(' vs ')} | Generated ${new Date().toISOString().slice(0, 10)}`,
    margin,
    y
  );
  y += 4;
  doc.setDrawColor(187, 196, 166);
  doc.line(margin, y, pageWidth - margin, y);
  y += 6;

  let currentSection = '';
  const contentWidth = pageWidth - margin * 2;

  for (const row of COMPARISON_TRAIT_ROWS) {
    if (row.section !== currentSection) {
      if (y > pageHeight - 30) {
        doc.addPage();
        y = 16;
      }
      currentSection = row.section;
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(10.5);
      doc.setTextColor(25, 56, 43);
      doc.text(currentSection.toUpperCase(), margin, y);
      y += 5;
    }

    const values = profiles.map((p) => row.getValue(p));
    const status = evaluateRowComparison(values);
    const statusText =
      status === 'similar' ? '[Similar]' : status === 'differs' ? '[Differs]' : '[Partial]';

    if (y > pageHeight - 25) {
      doc.addPage();
      y = 16;
    }

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(9);
    doc.setTextColor(66, 104, 77);
    doc.text(`${row.label} ${statusText}`, margin, y);
    y += 4;

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8.5);
    doc.setTextColor(35, 35, 35);

    for (let i = 0; i < profiles.length; i++) {
      const spName = profiles[i].taxonomy.canonicalName;
      const valText = `${spName}: ${values[i] || 'Not documented in retrieved sources'}`;
      const wrapped = doc.splitTextToSize(valText, contentWidth - 4);
      if (y + wrapped.length * 3.8 > pageHeight - 14) {
        doc.addPage();
        y = 16;
      }
      doc.text(wrapped, margin + 3, y);
      y += wrapped.length * 3.8 + 0.8;
    }
    y += 2;
  }

  doc.save(`sust-fes-species-comparison-${new Date().toISOString().slice(0, 10)}.pdf`);
}
