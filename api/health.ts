import type { IncomingMessage, ServerResponse } from 'node:http';
import { createApiApp } from '../server/app.ts';

const app = createApiApp();

export default function handler(req: IncomingMessage, res: ServerResponse) {
  if (!req.url || !req.url.startsWith('/api')) {
    req.url = '/api/health';
  }
  return app(req as Parameters<typeof app>[0], res as Parameters<typeof app>[1]);
}
