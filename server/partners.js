// Road reports swapped with another navigation app's server (Pusula Maps). The two servers talk to each other; neither app ever
// contacts the other one's server. See README.md ("Reports swapped with another app").
//
// In:  once a minute the other server's list of live reports is read (readPartner) and kept in the same store as our own, under
//      its own source name, so the app shows it with no change. A report missing from the list is gone.
// Out: GET /partner/reports, with a key, lists our own drivers' live reports (partnerList): only those whose driver agreed to it.
//
// Both are off until their secrets are set in Cloudflare (Workers > horizon-maps-keys > Settings > Variables and Secrets), and
// deleting the secret switches that half off again:
//   PUSULA_FEED_URL   the address of their list (https)
//   PUSULA_FEED_KEY   their key, sent as "Authorization: Bearer <key>"
//   PUSULA_SEND_KEY   the key they send us, at least 24 characters. PARTNER_SEND in wrangler.toml must be "on" as well.
import { TYPES, SOURCES, impossible, geohash, cellOf, headingOf, ensureSchema } from "./reports.js";

export const PARTNER_LIMITS = {
  items: 2000,              // reports kept from one partner (the newest)
  each: 500,                // new or changed ones taken in one go (the rest a minute later: the free plan allows little work a run)
  bytes: 1_500_000,         // the longest answer read
  timeoutMs: 8000,
  out: 5000,                // reports in our own list
};

// Their report types, turned into ours. Anything not listed is left out. Pusula's list, as their developer sent it on
// 28 December 2026. A lane closed is a hazard (the road is still open). "low_ramp" is left out: it is a fixed thing about the
// road, and every report here runs out.
export const PARTNERS = {
  pusula: {
    url: env => env.PUSULA_FEED_URL, key: env => env.PUSULA_FEED_KEY, sendKey: env => env.PUSULA_SEND_KEY,
    types: {
      police: "police", crash: "accident", hazard: "hazard", construction: "construction", closure: "road_closure",
      lane_closure: "hazard", stalled_vehicle: "broken_down", speed_camera: "mobile_camera",
    },
  },
};

const enc = new TextEncoder();
async function sha(text) {
  const d = new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(text)));
  return Array.from(d.slice(0, 12), x => x.toString(16).padStart(2, "0")).join("");
}

// seconds since 1970, from seconds, milliseconds or a written date; NaN when it's none of them
function seconds(v) {
  if (v == null || v === "") return NaN;
  const n = typeof v === "string" && !/^\d+(\.\d+)?$/.test(v) ? Date.parse(v) / 1000 : Number(v);
  return Math.floor(n > 1e11 ? n / 1000 : n);
}

// Other usual names for the same things, taken when ours is missing ("lng" for "lon"...)
const ALSO = {
  id: ["report_id", "reportId", "uuid", "_id"], type: ["category", "kind"], lat: ["latitude"], lon: ["lng", "long", "longitude"], heading: ["bearing"],
  created: ["created_at", "createdAt", "reported_at", "reportedAt", "timestamp"], expires: ["expires_at", "expiresAt", "expiry"],
};
const isObject = v => !!v && typeof v === "object" && !Array.isArray(v);
function named(raw) {
  const it = { still: raw.still };
  for (const [k, more] of Object.entries(ALSO)) it[k] = [k, ...more].map(n => Object.hasOwn(raw, n) ? raw[n] : undefined).find(v => v != null && v !== "");
  // (a driver's type written in capitals is the same type)
  if (typeof it.type === "string") it.type = it.type.trim().toLowerCase();
  return it;
}

/** Why an item can't be used, for /health: a few fixed words and never anything from the report itself. "" when it can be. */
export function whyNot(raw, types, now) {
  if (!isObject(raw)) return "not an object";
  const it = named(raw);
  for (const k of ["id", "type", "lat", "lon", "created"]) if (it[k] == null) return "no " + k;
  if (!Object.hasOwn(types, String(it.type))) return "type not known";
  if (!/^[\w:.-]{1,80}$/.test(String(it.id))) return "id not usable";
  if (impossible(Number(it.lat), Number(it.lon))) return "bad position";
  const c = seconds(it.created);
  if (!Number.isFinite(c)) return "created not a time";
  if (c > now + 300) return "created in the future";
  return clean(raw, types, now) ? "" : "already over";
}

/** One item of their list as ours, or null when it can't be used. Nothing but these fields is ever looked at or kept. */
export function clean(raw, types, now) {
  if (!isObject(raw)) return null;
  const it = named(raw);
  const type = Object.hasOwn(types, String(it.type)) ? types[String(it.type)] : null;
  const ref = String(it.id ?? "");
  if (!type || !TYPES[type] || !/^[\w:.-]{1,80}$/.test(ref)) return null;
  // (a missing position must not become 0)
  if (it.lat == null || it.lon == null || it.lat === "" || it.lon === "") return null;
  const lat = Math.round(Number(it.lat) * 1e6) / 1e6, lon = Math.round(Number(it.lon) * 1e6) / 1e6;
  if (impossible(lat, lon)) return null;
  const t = TYPES[type];
  let created = seconds(it.created);
  if (!Number.isFinite(created) || created > now + 300) return null;
  created = Math.min(created, now);
  let expires = seconds(it.expires);
  // (never longer than one of our own reports of that type could last)
  expires = Math.min(created + t.max, Number.isFinite(expires) ? expires : created + t.life);
  if (expires <= now) return null;
  const still = Math.max(0, Math.min(1000, Math.floor(Number(it.still) || 0)));
  return { ref, type, lat, lon, heading: headingOf(it.heading), created, expires, seen: still > 0 ? 1 : 0 };
}

const sig = r => [r.type, r.lat, r.lon, r.heading, r.expires, r.seen].join(",");

/**
 * Puts their whole list into the store. What was there last time is kept as one row ([partners].seen), so a list that hasn't changed
 * costs one read, and only what's new, different or gone is written. One statement each, however many reports there are
 * (Cloudflare's free plan allows 50 a run).
 */
export async function takeList(db, source, list, types, now) {
  const by = new Map();
  for (const it of list) { const r = clean(it, types, now); if (r) by.set(r.ref, r); }
  let rows = [...by.values()];
  if (rows.length > PARTNER_LIMITS.items) rows = rows.sort((a, b) => b.created - a.created).slice(0, PARTNER_LIMITS.items);
  const was = await db.prepare("SELECT seen FROM partners WHERE source = ?").bind(source).first();
  let old = {}; try { old = JSON.parse(was && was.seen || "{}"); } catch (e) { old = {}; }
  const seen = {}, put = [];
  for (const r of rows) {
    const s = sig(r), had = Object.hasOwn(old, r.ref);
    if (had && old[r.ref] === s) { seen[r.ref] = s; continue; }
    if (put.length >= PARTNER_LIMITS.each) { if (had) seen[r.ref] = old[r.ref]; continue; }
    seen[r.ref] = s;
    // (an ID like our own reports', which the app's votes need)
    put.push({ ...r, id: await sha(source + ":" + r.ref), geohash: geohash(r.lat, r.lon, 6), cell: cellOf(r.lat, r.lon) });
  }
  const gone = Object.keys(old).filter(k => !Object.hasOwn(seen, k));
  const work = [];
  if (gone.length) {
    const g = JSON.stringify(gone);
    work.push(db.prepare("DELETE FROM votes WHERE report IN (SELECT id FROM reports WHERE source = ? AND source_ref IN (SELECT value FROM json_each(?)))").bind(source, g));
    work.push(db.prepare("DELETE FROM reports WHERE source = ? AND source_ref IN (SELECT value FROM json_each(?))").bind(source, g));
  }
  // (what our own drivers voted stays with it, and one they said is gone isn't put back)
  if (put.length) work.push(db.prepare(
    `INSERT INTO reports (id, type, lat, lon, heading, created, confirmed, expires, still, gone, others, source, source_ref, geohash, cell)
       SELECT j.value ->> 'id', j.value ->> 'type', j.value ->> 'lat', j.value ->> 'lon', j.value ->> 'heading', j.value ->> 'created', j.value ->> 'created',
              j.value ->> 'expires', 0, 0, j.value ->> 'seen', ?, j.value ->> 'ref', j.value ->> 'geohash', j.value ->> 'cell'
         FROM json_each(?) j WHERE j.value ->> 'id' NOT IN (SELECT id FROM dropped)
     ON CONFLICT(source, source_ref) DO UPDATE SET type = excluded.type, lat = excluded.lat, lon = excluded.lon, heading = excluded.heading,
       expires = excluded.expires, others = MAX(others, excluded.others), geohash = excluded.geohash, cell = excluded.cell`)
    .bind(source, JSON.stringify(put)));
  // (nothing changed: noted every five minutes only, for /health)
  const last = was ? await db.prepare("SELECT at, error FROM partners WHERE source = ?").bind(source).first() : null;
  if (work.length || !last || last.error || now - last.at >= 300) work.push(db.prepare("INSERT OR REPLACE INTO partners (source, at, count, error, seen) VALUES (?, ?, ?, '', ?)")
    .bind(source, now, rows.length, JSON.stringify(seen)));
  if (work.length) await db.batch(work);
  return { kept: rows.length, written: put.length, removed: gone.length };
}

// The answer as text, given up on when it's too long
async function readText(r, most) {
  if (Number(r.headers.get("content-length") || 0) > most) throw new Error("answer too long");
  if (!r.body) return "";
  const reader = r.body.getReader(), dec = new TextDecoder(); let out = "", n = 0;
  for (;;) {
    const { done, value } = await reader.read();
    if (done) return out + dec.decode();
    n += value.byteLength;
    if (n > most) { try { await reader.cancel(); } catch (e) { /* already closed */ } throw new Error("answer too long"); }
    out += dec.decode(value, { stream: true });
  }
}

/** Reads one partner's list. A fault on their side changes nothing here: what we have runs out by itself. */
export async function readPartner(env, source, now, get = fetch) {
  const p = PARTNERS[source], url = String(p.url(env) || ""), key = String(p.key(env) || "");
  if (!url.startsWith("https://") || !key) return null;
  await ensureSchema(env.DB);
  try {
    // (never follows a redirect: their key would go with it)
    const r = await get(url, { headers: { authorization: "Bearer " + key, accept: "application/json" }, redirect: "manual", signal: AbortSignal.timeout(PARTNER_LIMITS.timeoutMs) });
    if (r.status !== 200) throw new Error("HTTP " + r.status);
    let o; try { o = JSON.parse(await readText(r, PARTNER_LIMITS.bytes)); } catch (e) { throw new Error(e.message === "answer too long" ? e.message : "not JSON"); }
    const list = Array.isArray(o) ? o : o && o.reports;
    if (!Array.isArray(list)) throw new Error("no list of reports");
    const out = await takeList(env.DB, source, list, p.types, now);
    // (a list with nothing usable in it most likely means the format has changed)
    // (reports that are simply over are no fault)
    if (list.length && !out.kept) {
      const n = {}; for (const it of list.slice(0, PARTNER_LIMITS.items)) { const w = whyNot(it, p.types, now); n[w] = (n[w] || 0) + 1; }
      const [why] = Object.entries(n).sort((a, b) => b[1] - a[1])[0];
      if (Object.keys(n).some(w => w !== "already over")) await note(env.DB, source, now, "none of their reports could be read (most: " + why + ")");
    }
    return out;
  } catch (e) {
    const m = String(e && e.message || "");
    await note(env.DB, source, now, /^(HTTP \d+|not JSON|no list of reports|answer too long)$/.test(m) ? m : "no answer");
    return { error: true };
  }
}

const note = (db, source, now, error) => db.prepare("INSERT INTO partners (source, at, count, error, seen) VALUES (?, ?, 0, ?, '{}') ON CONFLICT(source) DO UPDATE SET error = excluded.error WHERE error <> excluded.error")
  .bind(source, now, error).run();

/** Every partner that's switched on, one failing never stopping the next. */
export async function readPartners(env, now, get = fetch) {
  for (const s of Object.keys(PARTNERS)) try { await readPartner(env, s, now, get); } catch (e) { /* the next one still runs */ }
}

/** A partner switched off (its secrets deleted): its reports go too. Run with the 15-minute clean-up. */
export async function forgetPartners(env) {
  for (const [s, p] of Object.entries(PARTNERS)) {
    if (p.url(env) && p.key(env)) continue;
    if (!await env.DB.prepare("SELECT source FROM partners WHERE source = ?").bind(s).first()) continue;
    await env.DB.batch([
      env.DB.prepare("DELETE FROM votes WHERE report IN (SELECT id FROM reports WHERE source = ?)").bind(s),
      env.DB.prepare("DELETE FROM reports WHERE source = ?").bind(s),
      env.DB.prepare("DELETE FROM partners WHERE source = ?").bind(s),
    ]);
  }
}

// ------------------------------------------------------------------ our own list, for them

async function same(a, b) {
  const [x, y] = await Promise.all([a, b].map(async t => new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(t)))));
  let d = 0; for (let i = 0; i < x.length; i++) d |= x[i] ^ y[i];
  return d === 0;
}

/** Which halves are on, for the app: its wording about the other app only shows once that's true. */
export function partnerState(env) {
  const all = Object.values(PARTNERS);
  return { get: all.some(p => !!(p.url(env) && p.key(env))), send: env.PARTNER_SEND === "on" && all.some(p => String(p.sendKey(env) || "").length >= 24) };
}

/** The partner whose key this request carries, or null (always, while sending is switched off). */
export async function partnerFor(env, req) {
  if (env.PARTNER_SEND !== "on") return null;
  const given = (req.headers.get("authorization") || "").replace(/^Bearer /, "");
  if (!given) return null;
  for (const [s, p] of Object.entries(PARTNERS)) {
    const key = String(p.sendKey(env) || "");
    if (key.length >= 24 && await same(given, key)) return s;
  }
  return null;
}

/** Our own drivers' live reports, from those who agreed to it. Never another app's, so nothing goes round in circles. */
export async function partnerList(db, now) {
  const rows = (await db.prepare(
    `SELECT r.id, r.type, r.lat, r.lon, r.heading, r.created, r.expires, r.still, r.gone FROM shareable s JOIN reports r ON r.id = s.report
      WHERE r.source = 'user' AND r.expires > ? ORDER BY r.created DESC LIMIT ${PARTNER_LIMITS.out}`).bind(now).all()).results || [];
  return { version: 1, at: now, reports: rows };
}

/** For /health: whether each half is on, and how the last read went. No key or address is shown. */
export async function partnerHealth(env) {
  const out = {};
  for (const [s, p] of Object.entries(PARTNERS)) {
    let get = "off";
    if (p.url(env) && p.key(env)) {
      const r = await env.DB.prepare("SELECT at, count, error FROM partners WHERE source = ?").bind(s).first();
      get = !r ? "on, not read yet" : r.error ? "problem: " + r.error : `ok, ${r.count} reports`;
    }
    const k = String(p.sendKey(env) || "");
    out[SOURCES[s].name] = { receiving: get, sending: env.PARTNER_SEND !== "on" ? "off" : k.length >= 24 ? "on" : k ? "the key is too short" : "no key" };
  }
  return out;
}
