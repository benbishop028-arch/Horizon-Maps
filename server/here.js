// HERE live traffic and house numbers for Horizon Maps Plus (Google Play, phones and Android Auto only). Off until it is switched on; see README.md.
//
// GET  /here/tile/<z>/<x>/<y>   (header X-Plus-Session)   one square of the map with its traffic lines, as a vector tile
//                               (layer traffic_flow: kind, congestion, speed in km/h; layer traffic_incidents: roadworks, closures...). Switched on with HERE_TRAFFIC.
// POST /here/flow               the roads round the car or along a route as a list, with their normal speeds too. Dearer, and not used by the
//                               app: kept for arrival times later, with a switch of its own, HERE_ROUTES. Positions in 100 000ths of a degree:
//   { "circle": [lat, lon], "r": metres }   or   { "line": [lat, lon, lat, lon, ...], "r": metres }
// POST /here/find               one house number our own search files haven't got, when search is pressed or you stop typing for a moment (never for each letter). Switched on with
//                               HERE_SEARCH: { "q": what was typed, "at": [lat, lon] in 100ths of a degree (about 1 km), "cc": "GBR", "lang": "en" }
// The answers are HERE's own, passed straight on. A square is 3 km across or more in Britain, so its address says only roughly where; a route or
// a circle is in the body, never in the address.
//
// HERE's terms, and what keeps to them here:
// - one request from a phone is one request to HERE: never repeated, split, shared or kept
// - what HERE answers is never read, stored, logged, or given to our own traffic (server/traffic) or to anyone else
// - the key never leaves this server, and nothing HERE says when it refuses is passed on or logged
// Kept in D1: how many requests this month in all, and today's count for each subscriber under a code that changes every day.

const TILE = "https://traffic.vector.hereapi.com/v2/traffictiles/traffic/mc";   // (the flow of traffic, and roadworks, closures and accidents: one request for both)
export const ZOOM = [7, 13];              // the squares that may be asked for: many main roads are only in the ones from 13 on
const FLOW = "https://data.traffic.hereapi.com/v7/flow";
const FIND = "https://geocode.search.hereapi.com/v1/geocode";
const WAIT = 12000;                       // ms before giving up on HERE
const BODY = 12000;                       // characters: more than the longest route the app may send
export const CIRCLE = [100, 10000];       // metres: smallest and largest circle
export const WIDTH = [10, 200];           // metres each side of the route
export const POINTS = 300;                // HERE's most for a route
export const LENGTH = 400000;             // metres of route in one request (HERE's most is 500 km)

const say = (error, status, more = {}) => new Response(JSON.stringify({ error }), { status, headers: { "content-type": "application/json", "cache-control": "no-store", ...more } });
/** A setting that is a whole number. Missing or mistyped is 0, which means no requests: a typing mistake must never mean no limit. */
const number = v => /^\d{1,9}$/.test(String(v ?? "").trim()) ? Number(v) : 0;

/** HERE counts and charges for the squares, the lists and the addresses apart, so each has its own switch and limits. */
const KINDS = { tile: ["HERE_TRAFFIC", "HERE_MONTH_CAP", "HERE_DAY_LIMIT"], flow: ["HERE_ROUTES", "HERE_ROUTES_MONTH_CAP", "HERE_ROUTES_DAY_LIMIT"], find: ["HERE_SEARCH", "HERE_SEARCH_MONTH_CAP", "HERE_SEARCH_DAY_LIMIT"] };
export function settings(env, kind) {
  const [on, month, day] = KINDS[kind];
  return { kind, on: String(env[on] || "").trim().toLowerCase() === "on" && !!env.HERE_KEY && !!env.DB, month: number(env[month]), day: number(env[day]) };
}

// ------------------------------------------------------------------ what the app asks for, checked

const spot = (la, lo) => Number.isInteger(la) && Number.isInteger(lo) && Math.abs(la) <= 85e5 && Math.abs(lo) <= 18e6;
const metres = (a, b, c, d) => Math.hypot((c - a) * 1.1132, (d - b) * 1.1132 * Math.cos((a + c) / 2e5 * Math.PI / 180));

/** The "in" part of HERE's request, or null when it makes no sense or is too big. */
export function readArea(b) {
  if (!b || typeof b !== "object" || !Number.isInteger(b.r) || ("circle" in b) === ("line" in b)) return null;
  const within = ([least, most]) => b.r >= least && b.r <= most;
  if ("circle" in b) {
    const c = b.circle;
    if (!Array.isArray(c) || c.length !== 2 || !spot(c[0], c[1]) || !within(CIRCLE)) return null;
    return { type: "circle", center: { lat: c[0] / 1e5, lng: c[1] / 1e5 }, radius: b.r };
  }
  const l = b.line;
  if (!Array.isArray(l) || l.length < 4 || l.length % 2 || l.length > POINTS * 2 || !within(WIDTH)) return null;
  let far = 0;
  for (let i = 0; i < l.length; i += 2) {
    if (!spot(l[i], l[i + 1])) return null;
    if (i) far += metres(l[i - 2], l[i - 1], l[i], l[i + 1]);
  }
  if (!(far > 0) || far > LENGTH) return null;
  return { type: "corridor", corridor: polyline(l), radius: b.r };
}

/** The question for HERE's address search, or null when it isn't a house number or makes no sense. */
export function readFind(b) {
  if (!b || typeof b !== "object" || typeof b.q !== "string") return null;
  const q = b.q.trim();
  if (q.length < 4 || q.length > 120 || !/\d/.test(q) || !/\p{L}/u.test(q) || /[\u0000-\u001f\u007f]/.test(q)) return null;
  const p = new URLSearchParams({ q, types: "houseNumber", limit: "5" });
  if (b.at !== undefined) {
    if (!Array.isArray(b.at) || b.at.length !== 2 || !b.at.every(Number.isInteger) || Math.abs(b.at[0]) > 9000 || Math.abs(b.at[1]) > 18000) return null;
    p.set("at", b.at.map(v => (v / 100).toFixed(2)).join(","));
  }
  if (b.cc !== undefined) { if (!/^[A-Z]{3}$/.test(b.cc)) return null; p.set("in", "countryCode:" + b.cc); }
  if (b.lang !== undefined) { if (!/^[a-z]{2}(-[A-Z]{2})?$/.test(b.lang)) return null; p.set("lang", b.lang); }
  return p.toString();
}

const LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
/** HERE's "flexible polyline", from [lat, lon, lat, lon...] in 100 000ths of a degree. */
export function polyline(l) {
  let out = "";
  const put = n => { while (n > 31) { out += LETTERS[(n % 32) + 32]; n = Math.floor(n / 32); } out += LETTERS[n]; };
  put(1); put(5);   // (its version, and five decimals)
  for (let i = 0; i < l.length; i++) { const d = l[i] - (i > 1 ? l[i - 2] : 0); put(d < 0 ? -2 * d - 1 : 2 * d); }
  return out;
}

// ------------------------------------------------------------------ the limits (D1, so a restart doesn't clear them)

let ready = false;
export function resetHere() { ready = false; }
async function schema(db) {
  if (ready) return;
  await db.batch([
    "CREATE TABLE IF NOT EXISTS here_month (month TEXT NOT NULL, kind TEXT NOT NULL, n INTEGER NOT NULL, PRIMARY KEY (month, kind))",
    "CREATE TABLE IF NOT EXISTS here_day (day INTEGER NOT NULL, kind TEXT NOT NULL, who TEXT NOT NULL, n INTEGER NOT NULL, PRIMARY KEY (day, kind, who))",
  ].map(s => db.prepare(s)));
  ready = true;
}
const monthOf = now => new Date(now * 1000).toISOString().slice(0, 7);

/**
 * Counts one request before it is sent: "" when it may go, else which limit is used up. Checking and counting are one step in the database,
 * so many phones asking at the same moment can't go past a limit. A request HERE then fails to answer still counts, as HERE may charge for it.
 */
export async function take(db, who, now, { kind, month, day }) {
  await schema(db);
  if (month < 1) return "month";
  if (day < 1) return "day";
  const today = Math.floor(now / 86400);
  const mine = await db.prepare("INSERT INTO here_day (day, kind, who, n) VALUES (?, ?, ?, 1) ON CONFLICT (day, kind, who) DO UPDATE SET n = n + 1 WHERE n < ? RETURNING n").bind(today, kind, who, day).first();
  if (!mine) return "day";
  const all = await db.prepare("INSERT INTO here_month (month, kind, n) VALUES (?, ?, 1) ON CONFLICT (month, kind) DO UPDATE SET n = n + 1 WHERE n < ? RETURNING n").bind(monthOf(now), kind, month).first();
  return all ? "" : "month";
}
/** Yesterday's counts go (every 15 minutes, from worker.js). The monthly totals stay: they are only numbers. */
export async function cleanHere(db, now) {
  await schema(db);
  await db.prepare("DELETE FROM here_day WHERE day < ?").bind(Math.floor(now / 86400)).run();
}
/** For /health. It never asks HERE, as that would use up a request. */
export async function hereHealth(env, kind = "tile", now = Math.floor(Date.now() / 1000)) {
  const s = settings(env, kind), [on, month, day] = KINDS[kind];
  if (!env.HERE_KEY) return "off (no HERE_KEY)";
  if (!env.DB) return "off (no database bound)";
  if (!s.on) return `off (${on} is not on)`;
  if (!s.month || !s.day) return `off (${month} or ${day} is missing or not a number)`;
  await schema(env.DB);
  const r = await env.DB.prepare("SELECT n FROM here_month WHERE month = ? AND kind = ?").bind(monthOf(now), kind).first(), n = r ? r.n : 0;
  return n >= s.month ? "stopped until next month: the monthly cap is used up" : `on, ${Math.floor(n * 100 / s.month)}% of the monthly cap used`;
}

// ------------------------------------------------------------------ the requests
//
// The map on the phone tries again by itself after a 5xx, which would use up more requests. So a problem is a 4xx, and a used-up limit is a 429
// with the time until it starts again.

/** Seconds until tomorrow or next month (UTC). */
function until(full, now) {
  const d = new Date(now * 1000);
  return (full === "day" ? Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate() + 1) : Date.UTC(d.getUTCFullYear(), d.getUTCMonth() + 1, 1)) / 1000 - now;
}
/** Counts it, sends it once and passes the answer on. */
async function pass(env, s, install, code, now, get, address, init, type) {
  let full;
  try { full = await take(env.DB, await code("here:" + Math.floor(now / 86400) + ":" + install), now, s); }
  catch (e) { return say("unavailable", 424); }   // (not counted, so not sent)
  if (full) return say(full, 429, { "retry-after": String(until(full, now)) });
  let r;
  // (only the area or the address goes to HERE: nothing about the phone, not even its internet address)
  try { r = await get(address + (address.includes("?") ? "&" : "?") + "apiKey=" + encodeURIComponent(env.HERE_KEY), { ...init, signal: AbortSignal.timeout(WAIT) }); }
  catch (e) { return say("no answer", 424); }
  if (r.status === 204) return new Response(null, { status: 204, headers: { "cache-control": "no-store" } });   // (no traffic known in that square)
  if (r.status !== 200) { try { await r.body?.cancel(); } catch (e) { } return say("refused", 424); }
  return new Response(r.body, { status: 200, headers: { "content-type": type, "cache-control": "no-store" } });
}

/** [install]: whose Plus session it is, or null. [code]: a one-way code made from a text (worker.js). */
export async function hereTile(req, env, path, install, code, get = fetch, now = Math.floor(Date.now() / 1000)) {
  if (req.method !== "GET") return say("GET only", 405);
  if (!install) return say("not a Plus session", 401);
  const s = settings(env, "tile");
  if (!s.on) return say("off", 403);
  const m = /^\/here\/tile\/(\d{1,2})\/(\d{1,5})\/(\d{1,5})$/.exec(path), [z, x, y] = m ? m.slice(1).map(Number) : [];
  if (!m || z < ZOOM[0] || z > ZOOM[1] || x >= 2 ** z || y >= 2 ** z) return say("bad square", 400);
  return pass(env, s, install, code, now, get, `${TILE}/${z}/${x}/${y}/omv`, {}, "application/x-protobuf");
}

export async function hereFlow(req, env, install, code, get = fetch, now = Math.floor(Date.now() / 1000)) {
  if (req.method !== "POST") return say("POST only", 405);
  if (!install) return say("not a Plus session", 401);
  const s = settings(env, "flow");
  if (!s.on) return say("off", 403);
  const text = await req.text();
  let area = null;
  if (text.length <= BODY) try { area = readArea(JSON.parse(text)); } catch (e) { /* not JSON */ }
  if (!area) return say("bad area", 400);
  return pass(env, s, install, code, now, get, FLOW, { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ in: area, locationReferencing: ["shape"] }) }, "application/json");
}

export async function hereFind(req, env, install, code, get = fetch, now = Math.floor(Date.now() / 1000)) {
  if (req.method !== "POST") return say("POST only", 405);
  if (!install) return say("not a Plus session", 401);
  const s = settings(env, "find");
  if (!s.on) return say("off", 403);
  const text = await req.text();
  let ask = null;
  if (text.length <= 1000) try { ask = readFind(JSON.parse(text)); } catch (e) { /* not JSON */ }
  if (!ask) return say("bad address", 400);
  return pass(env, s, install, code, now, get, FIND + "?" + ask, {}, "application/json");
}
