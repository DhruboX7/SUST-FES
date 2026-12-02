import express from 'express';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT) || 3000;
const HOST = process.env.HOST || '0.0.0.0';
const distDir = path.resolve(__dirname, 'dist');
const indexHtmlPath = path.join(distDir, 'index.html');

const app = express();
app.disable('x-powered-by');

if (fs.existsSync(distDir)) {
  app.use(
    express.static(distDir, {
      extensions: ['html'],
      maxAge: '1h',
      setHeaders(res, filePath) {
        if (filePath.endsWith('.html') || filePath.endsWith('sw.js') || filePath.endsWith('.json')) {
          res.setHeader('Cache-Control', 'no-cache');
        }
      },
    })
  );
}

app.get('/health', (_req, res) => {
  res.json({ ok: true, distReady: fs.existsSync(indexHtmlPath) });
});

app.use((_req, res) => {
  if (fs.existsSync(indexHtmlPath)) {
    res.sendFile(indexHtmlPath);
  } else {
    res.status(503).send('Application bundle is not built.');
  }
});

app.listen(PORT, HOST, () => {
  console.log(`FES Library server listening on http://${HOST}:${PORT}`);
});
