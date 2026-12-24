// The weather, for the Google Play version of the app: MET Norway's free forecast for the whole world (CC BY 4.0, paid apps included).
// GET /weather?lat=..&lon=..   Phones ask here and not MET Norway itself, as it asks apps to do: it never sees whose phone it is, and everyone in
// the same 0.1 degree square (about 10 km) shares one answer. Nothing about who asked is kept.
const MET = "https://api.met.no/weatherapi/locationforecast/2.0/complete", KEEP = 1800, HOURS = 36;

/** MET Norway's name for the weather as one of the usual WMO numbers, which the app knows. */
export function wmo(symbol) {
  const s = String(symbol || "").replace(/_(day|night|polartwilight)$/, "");
  if (/thunder/.test(s)) return 95;
  const much = /^heavy/.test(s) ? 2 : /^light/.test(s) ? 0 : 1, showers = /showers/.test(s);
  if (/sleet/.test(s)) return much === 2 ? 67 : 66;
  if (/snow/.test(s)) return showers ? (much === 2 ? 86 : 85) : [71, 73, 75][much];
  if (/rain/.test(s)) return showers ? 80 + much : [61, 63, 65][much];
  return { clearsky: 0, fair: 1, partlycloudy: 2, cloudy: 3, fog: 45 }[s] ?? 3;
}
/** { now: [temperature, number], hours: [[time, temperature, number, chance of rain in % or -1 (only given for some countries)], ...] }, from this hour. */
export function shorter(j, now) {
  const hours = [];
  for (const t of j.properties.timeseries) {
    const at = Date.parse(t.time) / 1000, n = t.data.next_1_hours || t.data.next_6_hours; if (at <= now - 3600 || !n || hours.length >= HOURS) continue;
    const chance = (n.details || {}).probability_of_precipitation;
    hours.push([at, t.data.instant.details.air_temperature, wmo(n.summary.symbol_code), Number.isFinite(chance) ? Math.round(chance) : -1]);
  }
  if (!hours.length) throw new Error("no hours");
  return { format: 1, now: [hours[0][1], hours[0][2]], hours };
}

const had = new Map(), asks = new Map();
/** At most 120 an hour from one address: far more than the app ever asks. Kept in memory only, as a number made from the address. */
function tooMany(req, now) {
  const ip = req.headers.get("cf-connecting-ip"); if (!ip) return false;
  let h = 0; for (let i = 0; i < ip.length; i++) h = (h * 31 + ip.charCodeAt(i)) | 0;
  const hour = Math.floor(now / 3600), k = hour + ":" + h, n = (asks.get(k) || 0) + 1; asks.set(k, n);
  if (asks.size > 5000) for (const x of asks.keys()) if (!x.startsWith(hour + ":")) asks.delete(x);
  return n > 120;
}
export async function weather(req, url, get = fetch, now = Math.floor(Date.now() / 1000)) {
  const say = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json", "cache-control": status === 200 ? "public, max-age=600" : "no-store" } });
  const n = k => { const v = url.searchParams.get(k); return v && v.trim() ? Number(v) : NaN; }, lat = n("lat"), lon = n("lon");
  if (req.method !== "GET") return say({ error: "GET only" }, 405);
  if (!(Math.abs(lat) <= 90 && Math.abs(lon) <= 180)) return say({ error: "where?" }, 400);
  if (tooMany(req, now)) return say({ error: "too many" }, 429);
  const where = `lat=${(Math.round(lat * 10) / 10 + 0).toFixed(1)}&lon=${(Math.round(lon * 10) / 10 + 0).toFixed(1)}`, old = had.get(where);
  if (old && now - old.at < KEEP) return say(shorter(old.j, now));
  let r; try { r = await get(MET + "?" + where, { headers: { "user-agent": "HorizonMaps/1.0 hrznmaps.com" }, cf: { cacheEverything: true, cacheTtlByStatus: { "200-299": KEEP, "400-599": 0 } } }); } catch (e) { r = null; }
  if (!r || !r.ok) { if (old && now - old.at < 6 * 3600) try { return say(shorter(old.j, now)); } catch (e) { } return say({ error: "no weather right now" }, 502); }
  const j = await r.json(), out = shorter(j, now);
  // (only what is needed, and only the busiest few hundred squares: the server has little memory)
  had.delete(where); had.set(where, { at: now, j: { properties: { timeseries: j.properties.timeseries.slice(0, HOURS + 8) } } }); if (had.size > 300) had.delete(had.keys().next().value);
  return say(out);
}
