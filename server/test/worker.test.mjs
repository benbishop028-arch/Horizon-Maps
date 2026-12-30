// The report endpoints through the whole server: session, create, bbox (shared through the cache), vote.
import { generateKeyPairSync } from "node:crypto";
import { test } from "node:test";
import assert from "node:assert/strict";
import { fakeD1 } from "./d1.mjs";

// Cloudflare's cache, kept in a Map
const store = new Map();
globalThis.caches = { default: {
  async match(req) { const v = store.get(req.url); return v ? new Response(v, { headers: { "content-type": "application/json" } }) : undefined; },
  async put(req, res) { store.set(req.url, await res.text()); },
} };
const worker = (await import("../worker.js")).default;
const env = { DB: fakeD1(), SESSION_SECRET: "s3cret", REPORT_RULES: '{"CH":["police"]}' };
const call = (path, init = {}, cf) => { const r = new Request("https://x.test" + path, init); if (cf) Object.defineProperty(r, "cf", { value: cf }); return worker.fetch(r, env, null); };
const post = (path, body, headers = {}, cf) => call(path, { method: "POST", headers: { "content-type": "application/json", ...headers }, body: JSON.stringify(body) }, cf);

test("a Plus session is made from the purchase, so many installs on one subscription share its daily limit", async () => {
  const { privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048, privateKeyEncoding: { type: "pkcs8", format: "pem" }, publicKeyEncoding: { type: "spki", format: "pem" } });
  const e = { SESSION_SECRET: "test", GOOGLE_SERVICE_ACCOUNT: JSON.stringify({ client_email: "x@y.test", private_key: privateKey }) }, real = globalThis.fetch;
  globalThis.fetch = async u => String(u).includes("oauth2") ? Response.json({ access_token: "t", expires_in: 3600 })
    : Response.json({ subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [{ productId: "horizon_plus", expiryTime: "2999-01-01T00:00:00Z" }] });
  try {
    const who = async (install, purchaseToken) => {
      const r = await (await worker.fetch(new Request("https://x.test/session", { method: "POST", body: JSON.stringify({ install, purchaseToken, map: "maplibre" }) }), e, {})).json();
      assert.equal(r.plus, true, JSON.stringify(r));
      // (it is accepted: without a HERE key the answer is "off", not "not a Plus session")
      assert.equal((await worker.fetch(new Request("https://x.test/here/tile/11/1015/685", { headers: { "x-plus-session": r.session } }), e, {})).status, 403);
      return r.session.split(".")[0];
    };
    const a = await who("a".repeat(22), "purchase-1");
    assert.equal(await who("b".repeat(22), "purchase-1"), a);
    assert.notEqual(await who("a".repeat(22), "purchase-2"), a);
    assert.ok(!a.includes("purchase") && !a.includes("aaaa"));
  } finally { globalThis.fetch = real; }
});

test("reports need a reports session, and a Plus session check refuses it", async () => {
  assert.equal((await call("/reports?bbox=-1.5,50.8,-1.3,51.0")).status, 401);
  const s = await (await post("/session", { install: "abcdef0123456789abcdef", want: "reports" })).json();
  assert.ok(s.reports.startsWith("r:"));
  assert.equal((await call("/here/tile/11/1015/685", { headers: { "x-plus-session": s.reports } })).status, 401);
});

test("create, look up through the shared box, vote, and country rules", async () => {
  const sa = (await (await post("/session", { install: "aaaaaaaaaaaaaaaaaaaaaa", want: "reports" })).json()).reports;
  const sb = (await (await post("/session", { install: "bbbbbbbbbbbbbbbbbbbbbb", want: "reports" })).json()).reports;
  const made = await post("/reports", { type: "police", lat: 50.9, lon: -1.4 }, { "x-report-session": sa });
  assert.equal(made.status, 201);
  const id = (await made.json()).report.id;
  const got = await (await call("/reports?bbox=-1.45,50.85,-1.35,50.95", { headers: { "x-report-session": sb } })).json();
  assert.equal(got.reports.length, 1);
  assert.deepEqual(got.rules, { CH: ["police"] });
  assert.deepEqual(got.partner, { get: false, send: false });
  // a phone a little way off in the same grid square gets the same shared answer
  const keys = store.size;
  await call("/reports?bbox=-1.44,50.86,-1.34,50.96", { headers: { "x-report-session": sb } });
  assert.equal(store.size, keys);
  // in Switzerland police reports are neither sent nor accepted
  const ch = await (await call("/reports?bbox=-1.45,50.85,-1.35,50.95", { headers: { "x-report-session": sb } }, { country: "CH" })).json();
  assert.equal(ch.reports.length, 0);
  assert.equal((await post("/reports", { type: "police", lat: 50.91, lon: -1.4 }, { "x-report-session": sb }, { country: "CH" })).status, 403);
  const v = await post(`/reports/${id}/vote`, { vote: "still_there" }, { "x-report-session": sb });
  assert.equal(v.status, 200);
  assert.equal((await v.json()).report.confidence, "confirmed");
  assert.equal((await call("/reports?bbox=1,2,3,4", { headers: { "x-report-session": sb } })).status, 400);
});

test("the other app's server gets our list only with its key, and only once switched on", async () => {
  const key = "p".repeat(32), auth = { headers: { authorization: "Bearer " + key } };
  assert.equal((await call("/partner/reports", auth)).status, 404);
  const s = (await (await post("/session", { install: "cccccccccccccccccccccc", want: "reports" })).json()).reports;
  await post("/reports", { type: "accident", lat: 51.5, lon: -0.1, partners: true }, { "x-report-session": s });
  await post("/reports", { type: "hazard", lat: 51.6, lon: -0.1 }, { "x-report-session": s });
  env.PUSULA_SEND_KEY = key; env.PARTNER_SEND = "on";
  assert.deepEqual(await (await call("/partner")).json(), { get: false, send: true });
  assert.equal((await call("/partner/reports")).status, 404);
  const r = await call("/partner/reports", auth);
  assert.equal(r.status, 200);
  assert.deepEqual((await r.json()).reports.map(x => x.type), ["accident"]);
  delete env.PUSULA_SEND_KEY; env.PARTNER_SEND = "off";
  assert.deepEqual(await (await call("/partner")).json(), { get: false, send: false });
  // (a kept answer is no way round the switch)
  assert.equal((await call("/partner/reports", auth)).status, 404);
});

test("the every-minute run does nothing while no other app is set up, and reads their list once it is", async () => {
  const was = globalThis.fetch; let asked = 0;
  globalThis.fetch = async () => { asked++; return new Response(JSON.stringify({ reports: [{ id: "z", type: "hazard", lat: 40, lon: 29, created: Math.floor(Date.now() / 1000) - 5 }] })); };
  try {
    await worker.scheduled({ cron: "* * * * *" }, env, null); assert.equal(asked, 0);
    await worker.scheduled({ cron: "* * * * *" }, { ...env, PUSULA_FEED_URL: "https://p.example/x", PUSULA_FEED_KEY: "k" }, null); assert.equal(asked, 1);
    assert.equal(env.DB.raw.prepare("SELECT COUNT(*) n FROM reports WHERE source = 'pusula'").get().n, 1);
    // the 15-minute run finds the secrets gone and clears them out
    await worker.scheduled({ cron: "*/15 * * * *" }, env, null);
    assert.equal(env.DB.raw.prepare("SELECT COUNT(*) n FROM reports WHERE source = 'pusula'").get().n, 0);
  } finally { globalThis.fetch = was; }
});

test("TomTom and Mapbox are gone: no way through, and an old version of the app is told to update", async () => {
  assert.equal((await call("/tomtom/search/2/geocode/x.json")).status, 404);
  const old = await post("/session", { install: "dddddddddddddddddddddd" });
  assert.equal(old.status, 410); assert.match((await old.json()).error, /please update/);
  const free = await post("/session", { install: "dddddddddddddddddddddd", map: "maplibre" });
  assert.equal(free.status, 200); assert.deepEqual(await free.json(), { expiresIn: 3600, plus: false, checked: false });
});

test("a refusal from Google Play says why in one or two words, and nothing more", async () => {
  const { privateKey } = await crypto.subtle.generateKey({ name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" }, true, ["sign", "verify"]);
  const pem = "-----BEGIN PRIVATE KEY-----\n" + Buffer.from(await crypto.subtle.exportKey("pkcs8", privateKey)).toString("base64") + "\n-----END PRIVATE KEY-----";
  const was = globalThis.fetch; let answer;
  env.GOOGLE_SERVICE_ACCOUNT = JSON.stringify({ client_email: "someone@project.test", private_key: pem });
  globalThis.fetch = async u => String(u).includes("oauth2") ? Response.json({ access_token: "t", expires_in: 3600 }) : answer();
  const ask = () => post("/session", { install: "eeeeeeeeeeeeeeeeeeeeee", purchaseToken: "x", map: "maplibre" });
  try {
    answer = () => Response.json({ error: { code: 401, message: "someone@project.test may not", status: "UNAUTHENTICATED", errors: [{ reason: "permissionDenied", message: "secret" }], details: [{ reason: "has spaces in it" }] } }, { status: 401 });
    let r = await ask(); assert.equal(r.status, 500); assert.deepEqual(await r.json(), { error: "Google Play check: HTTP 401 (permissionDenied, UNAUTHENTICATED)" });
    answer = () => new Response("<html>", { status: 503 });
    r = await ask(); assert.deepEqual(await r.json(), { error: "Google Play check: HTTP 503" });
    answer = () => Response.json({ error: { code: 400, errors: [{ reason: "invalid" }] } }, { status: 400 });
    r = await ask(); assert.equal(r.status, 200); assert.equal((await r.json()).plus, false);
  } finally { globalThis.fetch = was; delete env.GOOGLE_SERVICE_ACCOUNT; }
});
