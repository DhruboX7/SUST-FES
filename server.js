import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const envPort = Number(process.env.PORT);
const nginxPort = Number(process.env.NGINX_PORT);
const defaultPort = Number(process.env.DEFAULT_APP_PORT) || 3000;
const PORT =
  Number.isFinite(envPort) && envPort > 0 && envPort !== nginxPort ? envPort : defaultPort;
const HOST = process.env.HOST || '0.0.0.0';
const distDir = path.resolve(__dirname, 'dist');
const indexHtmlPath = path.join(distDir, 'index.html');

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon',
  '.pdf': 'application/pdf',
  '.txt': 'text/plain; charset=utf-8',
  '.woff2': 'font/woff2',
  '.woff': 'font/woff',
};

function getCacheControl(filePath) {
  if (
    filePath.endsWith('.html') ||
    filePath.endsWith('sw.js') ||
    filePath.endsWith('registerSW.js') ||
    filePath.endsWith('.json') ||
    filePath.endsWith('.webmanifest')
  ) {
    return 'public, max-age=0, must-revalidate';
  }
  if (filePath.includes(`${path.sep}assets${path.sep}`)) {
    return 'public, max-age=31536000, immutable';
  }
  return 'public, max-age=3600';
}

function sendFile(res, filePath, method = 'GET') {
  const ext = path.extname(filePath).toLowerCase();
  const contentType = MIME_TYPES[ext] || 'application/octet-stream';
  const stat = fs.statSync(filePath);

  res.writeHead(200, {
    'Content-Type': contentType,
    'Content-Length': stat.size,
    'Cache-Control': getCacheControl(filePath),
    'X-Content-Type-Options': 'nosniff',
  });

  if (method === 'HEAD') {
    res.end();
    return;
  }

  fs.createReadStream(filePath).pipe(res);
}

const server = http.createServer((req, res) => {
  const method = req.method || 'GET';
  const reqUrl = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
  const pathname = decodeURIComponent(reqUrl.pathname);

  if (pathname === '/health') {
    const payload = JSON.stringify({
      ok: true,
      distReady: fs.existsSync(indexHtmlPath),
    });
    res.writeHead(200, {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-cache',
    });
    res.end(method === 'HEAD' ? undefined : payload);
    return;
  }

  if (pathname === '/api/identify') {
    const payload = JSON.stringify({
      error:
        'Live server-side photo identification is disabled in zero-key mode. Browse all 56 species and 877 Pl@ntNet/iNaturalist reference plates directly in the Herbarium.',
    });
    res.writeHead(200, {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-cache',
    });
    res.end(method === 'HEAD' ? undefined : payload);
    return;
  }

  if (method !== 'GET' && method !== 'HEAD') {
    res.writeHead(405, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Method Not Allowed');
    return;
  }

  const relativePath = pathname === '/' ? 'index.html' : pathname.replace(/^\/+/, '');
  const candidate = path.resolve(distDir, relativePath);

  if (
    candidate.startsWith(distDir + path.sep) &&
    fs.existsSync(candidate) &&
    fs.statSync(candidate).isFile()
  ) {
    sendFile(res, candidate, method);
    return;
  }

  if (fs.existsSync(indexHtmlPath)) {
    sendFile(res, indexHtmlPath, method);
    return;
  }

  res.writeHead(503, { 'Content-Type': 'text/plain; charset=utf-8' });
  res.end('Application bundle is not built.');
});

server.listen(PORT, HOST, () => {
  console.log(`FES Library server listening on http://${HOST}:${PORT}`);
});
