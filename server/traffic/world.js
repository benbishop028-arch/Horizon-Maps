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

/** What the words of an entry say is shut, when the entry itself doesn't: "lane", "aside" (only the hard shoulder, a slip road or a turning lane) or "". */
export function shutWords(text) {
  const parts = text.split(/[.;]\s/).filter(s => /\bclosed\b/i.test(s)); if (!parts.length) return "";
  const main = parts.filter(s => !/\b(shoulder|ramps?|merging|turning|hov)\b/i.test(s)); if (!main.length) return "aside";
  return main.some(s => /\blanes?\b|\b\d of \d\b/i.test(s)) ? "lane" : "";
}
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
    const said = !p.vehicle_impact || p.vehicle_impact === "unknown" ? shutWords(text) : ""; if (said === "aside") continue;
    let kind = IMPACT[p.vehicle_impact] || (said === "lane" && !HOURS.test(text) ? "laneClosed" : "roadWorks");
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

// ---------------- California: Caltrans' lane closures and the Highway Patrol's incidents

/** The rows of a comma-separated file, by the names in its first line. */
export function table(text) {
  const rows = []; let head = null;
  for (const line of text.split(/\r?\n/)) {
    if (!line) continue;
    const c = line.includes('"') ? [...line.matchAll(/(?:^|,)(?:"((?:[^"]|"")*)"|([^,]*))/g)].map(m => m[1] !== undefined ? m[1].replace(/""/g, '"') : m[2]) : line.split(",");
    if (!head) head = c; else if (c.length === head.length) rows.push(Object.fromEntries(head.map((h, i) => [h, c[i]])));
  }
  return rows;
}
/** Only what the crew has reported as set up and not yet as picked up: most of what is planned never happens at the planned time. */
export function caltrans(rows, now) {
  const out = [];
  for (const r of rows) {
    if (r.isCode1097 !== "true" || r.isCode1098 === "true" || r.isCode1022 === "true" || !/^(Mainline|Conventional Hwy|Expressway|Freeway|Surface Street)$/i.test(r.facility) || /rest area/i.test(r.typeOfWork)) continue;
    const at = [r.beginLatitude, r.beginLongitude, r.endLatitude, r.endLongitude].map(Number), to = +r.closureEndEpoch; if (!at[0] || !at[1] || (to && to <= now)) continue;
    const full = /^full$/i.test(r.typeOfClosure), lanes = String(r.lanesClosed || "").split(",").map(s => s.trim()), lane = lanes.some(s => /^(\d+|all)$/i.test(s));
    // (only the hard shoulder)
    if (!full && !lane && /^lane$/i.test(r.typeOfClosure)) continue;
    const p = at.map(v => Math.round(v * 1e5)), line = p[2] && p[3] && (p[2] !== p[0] || p[3] !== p[1]) ? p : p.slice(0, 2);
    const x = entry(full ? "roadClosed" : /^lane$/i.test(r.typeOfClosure) ? "laneClosed" : "roadWorks", to, line, r.beginRoute, COMPASS[String(r.travelFlowDirection).trim().toLowerCase() + "bound"] ?? -1, now);
    if (x) { x[5] = Math.min(120, parseInt(r.estimatedDelay) || 0) * 60; out.push(x); }
  }
  return paired(out);
}
export function patrol(xml, now) {
  if (!/<State\b/.test(xml)) throw new Error("no list");
  const out = [];
  for (const m of xml.matchAll(/<Log ID.*?<\/Log>/gs)) {
    const is = n => (m[0].match(new RegExp(`<${n}>"?([^"<]*)`)) || [])[1] || "", type = is("LogType"), at = is("LATLON").split(":").map(Number);
    if (!(at[0] > 3e7 && at[1] > 1e8)) continue;
    // (its clock is California's own; a crash still listed after six hours has been forgotten)
    const kind = /^(1179|1180|1181|1182|1183|1144)\b/.test(type) ? "accident" : /^CLOSURE/i.test(type) ? "mayBeShut" : /^1125/.test(type) ? "danger" : null, t = Date.parse(is("LogTime").replace(/\s+/g, " ").replace(/(\d)([AP]M)/, "$1 $2") + " UTC") / 1000 + 8 * HOUR;
    if (!kind || !t || now - t > (kind === "mayBeShut" ? 7 * DAY : 6 * HOUR)) continue;
    out.push(entry(kind, now + HOUR, [Math.round(at[0] / 10), -Math.round(at[1] / 10)], (is("Location").match(/\b(?:I|US|SR)-?\d+/i) || [""])[0].toUpperCase(), -1, now));
  }
  return out;
}

// ---------------- Toronto: the city's road restrictions

export function toronto(j, now) {
  if (!Array.isArray(j.Closure)) throw new Error("no list");
  const out = [];
  for (const e of j.Closure) {
    // (currImpact is "None" outside the hours it is really there)
    const from = e.startTime / 1000, to = e.endTime / 1000; if (+e.expired || !from || from > now || (to && to <= now) || !e.currImpact || e.currImpact === "None") continue;
    const line = [...String(e.geoPolyline || "").matchAll(/\[(-?[\d.]+),\s*(-?[\d.]+)\]/g)].map(m => [+m[1], +m[2]]); if (!line.length) continue;
    const both = e.directionsAffected === "BOTH_DIRECTIONS", shut = e.type === "ROAD_CLOSED";
    // (a big street "closed" for a few metres, or for staging, is mostly one lane of it)
    const l = flat(line), sure = both && e.workPeriod === "Continuous" && (!/arterial|expressway|collector/i.test(e.roadClass || "") || e.currImpact === "High" && length(l) > 150 && !/staging|lane (closed|occupied)/i.test(e.description || ""));
    const x = entry(shut ? sure ? "roadClosed" : "mayBeShut" : /hazard/i.test(e.type) ? "danger" : /accident|collision/i.test(e.type) ? "accident" : "roadWorks", to, l, String(e.road || "").slice(0, 40), -1, now);
    if (x) { x[4] = both ? 1 : 0; if (/^local/i.test(e.roadClass || "")) x[6] = 1; out.push(x); }
  }
  return out;
}

// ---------------- Illinois: the state's closures, roadworks and crashes

export function illinois({ shut, works, points, lines }, now) {
  if (![shut, works, points, lines].every(j => Array.isArray(j.features))) throw new Error("no list");
  const out = [], parts = g => !g || !g.coordinates ? [] : g.type === "MultiLineString" ? joined(g.coordinates.map(flat)) : [flat(g.type === "Point" ? [g.coordinates] : g.coordinates)];
  const had = new Set(), seen = new Set(), WAYS = { nb: 0, eb: 90, sb: 180, wb: 270 }, name = c => { const m = c.match(/^([IUS])0*(\d+)/); return m ? { I: "I-", U: "US ", S: "IL " }[m[1]] + m[2] : ""; };
  for (const [list, sure] of [[shut, true], [works, false]]) for (const f of list.features) {
    const p = f.properties, text = String(p.SuggestionToMotorist || p.Comments || ""), from = p.StartDate / 1000, to = p.EndDate / 1000; if (!from || from > now || (to && to <= now) || /ramp/i.test((p.ConstructionType || "") + text)) continue;
    // ("Bridge Closed" is also said of a motorway with "expect delays"; and "11-06 MAX WIDTH" alone is for lorries)
    const what = text.split("-----").pop(), closed = /closed/i.test(what); if (!closed && !sure && !/delay|road ?work|improvement|lane/i.test(what)) continue;
    const one = text.match(/\b([NESW]B)[ -]ONLY\b/i) || [], road = name(text), big = /^I-/.test(road), kind = !closed || big && !sure ? "roadWorks" : sure && !big ? "roadClosed" : "mayBeShut";
    // (the closures are in the roadworks list as well)
    for (const l of parts(f.geometry)) if (sure ? had.add(l.join()) : !had.has(l.join())) out.push(entry(kind, to, l, road, WAYS[(one[1] || "").toLowerCase()] ?? -1, now));
  }
  for (const f of [...lines.features, ...points.features]) {
    const p = f.properties, from = p.StartDate / 1000, to = p.EndDate / 1000; if (/historic/i.test(p.Status || "") || seen.has(p.id) || !from || from > now || now - from > DAY || (to && to <= now) || /\bramp\b/i.test(p.Location || "")) continue;
    seen.add(p.id); const m = String(p.Location || "").match(/\b([NESW]B)\b\s+((?:I|US|IL)-\d+)?/) || [];
    for (const l of parts(f.geometry)) out.push(entry(/crash/i.test(p.Description || "") ? "accident" : p.FullClosure === "True" ? "mayBeShut" : "danger", to || now + 2 * HOUR, l, m[2] || "", WAYS[(m[1] || "").toLowerCase()] ?? -1, now));
  }
  return paired(out);
}
