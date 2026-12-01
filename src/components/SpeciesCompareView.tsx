import React, { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import type {
  BotanicalProfile,
  CompareSearchItem,
  CompareSearchResponse,
  CompareSpeciesResponse,
} from '../types/botanical';
import {
  COMPARISON_TRAIT_ROWS,
  MAX_COMPARE_SPECIES,
  downloadComparisonCsv,
  downloadComparisonPdf,
  evaluateRowComparison,
  getStoredCompareProfiles,
  saveStoredCompareProfiles,
} from '../utils/botanicalCompareStorage';
import {
  Search,
  GitCompare,
  Plus,
  X,
  RefreshCw,
  Download,
  FileSpreadsheet,
  ExternalLink,
  Microscope,
  AlertTriangle,
  Loader2,
  Check,
} from 'lucide-react';

const QUICK_STARTERS: Array<{ label: string; species: [string, string] }> = [
  {
    label: 'Shorea robusta vs Tectona grandis',
    species: ['Shorea robusta', 'Tectona grandis'],
  },
  {
    label: 'Toona ciliata vs Swietenia mahagoni',
    species: ['Toona ciliata', 'Swietenia mahagoni'],
  },
  {
    label: 'Sonneratia apetala vs Heritiera fomes',
    species: ['Sonneratia apetala', 'Heritiera fomes'],
  },
];

export const SpeciesCompareView: React.FC = () => {
  const navigate = useNavigate();
  const searchInputRef = useRef<HTMLInputElement | null>(null);

  const [profiles, setProfiles] = useState<BotanicalProfile[]>(() =>
    getStoredCompareProfiles()
  );
  const [query, setQuery] = useState('');
  const [searchResults, setSearchResults] = useState<CompareSearchItem[]>([]);
  const [isSearching, setIsSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [loadingSpeciesName, setLoadingSpeciesName] = useState<string | null>(null);
  const [replacingIndex, setReplacingIndex] = useState<number | null>(null);
  const [showDiffOnly, setShowDiffOnly] = useState(false);

  // Sync changes to storage
  useEffect(() => {
    saveStoredCompareProfiles(profiles);
  }, [profiles]);

  // Debounced live external species search (scientific, English, Bangla)
  useEffect(() => {
    const trimmed = query.trim();
    if (trimmed.length < 2) {
      setSearchResults([]);
      setSearchError(null);
      return;
    }

    const controller = new AbortController();
    const timer = setTimeout(async () => {
      setIsSearching(true);
      setSearchError(null);
      try {
        const res = await fetch(
          `/api/compare/search?q=${encodeURIComponent(trimmed)}`,
          { signal: controller.signal }
        );
        const data = (await res.json()) as CompareSearchResponse & { error?: string };
        if (!res.ok || !data.ok) {
          setSearchError(data.error || 'Search query failed.');
          setSearchResults([]);
        } else {
          setSearchResults(data.results || []);
        }
      } catch (err) {
        if ((err as Error).name !== 'AbortError') {
          setSearchError('Unable to reach external botanical registries right now.');
        }
      } finally {
        setIsSearching(false);
      }
    }, 320);

    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [query]);

  const fetchAndSelectSpecies = async (scientificName: string) => {
    const trimmed = scientificName.trim();
    if (!trimmed) return;

    setLoadingSpeciesName(trimmed);
    setSearchError(null);

    try {
      const res = await fetch(
        `/api/compare/species?name=${encodeURIComponent(trimmed)}`
      );
      const data = (await res.json()) as CompareSpeciesResponse & { error?: string };
      if (!res.ok || !data.ok || !data.profile) {
        setSearchError(data.error || `Could not retrieve botanical profile for "${trimmed}".`);
        return;
      }

      const incoming = data.profile;
      const incomingKey = incoming.taxonomy.canonicalName.toLowerCase();

      setProfiles((prev) => {
        // Avoid duplicates
        const existingIdx = prev.findIndex(
          (p) => p.taxonomy.canonicalName.toLowerCase() === incomingKey
        );

        if (replacingIndex !== null && prev[replacingIndex]) {
          if (existingIdx >= 0 && existingIdx !== replacingIndex) {
            return prev;
          }
          const copy = [...prev];
          copy[replacingIndex] = incoming;
          return copy;
        }

        if (existingIdx >= 0) {
          const copy = [...prev];
          copy[existingIdx] = incoming;
          return copy;
        }

        if (prev.length >= MAX_COMPARE_SPECIES) {
          return [...prev.slice(0, MAX_COMPARE_SPECIES - 1), incoming];
        }
        return [...prev, incoming];
      });

      setReplacingIndex(null);
      setQuery('');
      setSearchResults([]);
    } catch {
      setSearchError(`Network error retrieving "${trimmed}".`);
    } finally {
      setLoadingSpeciesName(null);
    }
  };

  const handleLoadQuickPair = async (pair: [string, string]) => {
    setLoadingSpeciesName(pair.join(' & '));
    setSearchError(null);
    try {
      const res = await fetch(
        `/api/compare/species?names=${encodeURIComponent(pair.join(','))}`
      );
      const data = (await res.json()) as {
        ok?: boolean;
        profiles?: BotanicalProfile[];
        error?: string;
      };
      if (!res.ok || !data.ok || !Array.isArray(data.profiles)) {
        setSearchError(data.error || 'Could not retrieve species comparison pair.');
        return;
      }
      setProfiles(data.profiles.slice(0, MAX_COMPARE_SPECIES));
      setReplacingIndex(null);
    } catch {
      setSearchError('Network error retrieving comparison pair.');
    } finally {
      setLoadingSpeciesName(null);
    }
  };

  const removeSlot = (canonicalName: string) => {
    setProfiles((prev) =>
      prev.filter(
        (p) => p.taxonomy.canonicalName.toLowerCase() !== canonicalName.toLowerCase()
      )
    );
    setReplacingIndex(null);
  };

  const startReplaceSlot = (idx: number) => {
    setReplacingIndex(idx);
    searchInputRef.current?.focus();
    searchInputRef.current?.scrollIntoView({ behavior: 'smooth', block: 'center' });
  };

  // Group trait rows by section
  const sections = Array.from(new Set(COMPARISON_TRAIT_ROWS.map((r) => r.section)));

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <header className="bg-[#FAF9F4] dark:bg-[#19382B] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/20 p-5 sm:p-6">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div className="space-y-1.5 max-w-3xl">
            <div className="flex items-center gap-2 text-[11px] font-semibold uppercase tracking-widest text-[#987453] dark:text-[#BBC4A6]">
              <GitCompare className="w-3.5 h-3.5" />
              <span>Side-by-Side External Botanical Matrix</span>
            </div>
            <h1 className="font-editorial text-2xl sm:text-3xl font-bold text-[#19382B] dark:text-[#F3F1E8]">
              Compare Species
            </h1>
            <p className="text-sm text-[#42684D] dark:text-[#BBC4A6] leading-relaxed">
              Search and select two to four species using scientific names, English common names, or
              Bangla names (<span className="font-bangla">শাল, সেগুন, সুন্দরী</span>). Traits are fetched live from external botanical registries and identification results, with undocumented fields clearly marked.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={() => navigate('/identify')}
              className="inline-flex items-center gap-2 px-3.5 min-h-[40px] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/30 bg-[#F3F1E8] dark:bg-[#142D22] text-xs font-semibold text-[#19382B] dark:text-[#F3F1E8] hover:border-[#42684D] cursor-pointer"
            >
              <Microscope className="w-4 h-4 text-[#42684D] dark:text-[#8A9C74]" />
              <span>Identify a Plant</span>
            </button>
          </div>
        </div>
      </header>

      {/* External Species Search & Selected Slots */}
      <section className="bg-[#FAF9F4] dark:bg-[#19382B] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/20 p-5 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <label
            htmlFor="species-compare-search"
            className="text-xs font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]"
          >
            {replacingIndex !== null && profiles[replacingIndex]
              ? `Replacing "${profiles[replacingIndex].taxonomy.canonicalName}" — Search New Species`
              : `Add Species to Comparison (${profiles.length} / ${MAX_COMPARE_SPECIES} Selected)`}
          </label>
          {replacingIndex !== null && (
            <button
              type="button"
              onClick={() => setReplacingIndex(null)}
              className="text-xs font-medium text-[#987453] hover:text-[#19382B] dark:text-[#BBC4A6] cursor-pointer"
            >
              Cancel Replace
            </button>
          )}
        </div>

        <div className="relative">
          <Search className="w-4 h-4 text-[#42684D] dark:text-[#8A9C74] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            ref={searchInputRef}
            id="species-compare-search"
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search scientific, English, or Bangla name (e.g. Shorea robusta, Teak, শাল, সুন্দরী)..."
            className="w-full h-11 pl-10 pr-10 rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/25 bg-[#F3F1E8] dark:bg-[#142D22] text-sm text-[#19382B] dark:text-[#F3F1E8] placeholder:text-[#42684D]/70 dark:placeholder:text-[#BBC4A6]/60 focus:outline-hidden focus:ring-2 focus:ring-[#42684D]"
          />
          {isSearching && (
            <Loader2 className="w-4 h-4 text-[#42684D] animate-spin absolute right-3.5 top-1/2 -translate-y-1/2" />
          )}
        </div>

        {searchError && (
          <div
            role="alert"
            className="p-3 rounded-md bg-[#FEE2E2]/80 dark:bg-[#7F1D1D]/40 border border-[#991B1B]/40 text-xs text-[#991B1B] dark:text-[#FECACA] flex items-center gap-2"
          >
            <AlertTriangle className="w-4 h-4 shrink-0" />
            <span>{searchError}</span>
          </div>
        )}

        {/* Live Search Results Dropdown */}
        {searchResults.length > 0 && (
          <div className="rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/25 bg-[#F3F1E8] dark:bg-[#142D22] divide-y divide-[#BBC4A6]/40 dark:divide-[#BBC4A6]/15">
            {searchResults.map((item) => {
              const alreadyAdded = profiles.some(
                (p) =>
                  p.taxonomy.canonicalName.toLowerCase() === item.canonicalName.toLowerCase()
              );
              const isLoadingThis = loadingSpeciesName === item.canonicalName;
              return (
                <div
                  key={item.canonicalName}
                  className="p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2.5"
                >
                  <div className="min-w-0 space-y-0.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="italic font-semibold text-sm text-[#19382B] dark:text-[#F3F1E8]">
                        {item.canonicalName}
                      </span>
                      {item.family && (
                        <span className="text-[11px] font-medium text-[#987453] dark:text-[#BBC4A6]">
                          · {item.family}
                        </span>
                      )}
                      {item.isSynonymResolved && (
                        <span className="text-[11px] text-[#42684D] dark:text-[#8A9C74]">
                          (Synonym resolved from {item.matchedQueryName})
                        </span>
                      )}
                    </div>
                    <div className="text-xs text-[#42684D] dark:text-[#BBC4A6]">
                      {[
                        item.englishNames.length > 0
                          ? `EN: ${item.englishNames.join(', ')}`
                          : null,
                        item.banglaNames.length > 0
                          ? `BN: ${item.banglaNames.join(', ')}`
                          : null,
                      ]
                        .filter(Boolean)
                        .join(' · ') || `Source: ${item.sourceLabel}`}
                    </div>
                  </div>

                  <button
                    type="button"
                    disabled={Boolean(loadingSpeciesName) || (alreadyAdded && replacingIndex === null)}
                    onClick={() => fetchAndSelectSpecies(item.canonicalName)}
                    className="inline-flex items-center justify-center gap-1.5 px-3.5 min-h-[36px] rounded-md text-xs font-semibold bg-[#19382B] hover:bg-[#42684D] dark:bg-[#42684D] dark:hover:bg-[#8A9C74] text-[#F3F1E8] disabled:opacity-50 cursor-pointer shrink-0"
                  >
                    {isLoadingThis ? (
                      <Loader2 className="w-3.5 h-3.5 animate-spin" />
                    ) : alreadyAdded ? (
                      <Check className="w-3.5 h-3.5" />
                    ) : (
                      <Plus className="w-3.5 h-3.5" />
                    )}
                    <span>
                      {alreadyAdded
                        ? 'Already Selected'
                        : replacingIndex !== null
                        ? 'Replace Slot'
                        : 'Select Species'}
                    </span>
                  </button>
                </div>
              );
            })}
          </div>
        )}

        {/* Loading feedback when fetching a profile */}
        {loadingSpeciesName && (
          <div className="p-3 rounded-md bg-[#EAE7DA] dark:bg-[#142D22] text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] flex items-center gap-2">
            <Loader2 className="w-4 h-4 animate-spin text-[#42684D]" />
            <span>
              Fetching verified taxonomy, morphology, Bangladesh occurrence &amp; conservation status
              for <strong>{loadingSpeciesName}</strong>...
            </span>
          </div>
        )}

        {/* Selected Species Slots */}
        {profiles.length > 0 ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 pt-1">
            {profiles.map((prof, idx) => (
              <div
                key={prof.taxonomy.canonicalName}
                className={`p-3 rounded-lg border flex flex-col justify-between gap-2 ${
                  replacingIndex === idx
                    ? 'border-[#19382B] bg-[#EAE7DA] dark:bg-[#142D22] dark:border-[#8A9C74]'
                    : 'border-[#BBC4A6] dark:border-[#BBC4A6]/25 bg-[#F3F1E8] dark:bg-[#142D22]'
                }`}
              >
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <div className="italic font-semibold text-sm text-[#19382B] dark:text-[#F3F1E8] leading-snug">
                      {prof.taxonomy.canonicalName}
                    </div>
                    <button
                      type="button"
                      onClick={() => removeSlot(prof.taxonomy.canonicalName)}
                      aria-label={`Remove ${prof.taxonomy.canonicalName}`}
                      className="p-1 text-[#42684D] dark:text-[#BBC4A6] hover:text-[#991B1B] cursor-pointer shrink-0"
                    >
                      <X className="w-3.5 h-3.5" />
                    </button>
                  </div>
                  <div className="text-[11px] text-[#987453] dark:text-[#BBC4A6] mt-0.5">
                    {prof.taxonomy.family || 'Family undocumented'}
                  </div>
                  {prof.names.englishNames[0] && (
                    <div className="text-xs text-[#42684D] dark:text-[#BBC4A6] truncate mt-1">
                      {prof.names.englishNames[0]}
                    </div>
                  )}
                </div>

                <button
                  type="button"
                  onClick={() => startReplaceSlot(idx)}
                  className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#42684D] dark:text-[#8A9C74] hover:text-[#19382B] dark:hover:text-[#F3F1E8] cursor-pointer self-start"
                >
                  <RefreshCw className="w-3 h-3" />
                  <span>Replace</span>
                </button>
              </div>
            ))}
          </div>
        ) : (
          <div className="p-4 rounded-lg bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/60 dark:border-[#BBC4A6]/15 space-y-2.5">
            <div className="text-xs font-medium text-[#19382B] dark:text-[#F3F1E8]">
              Search above to add species, or load a live comparison example fetched directly from
              external registries:
            </div>
            <div className="flex flex-wrap gap-2">
              {QUICK_STARTERS.map((starter) => (
                <button
                  key={starter.label}
                  type="button"
                  disabled={Boolean(loadingSpeciesName)}
                  onClick={() => handleLoadQuickPair(starter.species)}
                  className="px-3 min-h-[36px] rounded-md border border-[#BBC4A6] dark:border-[#BBC4A6]/30 bg-[#FAF9F4] dark:bg-[#19382B] hover:border-[#42684D] text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] cursor-pointer disabled:opacity-50"
                >
                  {starter.label}
                </button>
              ))}
            </div>
          </div>
        )}
      </section>

      {/* Side-by-Side Comparison Matrix */}
      {profiles.length === 1 && (
        <div className="p-4 rounded-lg bg-[#FEF3C7]/70 dark:bg-[#78350F]/30 border border-[#987453]/40 text-xs text-[#92400E] dark:text-[#FDE68A]">
          Select at least <strong>one more species</strong> above to begin side-by-side comparison.
        </div>
      )}

      {profiles.length >= 2 && (
        <section className="bg-[#FAF9F4] dark:bg-[#19382B] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/20 p-4 sm:p-5 space-y-4">
          {/* Matrix Action Bar */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-[#BBC4A6]/60 dark:border-[#BBC4A6]/15">
            <label className="inline-flex items-center gap-2 text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] cursor-pointer select-none">
              <input
                type="checkbox"
                checked={showDiffOnly}
                onChange={(e) => setShowDiffOnly(e.target.checked)}
                className="w-4 h-4 rounded-xs accent-[#19382B]"
              />
              <span>Show Differing Characteristics Only</span>
            </label>

            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={() => downloadComparisonCsv(profiles)}
                className="inline-flex items-center gap-1.5 px-3 min-h-[38px] rounded-md border border-[#BBC4A6] dark:border-[#BBC4A6]/30 bg-[#F3F1E8] dark:bg-[#142D22] hover:border-[#42684D] text-xs font-semibold text-[#19382B] dark:text-[#F3F1E8] cursor-pointer"
              >
                <FileSpreadsheet className="w-3.5 h-3.5 text-[#42684D] dark:text-[#8A9C74]" />
                <span>Download CSV</span>
              </button>
              <button
                type="button"
                onClick={() => downloadComparisonPdf(profiles)}
                className="inline-flex items-center gap-1.5 px-3 min-h-[38px] rounded-md bg-[#19382B] hover:bg-[#42684D] dark:bg-[#42684D] dark:hover:bg-[#8A9C74] text-xs font-semibold text-[#F3F1E8] cursor-pointer"
              >
                <Download className="w-3.5 h-3.5" />
                <span>Download PDF Report</span>
              </button>
            </div>
          </div>

          {/* Mobile Stacked Trait Cards */}
          <div className="md:hidden space-y-4">
            {sections.map((sectionName) => {
              const sectionRows = COMPARISON_TRAIT_ROWS.filter(
                (row) => row.section === sectionName
              ).filter((row) => {
                if (!showDiffOnly) return true;
                const status = evaluateRowComparison(
                  profiles.map((p) => row.getValue(p))
                );
                return status !== 'similar';
              });

              if (sectionRows.length === 0) return null;

              return (
                <div key={`mobile-${sectionName}`} className="space-y-2.5">
                  <div className="py-1.5 px-3 rounded-md bg-[#EAE7DA] dark:bg-[#142D22] text-[11px] font-bold uppercase tracking-widest text-[#19382B] dark:text-[#F3F1E8]">
                    {sectionName}
                  </div>
                  {sectionRows.map((row) => {
                    const values = profiles.map((p) => row.getValue(p));
                    const status = evaluateRowComparison(values);
                    return (
                      <div
                        key={`mobile-${row.id}`}
                        className="p-3 rounded-lg bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20 space-y-2"
                      >
                        <div className="flex items-center justify-between gap-2 border-b border-[#BBC4A6]/40 dark:border-[#BBC4A6]/15 pb-1.5">
                          <span className="text-xs font-semibold text-[#19382B] dark:text-[#F3F1E8]">
                            {row.label}
                          </span>
                          <span className="font-mono text-[10px] font-semibold">
                            {status === 'differs' ? (
                              <span className="text-[#92400E] dark:text-[#FDE68A]">Differs</span>
                            ) : status === 'similar' ? (
                              <span className="text-[#065F46] dark:text-[#A7F3D0]">Similar</span>
                            ) : (
                              <span className="text-[#42684D] dark:text-[#BBC4A6]">Partial</span>
                            )}
                          </span>
                        </div>
                        <div className="space-y-1.5">
                          {profiles.map((p, idx) => (
                            <div key={`${row.id}-mob-${idx}`} className="text-xs">
                              <div className="italic font-semibold text-[#42684D] dark:text-[#BBC4A6]">
                                {p.taxonomy.canonicalName}
                              </div>
                              <div className="text-[#19382B] dark:text-[#F3F1E8] leading-snug">
                                {values[idx] || (
                                  <span className="italic text-[#987453] dark:text-[#BBC4A6]/70">
                                    Not documented in retrieved sources
                                  </span>
                                )}
                              </div>
                            </div>
                          ))}
                        </div>
                      </div>
                    );
                  })}
                </div>
              );
            })}
          </div>

          {/* Desktop & Tablet Responsive Table */}
          <div className="hidden md:block overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs min-w-[680px]">
              <thead>
                <tr className="border-b-2 border-[#BBC4A6] dark:border-[#BBC4A6]/30">
                  <th className="py-3 pr-3 w-48 font-semibold uppercase tracking-wider text-[11px] text-[#987453] dark:text-[#BBC4A6] align-bottom">
                    Characteristic
                  </th>
                  <th className="py-3 px-2 w-24 font-semibold uppercase tracking-wider text-[11px] text-[#987453] dark:text-[#BBC4A6] align-bottom">
                    Match
                  </th>
                  {profiles.map((p) => (
                    <th
                      key={p.taxonomy.canonicalName}
                      className="py-3 px-3 align-bottom min-w-[200px]"
                    >
                      <div className="font-editorial text-sm font-bold italic text-[#19382B] dark:text-[#F3F1E8]">
                        {p.taxonomy.canonicalName}
                      </div>
                      <div className="text-[11px] font-normal text-[#42684D] dark:text-[#BBC4A6]">
                        {p.taxonomy.family || 'Family undocumented'}
                      </div>
                    </th>
                  ))}
                </tr>
              </thead>

              <tbody>
                {sections.map((sectionName) => {
                  const sectionRows = COMPARISON_TRAIT_ROWS.filter(
                    (row) => row.section === sectionName
                  ).filter((row) => {
                    if (!showDiffOnly) return true;
                    const status = evaluateRowComparison(
                      profiles.map((p) => row.getValue(p))
                    );
                    return status !== 'similar';
                  });

                  if (sectionRows.length === 0) return null;

                  return (
                    <React.Fragment key={sectionName}>
                      <tr className="bg-[#EAE7DA]/80 dark:bg-[#142D22] border-y border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20">
                        <td
                          colSpan={2 + profiles.length}
                          className="py-2 px-3 text-[11px] font-bold uppercase tracking-widest text-[#19382B] dark:text-[#F3F1E8]"
                        >
                          {sectionName}
                        </td>
                      </tr>

                      {sectionRows.map((row) => {
                        const values = profiles.map((p) => row.getValue(p));
                        const status = evaluateRowComparison(values);
                        return (
                          <tr
                            key={row.id}
                            className={`border-b border-[#BBC4A6]/45 dark:border-[#BBC4A6]/15 align-top ${
                              status === 'differs'
                                ? 'bg-[#FEF3C7]/25 dark:bg-[#78350F]/10'
                                : status === 'similar'
                                ? 'bg-[#D1FAE5]/20 dark:bg-[#064E3B]/10'
                                : ''
                            }`}
                          >
                            <td className="py-2.5 pr-3 font-semibold text-[#19382B] dark:text-[#F3F1E8]">
                              {row.label}
                            </td>
                            <td className="py-2.5 px-2 font-mono text-[11px]">
                              {status === 'differs' ? (
                                <span className="text-[#92400E] dark:text-[#FDE68A] font-semibold">
                                  Differs
                                </span>
                              ) : status === 'similar' ? (
                                <span className="text-[#065F46] dark:text-[#A7F3D0] font-semibold">
                                  Similar
                                </span>
                              ) : (
                                <span className="text-[#42684D] dark:text-[#BBC4A6]">
                                  Partial
                                </span>
                              )}
                            </td>
                            {values.map((val, colIdx) => (
                              <td
                                key={`${row.id}-${colIdx}`}
                                className="py-2.5 px-3 text-[#19382B] dark:text-[#F3F1E8] leading-relaxed"
                              >
                                {val ? (
                                  val
                                ) : (
                                  <span className="italic text-[#987453] dark:text-[#BBC4A6]/70">
                                    Not documented in retrieved sources
                                  </span>
                                )}
                              </td>
                            ))}
                          </tr>
                        );
                      })}
                    </React.Fragment>
                  );
                })}
              </tbody>
            </table>
          </div>

          {/* Per-Species Authoritative Source Links */}
          <div className="pt-3 border-t border-[#BBC4A6]/50 dark:border-[#BBC4A6]/15 space-y-2.5">
            <h3 className="text-xs font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
              Source Verification &amp; External References
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
              {profiles.map((prof) => (
                <div
                  key={prof.taxonomy.canonicalName}
                  className="p-3 rounded-md bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20 space-y-1.5"
                >
                  <div className="italic font-semibold text-xs text-[#19382B] dark:text-[#F3F1E8]">
                    {prof.taxonomy.canonicalName}
                  </div>
                  <ul className="space-y-1">
                    {prof.sources.map((src) => (
                      <li key={src.id}>
                        <a
                          href={src.url}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="inline-flex items-center gap-1 text-[11px] text-[#42684D] dark:text-[#BBC4A6] hover:text-[#19382B] dark:hover:text-[#F3F1E8]"
                        >
                          <ExternalLink className="w-3 h-3 shrink-0 text-[#987453]" />
                          <span className="truncate">{src.name}</span>
                        </a>
                      </li>
                    ))}
                  </ul>
                </div>
              ))}
            </div>
          </div>
        </section>
      )}
    </div>
  );
};
