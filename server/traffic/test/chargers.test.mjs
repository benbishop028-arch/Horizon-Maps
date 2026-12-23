// Live chargers. Run: node --test server/traffic/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { sites, chargers, NETWORKS } from "../chargers.js";

const loc = (lat, lon, ...st) => ({ publish: true, coordinates: { latitude: String(lat), longitude: String(lon) }, evses: st.map(status => ({ status, connectors: [{ standard: "CHADEMO", power_type: "DC", max_electric_power: 50000 }, { standard: "IEC_62196_T2", power_type: "AC_3_PHASE", max_voltage: 230, max_amperage: 32 }] })),
  name: "Test\n site", address: " High Street ", city: "Town" });
const REST = [50, "CHAdeMO, Type 2", "Test site", "High Street, Town"];
const store = () => { const f = {}; return { f, FILES: { async get(k) { return f[k] ? { json: async () => JSON.parse(f[k]) } : null; }, async put(k, v) { f[k] = v; } } }; };
const answer = (t, by) => t.mock.method(globalThis, "fetch", async u => { const r = by(String(u)); if (r instanceof Error) throw r; return typeof r === "number" ? new Response("", { status: r }) : Response.json(r); });

test("counts free, busy and broken ones, and leaves out those that don't say", () => {
  assert.deepEqual(sites({ data: [loc(51.5, -1.2, "AVAILABLE", "CHARGING", "OUTOFORDER", "UNKNOWN", "REMOVED")] }), [[5150000, -120000, 1, 3, ...REST]]);
  assert.deepEqual(sites([loc(51.5, -1.2, "UNKNOWN"), loc(0, 0, "AVAILABLE"), loc("x", 1, "AVAILABLE"), { ...loc(1, 1, "AVAILABLE"), publish: false }, { evses: null }, null]), []);
});
test("chargers side by side are one site, others aren't", () => {
  assert.deepEqual(sites([loc(51.5, -1.2, "AVAILABLE"), loc(51.5002, -1.2, "CHARGING"), loc(51.501, -1.2, "CHARGING")]), [[5150000, -120000, 1, 2, ...REST], [5150100, -120000, 0, 1, ...REST]]);
});
test("an answer that isn't a list is a fault, not an empty country", () => assert.throws(() => sites({ error: "x" })));

test("a network that stops answering keeps its last answer for ten minutes, then goes, without touching the others", async t => {
  const env = store(), [a, b] = NETWORKS; let down = false;
  answer(t, u => u === a.url ? (down ? 503 : { data: [loc(51, -1, "AVAILABLE")] }) : { data: [loc(52, -2, "CHARGING")] });
  const names = () => JSON.parse(env.f["chargers/live.json"]).networks.map(n => [n.name, n.at]);
  assert.deepEqual(await chargers(env, 1000), {}); assert.deepEqual(names(), [[a.name, 1000], [b.name, 1000]]);
  down = true;
  assert.deepEqual(await chargers(env, 1180), { [a.name]: "HTTP 503" }); assert.deepEqual(names(), [[a.name, 1000], [b.name, 1180]]);
  await chargers(env, 1600); assert.deepEqual(names(), [[b.name, 1600]]);
});
test("a fault never puts an address in the log", async t => {
  answer(t, u => new Error("failed: " + u)); const said = []; t.mock.method(console, "log", x => said.push(x));
  const w = await chargers(store(), 1); assert.deepEqual([...new Set(Object.values(w))], ["no answer"]); assert.ok(!said.join().includes("http"));
});
