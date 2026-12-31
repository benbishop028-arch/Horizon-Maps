// Tests for reports swapped with another app: run with `node --test server/test/` (Node 22 or later).
import { test, beforeEach } from "node:test";
import assert from "node:assert/strict";
import { fakeD1 } from "./d1.mjs";
import * as R from "../reports.js";
import * as P from "../partners.js";

const SECRET = "test-secret";
const A = "11111111-1111-1111-1111-111111111111", B = "22222222-2222-2222-2222-222222222222", C = "33333333-3333-3333-3333-333333333333";
const T0 = 1_800_000_000, LAT = 50.9, LON = -1.4;
let db, env;
beforeEach(async () => {
  R.resetSchemaFlag(); db = fakeD1(); await R.ensureSchema(db);
  env = { DB: db, PUSULA_FEED_URL: "https://pusula.example/reports", PUSULA_FEED_KEY: "their-key" };
});
const box = (now = T0) => R.inBox(db, [LON - 0.2, LAT - 0.2, LON + 0.2, LAT + 0.2], now);
const item = (o = {}) => ({ id: "p1", type: "hazard", lat: LAT, lon: LON, heading: 90, created: T0 - 60, expires: T0 + 3600, still: 0, gone: 0, ...o });
const answer = (body, status = 200) => async () => new Response(typeof body === "string" ? body : JSON.stringify(body), { status });
const read = (list, now = T0) => P.readPartner(env, "pusula", now, answer({ reports: list }));
const mine = (who, input, now = T0) => R.createUserReport(db, SECRET, who, { type: "hazard", lat: LAT, lon: LON, ...input }, now);
const row = () => db.raw.prepare("SELECT * FROM partners").get();

test("off until both secrets are set: nothing is asked for", async () => {
  let asked = 0; const get = async () => { asked++; return new Response("[]"); };
  for (const e of [{ DB: db }, { DB: db, PUSULA_FEED_URL: "https://x" }, { DB: db, PUSULA_FEED_KEY: "k" }, { DB: db, PUSULA_FEED_URL: "http://x", PUSULA_FEED_KEY: "k" }]) await P.readPartners(e, T0, get);
  assert.equal(asked, 0);
});

test("their report is shown as theirs, with an ID the app can vote on, and the key only goes in the header", async () => {
  let seen; await P.readPartner(env, "pusula", T0, async (url, o) => { seen = { url, o }; return new Response(JSON.stringify([item()])); });
  assert.equal(seen.url, env.PUSULA_FEED_URL); assert.equal(seen.o.headers.authorization, "Bearer their-key"); assert.equal(seen.o.redirect, "manual");
  const [r] = await box();
  assert.equal(r.source, "pusula"); assert.match(r.id, /^[0-9a-f]{24}$/); assert.equal(r.heading, 90); assert.equal(typeof r.lat, "number"); assert.equal(typeof r.created, "number");
  // one phone's word, like our own drivers'
  assert.equal(r.confidence, "low");
  const v = await R.voteOn(db, SECRET, A, r.id, { vote: "still_there" }, T0);
  assert.equal(v.status, 200); assert.equal(v.body.report.confidence, "confirmed");
});

test("a missing report goes, a changed one changes, and one unchanged costs no writing and keeps its votes", async () => {
  await read([item(), item({ id: "p2", lat: LAT + 0.05 })]);
  const id = (await box()).find(r => r.lat === LAT).id;
  await R.voteOn(db, SECRET, A, id, { vote: "still_there" }, T0);
  assert.deepEqual(await read([item(), item({ id: "p2", lat: LAT + 0.05 })], T0 + 60), { kept: 2, written: 0, removed: 0 });
  assert.deepEqual(await read([item({ expires: T0 + 5000 })], T0 + 120), { kept: 1, written: 1, removed: 1 });
  const got = await box(T0 + 120);
  assert.equal(got.length, 1); assert.equal(got[0].votes.still, 1); assert.equal(got[0].expires, T0 + 5000); assert.equal(got[0].confidence, "confirmed");
  await read([], T0 + 180);
  assert.equal((await box(T0 + 180)).length, 0);
});

test("one our drivers voted away stays away, even when their list still has it, or changes it", async () => {
  await read([item()]);
  const id = (await box())[0].id;
  await R.voteOn(db, SECRET, A, id, { vote: "gone" }, T0); await R.voteOn(db, SECRET, B, id, { vote: "gone" }, T0);
  assert.equal((await box()).length, 0);
  await read([item()], T0 + 60); await read([item({ expires: T0 + 4000 })], T0 + 120);
  assert.equal((await box(T0 + 120)).length, 0);
});

test("only usable items are taken, and never for longer than our own last", async () => {
  await read([null, 5, item({ id: "a", type: "ufo" }), item({ id: "a2", type: "constructor" }), item({ id: "b", lat: null }), item({ id: "c", lat: 0, lon: 0 }), item({ id: "" }), item({ id: "x y'" }),
    item({ id: "d", created: T0 + 9999 }), item({ id: "e", expires: T0 - 1 }), item({ id: "f", created: undefined }), item({ id: "ok", expires: T0 + 9e6, heading: -10, name: "someone" })]);
  const got = await box();
  assert.equal(got.length, 1); assert.equal(got[0].heading, 350); assert.equal(got[0].expires, T0 - 60 + R.TYPES.hazard.max);
  assert.ok(!JSON.stringify(db.raw.prepare("SELECT * FROM reports").all()).includes("someone"));
});

test("Pusula's names for the kinds of report are turned into ours, and a low ramp is left out", async () => {
  const theirs = ["crash", "hazard", "police", "construction", "closure", "lane_closure", "stalled_vehicle", "low_ramp", "speed_camera"];
  await read(theirs.map((type, i) => item({ id: type, type, lat: LAT + i * 0.01 })));
  const got = (await box()).sort((a, b) => a.lat - b.lat).map(r => r.type);
  assert.deepEqual(got, ["accident", "hazard", "police", "construction", "road_closure", "hazard", "broken_down", "mobile_camera"]);
});

test("times in milliseconds or written out, and a plain list, are understood", async () => {
  await P.readPartner(env, "pusula", T0, answer([item({ created: (T0 - 60) * 1000, expires: new Date((T0 + 600) * 1000).toISOString() })]));
  const [r] = await box();
  assert.equal(r.created, T0 - 60); assert.equal(r.expires, T0 + 600);
});

test("a fault on their side changes nothing here, and is noted", async () => {
  await read([item()]);
  for (const [get, why] of [[answer("x", 500), "HTTP 500"], [answer("<html>"), "not JSON"], [answer({ a: 1 }), "no list of reports"], [async () => { throw new Error("secret detail"); }, "no answer"],
    [answer("x".repeat(P.PARTNER_LIMITS.bytes + 10)), "answer too long"], [answer("", 302), "HTTP 302"]].map(x => x)) {
    await P.readPartner(env, "pusula", T0 + 60, get);
    assert.equal(row().error, why); assert.equal((await box()).length, 1);
  }
  await read([item()], T0 + 120);
  assert.equal(row().error, "");
});

test("the same thing from both apps is one marker, ours, and confirmed; different things stay two", async () => {
  await mine(A, {}); await read([item({ lat: LAT + 0.0005 }), item({ id: "p2", type: "police" }), item({ id: "p3", lat: LAT + 0.01 })]);
  const got = await box();
  assert.equal(got.length, 3);
  const ours = got.filter(r => r.source === "user");
  assert.equal(ours.length, 1); assert.equal(ours[0].confidence, "confirmed");
});

test("our list: only our own drivers' reports, only from those who agreed, and nothing about who", async () => {
  await mine(A, { partners: true }); await mine(B, { lat: LAT + 0.02 }); await mine(C, { lat: LAT + 0.04, partners: "yes" }); await read([item({ lat: LAT + 0.06 })]);
  const out = await P.partnerList(db, T0);
  assert.equal(out.reports.length, 1);
  assert.deepEqual(Object.keys(out.reports[0]).sort(), ["created", "expires", "gone", "heading", "id", "lat", "lon", "still", "type"]);
  assert.equal((await P.partnerList(db, T0 + R.TYPES.hazard.life + 1)).reports.length, 0);
  await R.cleanUp(db, T0 + R.TYPES.hazard.life + 1);
  assert.equal(db.raw.prepare("SELECT COUNT(*) n FROM shareable").get().n, 0);
});

test("our list needs the switch and the right key", async () => {
  const key = "k".repeat(24), req = k => new Request("https://x/partner/reports", { headers: k ? { authorization: "Bearer " + k } : {} });
  assert.equal(await P.partnerFor({ PUSULA_SEND_KEY: key, PARTNER_SEND: "off" }, req(key)), null);
  assert.equal(await P.partnerFor({ PARTNER_SEND: "on" }, req("")), null);
  assert.equal(await P.partnerFor({ PUSULA_SEND_KEY: "short", PARTNER_SEND: "on" }, req("short")), null);
  const on = { PUSULA_SEND_KEY: key, PARTNER_SEND: "on" };
  assert.equal(await P.partnerFor(on, req("j".repeat(24))), null); assert.equal(await P.partnerFor(on, req()), null);
  assert.equal(await P.partnerFor(on, req(key)), "pusula");
});

test("switched off again, their reports go and ours stay", async () => {
  await read([item({ lat: LAT + 0.05 })]); await mine(A, {});
  await P.forgetPartners(env); assert.equal((await box()).length, 2);
  await P.forgetPartners({ DB: db }); const got = await box();
  assert.equal(got.length, 1); assert.equal(got[0].source, "user"); assert.equal(row(), undefined);
});

test("a very long list: taken a part at a time, the newest kept, few statements and quick", async () => {
  const list = Array.from({ length: 2600 }, (_, i) => item({ id: "n" + i, lat: LAT + (i % 50) * 0.003, lon: LON + Math.floor(i / 50) * 0.003, created: T0 - 1 - i }));
  let most = 0; const was = db.batch; db.batch = l => { most = Math.max(most, l.length); return was(l); };
  let t = T0, r; for (let i = 0; i < 4; i++) { r = await read(list, t); assert.ok(r.written <= P.PARTNER_LIMITS.each); t += 60; }
  assert.equal(r.kept, 2000); assert.ok(most <= 5);
  assert.equal(db.raw.prepare("SELECT COUNT(*) n FROM reports").get().n, 2000);
  assert.equal((await read(list, t)).written, 0);
  const s = performance.now(); await box(); assert.ok(performance.now() - s < 200);
});

test("/health says how it's going without giving anything away", async () => {
  await read([item()]);
  const h = await P.partnerHealth(env);
  assert.deepEqual(h, { "Pusula Maps": { receiving: "ok, 1 reports", sending: "off" } });
});

test("other usual names for the fields are understood", async () => {
  await read([{ report_id: "z1", category: "POLICE", latitude: String(LAT), lng: LON, bearing: 45, createdAt: new Date((T0 - 60) * 1000).toISOString(), expires_at: T0 + 600 }]);
  const [r] = await box();
  assert.equal(r.type, "police"); assert.equal(r.lon, LON); assert.equal(r.heading, 45); assert.equal(r.created, T0 - 60); assert.equal(r.expires, T0 + 600);
});

test("when none can be read, /health says why, with nothing from the reports", async () => {
  const bad = { type: "secret-type", id: "a b", lat: 0, lon: 0, created: "soon" };
  for (const [o, why] of [[{ created: null }, "no created"], [{ type: bad.type }, "type not known"], [{ id: bad.id }, "id not usable"], [{ lat: 0, lon: 0 }, "bad position"], [{ created: bad.created }, "created not a time"], [{ created: T0 + 9999 }, "created in the future"]]) {
    await read([item(o)]); assert.equal(row().error, "none of their reports could be read (most: " + why + ")");
  }
  await read([item()]); assert.equal(row().error, "");
  await read([item({ created: T0 - 9e6, expires: T0 - 8e6 })]); assert.equal(row().error, "");
});
