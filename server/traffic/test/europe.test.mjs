// Live chargers in whole countries. Run: node --test server/traffic/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { gunzipSync, gzipSync } from "node:zlib";
import { objects, rows, seconds, known, square, Live, Country, live, places, europe, COUNTRIES, HEADER } from "../europe.js";

const NOW = seconds("2026-12-24T10:00:00Z"), ago = h => new Date((NOW - h * 3600) * 1000).toISOString();
// (in little bits, so everything is cut somewhere)
const stream = (b, n = 7) => { b = typeof b === "string" ? new TextEncoder().encode(b) : b; let i = 0; return new ReadableStream({ pull(c) { if (i >= b.length) return c.close(); c.enqueue(b.subarray(i, i += n)); } }); };
const all = async g => { const l = []; for await (const x of g) l.push(x); return l; };
const store = () => { const f = {}; return { f, FILES: { async head(k) { return f[k] ? { uploaded: f[k].at, customMetadata: f[k].m } : null; }, async get(k) { return f[k] ? { body: stream(new Uint8Array(f[k].v), 50) } : null; }, async put(k, v, o) { f[k] = { v: typeof v === "string" ? v : new Uint8Array(v), at: new Date(NOW * 1000), m: o?.customMetadata }; } } }; };
function read(b) {
  const v = new DataView(b.buffer), out = []; assert.equal(new TextDecoder().decode(b.subarray(0, 4)), "HZC1"); let to = HEADER;
  for (let i = 0; i < v.getUint16(8); i++) { const n = v.getUint32(14 + i * 8), j = JSON.parse(gunzipSync(b.subarray(to, to + n))); assert.equal(j.square, v.getUint32(10 + i * 8)); out.push(j); to += n; }
  assert.equal(to, b.length); return out;
}
const sites = l => l.flatMap(j => j.sites.map(s => [j.networks[s[0]][0], ...s.slice(1)]));

test("goes through a big JSON file one object at a time", async () => {
  const l = [{ a: 'x{"]\\' , b: [{ c: 1 }] }, { d: "é" }];
  assert.deepEqual(await all(objects(stream(JSON.stringify(l)), 1)), l);
  assert.deepEqual(await all(objects(stream(JSON.stringify({ p: { q: 1 }, features: l }, null, 1)), 2)), l);
  await assert.rejects(all(objects(stream('[{"a":1},{"b"'), 1)), /cut short/);
});
test("reads CSV with commas, quotes and new lines inside a value", async () => {
  const l = await all(rows(stream('a,b,c\r\n1,"x, ""y""\nz",3\r\n,é,\r\n4,5,"6"')));
  assert.deepEqual(l.map(f => [f("a"), f("b"), f("c"), f("nope")]), [["1", 'x, "y"\nz', "3", ""], ["", "é", "", ""], ["4", "5", "6", ""]]);
});
test("how a network is written on the map", () => {
  assert.deepEqual(known("Vattenfall InCharge"), ["vattenfall incharge", "vattenfall"]); assert.deepEqual(known("Qwello Benelux BV"), ["qwello"]);
  assert.deepEqual(known("Recharge"), []); assert.deepEqual(known("Turku Energia"), ["turku energia"]);
});
test("an operator that sends everything now and then isn't live, a small quiet one is", () => {
  const w = new Live(NOW); for (let i = 0; i < 600; i++) { w.heard("big", NOW - 3600); w.heard("busy", NOW - i * 60); } for (let i = 0; i < 200; i++) w.heard("middling", NOW - 3 * 3600); for (let i = 0; i < 20; i++) w.heard("small", NOW - 5 * 3600); w.heard("old", NOW - 7 * 3600); w.heard("clock", NOW + 9000);
  assert.deepEqual(["big", "busy", "middling", "small", "old", "clock", "none"].map(x => w.has(x)), [false, true, false, true, false, false, false]);
});
test("the Netherlands", async () => {
  const x = (lat, party, ...e) => ({ party_id: party, publish: true, name: "Straat 1", address: "Straat 1", city: "Stad", operator: { name: "Net " + party }, coordinates: { latitude: String(lat), longitude: "4.9" },
    evses: e.map(([status, h]) => ({ status, last_updated: ago(h), connectors: [{ standard: "IEC_62196_T2", power_type: "AC_3_PHASE", max_electric_power: 11000 }] })) });
  const env = store(), get = async () => stream(new Uint8Array(gzipSync(JSON.stringify([x(52.3, "AAA", ["AVAILABLE", 900], ["CHARGING", 1], ["CHARGING", 30], ["UNKNOWN", 1], ["OUTOFORDER", 1]), x(52.30001, "BBB", ["AVAILABLE", 30]), x(52.9, "AAA", ["AVAILABLE", 1])]))), 100);
  assert.equal(await live(env, COUNTRIES[0], NOW, get), 2);
  const l = read(env.f["chargers/nl.bin"].v); assert.equal(l[0].at, NOW); assert.equal(l[0].square, square(5230000, 490000));
  assert.deepEqual(sites(l), [["Net AAA", 5230000, 490000, 1, 3, 11, "Type 2", "Straat 1", "Straat 1, Stad"], ["Net AAA", 5290000, 490000, 1, 1, 11, "Type 2", "Straat 1", "Straat 1, Stad"]]);
});
test("France: places once a day, then what each says, the newest answer counting", async () => {
  const stat = "nom_operateur,nom_enseigne,id_station_itinerance,nom_station,adresse_station,id_pdc_itinerance,puissance_nominale,prise_type_2,prise_type_combo_ccs,prise_type_chademo,consolidated_longitude,consolidated_latitude\n" +
    'Op,Marque,S1,Gare,"1, rue X",FRAAAE1,22.08,true,false,false,2.35,48.85\nOp,Marque,S1,Gare,"1, rue X",FRAAAE2,150000,false,TRUE,false,2.35,48.85\nOp,Marque,S2,Loin,,FRAAAE3,7,true,false,false,3.0,45.0\n';
  const dyn = "id_pdc_itinerance,etat_pdc,occupation_pdc,horodatage\nFRAAAE1,en_service,occupe,2026-12-24 09:00:00+00:00\nFRAAAE1,en_service,libre,2026-12-24 09:30:00.123000+00:00\nFRAAAE2,hors_service,inconnu,2026-12-20 09:00:00+00:00\nFRAAAE3,en_service,inconnu,2026-12-24 09:00:00+00:00\n";
  const env = store(), get = async u => stream(u.includes("statique") ? stat : dyn), fr = COUNTRIES.find(c => c.id === "fr");
  await assert.rejects(live(env, fr, NOW, get), /no places/);
  assert.equal(await places(env, NOW, [fr], get), "fr"); assert.equal(await places(env, NOW + 3600, [fr], get), null); assert.equal(await places(env, NOW + 80000, [fr], get), "fr");
  await live(env, fr, NOW, get); assert.deepEqual(sites(read(env.f["chargers/fr.bin"].v)), [["Marque", 4885000, 235000, 1, 2, 150, "CCS, Type 2", "Gare", "1, rue X"]]);
});
test("Finland", async () => {
  const loc = JSON.stringify({ pagination: { limit: 1 }, features: [{ geometry: { coordinates: [24.9, 60.2] }, properties: { name: "Asema", operator: { details: { name: "Verkko Oy" } }, address: { street: "Tie 1", city: "Helsinki" },
    evses: [{ id: "FI*AAA*E1", connectors: [{ standard: "IEC_62196_T2_COMBO", powerType: "DC", maxElectricPower: 150000 }] }, { id: "FI*AAA*E2", connectors: [] }] } }] });
  const st = JSON.stringify({ pagination: { limit: 2 }, statuses: [{ evseId: "FI*AAA*E1", status: "AVAILABLE", lastUpdatedAt: ago(1) }, { evseId: "FI*AAA*E2", status: "CHARGING", lastUpdatedAt: ago(2) }] });
  const env = store(), get = async u => stream(u.includes("statuses") ? st : loc), fi = COUNTRIES.find(c => c.id === "fi"); await places(env, NOW, [fi], get); await live(env, fi, NOW, get);
  assert.deepEqual(sites(read(env.f["chargers/fi.bin"].v)), [["Verkko Oy", 6020000, 2490000, 1, 2, 150, "CCS", "Asema", "Tie 1, Helsinki"]]);
});
test("a fault leaves the last file alone and never puts an address in the log", async t => {
  const env = store(); await env.FILES.put("chargers/nl.bin", "old"); const said = []; t.mock.method(console, "log", x => said.push(x));
  assert.deepEqual(await europe(env, 2, NOW, async u => { throw new Error("failed: " + u); }), { nl: "no answer" }); assert.equal(env.f["chargers/nl.bin"].v, "old"); assert.ok(!said.join().includes("http"));
});
