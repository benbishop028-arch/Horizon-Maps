// Other countries' road events. Run: node --test server/traffic/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { gunzipSync, gzipSync } from "node:zlib";
import { finland, finnish, france, datex3, ABROAD } from "../abroad.js";
import { abroad, LANDS } from "../roads.js";

const NOW = Date.parse("2026-12-24T14:00:00Z") / 1000, when = h => new Date((NOW + h * 3600) * 1000).toISOString();
const fi = (type, a, geometry = { type: "LineString", coordinates: [[25, 60], [25, 60.01]] }) => [{ features: [{ geometry, properties: { situationType: type, trafficAnnouncementType: a.t || null, announcements: [{ locationDetails: { roadAddressLocation: { primaryPoint: { roadAddress: { road: 4 } } } }, ...a } ] } }] }];
const phase = (from, to, ...types) => ({ timeAndDuration: { startTime: when(from), endTime: when(to) }, restrictions: types.map(type => ({ type, restriction: { name: "" } })) });

test("Finland: roadworks count while a part of them is going on", () => {
  const k = (...p) => finland(fi("ROAD_WORK", { roadWorkPhases: p }), NOW).map(x => x[0]);
  assert.deepEqual(k(phase(-5, 5, "SPEED_LIMIT")), ["roadWorks"]); assert.deepEqual(k(phase(5, 9, "ROAD_CLOSED")), []);
  assert.deepEqual(k(phase(-5, 5, "SPEED_LIMIT"), phase(-5, 5, "SINGLE_LANE_CLOSED")), ["laneClosed"]); assert.deepEqual(k(phase(-5, 5, "ROAD_CLOSED")), ["roadClosed"]);
  const p = phase(-5, 5, "ROAD_CLOSED"); p.restrictions[0].restriction.timeAndDuration = { startTime: when(2), endTime: when(3) }; assert.deepEqual(k(p), ["roadWorks"]);
  assert.equal(finland(fi("ROAD_WORK", { roadWorkPhases: [phase(-5, 5, "ROAD_CLOSED")] }, { type: "Point", coordinates: [25, 60] }), NOW)[0][0], "mayBeShut");
  const l = finland(fi("ROAD_WORK", { roadWorkPhases: [phase(-5, 5)] }), NOW)[0]; assert.deepEqual(l[2], [6000000, 2500000, 6001000, 2500000]); assert.equal(l[3], "4");
});
test("Finland: other messages, by their words", () => {
  assert.equal(finnish(null, ["Tie on suljettu liikenteeltä", "Onnettomuus"]), "roadClosed"); assert.equal(finnish("ACCIDENT_REPORT", ["Liikenne saattaa ruuhkautua"]), "accident"); assert.equal(finnish(null, ["Ajokaistoja suljettu liikenteeltä"]), "laneClosed");
  assert.equal(finnish(null, ["Lauttaliikenne on keskeytetty", "Tie on suljettu liikenteeltä"]), null); assert.equal(finnish("ENDED", ["Onnettomuus"]), null); assert.equal(finnish(null, ["Ajoneuvon suurin sallittu korkeus"]), null);
});

const rec = (type, o = {}) => `<ns2:situationRecord xsi:type="ns2:${type}" id="1" version="2"><ns2:situationRecordVersionTime>${when(o.version ?? -1)}</ns2:situationRecordVersionTime><ns2:probabilityOfOccurrence>${o.sure || "certain"}</ns2:probabilityOfOccurrence>
<ns2:overallStartTime>${when(o.from ?? -2)}</ns2:overallStartTime>${o.to ? `<ns2:overallEndTime>${when(o.to)}</ns2:overallEndTime>` : ""}${o.note ? `<ns2:value lang="fr">${o.note}</ns2:value>` : ""}
${o.point ? `<ns2:tpegPointLocation><ns2:tpegDirection>${o.way || "northBound"}</ns2:tpegDirection><ns2:latitude>48.5</ns2:latitude><ns2:longitude>2.5</ns2:longitude></ns2:tpegPointLocation>`
  : `<ns2:tpegLinearLocation><ns2:tpegDirection>${o.way || "westBound"}</ns2:tpegDirection><ns2:to xsi:type="x"><ns2:latitude>48.1</ns2:latitude><ns2:longitude>2.1</ns2:longitude></ns2:to><ns2:from xsi:type="x"><ns2:latitude>48.2</ns2:latitude><ns2:longitude>2.2</ns2:longitude></ns2:from></ns2:tpegLinearLocation>`}
<ns2:roadNumber>A0013</ns2:roadNumber>${o.side ? `<ns2:carriageway>${o.side}</ns2:carriageway>` : ""}${o.what ? `<ns2:roadOrCarriagewayOrLaneManagementType>${o.what}</ns2:roadOrCarriagewayOrLaneManagementType>` : ""}${o.who ? `<ns2:forVehiclesWithCharacteristicsOf><ns2:vehicleType>${o.who}</ns2:vehicleType></ns2:forVehiclesWithCharacteristicsOf>` : ""}</ns2:situationRecord>`;
const doc = (...r) => `<soap:Envelope><d2LogicalModel><ns2:payloadPublication>${r.join("")}</ns2:payloadPublication></d2LogicalModel></soap:Envelope>\n`;
const fr = (type, o, now = NOW) => france(doc(rec(type, o)), now).map(x => x[0]), lane = "RoadOrCarriagewayOrLaneManagement";

test("France: from one end to the other, the way it is driven", () => {
  assert.deepEqual(france(doc(rec(lane, { what: "roadClosed" })), NOW)[0].slice(2), [[4820000, 220000, 4810000, 210000], "A13", 0, 0, 0, 1, 270]);
  assert.deepEqual(france(doc(rec("Accident", { point: 1, way: "outerRing" })), NOW)[0].slice(2), [[4850000, 250000], "A13", 0, 0, 0, 0, -1]);
  assert.throws(() => france(doc(rec("Accident")).slice(0, -90), NOW), /cut short/); assert.deepEqual(france(doc(), NOW), []);
});
test("France: closed only when certain, fresh and from somewhere to somewhere", () => {
  assert.deepEqual(fr(lane, { what: "roadClosed" }), ["roadClosed"]); assert.deepEqual(fr(lane, { what: "roadClosed", point: 1 }), ["mayBeShut"]); assert.deepEqual(fr(lane, { what: "roadClosed", sure: "probable" }), ["mayBeShut"]);
  assert.deepEqual(fr(lane, { what: "roadClosed", from: -9000, version: -8000 }), ["mayBeShut"]); assert.deepEqual(fr(lane, { what: "roadClosed", side: "exitSlipRoad" }), []); assert.deepEqual(fr(lane, { what: "roadClosed", who: "lorry" }), []);
  assert.deepEqual(fr(lane, { what: "roadClosed", from: 5, to: 9 }), []); assert.deepEqual(fr(lane, { what: "speedRestriction" }), []); assert.deepEqual(fr("ReroutingManagement"), []);
});
test("France: only at night, only by day, and things nobody took off the list", () => {
  const night = NOW + 9 * 3600, n = { what: "roadClosed", note: "Uniquement de nuit", to: 40 }, d = { note: "Uniquement de jour", to: 40 };
  assert.deepEqual([fr(lane, n), fr(lane, n, night)], [[], ["roadClosed"]]); assert.deepEqual([fr("MaintenanceWorks", d), fr("MaintenanceWorks", d, night)], [["roadWorks"], []]);
  assert.deepEqual(fr("Accident", { from: -7 }), []); assert.deepEqual(fr("VehicleObstruction", { from: -3 }), ["breakdown"]);
});
test("a crash and the lane it shuts are one warning", () => assert.deepEqual(france(doc(rec(lane, { what: "laneClosures", point: 1 }), rec("Accident", { point: 1 })), NOW).map(x => x[0]), ["accident"]));

const nlRec = (type, what, o = {}) => `<sit:situationRecord xsi:type="sit:${type}" id="1" version="1"><sit:probabilityOfOccurrence>${o.sure || "certain"}</sit:probabilityOfOccurrence><com:overallStartTime>${when(-2)}</com:overallStartTime>${o.hours ? `<com:validPeriod><com:startOfPeriod>${when(o.hours[0])}</com:startOfPeriod><com:endOfPeriod>${when(o.hours[1])}</com:endOfPeriod></com:validPeriod>` : ""}
<loc:carriageway><loc:carriageway>${o.side || "mainCarriageway"}</loc:carriageway></loc:carriageway>${o.point ? "<loc:bearing>145</loc:bearing><loc:latitude>52.4</loc:latitude><loc:longitude>4.8</loc:longitude>" : `<loc:posList>${o.line || "52.1 5.1 52.2 5.1"}</loc:posList>`}${o.who ? `<com:vehicleType>${o.who}</com:vehicleType>` : ""}
${what ? `<sit:roadOrCarriagewayOrLaneManagementType>${what}</sit:roadOrCarriagewayOrLaneManagementType>` : ""}</sit:situationRecord>`;
const nl = (...r) => datex3(`<mc:messageContainer><mc:payload><sit:situation id="1">${r.join("")}</sit:situation></mc:payload></mc:messageContainer>`, NOW);
test("The Netherlands: a closure that can be driven past isn't one", () => {
  assert.deepEqual(nl(nlRec(lane, "roadClosed"))[0], ["roadClosed", NOW + 86400, [5210000, 510000, 5220000, 510000], "", 0, 0, 0, 0, -1]);
  // (the lanes are moved over, or it is driven slower, on that same stretch; then another stretch)
  assert.deepEqual(nl(nlRec(lane, "carriagewayClosures"), nlRec(lane, "lanesDeviated")).map(x => x[0]), ["roadWorks"]); assert.deepEqual(nl(nlRec(lane, "roadClosed"), nlRec("SpeedManagement")).map(x => x[0]), ["roadWorks"]);
  assert.deepEqual(nl(nlRec(lane, "carriagewayClosures"), nlRec("SpeedManagement", "", { line: "52.0 5.1 52.1 5.1" })).map(x => x[0]), ["roadClosed"]);
  assert.deepEqual(nl(nlRec(lane, "roadClosed", { who: "lorry" }), nlRec(lane, "carriagewayClosures", { side: "exitSlipRoad" }), nlRec(lane, "roadClosed", { hours: [5, 9] }), nlRec("AbnormalTraffic", "", { sure: "probable" })), []);
  assert.deepEqual(nl(nlRec(lane, "roadClosed", { hours: [-1, 2] })).map(x => x[0]), ["roadClosed"]); assert.deepEqual(nl(nlRec("Accident", "", { point: 1 }))[0].slice(2), [[5240000, 480000], "", 0, 0, 0, 0, 145]);
  assert.throws(() => datex3("<mc:messageContainer><mc:payload>", NOW), /cut short/);
});

test("read on the clock: a country that doesn't answer leaves its old file alone", async () => {
  const f = {}, env = { FILES: { async put(k, v) { f[k] = v; } } }; assert.deepEqual(Object.keys(ABROAD).sort(), LANDS.map(l => l.id).filter(i => i !== "gb").sort());
  assert.equal(await abroad(env, "fr", ABROAD.fr, NOW, async () => new Response(doc(rec("Accident", { point: 1 })))), undefined);
  const b = f["incidents/fr.bin"], o = JSON.parse(gunzipSync(b.subarray(16384))); assert.deepEqual(o.incidents[0].slice(1), ["accident", "A13", 0, 0, [4850000, 250000], 0, 0, 0]);
  const was = f["incidents/fr.bin"]; assert.equal(await abroad(env, "fr", ABROAD.fr, NOW, async () => new Response("<html>"), async () => {}), "cut short"); assert.equal(await abroad(env, "fr", ABROAD.fr, NOW, async () => new Response("", { status: 503 }), async () => {}), "HTTP 503"); assert.equal(f["incidents/fr.bin"], was);
  // (a second try when the server slipped, none when it said no)
  let asked = 0, waited = 0; const good = () => new Response(doc(rec("Accident", { point: 1 })));
  assert.equal(await abroad(env, "fr", ABROAD.fr, NOW, async () => asked++ ? good() : new Response("", { status: 525 }), async () => { waited++; }), undefined); assert.deepEqual([asked, waited], [2, 1]);
  asked = 0; assert.equal(await abroad(env, "fr", ABROAD.fr, NOW, async () => { asked++; return new Response("", { status: 403 }); }, async () => {}), "HTTP 403"); assert.equal(asked, 1);
  assert.equal(await abroad(env, "fr", ABROAD.fr, NOW, async () => new Response("", { status: 503 }), async () => {}), "HTTP 503");
  assert.deepEqual(JSON.parse(f["incidents/fr-problem.json"]), { at: NOW, why: "HTTP 503" });
  assert.equal(await abroad(env, "fi", ABROAD.fi, NOW, async (u, o) => { assert.doesNotMatch(JSON.stringify(o.headers), /nmap/i); return Response.json({ features: [] }); }), undefined); assert.ok(f["incidents/fi.bin"]);
  // (still packed when it comes, and not even that)
  delete f["incidents/fi.bin"]; assert.equal(await abroad(env, "fi", ABROAD.fi, NOW, async () => new Response(gzipSync('{"features":[]}'))), undefined); assert.ok(f["incidents/fi.bin"]);
  assert.equal(await abroad(env, "fi", ABROAD.fi, NOW, async () => new Response("<html>")), "not readable (SyntaxError)");
});
