// HERE traffic: who may ask, what may be asked for, the limits, and that nothing is kept, shared or given away. HERE itself is never contacted.
import { test } from "node:test";
import assert from "node:assert/strict";
import { createHmac } from "node:crypto";
import { readFileSync } from "node:fs";
import { fakeD1 } from "./d1.mjs";
import { readArea, polyline, take, cleanHere, hereHealth, resetHere, settings, POINTS, LENGTH } from "../here.js";

let cacheUsed = 0;
globalThis.caches = { default: { async match() { cacheUsed++; }, async put() { cacheUsed++; } } };
const worker = (await import("../worker.js")).default;

const KEY = "the-secret-here-key", SECRET = "s3cret", ME = "abcdef0123456789abcdef";
const session = (install = ME, exp = Math.floor(Date.now() / 1000) + 3600) => `${install}.${exp}.${createHmac("sha256", SECRET).update(install + "." + exp).digest("base64url")}`;
const setUp = (more = {}) => { resetHere(); return { DB: fakeD1(), SESSION_SECRET: SECRET, HERE_KEY: KEY, HERE_TRAFFIC: "on", HERE_MONTH_CAP: "100", HERE_DAY_LIMIT: "10", HERE_ROUTES: "on", HERE_ROUTES_MONTH_CAP: "100", HERE_ROUTES_DAY_LIMIT: "10", ...more }; };
const CIRCLE = { circle: [5090000, -140000], r: 3000 }, LINE = { line: [5090000, -140000, 5095000, -135000], r: 50 };
const ask = (env, body = CIRCLE, s = session(), init = {}) => worker.fetch(new Request("https://x.test/here/flow", { method: "POST", headers: { "x-plus-session": s, "cf-connecting-ip": "192.0.2.7" }, body: typeof body === "string" ? body : JSON.stringify(body), ...init }), env, null);
/** Runs [work] with a stand-in for HERE; gives back what it was asked. */
async function withHere(work, answer = () => Response.json({ results: [1] }, { headers: { "cache-control": "public, max-age=60", "x-other": "1" } })) {
  const was = globalThis.fetch, asked = []; globalThis.fetch = async (u, o) => { asked.push({ u: String(u), o }); return answer(); };
  try { await work(asked); } finally { globalThis.fetch = was; }
  return asked;
}

test("only a Plus session gets through", async () => {
  const env = setUp();
  const asked = await withHere(async () => {
    for (const s of ["", "x", session("r:" + ME), session(ME, 1000), session() + "x"]) assert.equal((await ask(env, CIRCLE, s)).status, 401, s);
    assert.equal((await ask(env, CIRCLE, session(), { method: "GET", body: undefined })).status, 405);
  });
  assert.equal(asked.length, 0);
});

test("a circle and a route go to HERE as it wants them, with nothing about the phone, and the answer isn't to be kept", async () => {
  const env = setUp();
  const asked = await withHere(async () => {
    for (const b of [CIRCLE, LINE]) {
      const r = await ask(env, b);
      assert.equal(r.status, 200); assert.equal(r.headers.get("cache-control"), "no-store"); assert.equal(r.headers.get("x-other"), null);
      const text = await r.text(); assert.equal(text, '{"results":[1]}'); assert.ok(!text.includes(KEY));
    }
  });
  assert.equal(asked.length, 2);
  for (const a of asked) { assert.equal(a.u, "https://data.traffic.hereapi.com/v7/flow?apiKey=" + KEY); assert.equal(a.o.method, "POST"); assert.deepEqual(Object.keys(a.o.headers), ["content-type"]); }
  assert.deepEqual(JSON.parse(asked[0].o.body), { in: { type: "circle", center: { lat: 50.9, lng: -1.4 }, radius: 3000 }, locationReferencing: ["shape"] });
  assert.deepEqual(JSON.parse(asked[1].o.body), { in: { type: "corridor", corridor: polyline(LINE.line), radius: 50 }, locationReferencing: ["shape"] });
});

test("one request is one request to HERE: the same place asked twice is asked twice, and the cache is never touched", async () => {
  const env = setUp(); cacheUsed = 0;
  const asked = await withHere(async () => { await ask(env); await ask(env); await ask(env, CIRCLE, session("b".repeat(22))); });
  assert.equal(asked.length, 3); assert.equal(cacheUsed, 0);
});

test("a failure is never tried again, and nothing HERE says about it is passed on", async () => {
  const env = setUp();
  for (const status of [401, 429, 500]) {
    const asked = await withHere(async () => { const r = await ask(env); assert.equal(r.status, 424); assert.deepEqual(await r.json(), { error: "refused" }); }, () => new Response("bad key " + KEY, { status }));
    assert.equal(asked.length, 1);
  }
  const asked = await withHere(async () => { const r = await ask(env); assert.equal(r.status, 424); assert.deepEqual(await r.json(), { error: "no answer" }); }, () => { throw new Error("lost " + KEY); });
  assert.equal(asked.length, 1);
  assert.equal(env.DB.raw.prepare("SELECT n FROM here_month").get().n, 4, "they count, as HERE may charge for them");
});

test("only sensible, small areas", async () => {
  const long = n => ({ line: Array.from({ length: n }, (_, i) => [5000000 + i * 10, 0]).flat(), r: 50 });
  assert.ok(readArea(CIRCLE)); assert.ok(readArea(LINE)); assert.ok(readArea(long(POINTS)));
  const deg = Math.round(LENGTH / 1.1132);
  assert.ok(readArea({ line: [4000000, 0, 4000000 + deg - 100, 0], r: 50 }));
  const bad = [null, 1, [], {}, { r: 100 }, { ...CIRCLE, ...LINE }, { ...CIRCLE, r: 10001 }, { ...CIRCLE, r: 50 }, { ...CIRCLE, r: "3000" }, { circle: [50.9, -1.4], r: 3000 }, { circle: [9000000, 0], r: 3000 }, { circle: [5090000], r: 3000 },
    { ...LINE, r: 201 }, { ...LINE, r: 5 }, { line: [1, 2], r: 50 }, { line: [1, 2, 3], r: 50 }, { line: [1, 2, 1, 2], r: 50 }, { line: [1, 2, null, 4], r: 50 }, long(POINTS + 1), { line: [4000000, 0, 4000000 + deg + 1000, 0], r: 50 }];
  for (const b of bad) assert.equal(readArea(b), null, JSON.stringify(b)?.slice(0, 80));
  const env = setUp();
  const asked = await withHere(async () => { for (const b of ["{", JSON.stringify(CIRCLE) + " ".repeat(12000), { ...CIRCLE, r: 1e6 }]) assert.equal((await ask(env, b)).status, 400); });
  assert.equal(asked.length, 0);
});

test("HERE's own example of its way of writing a line", () => {
  assert.equal(polyline([5010228, 869821, 5010201, 869567, 5010063, 869150, 5009878, 868752]), "BFoz5xJ67i1B1B7PzIhaxL7Y");
});

test("each subscriber's daily limit", async () => {
  const env = setUp({ HERE_ROUTES_DAY_LIMIT: "2" });
  const asked = await withHere(async () => {
    assert.equal((await ask(env)).status, 200); assert.equal((await ask(env)).status, 200);
    const r = await ask(env); assert.equal(r.status, 429); assert.deepEqual(await r.json(), { error: "day" });
    assert.equal((await ask(env, CIRCLE, session("b".repeat(22)))).status, 200, "someone else still can");
  });
  assert.equal(asked.length, 3);
  assert.equal(env.DB.raw.prepare("SELECT n FROM here_month").get().n, 3, "a refused request isn't counted");
});

test("the monthly cap holds for everyone at once, through a restart, until the month is over", async () => {
  const env = setUp({ HERE_ROUTES_MONTH_CAP: "5" });
  const asked = await withHere(async () => {
    const all = await Promise.all(Array.from({ length: 12 }, (_, i) => ask(env, CIRCLE, session(String(i).padStart(20, "a")))));
    assert.equal(all.filter(r => r.status === 200).length, 5);
    resetHere();   // (what a restart does)
    const r = await ask(env); assert.equal(r.status, 429); assert.deepEqual(await r.json(), { error: "month" });
  });
  assert.equal(asked.length, 5);
  // (a month that isn't the real one: that has its five above)
  const jan = Date.parse("2001-01-31T23:59:59Z") / 1000, few = { kind: "flow", month: 1, day: 9 };
  assert.equal(await take(env.DB, "x", jan, few), ""); assert.equal(await take(env.DB, "x", jan, few), "month"); assert.equal(await take(env.DB, "x", jan + 1, few), "");
});

test("off unless it is switched on, and a mistyped limit means none at all rather than no limit", async () => {
  const asked = await withHere(async () => {
    for (const more of [{ HERE_ROUTES: "off" }, { HERE_ROUTES: undefined }, { HERE_KEY: undefined }, { DB: undefined }]) { const r = await ask(setUp(more)); assert.equal(r.status, 403); assert.deepEqual(await r.json(), { error: "off" }); }
    for (const v of [undefined, "", "0", "-1", "lots", "1e9", "5,000"]) { assert.equal((await ask(setUp({ HERE_ROUTES_MONTH_CAP: v }))).status, 429, v); assert.equal((await ask(setUp({ HERE_ROUTES_DAY_LIMIT: v }))).status, 429, v); }
    // the database not answering: it can't be counted, so it isn't sent
    assert.equal((await ask(setUp({ DB: { prepare() { throw new Error("down"); }, batch() { throw new Error("down"); } } }))).status, 424);
  });
  assert.equal(asked.length, 0);
});

test("what is kept: only numbers, under a code that changes every day and goes the next day", async () => {
  const env = setUp();
  await withHere(async () => { await ask(env); await ask(env, LINE); });
  const all = JSON.stringify(["here_day", "here_month"].map(t => env.DB.raw.prepare("SELECT * FROM " + t).all()));
  for (const x of [ME, "50.9", "5090000", "192.0.2.7", "results"]) assert.ok(!all.includes(x), x);
  await cleanHere(env.DB, Math.floor(Date.now() / 1000)); assert.equal(env.DB.raw.prepare("SELECT COUNT(*) n FROM here_day").get().n, 1);
  await cleanHere(env.DB, Math.floor(Date.now() / 1000) + 86400); assert.equal(env.DB.raw.prepare("SELECT COUNT(*) n FROM here_day").get().n, 0);
  assert.equal(env.DB.raw.prepare("SELECT n FROM here_month").get().n, 2, "the month's total stays");
});

test("the health page says how it stands without asking HERE", async () => {
  const asked = await withHere(async () => {
    const env = setUp({ HERE_ROUTES_MONTH_CAP: "4" }); await take(env.DB, "x", Math.floor(Date.now() / 1000), settings(env, "flow"));
    assert.equal(await hereHealth(env, "flow"), "on, 25% of the monthly cap used");
    assert.match(await hereHealth({ ...env, HERE_ROUTES_MONTH_CAP: "1" }, "flow"), /^stopped/);
    for (const more of [{ HERE_KEY: "" }, { DB: null }, { HERE_ROUTES: "off" }, { HERE_ROUTES_DAY_LIMIT: "x" }]) assert.match(await hereHealth({ ...env, ...more }, "flow"), /^off/);
  });
  assert.equal(asked.length, 0);
});

test("nothing is logged, and the settings in wrangler.toml are whole, with the dear route lists off", () => {
  const code = readFileSync(new URL("../here.js", import.meta.url), "utf8"), toml = readFileSync(new URL("../wrangler.toml", import.meta.url), "utf8");
  assert.ok(!/console\.|caches\./.test(code));
  assert.match(toml, /^HERE_TRAFFIC = "(on|off)"$/m); assert.match(toml, /^HERE_ROUTES = "off"$/m);
  for (const k of ["HERE_MONTH_CAP", "HERE_DAY_LIMIT", "HERE_ROUTES_MONTH_CAP", "HERE_ROUTES_DAY_LIMIT", "HERE_SEARCH_MONTH_CAP", "HERE_SEARCH_DAY_LIMIT"]) assert.match(toml, new RegExp(`^${k} = "\\d+"$`, "m"));
  assert.ok(!/HERE_KEY\s*=/.test(toml));
});

// ------------------------------------------------------------------ the squares of the map
const tile = (env, at = "11/1016/685", s = session(), init = {}) => worker.fetch(new Request("https://x.test/here/tile/" + at, { headers: { "x-plus-session": s, "cf-connecting-ip": "192.0.2.7" }, ...init }), env, null);
const square = () => new Response(new Uint8Array([26, 0, 255, 128]), { headers: { "content-type": "application/x-protobuf", "cache-control": "public, max-age=60", etag: "x", "x-other": "1" } });

test("a square goes to HERE once, with nothing about the phone, and comes back untouched and not to be kept", async () => {
  const env = setUp(); cacheUsed = 0;
  const asked = await withHere(async () => {
    const r = await tile(env);
    assert.equal(r.status, 200); assert.deepEqual([...new Uint8Array(await r.arrayBuffer())], [26, 0, 255, 128]);
    assert.deepEqual(Object.fromEntries(r.headers), { "cache-control": "no-store", "content-type": "application/x-protobuf" });
    await tile(env); await tile(env, "11/1016/685", session("b".repeat(22)));
  }, square);
  assert.equal(asked.length, 3, "never shared"); assert.equal(cacheUsed, 0);
  assert.equal(asked[0].u, "https://traffic.vector.hereapi.com/v2/traffictiles/traffic/mc/11/1016/685/omv?apiKey=" + KEY);
  assert.deepEqual(Object.keys(asked[0].o), ["signal"]);
  assert.equal(env.DB.raw.prepare("SELECT n FROM here_month WHERE kind = 'tile'").get().n, 3);
});

test("squares: only Plus, only real ones, and only zooms 7 to 13", async () => {
  const env = setUp();
  const asked = await withHere(async () => {
    for (const s of ["", "x", session("r:" + ME), session(ME, 1000), session() + "x"]) assert.equal((await tile(env, undefined, s)).status, 401, s);
    assert.equal((await tile(env, undefined, undefined, { method: "POST" })).status, 405);
    for (const at of ["6/1/1", "14/1/1", "11/2048/0", "11/0/2048", "11/1", "11/1/1/1", "11/1/x", "11/-1/1", "11/1.5/1", "", "11/1/1.pbf"]) assert.equal((await tile(env, at)).status, 400, at);
  }, square);
  assert.equal(asked.length, 0);
  const good = await withHere(async () => { for (const at of ["7/0/0", "13/8191/8191"]) assert.equal((await tile(env, at + "?apiKey=mine")).status, 200, at); }, square);
  assert.ok(good.every(a => a.u.endsWith("/omv?apiKey=" + KEY)));
});

test("a problem never makes the map ask again and again", async () => {
  const env = setUp();
  for (const status of [400, 401, 403, 404, 429, 500, 503]) {
    const asked = await withHere(async () => { const r = await tile(env); assert.equal(r.status, 424); assert.deepEqual(await r.json(), { error: "refused" }); }, () => new Response("bad key " + KEY, { status }));
    assert.equal(asked.length, 1);
  }
  await withHere(async () => { const r = await tile(env); assert.equal(r.status, 204); assert.equal(await r.text(), ""); }, () => new Response(null, { status: 204 }));
  await withHere(async () => { assert.equal((await tile(env)).status, 424); }, () => { throw new Error("lost " + KEY); });
});

test("squares and lists have their own switches and limits, and a used-up one says when it starts again", async () => {
  const env = setUp({ HERE_DAY_LIMIT: "2", HERE_ROUTES: "off" });
  await withHere(async () => {
    assert.equal((await ask(env)).status, 403);
    assert.equal((await tile(env)).status, 200); assert.equal((await tile(env)).status, 200);
    const r = await tile(env), wait = Number(r.headers.get("retry-after")); assert.equal(r.status, 429); assert.ok(wait > 0 && wait <= 86400);
    assert.equal((await ask({ ...env, HERE_ROUTES: "on" })).status, 200, "the squares used up take nothing from the lists");
    assert.equal((await tile({ ...env, HERE_TRAFFIC: "off" })).status, 403);
    for (const v of [undefined, "0", "28,000"]) assert.equal((await tile({ ...env, HERE_DAY_LIMIT: "9", HERE_MONTH_CAP: v })).status, 429, v);
    const all = await Promise.all(Array.from({ length: 12 }, (_, i) => tile({ ...env, HERE_MONTH_CAP: "5" }, undefined, session(String(i).padStart(20, "a")))));
    assert.equal(all.filter(x => x.status === 200).length, 3); assert.equal(all.filter(x => x.status === 429).length, 9);
    const wait2 = Number(all.find(x => x.status === 429).headers.get("retry-after")); assert.ok(wait2 > 0 && wait2 <= 31 * 86400);
  }, square);
});

// ------------------------------------------------------------------ house numbers
const find = (env, body, s = session(), method = "POST") => worker.fetch(new Request("https://x.test/here/find", { method, headers: { "x-plus-session": s, "cf-connecting-ip": "1.2.3.4" }, ...(method === "POST" ? { body: typeof body === "string" ? body : JSON.stringify(body) } : {}) }), env, {});
const SEARCH = { HERE_SEARCH: "on", HERE_SEARCH_MONTH_CAP: "100", HERE_SEARCH_DAY_LIMIT: "50" };
const house = { q: "12 High St & Co, Town", at: [5093, -137], cc: "GBR", lang: "en" };
const found = () => new Response('{"items":[]}', { headers: { "content-type": "application/json", etag: "x" } });

test("a house number is asked once, for Plus only, with a rough position and nothing about the phone", async () => {
  const env = setUp(SEARCH); cacheUsed = 0;
  const asked = await withHere(async () => {
    const r = await find(env, house);
    assert.equal(r.status, 200); assert.equal(await r.text(), '{"items":[]}');
    assert.deepEqual(Object.fromEntries(r.headers), { "cache-control": "no-store", "content-type": "application/json" });
    for (const s of ["", "x", session("r:" + ME), session(ME, 1000)]) assert.equal((await find(env, house, s)).status, 401);
    assert.equal((await find(env, null, session(), "GET")).status, 405);
  }, found);
  assert.equal(asked.length, 1); assert.equal(cacheUsed, 0); assert.deepEqual(Object.keys(asked[0].o), ["signal"]);
  const u = new URL(asked[0].u);
  assert.equal(u.origin + u.pathname, "https://geocode.search.hereapi.com/v1/geocode");
  assert.deepEqual(Object.fromEntries(u.searchParams), { q: house.q, types: "houseNumber", limit: "5", at: "50.93,-1.37", in: "countryCode:GBR", lang: "en", apiKey: KEY });
  assert.equal(env.DB.raw.prepare("SELECT n FROM here_month WHERE kind = 'find'").get().n, 1);
});

test("house numbers: odd questions are refused before HERE is asked", async () => {
  const env = setUp(SEARCH);
  const asked = await withHere(async () => {
    for (const b of ["", "x", "[]", "null", {}, { q: 12 }, { q: "12" }, { q: "1234" }, { q: "High Street" }, { q: "12 " + "a".repeat(130) }, { q: "12 a\nb street" }, { ...house, at: [50.93, -1.37] },
      { ...house, at: [9001, 0] }, { ...house, at: [1] }, { ...house, cc: "gb" }, { ...house, cc: "GBR,USA" }, { ...house, lang: "en&x=1" }, { ...house, pad: "x".repeat(1000) }])
      assert.equal((await find(env, b)).status, 400, JSON.stringify(b).slice(0, 60));
  }, found);
  assert.equal(asked.length, 0);
});

test("house numbers have their own switch and limits", async () => {
  const env = setUp({ ...SEARCH, HERE_SEARCH_DAY_LIMIT: "2", HERE_TRAFFIC: "off" });
  await withHere(async () => {
    assert.equal((await find({ ...env, HERE_SEARCH: "off" }, house)).status, 403);
    assert.equal((await find(env, house)).status, 200); assert.equal((await find(env, house)).status, 200);
    assert.equal((await find(env, house)).status, 429);
    assert.equal((await find({ ...env, HERE_SEARCH_DAY_LIMIT: "9", HERE_SEARCH_MONTH_CAP: "2" }, house, session("c".repeat(22)))).status, 429);
    assert.equal((await tile({ ...env, HERE_TRAFFIC: "on" })).status, 200, "the addresses used up take nothing from the squares");
  }, found);
  await withHere(async () => { const r = await find({ ...env, HERE_SEARCH_DAY_LIMIT: "9" }, house); assert.equal(r.status, 424); assert.deepEqual(await r.json(), { error: "refused" }); }, () => new Response("bad " + KEY, { status: 403 }));
});
