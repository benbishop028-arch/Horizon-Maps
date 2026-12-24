// The US, Canada, New Zealand and Western Australia. Run: node --test server/traffic/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { along, wzdx, columbia, quebec, newZealand, westAustralia } from "../world.js";
import { STATES } from "../states.js";
import { ABROAD, due } from "../abroad.js";
import { LANDS } from "../roads.js";

const NOW = Date.parse("2026-12-24T14:00:00Z") / 1000, when = h => new Date((NOW + h * 3600) * 1000).toISOString();
const line = [[-90, 40], [-90, 40.01], [-90, 40.02]], kinds = l => l.map(x => x[0]);
const us = (o = {}, g = { type: "LineString", coordinates: line }) => ({ type: "Feature", geometry: g, properties: { start_date: when(-5), end_date: when(500), vehicle_impact: "all-lanes-closed", ...o,
  core_details: { event_type: "work-zone", road_names: ["US 51"], direction: "northbound", description: "Bridge is closed", ...o.core } } });
const wz = (...f) => wzdx({ feed_info: { update_date: when(-1) }, features: f }, NOW);

test("US: what counts as closed", () => {
  assert.deepEqual(wz(us())[0], ["roadClosed", NOW + 86400, [4000000, -9000000, 4002000, -9000000], "US 51", 0, 0, 0, 0, -1]);
  const of = t => kinds(wz(us({ core: { description: t } })));
  assert.deepEqual(of("9/14/2026 7:00 AM MT to 1/29/2027 7:00 PM MT"), ["roadClosed"]); assert.deepEqual(of("Closed from 8:00 PM to 5:00 AM"), ["mayBeShut"]); assert.deepEqual(of("Closed, traffic will be shifted"), ["roadWorks"]);
  assert.deepEqual(of("Ramp Full Closure on US 51"), []); assert.deepEqual(kinds(wz(us({ core: { road_names: ["RP IS70E TO MYRTLE AVE"] } }))), []);
  assert.deepEqual(kinds(wz(us({ vehicle_impact: "some-lanes-closed" }), us({ vehicle_impact: "unknown" }))), ["laneClosed", "roadWorks"]);
  assert.deepEqual(wz(us({ start_date: when(3) }), us({ end_date: when(-1) }), us({ event_status: "pending" }), us({ core: { event_type: "detour" } }), us({ lanes: [{ type: "shoulder", status: "closed" }, { type: "general", status: "open" }] })), []);
  // (only the two ends given)
  assert.equal(wz(us({}, { type: "MultiPoint", coordinates: [[-90, 40], [-90, 40.02]] }))[0][7], 1);
  assert.deepEqual(wz(us({}, { type: "MultiPoint", coordinates: [[-90, 40], [-90, 40]] }))[0].slice(0, 3), ["mayBeShut", NOW + 86400, [4000000, -9000000]]);
  assert.throws(() => wzdx({ feed_info: { update_date: when(-80) }, features: [us()] }, NOW), /out of date/); assert.throws(() => wzdx({}, NOW), /no list/);
});
test("US: which way it is for", () => {
  assert.deepEqual(along([1, 1, 5, 1], 180), [5, 1, 1, 1]); assert.deepEqual(along([1, 1, 5, 1], -1), [1, 1, 5, 1]);
  assert.deepEqual(wz(us({ core: { direction: "southbound" } }))[0][2], [4002000, -9000000, 4000000, -9000000]);
  const both = wz(us(), us({ core: { direction: "southbound" } })); assert.equal(both.length, 1); assert.equal(both[0][4], 1);
  assert.equal(wz(us({ core: { description: "Closed for the winter season" } }))[0][4], 1);
});
test("British Columbia", () => {
  const e = (o, r = {}) => ({ status: "ACTIVE", event_type: "CONSTRUCTION", event_subtypes: [], schedule: { intervals: ["2026-12-24T01:00/"] }, geography: { type: "LineString", coordinates: line }, description: "Closed.", ...o, roads: [{ name: "Highway 1", direction: "BOTH", state: "CLOSED", ...r }] });
  const k = (...a) => kinds(columbia([e(...a)], NOW));
  assert.deepEqual(k({}), ["roadClosed"]); assert.deepEqual(k({ schedule: { intervals: ["2026-12-24T22:00/2026-12-25T00:00"] } }), []); assert.deepEqual(k({}, { name: "Big Bar Ferry" }), []);
  assert.deepEqual(k({ description: "Closed. Eastbound traffic will be shifted to south of the median." }), ["roadWorks"]); assert.deepEqual(k({ description: "From 10:00 PM to 6:00 AM. Closed." }), ["mayBeShut"]);
  assert.deepEqual(k({ event_type: "INCIDENT", description: "Vehicle incident at Highway 37" }, { state: "ALL_LANES_OPEN" }), ["accident"]); assert.deepEqual(k({ event_type: "ROAD_CONDITION" }, { state: "ALL_LANES_OPEN" }), []);
});
test("Quebec", () => {
  const k = (entrave, o = {}) => kinds(quebec({ features: [{ geometry: { type: "LineString", coordinates: line }, properties: { debut: "2026/12/01 05:00:00", fin: "2027/02/01 05:00:00", direction: "Sud et nord", entrave, ...o } }] }, NOW));
  assert.deepEqual([k("Route fermée, en tout temps"), k("Route fermée, de 9 h à 15 h"), k("Fermeture de 1 voie sur 3 en tout temps"), k("Circulation en alternance")], [["roadClosed"], ["mayBeShut"], ["laneClosed"], ["roadWorks"]]);
  assert.deepEqual(k("Route fermée, en tout temps", { debut: "2026/12/24 10:00:00" }), []);
});
test("New Zealand", () => {
  const k = o => kinds(newZealand({ response: { roadevent: [{ status: "Active", impact: "Road Closed", eventDescription: "Road Works", eventType: "Area Warning", startDate: when(-5), endDate: null, eventComments: "SH26 is closed.", geometry: "MULTILINESTRING ((175.1 -37.1, 175.1 -37.11, 175.1 -37.12))", journey: { name: "SH26" }, ...o }] } }, NOW));
  assert.deepEqual([k({}), k({ status: "Resolved" }), k({ eventComments: "Closed overnight" }), k({ impact: "Delays", geometry: "POINT (175.1 -37.1)" }), k({ impact: "Caution", eventDescription: "Public Event" })], [["roadClosed"], [], ["mayBeShut"], ["roadWorks"], []]);
  assert.deepEqual([k({ impact: "Caution", eventDescription: "Crash" }), k({ impact: "Caution", eventDescription: "Crash", startDate: when(-50) })], [["accident"], ["danger"]]);
});
test("Western Australia", () => {
  const f = (p, g = { type: "Point", coordinates: [117, -31] }) => ({ features: [{ geometry: g, properties: p }] }), none = { features: [] };
  const w = o => kinds(westAustralia({ closures: none, incidents: none, works: none, ...o }, NOW)), l = { type: "LineString", coordinates: [[117, -31], [117, -31.02]] };
  assert.deepEqual([w({ closures: f({ ClosureTyp: "Road closed" }, l) }), w({ closures: f({ ClosureTyp: "Road open with caution" }, l) }), w({ incidents: f({ IncidentTy: "Crash" }) })], [["roadClosed"], ["danger"], ["accident"]]);
  assert.deepEqual([w({ works: f({ DateStarte: "24/12/2026 21:00:00", EstimatedC: "06/04/2027 04:00:00" }) }), w({ works: f({ DateStarte: "24/12/2026 23:00:00", EstimatedC: "" }) })], [["roadWorks"], []]);
  assert.throws(() => westAustralia({ closures: { error: 1 }, incidents: none, works: none }, NOW), /no list/);
});
test("every country is read once in its turn, and the app takes its name", () => {
  const n = {}; for (let m = 0; m < 9; m++) for (const [id] of due(m)) n[id] = (n[id] || 0) + 1;
  for (const [id, l] of Object.entries(ABROAD)) assert.equal(n[id], 9 / (l.every || 3)); assert.equal(STATES.length, 15);
  for (const l of LANDS) { assert.match(l.id, /^[a-z]{2,8}$/); assert.ok(l.box[0] < l.box[2] && l.box[1] < l.box[3] && l.credit); }
});
