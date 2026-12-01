import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import express from 'express';
import { createApiRouter } from './server/app.ts';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const envFilePath = path.resolve(__dirname, '.env');
if (
  fs.existsSync(envFilePath) &&
  typeof (process as NodeJS.Process & { loadEnvFile?: (p?: string) => void }).loadEnvFile ===
    'function'
) {
  try {
    (process as NodeJS.Process & { loadEnvFile?: (p?: string) => void }).loadEnvFile?.(
      envFilePath
    );
  } catch {
    // Ignore malformed or unreadable .env files; fall back to process environment variables
  }
}

const PORT = parseInt(process.env.PORT || '3000', 10);
const HOST = '0.0.0.0';
const IS_PROD = process.env.NODE_ENV === 'production';
const DIST_DIR = path.resolve(__dirname, 'dist');

const HASHED_ASSET = /^\/assets\/.+-[A-Za-z0-9_-]{8}\.[A-Za-z0-9]+$/;
const ALWAYS_REVALIDATE = /(?:^\/data\/.+\.json$|^\/sw\.js$|^\/registerSW\.js$|^\/manifest\.webmanifest$)/;

async function startServer() {
  const app = express();
  app.disable('x-powered-by');

  app.use((_req, res, next) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
    next();
  });

  // Mount server-side botanical API routes first
  app.use('/api', createApiRouter());

  if (!IS_PROD) {
    // Development mode: mount Vite middleware inside Express on port 3000
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: {
        middlewareMode: true,
        hmr: false,
      },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    // Production mode: serve built static assets cleanly with cache headers & SPA fallback
    app.use((req, res, next) => {
      if (req.path.startsWith('/api')) {
        next();
        return;
      }
      if (req.method !== 'GET' && req.method !== 'HEAD') {
        res.setHeader('Allow', 'GET, HEAD');
        res.status(405).type('text/plain').send('Method Not Allowed');
        return;
      }
      const ext = path.extname(req.path).toLowerCase();
      if (ext === '.html' || ALWAYS_REVALIDATE.test(req.path)) {
        res.setHeader('Cache-Control', 'no-cache');
      } else if (HASHED_ASSET.test(req.path)) {
        res.setHeader('Cache-Control', 'public, max-age=31536000, immutable');
      } else {
        res.setHeader('Cache-Control', 'public, max-age=3600');
      }
      next();
    });

    app.use(express.static(DIST_DIR, { index: 'index.html', fallthrough: true }));

    app.use((req, res) => {
      if (req.path.startsWith('/api')) {
        res.status(404).json({ ok: false, error: 'API endpoint not found.' });
        return;
      }
      if (path.extname(req.path)) {
        res.status(404).type('text/plain').send('Not Found');
        return;
      }
      const indexFile = path.join(DIST_DIR, 'index.html');
      if (!fs.existsSync(indexFile)) {
        res
          .status(404)
          .type('text/plain')
          .send('Application build not found. Please run "npm run build" first.');
        return;
      }
      res.setHeader('Cache-Control', 'no-cache');
      res.sendFile(indexFile);
    });
  }

  app.listen(PORT, HOST, () => {
    console.log(
      `✓ SUST FES Full-Stack Server (${IS_PROD ? 'production' : 'development'}) running at http://${HOST}:${PORT}`
    );
  });
}

startServer().catch((err) => {
  console.error('Failed to start SUST FES server:', err);
  process.exit(1);
});
