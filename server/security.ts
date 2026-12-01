import type { Request, Response, NextFunction } from 'express';

export const ALLOWED_IMAGE_MIMES = new Set([
  'image/jpeg',
  'image/jpg',
  'image/png',
  'image/webp',
]);

export const MAX_IMAGE_FILES = 5;
export const MAX_IMAGE_BYTES = 8 * 1024 * 1024; // 8 MB per image
export const MIN_IMAGE_BYTES = 512; // 512 bytes minimum to reject empty/stub payloads
export const DEFAULT_UPSTREAM_TIMEOUT_MS = 10_000;

export interface ValidatedImageResult {
  valid: boolean;
  detectedMime: 'image/jpeg' | 'image/png' | 'image/webp' | null;
  extension: 'jpg' | 'png' | 'webp' | null;
  error?: string;
}

/**
 * Validates uploaded image buffers by inspecting file magic bytes rather than
 * trusting client-provided filenames or Content-Type headers.
 */
export function validateUploadedImageBuffer(
  buffer: Buffer,
  originalName = 'upload'
): ValidatedImageResult {
  if (!Buffer.isBuffer(buffer) || buffer.length === 0) {
    return {
      valid: false,
      detectedMime: null,
      extension: null,
      error: `File "${originalName}" is empty.`,
    };
  }

  if (buffer.length < MIN_IMAGE_BYTES) {
    return {
      valid: false,
      detectedMime: null,
      extension: null,
      error: `File "${originalName}" is too small (${buffer.length} bytes) to be a valid botanical photograph.`,
    };
  }

  if (buffer.length > MAX_IMAGE_BYTES) {
    return {
      valid: false,
      detectedMime: null,
      extension: null,
      error: `File "${originalName}" exceeds the 8 MB per-image upload limit.`,
    };
  }

  // JPEG: FF D8 FF
  if (buffer[0] === 0xff && buffer[1] === 0xd8 && buffer[2] === 0xff) {
    return { valid: true, detectedMime: 'image/jpeg', extension: 'jpg' };
  }

  // PNG: 89 50 4E 47 0D 0A 1A 0A
  if (
    buffer.length >= 8 &&
    buffer[0] === 0x89 &&
    buffer[1] === 0x50 &&
    buffer[2] === 0x4e &&
    buffer[3] === 0x47 &&
    buffer[4] === 0x0d &&
    buffer[5] === 0x0a &&
    buffer[6] === 0x1a &&
    buffer[7] === 0x0a
  ) {
    return { valid: true, detectedMime: 'image/png', extension: 'png' };
  }

  // WebP: RIFF....WEBP
  if (
    buffer.length >= 12 &&
    buffer.subarray(0, 4).toString('ascii') === 'RIFF' &&
    buffer.subarray(8, 12).toString('ascii') === 'WEBP'
  ) {
    return { valid: true, detectedMime: 'image/webp', extension: 'webp' };
  }

  return {
    valid: false,
    detectedMime: null,
    extension: null,
    error: `File "${originalName}" is not a supported JPEG, PNG, or WebP photograph.`,
  };
}

/**
 * Ensures any outbound or rendered link only permits http/https protocols.
 */
export function sanitizeHttpUrl(rawUrl?: string | null): string | null {
  if (!rawUrl || typeof rawUrl !== 'string') return null;
  const trimmed = rawUrl.trim();
  if (!trimmed) return null;
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol === 'https:' || parsed.protocol === 'http:') {
      return parsed.toString();
    }
    return null;
  } catch {
    return null;
  }
}

export async function fetchWithTimeout(
  url: string,
  init: RequestInit = {},
  timeoutMs = DEFAULT_UPSTREAM_TIMEOUT_MS
): Promise<globalThis.Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  const existingHeaders =
    init.headers && typeof init.headers === 'object' ? init.headers : {};

  try {
    return await fetch(url, {
      ...init,
      signal: controller.signal,
      headers: {
        'User-Agent': 'SUST-FES-Botanical-Platform/1.0 (https://github.com/DhruboX7/SUST-FES)',
        ...existingHeaders,
      },
    });
  } finally {
    clearTimeout(timer);
  }
}

export interface RateLimiterOptions {
  windowMs: number;
  maxRequests: number;
  keyPrefix: string;
}

interface BucketEntry {
  timestamps: number[];
}

export function createRateLimiter(options: RateLimiterOptions) {
  const buckets = new Map<string, BucketEntry>();

  const timer = setInterval(() => {
    const cutoff = Date.now() - options.windowMs;
    for (const [key, entry] of buckets.entries()) {
      entry.timestamps = entry.timestamps.filter((t) => t > cutoff);
      if (entry.timestamps.length === 0) {
        buckets.delete(key);
      }
    }
  }, Math.max(options.windowMs, 30_000));
  if (typeof timer.unref === 'function') {
    timer.unref();
  }

  return (req: Request, res: Response, next: NextFunction) => {
    const forwarded = req.headers['x-forwarded-for'];
    const clientIp =
      (Array.isArray(forwarded) ? forwarded[0] : forwarded?.split(',')[0])?.trim() ||
      req.ip ||
      'unknown';
    const key = `${options.keyPrefix}:${clientIp}`;
    const now = Date.now();
    const cutoff = now - options.windowMs;

    const bucket = buckets.get(key) || { timestamps: [] };
    bucket.timestamps = bucket.timestamps.filter((t) => t > cutoff);

    if (bucket.timestamps.length >= options.maxRequests) {
      const oldest = bucket.timestamps[0] ?? now;
      const retryAfterSec = Math.max(1, Math.ceil((oldest + options.windowMs - now) / 1000));
      res.setHeader('Retry-After', String(retryAfterSec));
      res.status(429).json({
        ok: false,
        error: `Too many requests. Please wait ${retryAfterSec} seconds before retrying.`,
      });
      return;
    }

    bucket.timestamps.push(now);
    buckets.set(key, bucket);
    next();
  };
}
