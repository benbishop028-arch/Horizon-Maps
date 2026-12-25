// Tests for shared road reports: run with `node --test server/test/` (Node 22 or later).
import { test, beforeEach } from "node:test";
import assert from "node:assert/strict";
import { fakeD1 } from "./d1.mjs";
import * as R from "../reports.js";

const SECRET = "test-secret";
const A = "11111111-1111-1111-1111-111111111111", B = "22222222-2222-2222-2222-222222222222", C = "33333333-3333-3333-3333-333333333333";
const T0 = 1_800_000_000;   // a fixed "now" (seconds)
const LON = -1.4, LAT = 50.9;
let db;
beforeEach(async () => { R.resetSchemaFlag(); db = fakeD1(); await R.ensureSchema(db); });

const report = (who, input, now = T0, off) => R.createUserReport(db, SECRET, who, { lat: LAT, lon: LON, ...input }, now, off);
const box = (now = T0) => R.inBox(db, [LON - 0.2, LAT - 0.2, LON + 0.2, LAT + 0.2], now);

test("geohash matches known values", () => {
  assert.equal(R.geohash(57.64911, 10.40744, 11), "u4pruydqqvj");
  assert.equal(R.geohash(LAT, LON, 6).length, 6);
});

test("a new report is stored with every field, low confidence, and found in its box", async () => {
  const r = await report(A, { type: "hazard", heading: 370 });
  assert.equal(r.status, 201);
  const got = await box();
  assert.equal(got.length, 1);
  const x = got[0];
  for (const k of ["id", "type", "lat", "lon", "heading", "created", "confirmed", "expires", "votes", "source", "geohash", "confidence"]) assert.ok(k in x, k);
  assert.equal(x.heading, 10);
  assert.equal(x.source, "user");
  assert.equal(x.confidence, "low");
  assert.equal(x.expires - x.created, R.TYPES.hazard.life);
  assert.deepEqual(x.rb, { kind: 1315, t: "hazard" });
  // nothing about the reporter goes out
  assert.ok(!("who" in x) && !("owner" in x));
});

test("expiry depends on type, and expired reports are not returned and are deleted", async () => {
  await report(A, { type: "broken_down" });
  await report(A, { type: "construction", lat: LAT + 0.01 });
  assert.equal((await box(T0 + R.TYPES.broken_down.life + 1)).length, 1);
  await R.cleanUp(db, T0 + R.TYPES.broken_down.life + 1);
  const left = db.raw.prepare("SELECT type FROM reports").all().map(r => r.type);
  assert.deepEqual(left, ["construction"]);
});

test("bbox search only returns reports inside the box", async () => {
  await report(A, { type: "police" });
  await report(B, { type: "police", lat: LAT + 1, lon: LON + 1 });
  assert.equal((await box()).length, 1);
  assert.equal((await R.inBox(db, [LON + 0.9, LAT + 0.9, LON + 1.1, LAT + 1.1], T0)).length, 1);
  assert.equal((await R.inBox(db, [LON + 5, LAT + 5, LON + 5.2, LAT + 5.2], T0)).length, 0);
});

test("impossible positions and unknown types are refused", async () => {
  assert.equal((await report(A, { type: "hazard", lat: 0, lon: 0 })).status, 400);
  assert.equal((await report(A, { type: "hazard", lat: 95 })).status, 400);
  assert.equal((await report(A, { type: "hazard", lat: "x" })).status, 400);
  assert.equal((await report(A, { type: "hazard", accuracy: 900 })).status, 400);
  assert.equal((await report(A, { type: "ufo" })).status, 400);
});

test("the same install reporting the same type within 100 m is ignored; further away is a new report", async () => {
  await report(A, { type: "police" });
  const again = await report(A, { type: "police", lat: LAT + 0.0005 });  // about 55 m
  assert.equal(again.body.duplicate, true);
  assert.equal((await box()).length, 1);
  await report(A, { type: "police", lat: LAT + 0.003 }, T0 + 120);       // about 330 m
  assert.equal((await box(T0 + 120)).length, 2);
});

test("a second install reporting the same thing confirms the first instead of adding a marker", async () => {
  await report(A, { type: "accident" });
  const r = await report(B, { type: "accident", lon: LON + 0.001 }, T0 + 60);  // about 70 m
  assert.equal(r.body.merged, true);
  const got = await box(T0 + 60);
  assert.equal(got.length, 1);
  assert.equal(got[0].confidence, "confirmed");
  assert.equal(got[0].votes.still, 1);
});

test("per-install limits: a few a minute and a daily cap", async () => {
  const spots = i => ({ type: "hazard", lat: LAT + i * 0.01 });
  let ok = 0;
  for (let i = 0; i < 5; i++) if ((await report(A, spots(i))).status === 201) ok++;
  assert.equal(ok, R.LIMITS.reportsPerMinute);
  // a minute later: more allowed, up to the day's cap
  let total = ok;
  for (let m = 1; m < 30 && total < 40; m++) for (let i = 0; i < 3; i++) if ((await report(A, spots(m * 3 + i + 5), T0 + m * 60)).status === 201) total++;
  assert.equal(total, R.LIMITS.reportsPerDay);
  // another install is unaffected
  assert.equal((await report(B, { type: "hazard", lat: LAT - 0.05 })).status, 201);
});

test("votes: still there extends up to the maximum; gone shortens; enough gone hides it", async () => {
  const id = (await report(A, { type: "police" })).body.report.id;
  let r = await R.voteOn(db, SECRET, B, id, { vote: "still_there" }, T0 + 80 * 60);
  assert.equal(r.status, 200);
  assert.equal(r.body.report.expires, T0 + 80 * 60 + R.TYPES.police.extend);
  assert.equal(r.body.report.confidence, "confirmed");
  // the same install can't vote twice on one report
  r = await R.voteOn(db, SECRET, B, id, { vote: "still_there" }, T0 + 90 * 60);
  assert.equal(r.body.report.votes.still, 1);
  // more still-there votes can't push it past the maximum
  const voters = ["44444444-4444-4444-4444-44444444444", "55555555-5555-5555-5555-55555555555", "66666666-6666-6666-6666-66666666666", "77777777-7777-7777-7777-77777777777"];
  for (let i = 0; i < voters.length; i++) r = await R.voteOn(db, SECRET, voters[i] + i, id, { vote: "still" }, T0 + (100 + i * 40) * 60);
  assert.equal(r.body.report.expires, T0 + R.TYPES.police.max);
  // gone halves the time left
  const before = r.body.report.expires, at = T0 + 225 * 60;
  r = await R.voteOn(db, SECRET, C, id, { vote: "gone" }, at);
  assert.equal(r.body.report.expires, at + Math.floor((before - at) / 2));
});

test("two gone votes on an unconfirmed report hide it; the reporter's own gone removes it at once", async () => {
  const id = (await report(A, { type: "hazard" })).body.report.id;
  await R.voteOn(db, SECRET, B, id, { vote: "no_longer_there" }, T0 + 60);
  assert.equal((await box(T0 + 60)).length, 1);
  const r = await R.voteOn(db, SECRET, C, id, { vote: "gone" }, T0 + 120);
  assert.equal(r.body.removed, true);
  assert.equal((await box(T0 + 120)).length, 0);

  const id2 = (await report(A, { type: "hazard", lat: LAT + 0.02 }, T0 + 200)).body.report.id;
  assert.equal((await R.voteOn(db, SECRET, A, id2, { vote: "gone" }, T0 + 260)).body.removed, true);
});

test("vote limits per install", async () => {
  const ids = [];
  for (let i = 0; i < 3; i++) ids.push((await report(A, { type: "hazard", lat: LAT + i * 0.01 })).body.report.id);
  for (let i = 0; i < 3; i++) ids.push((await report(B, { type: "hazard", lat: LAT - (i + 1) * 0.01 })).body.report.id);
  let codes = [];
  for (let k = 0; k < 12; k++) codes.push((await R.voteOn(db, SECRET, C, ids[k % ids.length], { vote: "still" }, T0 + 1)).status);
  assert.equal(codes.filter(c => c === 429).length, 12 - R.LIMITS.votesPerMinute);
});

test("country rules refuse switched-off types", async () => {
  assert.equal((await report(A, { type: "police" }, T0, ["police"])).status, 403);
  assert.deepEqual(R.readRules({ REPORT_RULES: '{"CH":["police","nope"],"bad":["police"]}' }), { CH: ["police"] });
  assert.deepEqual(R.readRules({ REPORT_RULES: "not json" }), {});
});

test("another source feeds the same store, and a second fetch updates rather than duplicates", async () => {
  R.SOURCES.test = { name: "test feed" };
  try {
    await R.ingest(db, "test", [{ ref: "a1", type: "construction", lat: LAT, lon: LON }], T0);
    await R.ingest(db, "test", [{ ref: "a1", type: "construction", lat: LAT, lon: LON, expires: T0 + 3600 }], T0 + 60);
    const got = await box(T0 + 60);
    assert.equal(got.length, 1);
    assert.equal(got[0].source, "test");
    assert.equal(got[0].confidence, "confirmed");
    await assert.rejects(R.ingest(db, "user", [], T0));
  } finally { delete R.SOURCES.test; }
});

test("who codes change daily and differ per report", async () => {
  assert.notEqual(await R.whoToday(SECRET, A, T0), await R.whoToday(SECRET, A, T0 + 86400));
  assert.notEqual(await R.whoFor(SECRET, A, "x"), await R.whoFor(SECRET, A, "y"));
});

test("a box with a few thousand reports: one lookup, capped answer, and quick", async () => {
  const types = Object.keys(R.TYPES);
  db.raw.exec("BEGIN");
  for (let i = 0; i < 5000; i++) {
    const lat = LAT - 0.15 + Math.random() * 0.3, lon = LON - 0.15 + Math.random() * 0.3;
    await R.store(db, { id: "x" + i, type: types[i % types.length], lat, lon, source: "user", created: T0 }, T0);
  }
  db.raw.exec("COMMIT");
  const t = performance.now();
  const got = await box();
  const ms = performance.now() - t;
  assert.equal(got.length, R.LIMITS.maxPerAnswer);
  assert.ok(ms < 500, "took " + ms + " ms");
});
