const ALLOWED_RSS_HOSTS = new Set([
  'news.google.com', 'www.aljazeera.net', 'aljazeera.net', 'feeds.bbci.co.uk',
  'www.skynewsarabia.com', 'skynewsarabia.com', 'www.arab48.com', 'arab48.com',
  'aitnews.com', 'www.aitnews.com', 'www.tech-wd.com', 'tech-wd.com',
  'www.unlimit-tech.com', 'unlimit-tech.com', 'www.alarabiya.net', 'alarabiya.net',
  'www.france24.com', 'rss.dw.com', 'arabic.rt.com', 'www.maannews.net', 'www.wafa.ps',
]);

const WALLHAVEN_QUERIES = ['landscape', 'nature', 'mountains', 'ocean', 'forest', 'night sky', 'sunset', 'architecture'];

async function handleRss(req) {
  const url = new URL(req.url);
  const rawUrl = (url.searchParams.get('url') || '').trim();
  const forceRefresh = url.searchParams.get('refresh') === '1';
  if (!rawUrl) return json({ error: 'Missing url parameter' }, 400);
  let parsed;
  try { parsed = new URL(rawUrl); } catch { return json({ error: 'Invalid URL' }, 400); }
  if (parsed.protocol !== 'https:' || !ALLOWED_RSS_HOSTS.has(parsed.hostname)) {
    return json({ error: 'Host not permitted' }, 403);
  }
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 9000);
  try {
    const upstream = await fetch(rawUrl, {
      signal: controller.signal,
      headers: {
        'User-Agent': 'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
        Accept: 'application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.8',
        'Accept-Language': 'ar,en;q=0.8',
      },
    });
    if (!upstream.ok) return json({ error: `Upstream HTTP ${upstream.status}` }, 502);
    const xml = await upstream.text();
    if (!xml || (!xml.includes('<rss') && !xml.includes('<feed') && !xml.includes('<rdf'))) {
      return json({ error: 'Invalid RSS XML response' }, 502);
    }
    return new Response(xml, { status: 200, headers: { 'Content-Type': 'application/xml; charset=utf-8', 'Cache-Control': 'no-store' } });
  } catch {
    return json({ error: 'Upstream fetch failed' }, 502);
  } finally {
    clearTimeout(timer);
  }
}

async function handleWallpapers(req) {
  const url = new URL(req.url);
  const rawQ = (url.searchParams.get('q') || '').trim();
  const q = WALLHAVEN_QUERIES.includes(rawQ) ? rawQ : WALLHAVEN_QUERIES[Math.floor(Math.random() * WALLHAVEN_QUERIES.length)];
  const page = Math.max(1, Math.min(8, Number(url.searchParams.get('page') || 1) || 1));
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 8500);
  try {
    const apiUrl = `https://wallhaven.cc/api/v1/search?q=${encodeURIComponent(q)}&categories=100&purity=100&atleast=1920x1080&ratios=16x9,16x10&sorting=toplist&page=${page}`;
    const upstream = await fetch(apiUrl, { signal: controller.signal, headers: { 'User-Agent': 'MihwarTV/1.0', Accept: 'application/json' } });
    if (!upstream.ok) return json({ error: `Wallhaven HTTP ${upstream.status}` }, 502);
    const json_ = await upstream.json();
    const items = (Array.isArray(json_?.data) ? json_.data : [])
      .filter((item) => item && typeof item.path === 'string' && /^https:\/\//i.test(item.path) &&
        Number(item.dimension_x || 0) >= 1920 && Number(item.dimension_y || 0) >= 1080 &&
        Number(item.dimension_x || 0) > Number(item.dimension_y || 0) * 1.2 &&
        Number(item.dimension_x || 0) <= 3840 && Number(item.file_size || 0) > 140000 &&
        Number(item.file_size || 0) <= 4500000 && /\.jpe?g$/i.test(String(item.path || '')))
      .map((item) => ({ id: String(item.id || ''), url: String(item.path), width: Number(item.dimension_x), height: Number(item.dimension_y), resolution: String(item.resolution || '1920x1080'), category: String(item.category || 'general') }));
    return json({ items });
  } catch {
    return json({ error: 'Wallhaven fetch failed' }, 502);
  } finally {
    clearTimeout(timer);
  }
}

function json(obj, status = 200) {
  return new Response(JSON.stringify(obj), { status, headers: { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' } });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname === '/api/rss') return handleRss(request);
    if (url.pathname === '/api/wallpapers/wallhaven') return handleWallpapers(request);
    // Static assets / SPA fallback
    const assetResponse = await env.ASSETS.fetch(request);
    if (assetResponse.status !== 404) return assetResponse;
    // SPA fallback
    const indexReq = new Request(new URL('/index.html', url.origin), request);
    return env.ASSETS.fetch(indexReq);
  },
};