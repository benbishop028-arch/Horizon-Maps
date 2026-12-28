// Horizon Maps Plus key server (a Cloudflare Worker). See README.md for setting it up.
//
// POST /session            the app asks for access. Body: { install, purchaseToken, product, package, version }.
//                          Plus subscribers (checked with Google Play) get a session for TomTom that lasts an hour. App versions
//                          with the MapLibre map send map:"maplibre" and get no Mapbox token. Older Mapbox versions of the app
//                          still get an hour-long Mapbox token (Plus: the full map; free: the map engine only) until they're gone.
// ANY  /tomtom/<path>      a TomTom request from a Plus subscriber (header X-Plus-Session), passed on with the real TomTom key.
// POST /session {want:"reports"}   a session for shared road reports only (any edition, free or Plus; no Mapbox token).
// GET  /reports?bbox=w,s,e,n       shared road reports in a box (header X-Report-Session). Shared on a grid, like incidents.
// POST /reports                    a new report: { type, lat, lon, heading?, accuracy? }.
// POST /reports/<id>/vote          { vote: "still_there" | "no_longer_there" }.
// GET  /partner                    whether reports are swapped with another app yet: { get, send } (for the app's first-time setup).
// GET  /partner/reports            our own drivers' reports for another app's server, with its key (off until set up; see partners.js).
// /trips, /t/<id>                 live trip sharing: see trips.js.
// GET  /here/tile/<z>/<x>/<y>     HERE live traffic for Plus subscribers (off until switched on): see here.js. (POST /here/flow: the same as a list.)
// GET  /weather?lat=..&lon=..      the weather, for the Google Play version: see weather.js.
// Reports are kept in Cloudflare D1 (binding DB); see reports.js and README.md.
//
// Secrets (set with `wrangler secret put NAME`): TOMTOM_KEY, HERE_KEY, SESSION_SECRET, GOOGLE_SERVICE_ACCOUNT, and (only while old Mapbox
// versions of the app are still in use) MAPBOX_USER, MAPBOX_SECRET.
// The keys never leave this server: the app only ever sees hour-long tokens.

import * as R from "./reports.js";
import * as P from "./partners.js";
import { trips, cleanTrips } from "./trips.js";
import { weather } from "./weather.js";
import { hereTile, hereFlow, cleanHere, hereHealth } from "./here.js";

const PACKAGE = "com.headunit.nav.play";
const PRODUCT = "horizon_plus";
const HOUR = 3600;
// what an hour-long Mapbox token may do: Plus gets the full map (3D, satellite, traffic) and Mapbox's routes and search;
// the free version only what the map engine needs to start (its map itself comes from OpenStreetMap)
const PLUS_SCOPES = ["styles:read", "styles:tiles", "fonts:read", "datasets:read", "vision:read"];
const FREE_SCOPES = ["fonts:read"];
// TomTom services a Plus session may use (nothing else gets through)
const TOMTOM_PATHS = ["search/2/", "routing/1/", "traffic/services/", "maps/orbis/", "map/1/", "search/3/"];

export default {
  async fetch(req, env, ctx) {
    const url = new URL(req.url);
    try {
      if (url.pathname === "/session" && req.method === "POST") return await session(req, env);
      if (url.pathname.startsWith("/tomtom/")) return await tomtom(req, env, url, ctx);
      if (url.pathname === "/partner") return json(P.partnerState(env));
      if (url.pathname === "/partner/reports") return await partnerReports(req, env, ctx);
      if (url.pathname === "/reports" || url.pathname.startsWith("/reports/")) return await reports(req, env, url, ctx);
      if (url.pathname === "/trips" || url.pathname.startsWith("/trips/") || url.pathname.startsWith("/t/"))
        return await trips(req, env, url, () => reportInstall(env, req.headers.get("x-report-session")));
      if (url.pathname.startsWith("/here/")) {
        const s = req.headers.get("x-plus-session"), who = await verify(env, s) ? String(s).split(".")[0] : null, code = text => hmac(env, text);
        if (url.pathname === "/here/flow") return await hereFlow(req, env, who, code);
        return await hereTile(req, env, url.pathname, who, code);
      }
      if (url.pathname === "/weather") return await weather(req, url);
      if (url.pathname === "/health") return await health(env);
      if (url.pathname === "/") return new Response("Horizon Maps key server", { status: 200 });
      return new Response("Not found", { status: 404 });
    } catch (e) {
      return json({ error: String(e && e.message || e) }, 500);
    }
  },
  // every 15 minutes (wrangler.toml [triggers]): expired reports are deleted, and any other report sources are read
  async scheduled(event, env, ctx) {
    if (!env.DB) return;
    const now = Math.floor(Date.now() / 1000);
    // (every minute: only the other app's reports, and nothing at all while that's switched off)
    if (event && event.cron === EVERY_MINUTE) return await P.readPartners(env, now);
    await R.ensureSchema(env.DB);
    await R.cleanUp(env.DB, now);
    try { await P.forgetPartners(env); } catch (e) { /* tried again next time */ }
    try { await cleanTrips(env.DB, now); } catch (e) { /* never stops the reports' own work */ }
    try { await cleanHere(env.DB, now); } catch (e) { /* tried again next time */ }
    for (const feed of FEEDS) {
      try { await R.ingest(env.DB, feed.source, await feed.fetch(env, now), now); } catch (e) { /* one feed failing never stops the rest */ }
    }
  },
};

// Other report sources, read every 15 minutes into the same store (none yet). Each is { source, fetch(env, now) }: `source` must
// be listed in SOURCES in reports.js, and fetch returns items shaped { ref, type, lat, lon, heading?, created?, expires? }.
// For example a road authority's feed, or reports from Roadbeacon's Nostr relays, turned into those items.
const FEEDS = [];
const EVERY_MINUTE = "* * * * *";

// Our own drivers' reports for the other app's server (partners.js). Without the right key it's as if this didn't exist.
async function partnerReports(req, env, ctx) {
  if (!env.DB || req.method !== "GET" || !await P.partnerFor(env, req)) return json({ error: "not found" }, 404);
  const key = new Request("https://reports.cache.invalid/partner");
  const hit = await caches.default.match(key);
  if (hit) return json(await hit.json());
  await R.ensureSchema(env.DB);
  const out = await P.partnerList(env.DB, Math.floor(Date.now() / 1000));
  const keep = new Response(JSON.stringify(out), { headers: { "content-type": "application/json", "cache-control": "public, max-age=30" } });
  if (ctx && ctx.waitUntil) ctx.waitUntil(caches.default.put(key, keep)); else await caches.default.put(key, keep);
  return json(out);
}

function json(o, status = 200) {
  return new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json", "cache-control": "no-store" } });
}

// ------------------------------------------------------------------ set-up check
// Open /health to see whether each key works. It never shows a key or a token, only "ok" or a short reason, and the answer is kept
// for a minute so nobody can use this page to run up Mapbox, TomTom or Google requests.
let healthCache = { at: 0, body: null };
async function health(env) {
  if (healthCache.body && Date.now() - healthCache.at < 60000) return json(healthCache.body);
  const safe = (e, prefix, fallback) => { const m = String(e && e.message || e); return m.startsWith(prefix) ? m : fallback; };
  const out = {};
  for (const k of ["TOMTOM_KEY", "SESSION_SECRET", "GOOGLE_SERVICE_ACCOUNT"]) if (!env[k]) out[k] = "missing";
  out.mapbox = "not set (only old Mapbox versions of the app need it)"; out.tomtom = "not checked"; out.google = "not checked";
  if (env.MAPBOX_USER && env.MAPBOX_SECRET) {
    try { await newMapboxToken(env, PLUS_SCOPES); out.mapbox = "ok"; }
    catch (e) { out.mapbox = safe(e, "Mapbox token: HTTP", "could not reach Mapbox"); }
  }
  if (env.TOMTOM_KEY) {
    try {
      const r = await fetch(`https://api.tomtom.com/search/2/geocode/london.json?limit=1&key=${encodeURIComponent(env.TOMTOM_KEY)}`);
      out.tomtom = r.ok ? "ok" : "TomTom: HTTP " + r.status;
    } catch (e) { out.tomtom = "could not reach TomTom"; }
  }
  if (env.GOOGLE_SERVICE_ACCOUNT) {
    try { await googleAccessToken(env); out.google = "ok (signed in; Play permission is checked at the first purchase)"; }
    catch (e) { out.google = safe(e, "Google sign-in: HTTP", "the Google file could not be read: check it was pasted whole, from { to }"); }
  }
  // shared road reports: the database is bound and answers (nothing is read from it)
  if (!env.DB) out.reports = "no database bound (see README.md, Shared road reports)";
  else { try { await R.ensureSchema(env.DB); await env.DB.prepare("SELECT 1").first(); out.reports = "ok"; } catch (e) { out.reports = "the database did not answer"; } }
  if (env.DB) try { out.partners = await P.partnerHealth(env); } catch (e) { out.partners = "the database did not answer"; }
  try { out.here = await hereHealth(env); out.hereRoutes = await hereHealth(env, "flow"); } catch (e) { out.here = "the database did not answer"; }
  healthCache = { at: Date.now(), body: out };
  return json(out);
}

// ------------------------------------------------------------------ the app's session

async function session(req, env) {
  const body = await req.json().catch(() => ({}));
  const install = String(body.install || "").slice(0, 64);
  if (!/^[0-9a-f-]{16,64}$/i.test(install)) return json({ error: "bad install id" }, 400);
  // shared road reports only: no Mapbox token and no Play check, so any edition can ask (with an install ID of its own, which is
  // never sent together with a purchase)
  if (body.want === "reports") {
    if (!env.SESSION_SECRET) return json({ error: "not set up" }, 503);
    if (tooManySessions(req)) return json({ error: "too many" }, 429);
    return json({ reports: await sign(env, "r:" + install, Math.floor(Date.now() / 1000) + 6 * HOUR), expiresIn: 6 * HOUR });
  }
  let plus = false, checked = false;
  const token = String(body.purchaseToken || "");
  if (token) {
    plus = await subscriptionActive(env, token);
    checked = true;
  }
  // the MapLibre app needs no Mapbox token; old Mapbox versions still get one, while the Mapbox secrets are set
  let out;
  if (body.map === "maplibre") out = { mapbox: "", expiresIn: HOUR, plus, checked };
  else {
    if (!env.MAPBOX_USER || !env.MAPBOX_SECRET) return json({ error: "this version of the app is too old: please update" }, 410);
    const { token: mapbox, expiresIn } = await mapboxToken(env, plus ? PLUS_SCOPES : FREE_SCOPES);
    out = { mapbox, expiresIn, plus, checked };
  }
  if (plus) out.session = await sign(env, install, Math.floor(Date.now() / 1000) + HOUR);
  return json(out);
}

// an hour-long public token, made from the account's secret token (Mapbox's temporary tokens can't last longer than an hour)
// Everyone with the same scopes can share one: it is made once and handed out for 20 minutes (so thousands of phones asking cost
// Mapbox a few token requests an hour, not one each), and the app is told how long that copy has left.
const mapboxCache = new Map();
async function mapboxToken(env, scopes) {
  const key = scopes.join(",");
  const now = Math.floor(Date.now() / 1000);
  const hit = mapboxCache.get(key);
  if (hit && hit.reuseUntil > now) return { token: hit.token, expiresIn: Math.max(300, hit.expires - now) };
  const made = await newMapboxToken(env, scopes);
  mapboxCache.set(key, { token: made.token, expires: now + HOUR, reuseUntil: now + 20 * 60 });
  return { token: made.token, expiresIn: HOUR };
}

async function newMapboxToken(env, scopes) {
  const expires = new Date(Date.now() + HOUR * 1000).toISOString();
  const r = await fetch(`https://api.mapbox.com/tokens/v2/${env.MAPBOX_USER}?access_token=${env.MAPBOX_SECRET}`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ expires, scopes }),
  });
  if (!r.ok) throw new Error("Mapbox token: HTTP " + r.status);
  return { token: (await r.json()).token };
}

// ------------------------------------------------------------------ Google Play: is this subscription paid up?

async function subscriptionActive(env, purchaseToken) {
  const access = await googleAccessToken(env);
  const r = await fetch(`https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE}/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`,
    { headers: { authorization: "Bearer " + access } });
  // Only a token Google says it doesn't know means "no subscription". Any other problem (Google busy, the service account not set
  // up yet) is an error, so the app keeps what it had instead of switching a paying person's Plus off.
  if (r.status === 400 || r.status === 404 || r.status === 410) return false;
  if (!r.ok) throw new Error("Google Play check: HTTP " + r.status);
  const s = await r.json();
  // (a subscription that has been cancelled, so it won't renew, still works until the end of what was paid for: the expiry check below)
  const okState = ["SUBSCRIPTION_STATE_ACTIVE", "SUBSCRIPTION_STATE_IN_GRACE_PERIOD", "SUBSCRIPTION_STATE_CANCELED"].includes(s.subscriptionState);
  const okProduct = (s.lineItems || []).some(li => li.productId === PRODUCT && (li.expiryTime ? Date.parse(li.expiryTime) > Date.now() : s.subscriptionState !== "SUBSCRIPTION_STATE_CANCELED"));
  return okState && okProduct;
}

let cachedGoogle = { token: "", until: 0 };

// a service account's sign-in, done by hand (a signed JWT swapped for an access token), so no libraries are needed
async function googleAccessToken(env) {
  const now = Math.floor(Date.now() / 1000);
  if (cachedGoogle.token && cachedGoogle.until > now + 60) return cachedGoogle.token;
  const sa = JSON.parse(env.GOOGLE_SERVICE_ACCOUNT);
  const head = b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = b64url(JSON.stringify({
    iss: sa.client_email, scope: "https://www.googleapis.com/auth/androidpublisher",
    aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600,
  }));
  const key = await crypto.subtle.importKey("pkcs8", pemToBytes(sa.private_key), { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(head + "." + claim)));
  const jwt = head + "." + claim + "." + b64urlBytes(sig);
  const r = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=" + jwt,
  });
  if (!r.ok) throw new Error("Google sign-in: HTTP " + r.status);
  const t = await r.json();
  cachedGoogle = { token: t.access_token, until: now + (t.expires_in || 3600) };
  return t.access_token;
}

function pemToBytes(pem) {
  const b = atob(pem.replace(/-----[^-]+-----/g, "").replace(/\s+/g, ""));
  return Uint8Array.from(b, c => c.charCodeAt(0));
}
function b64url(s) { return b64urlBytes(new TextEncoder().encode(s)); }
function b64urlBytes(bytes) {
  let s = ""; for (const b of bytes) s += String.fromCharCode(b);
  return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

// ------------------------------------------------------------------ TomTom, for Plus sessions

async function hmac(env, text) {
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(env.SESSION_SECRET), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  return b64urlBytes(new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(text))));
}
async function sign(env, install, exp) { return `${install}.${exp}.${await hmac(env, install + "." + exp)}`; }
async function verify(env, s) {
  const [install, exp, sig] = String(s || "").split(".");
  if (!install || !exp || !sig) return false;
  // (a reports session, "r:<install>", is never a Plus session)
  if (install.startsWith("r:")) return false;
  if (Number(exp) < Date.now() / 1000) return false;
  return sig === await hmac(env, install + "." + exp);
}

// ------------------------------------------------------------------ traffic incidents, shared between Plus users
//
// Phones ask for the incidents in a box round them every few minutes. Everyone in the same part of town asks nearly the same
// thing, so the box is moved to a fixed grid (every phone in the same 0.1 degree square, about 7 to 11 km, asks for the same, slightly
// larger box) and the answer is kept for 90 seconds. Most requests then never reach TomTom, which is quicker for the phone and uses
// far less of the TomTom allowance. The phone gets everything it asked for, plus a little more round the edges.
//
// Nothing is logged or stored about who asked: the kept answer is only the incidents of that square, under a key made of the
// square and the language, and the phone's address is never passed to TomTom.
const INCIDENT_PATH = "maps/orbis/traffic/incidents/details";
const INCIDENT_TTL = 90;        // seconds an answer is kept
const GRID = 0.1;               // degrees: phones within one square share an answer
const MARGIN = 0.05;            // degrees added all round: a phone anywhere in its square still gets the whole box it asked for
const MAX_HALF = 0.4;           // degrees: bigger requests than the app ever makes go straight through, uncached

function snapIncidentBox(q) {
  const b = String(q.get("bbox") || "").split(",").map(Number);
  if (b.length !== 4 || b.some(v => !Number.isFinite(v))) return null;
  const [minLon, minLat, maxLon, maxLat] = b;
  const halfLon = (maxLon - minLon) / 2, halfLat = (maxLat - minLat) / 2;
  if (!(halfLon > 0 && halfLat > 0) || halfLon > MAX_HALF || halfLat > MAX_HALF) return null;
  if (Math.abs(minLat) > 85 || Math.abs(maxLat) > 85 || Math.abs(minLon) > 180 || Math.abs(maxLon) > 180) return null;
  const cLon = Math.round(((minLon + maxLon) / 2) / GRID) * GRID, cLat = Math.round(((minLat + maxLat) / 2) / GRID) * GRID;
  const hLon = Math.ceil((halfLon + MARGIN) / MARGIN) * MARGIN, hLat = Math.ceil((halfLat + MARGIN) / MARGIN) * MARGIN;
  const f = v => Number(v.toFixed(4));
  return [f(cLon - hLon), f(cLat - hLat), f(cLon + hLon), f(cLat + hLat)];
}

// ------------------------------------------------------------------ a fair-use limit for each subscriber
//
// One Plus subscriber can't use up the TomTom allowance for everyone else: each install gets this many requests that really reach
// TomTom (answers shared from the incidents cache don't count) per day (UTC), and a burst limit for a runaway loop. It is kept in
// this server's memory, so it is a soft limit: a restart of the server clears the counts, and a very busy day spread over several
// of Cloudflare's data centres can go a little over. That is enough to stop one phone running up a bill; for exact counts it would
// need Cloudflare's storage (Durable Objects), which needs setting up.
const DAILY_LIMIT = 1500;       // requests to TomTom per install per day (an ordinary day is under 150)
const BURST_LIMIT = 120;        // per install per minute
const usage = new Map();        // install -> { day, n, minute, m }

function overLimit(install) {
  const now = Date.now();
  const day = Math.floor(now / 86400000), minute = Math.floor(now / 60000);
  let u = usage.get(install);
  if (!u || u.day !== day) { u = { day, n: 0, minute, m: 0 }; usage.set(install, u); }
  if (u.minute !== minute) { u.minute = minute; u.m = 0; }
  if (u.n >= DAILY_LIMIT || u.m >= BURST_LIMIT) return true;
  u.n++; u.m++;
  // (old days are dropped now and then, so the table can't grow without end)
  if (usage.size > 5000) for (const [k, v] of usage) if (v.day !== day) usage.delete(k);
  return false;
}

async function tomtom(req, env, url, ctx) {
  const sess = req.headers.get("x-plus-session");
  if (!await verify(env, sess)) return new Response("Not a Plus session", { status: 401 });
  const install = String(sess).split(".")[0];
  const path = url.pathname.slice("/tomtom/".length);
  if (!TOMTOM_PATHS.some(p => path.startsWith(p))) return new Response("Not allowed", { status: 403 });
  const q = new URLSearchParams(url.search);
  q.delete("key");
  const headers = { "content-type": req.headers.get("content-type") || "application/json" };
  // (the traffic incidents service is told which details to send in a header of its own)
  for (const h of ["attributes", "tomtom-api-version", "accept-language"]) { const v = req.headers.get(h); if (v) headers[h] = v; }

  // incidents in a box: one shared answer for everyone in the same grid square (see above)
  let cacheKey = null;
  if (req.method === "GET" && path === INCIDENT_PATH) {
    const box = snapIncidentBox(q);
    if (box) {
      q.set("bbox", box.join(","));
      const parts = ["apiVersion", "timeValidity", "language", "bbox"].map(k => k + "=" + (q.get(k) || ""));
      cacheKey = new Request("https://incidents.cache.invalid/?" + parts.join("&") + "&a=" + encodeURIComponent((headers["attributes"] || "") + "|" + (headers["tomtom-api-version"] || "")));
      const hit = await caches.default.match(cacheKey);
      if (hit) return new Response(hit.body, { status: 200, headers: { "content-type": hit.headers.get("content-type") || "application/json", "x-incidents": "shared" } });
    }
  }

  // (counted here: from this point the request goes to TomTom)
  if (overLimit(install)) return new Response("Daily limit reached for this subscription. It resets at midnight UTC.", { status: 429, headers: { "retry-after": "3600" } });
  q.set("key", env.TOMTOM_KEY);
  const init = { method: req.method, headers };
  if (req.method !== "GET" && req.method !== "HEAD") init.body = await req.arrayBuffer();
  const r = await fetch(`https://api.tomtom.com/${path}?${q}`, init);
  const type = r.headers.get("content-type") || "application/json";
  if (cacheKey && r.status === 200) {
    // (only a good answer is kept; a refusal or an error is never shared)
    const body = await r.arrayBuffer();
    const keep = new Response(body, { status: 200, headers: { "content-type": type, "cache-control": "public, max-age=" + INCIDENT_TTL } });
    if (ctx && ctx.waitUntil) ctx.waitUntil(caches.default.put(cacheKey, keep)); else await caches.default.put(cacheKey, keep);
    return new Response(body, { status: 200, headers: { "content-type": type, "x-incidents": "fresh" } });
  }
  return new Response(r.body, { status: r.status, headers: { "content-type": type } });
}

// ------------------------------------------------------------------ shared road reports (see reports.js)

// A reports session is "r:<install>.<expiry>.<signature>", signed like the Plus session but never accepted for TomTom.
async function reportInstall(env, s) {
  const [who, exp, sig] = String(s || "").split(".");
  if (!who || !exp || !sig || !who.startsWith("r:")) return null;
  if (Number(exp) < Date.now() / 1000) return null;
  if (sig !== await hmac(env, who + "." + exp)) return null;
  return who.slice(2);
}

// A soft limit on new report sessions from one internet address (kept in memory only, as a short hash, and forgotten within the
// hour), so nobody can make thousands of install IDs to get round the per-install limits.
const SESSIONS_PER_HOUR = 20;
const sessionCount = new Map();
function tooManySessions(req) {
  const ip = req.headers.get("cf-connecting-ip") || "";
  if (!ip) return false;
  let h = 0; for (let i = 0; i < ip.length; i++) h = (h * 31 + ip.charCodeAt(i)) | 0;
  const hour = Math.floor(Date.now() / 3600000);
  const key = hour + ":" + h;
  const n = (sessionCount.get(key) || 0) + 1;
  sessionCount.set(key, n);
  if (sessionCount.size > 5000) for (const k of sessionCount.keys()) if (!k.startsWith(hour + ":")) sessionCount.delete(k);
  return n > SESSIONS_PER_HOUR;
}

const REPORTS_TTL = 20;   // seconds a box's answer is shared: short, so a new report reaches other drivers quickly

async function reports(req, env, url, ctx) {
  if (!env.DB || !env.SESSION_SECRET) return json({ error: "reports are not set up on this server" }, 503);
  const install = await reportInstall(env, req.headers.get("x-report-session"));
  if (!install) return json({ error: "no session" }, 401);
  const db = env.DB;
  await R.ensureSchema(db);
  const now = Math.floor(Date.now() / 1000);
  const rules = R.readRules(env);
  const country = String(req.cf && req.cf.country || "").toUpperCase();
  const off = rules[country] || [];

  if (url.pathname === "/reports" && req.method === "GET") {
    const box = snapIncidentBox(url.searchParams);
    if (!box) return json({ error: "bbox must be west,south,east,north and under 0.8 degrees across" }, 400);
    // one shared answer for everyone in the same grid square, kept for a few seconds
    const key = new Request("https://reports.cache.invalid/?bbox=" + box.join(","));
    let list = null;
    const hit = await caches.default.match(key);
    if (hit) list = (await hit.json()).reports;
    if (!list) {
      list = await R.inBox(db, box, now);
      const keep = new Response(JSON.stringify({ reports: list }), { headers: { "content-type": "application/json", "cache-control": "public, max-age=" + REPORTS_TTL } });
      if (ctx && ctx.waitUntil) ctx.waitUntil(caches.default.put(key, keep)); else await caches.default.put(key, keep);
    }
    // (the country's rules apply to what's sent, never to what's kept, so one cached answer serves everyone)
    return json({ reports: list.filter(r => !off.includes(r.type) && r.expires > now), bbox: box, at: now, rules, partner: P.partnerState(env), ttl: REPORTS_TTL });
  }
  if (url.pathname === "/reports" && req.method === "POST") {
    const body = await req.json().catch(() => null);
    const r = await R.createUserReport(db, env.SESSION_SECRET, install, body, now, off);
    return json({ ...r.body, rules }, r.status);
  }
  const m = url.pathname.match(/^\/reports\/([0-9a-f]{1,64})\/vote$/);
  if (m && req.method === "POST") {
    const body = await req.json().catch(() => null);
    const r = await R.voteOn(db, env.SESSION_SECRET, install, m[1], body, now);
    return json(r.body, r.status);
  }
  return json({ error: "not found" }, 404);
}
