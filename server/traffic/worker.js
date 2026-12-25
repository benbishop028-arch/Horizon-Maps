// The live traffic collector: every minute it reads the buses (twice) and, every third minute, the motorway signs, and puts one small file
// for the app on the app's own storage. The only requests it answers are Street Manager's (works.js). Separate from the key server (../worker.js). See README.md.
import { chargers } from "./chargers.js";
import { europe } from "./europe.js";
import { roads, abroad } from "./roads.js";
import { due } from "./abroad.js";
import { receive } from "./works.js";
import net from "./motorways.json";
import area from "./area.json";
import { Area, fresh, addBuses, addSigns, signs, signTimes, traffic, vehicles } from "./core.js";

const BUSES = "https://data.bus-data.dft.gov.uk/api/v1/datafeed/", ROADS = "https://api.data.nationalhighways.co.uk";
let ready = null;                                  // (kept while the server stays awake)

/** A page as text, with its headers. Never follows a redirect, so a key can't be handed to another site, and an error never has the address in it. */
async function get(url, headers = {}) {
  let r; try { r = await fetch(url, { headers, redirect: "manual", signal: AbortSignal.timeout(20000) }); } catch (e) { throw new Error("no answer"); }
  if (r.status !== 200) throw new Error("HTTP " + r.status);
  return [await r.text(), r.headers];
}
async function buses(env) {
  const [w, s, e, n] = area.box;
  return vehicles((await get(BUSES + "?" + new URLSearchParams({ boundingBox: [w, s, e, n].join(","), api_key: env.BODS_API_KEY })))[0]);
}
async function roadSigns(env) {
  const [w, s, e, n] = area.box, pages = []; let url = ROADS + "/dvms/v1.0/vms?" + new URLSearchParams({ bBox: [s, w, n, e].join(",") });
  for (let i = 0; i < 5 && url; i++) {
    const [body, h] = await get(url, { "Ocp-Apim-Subscription-Key": env.NATIONAL_HIGHWAYS_KEY, "X-Response-MediaType": "application/json" });
    if (body.trim()) pages.push(JSON.parse(body));
    const next = h.get("x-next"); if (!next) break;
    const u = /^https?:|^\//.test(next) ? new URL(next, ROADS) : new URL(url); if (u.origin !== ROADS) break;
    if (!/^https?:|^\//.test(next)) u.searchParams.set("pageCursor", next);
    if (u.href === url) break; url = u.href;
  }
  return signs(pages);
}

const put = (env, name, o, age) => env.FILES.put("traffic/" + name, typeof o === "string" ? o : JSON.stringify(o), { httpMetadata: { contentType: "application/json", cacheControl: "public, max-age=" + age } });
const seconds = () => Math.floor(Date.now() / 1000);

export async function run(env, minute, pause = ms => new Promise(r => setTimeout(r, ms))) {
  const A = ready ??= new Area(area), name = area.name, roads = `${name}-${area.version}.json`;
  let st = null; try { st = await (await env.FILES.get(`traffic/${name}-memory.json`))?.json(); } catch (e) { }
  if (!st || st.version !== area.version) {
    // the first time, or new roads: the roads themselves, which the app keeps
    st = fresh(area.version);
    await put(env, roads, { format: 1, version: area.version, lines: area.lines, motorway: area.motorway, two: area.two, left: area.left, credit: "© OpenStreetMap contributors" }, 604800);
    await put(env, "index.json", { format: 1, areas: [{ name, box: area.box, roads, live: name + ".json" }],
      credits: ["Bus positions: Bus Open Data Service, Department for Transport. Contains public sector information licensed under the Open Government Licence v3.0.",
        "Motorway signs: National Highways. Contains public sector information licensed under the Open Government Licence v3.0.", "© OpenStreetMap contributors"] }, 3600);
  }
  const wrong = {};
  for (const half of [0, 1]) {
    if (half) await pause(30000);
    try { const b = await buses(env); addBuses(A, st, b, seconds()); st.busesAt = seconds(); st.count = new Set(st.legs.map(l => l[1])).size;   /* (the ones that gave a speed in the last 15 minutes, not those parked) */ } catch (e) { wrong.buses = e.message; }
    if (!half && minute % 3 === 0) try { const g = await roadSigns(env); addSigns(A, st, g, seconds()); st.boards = g.filter(x => signTimes(x[3], x[0]).length).length; st.signsAt = seconds(); } catch (e) { wrong.signs = e.message; }
    // "at" is when something was last really heard, so the app can tell old traffic from new
    const now = seconds(), at = Math.max(st.busesAt || 0, st.signsAt || 0);
    if (at) await put(env, name + ".json", { format: 1, version: area.version, at, buses: st.busesAt || 0, signs: st.signsAt || 0, vehicles: st.count || 0, boards: st.boards || 0, ...traffic(A, st, now) }, 30);
    if (half && at > now - 300 && minute % 15 === 0) { const d = new Date(now * 1000).toISOString(); await put(env, `history/${name}/${d.slice(0, 10)}/${d.slice(11, 16).replace(":", "")}.json`, { version: area.version, at: now, ...traffic(A, st, now) }, 604800); }
  }
  await put(env, name + "-memory.json", st, 0);
  if (Object.keys(wrong).length) console.log("problem: " + JSON.stringify(wrong));   // (never has a key or an address in it)
  return wrong;
}

export default {
  async scheduled(event, env) {
    const minute = Math.floor(event.scheduledTime / 60000);
    // (side by side, so trouble with one never holds up the other)
    const done = await Promise.allSettled([run(env, minute), minute % 3 === 1 ? chargers(env) : null, europe(env, minute), minute % 3 === 2 ? roads(env, net) : null,
      ...due(minute).map(([id, l]) => abroad(env, id, l))]);
    for (const d of done) if (d.status === "rejected") throw d.reason;
  },
  // (the only thing it answers: Street Manager's messages about roadworks)
  async fetch(req, env) { return receive(req, env); },
};
