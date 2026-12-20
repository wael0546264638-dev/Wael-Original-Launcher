import express from 'express';
import type { Request, Response } from 'express';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PORT = Number(process.env.PORT || 3000);
const isProd = process.env.NODE_ENV === 'production';

const ALLOWED_RSS_HOSTS = new Set([
  'news.google.com',
  'www.aljazeera.net',
  'aljazeera.net',
  'feeds.bbci.co.uk',
  'www.skynewsarabia.com',
  'skynewsarabia.com',
  'www.arab48.com',
  'arab48.com',
  'aitnews.com',
  'www.aitnews.com',
  'www.tech-wd.com',
  'tech-wd.com',
  'www.unlimit-tech.com',
  'unlimit-tech.com',
  'www.alarabiya.net',
  'alarabiya.net',
  'www.france24.com',
  'rss.dw.com',
  'arabic.rt.com',
  'www.maannews.net',
  'www.wafa.ps',
]);

interface CachedFeed {
  xml: string;
  ts: number;
}

const rssServerCache = new Map<string, CachedFeed>();
const CACHE_TTL_MS = 90 * 1000;

async function createApp() {
  const app = express();

  app.get('/api/rss', async (req: Request, res: Response) => {
    const rawUrl = typeof req.query.url === 'string' ? req.query.url.trim() : '';
    const forceRefresh = req.query.refresh === '1';

    if (!rawUrl) {
      res.status(400).json({ error: 'Missing url parameter' });
      return;
    }

    let parsedUrl: URL;
    try {
      parsedUrl = new URL(rawUrl);
    } catch {
      res.status(400).json({ error: 'Invalid URL' });
      return;
    }

    if (parsedUrl.protocol !== 'https:' || !ALLOWED_RSS_HOSTS.has(parsedUrl.hostname)) {
      res.status(403).json({ error: 'Host not permitted' });
      return;
    }

    const cached = !forceRefresh ? rssServerCache.get(rawUrl) : undefined;
    if (cached && Date.now() - cached.ts < CACHE_TTL_MS) {
      res.setHeader('Cache-Control', 'no-store');
      res.type('application/xml; charset=utf-8').send(cached.xml);
      return;
    }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 9000);
    try {
      const upstream = await fetch(rawUrl, {
        signal: controller.signal,
        headers: {
          'User-Agent':
            'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
          Accept: 'application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.8',
          'Accept-Language': 'ar,en;q=0.8',
        },
      });
      if (!upstream.ok) {
        res.status(502).json({ error: `Upstream HTTP ${upstream.status}` });
        return;
      }
      const xml = await upstream.text();
      if (!xml || (!xml.includes('<rss') && !xml.includes('<feed') && !xml.includes('<rdf'))) {
        res.status(502).json({ error: 'Invalid RSS XML response' });
        return;
      }
      rssServerCache.set(rawUrl, { xml, ts: Date.now() });
      if (rssServerCache.size > 60) {
        const oldestKey = rssServerCache.keys().next().value;
        if (oldestKey) rssServerCache.delete(oldestKey);
      }
      res.setHeader('Cache-Control', 'no-store');
      res.type('application/xml; charset=utf-8').send(xml);
    } catch {
      res.status(502).json({ error: 'Upstream fetch failed' });
    } finally {
      clearTimeout(timer);
    }
  });

  app.get('/api/wallpapers/wallhaven', async (req: Request, res: Response) => {
    const allowedQueries = ['landscape', 'nature', 'mountains', 'ocean', 'forest', 'night sky', 'sunset', 'architecture'];
    const rawQ = typeof req.query.q === 'string' ? req.query.q.trim() : '';
    const q = allowedQueries.includes(rawQ)
      ? rawQ
      : allowedQueries[Math.floor(Math.random() * allowedQueries.length)];
    const page = Math.max(1, Math.min(8, Number(req.query.page || 1) || 1));

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 8500);
    try {
      const apiUrl =
        `https://wallhaven.cc/api/v1/search?q=${encodeURIComponent(q)}` +
        `&categories=100&purity=100&atleast=1920x1080&ratios=16x9,16x10&sorting=toplist&page=${page}`;
      const upstream = await fetch(apiUrl, {
        signal: controller.signal,
        headers: {
          'User-Agent': 'MihwarTV/1.0',
          Accept: 'application/json',
        },
      });
      if (!upstream.ok) {
        res.status(502).json({ error: `Wallhaven HTTP ${upstream.status}` });
        return;
      }
      const json = (await upstream.json()) as { data?: Array<Record<string, any>> };
      const items = (Array.isArray(json?.data) ? json.data : [])
        .filter(
          (item) =>
            item &&
            typeof item.path === 'string' &&
            /^https:\/\//i.test(item.path) &&
            Number(item.dimension_x || 0) >= 1920 &&
            Number(item.dimension_y || 0) >= 1080 &&
            Number(item.dimension_x || 0) > Number(item.dimension_y || 0) * 1.2 &&
            // Cap resolution/size: 5K+ originals take several MB and stall TV decoders.
            Number(item.dimension_x || 0) <= 3840 &&
            Number(item.file_size || 0) > 140000 &&
            Number(item.file_size || 0) <= 4500000 &&
            /\.jpe?g$/i.test(String(item.path || ''))
        )
        .map((item) => ({
          id: String(item.id || ''),
          url: String(item.path),
          width: Number(item.dimension_x),
          height: Number(item.dimension_y),
          resolution: String(item.resolution || '1920x1080'),
          category: String(item.category || 'general'),
        }));

      res.setHeader('Cache-Control', 'no-store');
      res.json({ items });
    } catch {
      res.status(502).json({ error: 'Wallhaven fetch failed' });
    } finally {
      clearTimeout(timer);
    }
  });

  const sharedFontsDir = path.resolve(__dirname, 'shared/assets/fonts');
  if (fs.existsSync(sharedFontsDir)) {
    app.use('/fonts', express.static(sharedFontsDir, { maxAge: '7d' }));
  }

  const sharedDataDir = path.resolve(__dirname, 'shared/assets/data');
  if (fs.existsSync(sharedDataDir)) {
    app.use('/assets/data', express.static(sharedDataDir, { maxAge: '1d' }));
    app.use('/data', express.static(sharedDataDir, { maxAge: '1d' }));
  }

  if (!isProd) {
    const { createServer } = await import('vite');
    const vite = await createServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req: Request, res: Response) => {
      const indexHtml = path.join(distDir, 'index.html');
      if (fs.existsSync(indexHtml)) {
        res.sendFile(indexHtml);
      } else {
        res.status(404).send('Not found');
      }
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Server listening on http://0.0.0.0:${PORT}`);
  });
}

createApp().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
