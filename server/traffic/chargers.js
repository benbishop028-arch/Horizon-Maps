// Live chargers: how many are free at each charging site, from the networks' own open data (the UK's Public Charge Point Regulations 2023
// make them publish it, free). Every third minute one small file for the whole country goes on the app's own storage. The app fetches all of
// it, so it never tells anyone where it is. To add a network: a line in NETWORKS (a feed that needs a key also needs its secret in the
// deploy workflow).

/** [name] is shown as the credit; [known] is how the network is written in a charger's name on the map, in small letters. */
export const NETWORKS = [
  { name: "MFG EV Power", known: ["mfg", "motor fuel"], url: "https://opendata.motorfuelgroup.net/locations" },
  { name: "Clenergy EV", known: ["clenergy"], url: "https://api.clenergy.online/development/pcpr/locations" },
];
/** An answer older than this (seconds) isn't given to anyone. */
export const OLD = 600;

export const BUSY = new Set(["CHARGING", "BLOCKED", "RESERVED"]), BROKEN = new Set(["OUTOFORDER", "INOPERATIVE"]);

export const PLUG = { IEC_62196_T2_COMBO: "CCS", CHADEMO: "CHAdeMO", IEC_62196_T2: "Type 2", IEC_62196_T1: "Type 1", IEC_62196_T1_COMBO: "CCS", TESLA_S: "Tesla", DOMESTIC_G: "3-pin" };
export const PLUGS = ["CCS", "CHAdeMO", "Type 2", "Type 1", "Tesla", "3-pin"];
export const words = (x, most) => String(x ?? "").replace(/[\u0000-\u001f\s]+/g, " ").trim().slice(0, most);
/** A plug's speed in kW, or 0. */
export function speed(c) {
  const w = Number(c?.max_electric_power) || (Number(c?.max_voltage) || 0) * (Number(c?.max_amperage) || 0) * (c?.power_type === "AC_3_PHASE" ? 3 : 1);
  return w >= 1000 && w <= 1.5e6 ? Math.round(w / 1000) : 0;
}

/** A network's sites as [latitude, longitude, free, total, kW, plugs, name, address] (the position in hundred-thousandths of a degree).
 *  A charger that doesn't say how it is isn't counted, and a site where none do is left out. Chargers within about 40 m are one site. */
export function sites(body) {
  const list = Array.isArray(body) ? body : body?.data; if (!Array.isArray(list)) throw new Error("not a list");
  const out = [], near = new Map();
  for (const l of list) {
    if (l?.publish === false || !Array.isArray(l?.evses)) continue;
    const lat = Number(l.coordinates?.latitude), lon = Number(l.coordinates?.longitude);
    if (!(Math.abs(lat) <= 90 && Math.abs(lon) <= 180) || (lat === 0 && lon === 0)) continue;
    let free = 0, all = 0, kw = 0; const plugs = new Set();
    for (const e of l.evses) {
      const s = e?.status; if (s === "AVAILABLE") free++; else if (!BUSY.has(s) && !BROKEN.has(s)) continue;
      all++;
      for (const c of Array.isArray(e.connectors) ? e.connectors : []) { kw = Math.max(kw, speed(c)); if (PLUG[c?.standard]) plugs.add(PLUG[c.standard]); }
    }
    if (!all) continue;
    const y = Math.round(lat * 1e5), x = Math.round(lon * 1e5), gy = Math.floor(y / 100), gx = Math.floor(x / 100), k = Math.cos(lat * Math.PI / 180);
    let had = null;
    for (let i = -1; i <= 1 && !had; i++) for (let j = -1; j <= 1 && !had; j++)
      had = (near.get((gy + i) + "," + (gx + j)) || []).find(o => Math.hypot(o[0] - y, (o[1] - x) * k) <= 36) || null;   // (36: 40 m)
    if (had) { had[2] += free; had[3] += all; had[4] = Math.max(had[4], kw); for (const p of plugs) had[5].add(p); continue; }
    const o = [y, x, free, all, kw, plugs, words(l.name, 80), words([l.address, l.city].map(v => words(v, 80)).filter(Boolean).join(", "), 120)], g = gy + "," + gx;
    out.push(o); near.has(g) ? near.get(g).push(o) : near.set(g, [o]);
  }
  for (const o of out) o[5] = PLUGS.filter(p => o[5].has(p)).join(", ");
  return out;
}

/** Reads every network and puts the file up. One that doesn't answer keeps its last answer until that is too old. Returns what went wrong. */
export async function chargers(env, now = Math.floor(Date.now() / 1000), networks = NETWORKS) {
  let last = []; try { last = (await (await env.FILES.get("chargers/live.json"))?.json())?.networks || []; } catch (e) { }
  const out = [], wrong = {};
  for (const n of networks) {          // (one at a time: each is a few megabytes, and the server has little memory)
    try {
      const r = await fetch(n.url, { headers: { "User-Agent": "HorizonNav/1.0", Accept: "application/json" }, redirect: "manual", signal: AbortSignal.timeout(20000) });
      if (r.status !== 200) throw new Error("HTTP " + r.status);
      const s = sites(await r.json()); if (!s.length) throw new Error("no sites");
      out.push({ name: n.name, known: n.known, at: now, sites: s });
    } catch (e) {
      wrong[n.name] = /^(HTTP \d+|no sites|not a list)$/.test(e.message) ? e.message : "no answer";
      const old = last.find(x => x.name === n.name); if (old && now - old.at < OLD) out.push(old);
    }
  }
  await env.FILES.put("chargers/live.json", JSON.stringify({ format: 1, networks: out }), { httpMetadata: { contentType: "application/json", cacheControl: "public, max-age=60" } });
  if (Object.keys(wrong).length) console.log("charger problem: " + JSON.stringify(wrong));
  return wrong;
}
