"""Makes app/src/main/assets/models/arrow.glb: a navigation chevron (tip forward, notched back) with rounded ends, a dark rim round
its foot and a light, softly bevelled top. glTF axes: x right, y up, -z forward. Colours are copied from an existing arrow file.
Use: python3 tools/models/arrow_gen.py <out.glb> <existing arrow.glb to copy the colours from>"""
import json, math, struct, sys

OUT = sys.argv[1]

# outline (x right, f forward), clockwise seen from above, with a rounding radius per corner
TIP, WING, NOTCH = (0.0, 0.56), 0.52, (0.0, -0.10)
# (chunkier and a little bigger in its disc: wider wings, a shallower notch, all 15 percent larger)
SCALE = 1.15
# (a narrower angle: the back points closer together, the same length; a rounder tip)
corners = [((0.0, 0.60), 0.27), ((0.49, -0.29), 0.09), ((0.40, -0.45), 0.08), ((0.0, -0.18), 0.16), ((-0.40, -0.45), 0.08), ((-0.49, -0.29), 0.09)]
corners = [((x * SCALE, y * SCALE), r * SCALE) for (x, y), r in corners]

def sub(a, b): return (a[0] - b[0], a[1] - b[1])
def add(a, b): return (a[0] + b[0], a[1] + b[1])
def mul(a, k): return (a[0] * k, a[1] * k)
def norm(a): l = math.hypot(*a); return (a[0] / l, a[1] / l)

def rounded(cs, segs=7):
    pts = []
    n = len(cs)
    for i in range(n):
        p, r = cs[i]; a = cs[i - 1][0]; b = cs[(i + 1) % n][0]
        da = norm(sub(a, p)); db = norm(sub(b, p))
        s = add(p, mul(da, r)); e = add(p, mul(db, r))
        for k in range(segs + 1):
            t = k / segs
            # quadratic curve from s to e, pulled towards the corner
            q = add(add(mul(s, (1 - t) ** 2), mul(p, 2 * t * (1 - t))), mul(e, t * t))
            pts.append(q)
    return pts

outline = rounded(corners)
N = len(outline)

def area(poly):
    return sum(poly[i][0] * poly[(i + 1) % len(poly)][1] - poly[(i + 1) % len(poly)][0] * poly[i][1] for i in range(len(poly))) / 2
ccw = area(outline) > 0

def normals2(poly):
    """Outward unit normal at each vertex (average of its two edges)."""
    out = []
    n = len(poly)
    for i in range(n):
        a = poly[i - 1]; p = poly[i]; b = poly[(i + 1) % n]
        e1 = norm(sub(p, a)); e2 = norm(sub(b, p))
        n1 = (e1[1], -e1[0]) if ccw else (-e1[1], e1[0])
        n2 = (e2[1], -e2[0]) if ccw else (-e2[1], e2[0])
        m = norm(add(n1, n2))
        out.append(m)
    return out

nrm2 = normals2(outline)

def inset(poly, d):
    out = []
    n = len(poly)
    for i in range(n):
        a = poly[i - 1]; p = poly[i]; b = poly[(i + 1) % n]
        e1 = norm(sub(p, a)); e2 = norm(sub(b, p))
        n1 = (e1[1], -e1[0]) if ccw else (-e1[1], e1[0])
        n2 = (e2[1], -e2[0]) if ccw else (-e2[1], e2[0])
        m = norm(add(n1, n2))
        c = max(0.35, n1[0] * m[0] + n1[1] * m[1])
        out.append(sub(p, mul(m, d / c)))
    return out

# heights: the dark rim from the ground to RIM, then the light bevel rising and rounding over to the flat top
# (taller than before, so it reads as a solid block)
RIM, H1, H2, TOP = 0.0, 0.115, 0.26, 0.32
rings = [(0.0, 0.0), (0.0, H1), (0.035, H2 - 0.05), (0.075, H2 + 0.018), (0.115, TOP)]
# (each ring: how far in, how high; the normals go from straight out to straight up through the bevel)
tilt = [0.0, 0.0, 0.35, 0.7, 1.0]

def emit(verts, nrms):
    pass

def xyz(p2, h): return (p2[0], h, -p2[1])

dark = {"pos": [], "nrm": [], "idx": []}
light = {"pos": [], "nrm": [], "idx": []}

def ring_pts(k):
    """The outline moved in by the ring's distance: the sharp corners moved in (exact for straight sides), then rounded again with
    a radius smaller by as much at the outward corners and larger at the inward one (so the rings never cross themselves)."""
    d = rings[k][0]
    if d <= 0: return outline
    sharp = [p for p, _ in corners]
    moved = inset(sharp, d)
    out = []
    n = len(corners)
    for i in range(n):
        a = sharp[i - 1]; p = sharp[i]; b = sharp[(i + 1) % n]
        cr = (p[0] - a[0]) * (b[1] - p[1]) - (p[1] - a[1]) * (b[0] - p[0])
        convex = (cr < 0) != ccw
        r = corners[i][1]
        out.append((moved[i], max(0.012, r - d * 1.1) if convex else r + d * 0.6))
    return rounded(out)

def add_ring_strip(g, k0, k1, t0, t1):
    r0 = ring_pts(k0); r1 = ring_pts(k1)
    base = len(g["pos"])
    for (r, k, t) in ((r0, k0, t0), (r1, k1, t1)):
        for i in range(N):
            g["pos"].append(xyz(r[i], rings[k][1]))
            hx, hz = nrm2[i][0] * math.cos(t * math.pi / 2), nrm2[i][1] * math.cos(t * math.pi / 2)
            v = (hx, math.sin(t * math.pi / 2), -hz)
            l = math.sqrt(sum(c * c for c in v)); g["nrm"].append(tuple(c / l for c in v))
    for i in range(N):
        j = (i + 1) % N
        a, b, c, d = base + i, base + j, base + N + j, base + N + i
        g["idx"] += [a, b, c, a, c, d]

# the dark rim round the foot (straight up walls)
add_ring_strip(dark, 0, 1, 0.0, 0.0)
# the bevel, in the light colour
add_ring_strip(light, 1, 2, 0.0, tilt[2])
add_ring_strip(light, 2, 3, tilt[2], tilt[3])
add_ring_strip(light, 3, 4, tilt[3], 1.0)

def earclip(poly):
    idx = list(range(len(poly)))
    tris = []
    def cross(o, a, b): return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
    sign = 1 if area(poly) > 0 else -1
    guard = 0
    while len(idx) > 3 and guard < 10000:
        guard += 1
        n = len(idx)
        for k in range(n):
            i0, i1, i2 = idx[k - 1], idx[k], idx[(k + 1) % n]
            a, b, c = poly[i0], poly[i1], poly[i2]
            if cross(a, b, c) * sign <= 1e-12: continue
            if any(cross(a, b, poly[m]) * sign > 0 and cross(b, c, poly[m]) * sign > 0 and cross(c, a, poly[m]) * sign > 0
                   for m in idx if m not in (i0, i1, i2)): continue
            tris.append((i0, i1, i2)); idx.pop(k); break
        else:
            # (no ear: a point in a straight line or doubled; dropped)
            k = min(range(n), key=lambda k: abs(cross(poly[idx[k - 1]], poly[idx[k]], poly[idx[(k + 1) % n]])))
            idx.pop(k)
    tris.append(tuple(idx))
    return tris

top = ring_pts(4)
base = len(light["pos"])
for p in top: light["pos"].append(xyz(p, TOP)); light["nrm"].append((0.0, 1.0, 0.0))
for t in earclip(top): light["idx"] += [base + t[0], base + t[1], base + t[2]]
# the underside (dark)
base = len(dark["pos"])
for p in outline: dark["pos"].append(xyz(p, 0.0)); dark["nrm"].append((0.0, -1.0, 0.0))
for t in earclip(outline): dark["idx"] += [base + t[0], base + t[2], base + t[1]]

old = sys.argv[2]
b = open(old, 'rb').read(); l0 = struct.unpack('<I', b[12:16])[0]; oj = json.loads(b[20:20 + l0])

binary = bytearray(); views = []; accs = []
def put(data, fmt, target):
    while len(binary) % 4: binary.append(0)
    off = len(binary); binary.extend(struct.pack('<' + fmt * (len(data)), *data))
    views.append({"buffer": 0, "byteOffset": off, "byteLength": len(binary) - off, "target": target})
    return len(views) - 1
prims = []
for g, mat in ((dark, 0), (light, 1)):
    flat = [c for p in g["pos"] for c in p]
    v = put(flat, 'f', 34962)
    mn = [min(p[k] for p in g["pos"]) for k in range(3)]; mx = [max(p[k] for p in g["pos"]) for k in range(3)]
    accs.append({"bufferView": v, "componentType": 5126, "count": len(g["pos"]), "type": "VEC3", "min": mn, "max": mx}); pa = len(accs) - 1
    v = put([c for p in g["nrm"] for c in p], 'f', 34962)
    accs.append({"bufferView": v, "componentType": 5126, "count": len(g["nrm"]), "type": "VEC3"}); na = len(accs) - 1
    v = put(g["idx"], 'H', 34963)
    accs.append({"bufferView": v, "componentType": 5123, "count": len(g["idx"]), "type": "SCALAR"}); ia = len(accs) - 1
    prims.append({"attributes": {"POSITION": pa, "NORMAL": na}, "indices": ia, "material": mat})
while len(binary) % 4: binary.append(0)
j = {"asset": {"version": "2.0", "generator": "Horizon Maps"}, "scene": 0, "scenes": [{"nodes": [0]}], "nodes": [{"mesh": 0}],
     "meshes": [{"primitives": prims}], "materials": oj["materials"], "buffers": [{"byteLength": len(binary)}],
     "bufferViews": views, "accessors": accs}
js = json.dumps(j, separators=(',', ':')).encode()
while len(js) % 4: js += b' '
glb = struct.pack('<III', 0x46546C67, 2, 12 + 8 + len(js) + 8 + len(binary)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(binary), 0x004E4942) + bytes(binary)
open(OUT, 'wb').write(glb)
print("verts", len(dark["pos"]) + len(light["pos"]), "tris", (len(dark["idx"]) + len(light["idx"])) // 3, "bytes", len(glb))
