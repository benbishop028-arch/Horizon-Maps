"""Makes the app's extra 3D buildings for the whole world: those OpenStreetMap lacks, mostly in the countryside, traced from satellite photos
(Microsoft, and Google and Esri where they have them), as gathered by Overture Maps. ODbL, like OpenStreetMap.

  python3 buildings.py --release latest                                    (says which is the newest)
  python3 buildings.py --release 2026-12-16.0 --part 1/20 --out folder     (one part of twenty of the world)
  python3 buildings.py --release 2026-12-16.0 --box w,s,e,n --out folder   (only round a place, to try it)
  python3 buildings.py --index lists --out folder                          (joins the parts' lists into index.gz)

One file for each square of the map at zoom 9 (about 50 km a side in Britain): folder/9/x/y.bin, so a phone fetches one or two and keeps them.
  "HZB1", when it was made (seconds, uint32), then the sizes (uint32, 0: nothing there) of the zoom 14 pieces in it, row by row (32 x 32);
  then those pieces, each gzipped, the largest buildings first. A building: how many corners (byte), height in half metres (byte, 0: not
  known), the first corner and then the steps to the next ones (int16 x, y, in 1/4096 of the piece, y down).
Where that would be too big (crowded cities) it is only "HZB2" and when it was made, and the same in smaller files: folder/11/x/y.bin (8 x 8 pieces).
"""
import argparse, collections, concurrent.futures as cf, glob, gzip, math, multiprocessing, os, re, struct, sys, time, urllib.request

BUCKET = "overturemaps-us-west-2"
Z, UNITS = 14, 4096
BIGGEST = 3_000_000   # bytes in a zoom 9 file; more, and it is split
MOST = 4000           # buildings in a piece: the largest are kept
BUSY = 3_000_000      # buildings to go through at a time (memory)
SMALLEST = 15.0   # square metres: smaller ones are sheds and mistakes

def ring(g):
    """The outline of a shape (well-known binary), without its last corner, which is the first again. An area with several parts: the first."""
    bo = "<" if g[0] == 1 else ">"; kind = struct.unpack_from(bo + "I", g, 1)[0]; at = 5
    if kind == 6: at += 9; kind = 3
    if kind != 3: return None
    n = struct.unpack_from(bo + "I", g, at + 4)[0]; c = struct.unpack_from(bo + "%dd" % (2 * n), g, at + 8); p = list(zip(c[::2], c[1::2]))
    return p[:-1] if p and p[0] == p[-1] else p

def tile(lon, lat): return (lon + 180) / 360 * 2 ** Z, (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * 2 ** Z

def building(p, height):
    """[(piece x, piece y, bytes, its size)]: once for each piece it is on (the app cuts each at the edge). Empty when it isn't one worth drawing."""
    if not p or not 3 <= len(p) <= 200: return []
    q = [tile(*c) for c in p]; tx, ty = int(q[0][0]), int(q[0][1]); pts = []
    for a, b in q:
        c = (round((a - tx) * UNITS), round((b - ty) * UNITS))
        if not pts or c != pts[-1]: pts.append(c)
    if len(pts) > 1 and pts[0] == pts[-1]: pts.pop()
    if len(pts) < 3: return []
    twice = sum(pts[i - 1][0] * pts[i][1] - pts[i][0] * pts[i - 1][1] for i in range(len(pts)))
    unit = 40075016.686 * math.cos(math.radians(p[0][1])) / 2 ** Z / UNITS
    m2 = abs(twice) / 2 * unit * unit
    if m2 < SMALLEST: return []
    if twice < 0: pts.reverse()   # (the way round the map's own go)
    if max(abs(v) for c in pts for v in c) > 12000: return []
    h = 0 if height is None or not 0 < height < 120 else max(5, round(height * 2))
    steps = b"".join(struct.pack("<hh", b[0] - a[0], b[1] - a[1]) for a, b in zip(pts, pts[1:])); xs, ys = [c[0] for c in pts], [c[1] for c in pts]
    return [(tx + i, ty + j, bytes((len(pts), h)) + struct.pack("<hh", pts[0][0] - i * UNITS, pts[0][1] - j * UNITS) + steps, m2)
            for i in range(min(xs) // UNITS, (max(xs) - 1) // UNITS + 1) for j in range(min(ys) // UNITS, (max(ys) - 1) // UNITS + 1)]

def largest(l): return sorted(l, key=lambda b: -b[0])[:MOST]

def write(pieces, folder, made):
    """The file (or files) of one zoom 9 square from {(x, y): [(size, bytes)]}, all in it. Returns [(name, bytes long)]."""
    done = {p: gzip.compress(b"".join(b for _, b in largest(l)), 9, mtime=0) for p, l in pieces.items()}; out = []
    def put(z, some):
        side = 2 ** (Z - z); x, y = (v // side for v in next(iter(some))); sizes, body = [0] * side * side, []
        for (a, b), d in sorted(some.items(), key=lambda i: (i[0][1], i[0][0])): sizes[b % side * side + a % side] = len(d); body.append(d)
        save(z, x, y, b"HZB1" + struct.pack("<I%dI" % len(sizes), made, *sizes) + b"".join(body))
    def save(z, x, y, d):
        f = os.path.join(folder, str(z), str(x), "%d.bin" % y); os.makedirs(os.path.dirname(f), exist_ok=True); out.append(("%d/%d/%d" % (z, x, y), len(d)))
        with open(f, "wb") as o: o.write(d)
    if sum(map(len, done.values())) <= BIGGEST: put(9, done); return out
    x, y = next(iter(done)); save(9, x // 32, y // 32, b"HZB2" + struct.pack("<I", made)); parts = collections.defaultdict(dict)
    for (x, y), d in done.items(): parts[(x // 8, y // 8)][(x, y)] = d
    for p in parts.values(): put(11, p)
    return out

def latest():
    t = urllib.request.urlopen("https://%s.s3.amazonaws.com/?list-type=2&prefix=release/&delimiter=/" % BUCKET, timeout=60).read().decode()
    return sorted(re.findall(r"<Prefix>release/([^<]+)/</Prefix>", t))[-1]

def s3():
    import pyarrow.fs as pf
    return pf.S3FileSystem(anonymous=True, region="us-west-2")

def blocks(release):
    """Overture's files, and the blocks of buildings in them: (west, north, east, south as shares of the map; how many; file; block)."""
    import pyarrow.fs as pf, pyarrow.parquet as pq
    fs = s3(); files = [f.path for f in fs.get_file_info(pf.FileSelector("%s/release/%s/theme=buildings/type=building" % (BUCKET, release))) if f.size]
    def look(k):
        m = pq.read_metadata(files[k], filesystem=fs); at = {m.row_group(0).column(i).path_in_schema: i for i in range(m.num_columns)}; out = []
        for g in range(m.num_row_groups):
            r = m.row_group(g); v = lambda n: r.column(at["bbox." + n]).statistics
            a, b = tile(v("xmin").min, min(85, max(-85, v("ymax").max))), tile(v("xmax").max, min(85, max(-85, v("ymin").min)))
            out.append((a[0] / 2 ** Z, a[1] / 2 ** Z, b[0] / 2 ** Z, b[1] / 2 ** Z, r.num_rows, k, g))
        return out
    with cf.ThreadPoolExecutor(16) as ex: return files, [b for l in ex.map(look, range(len(files))) for b in l]

def split(l, z=0, x=0, y=0):
    """The world in squares with not too many buildings each: [(zoom, x, y, how many, blocks)]."""
    s = 1 / 2 ** z; l = [b for b in l if b[0] < (x + 1) * s and b[2] >= x * s and b[1] < (y + 1) * s and b[3] >= y * s]; n = sum(b[4] for b in l)
    if not l: return []
    if z == 9 or z >= 4 and n <= BUSY: return [(z, x, y, n, l)]
    return [u for d in range(4) for u in split(l, z + 1, 2 * x + d % 2, 2 * y + d // 2)]

def square(job):
    """Makes the files of one of those squares. Returns their names and sizes, and how many buildings came from where."""
    (z, x, y, _, l), files, folder = job
    for tries in range(4):
        try: return make(z, x, y, l, files, folder)
        except OSError as e:
            if tries == 3: raise
            print("%d/%d/%d again: %s" % (z, x, y, str(e)[:120]), file=sys.stderr); time.sleep(20 * (tries + 1))

def make(z, x, y, l, files, folder):
    import pyarrow as pa, pyarrow.compute as pc, pyarrow.parquet as pq
    pa.set_cpu_count(1); fs = s3(); k = 2 ** (Z - z); pieces, who = collections.defaultdict(list), collections.Counter(); of = collections.defaultdict(list)
    lon = lambda v: v / 2 ** z * 360 - 180; lat = lambda v: math.degrees(math.atan(math.sinh(math.pi * (1 - 2 * v / 2 ** z)))); W, E, N, S = lon(x), lon(x + 1), lat(y), lat(y + 1)
    for b in l: of[b[5]].append(b[6])
    for f, groups in of.items():
        with pq.ParquetFile(files[f], filesystem=fs, pre_buffer=True) as q:
            for b in q.iter_batches(20000, row_groups=sorted(groups), columns=["geometry", "height", "sources.list.element.dataset", "bbox"], use_threads=False):
                # ("sources" names the outline's own source first)
                d = pc.struct_field(pc.list_element(b.column("sources"), 0), "dataset"); v = lambda n: pc.struct_field(b.column("bbox"), n); m = pc.not_equal(d, "OpenStreetMap")
                for t in (pc.less_equal(v("xmin"), E), pc.greater_equal(v("xmax"), W), pc.less_equal(v("ymin"), N), pc.greater_equal(v("ymax"), S)): m = pc.and_(m, t)
                for g, h, s in zip(*(c.filter(m).to_pylist() for c in (b.column("geometry"), b.column("height"), d))):
                    c = [r for r in building(ring(g), h) if r[0] // k == x and r[1] // k == y]
                    if c: who[s] += 1
                    for r in c:
                        p = pieces[r[:2]]; p.append((r[3], r[2]))
                        if len(p) > 2 * MOST: p[:] = largest(p)
    squares = collections.defaultdict(dict)
    for p, c in pieces.items(): squares[(p[0] // 32, p[1] // 32)][p] = c
    now = int(time.time()); return [i for p in squares.values() for i in write(p, folder, now)], who

def main():
    a = argparse.ArgumentParser()
    for n in ("release", "part", "box", "out", "index"): a.add_argument("--" + n)
    a = a.parse_args(); t = time.time()
    if a.index:
        lines = sorted({l for f in glob.glob(a.index + "/**/*.txt", recursive=True) for l in open(f)}); size = sum(int(l.split()[1]) for l in lines)
        if len(lines) < 10000: sys.exit("::error::Only %d files listed: something is missing" % len(lines))
        with gzip.GzipFile(a.out + "/index.gz", "wb", 9, mtime=0) as o: o.write("".join(lines).encode())
        print("%d files, %.1f GB in all" % (len(lines), size / 1e9)); return
    if a.release == "latest": print(latest()); return
    files, l = blocks(a.release); todo = split(l)
    if a.box:
        w, s, e, n = map(float, a.box.split(",")); (x0, y0), (x1, y1) = ((v / 2 ** Z for v in tile(*c)) for c in ((w, n), (e, s)))
        todo = [u for u in todo if u[1] / 2 ** u[0] <= x1 and (u[1] + 1) / 2 ** u[0] >= x0 and u[2] / 2 ** u[0] <= y1 and (u[2] + 1) / 2 ** u[0] >= y0]
    if a.part:
        # (shared out evenly: the next biggest to whichever part has the least so far)
        i, n = map(int, a.part.split("/")); parts = [[0, k, []] for k in range(n)]
        for u in sorted(todo, key=lambda u: (-u[3], u[:3])): p = min(parts); p[0] += u[3]; p[2].append(u)
        todo = parts[i - 1][2]
    names, who = [], collections.Counter()
    # (the biggest first, so none is left running alone at the end)
    with cf.ProcessPoolExecutor(os.cpu_count(), mp_context=multiprocessing.get_context("spawn")) as ex:
        for k, (m, c) in enumerate(ex.map(square, [(u, files, a.out) for u in sorted(todo, key=lambda u: -u[3])])):
            names += m; who += c
            if k % 20 == 19: print("%d of %d squares, %d s" % (k + 1, len(todo), time.time() - t), file=sys.stderr)
    if not who: sys.exit("::error::No extra buildings found: has Overture changed its files?")
    os.makedirs(a.out, exist_ok=True)
    with open(a.out + "/list.txt", "w") as o: o.writelines("%s %d\n" % n for n in sorted(names))
    print("Overture %s%s: %d buildings gone through, %d extra (%s), %d files, %.1f MB (the largest %.1f MB), %d s" % (a.release, " part " + a.part if a.part else "", sum(u[3] for u in todo),
        sum(who.values()), ", ".join("%s %d" % i for i in who.most_common()), len(names), sum(n[1] for n in names) / 1e6, max(n[1] for n in names) / 1e6, time.time() - t))

if __name__ == "__main__": main()
