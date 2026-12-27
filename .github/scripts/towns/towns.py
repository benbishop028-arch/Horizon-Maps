"""Makes towns/<x>/<y>.bin.gz: which town every bit of the world is in, for the app's "Town or district after the road name".

  python3 towns.py --out DIR [--box W,S,E,N]     (needs pyarrow, shapely and rasterio)

From Overture Maps' boundaries (mostly OpenStreetMap, ODbL). One file for each zoom 8 map square, read by Towns.kt: "HTWN", a version
byte (1), the number of names (2 bytes), each name (2 bytes of length, UTF-8), then 2048 rows from north to south, each as runs of
squares from west to east: how many (varint) and which name (varint, 0 for none).
"""
import argparse, collections, concurrent.futures as cf, functools, gzip, math, os, pickle, re, struct, sys, tempfile

REL = "overturemaps-us-west-2/release/2026-12-16.0/theme=divisions/type=division_area"
Z, N = 8, 2048
# (out in the country these are in no town, and the county's name says little)
NO_COUNTY = {"US", "CA"}
# (small places with no towns or counties on file: their next size up, a parish or a municipality)
REGIONS = set("PR TT BZ GD BQ BM KY VI AG AD MC LI SM KN VG TC MT MU BB LC VC DM JM MV SC".split())
TIDY = [(re.compile(r"^(The )?((London|Royal|Metropolitan) )?(Royal )?(Borough|City) of ", re.I), {"GB", "ZA"}), (re.compile(r" (Metropolitan|Local|District) Municipality$", re.I), {"ZA"}), (re.compile(r" Kommune$"), {"DK"})]

def tidy(name, cc):
    for r, where in TIDY:
        if cc in where: name = r.sub("", name)
    # (a zone that is only a number tells you nothing)
    return "" if name.strip().isdigit() else name.strip()

def tx(lon): return (lon + 180) / 360 * 2 ** Z
def ty(lat): r = math.radians(max(-85, min(85, lat))); return (1 - math.log(math.tan(r) + 1 / math.cos(r)) / math.pi) / 2 * 2 ** Z

def varint(n):
    o = bytearray()
    while n > 127: o.append(n & 127 | 128); n >>= 7
    o.append(n); return bytes(o)

def pack(names, rows):
    """[rows]: for each row, (how many, which name) runs."""
    o = bytearray(b"HTWN\x01") + struct.pack(">H", len(names))
    for n in names: b = n.encode()[:200].decode("utf-8", "ignore").encode(); o += struct.pack(">H", len(b)) + b
    for r in rows:
        for many, which in r: o += varint(many) + varint(which)
    return gzip.compress(bytes(o), 9, mtime=0)

def runs(row):
    import numpy as np
    at = np.concatenate(([0], np.flatnonzero(row[1:] != row[:-1]) + 1, [len(row)]))
    return [(int(b - a), int(row[a])) for a, b in zip(at, at[1:])]

def square(x, y, shapes):
    """[shapes]: (county first then towns, the smallest last; name, the shape in map squares)."""
    from rasterio.features import rasterize
    from rasterio.transform import Affine
    ids = {}; todo = [(g, ids.setdefault(n, len(ids) + 1)) for _, _, n, g in sorted(shapes, key=lambda s: (s[0], -s[1]))]
    a = rasterize(todo, (N, N), 0, transform=Affine(1 / N, 0, x, 0, 1 / N, y), dtype="uint16")
    if not a.any(): return None
    # (only the names that ended up showing)
    import numpy as np
    seen = [int(i) for i in np.unique(a) if i]; new = np.zeros(len(ids) + 1, "uint16"); new[seen] = range(1, len(seen) + 1); by = {i: n for n, i in ids.items()}
    return pack([by[i] for i in seen], [runs(r) for r in new[a]])

def one(job):
    import shapely
    out, tmp, x, ys = job; done = 0; size = 0
    for y in ys:
        sh = []
        with open("%s/%d_%d" % (tmp, x, y), "rb") as f:
            while True:
                try: k, ar, n, w = pickle.load(f); sh.append((k, ar, n, shapely.from_wkb(w)))
                except EOFError: break
        b = square(x, y, sh)
        if b:
            os.makedirs("%s/%d" % (out, x), exist_ok=True)
            with open("%s/%d/%d.bin.gz" % (out, x, y), "wb") as f: f.write(b)
            done += 1; size += len(b)
    return done, size

def shape_rows(args):
    """One file's boundaries, cut into map squares."""
    import numpy as np, pyarrow.compute as pc, pyarrow.dataset as ds, pyarrow.fs as pf, shapely
    path, frag, box, tmp = args
    f = pf.S3FileSystem(anonymous=True, region="us-west-2"); b = pc.field
    q = (b("subtype").isin(["locality", "county"]) | (b("subtype") == "region") & b("country").isin(sorted(REGIONS))) & (b("class") == "land")
    if box: q = q & (b("bbox", "xmin") < box[2]) & (b("bbox", "xmax") > box[0]) & (b("bbox", "ymin") < box[3]) & (b("bbox", "ymax") > box[1])
    took = collections.Counter()
    d = ds.dataset(path, filesystem=f, format="parquet"); buf = collections.defaultdict(list)
    def flush():
        for (x, y), l in buf.items():
            with open("%s/%d_%d.%d" % (tmp, x, y, frag), "ab") as o:
                for r in l: pickle.dump(r, o)
        buf.clear()
    pend = 0
    for t in d.to_batches(columns=["subtype", "country", "names", "geometry"], filter=q, batch_size=2000):
        for r in t.to_pylist():
            cc = r["country"]; name = tidy(((r["names"] or {}).get("primary") or ""), cc)
            if not name or (r["subtype"] == "county" and cc in NO_COUNTY): continue
            g = shapely.from_wkb(r["geometry"]); took[cc, r["subtype"]] += 1
            def proj(p):
                la = np.radians(np.clip(p[:, 1], -85, 85)); return np.stack([(p[:, 0] + 180) / 360 * 2 ** Z, (1 - np.log(np.tan(la) + 1 / np.cos(la)) / np.pi) / 2 * 2 ** Z], 1)
            g = shapely.transform(g, proj).simplify(0.35 / N)
            if not g.is_valid: g = shapely.make_valid(g)
            if g.is_empty: continue
            x0, y0, x1, y1 = g.bounds; ar = g.area; k = {"region": -1, "county": 0}.get(r["subtype"], 1)
            many = math.floor(x1) > math.floor(x0) or math.floor(y1) > math.floor(y0)
            for x in range(max(0, math.floor(x0)), min(2 ** Z - 1, math.floor(x1)) + 1):
                for y in range(max(0, math.floor(y0)), min(2 ** Z - 1, math.floor(y1)) + 1):
                    c = shapely.clip_by_rect(g, x, y, x + 1, y + 1) if many else g
                    if not c.is_empty: buf[x, y].append((k, ar, name, shapely.to_wkb(c))); pend += 1
            if pend > 20000: flush(); pend = 0
    flush(); return took

if __name__ == "__main__":
    p = argparse.ArgumentParser(); p.add_argument("--out", required=True); p.add_argument("--box"); p.add_argument("--least", type=int, default=0); a = p.parse_args()
    import pyarrow.fs as pf
    box = [float(v) for v in a.box.split(",")] if a.box else None
    files = [i.path for i in pf.S3FileSystem(anonymous=True, region="us-west-2").get_file_info(pf.FileSelector(REL)) if i.path.endswith(".parquet")]
    with tempfile.TemporaryDirectory(dir=os.path.dirname(os.path.abspath(a.out))) as tmp, cf.ProcessPoolExecutor(4) as ex:
        took = sum(ex.map(shape_rows, [(f, i, box, tmp) for i, f in enumerate(files)]), collections.Counter())
        by = collections.defaultdict(set)
        for n in sorted(os.listdir(tmp)):
            sq = n.split(".")[0]; x, y = map(int, sq.split("_")); by[x].add(y)
            with open("%s/%s" % (tmp, sq), "ab") as o, open("%s/%s" % (tmp, n), "rb") as i: o.write(i.read())
            os.remove("%s/%s" % (tmp, n))
        r = list(ex.map(one, [(a.out, tmp, x, sorted(ys)) for x, ys in by.items()]))
    n = sum(i[0] for i in r); mb = sum(i[1] for i in r) / 2 ** 20
    print("%d squares, %.1f MB; %d towns and %d counties in %d countries" % (n, mb, sum(v for k, v in took.items() if k[1] == "locality"), sum(v for k, v in took.items() if k[1] == "county"), len({k[0] for k in took})))
    if n < a.least: sys.exit("::error::Too few squares: not published")
