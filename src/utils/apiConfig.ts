import { Capacitor } from '@capacitor/core';

const API_BASE_STORAGE_KEY = 'sust_fes_api_base_url';

export function normalizeApiBaseUrl(raw: string): string {
  const trimmed = raw.trim().replace(/\/+$/, '');
  if (!trimmed) return '';
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
      return '';
    }
    return parsed.origin + parsed.pathname.replace(/\/+$/, '');
  } catch {
    return '';
  }
}

export function getSavedApiBaseUrl(): string {
  if (typeof window === 'undefined') return '';
  try {
    return normalizeApiBaseUrl(window.localStorage.getItem(API_BASE_STORAGE_KEY) || '');
  } catch {
    return '';
  }
}

export function saveApiBaseUrl(raw: string): string {
  const normalized = normalizeApiBaseUrl(raw);
  if (typeof window !== 'undefined') {
    try {
      if (normalized) {
        window.localStorage.setItem(API_BASE_STORAGE_KEY, normalized);
      } else {
        window.localStorage.removeItem(API_BASE_STORAGE_KEY);
      }
    } catch {
      // Ignore storage quota or private browsing errors
    }
  }
  return normalized;
}

export function getApiBaseUrl(): string {
  const saved = getSavedApiBaseUrl();
  if (saved) return saved;
  const raw =
    (typeof import.meta !== 'undefined' &&
      (import.meta as { env?: Record<string, string | undefined> }).env?.VITE_API_BASE_URL) ||
    '';
  return normalizeApiBaseUrl(raw);
}

export function resolveApiUrl(apiPath: string): string {
  const normalizedPath = apiPath.startsWith('/') ? apiPath : `/${apiPath}`;
  const base = getApiBaseUrl();
  return base ? `${base}${normalizedPath}` : normalizedPath;
}

export function isNativeAppMissingApiBase(): boolean {
  return Capacitor.isNativePlatform() && !getApiBaseUrl();
}
