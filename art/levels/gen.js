// Builds the flyover pictures for the level card (see LevelPic in ui/NavPage.kt) as SVG files, in the owner's
// "3D soft" style: parts.js (trees, pillars, cars, colours) and pack.js (the first seven scenes) come from the
// owner's own pack; the other scenes are worked out here from each road's line on the ground and its height.
// Every picture is drawn for "keep right / turn right"; the app mirrors it for the left. Cars sit in the middle of
// their road, so the pictures suit countries that drive on either side.
// Run: node gen.js  (writes out/*.svg), then render.sh turns them into the PNGs the app uses.
const fs = require('fs');
const path = require('path');
const here = __dirname;
const src = fs.readFileSync(path.join(here, 'parts.js'), 'utf8') + '\n' + fs.readFileSync(path.join(here, 'pack.js'), 'utf8') +
  '\nmodule.exports = { buildSharedDefs, drawTree, drawBush, drawSignpost, drawPillar, drawCarBack, drawCarSide, SCENARIOS };';
const m = { exports: {} };
new Function('module', src)(m);
const { buildSharedDefs, drawTree, drawBush, drawSignpost, drawPillar, drawCarBack, SCENARIOS } = m.exports;

// ---- geometry ----
const bez = (a, b, c, d) => (t) => {
  const u = 1 - t;
  return [u * u * u * a[0] + 3 * u * u * t * b[0] + 3 * u * t * t * c[0] + t * t * t * d[0],
          u * u * u * a[1] + 3 * u * u * t * b[1] + 3 * u * t * t * c[1] + t * t * t * d[1]];
};
const line = (a, b) => bez(a, [a[0] + (b[0] - a[0]) / 3, a[1] + (b[1] - a[1]) / 3], [a[0] + 2 * (b[0] - a[0]) / 3, a[1] + 2 * (b[1] - a[1]) / 3], b);
const smooth = (t) => t * t * (3 - 2 * t);
/** Height (px) along a road: from h0 at t0 to h1 at t1, eased, flat outside. */
const ramp = (t0, t1, h0, h1) => (t) => h0 + (h1 - h0) * smooth(Math.min(1, Math.max(0, (t - t0) / (t1 - t0))));
const flat = (h) => () => h;
const N = 40;
const pts = (g, h, a = 0, b = 1, lift = 0) => {
  const out = [];
  for (let i = 0; i <= N; i++) { const t = a + (b - a) * i / N; const p = g(t); out.push([p[0], p[1] - h(t) - lift]); }
  return out;
};
const d = (ps) => 'M ' + ps.map((p) => p[0].toFixed(1) + ' ' + p[1].toFixed(1)).join(' L ');

// ---- drawing ----
/** A road at street level (or sunk below it when its height is negative: a cutting with walls). */
function ground(p, g, w = 40, a = 0, b = 1) {
  const ps = pts(g, flat(0), a, b);
  return `
  <path d="${d(ps)}" fill="none" stroke="#c9d3dc" stroke-width="${w + 5}" stroke-linejoin="round" />
  <path d="${d(ps)}" fill="none" stroke="url(#${p}-road-low)" stroke-width="${w}" stroke-linejoin="round" />
  <path d="${d(ps)}" fill="none" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.6" />`;
}
/** A raised road: its shadow on the ground, pillars, the deck's side, the deck. Only the part above [minH] gets pillars. */
function deck(p, g, h, w = 34, a = 0, b = 1, pillarsAt = [0.2, 0.4, 0.6, 0.8, 0.95]) {
  const top = pts(g, h, a, b);
  const side = pts(g, h, a, b, -10);
  const shadow = pts(g, flat(0), a, b).map((q, i) => [q[0] + 0.35 * h(a + (b - a) * i / N), q[1]]);
  let out = `
  <path d="${d(shadow)}" fill="none" stroke="#04211b" stroke-width="${w}" opacity="0.3" stroke-linejoin="round" />`;
  for (const f of pillarsAt) {
    const t = a + (b - a) * f; const hh = h(t);
    if (hh < 14) continue;
    const q = g(t);
    out += drawPillar(p, q[0], q[1] - hh + 8, hh - 8, 9);
  }
  out += `
  <g filter="url(#${p}-shadow-soft)">
    <path d="${d(side)}" fill="none" stroke="url(#${p}-deck-side)" stroke-width="${w}" stroke-linejoin="round" />
    <path d="${d(top)}" fill="none" stroke="#dbe3ea" stroke-width="${w + 5}" stroke-linejoin="round" />
    <path d="${d(top)}" fill="none" stroke="url(#${p}-asphalt)" stroke-width="${w}" stroke-linejoin="round" />
    <path d="${d(top)}" fill="none" stroke="#ffffff" stroke-width="2.2" stroke-dasharray="8 6" opacity="0.85" />
  </g>`;
  return out;
}
/** A road going down into an underpass: a cutting with concrete walls, dark where it goes under. */
function sunk(p, g, h, w = 34, a = 0, b = 1) {
  const rim = pts(g, flat(0), a, b);
  const low = pts(g, h, a, b);
  const id = `${p}-cut-${Math.round(g(0.5)[0])}`;
  return `
  <clipPath id="${id}"><path d="${d(rim)}" fill="none" stroke="#000" stroke-width="${w + 4}" /></clipPath>
  <path d="${d(rim)}" fill="none" stroke="#c9d3dc" stroke-width="${w + 9}" stroke-linejoin="round" />
  <path d="${d(rim)}" fill="none" stroke="url(#${p}-deck-side)" stroke-width="${w + 4}" stroke-linejoin="round" />
  <g clip-path="url(#${id})">
    <path d="${d(low)}" fill="none" stroke="url(#${p}-road-low)" stroke-width="${w}" stroke-linejoin="round" />
    <path d="${d(low)}" fill="none" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.5" />
    ${[0.5, 0.62, 0.74, 0.86].map((t0, k) => `<path d="${d(pts(g, h, t0, Math.min(b, t0 + 0.14)))}" fill="none" stroke="#06140f" stroke-width="${w}" opacity="${(0.12 + 0.1 * k).toFixed(2)}" />`).join('')}
  </g>`;
}
/** The way to go: glowing mint line and a fat arrowhead along the line's last direction. */
function route(p, ps) {
  const n = ps.length; const e = ps[n - 1]; const f = ps[n - 4];
  const ang = Math.atan2(e[1] - f[1], e[0] - f[0]) * 180 / Math.PI;
  const body = ps.slice(0, n - 2);
  return `
  <g filter="url(#${p}-glow-mint)">
    <path d="${d(body)}" fill="none" stroke="url(#${p}-mint)" stroke-width="18" stroke-linecap="round" stroke-linejoin="round" />
    <path d="${d(body)}" fill="none" stroke="#ffffff" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round" opacity="0.45" />
    <path d="M -29 -14 L 0 0 L -29 14 C -25 6, -25 -6, -29 -14 Z" transform="translate(${e[0].toFixed(1)} ${e[1].toFixed(1)}) rotate(${ang.toFixed(1)})"
      fill="url(#${p}-mint)" stroke="#e6fffb" stroke-width="1.2" stroke-linejoin="round" />
  </g>`;
}
const svg = (p, body) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 220" width="400" height="220">
  ${buildSharedDefs(p)}
${body}
</svg>`;

// ---- the scenes (all for the right; mirrored in the app for the left) ----
// Street-level approach from the bottom, the road ahead going on up, and a branch to the right.
const A = line([200, 236], [194, 10]);           // the road ahead (t 0.38 is the fork)
const F = A(0.38);
const BR = bez(F, [232, 128], [296, 120], [384, 116]);  // branch to the right
const BL = bez(F, [168, 128], [104, 120], [16, 116]);   // branch to the left
const on = (g, a, b) => pts(g, flat(0), a, b);
const UP = ramp(0.08, 0.62, 0, 46);
const P4 = [0.3, 0.5, 0.7, 0.9];

const scenes = {};
// Keep right and climb: your branch rises onto a flyover, the road ahead stays below.
scenes['climb'] = (p) => svg(p,
  drawTree(p, 92, 92, 1.1) + drawBush(p, 120, 186, 1) + drawSignpost(p, 150, 172, 1, 1.05) +
  ground(p, A) + deck(p, BR, UP, 34, 0, 1, P4) + drawTree(p, 318, 186, 0.95) + drawBush(p, 262, 190, 0.9) +
  route(p, on(A, 0.0, 0.38).concat(pts(BR, UP, 0, 1))) +
  drawCarBack(p, 199, 206, 'yellow', 0.95, 0));
// Keep right and stay below: the branch on the left climbs away, you carry on at street level.
scenes['stay_below'] = (p) => svg(p,
  drawTree(p, 312, 96, 1.05) + drawBush(p, 290, 186, 1) + drawSignpost(p, 250, 172, -1, 1.05) +
  deck(p, BL, UP, 34, 0, 1, P4) + drawTree(p, 82, 186, 0.95) + drawBush(p, 138, 190, 0.9) +
  ground(p, A) +
  route(p, on(A, 0.0, 0.93)) +
  drawCarBack(p, 199, 206, 'pink', 0.95, 0));
// Up on a flyover (seen from the side, as the owner's "continue up"): keep right and come down the ramp towards you.
const HI = 50;
const DM = line([8, 200], [392, 108]);           // the flyover's line on the ground, left to right, going away
const DF = DM(0.36);
const DR = bez(DF, [190, 186], [250, 206], [392, 212]);  // the ramp, coming down on your right (the near side)
const DL = bez(DF, [196, 128], [236, 84], [262, 22]);    // a ramp coming down on your left (the far side, going away)
const carOnDeck = (p, c) => { const q = DM(0.16); const ang = Math.atan2(DM(0.2)[1] - DM(0.12)[1], DM(0.2)[0] - DM(0.12)[0]) * 180 / Math.PI;
  return `<g transform="translate(${q[0].toFixed(1)} ${(q[1] - HI - 10).toFixed(1)}) rotate(${ang.toFixed(1)})"><g transform="translate(0 0)">${drawCarSideAt(p, c)}</g></g>`; };
const drawCarSideAt = (p, c) => m.exports.drawCarSide(p, 0, 0, c, 0.95, 0, false);
scenes['come_down'] = (p) => svg(p,
  drawTree(p, 60, 120, 1.0) + drawTree(p, 300, 60, 0.9) + drawBush(p, 120, 196, 1) +
  deck(p, DM, flat(HI), 32, 0, 1, [0.08, 0.28, 0.5, 0.72, 0.92]) +
  deck(p, DR, ramp(0.05, 0.85, HI, 0), 32, 0, 1, [0.2, 0.42]) +
  route(p, pts(DM, flat(HI), 0.02, 0.36).concat(pts(DR, ramp(0.05, 0.85, HI, 0), 0, 0.97))) +
  carOnDeck(p, 'blue'));
// Up on a flyover: a ramp goes down on your left (the far side), you keep right and stay up.
scenes['stay_up'] = (p) => svg(p,
  drawTree(p, 60, 120, 1.0) + drawTree(p, 360, 186, 0.95) + drawBush(p, 160, 196, 1) +
  deck(p, DL, ramp(0.05, 0.85, HI, 0), 32, 0, 1, [0.2, 0.42]) +
  deck(p, DM, flat(HI), 32, 0, 1, [0.08, 0.28, 0.5, 0.72, 0.92]) +
  route(p, pts(DM, flat(HI), 0.02, 0.97)) +
  carOnDeck(p, 'coral'));
// Keep right and go down into the underpass, under the cross street; the road ahead stays at street level.
const DOWN = ramp(0.08, 0.5, 0, -18);
function crossStreet(p, y, w, holes) {
  // a street across the top; where a cutting goes under it, its front edge is a bridge with the dark tunnel below
  let out = `
  <rect x="0" y="${y}" width="400" height="${w}" fill="url(#${p}-road-low)" />
  <line x1="0" y1="${y}" x2="400" y2="${y}" stroke="#d4dce3" stroke-width="3" />
  <line x1="0" y1="${y + w}" x2="400" y2="${y + w}" stroke="#b5c0ca" stroke-width="3" />
  <line x1="0" y1="${y + w / 2}" x2="400" y2="${y + w / 2}" stroke="#ffffff" stroke-width="2" stroke-dasharray="9 7" opacity="0.6" />`;
  for (const [x0, x1] of holes) out += `
  <rect x="${x0}" y="${y + w}" width="${x1 - x0}" height="16" fill="#081a17" opacity="0.75" />
  <rect x="${x0 - 4}" y="${y + w - 1}" width="${x1 - x0 + 8}" height="8" rx="2" fill="url(#${p}-deck-side)" />
  <line x1="${x0 - 4}" y1="${y + w}" x2="${x1 + 4}" y2="${y + w}" stroke="url(#${p}-curb)" stroke-width="3.5" stroke-linecap="round" />`;
  return out;
}
const BRU = bez(F, [232, 128], [300, 112], [372, 70]);  // to the right, under the cross street
const BLU = bez(F, [168, 128], [100, 112], [28, 70]);
scenes['underpass'] = (p) => svg(p,
  drawTree(p, 92, 132, 1.1) + drawBush(p, 120, 186, 1) + drawTree(p, 330, 192, 0.9) +
  ground(p, A) + sunk(p, BRU, DOWN) +
  route(p, on(A, 0.0, 0.38).concat(pts(BRU, DOWN, 0, 0.9))) +
  crossStreet(p, 34, 34, [[336, 392]]) + drawTree(p, 60, 20, 0.8) +
  drawCarBack(p, 199, 206, 'lavender', 0.95, 0));
// Keep right at street level; the branch on the left goes down into the underpass.
scenes['stay_above'] = (p) => svg(p,
  drawTree(p, 312, 132, 1.05) + drawBush(p, 290, 186, 1) + drawTree(p, 70, 192, 0.9) +
  sunk(p, BLU, DOWN) + ground(p, A) +
  route(p, on(A, 0.0, 0.8)) +
  crossStreet(p, 34, 34, [[8, 64]]) + drawTree(p, 340, 20, 0.8) +
  drawCarBack(p, 199, 206, 'mint', 0.95, 0));

// The owner's seven: 01 turn under, 02 turn under two, 03 (left, the app mirrors 01 instead), 04 continue up, 05 (mirror),
// 06 pass under then turn, 07 (mirror). Kept as drawn.
const fromPack = { turn_under: 0, turn_under_many: 1, continue_up: 3, cross_under: 5 };
// Pass under two flyovers, then turn: the owner's 06 with 02's diagonal flyover laid over it.
function crossMany(p) {
  const s6 = SCENARIOS[5].buildSvg(p);
  const s2 = SCENARIOS[1].buildSvg(p + 'x');
  // the diagonal flyover of 02 (its pillars and deck), from its "Paso elevado diagonal" comment to the vegetation
  const m2 = s2.match(/<!-- 6\. Pilares del paso elevado diagonal[\s\S]*?(?=<!-- 8\.)/);
  const defs2 = s2.match(/<defs>[\s\S]*?<\/defs>/)[0];
  const extra = m2 ? m2[0] : '';
  return s6.replace('</defs>', '</defs>\n' + defs2).replace(/(<!-- [0-9]+\. Vegetaci)/, extra + '\n  $1');
}

const outDir = path.join(here, 'out');
fs.mkdirSync(outDir, { recursive: true });
for (const [name, f] of Object.entries(scenes)) fs.writeFileSync(path.join(outDir, name + '.svg'), f('lv' + name.replace(/_/g, '')));
for (const [name, i] of Object.entries(fromPack)) fs.writeFileSync(path.join(outDir, name + '.svg'), SCENARIOS[i].buildSvg('lv' + name.replace(/_/g, '')));
fs.writeFileSync(path.join(outDir, 'cross_under_many.svg'), crossMany('lvcrossmany'));
console.log(fs.readdirSync(outDir).join(' '));
