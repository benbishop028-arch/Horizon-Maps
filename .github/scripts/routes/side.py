"""
Puts right which side of the road the route files say people drive on.

The route builder looks up each junction's country, and takes "left" when it finds none. A country whose outline isn't whole in the map data
(the USA, France, Spain, the Netherlands: they have parts overseas; Germany or Poland, cut into states) is never found, so its roads all said
left: every roundabout's exits were counted on the wrong side ("second exit" every time), and routes ended across the road from the
destination (gigapus, #761 and #762). Junctions with no country found and outside the countries that drive on the left are set to right.

  python -I side.py --dir w/roads        python -I side.py --tar data/tiles.tar

left.json.gz: outlines of the countries that drive on the left, from Overture Maps' divisions, © OpenStreetMap contributors (ODbL).
Junctions are laid out as in Valhalla 3.x's nodeinfo.h; the app does the same to files already on a device (DriveSide.kt).
"""
import argparse, gzip, json, os, sys
import numpy as np, shapely

HEAD = 272
SIZE = (4.0, 1.0, 0.25)
BIT = np.uint64(1 << 43)


def left_countries():
    with gzip.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "left.json.gz")) as f: return shapely.from_geojson(f.read())


class Left:
    """Quick answers for a whole tile where it's all one or the other."""
    def __init__(self, shape): self.parts = shapely.get_parts(shape); self.tree = shapely.STRtree(self.parts)

    def near(self, box):
        """True or False when the whole box is, else the shapes to look at."""
        b = shapely.box(*box); i = self.tree.query(b, predicate="intersects")
        if not len(i): return False
        if any(shapely.contains(self.parts[k], b) for k in i): return True
        return shapely.union_all(shapely.intersection(self.parts[i], b.buffer(.01)))


def fix(m, base, end, left):
    """Corrects the tile at [base] of the bytes [m]. Returns (junctions, corrected)."""
    if end - base < HEAD or not bytes(m[base + 16:base + 18]) == b"3.": raise SystemExit("not a route file this knows")
    head = np.frombuffer(m[base:base + HEAD].tobytes(), "<u8")
    n = int(head[5] & np.uint64(0x1fffff)); level = int(head[0] & np.uint64(7))
    if level > 2 or not n: return n, 0
    if base + HEAD + 32 * n > end: raise SystemExit("not a route file this knows")
    lon0, lat0 = np.frombuffer(m[base + 8:base + 16].tobytes(), "<f4").astype(float)
    a = np.array(np.frombuffer(m[base + HEAD:base + HEAD + 32 * n].tobytes(), "<u8").reshape(n, 4))
    lost = (((a[:, 1] >> np.uint64(28)) & np.uint64(0xfff)) == 0) & ((a[:, 2] & BIT) == 0)
    if not lost.any(): return n, 0
    s = SIZE[level]; where = left.near((lon0, lat0, lon0 + s, lat0 + s))
    if where is True: return n, 0
    if where is not False:
        w = a[:, 0]; q = lambda x, k: ((x >> np.uint64(k)) & np.uint64(0x3fffff)).astype(float) * 1e-6
        lost &= ~shapely.contains_xy(where, lon0 + q(w, 26), lat0 + q(w, 0))
    a[lost, 2] |= BIT
    m[base + HEAD:base + HEAD + 32 * n] = np.frombuffer(a.astype("<u8").tobytes(), "u1")
    return n, int(lost.sum())


def tar_tiles(m):
    pos = 0
    while pos + 512 <= len(m):
        h = m[pos:pos + 512].tobytes(); name = h[:100].split(b"\0")[0]
        if not name: break
        size = int(h[124:136].strip(b"\0 ") or b"0", 8) if not h[124] & 128 else int.from_bytes(h[125:136], "big")
        if name.endswith(b".gph") and size: yield pos + 512, pos + 512 + size
        pos += 512 + (size + 511) // 512 * 512


def main():
    ap = argparse.ArgumentParser(); ap.add_argument("--dir"); ap.add_argument("--tar"); o = ap.parse_args()
    left = Left(left_countries()); n = c = 0
    if o.tar:
        m = np.memmap(o.tar, "u1", "r+")
        for a, b in tar_tiles(m): x, y = fix(m, a, b, left); n += x; c += y
        m.flush()
    else:
        for d, _, fs in os.walk(o.dir):
            for f in fs:
                if not f.endswith(".gph") or not os.path.getsize(os.path.join(d, f)): continue
                m = np.memmap(os.path.join(d, f), "u1", "r+"); x, y = fix(m, 0, len(m), left); n += x; c += y; m.flush(); del m
    if not n: sys.exit("No junctions found")
    print("Driving side: %d of %d junctions corrected to the right" % (c, n))


if __name__ == "__main__": main()
