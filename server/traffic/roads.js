// Closures, roadworks, queues and delays, as one file for the app: incidents/gb.bin, cut into squares like the chargers' (see README.md).
// National Highways (motorways and big A roads in England): its closure lists and what the signs say. Everything else in England comes from
// Street Manager (works.js).
import { packed } from "./europe.js";

const ROADS = "https://api.data.nationalhighways.co.uk", HOUR = 3600;
import { STATES } from "./states.js";
export const BOX = [-6.5, 49.8, 1.9, 55.9];
export const CREDIT = "England: closures and signs from National Highways, roadworks from Street Manager (Department for Transport). " +
  "Contains public sector information licensed under the Open Government Licence v3.0.";

/** Each page of a list. Never follows a redirect, so the key can't be handed to another site, and an error never has the address in it. */
export async function pages(env, path, ask, get = fetch) {
  const out = []; let url = ROADS + path + "?" + new URLSearchParams(ask);
  for (let i = 0; i < 8 && url; i++) {
    let r; try { r = await get(url, { headers: { "Ocp-Apim-Subscription-Key": env.NATIONAL_HIGHWAYS_KEY, "X-Response-MediaType": "application/json" }, redirect: "manual", signal: AbortSignal.timeout(20000) }); }
    catch (e) { throw new Error("no answer"); }
    if (r.status !== 200) throw new Error("HTTP " + r.status);
    const body = await r.text(); if (body.trim()) out.push(JSON.parse(body));
    const next = r.headers.get("x-next"); if (!next) return out;
    const u = /^https?:|^\//.test(next) ? new URL(next, ROADS) : new URL(url); if (u.origin !== ROADS) return out;
    if (!/^https?:|^\//.test(next)) u.searchParams.set("pageCursor", next);
    if (u.href === url) return out; url = u.href;
  }
  return out;
}

function* find(o, key) { if (o && typeof o === "object") for (const k in o) { if (k === key) yield o[k]; else yield* find(o[k], key); } }
const time = s => Math.floor(Date.parse(String(s || "").replace(/\.\d+Z$/, "Z")) / 1000) || 0;

// ---------------- lines: flat lists of latitude, longitude in 100,000ths of a degree

const M = 1.11, east = y => M * Math.cos(y / 1e5 * Math.PI / 180);
export const metres = (l, i, j) => Math.hypot((l[j] - l[i]) * M, (l[j + 1] - l[i + 1]) * east(l[i]));
export const length = l => { let d = 0; for (let i = 2; i < l.length; i += 2) d += metres(l, i - 2, i); return d; };
/** The same line with fewer points, never more than [by] metres off it. */
export function simpler(l, by = 5) {
  const n = l.length / 2; if (n < 3) return l;
  const keep = new Uint8Array(n); keep[0] = keep[n - 1] = 1; const todo = [[0, n - 1]];
  while (todo.length) {
    const [a, b] = todo.pop(); let far = by, at = -1; const k = east(l[a * 2]), dx = (l[b * 2 + 1] - l[a * 2 + 1]) * k, dy = (l[b * 2] - l[a * 2]) * M, d2 = dx * dx + dy * dy;
    for (let i = a + 1; i < b; i++) {
      const x = (l[i * 2 + 1] - l[a * 2 + 1]) * k, y = (l[i * 2] - l[a * 2]) * M, t = d2 ? Math.max(0, Math.min(1, (x * dx + y * dy) / d2)) : 0, d = Math.hypot(x - t * dx, y - t * dy);
      if (d > far) { far = d; at = i; }
    }
    if (at > 0) { keep[at] = 1; todo.push([a, at], [at, b]); }
  }
  return l.filter((_, i) => keep[i >> 1]);
}
/** Stretches that follow on from each other as one line, in the order they are driven. */
export function joined(lines) {
  const left = lines.filter(l => l.length >= 4).map(l => l.slice()), out = [];
  const meet = (a, b) => metres([a[a.length - 2], a[a.length - 1], b[0], b[1]], 0, 2) < 30;
  while (left.length) {
    let l = left.shift();
    for (let go = true; go;) { go = false; for (let i = 0; i < left.length; i++) { if (meet(l, left[i])) l = l.concat(left.splice(i, 1)[0]); else if (meet(left[i], l)) l = left.splice(i, 1)[0].concat(l); else continue; go = true; break; } }
    out.push(l);
  }
  return out;
}

// ---------------- the closure lists

// (which of the app's kinds each is; "mayBeShut" is a closure nobody has said has really begun)
export const CLOSED = "roadClosed", MAYBE = "mayBeShut", LANE = "laneClosed", WORKS = "roadWorks", JAM = "jam", CRASH = "accident", DANGER = "danger";
const RANK = [CLOSED, MAYBE, LANE, WORKS];

function parts(rec) {
  const l = rec.locationReference || {}, group = l.locLocationGroupByList?.locationContainedInGroup;
  return (Array.isArray(group) ? group : [l]).map(p => {
    const at = p.locLinearLocation, s = at?.supplementaryPositionalDescription || {}, on = p.locSingleRoadLinearLocation?.linearWithinLinearElement?.[0];
    const n = String(at?.gmlLineString?.locGmlLineString?.posList || "").trim().split(/\s+/).map(v => Math.round(Number(v) * 1e5));
    if (n.length < 4 || n.length % 2 || n.some(v => !Number.isFinite(v))) return null;
    const lanes = []; let open = null;
    for (const c of s.carriageway || []) {
      for (const x of c.lane || []) lanes.push([x.laneUsage?.extendedValueG || "", String(x.laneExtensionG?.impactOnLanes?.impactExtensionG?.lanesStatus || "").toLowerCase()]);
      const o = c.carriagewayExtensionG?.impactOnCarriageway?.numberOfOperationalLanes; if (typeof o === "number") open = Math.max(open ?? 0, o);
    }
    return { line: n, lanes, open, both: on?.directionRelativeOnLinearSection === "both", road: on?.linearElement?.locLinearElementByCode?.roadName || "" };
  }).filter(Boolean);
}
const DRIVEN = u => !/^(lh|rh|hs|lb|layby)/i.test(u);   // (not the hard shoulder or a layby)

/**
 * What is really on the road now, from one closure list: [kind, until, line, road, both ways]. Hard shoulder works, and works that haven't
 * begun, are left out. A whole road that is due to be shut for a few hours now, but that nobody has said has begun, "may be shut": some
 * contractors never say.
 */
export function closures(list, now) {
  const out = [], seen = new Set();
  for (const sits of find(list, "situationRecord")) for (const q of sits) {
    const r = Object.values(q)[0]; if (!r) continue;
    const v = r.validity || {}, t = v.validityTimeSpecification || {}, from = time(t.overallStartTime), to = time(t.overallEndTime), signs = r.source?.sourceIdentification !== "roadworks";
    const active = v.validityStatus === "active", due = v.validityStatus === "planned" && from <= now && to > now && to - from <= 14 * HOUR;
    // (a sign's closure runs for a quarter of an hour at a time and is renewed while it lasts)
    if (!active && !due || from > now || to < now - (signs ? HOUR / 2 : 0)) continue;
    const whole = r.roadOrCarriagewayOrLaneManagementType?.value === "carriagewayClosures", by = new Map();
    const p = parts(r); if (p.length > 60) continue;    // (a lorry working its way along a whole motorway: no telling where it is)
    for (const x of p) {
      const shut = x.lanes.filter(([u, s]) => s === "closed" && DRIVEN(u)).length, moved = x.lanes.some(([u, s]) => DRIVEN(u) && /^(narrow|borrowed|loaned)$/.test(s));
      const all = whole && !x.open || signs && shut > 0 && x.open === 0;
      const kind = all ? active ? CLOSED : MAYBE : !active ? null : shut ? LANE : moved ? WORKS : null;
      if (kind) { const k = kind + "|" + x.road + "|" + (x.both ? 1 : 0); by.has(k) ? by.get(k).push(x.line) : by.set(k, [x.line]); }
    }
    for (const [k, lines] of by) {
      const [kind, road, both] = k.split("|");
      for (const l of joined(lines)) {
        const line = simpler(l), key = kind + line.slice(0, 2) + line.slice(-2); if (seen.has(key)) continue; seen.add(key);
        out.push([kind, signs ? now + HOUR / 2 : to, line, road, +both]);
      }
    }
  }
  return out;
}

// ---------------- the signs

const SOON = 3 * HOUR, WHILE = 6 * HOUR, TODAY = 24 * HOUR;
// (what is still to come, or only sometimes: "M5 J1 29 DEC", "8 JAN - 27 FEB", "CLOSED 9PM-6AM")
const LATER = /\b(JAN|FEB|MAR|APR|MAY|JUNE?|JULY?|AUG|SEPT?|OCT|NOV|DEC)[A-Z]*\b|\b(MON|TUE|WED|THU|FRI|SAT|SUN)[A-Z]*\b|\d\s?[AP]M\b|\b\d{1,2}[:.]?\d\d\s?-\s?\d|\b(FROM|UNTIL|TONIGHT|OVERNIGHT|NIGHTS?|WEEKENDS?|TOMORROW|EVENING)\b/;

/** [id, words, when they were set] for each sign with something on it. */
export function boards(list) {
  const out = [];
  for (const units of find(list, "vmsControllerStatus")) for (const u of units) {
    const id = String(u.vmsControllerReference?.idG || ""), w = []; let at = 0;
    for (const s of u.vmsStatus || []) for (const m of s.vmsStatus?.vmsMessage || []) {
      at = Math.max(at, time(m.vmsMessage?.timeLastSet));
      for (const l of find(m, "textLine")) for (const x of Array.isArray(l) ? l : []) { const t = x?.textLine?.textLine; if (typeof t === "string" && t.trim()) w.push(t.trim()); }
    }
    if (id && w.length) out.push([id, w.join(" / ").replace(/\[\w+\]/g, " ").replace(/\s+/g, " ").toUpperCase().trim(), at]);
  }
  return out;
}

/** What a sign says about a stretch between two junctions: [road, from, to, kind, minutes], or nothing. */
export function stretch(words) {
  if (LATER.test(words)) return null;
  const s = words.replace(/ \/ /g, " "), m = /\b([AM]\d+(?:\(M\))?)\b.*?\bJ(\d+[A-Z]?)\s*(?:-|TO)\s*J?(\d+[A-Z]?)\b/.exec(s); if (!m || m[2] === m[3]) return null;
  // (two pieces of news on one sign: only what is said of this stretch counts, "M3 CLOSED J12-J11 / M3 DELAYS J13-J12")
  const two = words.split(" / ").filter(l => /\bJ\d+[A-Z]?\s*(-|TO)\s*J?\d/.test(l)); if (two.length > 1) return null;
  const mins = /(\d+)\s?MINS? DELAY/.exec(s);
  if (/\bCLOSED\b/.test(s)) return [m[1], m[2], m[3], CLOSED, 0];
  if (mins || /\b(DELAYS?|CONGESTION|QUEUES?|QUEUING)\b/.test(s)) return [m[1], m[2], m[3], JAM, mins ? Math.min(240, +mins[1]) : 0];
  return null;
}
/** What a sign says is just past it. */
export function ahead(words) {
  const s = words.replace(/ \/ /g, " "); if (LATER.test(words) || /\b[AM]\d+|\bJ\d/.test(s) || /AFTER JCT/.test(s)) return null;
  if (/\b(COLLISION|ACCIDENT)\b/.test(s)) return CRASH;
  if (/\b(QUEUES?|QUEUING|CONGESTION|SLOW TRAFFIC)\b/.test(s)) return JAM;
  if (/\bBLOCKED LANE\b|\bLANE CLOSURE\b/.test(s)) return LANE;
  if (/\b(INCIDENT|DEBRIS|PEDESTRIANS?|ANIMALS?|OBSTRUCTION|BROKEN DOWN|SPILLAGE)\b/.test(s)) return DANGER;
  return null;
}

/**
 * The same, as places on the road. [net] is motorways.json: "next" says how to get from each junction to the next one in each direction, and
 * "signs" has the bit of road after each sign.
 */
export function fromSigns(list, net, now) {
  const near = [], said = new Map();
  const line = i => { const l = net.lines[i].slice(); for (let j = 2; j < l.length; j++) l[j] += l[j - 2]; return l; };
  for (const [id, words, at] of list) {
    const s = stretch(words);
    if (s) {
      if (now - at > (s[3] === CLOSED ? TODAY : WHILE)) continue;
      const k = s.slice(0, 4).join("|"), o = said.get(k); if (o) { o.by.add(id); o.mins = at > o.at ? s[4] : o.mins; o.at = Math.max(o.at, at); } else said.set(k, { s, by: new Set([id]), mins: s[4], at });
      continue;
    }
    const kind = ahead(words), l = kind && now - at < SOON ? net.signs[id] : undefined;
    if (l !== undefined) near.push([kind, now + 900, line(l), "", 0, 0]);
  }
  // (a row of signs warns of the same thing: only the last before it counts, the one with none like it in the next 4 km the same way)
  const way = l => Math.atan2((l[3] - l[1]) * east(l[0]), (l[2] - l[0]) * M), turn = (a, b) => Math.abs(Math.atan2(Math.sin(a - b), Math.cos(a - b)));
  const out = near.filter((a, i) => !near.some((b, j) => {
    if (i === j || a[0] !== b[0]) return false;
    const go = [a[2][0], a[2][1], b[2][0], b[2][1]], d = metres(go, 0, 2);
    return d < 30 ? j < i && turn(way(a[2]), way(b[2])) < 1 : d < 4000 && turn(way(a[2]), way(go)) < 0.9 && turn(way(a[2]), way(b[2])) < 1.2;
  }));
  for (const { s: [road, from, to, kind], by, mins } of said.values()) {
    // (one sign alone may be stuck; a road that is shut is on several)
    if (kind === CLOSED && by.size < 2) continue;
    const step = net.next[road.replace(/\(M\)$/, "M")] || {}; let best = null;
    for (const way of Object.values(step)) {
      let l = [], j = from, n = 0; while (j !== to && way[j] && n++ < 12) { const p = line(way[j][1]); l = l.concat(l.length ? p.slice(2) : p); j = way[j][0]; }
      if (j === to && l.length >= 4 && (!best || l.length < best.length)) best = l;
    }
    if (best) out.push([kind, now + 900, best, road, 0, mins * 60]);
  }
  return out;
}

// ---------------- the file

/** [kind, until, line, road, both ways, seconds of delay, small street, only the ends known, way] of each, in the squares they are in. */
export async function file(list, now) {
  const by = new Map(), id = l => { let h = 5381; for (const v of l) h = (h * 33 ^ v) >>> 0; return h.toString(36); };
  for (const [kind, until, line, road, both, delay, small, ends, way] of list) {
    if (until <= now || line.length < 2) continue;
    const o = [kind + "-" + id(line), kind, road || "", delay || 0, both ? 1 : 0, line, small ? 1 : 0, ends ? 1 : 0, way ?? -1], in_ = new Set();
    // (every 5 km or so along it, so no square it passes through is missed)
    for (let i = 0; i < line.length; i += 2) {
      const n = i ? Math.ceil(metres(line, i - 2, i) / 5000) || 1 : 1;
      for (let k = 1; k <= n; k++) { const f = i ? k / n : 1, a = i ? i - 2 : 0; in_.add(square(line[a] + (line[i] - line[a]) * f, line[a + 1] + (line[i + 1] - line[a + 1]) * f)); }
    }
    for (const q of in_) by.has(q) ? by.get(q).push(o) : by.set(q, [o]);
  }
  return bundle([...by].map(([q, l]) => [q, { format: 1, square: q, at: now, incidents: l }]), now);
}
const square = (y, x) => Math.floor((y / 1e5 + 90) * 4) * 1440 + Math.floor((x / 1e5 + 180) * 4);
const HEADER = 16384;
async function bundle(squares, now) {
  squares.sort((a, b) => a[0] - b[0]); if (squares.length > (HEADER - 10) / 8) throw new Error("too many squares");
  const p = []; let size = HEADER; for (const [, o] of squares) { const b = await packed(JSON.stringify(o)); p.push(b); size += b.length; }
  const all = new Uint8Array(size), v = new DataView(all.buffer); all.set([72, 90, 67, 49]); v.setUint32(4, now); v.setUint16(8, p.length);
  let to = HEADER; squares.forEach(([q], i) => { v.setUint32(10 + i * 8, q); v.setUint32(14 + i * 8, p[i].length); all.set(p[i], to); to += p[i].length; });
  return all;
}

// ---------------- on the clock

const stamp = t => new Date(t * 1000).toISOString().slice(0, 19);
const MEMORY = "incidents/gb-memory.json", KEEP = 15 * 60;

/** The countries there are, for the app: where each is, roughly, and who to thank. */
export const LANDS = [
  { id: "gb", box: BOX, credit: CREDIT },
  { id: "fi", box: [19.0, 59.4, 31.7, 70.2], credit: "Finland: Fintraffic / digitraffic.fi, licence CC BY 4.0. The data has been put in a shorter form." },
  { id: "fr", box: [-5.3, 41.3, 9.7, 51.2], credit: "France: Bison Futé / DIR, through transport.data.gouv.fr, Licence Ouverte 2.0." },
  { id: "nl", box: [3.3, 50.7, 7.3, 53.6], credit: "Netherlands: NDW (Nationaal Dataportaal Wegverkeer), open data." },
  { id: "lu", box: [5.7, 49.4, 6.6, 50.2], credit: "Luxembourg: CITA / Ponts et Chaussées, through data.public.lu, CC0." },
  { id: "cabc", box: [-139.1, 48.2, -114.0, 60.1], credit: "British Columbia: DriveBC. Contains information licensed under the Open Government Licence – British Columbia." },
  { id: "caqc", box: [-79.8, 44.9, -57.0, 62.7], credit: "Quebec: Ministère des Transports et de la Mobilité durable, through Données Québec, CC BY 4.0." },
  { id: "nz", box: [166.2, -47.5, 178.8, -34.2], credit: "New Zealand: NZ Transport Agency Waka Kotahi." },
  { id: "auwa", box: [112.8, -35.3, 129.1, -13.5], credit: "Western Australia: Main Roads Western Australia, CC BY." },
  { id: "catr", box: [-79.7, 43.5, -79.1, 43.9], credit: "Toronto: City of Toronto. Contains information licensed under the Open Government Licence – Toronto." },
  { id: "usil", box: [-91.6, 36.9, -87.0, 42.6], credit: "Illinois: Illinois Department of Transportation." },
  { id: "usca", box: [-124.6, 32.4, -114.0, 42.1], credit: "California: Caltrans and the California Highway Patrol." },
  ...STATES.map(({ id, box, name }) => ({ id, box, credit: `${name}: the state's or county's open work zone feed (WZDx), through the US Department of Transportation.` })),
];
const publish = async (env, id, list, now) => env.FILES.put(`incidents/${id}.bin`, await file(list, now), { httpMetadata: { contentType: "application/octet-stream", cacheControl: "public, max-age=60" } });

/** One of the other countries (abroad.js). When it doesn't answer, the old file is left to grow old, and the app then drops it. */
export async function abroad(env, id, land, now = Math.floor(Date.now() / 1000), get = fetch, pause = ms => new Promise(r => setTimeout(r, ms))) {
  let why;
  for (const again of [true, false]) try { await publish(env, id, await land.read(now, get), now); return; } catch (e) {
    why = /^(HTTP \d+|no answer|cut short)$/.test(e.message) ? e.message : "not readable (" + e.name + ")";
    // (several servers drop a request now and then: one more try, unless it was refused)
    if (!again || !/^(HTTP 5\d\d|no answer|cut short)$/.test(why)) break;
    await pause(8000);
  }
  // (why, for whoever looks after this: the Worker's own log is only seen while it is being watched)
  console.log(`incident problem, ${id}: ${why}`); await env.FILES.put(`incidents/${id}-problem.json`, JSON.stringify({ at: now, why }), { httpMetadata: { contentType: "application/json", cacheControl: "no-store" } });
  return why;
}

/** Every third minute: reads it all and makes the file. A source that doesn't answer keeps its last answer for a quarter of an hour. */
export async function roads(env, net, now = Math.floor(Date.now() / 1000), get = fetch) {
  let had = {}; try { had = await (await env.FILES.get(MEMORY))?.json() || {}; } catch (e) { }
  const wrong = {}, closed = type => pages(env, "/roads/v2.0/closures", { closureType: type, startDateTime: stamp(now - (type === "planned" ? HOUR : TODAY)), endDateTime: stamp(now + HOUR) }, get);
  const from = {
    planned: async () => closures(await closed("planned"), now),
    unplanned: async () => closures(await closed("unplanned"), now),
    signs: async () => { const [w, s, e, n] = BOX, b = boards(await pages(env, "/dvms/v1.0/vms", { bBox: [s, w, n, e].join(",") }, get)); if (!b.length) throw new Error("no signs"); return fromSigns(b, net, now); },
    works: async () => env.WORKS ? env.WORKS.get(env.WORKS.idFromName("england")).list(now) : [],
  };
  const keep = {}, all = []; let heard = 0;
  for (const k in from) {
    try { keep[k] = { at: now, l: await from[k]() }; }
    catch (e) { wrong[k] = /^(HTTP \d+|no signs)$/.test(e.message) ? e.message : "no answer"; if (had[k] && now - had[k].at < KEEP) keep[k] = had[k]; }
    if (keep[k]) { all.push(...keep[k].l); if (k !== "works") heard = Math.max(heard, keep[k].at); }
  }
  // (nothing at all from National Highways: the old file is left to grow old, and the app then drops it)
  if (heard) {
    await publish(env, "gb", all, now);
    await env.FILES.put("incidents/countries.json", JSON.stringify({ format: 1, countries: LANDS }), { httpMetadata: { contentType: "application/json", cacheControl: "public, max-age=3600" } });
  }
  // (the works are kept by Street Manager's own part)
  delete keep.works; await env.FILES.put(MEMORY, JSON.stringify(keep));
  if (Object.keys(wrong).length) console.log("incident problem: " + JSON.stringify(wrong));   // (never a key or an address)
  return wrong;
}
