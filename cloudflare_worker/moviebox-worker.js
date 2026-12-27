/**
 * ==============================================================================
 * MaQi Dedicated MovieBox Cloudflare Worker (100% Standalone, Zero Dependencies)
 * ==============================================================================
 *
 * Drop-in compatible with MaQi's MovieBox Lab (Custom FastAPI / Worker URL slot).
 * Deploy on its own Cloudflare Worker (e.g., moviebox.<your-subdomain>.workers.dev)
 * so your live production workers remain 100% untouched.
 *
 * Endpoints:
 *   GET /health
 *   GET /home
 *   GET /movies?page=1&per_page=24
 *   GET /tv-series?page=1&per_page=24
 *   GET /catalog?page=1&per_page=24
 *   GET /search?q=<query>&page=1
 *   GET /search/suggest?q=<query>
 *   GET /detail/<slug>
 *   GET /recommendations/because/<slug>
 *   GET /api/stream/<subject_id>?detail_path=<slug>&se=<se>&ep=<ep>
 *   GET /api/stream/<subject_id>/captions?detail_path=<slug>&se=<se>&ep=<ep>
 *   GET /api/stream/<subject_id>/proxy?detail_path=<slug>&se=<se>&ep=<ep>&res=best
 * ==============================================================================
 */

const H5_API_HOST = "https://h5-api.aoneroom.com";
const H5_WEB_HOST = "https://h5.aoneroom.com";
const MOVIEBOX_WEB = "https://moviebox.ph";
const NETFILM_ORIGIN = "https://netfilm.world";
const DESKTOP_UA =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

// Verified India Jio IP so MovieBox serves the India catalog (IN Banner, Bollywood, South Indian, Hindi Dubs)
const REGION_IP = "49.36.128.10";

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization, Range",
  "X-Content-Type-Options": "nosniff",
};

// In-isolate cookie cache (refreshed automatically when missing/expired)
let cachedAccountCookie = "";
let cookieFetchedAt = 0;

export default {
  async fetch(request, env, ctx) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";

    try {
      // 1. Health Check
      if (path === "/" || path === "/health" || path === "/api/health") {
        return jsonRes({
          status: "ok",
          service: "maqi-moviebox-worker",
          host: "h5-api.aoneroom.com",
          colo: request.cf?.colo || "edge",
        });
      }

      // 2. Home Catalog Shelves (Edge-cached 10 minutes)
      if (path === "/home") {
        return await withEdgeCache(request, ctx, 600, () => handleHome());
      }

      // 3. Movies / TV Series / Anime / Dramas / Trending Catalog
      if (path === "/movies") {
        const page = parseInt(url.searchParams.get("page") || "1", 10);
        const perPage = parseInt(url.searchParams.get("per_page") || "24", 10);
        const genre = url.searchParams.get("genre") || "";
        return await withEdgeCache(request, ctx, 600, () =>
          handleFilterChannel(1, page, perPage, genre ? { genre } : {})
        );
      }
      if (path === "/tv-series") {
        const page = parseInt(url.searchParams.get("page") || "1", 10);
        const perPage = parseInt(url.searchParams.get("per_page") || "24", 10);
        const genre = url.searchParams.get("genre") || "";
        return await withEdgeCache(request, ctx, 600, () =>
          handleFilterChannel(2, page, perPage, genre ? { genre } : {})
        );
      }
      if (path === "/animation" || path === "/anime") {
        const page = parseInt(url.searchParams.get("page") || "1", 10);
        const perPage = parseInt(url.searchParams.get("per_page") || "24", 10);
        const type = url.searchParams.get("type") === "movie" ? 1 : 2;
        return await withEdgeCache(request, ctx, 600, () =>
          handleFilterChannel(type, page, perPage, { genre: "Animation" })
        );
      }
      if (path === "/short-drama") {
        const page = parseInt(url.searchParams.get("page") || "1", 10);
        const perPage = parseInt(url.searchParams.get("per_page") || "24", 10);
        return await withEdgeCache(request, ctx, 600, () =>
          handleFilterChannel(7, page, perPage)
        );
      }
      if (path === "/kdrama") {
        const page = parseInt(url.searchParams.get("page") || "1", 10);
        const perPage = parseInt(url.searchParams.get("per_page") || "24", 10);
        return await withEdgeCache(request, ctx, 600, () =>
          handleFilterChannel(2, page, perPage, { country: "South Korea" })
        );
      }
      if (path === "/cdrama") {
        const page = parseInt(url.searchParams.get("page") || "1", 10);
        const perPage = parseInt(url.searchParams.get("per_page") || "24", 10);
        return await withEdgeCache(request, ctx, 600, () =>
          handleFilterChannel(2, page, perPage, { country: "China" })
        );
      }
      if (path === "/catalog" || path === "/trending") {
        const page = Math.max(0, parseInt(url.searchParams.get("page") || "1", 10) - 1);
        const perPage = parseInt(url.searchParams.get("per_page") || "24", 10);
        return await withEdgeCache(request, ctx, 600, () =>
          handleTrending(page, perPage)
        );
      }

      // 4. Autocomplete Suggestions
      if (path === "/search/suggest") {
        const q = (url.searchParams.get("q") || "").trim();
        if (!q) return jsonRes({ suggestions: [] });
        return await handleSuggest(q);
      }

      // 5. Full Search (Nuxt 3 __NUXT_DATA__ SSR Hydration Decoder)
      if (path === "/search") {
        const q = (url.searchParams.get("q") || "").trim();
        const page = parseInt(url.searchParams.get("page") || "1", 10);
        if (!q) return jsonRes({ items: [], total: 0 });
        return await withEdgeCache(request, ctx, 300, () => handleSearch(q, page));
      }

      // 6. Subject Detail Metadata (Seasons, Episodes, Dubs, Cast)
      if (path.startsWith("/detail/")) {
        const slug = decodeURIComponent(path.slice("/detail/".length));
        if (!slug) return jsonRes({ error: "Missing slug" }, 400);
        return await withEdgeCache(request, ctx, 600, () => handleDetail(slug));
      }

      // 7. Recommendations
      if (path.startsWith("/recommendations/because/")) {
        const slug = decodeURIComponent(path.slice("/recommendations/because/".length));
        return await withEdgeCache(request, ctx, 600, () => handleRecommendations(slug));
      }

      // 8. Stream Proxy Fallback: /api/stream/{subject_id}/proxy
      const proxyMatch = path.match(/^\/api\/stream\/([^/]+)\/proxy$/);
      if (proxyMatch) {
        const subjectId = decodeURIComponent(proxyMatch[1]);
        const detailPath = url.searchParams.get("detail_path") || "";
        const se = parseInt(url.searchParams.get("se") || "0", 10);
        const ep = parseInt(url.searchParams.get("ep") || "0", 10);
        const resPref = url.searchParams.get("res") || "best";
        return await handleStreamProxy(request, subjectId, detailPath, se, ep, resPref);
      }

      // 9. Captions / Subtitles: /api/stream/{subject_id}/captions
      const capMatch = path.match(/^\/api\/stream\/([^/]+)\/captions$/);
      if (capMatch) {
        const subjectId = decodeURIComponent(capMatch[1]);
        const detailPath = url.searchParams.get("detail_path") || "";
        const se = parseInt(url.searchParams.get("se") || "0", 10);
        const ep = parseInt(url.searchParams.get("ep") || "0", 10);
        return await handleCaptions(subjectId, detailPath, se, ep);
      }

      // 10. Direct Streams Extraction: /api/stream/{subject_id}
      const streamMatch = path.match(/^\/api\/stream\/([^/]+)$/);
      if (streamMatch) {
        const subjectId = decodeURIComponent(streamMatch[1]);
        const detailPath = url.searchParams.get("detail_path") || "";
        const se = parseInt(url.searchParams.get("se") || "0", 10);
        const ep = parseInt(url.searchParams.get("ep") || "0", 10);
        return await handleStreams(subjectId, detailPath, se, ep);
      }

      return jsonRes({ error: "Not found", path }, 404);
    } catch (err) {
      return jsonRes(
        { error: "Upstream error", message: String(err?.message || err) },
        502
      );
    }
  },
};

// ==================== Upstream Session & Helpers ====================

async function ensureAccountCookie(force = false) {
  const now = Date.now();
  if (!force && cachedAccountCookie && now - cookieFetchedAt < 20 * 60 * 1000) {
    return cachedAccountCookie;
  }
  const resp = await fetch(`${H5_WEB_HOST}/wefeed-h5-bff/web/home`, {
    headers: {
      "User-Agent": DESKTOP_UA,
      Accept: "application/json, text/plain, */*",
      Referer: `${H5_WEB_HOST}/`,
      "X-Forwarded-For": REGION_IP,
      "X-Real-IP": REGION_IP,
    },
  });
  const setCookie = resp.headers.get("set-cookie") || "";
  const match = setCookie.match(/account=([^;]+)/);
  if (match && match[1]) {
    cachedAccountCookie = `account=${match[1]}; i18n_lang=en`;
    cookieFetchedAt = now;
  }
  return cachedAccountCookie || "i18n_lang=en";
}

function buildApiHeaders(referer, origin, cookie = "") {
  const hdrs = {
    "User-Agent": DESKTOP_UA,
    Accept: "application/json, text/plain, */*",
    "Accept-Language": "en-IN,hi-IN;q=0.9,en;q=0.8",
    Referer: referer,
    Origin: origin,
    "X-Client-Info": JSON.stringify({ timezone: "Asia/Kolkata" }),
    "X-Forwarded-For": REGION_IP,
    "X-Real-IP": REGION_IP,
  };
  if (cookie) hdrs["Cookie"] = cookie;
  return hdrs;
}

function normalizeSubject(raw, fallbackType = 1) {
  const outerBannerUrl = raw?.image?.url || (typeof raw?.image === "string" ? raw.image : "");
  const obj = raw?.subject || raw || {};
  const id = String(obj.subjectId || obj.subject_id || obj.id || "").trim();
  const slug = String(obj.detailPath || obj.slug || "").trim();
  const title = String(obj.title || obj.name || raw?.title || "").trim();
  const coverUrl =
    obj.cover?.url ||
    obj.poster_url ||
    obj.posterUrl ||
    obj.image?.url ||
    outerBannerUrl ||
    obj.stills?.url ||
    "";
  const subjectType = Number(obj.subjectType || obj.subject_type || fallbackType) || fallbackType;
  return {
    subject_id: id,
    subjectId: id,
    slug,
    detailPath: slug,
    name: title,
    title,
    poster_url: coverUrl,
    backdrop_url: outerBannerUrl || obj.stills?.url || coverUrl,
    rating: String(obj.imdbRatingValue || obj.rating || ""),
    release_date: String(obj.releaseDate || ""),
    genre: String(obj.genre || ""),
    description: String(obj.description || ""),
    subject_type: subjectType,
    subjectType,
    has_resource: obj.hasResource !== false,
  };
}

// ==================== Endpoint Handlers ====================

async function handleHome() {
  const resp = await fetch(`${H5_API_HOST}/wefeed-h5api-bff/home`, {
    headers: buildApiHeaders(`${H5_API_HOST}/`, H5_API_HOST),
  });
  const json = await resp.json();
  const opList = json?.data?.operatingList || [];
  const sections = [];

  for (const sec of opList) {
    const title = sec.title || sec.name || "Featured";
    const rawItems = sec.subjects || sec.banner?.items || sec.items || [];
    const items = [];
    for (const item of rawItems) {
      const norm = normalizeSubject(item);
      if (norm.title && (norm.subject_id || norm.slug)) {
        items.push(norm);
      }
    }
    if (items.length > 0) {
      sections.push({ section: title, count: items.length, items });
    }
  }

  return jsonRes({
    status: "success",
    host: "h5-api.aoneroom.com",
    sections,
  });
}

async function handleFilterChannel(channelId, page, perPage, extraFilters = {}) {
  const resp = await fetch(`${H5_API_HOST}/wefeed-h5api-bff/subject/filter`, {
    method: "POST",
    headers: {
      ...buildApiHeaders(`${H5_API_HOST}/`, H5_API_HOST),
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      page: Math.max(1, page),
      perPage: Math.min(48, Math.max(1, perPage)),
      channelId,
      ...extraFilters,
    }),
  });
  const json = await resp.json();
  const rawItems = json?.data?.items || json?.data?.subjectList || [];
  const items = rawItems
    .map((x) => normalizeSubject(x, channelId === 2 ? 2 : 1))
    .filter((x) => x.title && x.subject_id);
  return jsonRes({
    status: "success",
    page,
    count: items.length,
    items,
  });
}

async function handleTrending(page, perPage) {
  const resp = await fetch(
    `${H5_API_HOST}/wefeed-h5api-bff/subject/trending?page=${page}&perPage=${perPage}`,
    { headers: buildApiHeaders(`${H5_API_HOST}/`, H5_API_HOST) }
  );
  const json = await resp.json();
  const rawItems = json?.data?.subjectList || json?.data?.items || [];
  const items = rawItems
    .map((x) => normalizeSubject(x))
    .filter((x) => x.title && x.subject_id);
  return jsonRes({ status: "success", page, count: items.length, items });
}

async function handleSuggest(query) {
  const resp = await fetch(`${H5_API_HOST}/wefeed-h5api-bff/subject/search-suggest`, {
    method: "POST",
    headers: {
      ...buildApiHeaders(`${MOVIEBOX_WEB}/`, MOVIEBOX_WEB),
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ keyword: query, per_page: 10 }),
  });
  const json = await resp.json();
  const raw = json?.data?.items || [];
  const suggestions = raw
    .map((x) => ({ title: x.word || x.title || "" }))
    .filter((x) => x.title);
  return jsonRes({ status: "success", suggestions });
}

async function handleSearch(query, page) {
  const searchUrl = `${MOVIEBOX_WEB}/web/searchResult?keyword=${encodeURIComponent(query)}&page=${page}`;
  const resp = await fetch(searchUrl, {
    headers: {
      "User-Agent": DESKTOP_UA,
      Accept: "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
      "Accept-Language": "en-US,en;q=0.9",
      Referer: `${MOVIEBOX_WEB}/`,
      "X-Forwarded-For": REGION_IP,
      "X-Real-IP": REGION_IP,
    },
  });
  const html = await resp.text();
  const items = parseNuxtSearchItems(html);
  return jsonRes({
    status: "success",
    query,
    page,
    count: items.length,
    items,
  });
}

/**
 * Decodes Nuxt 3 devalue flat-array payload embedded inside <script id="__NUXT_DATA__">
 * on moviebox.ph/web/searchResult?keyword=...
 */
function parseNuxtSearchItems(html) {
  const m = html.match(/<script[^>]*id="__NUXT_DATA__"[^>]*>([\s\S]*?)<\/script>/i);
  if (!m || !m[1]) return [];

  let arr;
  try {
    arr = JSON.parse(m[1]);
  } catch {
    return [];
  }
  if (!Array.isArray(arr)) return [];

  const memo = new Map();
  function resolve(val, depth = 0) {
    if (depth > 12) return null;
    if (typeof val === "number" && Number.isInteger(val) && val >= 0 && val < arr.length) {
      if (memo.has(val)) return memo.get(val);
      const raw = arr[val];
      if (
        Array.isArray(raw) &&
        raw.length === 2 &&
        typeof raw[0] === "string" &&
        (raw[0] === "ShallowReactive" || raw[0] === "Reactive" || raw[0] === "Ref")
      ) {
        const unwrapped = resolve(raw[1], depth + 1);
        memo.set(val, unwrapped);
        return unwrapped;
      }
      if (Array.isArray(raw)) {
        const out = [];
        memo.set(val, out);
        for (const el of raw) out.push(resolve(el, depth + 1));
        return out;
      }
      if (raw && typeof raw === "object") {
        const out = {};
        memo.set(val, out);
        for (const [k, v] of Object.entries(raw)) {
          out[k] = resolve(v, depth + 1);
        }
        return out;
      }
      memo.set(val, raw);
      return raw;
    }
    return val;
  }

  // Locate search payload object (key starting with "comparison-search:" or containing pager+items)
  const items = [];
  const seen = new Set();
  for (let i = 0; i < arr.length; i++) {
    const node = arr[i];
    if (node && typeof node === "object" && !Array.isArray(node)) {
      if ("subjectId" in node && "title" in node && "detailPath" in node) {
        const obj = resolve(i);
        if (obj && obj.subjectId && obj.title) {
          const norm = normalizeSubject(obj);
          if (norm.subject_id && !seen.has(norm.subject_id)) {
            seen.add(norm.subject_id);
            items.push(norm);
          }
        }
      }
    }
  }
  return items;
}

async function handleDetail(slug) {
  const resp = await fetch(
    `${H5_API_HOST}/wefeed-h5api-bff/detail?detailPath=${encodeURIComponent(slug)}`,
    { headers: buildApiHeaders(`${MOVIEBOX_WEB}/detail/${slug}`, MOVIEBOX_WEB) }
  );
  const text = await resp.text();
  return new Response(text, {
    status: resp.status,
    headers: { ...CORS_HEADERS, "Content-Type": "application/json; charset=utf-8" },
  });
}

async function handleRecommendations(slug) {
  // First fetch detail to get subjectId
  const detResp = await fetch(
    `${H5_API_HOST}/wefeed-h5api-bff/detail?detailPath=${encodeURIComponent(slug)}`,
    { headers: buildApiHeaders(`${MOVIEBOX_WEB}/detail/${slug}`, MOVIEBOX_WEB) }
  );
  const detJson = await detResp.json().catch(() => null);
  const sid = detJson?.data?.subject?.subjectId;
  if (!sid) return jsonRes({ items: [] });

  const recResp = await fetch(
    `${H5_API_HOST}/wefeed-h5api-bff/subject/detail-rec?subjectId=${encodeURIComponent(sid)}&page=1&perPage=12`,
    { headers: buildApiHeaders(`${H5_API_HOST}/`, H5_API_HOST) }
  );
  const recJson = await recResp.json().catch(() => null);
  const rawItems = recJson?.data?.items || recJson?.data?.subjectList || [];
  const items = rawItems.map((x) => normalizeSubject(x)).filter((x) => x.title && x.subject_id);
  return jsonRes({ status: "success", items });
}

async function resolveUpstreamStreams(subjectId, detailPath, se, ep) {
  const cookie = await ensureAccountCookie();
  const playReferer = `${NETFILM_ORIGIN}/spa/videoPlayPage/movies/${detailPath}?id=${subjectId}&type=/movie/detail`;
  const hdrs = buildApiHeaders(playReferer, NETFILM_ORIGIN, cookie);
  const qs = `subjectId=${encodeURIComponent(subjectId)}&se=${se}&ep=${ep}&detailPath=${encodeURIComponent(detailPath)}`;

  const endpoints = [
    `${H5_WEB_HOST}/wefeed-h5-bff/web/subject/play?${qs}`,
    `${H5_API_HOST}/wefeed-h5api-bff/subject/play?${qs}`,
    `${H5_API_HOST}/wefeed-h5api-bff/subject/download?${qs}`,
  ];

  const sources = [];
  const hls = [];
  const dash = [];
  const captions = [];
  const seenUrls = new Set();
  let firstStreamId = "";

  for (const epUrl of endpoints) {
    try {
      const r = await fetch(epUrl, { headers: hdrs });
      if (!r.ok) continue;
      const json = await r.json();
      const data = json?.data || {};

      const list = [...(data.streams || []), ...(data.downloads || [])];
      for (const s of list) {
        const u = s.url || s.playUrl || s.downloadUrl || "";
        if (!u || seenUrls.has(u)) continue;
        seenUrls.add(u);
        if (!firstStreamId && s.id) firstStreamId = String(s.id);

        const resStr = String(s.resolutions || s.resolution || "720").replace(/[^0-9]/g, "");
        const resLabel = resStr ? `${resStr}p` : "HD";
        sources.push({
          id: String(s.id || ""),
          resolution: resLabel,
          format: String(s.format || "MP4").toUpperCase(),
          url: u,
          size: String(s.size || "0"),
          duration: Number(s.duration || 0),
          codec: String(s.codecName || s.codec || "h264"),
          headers: {
            Referer: `${NETFILM_ORIGIN}/`,
            Origin: NETFILM_ORIGIN,
            "User-Agent": DESKTOP_UA,
          },
        });
      }

      for (const h of data.hls || []) {
        if (h?.url && !seenUrls.has(h.url)) {
          seenUrls.add(h.url);
          hls.push({
            id: String(h.id || ""),
            resolution: h.resolutions ? `${h.resolutions}p` : "HLS",
            format: "HLS",
            url: h.url,
            headers: { Referer: `${NETFILM_ORIGIN}/`, Origin: NETFILM_ORIGIN },
          });
        }
      }

      for (const d of data.dash || []) {
        if (d?.url && !seenUrls.has(d.url)) {
          seenUrls.add(d.url);
          dash.push({
            id: String(d.id || ""),
            resolution: d.resolutions ? `${d.resolutions}p` : "DASH",
            format: "DASH",
            url: d.url,
            headers: { Referer: `${NETFILM_ORIGIN}/`, Origin: NETFILM_ORIGIN },
          });
        }
      }

      for (const c of data.captions || []) {
        if (c?.url) captions.push(c);
      }

      // Once we have multiple MP4 sources from primary play endpoint, no need to spam extra mirrors
      if (sources.length >= 2) break;
    } catch {
      // Try next mirror endpoint
    }
  }

  return { sources, hls, dash, captions, firstStreamId, cookie, playReferer };
}

async function handleStreams(subjectId, detailPath, se, ep) {
  const result = await resolveUpstreamStreams(subjectId, detailPath, se, ep);
  return jsonRes({
    subject_id: subjectId,
    detail_path: detailPath,
    se,
    ep,
    has_resource: result.sources.length > 0 || result.hls.length > 0 || result.dash.length > 0,
    sources: result.sources,
    hls: result.hls,
    dash: result.dash,
    captions: result.captions,
  });
}

async function handleCaptions(subjectId, detailPath, se, ep) {
  const result = await resolveUpstreamStreams(subjectId, detailPath, se, ep);
  const captions = [...result.captions];

  if (captions.length === 0 && result.firstStreamId) {
    const capUrl = `${H5_API_HOST}/wefeed-h5api-bff/subject/caption?format=MP4&id=${encodeURIComponent(
      result.firstStreamId
    )}&subjectId=${encodeURIComponent(subjectId)}`;
    const r = await fetch(capUrl, {
      headers: buildApiHeaders(`${NETFILM_ORIGIN}/`, NETFILM_ORIGIN, result.cookie),
    });
    if (r.ok) {
      const json = await r.json().catch(() => null);
      for (const c of json?.data?.captions || []) {
        if (c?.url) captions.push(c);
      }
    }
  }

  return jsonRes({
    subject_id: subjectId,
    count: captions.length,
    captions,
  });
}

async function handleStreamProxy(request, subjectId, detailPath, se, ep, resPref) {
  const result = await resolveUpstreamStreams(subjectId, detailPath, se, ep);
  if (!result.sources.length) {
    return jsonRes({ error: "No stream available to proxy" }, 404);
  }

  // Pick requested resolution or highest available
  const sorted = [...result.sources].sort((a, b) => {
    const ra = parseInt(a.resolution, 10) || 0;
    const rb = parseInt(b.resolution, 10) || 0;
    return rb - ra;
  });
  const chosen =
    resPref !== "best"
      ? sorted.find((s) => s.resolution.includes(resPref)) || sorted[0]
      : sorted[0];

  const upstreamHeaders = new Headers({
    "User-Agent": DESKTOP_UA,
    Referer: `${NETFILM_ORIGIN}/`,
    Origin: NETFILM_ORIGIN,
  });
  const range = request.headers.get("Range");
  if (range) upstreamHeaders.set("Range", range);

  const mediaResp = await fetch(chosen.url, { headers: upstreamHeaders });
  const outHeaders = new Headers(mediaResp.headers);
  Object.entries(CORS_HEADERS).forEach(([k, v]) => outHeaders.set(k, v));

  return new Response(mediaResp.body, {
    status: mediaResp.status,
    headers: outHeaders,
  });
}

// ==================== Utilities ====================

function jsonRes(obj, status = 200, cacheControl = "no-store") {
  return new Response(JSON.stringify(obj), {
    status,
    headers: {
      ...CORS_HEADERS,
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": cacheControl,
    },
  });
}

async function withEdgeCache(request, ctx, ttlSeconds, producer) {
  const cache = caches.default;
  const cacheKey = new Request(request.url, { method: "GET" });
  const hit = await cache.match(cacheKey);
  if (hit) return hit;

  const response = await producer();
  if (response.status === 200) {
    const clone = new Response(response.body, response);
    clone.headers.set("Cache-Control", `public, max-age=${ttlSeconds}`);
    ctx.waitUntil(cache.put(cacheKey, clone.clone()));
    return clone;
  }
  return response;
}
