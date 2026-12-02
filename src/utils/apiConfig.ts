import { Capacitor } from '@capacitor/core';

export function getApiBaseUrl(): string {
  const raw =
    (typeof import.meta !== 'undefined' &&
      (import.meta as { env?: Record<string, string | undefined> }).env?.VITE_API_BASE_URL) ||
    '';
  return raw.trim().replace(/\/+$/, '');
}

export function resolveApiUrl(apiPath: string): string {
  const normalizedPath = apiPath.startsWith('/') ? apiPath : `/${apiPath}`;
  const base = getApiBaseUrl();
  return base ? `${base}${normalizedPath}` : normalizedPath;
}

export function isNativeAppMissingApiBase(): boolean {
  return Capacitor.isNativePlatform() && !getApiBaseUrl();
}
