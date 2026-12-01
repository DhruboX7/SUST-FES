import React, { useState, useEffect, useRef } from 'react';
import type {
  BotanicalOrgan,
  BotanicalProfile,
  CertaintyLevel,
  HealthApiResponse,
  IdentifyApiResponse,
} from '../types/botanical';
import {
  getApiBaseUrl,
  isNativeAppMissingApiBase,
  normalizeApiBaseUrl,
  resolveApiUrl,
  saveApiBaseUrl,
} from '../utils/apiConfig';
import {
  Camera,
  Upload,
  X,
  Microscope,
  AlertTriangle,
  ExternalLink,
  Sparkles,
  Leaf,
  MapPin,
  Info,
  Loader2,
  Trees,
} from 'lucide-react';

interface SelectedPhoto {
  id: string;
  file: File;
  previewUrl: string;
  organ: BotanicalOrgan;
}

const ORGAN_OPTIONS: Array<{ value: BotanicalOrgan; label: string }> = [
  { value: 'auto', label: 'Auto-detect organ' },
  { value: 'leaf', label: 'Leaf (simple or compound)' },
  { value: 'habit', label: 'Whole tree / crown' },
  { value: 'bark', label: 'Bark & trunk' },
  { value: 'flower', label: 'Flower / inflorescence' },
  { value: 'fruit', label: 'Fruit / pod / drupe' },
  { value: 'other', label: 'Seeds, twigs & branches' },
];

const MAX_FILES = 5;
const MAX_FILE_BYTES = 8 * 1024 * 1024;

function certaintyStyles(level: CertaintyLevel): {
  bannerBg: string;
  badgeText: string;
  accentBorder: string;
} {
  switch (level) {
    case 'high':
      return {
        bannerBg: 'bg-[#D1FAE5]/60 dark:bg-[#064E3B]/40',
        badgeText: 'text-[#065F46] dark:text-[#A7F3D0]',
        accentBorder: 'border-[#42684D]',
      };
    case 'moderate':
      return {
        bannerBg: 'bg-[#FEF3C7]/70 dark:bg-[#78350F]/30',
        badgeText: 'text-[#92400E] dark:text-[#FDE68A]',
        accentBorder: 'border-[#987453]',
      };
    case 'low':
    case 'insufficient_evidence':
    default:
      return {
        bannerBg: 'bg-[#FEE2E2]/65 dark:bg-[#7F1D1D]/30',
        badgeText: 'text-[#991B1B] dark:text-[#FECACA]',
        accentBorder: 'border-[#991B1B]/60 dark:border-[#F87171]/50',
      };
  }
}

export const PlantIdentifyView: React.FC = () => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const cameraInputRef = useRef<HTMLInputElement | null>(null);

  const [health, setHealth] = useState<HealthApiResponse | null>(null);
  const [apiBackendUnavailable, setApiBackendUnavailable] = useState(false);
  const [photos, setPhotos] = useState<SelectedPhoto[]>([]);
  const [isDragging, setIsDragging] = useState(false);
  const [validationError, setValidationError] = useState<string | null>(null);
  const [isAnalyzing, setIsAnalyzing] = useState(false);
  const [result, setResult] = useState<IdentifyApiResponse | null>(null);
  const [selectedProfileIdx, setSelectedProfileIdx] = useState(0);
  const [failedThumbUrls, setFailedThumbUrls] = useState<Record<string, boolean>>({});

  const [backendUrlInput, setBackendUrlInput] = useState(() => getApiBaseUrl());
  const [backendUrlStatus, setBackendUrlStatus] = useState<string | null>(null);

  const checkBackendHealth = async () => {
    if (isNativeAppMissingApiBase()) {
      setHealth(null);
      setApiBackendUnavailable(true);
      return false;
    }
    try {
      const res = await fetch(resolveApiUrl('/api/health'));
      const text = await res.text();
      const parsed = text ? (JSON.parse(text) as HealthApiResponse) : null;
      if (res.ok && parsed?.ok) {
        setHealth(parsed);
        setApiBackendUnavailable(false);
        setValidationError(null);
        return true;
      }
      setHealth(null);
      setApiBackendUnavailable(true);
      return false;
    } catch {
      setHealth(null);
      setApiBackendUnavailable(true);
      return false;
    }
  };

  useEffect(() => {
    void checkBackendHealth();
  }, []);

  const handleConnectBackendUrl = async (e: React.FormEvent) => {
    e.preventDefault();
    setBackendUrlStatus(null);
    const trimmed = backendUrlInput.trim();
    if (!trimmed) {
      saveApiBaseUrl('');
      await checkBackendHealth();
      return;
    }
    const normalized = normalizeApiBaseUrl(trimmed);
    if (!normalized) {
      setBackendUrlStatus('Enter a valid http:// or https:// server origin.');
      return;
    }
    saveApiBaseUrl(normalized);
    setBackendUrlInput(normalized);
    const ok = await checkBackendHealth();
    if (!ok) {
      setBackendUrlStatus(`Could not reach ${normalized}/api/health.`);
    } else {
      setBackendUrlStatus(null);
    }
  };

  // Revoke object URLs on unmount
  const photosRef = useRef(photos);
  photosRef.current = photos;
  useEffect(() => {
    return () => {
      photosRef.current.forEach((p) => URL.revokeObjectURL(p.previewUrl));
    };
  }, []);

  const addFiles = (incoming: FileList | File[]) => {
    setValidationError(null);
    const nextList = [...photos];
    const allowedMimes = new Set(['image/jpeg', 'image/jpg', 'image/png', 'image/webp']);

    for (const file of Array.from(incoming)) {
      if (nextList.length >= MAX_FILES) {
        setValidationError(`Maximum ${MAX_FILES} photographs per identification run.`);
        break;
      }
      const mime = file.type.toLowerCase();
      const extMatch = /\.(jpe?g|png|webp)$/i.test(file.name);
      if (!(mime ? allowedMimes.has(mime) : extMatch)) {
        setValidationError(
          `"${file.name}" is not a supported JPEG, PNG, or WebP photograph.`
        );
        continue;
      }
      if (file.size < 512) {
        setValidationError(`"${file.name}" is empty or too small to analyze.`);
        continue;
      }
      if (file.size > MAX_FILE_BYTES) {
        setValidationError(`"${file.name}" exceeds the 8 MB limit per photograph.`);
        continue;
      }
      nextList.push({
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
        file,
        previewUrl: URL.createObjectURL(file),
        organ: 'auto',
      });
    }

    setPhotos(nextList);
  };

  const removePhoto = (id: string) => {
    setPhotos((prev) => {
      const target = prev.find((p) => p.id === id);
      if (target) URL.revokeObjectURL(target.previewUrl);
      return prev.filter((p) => p.id !== id);
    });
  };

  const updatePhotoOrgan = (id: string, organ: BotanicalOrgan) => {
    setPhotos((prev) => prev.map((p) => (p.id === id ? { ...p, organ } : p)));
  };

  const clearAllPhotos = () => {
    photos.forEach((p) => URL.revokeObjectURL(p.previewUrl));
    setPhotos([]);
    setResult(null);
    setValidationError(null);
    setSelectedProfileIdx(0);
  };

  const handleIdentify = async () => {
    if (photos.length === 0) {
      setValidationError('Upload at least one plant photograph to begin identification.');
      return;
    }

    setIsAnalyzing(true);
    setValidationError(null);
    setResult(null);
    setSelectedProfileIdx(0);

    try {
      const formData = new FormData();
      photos.forEach((p) => {
        formData.append('images', p.file);
        formData.append('organs', p.organ);
      });

      if (isNativeAppMissingApiBase()) {
        setApiBackendUnavailable(true);
        setValidationError(
          'This Android build was packaged without VITE_API_BASE_URL. Rebuild with VITE_API_BASE_URL pointing to your hosted SUST FES Node server to identify plants.'
        );
        return;
      }

      const res = await fetch(resolveApiUrl('/api/identify'), {
        method: 'POST',
        body: formData,
      });

      const rawBody = await res.text();
      let data: (IdentifyApiResponse & { error?: string }) | null = null;
      try {
        data = rawBody ? JSON.parse(rawBody) : null;
      } catch {
        setApiBackendUnavailable(true);
        setValidationError(
          `The plant identification backend endpoint (/api/identify) returned a non-JSON response (HTTP ${res.status}). Make sure the full-stack Node server is running rather than a static-only preview.`
        );
        return;
      }

      if (!res.ok || !data?.ok) {
        setValidationError(
          data?.error ||
            `Identification request failed (HTTP ${res.status}). Please inspect your images and retry.`
        );
        return;
      }

      setResult(data as IdentifyApiResponse);
    } catch (err) {
      setValidationError(
        err instanceof Error
          ? err.message
          : 'Network error communicating with identification server.'
      );
    } finally {
      setIsAnalyzing(false);
    }
  };

  const availableProfiles: BotanicalProfile[] = result
    ? [result.primaryProfile, ...result.alternateProfiles].filter(
        (p): p is BotanicalProfile => Boolean(p)
      )
    : [];
  const activeProfile = availableProfiles[selectedProfileIdx] || null;

  const anyVisionConfigured =
    health && (health.providers.plantnet || health.providers.plantid || health.providers.inaturalistCv);

  return (
    <div className="space-y-6">
      {/* Header */}
      <header className="bg-[#FAF9F4] dark:bg-[#19382B] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/20 p-5 sm:p-6">
        <div className="space-y-1.5 max-w-3xl">
          <div className="flex items-center gap-2 text-[11px] font-semibold uppercase tracking-widest text-[#987453] dark:text-[#BBC4A6]">
            <Microscope className="w-3.5 h-3.5" />
            <span>Multi-Provider Visual Determination &amp; Taxonomic Verification</span>
          </div>
          <h1 className="font-editorial text-2xl sm:text-3xl font-bold text-[#19382B] dark:text-[#F3F1E8]">
            Identify a Plant
          </h1>
          <p className="text-sm text-[#42684D] dark:text-[#BBC4A6] leading-relaxed">
            Upload one or multiple field photographs of leaves (simple or compound), whole trees,
            bark, flowers, fruits, seeds, or twigs. Identifications are cross-verified across
            external taxonomic and Bangladesh occurrence registries without inventing missing traits.
          </p>
        </div>

        {apiBackendUnavailable && (
          <div className="mt-4 p-3.5 rounded-lg bg-[#FEE2E2]/80 dark:bg-[#7F1D1D]/40 border border-[#991B1B]/40 space-y-2.5 text-xs text-[#991B1B] dark:text-[#FECACA]">
            <div className="flex items-start gap-2.5">
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
              <div>
                <strong>Identification Backend Offline on This Host:</strong> The server endpoint{' '}
                <code className="font-mono px-1 bg-[#FAF9F4]/60 dark:bg-[#142D22] rounded-xs">
                  /api/identify
                </code>{' '}
                is unavailable on this origin (for example on GitHub Pages, static-only previews, or an Android build without{' '}
                <code className="font-mono">VITE_API_BASE_URL</code>). Run the full-stack server (
                <code className="font-mono">npm run dev</code> / <code className="font-mono">npm start</code> / Vercel) or connect a hosted SUST FES backend URL below.
              </div>
            </div>
            <form onSubmit={handleConnectBackendUrl} className="flex flex-col sm:flex-row gap-2 pl-6">
              <input
                type="url"
                value={backendUrlInput}
                onChange={(e) => setBackendUrlInput(e.target.value)}
                placeholder="https://your-sust-fes-server.example.com"
                aria-label="Hosted backend server URL"
                className="flex-1 min-w-0 h-9 px-2.5 rounded-md border border-[#991B1B]/40 dark:border-[#FECACA]/30 bg-[#FAF9F4] dark:bg-[#142D22] text-[#19382B] dark:text-[#F3F1E8] font-mono text-xs"
              />
              <button
                type="submit"
                className="px-3.5 h-9 rounded-md bg-[#19382B] hover:bg-[#42684D] text-[#F3F1E8] text-xs font-semibold cursor-pointer shrink-0"
              >
                Connect Server
              </button>
            </form>
            {backendUrlStatus && (
              <div className="pl-6 text-[11px] font-medium">{backendUrlStatus}</div>
            )}
          </div>
        )}

        {/* Live Provider & Verification Status Strip */}
        {health && (
          <div className="mt-4 pt-3.5 border-t border-[#BBC4A6]/50 dark:border-[#BBC4A6]/15 flex flex-wrap items-center gap-x-5 gap-y-2 text-[11px] text-[#42684D] dark:text-[#BBC4A6]">
            <span className="font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
              Vision APIs:
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span
                className={`w-2 h-2 rounded-full ${
                  health.providers.plantnet ? 'bg-[#42684D]' : 'bg-[#987453]/60'
                }`}
              />
              Pl@ntNet ({health.providers.plantnet ? 'Ready' : 'Needs API Key'})
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span
                className={`w-2 h-2 rounded-full ${
                  health.providers.plantid ? 'bg-[#42684D]' : 'bg-[#987453]/60'
                }`}
              />
              Plant.id ({health.providers.plantid ? 'Ready' : 'Needs API Key'})
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span
                className={`w-2 h-2 rounded-full ${
                  health.providers.inaturalistCv ? 'bg-[#42684D]' : 'bg-[#987453]/60'
                }`}
              />
              iNaturalist CV ({health.providers.inaturalistCv ? 'Ready' : 'Needs Token'})
            </span>
            <span className="hidden sm:inline text-[#BBC4A6]">·</span>
            <span>
              Botanical Verification: <strong className="font-medium text-[#19382B] dark:text-[#F3F1E8]">GBIF, WFO, iNaturalist BD, Wikidata</strong>
            </span>
          </div>
        )}

        {health && !anyVisionConfigured && (
          <div className="mt-3 p-3 rounded-lg bg-[#FEF3C7]/75 dark:bg-[#78350F]/35 border border-[#987453]/40 flex items-start gap-2.5 text-xs text-[#92400E] dark:text-[#FDE68A]">
            <Info className="w-4 h-4 shrink-0 mt-0.5" />
            <div>
              <strong>Server API Keys Required for Image Identification:</strong> Set{' '}
              <code className="font-mono px-1 bg-[#FAF9F4]/60 dark:bg-[#142D22] rounded-xs">
                PLANTNET_API_KEY
              </code>
              ,{' '}
              <code className="font-mono px-1 bg-[#FAF9F4]/60 dark:bg-[#142D22] rounded-xs">
                PLANT_ID_API_KEY
              </code>
              , or{' '}
              <code className="font-mono px-1 bg-[#FAF9F4]/60 dark:bg-[#142D22] rounded-xs">
                INATURALIST_API_TOKEN
              </code>{' '}
              on the server environment. No simulated or fake plant identification results are
              ever fabricated when credentials are absent.
            </div>
          </div>
        )}
      </header>

      {/* Multi-Photo Upload Workspace */}
      <section className="bg-[#FAF9F4] dark:bg-[#19382B] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/20 p-5 space-y-4">
        <div
          onDragOver={(e) => {
            e.preventDefault();
            setIsDragging(true);
          }}
          onDragLeave={() => setIsDragging(false)}
          onDrop={(e) => {
            e.preventDefault();
            setIsDragging(false);
            if (e.dataTransfer.files?.length) {
              addFiles(e.dataTransfer.files);
            }
          }}
          className={`rounded-lg border-2 border-dashed p-6 sm:p-8 text-center transition-colors ${
            isDragging
              ? 'border-[#19382B] bg-[#EAE7DA]/70 dark:border-[#8A9C74] dark:bg-[#142D22]'
              : 'border-[#BBC4A6] dark:border-[#BBC4A6]/30 bg-[#F3F1E8]/60 dark:bg-[#142D22]/50'
          }`}
        >
          <input
            ref={fileInputRef}
            type="file"
            accept="image/jpeg,image/png,image/webp"
            multiple
            className="hidden"
            onChange={(e) => {
              if (e.target.files?.length) addFiles(e.target.files);
              e.target.value = '';
            }}
          />
          <input
            ref={cameraInputRef}
            type="file"
            accept="image/jpeg,image/png,image/webp"
            capture="environment"
            className="hidden"
            onChange={(e) => {
              if (e.target.files?.length) addFiles(e.target.files);
              e.target.value = '';
            }}
          />

          <div className="max-w-xl mx-auto space-y-3">
            <div className="w-11 h-11 rounded-full mx-auto bg-[#EAE7DA] dark:bg-[#19382B] border border-[#BBC4A6] dark:border-[#BBC4A6]/25 flex items-center justify-center text-[#19382B] dark:text-[#BBC4A6]">
              <Upload className="w-5 h-5" />
            </div>
            <div>
              <h2 className="font-editorial text-lg font-semibold text-[#19382B] dark:text-[#F3F1E8]">
                Drop botanical photographs here (up to {MAX_FILES} photos)
              </h2>
              <p className="text-xs text-[#42684D] dark:text-[#BBC4A6] mt-1">
                JPEG, PNG, or WebP (max 8 MB each). Combining multiple organs—e.g. a leaf shot plus
                bark, flower, fruit, seed, twig, or whole tree silhouette—improves diagnostic clarity.
              </p>
            </div>

            <div className="flex flex-wrap items-center justify-center gap-2.5 pt-1">
              <button
                type="button"
                onClick={() => fileInputRef.current?.click()}
                className="inline-flex items-center gap-2 px-4 min-h-[42px] rounded-lg bg-[#19382B] hover:bg-[#42684D] dark:bg-[#42684D] dark:hover:bg-[#8A9C74] dark:hover:text-[#11261D] text-[#F3F1E8] text-xs font-semibold transition-colors cursor-pointer"
              >
                <Upload className="w-4 h-4" />
                <span>Browse Files</span>
              </button>

              <button
                type="button"
                onClick={() => cameraInputRef.current?.click()}
                className="inline-flex items-center gap-2 px-4 min-h-[42px] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/30 bg-[#FAF9F4] dark:bg-[#19382B] text-[#19382B] dark:text-[#F3F1E8] hover:border-[#42684D] text-xs font-semibold transition-colors cursor-pointer"
              >
                <Camera className="w-4 h-4 text-[#42684D] dark:text-[#8A9C74]" />
                <span>Use Camera</span>
              </button>
            </div>
          </div>
        </div>

        {/* Validation / Error Banner */}
        {validationError && (
          <div
            role="alert"
            className="p-3.5 rounded-lg bg-[#FEE2E2]/80 dark:bg-[#7F1D1D]/40 border border-[#991B1B]/40 text-xs text-[#991B1B] dark:text-[#FECACA] flex items-start gap-2.5"
          >
            <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
            <span>{validationError}</span>
          </div>
        )}

        {/* Selected Photographs Preview Grid + Organ Selector */}
        {photos.length > 0 && (
          <div className="space-y-3">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-semibold text-[#19382B] dark:text-[#F3F1E8] tabular-nums">
                Selected Photographs ({photos.length} / {MAX_FILES})
              </span>
              <button
                type="button"
                onClick={clearAllPhotos}
                disabled={isAnalyzing}
                className="text-xs font-medium text-[#987453] hover:text-[#19382B] dark:text-[#BBC4A6] dark:hover:text-[#F3F1E8] cursor-pointer disabled:opacity-50"
              >
                Clear All
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
              {photos.map((photo, idx) => (
                <div
                  key={photo.id}
                  className="flex gap-3 p-2.5 rounded-lg bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/80 dark:border-[#BBC4A6]/20"
                >
                  <img
                    src={photo.previewUrl}
                    alt={`Specimen upload ${idx + 1}`}
                    className="w-20 h-20 object-cover rounded-md shrink-0 border border-[#BBC4A6]/60"
                  />
                  <div className="flex-1 min-w-0 flex flex-col justify-between gap-1.5">
                    <div className="flex items-start justify-between gap-1">
                      <span className="text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] truncate">
                        {photo.file.name}
                      </span>
                      <button
                        type="button"
                        onClick={() => removePhoto(photo.id)}
                        aria-label={`Remove ${photo.file.name}`}
                        className="p-1 rounded-sm text-[#42684D] dark:text-[#BBC4A6] hover:bg-[#EAE7DA] dark:hover:bg-[#19382B] cursor-pointer shrink-0"
                      >
                        <X className="w-3.5 h-3.5" />
                      </button>
                    </div>
                    <div className="text-[11px] font-mono tabular-nums text-[#42684D] dark:text-[#8A9C74]">
                      {(photo.file.size / 1024).toFixed(0)} KB
                    </div>
                    <select
                      aria-label={`Organ pictured in ${photo.file.name}`}
                      value={photo.organ}
                      onChange={(e) => updatePhotoOrgan(photo.id, e.target.value as BotanicalOrgan)}
                      className="w-full h-8 px-2 text-xs rounded-md border border-[#BBC4A6] dark:border-[#BBC4A6]/25 bg-[#FAF9F4] dark:bg-[#19382B] text-[#19382B] dark:text-[#F3F1E8]"
                    >
                      {ORGAN_OPTIONS.map((opt) => (
                        <option key={opt.value} value={opt.value}>
                          {opt.label}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
              ))}
            </div>

            <div className="flex flex-wrap items-center justify-end gap-3 pt-2">
              <button
                type="button"
                onClick={handleIdentify}
                disabled={isAnalyzing}
                className="inline-flex items-center justify-center gap-2 px-5 min-h-[44px] rounded-lg bg-[#19382B] hover:bg-[#42684D] dark:bg-[#42684D] dark:hover:bg-[#8A9C74] dark:hover:text-[#11261D] text-[#F3F1E8] text-sm font-semibold transition-colors cursor-pointer disabled:opacity-60"
              >
                {isAnalyzing ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" />
                    <span>Analyzing &amp; Verifying Taxonomy...</span>
                  </>
                ) : (
                  <>
                    <Sparkles className="w-4 h-4" />
                    <span>Identify Plant &amp; Verify Sources</span>
                  </>
                )}
              </button>
            </div>
          </div>
        )}
      </section>

      {/* Results Area */}
      {result && (
        <section className="space-y-5" aria-live="polite">
          {/* 1. Multi-Source Scientific Consensus Summary */}
          {(() => {
            const st = certaintyStyles(result.consensus.certaintyLevel);
            return (
              <div
                className={`rounded-lg border ${st.accentBorder} ${st.bannerBg} p-5 space-y-4`}
              >
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                  <div className="space-y-1">
                    <div className="text-[11px] font-semibold uppercase tracking-widest text-[#42684D] dark:text-[#BBC4A6]">
                      Multi-Source Consensus Assessment
                    </div>
                    <h2 className={`font-editorial text-xl font-bold ${st.badgeText}`}>
                      {result.consensus.certaintyLabel}
                    </h2>
                  </div>
                  <div className="text-xs font-mono tabular-nums text-[#19382B] dark:text-[#F3F1E8]">
                    {result.uploadedImagesCount} photo(s) analyzed
                  </div>
                </div>

                {/* Transparent Reasoning */}
                <ul className="space-y-1.5 text-xs text-[#19382B] dark:text-[#F3F1E8] list-disc pl-5">
                  {result.consensus.reasoning.map((r, i) => (
                    <li key={i} className="leading-relaxed">
                      {r}
                    </li>
                  ))}
                </ul>

                {/* Distinct Certainty Dimensions */}
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 pt-1">
                  <div className="p-3 rounded-md bg-[#FAF9F4]/90 dark:bg-[#19382B]/90 border border-[#BBC4A6]/60 dark:border-[#BBC4A6]/20">
                    <div className="text-[10px] font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                      Native AI Confidence
                    </div>
                    <div className="text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] mt-1 tabular-nums">
                      {result.consensus.aiConfidenceSummary}
                    </div>
                  </div>

                  <div className="p-3 rounded-md bg-[#FAF9F4]/90 dark:bg-[#19382B]/90 border border-[#BBC4A6]/60 dark:border-[#BBC4A6]/20">
                    <div className="text-[10px] font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                      Provider Agreement
                    </div>
                    <div className="text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] mt-1">
                      {result.consensus.providerAgreement.detail}
                    </div>
                  </div>

                  <div className="p-3 rounded-md bg-[#FAF9F4]/90 dark:bg-[#19382B]/90 border border-[#BBC4A6]/60 dark:border-[#BBC4A6]/20">
                    <div className="text-[10px] font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                      Taxonomic Verification
                    </div>
                    <div className="text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] mt-1">
                      {result.consensus.taxonomicVerification.detail}
                    </div>
                  </div>

                  <div className="p-3 rounded-md bg-[#FAF9F4]/90 dark:bg-[#19382B]/90 border border-[#BBC4A6]/60 dark:border-[#BBC4A6]/20">
                    <div className="text-[10px] font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                      Geographic Corroboration
                    </div>
                    <div className="text-xs font-medium text-[#19382B] dark:text-[#F3F1E8] mt-1">
                      {result.consensus.geographicCorroboration.evidenceSummary}
                    </div>
                  </div>
                </div>

                {/* Image Quality / Limitation Request */}
                {result.consensus.imageQualityAdvisory && (
                  <div className="p-3.5 rounded-md bg-[#FAF9F4] dark:bg-[#142D22] border border-[#987453]/60 flex items-start gap-2.5 text-xs text-[#19382B] dark:text-[#F3F1E8]">
                    <Camera className="w-4 h-4 text-[#987453] shrink-0 mt-0.5" />
                    <div>
                      <strong className="font-semibold">Photography Guidance:</strong>{' '}
                      {result.consensus.imageQualityAdvisory}
                    </div>
                  </div>
                )}
              </div>
            );
          })()}

          {/* 2. Provider Diagnostics & Ranked Clusters Table */}
          <div className="bg-[#FAF9F4] dark:bg-[#19382B] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/20 p-5 space-y-4">
            <h3 className="font-editorial text-base font-semibold text-[#19382B] dark:text-[#F3F1E8]">
              Provider Comparison &amp; Synonym Resolution
            </h3>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              {result.providerStatuses.map((ps) => (
                <div
                  key={ps.provider}
                  className="p-3 rounded-md bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20 space-y-1"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-semibold text-[#19382B] dark:text-[#F3F1E8]">
                      {ps.label}
                    </span>
                    <span className="text-[11px] font-mono tabular-nums text-[#42684D] dark:text-[#BBC4A6]">
                      {ps.status === 'success'
                        ? `${ps.candidateCount} match(es) · ${ps.durationMs}ms`
                        : ps.status === 'unconfigured'
                        ? 'Unconfigured'
                        : ps.status}
                    </span>
                  </div>
                  {ps.message && (
                    <p className="text-[11px] text-[#42684D] dark:text-[#BBC4A6] leading-snug">
                      {ps.message}
                    </p>
                  )}
                </div>
              ))}
            </div>

            {result.rankedClusters.length > 0 && (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="border-b border-[#BBC4A6] dark:border-[#BBC4A6]/20 text-[11px] uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                      <th className="py-2 pr-3 font-semibold">Accepted Species</th>
                      <th className="py-2 px-3 font-semibold">Family</th>
                      <th className="py-2 px-3 font-semibold">Provider Native Scores</th>
                      <th className="py-2 pl-3 font-semibold">Taxonomic Notes</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#BBC4A6]/40 dark:divide-[#BBC4A6]/15">
                    {result.rankedClusters.map((cluster, idx) => (
                      <tr
                        key={cluster.canonicalName}
                        onClick={() => {
                          if (idx < availableProfiles.length) setSelectedProfileIdx(idx);
                        }}
                        className={`${
                          idx < availableProfiles.length ? 'cursor-pointer hover:bg-[#EAE7DA]/50 dark:hover:bg-[#142D22]/60' : ''
                        } ${
                          selectedProfileIdx === idx
                            ? 'bg-[#EAE7DA]/60 dark:bg-[#142D22]/80 font-medium'
                            : ''
                        }`}
                      >
                        <td className="py-2.5 pr-3">
                          <span className="italic font-semibold text-[#19382B] dark:text-[#F3F1E8]">
                            {cluster.canonicalName}
                          </span>
                          {cluster.authorship && (
                            <span className="ml-1 text-[11px] text-[#42684D] dark:text-[#BBC4A6]">
                              {cluster.authorship}
                            </span>
                          )}
                        </td>
                        <td className="py-2.5 px-3 text-[#42684D] dark:text-[#BBC4A6]">
                          {cluster.family || '—'}
                        </td>
                        <td className="py-2.5 px-3 font-mono tabular-nums text-[11px] text-[#19382B] dark:text-[#F3F1E8]">
                          {cluster.providerScores
                            .map((s) => `${s.providerLabel}: ${s.confidencePercent}%`)
                            .join(' · ')}
                        </td>
                        <td className="py-2.5 pl-3 text-[11px] text-[#42684D] dark:text-[#BBC4A6]">
                          {cluster.synonymMerged
                            ? `Merged synonyms: ${cluster.rawNamesMatched.join(', ')}`
                            : `Matched as ${cluster.rawNamesMatched[0]}`}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* 3. Candidate Tabs & Full Verified Botanical Profile */}
          {activeProfile && (
            <div className="bg-[#FAF9F4] dark:bg-[#19382B] rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/20 p-5 sm:p-6 space-y-6">
              {availableProfiles.length > 1 && (
                <div className="flex flex-wrap items-center gap-2 pb-4 border-b border-[#BBC4A6]/50 dark:border-[#BBC4A6]/15">
                  <span className="text-[11px] font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6] mr-1">
                    Inspect Candidate:
                  </span>
                  {availableProfiles.map((prof, idx) => (
                    <button
                      key={prof.taxonomy.canonicalName}
                      type="button"
                      onClick={() => setSelectedProfileIdx(idx)}
                      className={`px-3 min-h-[34px] rounded-md text-xs font-medium transition-colors cursor-pointer ${
                        selectedProfileIdx === idx
                          ? 'bg-[#19382B] text-[#F3F1E8] dark:bg-[#42684D]'
                          : 'bg-[#F3F1E8] dark:bg-[#142D22] text-[#19382B] dark:text-[#BBC4A6] border border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20'
                      }`}
                    >
                      <span className="italic">{prof.taxonomy.canonicalName}</span>
                    </button>
                  ))}
                </div>
              )}

              {/* Taxon Hero Header + Compare Action */}
              <div className="flex flex-col md:flex-row gap-5 justify-between items-start">
                <div className="space-y-2 flex-1 min-w-0">
                  <div className="flex flex-wrap items-center gap-2 text-xs text-[#42684D] dark:text-[#BBC4A6]">
                    <span className="font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                      {activeProfile.taxonomy.family || 'Family undocumented'}
                    </span>
                    <span>·</span>
                    <span>Genus: {activeProfile.taxonomy.genus || '—'}</span>
                    <span>·</span>
                    <span>Status: {activeProfile.taxonomy.taxonomicStatus}</span>
                  </div>

                  <h2 className="font-editorial text-2xl sm:text-3xl font-bold text-[#19382B] dark:text-[#F3F1E8]">
                    <span className="italic">{activeProfile.taxonomy.canonicalName}</span>
                    {activeProfile.taxonomy.authorship && (
                      <span className="font-normal text-lg ml-2 text-[#42684D] dark:text-[#BBC4A6]">
                        {activeProfile.taxonomy.authorship}
                      </span>
                    )}
                  </h2>

                  <div className="space-y-1 text-sm text-[#19382B] dark:text-[#F3F1E8]">
                    <div>
                      <span className="font-semibold text-[#42684D] dark:text-[#BBC4A6]">
                        English Names:{' '}
                      </span>
                      {activeProfile.names.englishNames.length > 0
                        ? activeProfile.names.englishNames.join(', ')
                        : 'Not documented in retrieved sources'}
                    </div>
                    <div>
                      <span className="font-semibold text-[#42684D] dark:text-[#BBC4A6]">
                        Bangla Names:{' '}
                      </span>
                      {activeProfile.names.banglaNames.length > 0
                        ? activeProfile.names.banglaNames.join(', ')
                        : 'Not documented in retrieved sources'}
                    </div>
                  </div>

                  {activeProfile.taxonomy.synonyms.length > 0 && (
                    <div className="text-xs text-[#42684D] dark:text-[#BBC4A6] pt-1">
                      <span className="font-semibold text-[#19382B] dark:text-[#F3F1E8]">
                        Taxonomic Synonyms:{' '}
                      </span>
                      <span className="italic">
                        {activeProfile.taxonomy.synonyms.slice(0, 6).join('; ')}
                      </span>
                    </div>
                  )}
                </div>

                {/* Verified Reference Specimen Image */}
                {activeProfile.media.primaryImageUrl &&
                  !failedThumbUrls[activeProfile.media.primaryImageUrl] && (
                    <div className="w-full md:w-56 shrink-0 space-y-1.5">
                      <img
                        src={activeProfile.media.primaryImageUrl}
                        alt={activeProfile.taxonomy.canonicalName}
                        referrerPolicy="no-referrer"
                        onError={() =>
                          setFailedThumbUrls((prev) => ({
                            ...prev,
                            [activeProfile.media.primaryImageUrl || '']: true,
                          }))
                        }
                        className="w-full h-44 object-cover rounded-lg border border-[#BBC4A6] dark:border-[#BBC4A6]/25 bg-[#EAE7DA]"
                      />
                      {activeProfile.media.imageAttribution && (
                        <div className="text-[10px] text-[#42684D] dark:text-[#BBC4A6] leading-tight">
                          Ref. Photo: {activeProfile.media.imageAttribution}
                        </div>
                      )}
                    </div>
                  )}
              </div>

              {/* Botanical Details Grid */}
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-5 pt-2 border-t border-[#BBC4A6]/50 dark:border-[#BBC4A6]/15">
                {/* Leaf & Visible Morphology */}
                <div className="space-y-3 p-4 rounded-lg bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20">
                  <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                    <Leaf className="w-4 h-4 text-[#42684D] dark:text-[#8A9C74]" />
                    <span>Leaf &amp; Diagnostic Morphology</span>
                  </div>
                  <dl className="space-y-2 text-xs">
                    {[
                      ['Leaf Complexity', activeProfile.morphology.leaf.complexity],
                      ['Compound Form', activeProfile.morphology.leaf.compoundType],
                      ['Arrangement / Phyllotaxy', activeProfile.morphology.leaf.arrangement],
                      ['Leaf Shape', activeProfile.morphology.leaf.shape],
                      ['Margin & Apex / Base', [activeProfile.morphology.leaf.margin, activeProfile.morphology.leaf.apexAndBase].filter(Boolean).join(' · ') || null],
                      ['Venation', activeProfile.morphology.leaf.venation],
                      ['Leaf Notes (Source Extract)', activeProfile.morphology.leaf.summary],
                      ['Bark & Trunk', activeProfile.morphology.other.bark],
                      ['Flowers', activeProfile.morphology.other.flowers],
                      ['Fruits & Seeds', [activeProfile.morphology.other.fruits, activeProfile.morphology.other.seeds].filter(Boolean).join(' ') || null],
                      ['Height & Growth Habit', activeProfile.morphology.other.heightAndHabit],
                    ].map(([label, val]) => (
                      <div key={label as string} className="grid grid-cols-3 gap-2">
                        <dt className="font-semibold text-[#42684D] dark:text-[#BBC4A6]">
                          {label}
                        </dt>
                        <dd className="col-span-2 text-[#19382B] dark:text-[#F3F1E8]">
                          {val || (
                            <span className="italic text-[#987453] dark:text-[#BBC4A6]/70">
                              Not documented in retrieved sources
                            </span>
                          )}
                        </dd>
                      </div>
                    ))}
                  </dl>
                </div>

                {/* Ecology, Bangladesh Occurrence & Forestry Uses */}
                <div className="space-y-3 p-4 rounded-lg bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20">
                  <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                    <MapPin className="w-4 h-4 text-[#42684D] dark:text-[#8A9C74]" />
                    <span>Ecology, Bangladesh Status &amp; Forestry Value</span>
                  </div>
                  <dl className="space-y-2 text-xs">
                    {[
                      ['Habitat', activeProfile.ecology.habitat],
                      ['Geographic Distribution', activeProfile.ecology.geographicDistribution],
                      ['Bangladesh Occurrence', activeProfile.ecology.bangladeshOccurrence.summary],
                      ['Native / Introduced Status', activeProfile.ecology.nativeOrIntroducedStatus],
                      ['Ecological Importance', activeProfile.ecology.ecologicalImportance],
                      ['Timber Value', activeProfile.forestryAndEconomic.timberValue],
                      ['Medicinal Uses', activeProfile.forestryAndEconomic.medicinalUses],
                      ['Commercial & Env. Uses', [activeProfile.forestryAndEconomic.commercialUses, activeProfile.forestryAndEconomic.environmentalBenefits].filter(Boolean).join(' ') || null],
                      ['Conservation Status', activeProfile.forestryAndEconomic.conservationStatus.summary],
                    ].map(([label, val]) => (
                      <div key={label as string} className="grid grid-cols-3 gap-2">
                        <dt className="font-semibold text-[#42684D] dark:text-[#BBC4A6]">
                          {label}
                        </dt>
                        <dd className="col-span-2 text-[#19382B] dark:text-[#F3F1E8]">
                          {val || (
                            <span className="italic text-[#987453] dark:text-[#BBC4A6]/70">
                              Not documented in retrieved sources
                            </span>
                          )}
                        </dd>
                      </div>
                    ))}
                  </dl>
                </div>
              </div>

              {/* Source Verification & External References */}
              <div className="space-y-2.5 pt-2 border-t border-[#BBC4A6]/50 dark:border-[#BBC4A6]/15">
                <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-[#987453] dark:text-[#BBC4A6]">
                  <Trees className="w-4 h-4 text-[#42684D] dark:text-[#8A9C74]" />
                  <span>Botanical Verification Sources &amp; External References</span>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2.5">
                  {activeProfile.sources.map((src) => (
                    <a
                      key={src.id}
                      href={src.url}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="p-3 rounded-md bg-[#F3F1E8] dark:bg-[#142D22] border border-[#BBC4A6]/70 dark:border-[#BBC4A6]/20 hover:border-[#42684D] transition-colors flex flex-col justify-between gap-1.5"
                    >
                      <div className="flex items-start justify-between gap-1.5">
                        <span className="text-xs font-semibold text-[#19382B] dark:text-[#F3F1E8] leading-snug">
                          {src.name}
                        </span>
                        <ExternalLink className="w-3.5 h-3.5 text-[#987453] shrink-0" />
                      </div>
                      <div className="text-[10px] font-mono uppercase tracking-wider text-[#42684D] dark:text-[#8A9C74]">
                        {src.kind === 'live_api' ? 'Live API Verified' : 'External Reference'}
                      </div>
                      <p className="text-[11px] text-[#42684D] dark:text-[#BBC4A6] leading-snug">
                        {src.note}
                      </p>
                    </a>
                  ))}
                </div>
              </div>
            </div>
          )}
        </section>
      )}
    </div>
  );
};
