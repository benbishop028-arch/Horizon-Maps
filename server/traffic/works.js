// Roadworks on England's other roads, from Street Manager (Department for Transport), which sends a message whenever works start, stop or
// change. Messages come to /roadworks on this Worker; works going on now that get in drivers' way are kept until they end.

const TOPIC = "arn:aws:sns:eu-west-2:287813576808:prod-permit-topic", FROM = "sns.eu-west-2.amazonaws.com";
const DAY = 86400;
/** The kinds of traffic control worth telling a driver about. (A closure "may be shut": works are often shut for only part of their time.) */
const KINDS = { road_closure: "mayBeShut", lane_closure: "laneClosed", contra_flow: "roadWorks", multi_way_signals: "roadWorks", two_way_signals: "roadWorks",
  convoy_workings: "roadWorks", stop_go_boards: "roadWorks", temp_obstruction_15_minute_delay: "roadWorks" };

// ---------------- British National Grid to latitude and longitude (within about 5 m)

export function latLon(E, N) {
  const a = 6377563.396, b = 6356256.909, F = 0.9996012717, p0 = 49 * Math.PI / 180, l0 = -2 * Math.PI / 180, e2 = 1 - b * b / (a * a), n = (a - b) / (a + b);
  let p = p0, m = 0;
  do {
    p += (N + 100000 - m) / (a * F); const d = p - p0, s = p + p0;
    m = b * F * ((1 + n + 1.25 * n * n + 1.25 * n ** 3) * d - (3 * n + 3 * n * n + 21 / 8 * n ** 3) * Math.sin(d) * Math.cos(s) + (15 / 8) * (n * n + n ** 3) * Math.sin(2 * d) * Math.cos(2 * s) - 35 / 24 * n ** 3 * Math.sin(3 * d) * Math.cos(3 * s));
  } while (Math.abs(N + 100000 - m) >= 0.001);
  const w = 1 - e2 * Math.sin(p) ** 2, v = a * F / Math.sqrt(w), r = a * F * (1 - e2) / w ** 1.5, h = v / r - 1, t = Math.tan(p), c = 1 / Math.cos(p), d = E - 400000;
  const lat = p - t / (2 * r * v) * d ** 2 + t / (24 * r * v ** 3) * (5 + 3 * t * t + h - 9 * t * t * h) * d ** 4 - t / (720 * r * v ** 5) * (61 + 90 * t * t + 45 * t ** 4) * d ** 6;
  const lon = l0 + c / v * d - c / (6 * v ** 3) * (v / r + 2 * t * t) * d ** 3 + c / (120 * v ** 5) * (5 + 28 * t * t + 24 * t ** 4) * d ** 5;
  // (from the old map's shape of the earth to the one GPS uses)
  const V = a / Math.sqrt(1 - e2 * Math.sin(lat) ** 2), x = V * Math.cos(lat) * Math.cos(lon), y = V * Math.cos(lat) * Math.sin(lon), z = V * (1 - e2) * Math.sin(lat);
  const S = 1 - 20.4894e-6, sec = Math.PI / 648000, rx = 0.1502 * sec, ry = 0.247 * sec, rz = 0.8421 * sec;
  const X = 446.448 + S * x - rz * y + ry * z, Y = -125.157 + rz * x + S * y - rx * z, Z = 542.06 - ry * x + rx * y + S * z;
  const A = 6378137, B = 6356752.3142, g = 1 - B * B / (A * A), q = Math.hypot(X, Y); let f = Math.atan2(Z, q * (1 - g));
  for (let i = 0; i < 5; i++) f = Math.atan2(Z + g * A / Math.sqrt(1 - g * Math.sin(f) ** 2) * Math.sin(f), q);
  return [f * 180 / Math.PI, Math.atan2(Y, X) * 180 / Math.PI];
}
/** "POINT(E N)", "LINESTRING(E N, E N)" or "POLYGON((...))" as one of our lines, or nothing. An area is its middle. */
export function shape(text) {
  const m = /^\s*(POINT|LINESTRING|POLYGON)\s*\(+([^()]*)/i.exec(String(text || "")); if (!m) return null;
  let p = m[2].split(",").map(s => s.trim().split(/\s+/).map(Number)).filter(([e, n]) => e > 0 && e < 700000 && n > 0 && n < 1300000); if (!p.length) return null;
  if (m[1].toUpperCase() === "POLYGON") { const xs = p.map(q => q[0]), ys = p.map(q => q[1]); p = [[(Math.min(...xs) + Math.max(...xs)) / 2, (Math.min(...ys) + Math.max(...ys)) / 2]]; }
  if (p.length > 40) { const n = p.length; p = Array.from({ length: 40 }, (_, i) => p[Math.round(i * (n - 1) / 39)]); }
  return p.flatMap(([e, n]) => latLon(e, n).map(v => Math.round(v * 1e5)));
}

// ---------------- one message

const time = s => Math.floor(Date.parse(s) / 1000) || 0;
/** What a message means: { ref, at, work: [kind, until, line, ...] } with works to show, work null to forget them, or null when it's of no use here. */
export function meaning(m) {
  const o = m?.object_data, ref = o?.permit_reference_number, at = time(m?.event_time);
  if (m?.object_type !== "PERMIT" || typeof ref !== "string" || !ref || ref.length > 60 || !at) return null;
  const kind = KINDS[o.current_traffic_management_type_ref || o.traffic_management_type_ref], was = KINDS[o.traffic_management_type_ref];
  const on = o.work_status_ref === "in_progress" && !["PERMIT_CANCELLED", "PERMIT_REVOKED", "WORK_STOP", "WORK_START_REVERTED"].includes(m.event_type);
  if (!on || !kind) return kind || was || m.event_type === "CURRENT_TRAFFIC_MANAGEMENT_UPDATED" ? { ref, at, work: null } : null;
  // (only where cars go)
  const where = String(o.works_location_type || ""); if (where && !/carriageway/i.test(where) && kind !== "mayBeShut" && !/signals|flow|go/.test(o.traffic_management_type_ref)) return null;
  const line = shape(o.works_location_coordinates); if (!line) return null;
  // (kept two days past when it is due to end, in case nobody says it has)
  // (a line on a street is for both ways along it. The last figure: a small side street, which the app only mentions when it is on your way)
  return { ref, at, work: [kind, Math.max(time(o.proposed_end_time), time(o.proposed_end_date) + DAY, at) + 2 * DAY, line, "", 1, 0, Number(o.road_category) >= 4 ? 1 : 0] };
}

// ---------------- is it really from Street Manager

const bytes = s => Uint8Array.from(atob(s), c => c.charCodeAt(0));
/** The public key inside a certificate. */
export function keyOf(pem) {
  const b = bytes(pem.replace(/-----[^-]+-----|\s/g, ""));
  const read = i => { let n = b[i + 1], h = 2; if (n & 128) { const k = n & 127; if (k > 4) throw new Error("odd certificate"); n = 0; for (let j = 0; j < k; j++) n = n * 256 + b[i + 2 + j]; h += k; } if (i + h + n > b.length) throw new Error("odd certificate"); return { tag: b[i], from: i + h, to: i + h + n }; };
  let i = read(read(0).from).from; if (b[i] === 0xa0) i = read(i).to;
  for (let k = 0; k < 5; k++) i = read(i).to;       // (number, kind of signature, issuer, dates, name)
  return b.slice(i, read(i).to);
}
const FIELDS = { Notification: ["Message", "MessageId", "Subject", "Timestamp", "TopicArn", "Type"], SubscriptionConfirmation: ["Message", "MessageId", "SubscribeURL", "Timestamp", "Token", "TopicArn", "Type"] };
let kept = {};
export async function genuine(m, get = fetch) {
  const names = FIELDS[m.Type], url = String(m.SigningCertURL || ""); if (!names || m.TopicArn !== TOPIC) return false;
  if (!/^https:\/\/sns\.eu-west-2\.amazonaws\.com\/SimpleNotificationService-[0-9a-f]+\.pem$/.test(url)) return false;
  const hash = { 1: "SHA-1", 2: "SHA-256" }[m.SignatureVersion]; if (!hash) return false;
  if (kept.url !== url) { const r = await get(url, { redirect: "manual", signal: AbortSignal.timeout(8000) }); if (r.status !== 200) throw new Error("no certificate"); kept = { url, spki: keyOf(await r.text()) }; }
  const key = await crypto.subtle.importKey("spki", kept.spki, { name: "RSASSA-PKCS1-v1_5", hash }, false, ["verify"]);
  const text = names.filter(n => m[n] !== undefined && m[n] !== null).map(n => n + "\n" + m[n] + "\n").join("");
  return crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, bytes(String(m.Signature || "")), new TextEncoder().encode(text));
}

/** A message sent to /roadworks. */
export async function receive(req, env, get = fetch) {
  const no = s => new Response(null, { status: s });
  if (req.method !== "POST" || new URL(req.url).pathname !== "/roadworks") return no(404);
  if (Number(req.headers.get("content-length")) > 300000) return no(413);
  let m; try { const t = await req.text(); if (t.length > 300000) return no(413); m = JSON.parse(t); } catch (e) { return no(400); }
  // (anyone can send something here, so nothing is done with it until its signature is right)
  try { if (!m || !await genuine(m, get)) return no(403); } catch (e) { return no(e.message === "no certificate" ? 503 : 403); }
  if (m.Type === "SubscriptionConfirmation") {
    const u = new URL(m.SubscribeURL); if (u.protocol !== "https:" || u.host !== FROM || u.searchParams.get("Action") !== "ConfirmSubscription") return no(403);
    const r = await get(u.href, { redirect: "manual", signal: AbortSignal.timeout(10000) }); console.log("Street Manager sign-up: " + (r.status === 200 ? "confirmed" : "HTTP " + r.status));
    return no(r.status === 200 ? 200 : 503);
  }
  let what = null; try { what = meaning(JSON.parse(m.Message)); } catch (e) { }
  if (what) await env.WORKS.get(env.WORKS.idFromName("england")).take(what);
  return no(200);
}

// ---------------- keeping them

/** The works going on now, in a small database. [sql] is Cloudflare's. */
export class Kept {
  constructor(sql) { this.sql = sql; sql.exec("CREATE TABLE IF NOT EXISTS works (ref TEXT PRIMARY KEY, at INTEGER, until INTEGER, work TEXT)"); }
  take({ ref, at, work }) {
    // (messages can come out of order, so the time of the last one is kept a day even for works that have ended)
    this.sql.exec("INSERT INTO works (ref, at, until, work) VALUES (?, ?, ?, ?) ON CONFLICT (ref) DO UPDATE SET at = excluded.at, until = excluded.until, work = excluded.work WHERE excluded.at >= works.at",
      ref, at, work ? work[1] : at + DAY, work ? JSON.stringify(work) : null);
  }
  list(now) {
    this.sql.exec("DELETE FROM works WHERE until < ?", now);
    return this.sql.exec("SELECT work FROM works WHERE work IS NOT NULL").toArray().map(r => JSON.parse(r.work));
  }
}
