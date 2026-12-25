// Live trip sharing: a link that shows where someone is and when they'll arrive, until they get there.
//
// POST   /trips            start: { town, total, mi, ...state } → { id, key, url, until }   (header X-Report-Session, as for reports)
// PUT    /trips/<id>       the latest state, over the one before: { key, lat, lon, h, secs, left, near, line? }
// POST   /trips/<id>/stop  stop: { key, arrived }. The position and the line are deleted at once
// GET    /t/<id>           the web page (trip-page.js)          GET /t/<id>/now?v=<line version>   what it shows
//
// Kept: the latest position only, never where the car has been, and the town rather than the destination (the app also leaves off the end of
// the line and stops sending positions close to the end). Everything goes 8 hours after the start at most, or an hour after the last update.
import { page } from "./trip-page.js";

const MOST = 8 * 3600, QUIET = 3600, AFTER = 3600, AT_ONCE = 5, EACH_DAY = 40;
const enc = new TextEncoder();
let ready = false;
export function resetTrips() { ready = false; }

async function schema(db) {
  if (ready) return;
  await db.batch([
    // (state: live, near, arrived, stopped. at: the last update. until: when the row goes)
    `CREATE TABLE IF NOT EXISTS trips (id TEXT PRIMARY KEY, key TEXT NOT NULL, who TEXT NOT NULL, state TEXT NOT NULL, town TEXT NOT NULL, total INTEGER NOT NULL,
       mi INTEGER NOT NULL, lat REAL, lon REAL, h INTEGER, arrive INTEGER, left INTEGER, line TEXT, v INTEGER NOT NULL DEFAULT 0, started INTEGER NOT NULL,
       at INTEGER NOT NULL, until INTEGER NOT NULL)`,
    `CREATE INDEX IF NOT EXISTS trips_until ON trips(until)`,
    `CREATE INDEX IF NOT EXISTS trips_who ON trips(who)`,
    `CREATE TABLE IF NOT EXISTS trip_quota (who TEXT NOT NULL, day INTEGER NOT NULL, n INTEGER NOT NULL, PRIMARY KEY (who, day))`,
  ].map(s => db.prepare(s)));
  ready = true;
}

const hex = b => [...new Uint8Array(b)].map(x => x.toString(16).padStart(2, "0")).join("");
const sha = async s => hex(await crypto.subtle.digest("SHA-256", enc.encode(s)));
function secret(n) { return btoa(String.fromCharCode(...crypto.getRandomValues(new Uint8Array(n)))).replace(/\+/g, "-").replace(/\//g, "_").replace(/=/g, ""); }
const whole = (x, a, b) => Number.isFinite(x) && x >= a && x <= b ? Math.round(x) : null;

/** What the app sent, checked: null when it makes no sense. */
export function readState(b, now) {
  if (!b || typeof b !== "object") return null;
  const near = b.near === true;
  const s = { state: near ? "near" : "live", lat: null, lon: null, h: null, arrive: whole(b.secs, 0, 7 * 86400) == null ? null : now + Math.round(b.secs), left: whole(b.left, 0, 2e7), line: undefined };
  if (!near && b.lat != null) {
    if (!Number.isFinite(b.lat) || !Number.isFinite(b.lon) || Math.abs(b.lat) > 90 || Math.abs(b.lon) > 180) return null;
    s.lat = Math.round(b.lat * 1e5) / 1e5; s.lon = Math.round(b.lon * 1e5) / 1e5; s.h = whole(b.h, 0, 360);
  }
  // the way ahead: [lat, lon, lat, lon...] in 100 000ths of a degree
  if (Array.isArray(b.line)) {
    if (b.line.length > 1200 || b.line.length % 2 || !b.line.every((x, i) => Number.isInteger(x) && Math.abs(x) <= (i % 2 ? 18e6 : 9e6))) return null;
    s.line = b.line.length >= 4 ? JSON.stringify(b.line) : "";
  }
  return s;
}

export async function startTrip(db, who, body, now, site) {
  await schema(db);
  const s = readState(body, now);
  if (!s) return { status: 400, body: { error: "bad trip" } };
  const me = await sha("trip:" + who), day = Math.floor(now / 86400);
  const on = await db.prepare("SELECT COUNT(*) AS n FROM trips WHERE who = ? AND until > ? AND state IN ('live', 'near')").bind(me, now).first();
  const q = await db.prepare("SELECT n FROM trip_quota WHERE who = ? AND day = ?").bind(me, day).first();
  if ((on && on.n >= AT_ONCE) || (q && q.n >= EACH_DAY)) return { status: 429, body: { error: "too many" } };
  // (no control characters, and nothing that could be a link: the name is shown on our own page)
  const town = String(body.town || "").replace(/[\u0000-\u001f\u007f<>]/g, "").replace(/\S*(:\/\/|www\.)\S*/gi, "").trim().slice(0, 60);
  const id = secret(15), key = secret(24), until = now + MOST;
  await db.batch([
    db.prepare("INSERT INTO trips (id, key, who, state, town, total, mi, lat, lon, h, arrive, left, line, v, started, at, until) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?)")
      .bind(id, await sha(key), me, s.state, town, whole(body.total, 0, 2e7) || 0, body.mi === true ? 1 : 0, s.lat, s.lon, s.h, s.arrive, s.left, s.line || "", now, now, until),
    db.prepare("INSERT INTO trip_quota (who, day, n) VALUES (?, ?, 1) ON CONFLICT (who, day) DO UPDATE SET n = n + 1").bind(me, day),
  ]);
  return { status: 201, body: { id, key, url: site.replace(/\/+$/, "") + "/t/" + id, until } };
}

/** The row, when it's still going and [key] is right. */
async function mine(db, id, key, now) {
  await schema(db);
  const r = await db.prepare("SELECT key, state, until, at FROM trips WHERE id = ?").bind(id).first();
  if (!r || r.until <= now || (r.state !== "live" && r.state !== "near") || now - r.at > QUIET) return null;
  return r.key === await sha(String(key || "")) ? r : null;
}

export async function updateTrip(db, id, body, now) {
  const r = await mine(db, id, body && body.key, now);
  if (!r) return { status: 404, body: { error: "gone" } };
  const s = readState(body, now);
  if (!s) return { status: 400, body: { error: "bad trip" } };
  if (now - r.at < 2) return { status: 200, body: { ok: true } };
  const line = s.state === "near" ? "" : s.line;   // (nothing on the map close to the end)
  await db.prepare("UPDATE trips SET state = ?, lat = ?, lon = ?, h = ?, arrive = ?, left = ?, at = ?" + (line === undefined ? "" : ", line = ?, v = v + 1") + " WHERE id = ?")
    .bind(...[s.state, s.lat, s.lon, s.h, s.arrive, s.left, now], ...(line === undefined ? [] : [line]), id).run();
  return { status: 200, body: { ok: true } };
}

export async function stopTrip(db, id, body, now) {
  const r = await mine(db, id, body && body.key, now);
  if (!r) return { status: 404, body: { error: "gone" } };
  await db.prepare("UPDATE trips SET state = ?, lat = NULL, lon = NULL, h = NULL, arrive = ?, left = NULL, line = '', v = v + 1, at = ?, until = ? WHERE id = ?")
    .bind(body.arrived === true ? "arrived" : "stopped", body.arrived === true ? now : null, now, now + AFTER, id).run();
  return { status: 200, body: { ok: true } };
}

/** What the page shows. A link that never was and one that has gone look the same. */
export async function tripNow(db, id, v, now) {
  await schema(db);
  const r = await db.prepare("SELECT state, town, total, mi, lat, lon, h, arrive, left, line, v, at, until FROM trips WHERE id = ?").bind(id).first();
  if (!r || r.until <= now || ((r.state === "live" || r.state === "near") && now - r.at > QUIET)) return { state: "gone", now };
  const o = { state: r.state, now, at: r.at, town: r.town, arrive: r.arrive, mi: r.mi === 1 };
  if (r.state === "live" || r.state === "near") { o.left = r.left; o.total = r.total; }
  if (r.state === "live") { o.lat = r.lat; o.lon = r.lon; o.h = r.h; o.v = r.v; if (r.v !== v) o.line = r.line ? JSON.parse(r.line) : []; }
  return o;
}

export async function cleanTrips(db, now) {
  await schema(db);
  await db.batch([
    db.prepare("DELETE FROM trips WHERE until <= ? OR (state IN ('live', 'near') AND at < ?)").bind(now, now - QUIET),
    db.prepare("DELETE FROM trip_quota WHERE day < ?").bind(Math.floor(now / 86400) - 1),
  ]);
}

const reply = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json", "cache-control": "no-store", "x-robots-tag": "noindex" } });

/** [install]: checks the app's session and gives its random ID ("" when it has none). */
export async function trips(req, env, url, install) {
  if (!env.DB) return reply({ error: "not set up" }, 503);
  const now = Math.floor(Date.now() / 1000);
  let m = url.pathname.match(/^\/t\/([\w-]{20})(\/now)?$/);
  if (m) {
    if (req.method !== "GET" && req.method !== "HEAD") return reply({ error: "not found" }, 404);
    // (the page is the same for every link, so it says nothing about whether one exists)
    return m[2] ? reply(await tripNow(env.DB, m[1], Number(url.searchParams.get("v")) || 0, now)) : page();
  }
  if (Number(req.headers.get("content-length") || 0) > 20000) return reply({ error: "too big" }, 413);
  if (url.pathname === "/trips" && req.method === "POST") {
    const who = await install();
    if (!who) return reply({ error: "no session" }, 401);
    const r = await startTrip(env.DB, who, await req.json().catch(() => null), now, env.TRIP_SITE || url.origin);
    return reply(r.body, r.status);
  }
  m = url.pathname.match(/^\/trips\/([\w-]{20})(\/stop)?$/);
  if (m && req.method === (m[2] ? "POST" : "PUT")) {
    const b = await req.json().catch(() => null);
    const r = !m[2] ? await updateTrip(env.DB, m[1], b, now) : await stopTrip(env.DB, m[1], b, now);
    return reply(r.body, r.status);
  }
  return reply({ error: "not found" }, 404);
}
