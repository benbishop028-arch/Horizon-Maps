// Closures, signs and roadworks. Run: node --test server/traffic/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import { execFileSync } from "node:child_process";
import os from "node:os";
import path from "node:path";
import { createSign } from "node:crypto";
import { gunzipSync } from "node:zlib";
import { DatabaseSync } from "node:sqlite";
import { closures, stretch, ahead, boards, fromSigns, file, simpler, joined, length, roads } from "../roads.js";
import { latLon, shape, meaning, receive, Kept } from "../works.js";

const net = JSON.parse(fs.readFileSync(new URL("../motorways.json", import.meta.url)));
const NOW = Date.parse("2026-12-24T12:00:00Z") / 1000, when = h => new Date((NOW + h * 3600) * 1000).toISOString().replace(".000Z", ".00Z");
const place = (pos, lanes, open, both) => ({ locLinearLocation: { gmlLineString: { locGmlLineString: { posList: pos } }, supplementaryPositionalDescription: { carriageway: [{
  lane: lanes.map(([u, s]) => ({ laneUsage: { extendedValueG: u }, laneExtensionG: { impactOnLanes: { impactExtensionG: { lanesStatus: s } } } })), carriagewayExtensionG: { impactOnCarriageway: { numberOfOperationalLanes: open } } }] } },
  locSingleRoadLinearLocation: { linearWithinLinearElement: [{ directionRelativeOnLinearSection: both ? "both" : "aligned", linearElement: { locLinearElementByCode: { roadName: "M9" } } }] } });
const rec = (status, from, to, type, places, source = "roadworks") => ({ sitRoadOrCarriagewayOrLaneManagement: { validity: { validityStatus: status, validityTimeSpecification: { overallStartTime: when(from), overallEndTime: when(to) } },
  source: { sourceIdentification: source }, roadOrCarriagewayOrLaneManagementType: { value: type }, locationReference: places.length > 1 ? { locLocationGroupByList: { locationContainedInGroup: places } } : places[0] } });
const list = (...r) => [{ D2Payload: { situation: [{ situationRecord: r }] } }];
const A = "51.0 -1.0 51.001 -1.0", B = "51.001 -1.0 51.002 -1.0", kinds = (...r) => closures(list(...r), NOW).map(x => x[0]);

test("closures: only what is on the road now", () => {
  assert.deepEqual(kinds(rec("active", -5, 5, "carriagewayClosures", [place(A, [], 0)])), ["roadClosed"]);
  assert.deepEqual(kinds(rec("active", -5, 5, "other", [place(A, [["cl1", "closed"]], 2)])), ["laneClosed"]);
  assert.deepEqual(kinds(rec("active", -5, 5, "other", [place(A, [["cl1", "narrow"]], 2)])), ["roadWorks"]);
  assert.deepEqual(kinds(rec("active", -5, 5, "other", [place(A, [["lh", "closed"]], 3)])), [], "a hard shoulder");
  assert.deepEqual(kinds(rec("suspended", -5, 5, "carriagewayClosures", [place(A, [], 0)])), []);
  assert.deepEqual(kinds(rec("active", 1, 5, "carriagewayClosures", [place(A, [], 0)])), [], "not begun");
  assert.deepEqual(kinds(rec("active", -5, 5, "other", [place(A, [["cl1", "closed"]], 0)])), ["laneClosed"], "a one-lane slip road with a lane shut isn't called a shut road");
});
test("closures: due but not said to have begun", () => {
  assert.deepEqual(kinds(rec("planned", -4, 6, "carriagewayClosures", [place(A, [], 0)])), ["mayBeShut"]);
  assert.deepEqual(kinds(rec("planned", -900, 900, "carriagewayClosures", [place(A, [], 0)])), [], "due for months: no telling when");
  assert.deepEqual(kinds(rec("planned", -4, 6, "other", [place(A, [["cl1", "closed"]], 2)])), []);
});
test("closures set on signs: a lane that is open is no closure, and they last as long as they are renewed", () => {
  const s = (st, open, end = 0.1) => rec("active", -1, end, "laneClosures", [place(A, [["cl1", st]], open)], "Signs and Signals");
  assert.deepEqual(kinds(s("Open", 4)), []); assert.deepEqual(kinds(s("Closed", 3)), ["laneClosed"]); assert.deepEqual(kinds(s("Closed", 0)), ["roadClosed"]);
  assert.deepEqual(kinds(s("Closed", 3, -0.25)), ["laneClosed"]); assert.deepEqual(kinds(s("Closed", 3, -2)), []);
});
test("closures: stretches in any order become one line, and the same one twice counts once", () => {
  const r = rec("active", -5, 5, "carriagewayClosures", [place(B, [], 0), place(A, [], 0)]), l = closures(list(r, r), NOW);
  assert.equal(l.length, 1); assert.deepEqual(l[0][2], [5100000, -100000, 5100200, -100000]); assert.equal(l[0][3], "M9"); assert.equal(l[0][4], 0);
  assert.equal(closures(list(rec("active", -5, 5, "carriagewayClosures", [place(A, [], 0, true)])), NOW)[0][4], 1);
});
test("lines", () => {
  assert.deepEqual(simpler([0, 0, 1, 100, 0, 200]), [0, 0, 0, 200]); assert.equal(simpler([0, 0, 50, 100, 0, 200]).length, 6);
  assert.equal(joined([[0, 0, 0, 100], [0, 900, 0, 1000]]).length, 2); assert.ok(Math.abs(length([5100000, 0, 5200000, 0]) - 111000) < 500);
});

test("signs: which stretch, and what about it", () => {
  assert.deepEqual(stretch("M3 CLOSED / J12 TO J11"), ["M3", "12", "11", "roadClosed", 0]);
  assert.deepEqual(stretch("M3 J12-J11 / CLOSED"), ["M3", "12", "11", "roadClosed", 0]);
  assert.deepEqual(stretch("M3 J13-J12 / 30MIN DELAY"), ["M3", "13", "12", "jam", 30]);
  assert.deepEqual(stretch("M1 J12-J11 / FLITWICK / 25 MINS DELAY"), ["M1", "12", "11", "jam", 25]);
  assert.deepEqual(stretch("M25 J21A-J21 / CONGESTION"), ["M25", "21A", "21", "jam", 0]);
  for (const s of ["M56 J5 - J7 / MAJOR WORKS / FROM 8 JAN / EXPECT DELAY", "J7-J5 MAJOR WORKS / 8 JAN - 27 FEB / EXPECT DELAYS", "M3 J4-J3 / CLOSED / 9PM - 6AM", "M3 J4-J3 / CLOSED / TONIGHT", "M69 J1 / CLOSED", "J5 3 MINS / J7 7 MINS",
    "M3 CLOSED J12-J11 / M3 DELAYS J13-J12", "M2 J5-J7 / TECH REPAIRS / IN PROGRESS", "A249 CLOSED / AFTER A2", "COVENTRY ARENA / SUN 27 DECEMBER / EXPECT DELAYS"]) assert.equal(stretch(s), null, s);
});
test("signs: what is just ahead", () => {
  const e = { "QUEUE / AHEAD": "jam", "CONGESTION / CAUTION": "jam", "COLLISION / SLOW DOWN": "accident", "REPORT OF / BLOCKED LANE": "laneClosed", "DEBRIS IN / ROAD - SLOW": "danger", "INCIDENT /": "danger",
    "QUEUE / AFTER JCT": null, "FOG / SLOW DOWN": null, "M1 DELAYS / FLITWICK": null, "DON'T DRINK / AND DRIVE": null, "J5 3 MINS": null, "A9 / STRONG WINDS": null };
  for (const s in e) assert.equal(ahead(s), e[s], s);
});
const unit = (id, h, ...lines) => ({ vmsControllerReference: { idG: id }, vmsStatus: [{ vmsStatus: { vmsMessage: [{ vmsMessage: { timeLastSet: when(h), displayAreaSettings: [{ displayAreaSettings: { vmsTextDisplay: { textLine: lines.map((t, i) => ({ textLine: { textLine: t }, lineIndex: i })) } } }] } }] } }] });
const at = (...u) => fromSigns(boards([{ vmsControllerStatus: u }]), net, NOW);
test("signs: a shut motorway is drawn from junction to junction, once two signs say so", () => {
  const l = at(unit("a", -5, "M3 CLOSED", "J12 TO J11"), unit("b", -1, "M3 J12-J11", "CLOSED")); assert.equal(l.length, 1);
  assert.equal(l[0][0], "roadClosed"); assert.ok(length(l[0][2]) > 4000 && length(l[0][2]) < 6000); assert.ok(l[0][2].at(-2) > l[0][2][0], "northwards");
  assert.equal(at(unit("a", -5, "M3 J12-J11", "CLOSED")).length, 0); assert.equal(at(unit("a", -5, "M3 J12-J11", "CLOSED"), unit("a", -5, "M3 J12-J11", "CLOSED")).length, 0, "the same sign twice");
  assert.equal(at(unit("a", -500, "M3 J12-J11", "CLOSED"), unit("b", -400, "M3 J12-J11", "CLOSED")).length, 0, "stuck");
  const back = at(unit("a", -1, "M3 J9-J12", "CLOSED"), unit("b", -1, "M3 J9-J12", "CLOSED")); assert.ok(back[0][2].at(-2) < back[0][2][0], "southwards, past two junctions");
  assert.deepEqual(at(unit("a", -4, "M3 J13-J12", "30MIN DELAY")).map(x => [x[0], x[5]]), [["jam", 1800]]);
});
test("signs: a row of them about one thing is one warning, by the last", () => {
  const start = Object.keys(net.signs), first = id => net.lines[net.signs[id]], row = ["signs/M6-M6116B", "signs/M6-M6118B", "signs/M6-M6125B", "signs/M6-M6133B", "signs/M6-M6142B"].filter(i => start.includes(i)); assert.ok(row.length > 3);
  const l = at(...row.map(i => unit(i, -0.2, "REPORT OF", "BLOCKED LANE"))); assert.equal(l.length, 1); assert.ok(row.some(i => first(i)[0] === l[0][2][0]));
  assert.equal(at(unit(row[0], -30, "QUEUE", "AHEAD")).length, 0); assert.equal(at(unit("signs/none", 0, "QUEUE", "AHEAD")).length, 0);
});

const open = b => { const v = new DataView(b.buffer), out = []; let to = 16384; for (let i = 0; i < v.getUint16(8); i++) { const n = v.getUint32(14 + i * 8); out.push([v.getUint32(10 + i * 8), JSON.parse(gunzipSync(b.subarray(to, to + n)))]); to += n; } assert.equal(to, b.length); return out; };
test("the file: a long closure is in every square it passes", async () => {
  const l = open(await file([["roadClosed", NOW + 9, [5100000, -100000, 5100000, -10000], "M9", 0, 0], ["jam", NOW - 1, [5100000, -100000], "", 0, 0], ["roadWorks", NOW + 9, [5300000, 1000], "", 0, 0]], NOW));
  assert.equal(l.length, 5); assert.deepEqual(l.map(x => x[0]), l.map(x => x[1].square)); assert.equal(new Set(l.slice(0, 4).map(x => x[1].incidents[0][0])).size, 1);
  assert.deepEqual(l[4][1].incidents[0].slice(1), ["roadWorks", "", 0, 0, [5300000, 1000], 0, 0, -1]);
});

test("the National Grid", () => { const [a, b] = latLon(651409.903, 313177.270); assert.ok(Math.abs(a - 52.65798) < 4e-5 && Math.abs(b - 1.71605) < 4e-5); });
test("where works are", () => {
  assert.equal(shape("POINT(442000 112000)").length, 2); assert.equal(shape("LINESTRING(442000 112000,442100 112000)").length, 4); assert.equal(shape("POLYGON((442000 112000,442100 112000,442100 112100,442000 112000))").length, 2);
  for (const s of [null, "", "POINT()", "POINT(a b)", "POINT(-5 9e9)"]) assert.equal(shape(s), null);
});
const permit = (type, o, h = 0) => ({ object_type: "PERMIT", event_type: type, event_time: when(h), object_data: { permit_reference_number: "X-1", works_location_coordinates: "POINT(442000 112000)", traffic_management_type_ref: "two_way_signals", work_status_ref: "in_progress",
  works_location_type: "Carriageway", proposed_end_date: when(48), ...o } });
test("roadworks: which count", () => {
  const k = (...a) => meaning(permit(...a))?.work?.[0];
  assert.equal(k("WORK_START", {}), "roadWorks"); assert.equal(k("WORK_START", { traffic_management_type_ref: "road_closure" }), "mayBeShut"); assert.equal(k("WORK_START", { traffic_management_type_ref: "lane_closure" }), "laneClosed");
  assert.equal(meaning(permit("WORK_START", { traffic_management_type_ref: "no_carriageway_incursion" })), null);
  assert.equal(k("PERMIT_GRANTED", { work_status_ref: "planned" }), undefined); assert.equal(meaning(permit("WORK_STOP", { work_status_ref: "completed" })).work, null);
  assert.equal(meaning(permit("CURRENT_TRAFFIC_MANAGEMENT_UPDATED", { current_traffic_management_type_ref: "no_carriageway_incursion" })).work, null, "the lights have gone");
  assert.deepEqual(["2", "4"].map(c => meaning(permit("WORK_START", { road_category: c })).work.at(-1)), [0, 1], "a small side street");
  assert.equal(meaning({ object_type: "ACTIVITY" }), null); assert.equal(meaning(null), null);
});
const sql = () => { const d = new DatabaseSync(":memory:"); return { exec(q, ...a) { const r = d.prepare(q).all(...a); return { toArray: () => r }; } }; };
test("roadworks: kept until they end, even when the messages come out of order", () => {
  const k = new Kept(sql()), start = meaning(permit("WORK_START", {}, 0)), stop = meaning(permit("WORK_STOP", { work_status_ref: "completed" }, 1));
  k.take(start); assert.equal(k.list(NOW).length, 1); k.take(start); assert.equal(k.list(NOW).length, 1); k.take(stop); assert.equal(k.list(NOW).length, 0); k.take(start); assert.equal(k.list(NOW).length, 0, "late");
  k.take({ ...start, ref: "X-2" }); assert.equal(k.list(NOW).length, 1); assert.equal(k.list(NOW + 9 * 86400).length, 0, "nobody said it ended");
});

test("messages: only Street Manager's own are believed", async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "crt")), [key, crt] = ["k.pem", "c.pem"].map(f => path.join(dir, f));
  execFileSync("openssl", ["req", "-x509", "-newkey", "rsa:2048", "-nodes", "-keyout", key, "-out", crt, "-days", "1", "-subj", "/CN=test only"], { stdio: "ignore" });
  const pem = fs.readFileSync(crt, "utf8"), pk = fs.readFileSync(key); fs.rmSync(dir, { recursive: true });
  const base = { MessageId: "1", Timestamp: when(0), TopicArn: "arn:aws:sns:eu-west-2:287813576808:prod-permit-topic", SigningCertURL: "https://sns.eu-west-2.amazonaws.com/SimpleNotificationService-0a1b.pem" };
  const sign = (o, v = "1") => { const m = { ...base, ...o, SignatureVersion: v }, f = (m.Type === "Notification" ? ["Message", "MessageId", "Subject", "Timestamp", "TopicArn", "Type"] : ["Message", "MessageId", "SubscribeURL", "Timestamp", "Token", "TopicArn", "Type"]).filter(k => m[k]);
    const s = createSign(v === "1" ? "RSA-SHA1" : "RSA-SHA256"); s.update(f.map(k => k + "\n" + m[k] + "\n").join("")); return { ...m, Signature: s.sign(pk, "base64") }; };
  const took = [], asked = [], env = { WORKS: { idFromName: n => n, get: () => ({ async take(w) { took.push(w); } }) } };
  const get = async u => { asked.push(u); return new Response(/\.pem$/.test(u) ? pem : "ok"); };
  const send = (m, where = "/roadworks", method = "POST") => receive(new Request("https://x.example" + where, { method, body: method === "POST" ? typeof m === "string" ? m : JSON.stringify(m) : undefined }), env, get).then(r => r.status);
  const note = { Type: "Notification", Message: JSON.stringify(permit("WORK_START", {})) };
  assert.equal(await send(sign(note)), 200); assert.equal(await send(sign(note, "2")), 200); assert.equal(took.length, 2); assert.equal(took[0].ref, "X-1");
  assert.equal(await send({ ...sign(note), Message: "{}" }), 403, "changed on the way"); assert.equal(await send(sign({ ...note, TopicArn: base.TopicArn + "x" })), 403);
  assert.equal(await send(sign({ ...note, SigningCertURL: "https://evil.example/SimpleNotificationService-0a1b.pem" })), 403); assert.ok(!asked.some(u => u.includes("evil")));
  assert.equal(await send("hello"), 400); assert.equal(await send("null"), 403); assert.equal(await send("", "/roadworks", "GET"), 404); assert.equal(await send(sign(note), "/"), 404); assert.equal(await send("x".repeat(300001)), 413);
  assert.equal(await send(sign({ Type: "Notification", Message: "not a list" })), 200); assert.equal(took.length, 2);
  const join = u => sign({ Type: "SubscriptionConfirmation", Message: "m", Token: "t", SubscribeURL: u }), yes = "https://sns.eu-west-2.amazonaws.com/?Action=ConfirmSubscription&Token=t";
  assert.equal(await send(join(yes)), 200); assert.ok(asked.includes(yes)); assert.equal(await send(join("https://evil.example/?Action=ConfirmSubscription")), 403); assert.ok(!asked.some(u => u.includes("evil")));
});

test("on the clock: a source that fails keeps its last answer for a while, and never gives away the key", async () => {
  const f = {}, FILES = { async get(k) { return f[k] ? { json: async () => JSON.parse(f[k]) } : null; }, async put(k, v) { f[k] = v; } };
  let down = "", works = [["roadWorks", NOW + 9e5, [5110000, -100000]]]; const env = { FILES, NATIONAL_HIGHWAYS_KEY: "secret", WORKS: { idFromName: n => n, get: () => ({ async list() { return works; } }) } };
  const get = async (u, o) => {
    assert.equal(o.headers["Ocp-Apim-Subscription-Key"], "secret"); assert.ok(!u.includes("secret")); assert.match(u, /^https:\/\/api\.data\.nationalhighways\.co\.uk\//);
    if (down && new RegExp(down).test(u)) return new Response("no", { status: 500 });
    if (u.includes("vms")) return u.includes("page2") ? new Response(JSON.stringify({ vmsControllerStatus: [unit("b", -1, "M3 J12-J11", "CLOSED")] })) : new Response(JSON.stringify({ vmsControllerStatus: [unit("a", -1, "M3 J12-J11", "CLOSED")] }), { headers: { "x-next": u + "&PageCursor=page2" } });
    return new Response(JSON.stringify(list(...u.includes("closureType=planned") ? [rec("active", -5, 5, "other", [place(A, [["cl1", "closed"]], 2)])] : [])));
  };
  const kindsIn = () => [...new Set(open(f["incidents/gb.bin"]).flatMap(x => x[1].incidents.map(i => i[1])))].sort();
  assert.deepEqual(await roads(env, net, NOW, get), {}); assert.deepEqual(kindsIn(), ["laneClosed", "roadClosed", "roadWorks"]);
  down = "vms"; assert.deepEqual(await roads(env, net, NOW + 180, get), { signs: "HTTP 500" }); assert.deepEqual(kindsIn(), ["laneClosed", "roadClosed", "roadWorks"]);
  await roads(env, net, NOW + 1200, get); assert.deepEqual(kindsIn(), ["laneClosed", "roadWorks"]);
  down = "."; const was = f["incidents/gb.bin"]; await roads(env, net, NOW + 9999, get); assert.equal(f["incidents/gb.bin"], was); assert.ok(!Object.values(f).some(v => typeof v === "string" && v.includes("secret")));
});
