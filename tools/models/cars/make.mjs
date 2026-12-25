// Makes the extra 3D cars in app/src/main/assets/models from cars.mjs (the shapes are all worked out there: nobody else's models).
// Each car is two files, as the app's other cars: car_body_<name>.glb, the part your colour replaces, and car_parts_<name>.glb.
// The shapes are made finely, then thinned out to about [TRIANGLES], so they are light enough for a slow head unit.
// Use: npm i three@0.170.0 meshoptimizer@1.3.0, then: node tools/models/cars/make.mjs app/src/main/assets/models
import { writeFileSync } from 'fs';
import * as T from 'three';
import { MeshoptSimplifier as S } from 'meshoptimizer';
import { CARS } from './cars.mjs';
await S.ready;
const OUT = process.argv[2], TRIANGLES = 4200;
// how long each is on the map, in metres (near the app's other cars, whatever the real one is, so none is too small or too big to see well)
const LONG = { city: 4.1, lorry: 5.0, racer: 5.0, roadster: 4.5 };
// body, glass, dark, rims, red lights, white lights, trim, cream, amber (screen colours)
const COLOURS = ['#F4F5F7', '#16202F', '#17191D', '#B4BBC5', '#F02A2A', '#F2F6FF', '#2A2E35', '#EFEBE0', '#FFB020'];
const linear = h => [1, 3, 5].map(i => Math.pow(parseInt(h.substr(i, 2), 16) / 255, 2.2));

function thin(car) {
  // one mesh with its corners shared, except where two colours or a hard edge meet
  const at = new Map(), P = [], N = [], M = [], I = [];
  for (const m in car.g) for (const g of car.g[m]) {
    const p = g.attributes.position, q = g.attributes.normal;
    for (let t = 0; t < p.count; t += 3) {
      const tri = [];
      for (let k = t; k < t + 3; k++) {
        const v = [p.getX(k), p.getY(k), p.getZ(k)].map(x => Math.round(x * 5000) / 5000), n = [q.getX(k), q.getY(k), q.getZ(k)];
        const key = m + '|' + v + '|' + n.map(x => Math.round(x * 20));
        let i = at.get(key); if (i === undefined) { i = M.length; at.set(key, i); P.push(...v); N.push(...n); M.push(+m) } tri.push(i);
      }
      if (new Set(tri).size === 3) I.push(...tri);
    }
  }
  const pos = new Float32Array(P), nrm = new Float32Array(N), idx = new Uint32Array(I);
  // (hard edges may be thinned too, but not the borders between two colours)
  const mats = new Map(), where = i => P[i * 3] + '|' + P[i * 3 + 1] + '|' + P[i * 3 + 2];
  M.forEach((m, i) => { const w = where(i); mats.set(w, mats.has(w) && mats.get(w) !== m ? -1 : m) });
  const keep = Uint8Array.from(M, (_, i) => mats.get(where(i)) === -1 ? 2 : 0);
  const [out] = S.simplifyWithAttributes(idx, pos, 3, nrm, 3, [.25, .25, .25], keep, TRIANGLES * 3, .03, ['Permissive', 'Prune']);
  return { pos, nrm, M, idx: out };
}

function glb(mesh, wanted, k) {
  const bufs = [], views = [], accs = [], prims = [], mats = []; let off = 0;
  const put = (arr, type, comp, count, extra = {}) => { const b = Buffer.from(arr.buffer, arr.byteOffset, arr.byteLength), pad = (4 - b.length % 4) % 4; bufs.push(b, Buffer.alloc(pad));
    views.push({ buffer: 0, byteOffset: off, byteLength: b.length }); off += b.length + pad; accs.push({ bufferView: views.length - 1, componentType: comp, count, type, ...extra }); return accs.length - 1 };
  for (const m of wanted) {
    const map = new Map(), p = [], n = [], ix = [];
    for (let t = 0; t < mesh.idx.length; t += 3) { if (mesh.M[mesh.idx[t]] !== m) continue;
      for (let j = 0; j < 3; j++) { const v = mesh.idx[t + j]; let i = map.get(v);
        if (i === undefined) { i = map.size; map.set(v, i); for (let a = 0; a < 3; a++) { p.push(mesh.pos[v * 3 + a] * k); n.push(mesh.nrm[v * 3 + a]) } } ix.push(i) } }
    if (!ix.length) continue;
    const min = [0, 1, 2].map(a => Math.min(...p.filter((_, i) => i % 3 === a))), max = [0, 1, 2].map(a => Math.max(...p.filter((_, i) => i % 3 === a)));
    prims.push({ attributes: { POSITION: put(new Float32Array(p), 'VEC3', 5126, p.length / 3, { min, max }), NORMAL: put(new Float32Array(n), 'VEC3', 5126, n.length / 3) }, indices: put(new Uint16Array(ix), 'SCALAR', 5123, ix.length), material: mats.length });
    mats.push({ pbrMetallicRoughness: { baseColorFactor: [...linear(COLOURS[m]), 1], metallicFactor: 0, roughnessFactor: .55 }, doubleSided: true });
  }
  let j = Buffer.from(JSON.stringify({ asset: { version: '2.0', generator: 'Horizon Maps' }, scene: 0, scenes: [{ nodes: [0] }], nodes: [{ mesh: 0 }], meshes: [{ primitives: prims }], materials: mats, accessors: accs, bufferViews: views, buffers: [{ byteLength: off }] }));
  j = Buffer.concat([j, Buffer.alloc((4 - j.length % 4) % 4, 32)]);
  const head = Buffer.alloc(20), bh = Buffer.alloc(8); head.writeUInt32LE(0x46546C67, 0); head.writeUInt32LE(2, 4); head.writeUInt32LE(28 + j.length + off, 8); head.writeUInt32LE(j.length, 12); head.writeUInt32LE(0x4E4F534A, 16);
  bh.writeUInt32LE(off, 0); bh.writeUInt32LE(0x004E4942, 4);
  return Buffer.concat([head, j, bh, ...bufs]);
}

for (const name in CARS) {
  const m = thin(CARS[name]()); let z0 = 9, z1 = -9, verts = new Set(m.idx).size;
  for (const i of m.idx) { z0 = Math.min(z0, m.pos[i * 3 + 2]); z1 = Math.max(z1, m.pos[i * 3 + 2]) }
  const k = (LONG[name] ?? 4.75) / (z1 - z0), a = glb(m, [0], k), b = glb(m, [1, 2, 3, 4, 5, 6, 7, 8], k);
  writeFileSync(`${OUT}/car_body_${name}.glb`, a); writeFileSync(`${OUT}/car_parts_${name}.glb`, b);
  console.log(name, 'triangles', m.idx.length / 3, 'corners', verts, 'long', (z1 - z0).toFixed(2), 'scale', k.toFixed(2), 'KB', Math.round((a.length + b.length) / 1024));
}
