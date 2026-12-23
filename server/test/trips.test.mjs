// Tests for live trip sharing: run with `node --test server/test/*.test.mjs` (Node 22 or later).
import { test, beforeEach } from "node:test";
import assert from "node:assert/strict";
import { fakeD1 } from "./d1.mjs";
import * as T from "../trips.js";
import { TEXT } from "../trip-text.js";

const N = 1_800_000_000, SITE = "https://trip.example/";
const on = { lat: 50.91234567, lon: -1.4, h: 90, secs: 1500, left: 17000 };
let db;
beforeEach(() => { T.resetTrips(); db = fakeD1(); });
const start = async (b = {}, who = "a", now = N) => (await T.startTrip(db, who, { town: "Winchester", total: 20000, mi: true, line: [5091000, -140000, 5100000, -135000], ...on, ...b }, now, SITE));

test("a trip is started, seen, updated and seen again", async () => {
  const s = await start(); assert.equal(s.status, 201);
  assert.match(s.body.url, /^https:\/\/trip\.example\/t\/[\w-]{20}$/);
  let o = await T.tripNow(db, s.body.id, 0, N + 1);
  assert.deepEqual([o.state, o.town, o.lat, o.mi, o.line.length, o.v, o.arrive], ["live", "Winchester", 50.91235, true, 4, 1, N + 1500]);
  assert.ok(!JSON.stringify(o).includes(s.body.key));
  assert.equal((await T.updateTrip(db, s.body.id, { ...on, key: s.body.key, lat: 51 }, N + 10)).status, 200);
  o = await T.tripNow(db, s.body.id, 1, N + 11);
  assert.equal(o.lat, 51); assert.equal(o.line, undefined); assert.equal(o.at, N + 10);
  await T.updateTrip(db, s.body.id, { ...on, key: s.body.key, line: [1, 2, 3, 4, 5, 6] }, N + 20);
  o = await T.tripNow(db, s.body.id, 1, N + 21); assert.equal(o.v, 2); assert.equal(o.line.length, 6);
});
test("only the phone that started it can change or stop it", async () => {
  const s = await start();
  for (const key of ["", undefined, "x", s.body.id]) {
    assert.equal((await T.updateTrip(db, s.body.id, { ...on, key }, N + 10)).status, 404);
    assert.equal((await T.stopTrip(db, s.body.id, { key }, N + 10)).status, 404);
  }
});
test("close to the end there is no position and no line, whatever the app sends", async () => {
  const s = await start();
  await T.updateTrip(db, s.body.id, { ...on, key: s.body.key, near: true, line: [1, 2, 3, 4] }, N + 10);
  const r = db.raw.prepare("SELECT lat, lon, line FROM trips").get();
  assert.deepEqual({ ...r }, { lat: null, lon: null, line: "" });
  const o = await T.tripNow(db, s.body.id, 0, N + 11); assert.equal(o.state, "near"); assert.ok(!("lat" in o) && !("line" in o));
});
test("stopping deletes the position at once, and it can't be started again", async () => {
  const s = await start(), k = { key: s.body.key };
  assert.equal((await T.stopTrip(db, s.body.id, { ...k, arrived: true }, N + 60)).status, 200);
  const r = db.raw.prepare("SELECT lat, lon, line, left FROM trips").get(); assert.deepEqual({ ...r }, { lat: null, lon: null, line: "", left: null });
  const o = await T.tripNow(db, s.body.id, 0, N + 61); assert.equal(o.state, "arrived"); assert.equal(o.arrive, N + 60);
  assert.equal((await T.updateTrip(db, s.body.id, { ...on, ...k }, N + 70)).status, 404);
  assert.equal((await T.tripNow(db, s.body.id, 0, N + 60 + 3601)).state, "gone");
  await T.cleanTrips(db, N + 60 + 3601); assert.equal(db.raw.prepare("SELECT COUNT(*) n FROM trips").get().n, 0);
});
test("a phone that goes quiet, and the 8 hours, end it", async () => {
  const s = await start();
  assert.equal((await T.tripNow(db, s.body.id, 0, N + 3601)).state, "gone");
  await T.cleanTrips(db, N + 3601); assert.equal(db.raw.prepare("SELECT COUNT(*) n FROM trips").get().n, 0);
  const t = await start();
  for (let i = 1; i <= 16; i++) await T.updateTrip(db, t.body.id, { key: t.body.key, lat: 51, lon: 1 }, N + i * 1790);
  assert.equal((await T.tripNow(db, t.body.id, 0, N + 8 * 3600 - 5)).state, "live");
  assert.equal((await T.tripNow(db, t.body.id, 0, N + 8 * 3600)).state, "gone");
  assert.equal((await T.updateTrip(db, t.body.id, { ...on, key: t.body.key }, N + 8 * 3600)).status, 404);
});
test("limits, and nonsense", async () => {
  for (let i = 0; i < 5; i++) assert.equal((await start()).status, 201);
  assert.equal((await start()).status, 429); assert.equal((await start({}, "b")).status, 201);
  for (const b of [{ lat: 91 }, { lat: "50" }, { line: [1.5, 2] }, { line: [1, 2, 3] }, { line: new Array(1202).fill(1) }, { line: [1, 19e6] }]) assert.equal((await start(b, "c")).status, 400, JSON.stringify(b).slice(0, 40));
  const s = await start({ town: "<b>x</b> https://bad.example www.bad.example Ash\n" + "y".repeat(90) }, "d");
  const o = await T.tripNow(db, s.body.id, 0, N); assert.ok(!/[<>\n]|bad/.test(o.town)); assert.ok(o.town.length <= 60);
});
test("through the server: the page, the session, and unknown links", async () => {
  const call = (m, p, b, who = "a") => T.trips(new Request("https://trip.example" + p, { method: m, body: b && JSON.stringify(b) }), { DB: db, TRIP_SITE: SITE }, new URL("https://trip.example" + p), async () => who);
  assert.equal((await call("POST", "/trips", on, "")).status, 401);
  const now = Math.floor(Date.now() / 1000), s = await (await call("POST", "/trips", { ...on, secs: 600 })).json();
  const p = await call("GET", "/t/" + s.id); assert.match(p.headers.get("content-type"), /html/); assert.equal(p.headers.get("referrer-policy"), "no-referrer");
  assert.equal((await (await call("GET", "/t/" + s.id + "/now?v=0")).json()).state, "live");
  assert.equal((await (await call("GET", "/t/AAAAAAAAAAAAAAAAAAAA/now")).json()).state, "gone");
  assert.equal((await call("POST", "/trips/" + s.id + "/stop", { key: s.key })).status, 200);
  assert.equal((await call("GET", "/t/short")).status, 404); assert.equal((await call("PUT", "/t/" + s.id, {})).status, 404);
});
test("every language has every line, with its gap", () => {
  for (const [k, l] of Object.entries(TEXT)) { assert.equal(l.length, 9, k); l.forEach((s, i) => assert.equal(s.includes("{0}"), TEXT.en[i].includes("{0}"), k + i)); }
});
test("the page's code is sent exactly as written, and nothing may be added to it", async () => {
  const src = (await import("node:fs")).readFileSync(new URL("../trip-page.js", import.meta.url), "utf8");
  // (a function turned into text is changed by Cloudflare's build, and then fails in the browser)
  assert.match(src, /const CLIENT = String\.raw`function client/);
  const { page } = await import("../trip-page.js"), p = page(), html = await p.text();
  assert.match(p.headers.get("cache-control"), /no-transform/);
  assert.ok(!html.includes("__name"));
  new Function(html.match(/<script nonce="[^"]+">([\s\S]*)<\/script>/)[1]);
});
