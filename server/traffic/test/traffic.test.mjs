// The live traffic collector with pretend services and storage.
import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import { registerHooks } from "node:module";
registerHooks({ resolve: (s, c, n) => s.endsWith(".json") ? { url: new URL(s, c.parentURL).href, format: "json", importAttributes: { type: "json" }, shortCircuit: true } : n(s, c) });
const area = JSON.parse(fs.readFileSync(new URL("../area.json", import.meta.url)));
const { Area, fresh, addBuses, addSigns, signs, signTimes, traffic, vehicles } = await import("../core.js");
const { run } = await import("../worker.js");
const road = (ref, long) => area.lines.findIndex((l, i) => area.refs[area.ref[i]] === ref && new Area1(l).len > long);
class Area1 { constructor(l) { this.len = Math.hypot((l.at(-1) - l[1]) * area.k, (l.at(-2) - l[0]) * 111320); } }
const along = (l, f) => [l[0] + (l.at(-2) - l[0]) * f, l[1] + (l.at(-1) - l[1]) * f];
const usual = v => new Area({ ...area, usual: area.usual.map(() => v), fast: area.fast.map(() => 0) });
/** Two buses along piece [p] at [mps]. */
const drive = (A, st, p, mps, n = 2, t0 = 1000) => { const L = new Area1(area.lines[p]).len; for (let i = 0; i < n; i++) for (let d = 0; d <= L; d += mps * 15) addBuses(A, st, [["X/" + i, t0 + d / mps, ...along(area.lines[p], d / L)]], t0 + d / mps); return t0 + L / mps; };

test("a road is judged against its own usual speed, and one bus is marked as less sure", () => {
  const A = usual(20), p = road("A33", 200);
  for (const [mps, n, want] of [[9, 2, "1"], [5, 2, "2"], [3, 2, "3"], [3, 1, "6"]]) { const st = fresh("x"), t = drive(A, st, p, mps, n), r = traffic(A, st, t); assert.equal(r.code[p], want, mps + " m/s"); assert.ok(Math.abs(+r.mph.slice(p * 2, p * 2 + 2) - mps * 2.237) < 2); }
  const st = fresh("x"), t = drive(usual(0), st, p, 3); assert.equal(traffic(usual(0), st, t).code[p], "0");
});
test("speeds run out after 15 minutes, and old or impossible positions are left out", () => {
  const A = usual(20), p = road("A33", 200), st = fresh("x"), t = drive(A, st, p, 3); addBuses(A, st, [], t + 1000); assert.equal(traffic(A, st, t + 1000).code[p], "0"); assert.deepEqual(st.bus, {});
  addBuses(A, st, [["X/1", 1000, 50.9, -1.4]], 5000); assert.deepEqual(st.bus, {});
});
test("time at a bus stop doesn't count, time in a queue does", () => {
  const A = usual(20), at = (x, y, m) => [y / 111320, (x + m) / area.k], [x, y] = [area.stops[0], area.stops[1]];
  const go = (x, y) => { const st = fresh("x"); A.at = () => 5; let t = 1000; for (const [m, dt] of [[-60, 0], [0, 10], [0, 60], [60, 10]]) addBuses(A, st, [["X/1", t += dt, ...at(x, y, m)]], t); return st.legs[0][2]; };
  assert.ok(go(x, y) > 10); assert.ok(go(x + 500000, y) < 6);
});
test("signs: words, minutes, and the stretch of motorway they are about", () => {
  assert.deepEqual(signTimes("J5 3 MINS / J7 7 mins", "M27"), [["M27 5", 3], ["M27 7", 7]]); assert.deepEqual(signTimes("TO J14 / 5 MINS", "M3"), [["M3 14", 5]]);
  assert.deepEqual(signTimes("M25 J10-J13 / 15 MINS DELAY", "M3"), []); assert.deepEqual(signTimes("QUEUE / AHEAD", "M3"), []);
  const A = usual(0), st = fresh("x"); addSigns(A, st, [["M27", 50.959414, -1.439253, "J5 3 MINS / J7 20 MINS"]], 1000);   // (between J3 and J4, eastbound)
  const r = traffic(A, st, 1100), c = n => [...r.code].filter(x => x === n).length; assert.ok(c("1") > 5 && c("3") > 5); assert.equal([...traffic(A, st, 9999).code].some(x => x !== "0"), false);
});

const bus = `<Siri><VehicleActivity><RecordedAtTime>${new Date().toISOString()}</RecordedAtTime><OperatorRef>BLUS</OperatorRef><Longitude>-1.4</Longitude><Latitude>50.9</Latitude><VehicleRef>7</VehicleRef></VehicleActivity></Siri>`;
const sign = { D2Payload: { vmsControllerStatus: [{ vmsStatus: [{ vmsStatus: { vmsMessage: [{ t: { textLine: [{ textLine: { textLine: "J5 3 MINS" } }] } }], x: { latitude: 50.959414, longitude: -1.439253, roadName: "M27" } } }] }] } };
function world(answer) {
  const files = new Map(), asked = []; globalThis.fetch = async (u, o) => { asked.push([String(u), o]); return answer(String(u)); };
  return { files, asked, env: { BODS_API_KEY: "BUSKEY", NATIONAL_HIGHWAYS_KEY: "ROADKEY", FILES: { get: async k => files.has(k) ? { json: async () => JSON.parse(files.get(k)) } : null, put: async (k, v) => { files.set(k, v); } } } };
}
test("a minute's run publishes the files, remembers, and puts no key in any of them", async () => {
  const w = world(u => new Response(u.includes("bus-data") ? bus : JSON.stringify(sign)));
  assert.deepEqual(await run(w.env, 0, async () => {}), {}); assert.equal(w.asked.length, 3);
  const live = JSON.parse(w.files.get("traffic/southampton.json")), idx = JSON.parse(w.files.get("traffic/index.json")), roads = JSON.parse(w.files.get("traffic/" + idx.areas[0].roads));
  assert.equal(live.code.length, roads.lines.length); assert.equal(live.mph.length, 2 * roads.lines.length); assert.equal(live.version, roads.version); assert.ok(live.code.includes("1")); assert.equal(live.vehicles, 0, "a bus that has not moved is not a source"); assert.equal(live.boards, 1); assert.equal(roads.two.length, roads.lines.length);
  assert.equal([...w.files.keys()].filter(k => k.includes("history")).length, 1);
  await run(w.env, 1, async () => {}); assert.equal(w.asked.length, 5); assert.ok(JSON.parse(w.files.get("traffic/southampton-memory.json")).bus["BLUS/7"]);
  for (const v of w.files.values()) assert.ok(!/BUSKEY|ROADKEY/.test(v));
});
test("a failing service: nothing new is claimed, and the problem says only what kind it was", async () => {
  const w = world(() => new Response("", { status: 302, headers: { location: "https://elsewhere.test/" } }));
  assert.deepEqual(await run(w.env, 0, async () => {}), { buses: "HTTP 302", signs: "HTTP 302" }); assert.equal(w.files.has("traffic/southampton.json"), false); assert.ok(w.asked.every(a => a[1].redirect === "manual"));
});
test("reads the bus service's answer", () => assert.equal(vehicles(bus)[0][0], "BLUS/7"));
