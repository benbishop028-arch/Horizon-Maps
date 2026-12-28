// Shared road reports: drivers report police, crashes, hazards and so on, and see what other Horizon drivers reported nearby.
// See README.md ("Shared road reports") for what is stored, the free-tier limits and how to set the database up.
//
// Storage is Cloudflare D1 (a small SQL database), bound as env.DB. Every report, whoever made it, goes through the same
// store() function with a "source" name ("user" for drivers). A second source (a road authority's feed, Roadbeacon) is added
// later as one more function that turns its data into the same shape and calls ingest(); the app needs no change for that.
//
// Names follow Roadbeacon's road events (Nostr kinds 1315 for a report, 1316 for a confirmation): the category names in `t`,
// six-decimal lat/lon, a geohash, and votes "still_there" / "no_longer_there". Nothing here talks to Nostr.

// ------------------------------------------------------------------ report types

const MIN = 60, HOUR = 3600, DAY = 86400;
// life: how long a new report is shown. extend: how far a "still there" vote pushes the end out from now. max: the longest a
// report can last after it was made, however many confirmations it gets. rb: Roadbeacon's nearest category, for a feed later.
export const TYPES = {
  police:        { life: 90 * MIN, extend: 45 * MIN, max: 4 * HOUR,  rb: "police" },
  accident:      { life: 2 * HOUR, extend: 60 * MIN, max: 6 * HOUR,  rb: "accident" },
  hazard:        { life: 3 * HOUR, extend: 90 * MIN, max: 8 * HOUR,  rb: "hazard" },
  broken_down:   { life: 45 * MIN, extend: 30 * MIN, max: 3 * HOUR,  rb: "hazard" },
  mobile_camera: { life: 2 * HOUR, extend: 60 * MIN, max: 6 * HOUR,  rb: "speed_camera" },
  traffic_jam:   { life: 45 * MIN, extend: 30 * MIN, max: 3 * HOUR,  rb: "traffic_jam" },
  construction:  { life: 1 * DAY,  extend: 1 * DAY,  max: 14 * DAY,  rb: "construction" },
  road_closure:  { life: 6 * HOUR, extend: 6 * HOUR, max: 3 * DAY,   rb: "road_closure" },
};

// Where each source's reports come from. "user" is Horizon drivers. A feed added later gets an entry here and a function that
// returns reports in the shape ingest() takes (see the end of this file).
export const SOURCES = {
  user: { name: "Horizon drivers" },
  // (another app's drivers, see partners.js. drivers: one phone's word, like our own, so not "confirmed" until someone else saw it too)
  pusula: { name: "Pusula Maps", drivers: true },
};

// ------------------------------------------------------------------ limits

export const LIMITS = {
  reportsPerMinute: 3,
  reportsPerDay: 30,
  votesPerMinute: 10,
  votesPerDay: 200,
  sameInstallMetres: 100,     // a second report of the same type this close, from the same install, is ignored
  mergeMetres: 150,           // a report of the same type this close from a different install confirms the first one
  goneToHide: 2,              // this many "gone" votes (and more gone than still there) hides a report
  maxPerAnswer: 1500,         // reports in one answer at most
};

// ------------------------------------------------------------------ small helpers

const B32 = "0123456789bcdefghjkmnpqrstuvwxyz";
/** Standard geohash (precision 6 is about 1.2 km by 0.6 km, as Roadbeacon's finest tag). */
export function geohash(lat, lon, precision = 6) {
  let latLo = -90, latHi = 90, lonLo = -180, lonHi = 180, out = "", bit = 0, ch = 0, even = true;
  while (out.length < precision) {
    if (even) { const m = (lonLo + lonHi) / 2; if (lon >= m) { ch = ch * 2 + 1; lonLo = m; } else { ch *= 2; lonHi = m; } }
    else { const m = (latLo + latHi) / 2; if (lat >= m) { ch = ch * 2 + 1; latLo = m; } else { ch *= 2; latHi = m; } }
    even = !even;
    if (++bit === 5) { out += B32[ch]; bit = 0; ch = 0; }
  }
  return out;
}

export function metres(aLat, aLon, bLat, bLon) {
  const r = Math.PI / 180, x = (bLon - aLon) * r * Math.cos((aLat + bLat) / 2 * r), y = (bLat - aLat) * r;
  return Math.sqrt(x * x + y * y) * 6371000;
}

const round6 = v => Math.round(v * 1e6) / 1e6;

/** The 0.1 degree square a point is in, as one number (the database looks reports up by square). */
export function cellOf(lat, lon) { return (Math.floor(lat * 10) + 900) * 4000 + (Math.floor(lon * 10) + 1800); }

/** Every square that touches a box (at most a few dozen for the boxes the app asks for). */
export function cellsIn(w, s, e, n) {
  const out = [];
  for (let la = Math.floor(s * 10); la <= Math.floor(n * 10); la++)
    for (let lo = Math.floor(w * 10); lo <= Math.floor(e * 10); lo++) out.push((la + 900) * 4000 + (lo + 1800));
  return out;
}

/** A position nobody can be driving at: not a number, off the map, the poles, or 0,0 (a phone with no fix yet). */
export function impossible(lat, lon) {
  if (!Number.isFinite(lat) || !Number.isFinite(lon)) return true;
  if (Math.abs(lat) > 85 || Math.abs(lon) > 180) return true;
  if (Math.abs(lat) < 0.01 && Math.abs(lon) < 0.01) return true;
  return false;
}

/** A heading in whole degrees from 0 to 359, or null when there isn't one. */
export function headingOf(v) {
  if (v == null || v === "") return null;
  const h = Math.round(Number(v));
  return Number.isFinite(h) ? ((h % 360) + 360) % 360 : null;
}

function randomId() {
  const b = new Uint8Array(12); crypto.getRandomValues(b);
  return Array.from(b, x => x.toString(16).padStart(2, "0")).join("");
}

async function hmacHex(secret, text) {
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(text)));
  return Array.from(sig.slice(0, 12), x => x.toString(16).padStart(2, "0")).join("");
}

/**
 * What the database keeps instead of the install ID. `who` changes every day (UTC), so a day's reports from one phone can be
 * told apart from another phone's (for the limits and the 100 m rule) but not linked to the next day's. A vote is kept under a
 * code made from the install and that one report, so votes on different reports can't be linked to each other either.
 */
export async function whoToday(secret, install, now) { return hmacHex(secret, "who|" + install + "|" + Math.floor(now / DAY)); }
export async function whoFor(secret, install, reportId) { return hmacHex(secret, "vote|" + install + "|" + reportId); }

// ------------------------------------------------------------------ the database

export const SCHEMA = [
  `CREATE TABLE IF NOT EXISTS reports (
     id TEXT PRIMARY KEY, type TEXT NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL, heading INTEGER,
     created INTEGER NOT NULL, confirmed INTEGER NOT NULL, expires INTEGER NOT NULL,
     still INTEGER NOT NULL DEFAULT 0, gone INTEGER NOT NULL DEFAULT 0, others INTEGER NOT NULL DEFAULT 0,
     source TEXT NOT NULL, source_ref TEXT, geohash TEXT NOT NULL, cell INTEGER NOT NULL,
     who TEXT, owner TEXT)`,
  `CREATE INDEX IF NOT EXISTS reports_cell ON reports(cell, expires)`,
  `CREATE INDEX IF NOT EXISTS reports_who ON reports(who)`,
  `CREATE INDEX IF NOT EXISTS reports_expires ON reports(expires)`,
  `CREATE UNIQUE INDEX IF NOT EXISTS reports_source_ref ON reports(source, source_ref)`,
  `CREATE TABLE IF NOT EXISTS votes (report TEXT NOT NULL, voter TEXT NOT NULL, vote TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY (report, voter))`,
  `CREATE TABLE IF NOT EXISTS quota (who TEXT PRIMARY KEY, day INTEGER NOT NULL, reports INTEGER NOT NULL DEFAULT 0, votes INTEGER NOT NULL DEFAULT 0,
     minute INTEGER NOT NULL DEFAULT 0, rmin INTEGER NOT NULL DEFAULT 0, vmin INTEGER NOT NULL DEFAULT 0)`,
  // swapping reports with another app (partners.js): our reports whose driver agreed to it; what each partner's list held last time;
  // and the partners' reports our drivers voted away
  `CREATE TABLE IF NOT EXISTS shareable (report TEXT PRIMARY KEY)`,
  `CREATE TABLE IF NOT EXISTS partners (source TEXT PRIMARY KEY, at INTEGER NOT NULL, count INTEGER NOT NULL DEFAULT 0, error TEXT NOT NULL DEFAULT '', seen TEXT NOT NULL DEFAULT '{}')`,
  `CREATE TABLE IF NOT EXISTS dropped (id TEXT PRIMARY KEY, until INTEGER NOT NULL)`,
];

let schemaReady = false;
/** Makes the tables the first time they're needed (so setting up the database is only "create it and bind it"). */
export async function ensureSchema(db) {
  if (schemaReady) return;
  await db.batch(SCHEMA.map(s => db.prepare(s)));
  schemaReady = true;
}
export function resetSchemaFlag() { schemaReady = false; }

/** One report as the app (and a Roadbeacon-shaped feed later) sees it. Nothing about who made it is sent. */
export function publicShape(r) {
  const t = TYPES[r.type] || TYPES.hazard;
  return {
    id: r.id, type: r.type, lat: r.lat, lon: r.lon, heading: r.heading == null ? null : r.heading,
    created: r.created, confirmed: r.confirmed, expires: r.expires,
    votes: { still: r.still, gone: r.gone },
    // (confirmed by a second phone: a "still there" vote, or the same report from someone else)
    confidence: (r.source !== "user" && !(SOURCES[r.source] && SOURCES[r.source].drivers)) || r.others > 0 ? "confirmed" : "low",
    source: r.source, geohash: r.geohash,
    rb: { kind: 1315, t: t.rb },
  };
}

// ------------------------------------------------------------------ limits per install

/** Counts one report or vote against today's and this minute's limits. False (and nothing counted) when over. */
export async function spend(db, who, what, now) {
  const day = Math.floor(now / DAY), minute = Math.floor(now / MIN);
  const q = await db.prepare("SELECT day, reports, votes, minute, rmin, vmin FROM quota WHERE who = ?").bind(who).first();
  let u = q && q.day === day ? q : { day, reports: 0, votes: 0, minute, rmin: 0, vmin: 0 };
  if (u.minute !== minute) u = { ...u, minute, rmin: 0, vmin: 0 };
  if (what === "report") {
    if (u.reports >= LIMITS.reportsPerDay || u.rmin >= LIMITS.reportsPerMinute) return false;
    u = { ...u, reports: u.reports + 1, rmin: u.rmin + 1 };
  } else {
    if (u.votes >= LIMITS.votesPerDay || u.vmin >= LIMITS.votesPerMinute) return false;
    u = { ...u, votes: u.votes + 1, vmin: u.vmin + 1 };
  }
  await db.prepare("INSERT OR REPLACE INTO quota (who, day, reports, votes, minute, rmin, vmin) VALUES (?, ?, ?, ?, ?, ?, ?)")
    .bind(who, u.day, u.reports, u.votes, u.minute, u.rmin, u.vmin).run();
  return true;
}

// ------------------------------------------------------------------ the store (every source goes through here)

async function nearbySame(db, type, lat, lon, now, within) {
  const dLat = within / 111000, dLon = within / (111000 * Math.max(0.2, Math.cos(lat * Math.PI / 180)));
  const rows = (await db.prepare(
    `SELECT * FROM reports WHERE cell IN (${cellsIn(lon - dLon, lat - dLat, lon + dLon, lat + dLat).join(",")})
       AND type = ? AND expires > ? AND lat BETWEEN ? AND ? AND lon BETWEEN ? AND ?`)
    .bind(type, now, lat - dLat, lat + dLat, lon - dLon, lon + dLon).all()).results || [];
  return rows.map(r => [r, metres(lat, lon, r.lat, r.lon)]).filter(x => x[1] <= within).sort((a, b) => a[1] - b[1]).map(x => x[0]);
}

/**
 * A new report from a driver. Returns { status, body }. `install` is the phone's random ID (already checked by the session);
 * `secret` turns it into the codes kept in the database.
 */
export async function createUserReport(db, secret, install, input, now, offTypes = []) {
  const type = String(input && input.type || "");
  if (!TYPES[type]) return { status: 400, body: { error: "unknown type" } };
  if (offTypes.includes(type)) return { status: 403, body: { error: "not allowed here" } };
  const lat = Number(input.lat), lon = Number(input.lon);
  if (impossible(lat, lon)) return { status: 400, body: { error: "bad position" } };
  // (a position the phone itself says is rough is no use to anyone)
  if (input.accuracy != null && Number(input.accuracy) > 250) return { status: 400, body: { error: "position too rough" } };
  const heading = headingOf(input.heading);

  const who = await whoToday(secret, install, now);
  // the same phone reporting the same thing again close by: the first one stands (not counted against the limits)
  const mine = (await nearbySame(db, type, lat, lon, now, LIMITS.sameInstallMetres)).find(r => r.who === who);
  if (mine) return { status: 200, body: { report: publicShape(mine), duplicate: true } };
  if (!await spend(db, who, "report", now)) return { status: 429, body: { error: "too many reports, try again later" } };

  // someone else already reported it here: that counts as their report being confirmed, not a second marker
  const other = (await nearbySame(db, type, lat, lon, now, LIMITS.mergeMetres)).find(r => r.who !== who && r.source === "user");
  if (other) {
    const voter = await whoFor(secret, install, other.id);
    const r = await applyVote(db, other, voter, "still_there", now);
    return { status: 200, body: { report: r ? publicShape(r) : null, merged: true } };
  }

  const id = randomId();
  const row = await store(db, { id, type, lat, lon, heading, source: "user", created: now }, now);
  await db.prepare("UPDATE reports SET who = ?, owner = ? WHERE id = ?").bind(who, await whoFor(secret, install, id), id).run();
  // (the app says so only once the driver has agreed to their reports going to our partner as well)
  if (input.partners === true) await db.prepare("INSERT OR IGNORE INTO shareable (report) VALUES (?)").bind(id).run();
  return { status: 201, body: { report: publicShape({ ...row, who }) } };
}

/** Puts one report into the store, from any source. Keeps only what a report needs. */
export async function store(db, r, now) {
  const t = TYPES[r.type];
  const lat = round6(r.lat), lon = round6(r.lon);
  const created = Math.min(now, Math.floor(r.created || now));
  const expires = Math.min(created + t.max, Math.floor(r.expires || created + t.life));
  const row = {
    id: r.id, type: r.type, lat, lon, heading: r.heading == null ? null : r.heading, created, confirmed: created, expires,
    still: 0, gone: 0, others: 0, source: r.source, source_ref: r.source_ref || null, geohash: geohash(lat, lon, 6), cell: cellOf(lat, lon),
  };
  await db.prepare(`INSERT INTO reports (id, type, lat, lon, heading, created, confirmed, expires, still, gone, others, source, source_ref, geohash, cell)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 0, 0, ?, ?, ?, ?)
                    ON CONFLICT(source, source_ref) DO UPDATE SET lat = excluded.lat, lon = excluded.lon, expires = excluded.expires,
                      confirmed = excluded.confirmed, geohash = excluded.geohash, cell = excluded.cell`)
    .bind(row.id, row.type, row.lat, row.lon, row.heading, row.created, row.confirmed, row.expires, row.source, row.source_ref, row.geohash, row.cell).run();
  return row;
}

/**
 * Another source's reports (a road authority, Roadbeacon), already turned into { type, lat, lon, heading?, created?, expires?,
 * ref } items. Each is kept under (source, ref), so the next fetch updates it rather than adding it again.
 */
export async function ingest(db, source, items, now) {
  if (!SOURCES[source] || source === "user") throw new Error("unknown source " + source);
  let n = 0;
  for (const it of items) {
    if (!TYPES[it.type] || impossible(Number(it.lat), Number(it.lon)) || !it.ref) continue;
    await store(db, { id: source + ":" + it.ref, type: it.type, lat: Number(it.lat), lon: Number(it.lon), heading: it.heading,
      created: it.created, expires: it.expires, source, source_ref: String(it.ref) }, now);
    n++;
  }
  return n;
}

// ------------------------------------------------------------------ votes

async function applyVote(db, r, voter, vote, now) {
  const had = await db.prepare("SELECT vote FROM votes WHERE report = ? AND voter = ?").bind(r.id, voter).first();
  if (had) return r;    // (one vote per phone per report)
  const t = TYPES[r.type] || TYPES.hazard;
  // the person who reported it saying it's gone takes it away at once
  if (vote === "no_longer_there" && r.owner && r.owner === voter) { await remove(db, r.id); return null; }
  let { still, gone, others, expires, confirmed } = r;
  if (vote === "still_there") {
    still++; confirmed = now;
    if (!(r.owner && r.owner === voter)) others++;
    expires = Math.min(r.created + t.max, Math.max(expires, now + t.extend));
  } else {
    gone++;
    // each "gone" halves the time it has left; enough of them (and more than said it's still there) and it goes
    expires = now + Math.floor(Math.max(0, expires - now) / 2);
    if (gone >= LIMITS.goneToHide && gone > still) {
      // (another app's report would come straight back with its next list)
      if (r.source !== "user") await db.prepare("INSERT OR REPLACE INTO dropped (id, until) VALUES (?, ?)").bind(r.id, r.created + t.max).run();
      await remove(db, r.id); return null;
    }
  }
  await db.batch([
    db.prepare("INSERT INTO votes (report, voter, vote, at) VALUES (?, ?, ?, ?)").bind(r.id, voter, vote, now),
    db.prepare("UPDATE reports SET still = ?, gone = ?, others = ?, expires = ?, confirmed = ? WHERE id = ?").bind(still, gone, others, expires, confirmed, r.id),
  ]);
  return { ...r, still, gone, others, expires, confirmed };
}

async function remove(db, id) {
  await db.batch([db.prepare("DELETE FROM votes WHERE report = ?").bind(id), db.prepare("DELETE FROM reports WHERE id = ?").bind(id)]);
}

/** "still there" or "gone" from a driver. The app may send "still_there" / "no_longer_there" (Roadbeacon's words) or "still" / "gone". */
export async function voteOn(db, secret, install, id, input, now) {
  const v = String(input && (input.vote || input.status) || "");
  const vote = v === "still" || v === "still_there" ? "still_there" : v === "gone" || v === "no_longer_there" ? "no_longer_there" : "";
  if (!vote) return { status: 400, body: { error: "vote must be still_there or no_longer_there" } };
  if (!/^[0-9a-f]{24}$/.test(id)) return { status: 404, body: { error: "no such report" } };
  const r = await db.prepare("SELECT * FROM reports WHERE id = ? AND expires > ?").bind(id, now).first();
  if (!r) return { status: 404, body: { error: "no such report" } };
  const who = await whoToday(secret, install, now);
  if (!await spend(db, who, "vote", now)) return { status: 429, body: { error: "too many votes, try again later" } };
  const out = await applyVote(db, r, await whoFor(secret, install, id), vote, now);
  return { status: 200, body: out ? { report: publicShape(out) } : { report: null, removed: true } };
}

// ------------------------------------------------------------------ looking reports up

/** Reports in a box (already snapped to the grid), newest first, at most LIMITS.maxPerAnswer. */
export async function inBox(db, [w, s, e, n], now) {
  const rows = (await db.prepare(
    `SELECT * FROM reports WHERE cell IN (${cellsIn(w, s, e, n).join(",")}) AND expires > ?
       AND lat BETWEEN ? AND ? AND lon BETWEEN ? AND ? ORDER BY created DESC LIMIT ${LIMITS.maxPerAnswer}`)
    .bind(now, s, n, w, e).all()).results || [];
  return oneEach(rows).map(publicShape);
}

/**
 * The same thing reported by our drivers and another app's is sent once, as ours and as confirmed: two apps saw it. (Looked up by small
 * squares, so a full answer takes no time.)
 */
export function oneEach(rows) {
  const theirs = r => !!(SOURCES[r.source] && SOURCES[r.source].drivers);
  if (!rows.some(theirs)) return rows;
  const key = (t, y, x) => t + "|" + y + "|" + x;
  const sq = r => [Math.floor(r.lat * 400), Math.floor(r.lon * 400 * Math.max(0.2, Math.cos(Math.round(r.lat) * Math.PI / 180)))];
  const ours = new Map();
  for (const r of rows) if (r.source === "user") { const [y, x] = sq(r), k = key(r.type, y, x); if (!ours.has(k)) ours.set(k, []); ours.get(k).push(r); }
  const both = new Set(), skip = new Set();
  for (const r of rows) {
    if (!theirs(r)) continue;
    const [y, x] = sq(r);
    for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) for (const o of ours.get(key(r.type, y + dy, x + dx)) || [])
      if (metres(r.lat, r.lon, o.lat, o.lon) <= LIMITS.mergeMetres) { both.add(o.id); skip.add(r.id); }
  }
  return rows.filter(r => !skip.has(r.id)).map(r => both.has(r.id) ? { ...r, others: Math.max(1, r.others) } : r);
}

/** Deletes what has run out (and votes and limits left over). Run every 15 minutes by the schedule in wrangler.toml. */
export async function cleanUp(db, now) {
  await db.batch([
    db.prepare("DELETE FROM votes WHERE report IN (SELECT id FROM reports WHERE expires <= ?)").bind(now),
    db.prepare("DELETE FROM reports WHERE expires <= ?").bind(now),
    db.prepare("DELETE FROM shareable WHERE report NOT IN (SELECT id FROM reports)"),
    db.prepare("DELETE FROM dropped WHERE until <= ?").bind(now),
    db.prepare("DELETE FROM votes WHERE at < ?").bind(now - 15 * DAY),
    db.prepare("DELETE FROM quota WHERE day < ?").bind(Math.floor(now / DAY)),
  ]);
}

// ------------------------------------------------------------------ rules for each country (remote config)
//
// Warning of police checks or mobile cameras is against the law in some countries. Which types are switched off where is set by
// the REPORT_RULES variable in wrangler.toml (or in the Cloudflare dashboard, Settings > Variables, with no new deploy):
//   {"CH": ["police", "mobile_camera"], "DE": ["mobile_camera"]}
// The app gets the list with every answer and hides those types in those countries; the server also refuses new reports of them
// from phones in those countries.
export function readRules(env) {
  try {
    const o = JSON.parse(env.REPORT_RULES || "{}");
    const out = {};
    for (const [cc, list] of Object.entries(o)) if (/^[A-Z]{2}$/.test(cc) && Array.isArray(list)) out[cc] = list.filter(t => TYPES[t]);
    return out;
  } catch (e) { return {}; }
}
