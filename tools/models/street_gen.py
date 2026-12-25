"""Makes the 3D street furniture in app/src/main/assets/models: the traffic light (signal, signal_lens), the street lamp (lamp,
lamp_lens) and the speed camera (camera). Real sizes in metres. glTF axes: x right, y up, +z towards the driver (the lamp's arm: -z).
The lenses are files of their own, as the app draws them glowing.
Use: python3 tools/models/street_gen.py app/src/main/assets/models"""
import json, math, struct, sys

OUT = sys.argv[1]
sin, cos, pi = math.sin, math.cos, math.pi

class Model:
    def __init__(self): self.parts = {}
    def add(self, colour, verts, tris):
        v, t = self.parts.setdefault(colour, ([], [])); o = len(v); v += verts; t += [i + o for i in tris]
    def ring_surface(self, colour, rings, close=True):
        """rings: lists of (point, normal), all as long as each other; joined in turn."""
        n = len(rings[0]); v = [q for r in rings for q in r]; t = []
        for k in range(len(rings) - 1):
            for i in range(n if close else n - 1):
                a, b = k * n + i, k * n + (i + 1) % n; c, d = a + n, b + n
                t += [a, b, d, a, d, c]
        self.add(colour, v, t)
    def fan(self, colour, pts, nrm):
        self.add(colour, [(p, nrm) for p in pts], [i for k in range(1, len(pts) - 1) for i in (0, k, k + 1)])
    def turned(self, colour, prof, sides, at=(0, 0, 0), axis='y', cap=True):
        """A round shape: prof is (radius, how far along) from one end to the other, smooth unless a pair repeats."""
        def place(r, h, t):
            x, z = r * cos(t), r * sin(t)
            return (at[0] + x, at[1] + h, at[2] + z) if axis == 'y' else (at[0] + x, at[1] + z, at[2] + h)
        for (r0, h0), (r1, h1) in zip(prof, prof[1:]):
            dl = math.hypot(r1 - r0, h1 - h0) or 1; nr, nh = (h1 - h0) / dl, -(r1 - r0) / dl
            def nm(t): return (nr * cos(t), nh, nr * sin(t)) if axis == 'y' else (nr * cos(t), nr * sin(t), nh)
            A = [2 * pi * i / sides for i in range(sides)]
            self.ring_surface(colour, [[(place(r0, h0, t), nm(t)) for t in A], [(place(r1, h1, t), nm(t)) for t in A]])
        if cap and prof[-1][0] > 0.001:
            r, h = prof[-1]; self.fan(colour, [place(r, h, 2 * pi * i / sides) for i in range(sides)], (0, 1, 0) if axis == 'y' else (0, 0, 1))
    def slab(self, colour, w, h, z0, z1, r, at=(0, 0, 0), bevel=0.0, seg=3, face='z', back=True, top=1.0):
        """A box w by h with round corners, from z0 to z1, its front edge softened. face 'y': lying flat, z0..z1 then its height.
        top: how much smaller the front is."""
        def outline(k, inset):
            pts = []
            for cx, cy, a0 in ((1, 1, 0), (-1, 1, 90), (-1, -1, 180), (1, -1, 270)):
                for i in range(seg + 1):
                    t = math.radians(a0 + 90 * i / seg); q = max(r - inset, 0.001)
                    pts.append((((w / 2 - r) * cx + q * cos(t)) * k, ((h / 2 - r) * cy + q * sin(t)) * k, cos(t), sin(t)))
            return pts
        def P(x, y, z): return (at[0] + x, at[1] + y, at[2] + z) if face == 'z' else (at[0] + x, at[1] + z, at[2] - y)
        def N(x, y, z): return (x, y, z) if face == 'z' else (x, z, -y)
        s = 1 if z1 > z0 else -1
        rows = [(z0, 0, 1, 0), (z1 - s * bevel, 0, 1, 0)] + ([(z1, bevel, .35, .94)] if bevel else [])
        rings = [[(P(x, y, z), N(nx * f, ny * f, g * s)) for x, y, nx, ny in outline(1 if i == 0 else top, ins)] for i, (z, ins, f, g) in enumerate(rows)]
        self.ring_surface(colour, rings)
        self.fan(colour, [q[0] for q in rings[-1]], N(0, 0, s))
        if back: self.fan(colour, [q[0] for q in rings[0]], N(0, 0, -s))
    def tube(self, colour, path, radii, sides):
        """A bent tube in the plane x = 0 along path (y, z)."""
        rings = []
        for i, (y, z) in enumerate(path):
            a, b = path[max(i - 1, 0)], path[min(i + 1, len(path) - 1)]; dy, dz = b[0] - a[0], b[1] - a[1]; l = math.hypot(dy, dz); dy /= l; dz /= l
            rings.append([((radii[i] * cos(t), y - dz * radii[i] * sin(t), z + dy * radii[i] * sin(t)), (cos(t), -dz * sin(t), dy * sin(t))) for t in (2 * pi * k / sides for k in range(sides))])
        self.ring_surface(colour, rings)
    def save(self, name):
        lin = lambda h: [round((int(h[i:i + 2], 16) / 255) ** 2.2, 6) for i in (1, 3, 5)] + [1.0]
        blob = b''; views, accs, prims, mats = [], [], [], []; n = 0
        def acc(data, fmt, kind, count, extra):
            nonlocal blob
            while len(blob) % 4: blob += b'\0'
            views.append(dict(buffer=0, byteOffset=len(blob), byteLength=len(data))); blob += data
            accs.append(dict(bufferView=len(views) - 1, componentType=fmt, count=count, type=kind, **extra)); return len(accs) - 1
        for c, (v, t) in self.parts.items():
            pos = [p for p, _ in v]; nr = []
            for _, q in v: l = math.sqrt(sum(x * x for x in q)) or 1; nr.append([x / l for x in q])
            mm = dict(min=[min(p[i] for p in pos) for i in range(3)], max=[max(p[i] for p in pos) for i in range(3)])
            a = acc(b''.join(struct.pack('<3f', *p) for p in pos), 5126, 'VEC3', len(v), mm); b = acc(b''.join(struct.pack('<3f', *q) for q in nr), 5126, 'VEC3', len(v), {})
            i = acc(struct.pack('<%dH' % len(t), *t), 5123, 'SCALAR', len(t), {}); n += len(t) // 3
            prims.append(dict(attributes=dict(POSITION=a, NORMAL=b), indices=i, material=len(mats)))
            mats.append(dict(pbrMetallicRoughness=dict(baseColorFactor=lin(c), metallicFactor=0, roughnessFactor=1), doubleSided=True))
        while len(blob) % 4: blob += b'\0'
        j = dict(asset=dict(version='2.0', generator='Horizon Maps'), scene=0, scenes=[dict(nodes=[0])], nodes=[dict(mesh=0)], meshes=[dict(primitives=prims)], materials=mats, accessors=accs, bufferViews=views, buffers=[dict(byteLength=len(blob))])
        s = json.dumps(j, separators=(',', ':')).encode(); s += b' ' * (-len(s) % 4)
        with open(f'{OUT}/{name}.glb', 'wb') as f:
            f.write(struct.pack('<III', 0x46546C67, 2, 28 + len(s) + len(blob)) + struct.pack('<II', len(s), 0x4E4F534A) + s + struct.pack('<II', len(blob), 0x004E4942) + blob)
        print(name, n, 'triangles')

# ---- the traffic light: a grey post, a black head on a board edged in white, three hooded lamps, a push button box ----
g, l = Model(), Model()
POST, HEAD, DARK, WHITE = '#7E858F', '#1B1D22', '#0E0F12', '#E9ECEF'
g.turned(POST, [(.13, 0), (.13, .10), (.085, .16), (.075, 3.72), (.05, 3.78)], 10, at=(0, 0, -.12))
Y = 2.95
g.slab(WHITE, .80, 1.62, -.045, -.015, .14, at=(0, Y, 0))
g.slab(HEAD, .70, 1.52, -.015, .005, .11, at=(0, Y, 0), back=False)
g.slab(HEAD, .40, 1.26, .005, .17, .07, at=(0, Y, 0), bevel=.03, back=False)
for k, c in ((1, '#FF3B2E'), (0, '#FFB020'), (-1, '#25E08A')):
    y = Y + .39 * k; R = .15
    l.turned(c, [(R - .02, .172), (R * .72, .20), (0.001, .212)], 12, at=(0, y, 0), axis='z', cap=False)
    # the hood: open underneath, reaching out further at the top
    T = [math.radians(a) for a in range(-30, 211, 24)]
    out = lambda t: .19 + .17 * (.5 + .5 * sin(t))
    for q, s in ((R + .012, 1), (R - .006, -1)):
        g.ring_surface(HEAD if s > 0 else DARK, [[((q * cos(t), y + q * sin(t), .165), (s * cos(t), s * sin(t), 0)) for t in T], [((q * cos(t), y + q * sin(t), .165 + out(t)), (s * cos(t), s * sin(t), 0)) for t in T]], close=False)
g.slab('#E8B923', .17, .30, -.05, .05, .03, at=(0, 1.12, 0), bevel=.015, seg=1)
g.save('signal'); l.save('signal_lens')

# ---- the street lamp: a tapered steel column with a wider base, an arm sweeping out over the road, a slim flat head ----
g, l = Model(), Model()
STEEL, FOOT, CAP = '#8A929E', '#6C7480', '#525965'
g.turned(FOOT, [(.17, 0), (.17, .06), (.125, .10), (.12, 1.15), (.085, 1.28)], 10, cap=False)
g.turned(STEEL, [(.085, 1.2), (.06, 5.6)], 10, cap=False)
arc = [(5.6, 0)] + [(5.6 + 1.25 * sin(t), -1.55 * (1 - cos(t))) for t in (pi / 2 * i / 6 for i in range(1, 7))] + [(6.88, -1.95)]
g.tube(STEEL, arc, [.06 - .018 * i / (len(arc) - 1) for i in range(len(arc))], 8)
g.slab(CAP, .36, 1.0, 6.80, 6.95, .14, at=(0, 0, -2.36), bevel=.05, seg=3, face='y', top=.94)
l.slab('#FFF7E0', .26, .74, 6.80, 6.775, .10, at=(0, 0, -2.40), seg=2, face='y', back=False)
g.save('lamp'); l.save('lamp_lens')

# ---- the speed camera: a grey post and a yellow housing with a sloping hood, two lenses and a flash ----
g = Model()
YELLOW, LENS = '#F7C414', '#10141C'
g.turned(POST, [(.16, 0), (.16, .05), (.09, .09), (.085, 2.62)], 10)
g.slab(YELLOW, .58, .82, -.42, .40, .09, at=(0, 3.02, 0), bevel=.03)
g.slab('#D9A90C', .66, .92, 3.44, 3.52, .09, at=(0, 0, -.03), bevel=.03, face='y')
g.slab('#2A2F38', .46, .60, .40, .415, .05, at=(0, 3.0, 0), back=False)
for x, y, r in ((-.10, 3.13, .095), (.12, 3.13, .07)):
    g.turned('#8E96A3', [(r + .022, .41), (r + .022, .455), (r, .455)], 12, at=(x, y, 0), axis='z', cap=False)
    g.turned(LENS, [(r, .44), (r * .6, .462)], 12, at=(x, y, 0), axis='z')
g.slab('#DDE6F2', .34, .15, .415, .43, .03, at=(0, 2.85, 0), seg=2, back=False)
g.save('camera')
