// Run: node --test server/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { wmo, shorter, weather } from "../weather.js";

const NOW = Date.parse("2026-12-24T14:30:00Z") / 1000;
const hour = (i, s, chance, six) => ({ time: new Date((Math.floor(NOW / 3600) + i) * 3600000).toISOString(), data: { instant: { details: { air_temperature: 10 + i } }, [six ? "next_6_hours" : "next_1_hours"]: { summary: { symbol_code: s }, details: chance == null ? {} : { probability_of_precipitation: chance } } } });
const met = () => ({ properties: { timeseries: [hour(-1, "rain"), hour(0, "lightrain"), hour(1, "fair_night", 12.4), hour(2, "cloudy", null, true), { ...hour(3, "fog"), data: { instant: { details: {} } } }] } });

test("the weather's names", () => {
  const e = { clearsky_day: 0, fair_night: 1, partlycloudy_polartwilight: 2, cloudy: 3, fog: 45, lightrain: 61, rain: 63, heavyrain: 65, lightrainshowers_day: 80, rainshowers_day: 81, heavyrainshowers_night: 82, lightsnow: 71, heavysnow: 75, snowshowers_day: 85,
    heavysnowshowers_day: 86, sleet: 66, heavysleet: 67, rainandthunder: 95, lightssnowshowersandthunder_day: 95, something: 3 };
  for (const k in e) assert.equal(wmo(k), e[k], k);
});
test("from this hour on, with the chance of rain only where it is given", () => {
  const o = shorter(met(), NOW); assert.deepEqual(o.now, [10, 61]); assert.deepEqual(o.hours.map(h => h.slice(1)), [[10, 61, -1], [11, 1, 12], [12, 3, -1]]); assert.throws(() => shorter({ properties: { timeseries: [] } }, NOW));
});
test("everyone in a square shares an answer, and MET Norway is never told exactly where", async () => {
  const asked = []; let down = false; const get = async (u, o) => { asked.push(u); assert.match(o.headers["user-agent"], /hrznmaps\.com/); assert.ok(!/ip/i.test(Object.keys(o.headers).join())); if (down) throw new Error("x"); return Response.json(met()); };
  const ask = (q, now = NOW, init) => { const r = new Request("https://x.example/weather?" + q, init); return weather(r, new URL(r.url), get, now); };
  assert.equal((await ask("lat=50.9123&lon=-1.4321")).status, 200); assert.equal((await ask("lat=50.88&lon=-1.38")).status, 200); assert.equal(asked.length, 1); assert.ok(asked[0].endsWith("?lat=50.9&lon=-1.4"));
  await ask("lat=-0.01&lon=0.01"); assert.ok(asked[1].endsWith("lat=0.0&lon=0.0"));
  down = true; assert.equal((await ask("lat=50.9&lon=-1.4", NOW + 1900)).status, 200, "the old one, for a while"); assert.equal((await ask("lat=10&lon=10")).status, 502);
  for (const q of ["", "lat=1", "lat=x&lon=2", "lat=91&lon=2", "lat=&lon="]) assert.equal((await ask(q)).status, 400, q);
  assert.equal((await ask("lat=1&lon=1", NOW, { method: "POST" })).status, 405);
  let last; for (let i = 0; i < 121; i++) last = await ask("lat=50.9&lon=-1.4", NOW, { headers: { "cf-connecting-ip": "192.0.2.1" } }); assert.equal(last.status, 429);
});
