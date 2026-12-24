// Live chargers in whole countries, from their national open data (EU rules, AFIR, make every public network send it in). A country is far too
// big a file for a phone, so it is one file cut into squares of a quarter of a degree, and the app fetches only the squares round it:
//   chargers/<id>.bin: 16 KB of header ("HZC1", when it was made, how many squares, then each square's number and packed length), then the
//   squares one after another, each a small packed (gzip) JSON file of its own.
// To add a country: an entry in COUNTRIES, and nothing in the app.
import { PLUG, PLUGS, BUSY, words, speed } from "./chargers.js";

export const HEADER = 16384, MOST = (HEADER - 10) / 8 | 0;
const BROKEN = new Set(["OUTOFORDER", "INOPERATIVE"]);
const HOUR = 3600;

// ---------------- reading big files a bit at a time (the server has little memory)

/** The objects [depth] brackets deep in a JSON file, one by one. */
export async function* objects(stream, depth) {
  const text = new TextDecoder(); let level = 0, quoted = false, skip = false, from = -1, kept = null;
  for await (const b of stream) {
    const n = b.length; if (from >= 0) from = 0;
    for (let i = 0; i < n; i++) {
      const c = b[i];
      if (quoted) { if (skip) skip = false; else if (c === 92) skip = true; else if (c === 34) quoted = false; continue; }
      if (c === 34) quoted = true;
      else if (c === 123 || c === 91) { if (c === 123 && level === depth) { from = i; kept = null; } level++; }
      else if (c === 125 || c === 93) {
        level--;
        if (c === 125 && level === depth && from >= 0) { yield JSON.parse(text.decode(join(kept, b.subarray(from, i + 1)))); from = -1; kept = null; }
      }
    }
    if (from >= 0) kept = join(kept, b.subarray(from));
  }
  if (level) throw new Error("cut short");
}
function join(a, b) { if (!a) return b.slice(); const o = new Uint8Array(a.length + b.length); o.set(a); o.set(b, a.length); return o; }

/** The rows of a CSV file with a line of names first, one by one, as a function from a name to its value. */
export async function* rows(stream) {
  const text = new TextDecoder(); let kept = null, quoted = false, names = null;
  const row = b => { let s = text.decode(b); if (s.endsWith("\r")) s = s.slice(0, -1); return s; };
  function* one(b) {
    const s = row(b); if (!s) return; const f = cells(s);
    if (!names) { names = new Map(f.map((x, i) => [x.replace(/^\ufeff/, ""), i])); return; }
    yield k => f[names.get(k)] ?? "";
  }
  for await (const b of stream) {
    let from = 0;
    for (let i = 0; i < b.length; i++) {
      const c = b[i]; if (c === 34) quoted = !quoted; else if (c === 10 && !quoted) { yield* one(kept ? join(kept, b.subarray(from, i)) : b.subarray(from, i)); kept = null; from = i + 1; }
    }
    if (from < b.length) kept = join(kept, b.subarray(from));
  }
  if (kept) yield* one(kept);
  if (!names) throw new Error("no rows");
}
function cells(s) {
  if (!s.includes('"')) return s.split(",");
  const out = []; let i = 0;
  while (i <= s.length) {
    if (s[i] === '"') {
      let v = ""; i++;
      for (;;) { const j = s.indexOf('"', i); if (j < 0) { v += s.slice(i); i = s.length; break; } v += s.slice(i, j); if (s[j + 1] === '"') { v += '"'; i = j + 2; } else { i = j + 1; break; } }
      out.push(v); i++;
    } else { let j = s.indexOf(",", i); if (j < 0) j = s.length; out.push(s.slice(i, j)); i = j + 1; }
  }
  return out;
}

async function open(url, headers = {}) {
  // (no key goes with any of these, so a redirect can be followed)
  const r = await fetch(url, { headers: { "User-Agent": "HorizonNav/1.0", ...headers }, signal: AbortSignal.timeout(60000) });
  if (r.status !== 200) throw new Error("HTTP " + r.status);
  return r.body;
}
const unpacked = s => s.pipeThrough(new DecompressionStream("gzip"));
export const packed = async s => new Uint8Array(await new Response(new Blob([s]).stream().pipeThrough(new CompressionStream("gzip"))).arrayBuffer());

// ---------------- what counts

const FREE = 0, TAKEN = 1, FAULTY = 2;
export const seconds = s => { const t = Date.parse(/[Zz]|[+-]\d\d:?\d\d$/.test(s || "") ? s : s + "Z"); return t > 0 ? Math.floor(t / 1000) : 0; };
/** What a charger says, or null when it says nothing useful. */
export const ocpi = s => s === "AVAILABLE" ? FREE : BUSY.has(s) ? TAKEN : BROKEN.has(s) ? FAULTY : null;

/** Which operators are sending live news, from the newest change each has sent: some send a list once a night, and that isn't live. */
export class Live {
  constructor(now) { this.now = now; this.of = new Map(); }
  heard(op, at) { const o = this.of.get(op); if (!o) this.of.set(op, [1, at <= this.now + 300 ? at : 0]); else { o[0]++; if (at > o[1] && at <= this.now + 300) o[1] = at; } }
  /**
   * A big network has a change every few minutes, a small one may be quiet for hours. (Some send everything a few times a day: those only
   * count for the half hour after it, while it is still about right.)
   */
  has(op) { const o = this.of.get(op); return !!o && this.now - o[1] <= (o[0] >= 500 ? 0.5 : o[0] >= 100 ? 2 : 6) * HOUR; }
}
/** A car that has been charging for more than a day is a charger that stopped telling. */
export const stuck = (what, at, now) => what === TAKEN && now - at > 24 * HOUR;

// ---------------- the sites

const BARE = /\b(b\.?v\.?|n\.?v\.?|gmbh|s\.?a\.?s?\.?u?|sarl|oy[j]?|ab|as|ltd|holding|nederland|netherlands|benelux|belgium|france|finland|suomi|deutschland|europe|public)(?=\s|$|[,)])/g;
const PLAIN = new Set(["charging", "charge", "charger", "station", "stations", "parking", "commune", "mairie", "ville", "syndicat", "energie", "energies", "energy", "electric", "electricite", "mobility", "mobilite", "mobilité", "laadpalen", "laadpaal", "laden", "lataus", "borne", "bornes", "recharge", "hotel", "metropole", "communaute", "communauté", "departement", "département", "smart", "green", "power", "solutions", "services", "groupe", "garage", "super", "centre", "societe", "société", "reseau", "réseau", "easy", "city", "auto", "park", "group", "supermarket", "unknown", "ouest"]);
// (a town's own network: the town's name alone would be in every charger there)
const TOWNS = new Set(["kaupunki", "kunta", "energia", "energie", "énergie"]);
/** How a network is likely to be written in a charger's name on the map, in small letters. */
export function known(name) {
  const s = name.toLowerCase().replace(BARE, " ").replace(/[()[\],;®™]/g, " ").replace(/\s+/g, " ").trim(), [one, two] = s.split(" "), out = new Set();
  if (s.length >= 3 && !PLAIN.has(s)) out.add(s);
  if (one.length >= 5 && !PLAIN.has(one) && !TOWNS.has(two)) out.add(one);
  return [...out];
}

export const square = (y, x) => Math.floor((y / 1e5 + 90) * 4) * 1440 + Math.floor((x / 1e5 + 180) * 4);

/** Gathers a country's sites and makes its file. */
export class Country {
  constructor() { this.squares = new Map(); this.count = 0; }
  /** Chargers of one network within about 40 m are one site. */
  add(lat, lon, op, free, all, kw, plugs, name, address) {
    if (!all || !(Math.abs(lat) <= 90 && Math.abs(lon) <= 180) || (lat === 0 && lon === 0)) return;
    const y = Math.round(lat * 1e5), x = Math.round(lon * 1e5), q = square(y, x), k = Math.cos(lat * Math.PI / 180);
    let s = this.squares.get(q); if (!s) this.squares.set(q, s = { near: new Map(), sites: [] });
    const gy = Math.floor(y / 100), gx = Math.floor(x / 100);
    for (let i = -1; i <= 1; i++) for (let j = -1; j <= 1; j++) for (const o of s.near.get((gy + i) * 1e6 + gx + j) || [])
      if (o[0] === op && Math.hypot(o[1] - y, (o[2] - x) * k) <= 36) { o[3] += free; o[4] += all; o[5] = Math.max(o[5], kw); o[6] |= plugs; return; }
    const o = [op, y, x, free, all, kw, plugs, name, address], g = gy * 1e6 + gx;
    s.sites.push(o); s.near.has(g) ? s.near.get(g).push(o) : s.near.set(g, [o]); this.count++;
  }
  async file(now) {
    const ids = [...this.squares.keys()].sort((a, b) => a - b); if (ids.length > MOST) throw new Error("too many squares");
    const parts = []; let size = HEADER;
    for (const q of ids) {
      const l = this.squares.get(q).sites, at = new Map(), nets = [];
      const out = l.map(o => { let i = at.get(o[0]); if (i === undefined) { at.set(o[0], i = nets.length); nets.push([o[0], known(o[0])]); } return [i, o[1], o[2], o[3], o[4], o[5], PLUGS.filter((p, b) => o[6] >> b & 1).join(", "), o[7], o[8]]; });
      const p = await packed(JSON.stringify({ format: 1, square: q, at: now, networks: nets, sites: out })); parts.push(p); size += p.length; this.squares.delete(q);
    }
    const all = new Uint8Array(size), v = new DataView(all.buffer); all.set([72, 90, 67, 49]); v.setUint32(4, now); v.setUint16(8, ids.length);
    let to = HEADER; ids.forEach((q, i) => { v.setUint32(10 + i * 8, q); v.setUint32(14 + i * 8, parts[i].length); all.set(parts[i], to); to += parts[i].length; });
    return all;
  }
}
const bits = l => l.reduce((a, p) => a | 1 << PLUGS.indexOf(p), 0);
const plugsOf = cs => { let kw = 0, b = 0; for (const c of Array.isArray(cs) ? cs : []) { kw = Math.max(kw, speed(c)); if (PLUG[c?.standard]) b |= bits([PLUG[c.standard]]); } return [kw, b]; };
const place = (...l) => words(l.map(v => words(v, 80)).filter(Boolean).join(", "), 120);

// ---------------- the countries
// [places], where there is one, is what hardly changes (where each charger is), read once a day into a list of our own: one line each,
// [latitude, longitude, network, kW, plugs, name, address, [charger ids]]. [now] reads what does.

// (some write the station's own name where the network's belongs)
const brand = f => { const b = f("nom_enseigne"); return b && b !== f("nom_station") ? b : f("nom_operateur") || f("nom_amenageur") || b; };
const line = (lat, lon, op, kw, plugs, name, address, ids) => JSON.stringify([lat, lon, words(op, 40) || "Charger", kw, plugs, words(name, 80), address, ids]) + "\n";

export const COUNTRIES = [
  { id: "nl", box: [3.3, 50.7, 7.3, 53.6], credit: "Netherlands: NDW (DOT-NL), CC0.",
    async live(now, _, get = open) {
      // (everything is in one file, 186 MB unpacked, so it is gone through once and only the figures are kept)
      const l = [], who = new Live(now);
      for await (const x of objects(unpacked(await get("https://opendata.ndw.nu/charging_point_locations_ocpi.json.gz")), 1)) {
        if (x.publish === false || !Array.isArray(x.evses)) continue;
        const op = x.party_id || "?"; let free = 0, all = 0, kw = 0, b = 0;
        for (const e of x.evses) {
          const s = ocpi(e?.status); if (s === null) continue; const at = seconds(e.last_updated); who.heard(op, at); if (stuck(s, at, now)) continue;
          all++; if (s === FREE) free++; const [w, p] = plugsOf(e.connectors); kw = Math.max(kw, w); b |= p;
        }
        if (all) l.push([op, Number(x.coordinates?.latitude), Number(x.coordinates?.longitude), words(x.operator?.name || x.suboperator?.name || x.owner?.name || op, 40), free, all, kw, b, words(String(x.name ?? "").replace(/^[A-Z]{2,}\d{4,} - /, ""), 80), place(x.address, x.city)]);
      }
      const c = new Country(); for (const o of l) if (who.has(o[0])) c.add(...o.slice(1));
      return c;
    } },
  { id: "fr", box: [-5.3, 41.3, 9.7, 51.2], credit: "France: transport.data.gouv.fr, Licence Ouverte 2.0.",
    async places(write, get = open) {
      const yes = s => /^(true|1|oui)$/i.test(s); let last = null;
      const done = () => { if (last) write(line(...last.slice(1))); };
      for await (const f of rows(await get("https://proxy.transport.data.gouv.fr/resource/consolidation-transport-irve-statique"))) {
        const id = f("id_pdc_itinerance"); if (!id) continue;
        const lat = Number(f("consolidated_latitude")), lon = Number(f("consolidated_longitude")); if (!lat && !lon) continue;
        let kw = Number(f("puissance_nominale").replace(",", ".")) || 0; if (kw > 1000) kw /= 1000; kw = kw >= 1 && kw <= 1000 ? Math.round(kw) : 0;
        const b = bits([["prise_type_combo_ccs", "CCS"], ["prise_type_chademo", "CHAdeMO"], ["prise_type_2", "Type 2"]].filter(([k]) => yes(f(k))).map(x => x[1]));
        const k = f("id_station_itinerance") + "|" + lat + "|" + lon;
        if (last?.[0] === k) { last[4] = Math.max(last[4], kw); last[5] |= b; last[8].push(id); continue; }
        done(); last = [k, lat, lon, brand(f), kw, b, f("nom_station"), place(f("adresse_station")), [id]];
      }
      done();
    },
    async live(now, places, get = open) {
      const says = new Map(), who = new Live(now);
      for await (const f of rows(await get("https://proxy.transport.data.gouv.fr/resource/consolidation-nationale-irve-dynamique"))) {
        const id = f("id_pdc_itinerance"), e = f("etat_pdc"), o = f("occupation_pdc"), at = seconds(f("horodatage").replace(" ", "T")); if (!id) continue;
        who.heard(id.slice(0, 5), at);
        const s = e === "hors_service" ? FAULTY : e !== "en_service" ? null : o === "libre" ? FREE : o === "occupe" || o === "reserve" ? TAKEN : null;
        // (some are in it more than once: the newest counts. Kept as one number, to save memory)
        const had = says.get(id); if (had === undefined || at > Math.floor(had / 4)) says.set(id, at * 4 + (s === null || stuck(s, at, now) ? 3 : s));
      }
      return matched(places, id => { const v = says.get(id); return v === undefined || v % 4 === 3 || !who.has(id.slice(0, 5)) ? null : v % 4; });
    } },
  { id: "fi", box: [19.0, 59.4, 31.7, 70.2], credit: "Finland: Fintraffic / digitraffic.fi, CC BY 4.0.",
    async places(write, get = open) {
      for await (const x of objects(await get("https://afir.digitraffic.fi/api/charging-network/v1/locations/all"), 2)) {
        const p = x.properties, g = x.geometry?.coordinates; if (!p || !g || !Array.isArray(p.evses)) continue;
        let kw = 0, b = 0; for (const e of p.evses) { const [w, q] = plugsOf((e.connectors || []).map(c => ({ standard: c.standard, power_type: c.powerType, max_voltage: c.maxVoltage, max_amperage: c.maxAmperage, max_electric_power: c.maxElectricPower }))); kw = Math.max(kw, w); b |= q; }
        write(line(g[1], g[0], p.operator?.details?.name || p.operator?.id, kw, b, p.name, place(p.address?.street, p.address?.city), p.evses.map(e => e.id)));
      }
    },
    async live(now, places, get = open) {
      const says = new Map(), who = new Live(now);
      for await (const e of objects(await get("https://afir.digitraffic.fi/api/charging-network/v1/locations/statuses/all"), 2)) {
        const s = ocpi(e.status); if (s === null || !e.evseId) continue; const at = seconds(e.lastUpdatedAt || e.modifiedAt); who.heard(e.evseId.slice(0, 6), at);
        if (!stuck(s, at, now)) says.set(e.evseId, s);
      }
      return matched(places, id => who.has(id.slice(0, 6)) ? says.get(id) ?? null : null);
    } },
];

/** The daily list of places with what each charger [says] now. */
async function matched(places, says) {
  const c = new Country(), text = new TextDecoder(); let rest = "";
  const one = l => {
    const [lat, lon, op, kw, b, name, address, ids] = JSON.parse(l); let free = 0, all = 0;
    for (const id of ids) { const s = says(id); if (s === null) continue; all++; if (s === FREE) free++; }
    c.add(lat, lon, op, free, all, kw, b, name, address);
  };
  for await (const b of places) { const l = (rest + text.decode(b, { stream: true })).split("\n"); rest = l.pop(); for (const x of l) if (x) one(x); }
  return c;
}

// ---------------- on the clock

const PLACES = id => `chargers/places-${id}.gz`;
const plain = e => /^(HTTP \d+|cut short|no rows|no places|too few|too many squares)$/.test(e.message) ? e.message : "no answer";

/** The day's list of places, if it is time for a new one. One country at a time. */
export async function places(env, now, countries = COUNTRIES, get = open) {
  for (const c of countries) {
    if (!c.places) continue;
    const old = await env.FILES.head(PLACES(c.id)); if (old && now - old.uploaded.getTime() / 1000 < 20 * HOUR) continue;
    // (packed as it is made, so the whole of it is never held)
    const zip = new CompressionStream("gzip"), w = zip.writable.getWriter(), enc = new TextEncoder(), out = new Response(zip.readable).arrayBuffer(); let n = 0, buf = "";
    try { await c.places(l => { n++; buf += l; if (buf.length > 65536) { w.write(enc.encode(buf)); buf = ""; } }, get); await w.write(enc.encode(buf)); await w.close(); }
    catch (e) { w.abort(e).catch(() => {}); await out.catch(() => {}); throw e; }
    const body = await out; if (n < (Number(old?.customMetadata?.n) || 0) * 0.7 || !n) throw new Error("too few");
    await env.FILES.put(PLACES(c.id), body, { customMetadata: { n: String(n) } });
    return c.id;
  }
  return null;
}

export async function live(env, c, now, get = open) {
  let list = null;
  if (c.places) { const o = await env.FILES.get(PLACES(c.id)); if (!o) throw new Error("no places"); list = unpacked(o.body); }
  const l = await c.live(now, list, get); if (!l.count) throw new Error("too few");
  const n = l.count; await env.FILES.put(`chargers/${c.id}.bin`, await l.file(now), { httpMetadata: { contentType: "application/octet-stream", cacheControl: "public, max-age=60" } });
  return n;
}

/** Every minute: the Netherlands, then France and Finland, every five minutes each, and the places once a day. */
export async function europe(env, minute, now = Math.floor(Date.now() / 1000), get = open) {
  const turn = minute % 5, wrong = {};
  const go = async (name, f) => { try { await f(); } catch (e) { wrong[name] = plain(e); } };
  if (turn === 0) await go("places", () => places(env, now, COUNTRIES, get));
  if (minute % 60 === 3) await go("index", () => env.FILES.put("chargers/countries.json", JSON.stringify({ format: 1, countries: COUNTRIES.map(({ id, box, credit }) => ({ id, box, credit })) }), { httpMetadata: { contentType: "application/json", cacheControl: "public, max-age=3600" } }));
  for (const c of COUNTRIES) if (turn === { nl: 2, fr: 3, fi: 4 }[c.id]) await go(c.id, () => live(env, c, now, get));
  if (Object.keys(wrong).length) console.log("charger problem: " + JSON.stringify(wrong));   // (never an address)
  return wrong;
}
