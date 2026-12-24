// The US, Canada, New Zealand and Western Australia. Run: node --test server/traffic/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { along, wzdx, columbia, quebec, newZealand, westAustralia, caltrans, patrol, table, toronto, shutWords, illinois } from "../world.js";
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
  for (const [id, l] of Object.entries(ABROAD)) assert.equal(n[id], 9 / (l.every || 3)); assert.equal(STATES.length, 17);
  for (const l of LANDS) { assert.match(l.id, /^[a-z]{2,8}$/); assert.ok(l.box[0] < l.box[2] && l.box[1] < l.box[3] && l.credit); }
});

test("Georgia's words: hard shoulders and slip roads are left out, lanes are not", () => {
  assert.equal(shutWords("Road work on I-75. Left shoulder closed; right exit ramp 1 of 2 closed."), "aside");
  assert.equal(shutWords("Road work. Northbound: local lanes 1 of 4 closed; right shoulder closed."), "lane");
  assert.equal(shutWords("Road work on SR 9 at SR 20."), ""); assert.equal(shutWords("Closed, Bridge Construction"), "");
});
test("California: only what the crew has set up counts, and not slip roads, rest areas or the hard shoulder", () => {
  const now = 1798153082, head = "travelFlowDirection,beginLongitude,beginLatitude,endLongitude,endLatitude,beginRoute,closureEndEpoch,facility,typeOfClosure,typeOfWork,estimatedDelay,lanesClosed,isCode1097,isCode1098,isCode1022";
  const row = (o = {}) => { const r = { way: "East / West", y: 37.91133, x: -119.25784, y2: 37.86, x2: -119.65, road: "SR-120", to: now + 9e5, on: "Conventional Hwy", type: "Full", work: '"Winter, Closure"', delay: "Not Reported", lanes: "All", set: true, done: false, off: false, ...o }; return [r.way, r.x, r.y, r.x2, r.y2, r.road, r.to, r.on, r.type, r.work, r.delay, r.lanes, r.set, r.done, r.off].join(","); };
  const get = (...o) => caltrans(table([head, ...o.map(row)].join("\r\n")), now);
  assert.equal(table([head, row()].join("\n"))[0].typeOfWork, "Winter, Closure");
  const [x] = get({}); assert.equal(x[0], "roadClosed"); assert.equal(x[3], "SR-120"); assert.equal(x[4], 1); assert.equal(x[7], 1);
  assert.deepEqual(get({ set: false }, { done: true }, { off: true }, { on: "Off Ramp" }, { work: "Rest Area Closure" }, { type: "Lane", lanes: "RShoulder" }, { to: now - 1 }), []);
  assert.equal(get({ y2: 37.91133, x2: -119.25784 })[0][0], "mayBeShut");
  const [l] = get({ type: "Lane", lanes: '"1, RShoulder"', way: "West", delay: "10" }); assert.equal(l[0], "laneClosed"); assert.equal(l[4], 0); assert.equal(l[5], 600);
  assert.ok(l[2][1] > l[2][3]);
  assert.equal(get({ type: "One-Way Traffic", lanes: "1" })[0][0], "roadWorks");
});
test("the Highway Patrol: crashes and hazards, fresh, in the right place", () => {
  const now = Date.parse("2026-12-24T23:05:00Z") / 1000, log = (t, type, at = "38771683:120924501") => `<Log ID = "1"><LogTime>"Dec 24 2026  ${t}"</LogTime><LogType>"${type}"</LogType><Location>"I80 E / Main St"</Location><LATLON>"${at}"</LATLON></Log>`;
  const get = (...l) => patrol(`<State>${l.join("\n")}</State>`, now);
  const [x] = get(log("2:58PM", "1182-Trfc Collision-No Inj")); assert.equal(x[0], "accident"); assert.deepEqual(x[2], [3877168, -12092450]); assert.equal(x[3], "I80");
  assert.deepEqual(get(log("2:58PM", "SILVER-Missing Elderly"), log("2:58PM", "1182-Trfc Collision", "0:0"), log("5:00AM", "1182-Trfc Collision")), []);
  assert.equal(get(log("5:00AM", "CLOSURE of a Road"))[0][0], "mayBeShut"); assert.throws(() => patrol("<html>", now));
});
test("Toronto: only what is there now, and a big street isn't shut for a few metres", () => {
  const now = 1798153500, e = (o = {}) => ({ road: "College St", roadClass: "Major Arterial Road", expired: 0, startTime: "1796212800000", endTime: "1803682800000", workPeriod: "Continuous", description: "Track work", directionsAffected: "BOTH_DIRECTIONS", type: "ROAD_CLOSED", geoPolyline: "[-79.3860,43.6605],[-79.3829,43.6613]", currImpact: "High", ...o });
  const get = o => toronto({ Closure: [e(o)] }, now).map(x => x[0]);
  assert.deepEqual(get(), ["roadClosed"]); assert.deepEqual(get({ currImpact: "None" }), []); assert.deepEqual(get({ startTime: "1799000000000" }), []);
  for (const o of [{ geoPolyline: "[-79.3860,43.6605],[-79.3857,43.6606]" }, { currImpact: "Low" }, { workPeriod: "Weekdays" }, { directionsAffected: "ONE_DIRECTION" }, { description: "Site staging" }]) assert.deepEqual(get(o), ["mayBeShut"]);
  assert.deepEqual(get({ roadClass: "Local Road", currImpact: "Low" }), ["roadClosed"]); assert.deepEqual(get({ type: "CONSTRUCTION" }), ["roadWorks"]);
});
test("Illinois: closed only when its words say so, no slip roads, no old crashes", () => {
  const now = 1798153925, line = { type: "LineString", coordinates: [[-88.10, 41.50], [-88.09, 41.50]] }, f = (text, o = {}) => ({ geometry: line, properties: { ConstructionType: "Road Closed", SuggestionToMotorist: text, StartDate: (now - 9e5) * 1000, EndDate: (now + 9e5) * 1000, ...o } });
  const none = { features: [] }, get = (shut, works = [], points = []) => illinois({ shut: { features: shut }, works: { features: works }, points: { features: points }, lines: none }, now);
  const [x] = get([f("U052: SHERIDAN-IL 23 TO IL 71-EFF 6/15/2026-----CLOSED-NO PERMITS")]); assert.equal(x[0], "roadClosed"); assert.equal(x[3], "US 52"); assert.equal(x[4], 1);
  assert.equal(get([f("S120: WOODSTOCK-WB ONLY-MADISON ST-----ROAD CLOSED")])[0][4], 0);
  assert.equal(get([f("I290: CHICAGO-MP 23 TO MP 24-----EXPECT DELAYS FOR ROADWAY IMPROVEMENT")])[0][0], "roadWorks");
  assert.equal(get([f("I290: CHICAGO-MP 23-----CLOSED")])[0][0], "mayBeShut");
  assert.deepEqual(get([f("U052: RAMP TO INT 80-----CLOSED")], [f("S047: LAKEWOOD-----11-06 MAX WIDTH")]), []);
  const same = f("U052: SHERIDAN-----CLOSED"); assert.equal(get([same], [same]).length, 1); assert.equal(get([], [f("I080: JOLIET-----CLOSED")])[0][0], "roadWorks");
  const crash = o => ({ geometry: { type: "Point", coordinates: [-87.6, 41.8] }, properties: { id: "a", Description: "Crash", Location: "Full closure EB I-90 at 59th St", Status: "Active", StartDate: (now - 600) * 1000, EndDate: null, FullClosure: "True", ...o } });
  const [c] = get([], [], [crash()]); assert.equal(c[0], "accident"); assert.equal(c[3], "I-90"); assert.equal(c[8], 90);
  assert.deepEqual(get([], [], [crash({ Status: "Historic" }), crash({ StartDate: (now - 2e5) * 1000 })]), []);
});
