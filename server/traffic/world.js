// More countries' closures, roadworks and incidents, from open data with no key: the US states' shared work zone format (WZDx), British
// Columbia, Quebec, New Zealand and Western Australia. Each reader gives the same list as roads.js (see abroad.js for what is in it).
import { joined, simpler, length } from "./roads.js";

const HOUR = 3600, DAY = 86400;
const secs = s => Math.floor(Date.parse(String(s || "")) / 1000) || 0;
const flat = l => l.flatMap(p => [Math.round(p[1] * 1e5), Math.round(p[0] * 1e5)]);
const COMPASS = { northbound: 0, eastbound: 90, southbound: 180, westbound: 270, n: 0, ne: 45, e: 90, se: 135, s: 180, sw: 225, w: 270, nw: 315, nord: 0, est: 90, sud: 180, ouest: 270 };
/** Shut only at some hours, going by its words ("8pm and 4am"; not "9/14/2026 7:00 AM MT to 1/29/2027 7:00 PM"). */
const HOURS = /\bnight|overnight|\bnuit\b|\d\s?[ap]\.?m\.?\s*(to|and|until|-)\s*\d{1,2}([:.]\d\d)?\s?[ap]\.?m/i;

/** "Closed", but traffic is taken past on the other side. */
const PAST = /\b(shifted|crossover|cross-over|contraflow|head-to-head|two-way traffic|one lane (is |remains )?open|contresens)\b/i;

/** [line] turned round when it is drawn against the way ([way] in degrees) it is for. */
export function along(line, way) {
  if (line.length < 4 || way < 0) return line;
  const n = line.length, dy = line[n - 2] - line[0], dx = (line[n - 1] - line[1]) * Math.cos(line[0] / 1e5 * Math.PI / 180), a = way * Math.PI / 180;
  if (dy * Math.cos(a) + dx * Math.sin(a) >= 0) return line;
  const out = []; for (let i = n - 2; i >= 0; i -= 2) out.push(line[i], line[i + 1]); return out;
}
/** One entry. Two far-apart points are only its ends, and a closure sends people another way, so it needs to say from where to where. */
export function entry(kind, until, line, road, way, now) {
  const l = along(line, way), ends = l.length === 4 && length(l) > 300, point = l.length < 4 || length(l) < 5;
  // (hundreds of km of "roadworks" is a notice, not a place)
  if (kind !== "roadClosed" && length(l) > 60000) return null;
  return [kind === "roadClosed" && point ? "mayBeShut" : kind, Math.min(until || 1e12, now + DAY), point ? l.slice(0, 2) : simpler(l), road || "", way < 0 ? 1 : 0, 0, 0, ends ? 1 : 0, point ? way : -1];
}
/** The same thing given once for each way along a road becomes one for both. */
export function paired(list) {
  const by = new Map(), out = [];
  for (const x of list) {
    if (!x) continue;
    const l = x[2], a = l[0] + "," + l[1], b = l[l.length - 2] + "," + l[l.length - 1], k = [x[0], ...[a, b].sort()].join("|"), o = by.get(k);
    if (o) { if (o[4] || x[4] || (l.length > 2 ? a !== o[2][0] + "," + o[2][1] : o[8] !== x[8])) { o[4] = 1; o[8] = -1; } continue; }
    by.set(k, x); out.push(x);
  }
  return out;
}

// ---------------- the United States: WZDx, one format for every state

const IMPACT = { "all-lanes-closed": "roadClosed", "some-lanes-closed": "laneClosed", "some-lanes-closed-merge-left": "laneClosed", "some-lanes-closed-merge-right": "laneClosed" };
export function wzdx(j, now) {
  if (!Array.isArray(j.features)) throw new Error("no list");
  const info = j.feed_info || j.road_event_feed_info || {}, made = secs(info.update_date);
  if (made && now - made > 2 * DAY) throw new Error("out of date");
  const out = [];
  for (const f of j.features) {
    const p = f.properties || {}, c = p.core_details || p, g = f.geometry; if (!g || !g.coordinates || (c.event_type && c.event_type !== "work-zone")) continue;
    const from = secs(p.start_date), to = secs(p.end_date); if (!from || from > now || (to && to <= now) || /pending|planned|completed|cancelled/.test(p.event_status || c.event_status || "")) continue;
    const names = c.road_names || [], text = String(c.description || c.name || "");
    // (slip roads, rest areas and shoulders aren't for a car going past)
    if (/\b(ramp|rp|weigh station|rest area)\b/i.test(names.join(" ") + " " + text.slice(0, 40)) || (p.lanes || []).some(l => l.status === "closed") && (p.lanes || []).every(l => l.status !== "closed" || /shoulder/.test(l.type || ""))) continue;
    let kind = IMPACT[p.vehicle_impact] || "roadWorks";
    if (kind === "roadClosed") kind = PAST.test(text) ? "roadWorks" : HOURS.test(text) ? "mayBeShut" : kind;
    const way = /both directions|both gates|for the (winter|season)/i.test(text) ? -1 : COMPASS[c.direction] ?? -1, road = String(names[0] || "").slice(0, 40);
    for (const l of g.type === "MultiLineString" ? joined(g.coordinates.map(flat)) : [flat(g.type === "Point" ? [g.coordinates] : g.coordinates)]) if (l.length > 1) out.push(entry(kind, to, l, road, way, now));
  }
  return paired(out);
}
// ---------------- British Columbia: DriveBC (Open511)

export function columbia(list, now) {
  const out = [];
  for (const e of list) {
    const r = (e.roads || [])[0] || {}, text = String(e.description || ""), g = e.geography; if (!g || !g.coordinates || e.status !== "ACTIVE" || /ferry/i.test(r.name || "")) continue;
    const span = ((e.schedule || {}).intervals || []).map(i => i.split("/").map(t => secs(t && !/Z|[+-]\d\d:?\d\d$/.test(t) ? t + "Z" : t))), on = span.find(([a, z]) => a <= now && (!z || z > now)); if (span.length && !on) continue;
    let kind = r.state === "CLOSED" ? "roadClosed" : r.state === "SOME_LANES_CLOSED" ? "laneClosed" : /^(vehicle incident|accident|collision|motor vehicle)/i.test(text) ? "accident" : /^(congestion|heavy traffic)/i.test(text) ? "jam"
      : e.event_type === "CONSTRUCTION" ? "roadWorks" : e.event_type === "INCIDENT" && !/^(adverse weather|behind schedule|wildlife|geotechnical)/i.test(text) ? "danger" : null;
    if (!kind) continue;
    if (kind === "roadClosed" && PAST.test(text)) kind = "roadWorks";
    if (kind === "roadClosed" && (HOURS.test(text) || (e.event_subtypes || []).includes("PLANNED_EVENT") && !on)) kind = "mayBeShut";
    const way = COMPASS[String(r.direction || "").toLowerCase()] ?? -1, road = /^other roads$/i.test(r.name || "") ? "" : r.name || "";
    for (const l of g.type === "MultiLineString" ? joined(g.coordinates.map(flat)) : [flat(g.type === "Point" ? [g.coordinates] : g.coordinates)]) out.push(entry(kind, (on || [])[1], l, road, way, now));
  }
  return paired(out);
}

// ---------------- Quebec: the ministry's roadworks

export function quebec(j, now) {
  if (!Array.isArray(j.features)) throw new Error("no list");
  const out = [], at = s => secs(String(s || "").replace(/\//g, "-").replace(" ", "T") + "-05:00");
  for (const f of j.features) {
    const p = f.properties || {}, g = f.geometry, from = at(p.debut), to = at(p.fin), what = String(p.entrave || ""); if (!g || !g.coordinates || !from || from > now || (to && to <= now)) continue;
    const shut = /(route|autoroute|pont|tunnel|rue) fermée?/i.test(what), always = /en tout temps/i.test(what) && !/sauf|lourds/i.test(what);
    const kind = shut ? always ? "roadClosed" : "mayBeShut" : /fermeture d[^.\n]*voies? sur/i.test(what) ? "laneClosed" : "roadWorks";
    const d = String(p.direction || "").trim().toLowerCase(), way = COMPASS[d] ?? -1, n = String(p.routeAutoroute || "");
    for (const l of g.type === "MultiLineString" ? joined(g.coordinates.map(flat)) : [flat(g.type === "Point" ? [g.coordinates] : g.coordinates)]) out.push(entry(kind, to, l, n, way, now));
  }
  return paired(out);
}

// ---------------- New Zealand: NZTA's road events (state highways)

export function newZealand(j, now) {
  const list = (j.response || {}).roadevent; if (!Array.isArray(list)) throw new Error("no list");
  const out = [];
  for (const e of list) {
    const text = String(e.eventComments || ""), what = String(e.eventDescription || ""), from = secs(e.startDate), to = secs(e.endDate), shut = e.impact === "Road Closed";
    if (e.status !== "Active" || !from || from > now || (to && to <= now)) continue;
    let kind = shut ? HOURS.test(text) || /heavy vehicles|trucks|one direction|slip lane|(north|south|east|west)bound/i.test(text) ? "mayBeShut" : "roadClosed" : /crash/i.test(what) ? now - from < 12 * HOUR ? "accident" : "danger"
      : /work|surfac|maintenance|repair|construction|stabilisation/i.test(what) || e.eventType === "Road Work" ? "roadWorks" : /flood|slip|hazard|ice|snow|debris|fire/i.test(what) || e.eventType === "Road Hazard" ? "danger" : null;
    if (!kind) continue;
    const parts = (String(e.geometry || "").match(/\(([^()]+)\)/g) || []).map(s => s.slice(1, -1).split(",").map(q => q.trim().split(/\s+/).map(Number))).filter(l => l.length && l.every(q => q.length >= 2 && q.every(Number.isFinite)));
    const road = ((e.journey || {}).name || "").match(/^SH\d+\w?/);
    for (const l of [...parts.filter(l => l.length < 2).map(flat), ...joined(parts.filter(l => l.length > 1).map(flat))]) out.push(entry(kind, to, l, road ? road[0] : "", -1, now));
  }
  return paired(out);
}

// ---------------- Western Australia: Main Roads' closures, incidents and roadworks

export function westAustralia({ closures, incidents, works }, now) {
  if (![closures, incidents, works].every(j => Array.isArray(j.features))) throw new Error("no list");
  const out = [], at = s => { const m = String(s || "").match(/^(\d\d)\/(\d\d)\/(\d{4}) (\d\d:\d\d)/); return m ? secs(`${m[3]}-${m[2]}-${m[1]}T${m[4]}:00+08:00`) : 0; };
  const lines = g => !g || !g.coordinates ? [] : g.type === "MultiLineString" ? joined(g.coordinates.map(flat)) : [flat(g.type === "Point" ? [g.coordinates] : g.coordinates)];
  const road = p => /^local road$/i.test(p.Road || "") ? p.LocalRoadName || "" : String(p.Road || "").replace(/\s*\(\w\d+\)$/, "");
  for (const f of closures.features) for (const l of lines(f.geometry)) out.push(entry(/^road closed$/i.test((f.properties.ClosureTyp || "").trim()) ? "roadClosed" : "danger", 0, l, road(f.properties), -1, now));
  for (const f of incidents.features) { const t = f.properties.IncidentTy || ""; for (const l of lines(f.geometry)) out.push(entry(/crash/i.test(t) ? "accident" : /break/i.test(t) ? "breakdown" : /congest/i.test(t) ? "jam" : "danger", 0, l, road(f.properties), -1, now)); }
  for (const f of works.features) {
    const p = f.properties, from = at(p.DateStarte), to = at(p.EstimatedC); if (from > now || (to && to <= now) || /mining/i.test(p.Descriptio || "")) continue;
    for (const l of lines(f.geometry)) out.push(entry("roadWorks", to, l, road(p), -1, now));
  }
  return paired(out);
}
