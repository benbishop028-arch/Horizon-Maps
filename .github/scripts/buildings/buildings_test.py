# Run: python3 .github/scripts/buildings/buildings_test.py
import gzip, struct, tempfile, unittest
import buildings
from buildings import Boxes, areas, bounds, building, corner, extent, near, outlines, ring, split, tile, write
SQ = [(-1.778, 50.891), (-1.7778, 50.891), (-1.7778, 50.8911), (-1.778, 50.8911)]
def wkb(p): p = p + p[:1]; return struct.pack("<BIII", 1, 3, 1, len(p)) + b"".join(struct.pack("<dd", *c) for c in p)
def corners(b): return b[0], b[1], struct.unpack("<%dh" % (2 * b[0]), b[2:])
class T(unittest.TestCase):
    def test_shape(self):
        self.assertEqual(ring(wkb(SQ)), SQ); self.assertEqual(ring(struct.pack("<BII", 1, 6, 1) + wkb(SQ)), SQ); self.assertIsNone(ring(struct.pack("<BIdd", 1, 1, 0, 0)))
    def test_building(self):
        (x, y, b, m2), = building(SQ, 7.2); self.assertEqual((x, y), (8111, int(tile(*SQ[0])[1]))); n, h, c = corners(b); self.assertEqual((n, h), (4, 14))
        P = [(sum(c[0:i + 2:2]), sum(c[1:i + 2:2])) for i in range(0, 8, 2)]; self.assertGreater(sum(P[i - 1][0] * P[i][1] - P[i][0] * P[i - 1][1] for i in range(4)), 0)
        self.assertEqual(building(SQ, None)[0][2][1], 0)
        self.assertEqual(sorted(P), sorted((lambda c: [(sum(c[0:i + 2:2]), sum(c[1:i + 2:2])) for i in range(0, 8, 2)])(corners(building(SQ[::-1], None)[0][2])[2])))
    def test_not_worth_drawing(self):
        self.assertFalse(building([(0, 0), (0.00001, 0), (0.00001, 0.00001)], 3)); self.assertFalse(building(SQ[:2], 3)); self.assertFalse(building(None, 3))
    def test_across_an_edge(self):
        e = 8111 / 16384 * 360 - 180; l = building([(e - 0.0002, 50.891), (e + 0.0002, 50.891), (e + 0.0002, 50.8911), (e - 0.0002, 50.8911)], 3); self.assertEqual([r[0] for r in l], [8110, 8111])
        a, b = (corners(r[2])[2] for r in l); self.assertEqual((a[0] - b[0], a[1:2] + a[2:]), (4096, b[1:2] + b[2:]))
    def test_file(self):
        (x, y, b, m2), = building(SQ, 3)
        with tempfile.TemporaryDirectory() as d:
            self.assertEqual(len(write({(x, y): [(9, b), (9, b)], (x // 32 * 32, y // 32 * 32): [(9, b)]}, d, 1000)), 1); f = open("%s/9/%d/%d.bin" % (d, x // 32, y // 32), "rb").read()
        self.assertEqual(f[:8], b"HZB1" + struct.pack("<I", 1000)); s = struct.unpack("<1024I", f[8:4104]); i = y % 32 * 32 + x % 32
        self.assertEqual(gzip.decompress(f[4104 + sum(s[:i]):4104 + sum(s[:i + 1])]), b + b); self.assertEqual(len(f), 4104 + sum(s))
    def test_too_big_is_split_and_the_largest_kept(self):
        old = buildings.BIGGEST, buildings.MOST; buildings.BIGGEST, buildings.MOST = 60, 2
        try:
            with tempfile.TemporaryDirectory() as d:
                l = write({(32, 64): [(1, b"small"), (9, b"large"), (5, b"middle")], (63, 95): [(1, b"x")], (33, 64): [(1, b"y")]}, d, 1000)
                self.assertEqual(sorted(n for n, _ in l), ["11/4/8", "11/7/11", "9/1/2"]); self.assertEqual(open(d + "/9/1/2.bin", "rb").read(), b"HZB2" + struct.pack("<I", 1000))
                f = open(d + "/11/4/8.bin", "rb").read(); s = struct.unpack("<64I", f[8:264]); self.assertEqual(gzip.decompress(f[264:264 + s[0]]), b"largemiddle"); self.assertEqual(gzip.decompress(f[264 + s[0]:]), b"y")
        finally: buildings.BIGGEST, buildings.MOST = old
    def test_world_is_shared_out(self):
        l = [(i / 64, 0.3, (i + 1) / 64 - 1e-9, 0.3, 1_000_000, 0, i) for i in range(64)]; u = split(l)
        self.assertTrue(all(n <= buildings.BUSY for _, _, _, n, _ in u)); self.assertEqual({b[6] for x in u for b in x[4]}, set(range(64)))
    def test_national_grid(self):
        self.assertEqual([corner(a) for a in ("SU", "TQ", "NT", "HP", "SV", "OV")], [(400000, 100000), (500000, 100000), (300000, 600000), (400000, 1200000), (0, 0), (500000, 500000)])
        self.assertEqual(areas((10, 50, 11, 51), ["SU"]), [])
        self.assertTrue(near((24, 55, 25, 56), "Lithuania's GRPK")); self.assertIsNone(near((24, 55, 25, 56), "Ordnance Survey"))
        w, s, e, n = bounds(9, 253, 171); self.assertTrue(w < -1.8 < e and s < 50.9 < n)
    def test_shapefile(self):
        def rec(*rings):
            p = [c for r in rings for c in r]; at = [sum(map(len, rings[:i])) for i in range(len(rings))]; b = extent(p)
            d = struct.pack("<i4d2i", 5, *b, len(rings), len(p)) + struct.pack("<%di" % len(at), *at) + b"".join(struct.pack("<dd", *c) for c in p); return struct.pack(">ii", 1, len(d) // 2) + d
        out = [(0, 0), (0, 10), (10, 10), (10, 0), (0, 0)]; hole = [(3, 3), (6, 3), (6, 6), (3, 6), (3, 3)]; far = [(x + 900, y) for x, y in out]
        f = b" " * 100 + rec(out, hole) + rec(far); self.assertEqual(outlines(f, (0, 0, 100, 100)), [out[:-1]]); self.assertEqual(len(outlines(f, (0, 0, 1000, 100))), 2)
    def test_same_place(self):
        b = Boxes(); b.add(extent(SQ)); m = lambda dx, dy=0: [(x + dx, y + dy) for x, y in SQ]
        self.assertTrue(b.same(extent(m(0.00005)), m(0.00005))); self.assertFalse(b.same(extent(m(0.00025)), m(0.00025)))
        # (a terrace askew: a house beside it is in its box, but not in it)
        t = [(-1.779, 50.890), (-1.77895, 50.88995), (-1.7769, 50.8919), (-1.77695, 50.89195)]; c = Boxes(); c.add(extent(m(0.0006, -0.0008))); self.assertFalse(c.same(extent(t), t)); self.assertTrue(c.same(extent(t)))
unittest.main()
