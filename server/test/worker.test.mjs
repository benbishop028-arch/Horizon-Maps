// The report endpoints through the whole server: session, create, bbox (shared through the cache), vote.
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

test("reports need a reports session, and a Plus session check refuses it", async () => {
  assert.equal((await call("/reports?bbox=-1.5,50.8,-1.3,51.0")).status, 401);
  const s = await (await post("/session", { install: "abcdef0123456789abcdef", want: "reports" })).json();
  assert.ok(s.reports.startsWith("r:"));
  assert.equal((await call("/tomtom/search/2/x", { headers: { "x-plus-session": s.reports } })).status, 401);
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
