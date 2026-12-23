// Live traffic from buses and motorway signs: the sums, with nothing about Cloudflare in them (worker.js does the fetching and storing).
// The same method as .github/scripts/traffic-test/map.py, but a minute at a time. See TRAFFIC_PLAN.md.
const MPH = 2.23694, OLD = 15 * 60;            // (a speed counts for 15 minutes)
const turn = (a, b) => Math.abs((((a - b + 180) % 360) + 360) % 360 - 180);
const bearing = (dx, dy) => Math.atan2(dx, dy) * 180 / Math.PI;
const median = v => { v = [...v].sort((a, b) => a - b); const n = v.length >> 1; return v.length % 2 ? v[n] : (v[n - 1] + v[n]) / 2; };

/** The area's roads, ready to look things up in. Made once and kept while the server stays awake. */
export class Area {
  constructor(a) {
    Object.assign(this, a); this.n = a.lines.length; this.xy = (lat, lon) => [lon * a.k, lat * 111320];
    this.pts = a.lines.map(l => { const o = []; for (let i = 0; i < l.length; i += 2) o.push(this.xy(l[i], l[i + 1])); return o; });
    this.head = this.pts.map(p => bearing(p.at(-1)[0] - p[0][0], p.at(-1)[1] - p[0][1])); this.mid = this.pts.map(p => p[p.length >> 1]);
    this.grid = new Map(); this.stopGrid = new Map(); this.cell = new Map(); this.edges = []; this.out = new Map();
    const add = (m, k, v) => { const x = m.get(k); if (x) x.push(v); else m.set(k, [v]); };
    this.pts.forEach((p, i) => {
      for (let j = 1; j < p.length; j++) {
        const [ax, ay] = p[j - 1], [bx, by] = p[j], s = { p: i, ax, ay, bx, by, h: bearing(bx - ax, by - ay), len: Math.hypot(bx - ax, by - ay) };
        if (s.len < 0.01) continue;
        for (let x = Math.floor((Math.min(ax, bx) - 30) / 250); x <= Math.floor((Math.max(ax, bx) + 30) / 250); x++)
          for (let y = Math.floor((Math.min(ay, by) - 30) / 250); y <= Math.floor((Math.max(ay, by) + 30) / 250); y++) add(this.grid, x + "," + y, s);
        if (a.motorway[i] === "1") { s.a = Math.round(ax) + "," + Math.round(ay); s.b = Math.round(bx) + "," + Math.round(by); this.edges.push(s); add(this.out, s.a, s); }
      }
      add(this.cell, a.ref[i] + "," + Math.floor(this.mid[i][0] / 400) + "," + Math.floor(this.mid[i][1] / 400), i);
    });
    for (let i = 0; i < a.stops.length; i += 2) add(this.stopGrid, Math.floor(a.stops[i] / 40) + "," + Math.floor(a.stops[i + 1] / 40), [a.stops[i], a.stops[i + 1]]);
    this.goals = new Map();
    for (const [x, y, n] of a.junctions) for (const e of this.near(x, y, 20)) add(this.goals, a.refs[a.ref[e.p]] + " " + n, e.a);
  }
  dist(s, x, y) { const dx = s.bx - s.ax, dy = s.by - s.ay, t = Math.max(0, Math.min(1, ((x - s.ax) * dx + (y - s.ay) * dy) / (dx * dx + dy * dy))); return Math.hypot(x - s.ax - t * dx, y - s.ay - t * dy); }
  at(x, y, h) { let best = -1, bd = 25; for (const s of this.grid.get(Math.floor(x / 250) + "," + Math.floor(y / 250)) || []) { if (turn(s.h, h) > 35) continue; const d = this.dist(s, x, y); if (d < bd) { bd = d; best = s.p; } } return best; }
  stopNear(x, y) { const i = Math.floor(x / 40), j = Math.floor(y / 40); for (let a = -1; a < 2; a++) for (let b = -1; b < 2; b++) for (const p of this.stopGrid.get((i + a) + "," + (j + b)) || []) if (Math.hypot(p[0] - x, p[1] - y) < 35) return true; return false; }
  /** The pieces of the same road, going the same way, just before and after piece [p]. */
  close(p) {
    this.nb ??= []; if (this.nb[p]) return this.nb[p];
    const [x, y] = this.mid[p], i = Math.floor(x / 400), j = Math.floor(y / 400), o = [];
    for (let a = -1; a < 2; a++) for (let b = -1; b < 2; b++) for (const q of this.cell.get(this.ref[p] + "," + (i + a) + "," + (j + b)) || []) { const d = Math.hypot(this.mid[q][0] - x, this.mid[q][1] - y); if (d < 350 && turn(this.head[q], this.head[p]) < 50) o.push([q, d]); }
    return this.nb[p] = o;
  }
  near(x, y, far) { const o = []; for (const e of this.edges) { if (Math.abs(e.ax - x) > 400 && Math.abs(e.bx - x) > 400) continue; const d = this.dist(e, x, y); if (d < far) o.push([d, e]); } return o.sort((a, b) => a[0] - b[0]).map(q => q[1]); }
  /** [metres, pieces] along the motorway from a sign to junction "M27 8", or null. */
  way(x, y, goal) {
    const to = new Set(this.goals.get(goal) || []); let best = null;
    if (to.size) for (const s of this.near(x, y, 60).slice(0, 4)) {
      const dist = new Map([[s.b, 0]]), prev = new Map(), open = [[0, s.b]];
      while (open.length) {
        let m = 0; for (let i = 1; i < open.length; i++) if (open[i][0] < open[m][0]) m = i;   // (one or two carriageways: the list stays tiny)
        const [d, u] = open.splice(m, 1)[0]; if (d > dist.get(u) || d > 60000) continue;
        if (to.has(u)) { if (!best || d < best[0]) { const ps = new Set([s.p]); for (let v = u; prev.has(v);) { const [w, p] = prev.get(v); ps.add(p); v = w; } best = [Math.round(d), [...ps]]; } break; }
        for (const e of this.out.get(u) || []) if (d + e.len < (dist.get(e.b) ?? Infinity)) { dist.set(e.b, d + e.len); prev.set(e.b, [u, e.p]); open.push([d + e.len, e.b]); }
      }
    }
    return best;
  }
}

/** What is remembered from one minute to the next. */
export const fresh = version => ({ version, bus: {}, legs: [], ways: {}, signs: null });

const tag = (s, n) => { const i = s.indexOf("<" + n + ">"); if (i < 0) return ""; const j = i + n.length + 2; return s.slice(j, s.indexOf("<", j)).trim(); };
/** [vehicle, time, lat, lon] for each vehicle in the bus service's answer. */
export function vehicles(xml) {
  const o = [];
  for (let i = xml.indexOf("<VehicleActivity>"); i >= 0;) {
    const e = xml.indexOf("</VehicleActivity>", i); if (e < 0) break;
    const s = xml.slice(i, e), t = Date.parse(tag(s, "RecordedAtTime")) / 1000, lat = parseFloat(tag(s, "Latitude")), lon = parseFloat(tag(s, "Longitude")), v = tag(s, "VehicleRef");
    if (v && t && lat && lon) o.push([tag(s, "OperatorRef") + "/" + v, t, lat, lon]);
    i = xml.indexOf("<VehicleActivity>", e);
  }
  return o;
}

/** Adds the buses' new positions. A bus's drive is cut into steps of 80 m or more, without its time at bus stops. */
export function addBuses(area, st, list, now) {
  for (const [v, t, lat, lon] of list) {
    if (now - t > 300 || t - now > 60) continue;
    const [x, y] = area.xy(lat, lon), b = st.bus[v];              // b: [last time, x, y, start x, start y, time spent, time stood still]
    if (!b) { st.bus[v] = [t, x, y, x, y, 0, 0]; continue; }
    const dt = t - b[0]; if (dt <= 0) continue;
    const d = Math.hypot(x - b[1], y - b[2]);
    if (dt > 100 || d / dt > 38) { st.bus[v] = [t, x, y, x, y, 0, 0]; continue; }     // (a gap or a jump)
    b[6] = d < 12 ? b[6] + dt : 0;
    if (b[6] > 240) { b[0] = t; b[1] = b[3] = x; b[2] = b[4] = y; b[5] = 0; continue; } // (a break or the end of the line, not traffic)
    if (!(d < 12 && area.stopNear(b[1], b[2]))) b[5] += dt;
    b[0] = t; b[1] = x; b[2] = y;
    const dx = x - b[3], dy = y - b[4], m = Math.hypot(dx, dy); if (m < 80) continue;
    if (b[5] > 0 && m / b[5] < 38) {
      const h = bearing(dx, dy), n = Math.ceil(m / 40), ps = new Set();
      for (let i = 0; i <= n; i++) { const p = area.at(b[3] + dx * i / n, b[4] + dy * i / n, h); if (p >= 0) ps.add(p); }
      if (ps.size) st.legs.push([t, v, Math.round(m / b[5] * MPH * 10) / 10, [...ps]]);
    }
    b[3] = x; b[4] = y; b[5] = 0;
  }
  for (const v in st.bus) if (now - st.bus[v][0] > 600) delete st.bus[v];
  st.legs = st.legs.filter(l => now - l[0] < OLD);
}

function* find(o, key) { if (o && typeof o === "object") for (const k in o) { if (k === key && !Array.isArray(o)) yield o[k]; yield* find(o[k], key); } }
const one = (o, key, type) => { for (const v of find(o, key)) if (typeof v === type) return v; };
/** [road, lat, lon, words] for each sign with something on it. */
export function signs(pages) {
  const o = [];
  for (const g of find(pages, "vmsStatus")) if (Array.isArray(g)) for (const s of g) {
    const w = []; for (const t of find(s, "textLine")) for (const x of Array.isArray(t) ? t : [t]) if (typeof x === "string" && x.trim()) w.push(x.trim().replace(/\s+/g, " "));
    if (w.length) o.push([one(s, "roadName", "string") || "", one(s, "latitude", "number") || 0, one(s, "longitude", "number") || 0, w.join(" / ").replace(/\[\w+\]/g, "").trim()]);
  }
  return o;
}
/** [junction, minutes] from a sign's words: "J5 3 MINS / J7 7 MINS", "TO J14 / 5 MINS", "M3 J9 12 MINS". */
export const signTimes = (words, road) => [...words.toUpperCase().matchAll(/(?:\b([AM]\d+) ?)?\bJ(\d+)\s*(?:\/\s*)?(\d+)\s?MINS?\b(?! DELAY)/g)].map(m => [(m[1] || road) + " " + m[2], +m[3]]);

/** Takes in the signs as they are now: the speed on each piece between a sign and the junctions on it. */
export function addSigns(area, st, list, now) {
  const got = [];
  for (const [road, lat, lon, words] of list) {
    const [x, y] = area.xy(lat, lon); let done = 0, spent = 0, before = new Set();
    for (const [goal, mins] of signTimes(words, road).sort((a, b) => a[1] - b[1])) {
      const k = lat + "," + lon + " " + goal; if (!(k in st.ways)) st.ways[k] = area.way(x, y, goal);
      const w = st.ways[k]; if (!w) continue;
      const L = w[0] - done;
      // (signs show whole minutes: on a short stretch that alone can look like a queue, so it gets the benefit of the doubt)
      if (L > 1200 && mins > spent) { got.push([L, L / 1609.34 / (Math.max(0.5, mins - spent - (L < 5000 ? 1 : 0.5)) / 60), w[1].filter(p => !before.has(p))]); done = w[0]; spent = mins; before = new Set(w[1]); }
    }
  }
  const v = {}; for (const [, s, ps] of got.sort((a, b) => b[0] - a[0])) if (s < 130) for (const p of ps) v[p] = Math.round(Math.min(s, 70));
  st.signs = { at: now, v };
}

/** The traffic now: a figure for each piece (0 not known, 1 moving, 2 slow, 3 very slow; 4 to 6 the same from one bus only) and its mph. */
export function traffic(area, st, now) {
  const on = new Map(), code = new Uint8Array(area.n), mph = new Uint8Array(area.n);
  for (const [, v, s, ps] of st.legs) for (const p of ps) { let m = on.get(p); if (!m) on.set(p, m = new Map()); const x = m.get(v); if (x) x.push(s); else m.set(v, [s]); }
  const want = new Set(); for (const p of on.keys()) for (const [q, d] of area.close(p)) if (d < 180) want.add(q);
  const set = (p, s, n, u) => { mph[p] = Math.max(1, Math.min(99, Math.round(s))); if (u) { const k = s / u; code[p] = (k > 0.7 || s > 45 ? 1 : k > 0.42 ? 2 : 3) + (n > 1 ? 0 : 3); } };
  for (const p of want) {
    const by = new Map(); for (const [q] of area.close(p)) for (const [v, x] of on.get(q) || []) by.set(v, [...(by.get(v) || []), ...x]);
    set(p, median([...by.values()].map(x => x.length / x.reduce((a, s) => a + 1 / Math.max(s, 0.5), 0))), by.size, area.usual[p]);
  }
  if (st.signs && now - st.signs.at < 600) for (const p in st.signs.v) set(p, st.signs.v[p], 9, area.fast[p] || 65);
  return { code: code.join(""), mph: [...mph].map(m => String(m).padStart(2, "0")).join("") };
}
