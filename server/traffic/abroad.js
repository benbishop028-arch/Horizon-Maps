// Closures, roadworks, crashes and queues in other countries, from their road authorities' open data. Each gives the same list as roads.js:
// [kind, until, line, road, both ways, seconds of delay, small street, only the ends known, way (0 north, 90 east..., -1 not known)].
// To add a country: a reader here and an entry in ABROAD, and nothing in the app.
import { joined, simpler, length } from "./roads.js";
import { STATES } from "./states.js";
import { wzdx, columbia, quebec, newZealand, westAustralia, caltrans, patrol, table, toronto, illinois } from "./world.js";

const HOUR = 3600, DAY = 86400;
const secs = s => Math.floor(Date.parse(String(s || "")) / 1000) || 0;
const flat = l => l.flatMap(p => [Math.round(p[1] * 1e5), Math.round(p[0] * 1e5)]);

// ---------------- Finland: Fintraffic's traffic messages (JSON, with the whole line)

const FI = { ROAD_CLOSED: "roadClosed", SINGLE_CARRIAGEWAY_CLOSED: "laneClosed", SINGLE_LANE_CLOSED: "laneClosed", MULTIPLE_LANES_CLOSED: "laneClosed" };
const WORST = ["roadClosed", "accident", "mayBeShut", "laneClosed", "jam", "breakdown", "roadWorks", "danger"];
/** A crash and the lane it shuts are one thing to a driver: only the worst of what is in exactly the same place. */
const worst = l => { const by = new Map(); for (const x of l) { const k = x[2] + "|" + x[4] + "|" + x[8], o = by.get(k); if (!o || WORST.indexOf(x[0]) < WORST.indexOf(o[0])) by.set(k, x); } return [...by.values()]; };
const during = (t, now) => !t || (secs(t.startTime) <= now && (!t.endTime || secs(t.endTime) > now));

/** What a message about traffic (not roadworks) is, from its Finnish words. Ferries, and what isn't known here, are left out. */
export function finnish(type, words) {
  if (/ENDED|RETRACTED/.test(type || "") || words.some(w => /^Laut/.test(w))) return null;
  const k = words.map(w => /^Tie on suljettu/.test(w) ? "roadClosed" : /^(Ajokaista|Ajokaistoja|Toinen ajorata).* suljettu/.test(w) ? "laneClosed" : /onnettomuus/i.test(w) ? "accident" : /ruuhka|jono/i.test(w) ? "jam"
    : /^Liikennejärjestelyt/.test(w) ? "roadWorks" : /este tiellä|esine|eläi|hirvi|kaatunut|liukas|vaara/i.test(w) ? "danger" : null);
  if (/ACCIDENT/.test(type || "")) k.push("accident");
  return WORST.find(x => k.includes(x)) || null;
}
export function finland(list, now) {
  const out = [];
  for (const f of list.flatMap(j => j.features || [])) {
    const p = f.properties || {}, a = (p.announcements || [])[0], g = f.geometry; if (!a || !g || !g.coordinates) continue;
    let kind = null, until = 0;
    if (p.situationType === "ROAD_WORK") for (const w of a.roadWorkPhases || []) {
      if (!during(w.timeAndDuration, now)) continue;
      const k = (w.restrictions || []).filter(r => during(r.restriction && r.restriction.timeAndDuration, now)).map(r => FI[r.type]).concat("roadWorks").filter(Boolean), one = WORST.find(x => k.includes(x));
      if (!kind || WORST.indexOf(one) < WORST.indexOf(kind)) kind = one;
      until = Math.max(until, secs((w.timeAndDuration || {}).endTime));
    } else if (during(a.timeAndDuration, now)) { kind = finnish(p.trafficAnnouncementType, (a.features || []).map(x => x.name || "")); until = secs((a.timeAndDuration || {}).endTime); }
    if (!kind) continue;
    // (a single point can't say which way round it is shut)
    const lines = g.type === "Point" ? [flat([g.coordinates])] : joined((g.type === "LineString" ? [g.coordinates] : g.type === "MultiLineString" ? g.coordinates : []).map(flat)).map(l => simpler(l));
    const road = ((((a.locationDetails || {}).roadAddressLocation || {}).primaryPoint || {}).roadAddress || {}).road;
    for (const l of lines) out.push([kind === "roadClosed" && l.length < 4 ? "mayBeShut" : kind, until || now + DAY, l, road ? String(road) : "", 1, 0, 0]);
  }
  return worst(out);
}

// ---------------- France: the state's own roads (DATEX II, with only the two ends of each stretch)

const TYPES = { Accident: "accident", AbnormalTraffic: "jam", VehicleObstruction: "breakdown", MaintenanceWorks: "roadWorks", ConstructionWorks: "roadWorks", GeneralObstruction: "danger",
  EnvironmentalObstruction: "danger", InfrastructureDamageObstruction: "danger", NonWeatherRelatedRoadConditions: "danger", AnimalPresenceObstruction: "danger" };
const SHUT = { roadClosed: "roadClosed", closedPermanentlyForTheWinter: "roadClosed", carriagewayClosures: "roadClosed", laneClosures: "laneClosed", narrowLanes: "roadWorks", singleAlternateLineTraffic: "roadWorks", contraflow: "roadWorks" };
// (how old something with no end time may be: people forget to take a breakdown off the list)
const OLDEST = { accident: 6 * HOUR, jam: 4 * HOUR, breakdown: 6 * HOUR, danger: 14 * DAY };
const WAYS = { northBound: 0, northEastBound: 45, eastBound: 90, southEastBound: 135, southBound: 180, southWestBound: 225, westBound: 270, northWestBound: 315 };
const parisHour = t => Number(new Intl.DateTimeFormat("en-GB", { timeZone: "Europe/Paris", hour: "2-digit", hourCycle: "h23" }).format(new Date(t * 1000)));

export function france(xml, now) {
  if (!/<\/(\w+:)?payloadPublication>\s*(<\/[\w:]+>\s*)*$/.test(xml)) throw new Error("cut short");
  const out = [], hour = parisHour(now);
  for (const m of xml.matchAll(/<(?:\w+:)?situationRecord\s([^>]*)>([\s\S]*?)<\/(?:\w+:)?situationRecord>/g)) {
    const type = (m[1].match(/type="(?:\w+:)?(\w+)"/) || [])[1], b = m[2], one = k => (b.match(new RegExp(`<(?:\\w+:)?${k}(?:\\s[^>]*)?>([^<]*)<`)) || [])[1], part = (k, s = b) => (s.match(new RegExp(`<(?:\\w+:)?${k}[\\s>][\\s\\S]*?</(?:\\w+:)?${k}>`)) || [])[0];
    let kind = type === "RoadOrCarriagewayOrLaneManagement" ? SHUT[one("roadOrCarriagewayOrLaneManagementType")] : TYPES[type]; if (!kind) continue;
    const from = secs(one("overallStartTime")), to = secs(one("overallEndTime")); if (!from || from > now || (to && to <= now) || (!to && now - from > (OLDEST[kind] || 1e12))) continue;
    // slip roads, the hard shoulder and rules for lorries alone aren't for a car going past
    if (/slipRoad|parallel|connecting/i.test(one("carriageway") || "") || /hardShoulder/.test(one("lane") || "") || /Hors voie de circulation|sur bretelle/i.test(b)) continue;
    const who = part("forVehiclesWithCharacteristicsOf"); if (who && !/>(car|anyVehicle)</.test(who) && type === "RoadOrCarriagewayOrLaneManagement") continue;
    // ("only at night", "only by day": its hours aren't given)
    if (/Uniquement de nuit/i.test(b) && hour >= 6 && hour < 20) continue;
    if (/Uniquement de jour/i.test(b) && (hour < 7 || hour >= 19)) continue;
    const at = s => { const y = s && s.match(/latitude>([-\d.]+)</), x = s && s.match(/longitude>([-\d.]+)</); return y && x ? [Math.round(y[1] * 1e5), Math.round(x[1] * 1e5)] : null; };
    const ends = part("tpegLinearLocation"), a = ends && at(part("from", ends)), z = ends && at(part("to", ends)), p = at(b); if (!p) continue;
    const line = a && z && (a[0] !== z[0] || a[1] !== z[1]) ? [...a, ...z] : p, way = one("tpegDirection"), both = way === "bothWays" || !way;
    // a road is only called closed, which sends people another way, when that is certain, fresh and says from where to where
    if (kind === "roadClosed" && (line.length < 4 || one("probabilityOfOccurrence") !== "certain" || (!to && now - Math.max(from, secs(one("situationRecordVersionTime"))) > 14 * DAY))) kind = "mayBeShut";
    const road = (one("roadNumber") || "").replace(/^([A-Z]+)0*(\d+)$/, "$1$2");
    out.push([kind, Math.min(to || 1e12, now + DAY), line, road, both ? 1 : 0, 0, 0, line.length > 2 ? 1 : 0, both ? -1 : WAYS[way] ?? -1]);
  }
  return worst(out);
}

// ---------------- The Netherlands and Luxembourg: their motorways now (DATEX II version 3, with the whole line, drawn the way the traffic goes)

const DUTCH = { roadClosed: "roadClosed", carriagewayClosures: "roadClosed", laneClosures: "laneClosed", narrowLanes: "roadWorks", lanesDeviated: "roadWorks", other: "roadWorks" };
const RECORD = /<(?:\w+:)?situationRecord\s([^>]*)>([\s\S]*?)<\/(?:\w+:)?situationRecord>/g;
export function datex3(xml, now) {
  if (!/<\/(\w+:)?messageContainer>\s*$|<\/(\w+:)?payload(Publication)?>\s*(<\/[\w:]+>\s*)*$/.test(xml)) throw new Error("cut short");
  const out = [];
  for (const sit of xml.split(/<(?:\w+:)?situation\s/)) {
    // traffic moved over to other lanes is given as a closed road too: when the same works also say how to drive past there, it isn't shut
    const past = new Set(), start = b => (b.match(/posList>\s*(\S+\s+\S+)/) || [])[1];
    for (const m of sit.matchAll(RECORD)) if (/type="(?:\w+:)?SpeedManagement"/.test(m[1]) || /ManagementType>(lanesDeviated|laneClosures|useOfSpecified\w+)</.test(m[2])) past.add(start(m[2]));
    for (const m of sit.matchAll(RECORD)) {
      const type = (m[1].match(/type="(?:\w+:)?(\w+)"/) || [])[1], b = m[2], one = k => (b.match(new RegExp(`<(?:\\w+:)?${k}(?:\\s[^>]*)?>([^<]*)<`)) || [])[1];
      let kind = type === "RoadOrCarriagewayOrLaneManagement" ? DUTCH[one("roadOrCarriagewayOrLaneManagementType")] : TYPES[type]; if (!kind) continue;
      // "a queue may form at these works" isn't a queue
      if (kind === "jam" && one("probabilityOfOccurrence") !== "certain") continue;
      const from = secs(one("overallStartTime")), to = secs(one("overallEndTime")); if (!from || from > now || (to && to <= now) || (!to && now - from > (OLDEST[kind] || 1e12))) continue;
      if (one("operatorActionStatus") === "beingTerminated" || one("validityStatus") === "suspended") continue;
      if (kind === "roadClosed" && start(b) && past.has(start(b))) kind = "roadWorks";
      // works with set hours (most are at night): only in them
      const hours = [...b.matchAll(/<(?:\w+:)?validPeriod>([\s\S]*?)<\/(?:\w+:)?validPeriod>/g)].map(p => ["startOfPeriod", "endOfPeriod"].map(k => secs((p[1].match(new RegExp(k + ">([^<]*)<")) || [])[1])));
      if (hours.length && !hours.some(([a, z]) => a <= now && (!z || z > now))) continue;
      if (/carriageway>(entrySlipRoad|exitSlipRoad|slipRoads|parallelCarriageway|connectingCarriageway)</.test(b) || (/>hardShoulder</.test(b) && kind === "laneClosed")) continue;
      if (/vehicleType>/.test(b) && !/vehicleType>(car|anyVehicle)</.test(b)) continue;
      const xy = t => { const v = t.trim().split(/\s+/).map(x => Math.round(x * 1e5)); return v.length % 2 || v.some(Number.isNaN) ? [] : v; };
      const lines = [...b.matchAll(/posList>([^<]*)</g)].map(p => xy(p[1])).filter(l => l.length >= 4), y = one("latitude"), x = one("longitude"), way = one("bearing");
      if (!lines.length) { if (!y || !x) continue; lines.push([Math.round(y * 1e5), Math.round(x * 1e5)]); }
      const until = Math.min(to || 1e12, now + DAY);
      for (const l of lines) if (kind === "roadClosed" || length(l) < 60000) out.push([kind === "roadClosed" && (l.length < 4 || one("probabilityOfOccurrence") !== "certain") ? "mayBeShut" : kind, until, l.length > 2 ? simpler(l) : l, "", 0, 0, 0, 0, l.length > 2 || !way ? -1 : Number(way)]);
    }
  }
  return worst(out);
}

// (not "HorizonMaps" or our web address: both have "nmap" in them, a hacking tool, and Finland's server turns those away)
const read = async (get, url, head = {}) => { let r; try { r = await get(url, { headers: { "user-agent": "HorizonNav/1.0", ...head }, signal: AbortSignal.timeout(25000) }); } catch (e) { throw new Error("no answer"); } if (!r.ok) throw new Error("HTTP " + r.status);
  // (packed or not: asking for it packed by name can leave the unpacking to us)
  const b = new Uint8Array(await r.arrayBuffer());
  return b[0] === 0x1f && b[1] === 0x8b ? await new Response(new Blob([b]).stream().pipeThrough(new DecompressionStream("gzip"))).text() : new TextDecoder().decode(b); };
const FINLAND = "https://tie.digitraffic.fi/api/traffic-message/v1/messages?inactiveHours=0&includeAreaGeometry=false&situationType=";

const json = async (get, url) => JSON.parse(await read(get, url));
const MAIN = "https://services2.arcgis.com/cHGEnmsJ165IBJRM/arcgis/rest/services/WebEoc_", ALL = "/query?where=1%3D1&outFields=*&outSR=4326&geometryPrecision=5&f=geojson";
/** A state's feed whose address is looked up in the US Department of Transportation's list first. */
async function listed(get, name) {
  const url = ((await json(get, "https://data.transportation.gov/resource/69qe-yiui.json?feedname=" + name))[0] || {}).url; if (!url || !/^https:/.test(url.url || "")) throw new Error("not in the list");
  return json(get, url.url);
}
/** All twelve districts (one or two may not answer) and the Highway Patrol. */
async function california(get, now) {
  const out = [], got = await Promise.allSettled([read(get, "https://media.chp.ca.gov/sa_xml/sa.xml").then(x => patrol(x, now)),
    ...Array.from({ length: 12 }, (_, i) => read(get, `https://cwwp2.dot.ca.gov/data/d${i + 1}/lcs/lcsStatusD${String(i + 1).padStart(2, "0")}.csv`).then(t => { const rows = table(t); if (rows.length && !("isCode1097" in rows[0])) throw new Error("not readable"); return caltrans(rows, now); }))]);
  const bad = got.filter(g => g.status === "rejected"); if (bad.length > 3) throw bad[0].reason;
  for (const g of got) if (g.status === "fulfilled") out.push(...g.value);
  return out;
}
// (not its "Illinois_Roadway_Incidents": that one looks like a company's data, not the state's own)
const IDOT = "https://services2.arcgis.com/aIrBD8yn1TDTEXoz/arcgis/rest/services/";
async function driveBC(get) {
  const l = []; for (let i = 0; i < 6; i++) { const p = (await json(get, `https://api.open511.gov.bc.ca/events?status=ACTIVE&format=json&limit=500&offset=${i * 500}`)).events; l.push(...p); if (p.length < 500) break; }
  return l;
}

/** The other countries: how often each is read (every 3 minutes, or [every]; the app drops what is over 20 minutes old), in which minute of those, and how. */
export const ABROAD = {
  fi: { turn: 0, read: async (now, get) => { const l = []; for (const t of ["TRAFFIC_ANNOUNCEMENT", "ROAD_WORK"]) l.push(JSON.parse(await read(get, FINLAND + t, { "Digitraffic-User": "HorizonNav" }))); return finland(l, now); } },
  fr: { turn: 1, read: async (now, get) => france(await read(get, "https://tipi.bison-fute.gouv.fr/bison-fute-ouvert/publicationsDIR/Evenementiel-DIR/grt/RRN/content.xml"), now) },
  nl: { turn: 2, read: async (now, get) => datex3(await read(get, "https://opendata.ndw.nu/actueel_beeld.xml.gz"), now) },
  lu: { turn: 0, read: async (now, get) => datex3(await read(get, "https://cita.lu/info_trafic/datex/situationrecord36"), now) },
  // (mostly roadworks, which change slowly: every nine minutes, spread out so that no one minute has much to do)
  cabc: { turn: 0, every: 9, read: async (now, get) => columbia(await driveBC(get), now) },
  caqc: { turn: 1, every: 9, read: async (now, get) => quebec(await json(get, "https://ws.mapserver.transports.gouv.qc.ca/swtq?service=wfs&version=2.0.0&request=getfeature&typename=ms:chantiers_mtmdet&outfile=Chantiers&srsname=EPSG:4326&outputformat=geojson"), now) },
  nz: { turn: 2, every: 9, read: async (now, get) => newZealand(await json(get, "https://trafficnz.info/service/traffic/rest/4/events/all/10"), now) },
  auwa: { turn: 3, every: 9, read: async (now, get) => westAustralia({ closures: await json(get, MAIN + "RoadClosures/FeatureServer/4" + ALL), incidents: await json(get, MAIN + "RoadIncidents/FeatureServer/1" + ALL), works: await json(get, MAIN + "Roadworks/FeatureServer/2" + ALL) }, now) },
  catr: { turn: 5, every: 9, read: async (now, get) => toronto(await json(get, "https://secure.toronto.ca/opendata/cart/road_restrictions/v3?format=json"), now) },
  // (crashes too, so as often as the first ones)
  usil: { turn: 0, read: async (now, get) => { const at = (name, where) => json(get, `${IDOT}${name}/query?where=${encodeURIComponent(where)}&outFields=*&outSR=4326&geometryPrecision=5&f=geojson`), live = "Status<>'Historic'";
    const [shut, works, points, lines] = await Promise.all([at("ClosureIncidentExtents/FeatureServer/0", "1=1"), at("Road_Construction_Public/FeatureServer/2", "1=1"), at("TravelMidwest_UnplannedEvents/FeatureServer/0", live), at("TravelMidwest_UnplannedEvents/FeatureServer/1", live)]);
    return illinois({ shut, works, points, lines }, now); } },
  usca: { turn: 1, read: async (now, get) => california(get, now) },
  ...Object.fromEntries(STATES.map((s, i) => [s.id, { turn: (i + 4) % 9, every: 9, read: async (now, get) => wzdx(await (s.feed ? listed(get, s.feed) : json(get, s.url)), now) }])),
};
/** Those to read in this minute. */
export const due = minute => Object.entries(ABROAD).filter(([, l]) => minute % (l.every || 3) === l.turn);
