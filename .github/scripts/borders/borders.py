"""Makes borders/<x>/<y>.bin.gz: which state, region or country every bit of the world is in, for the app's "Welcome to Texas".

  python3 borders.py --out DIR [--box W,S,E,N]     (needs pyarrow, shapely and rasterio)

From Overture Maps' boundaries (mostly OpenStreetMap, ODbL). The same files as the towns' (see towns.py), read by Borders.kt; each name is
"US-TX|Texas|Texas": its code, its name there and its name in English, or only "SI||" for a country whose regions aren't said.
"""
import argparse, collections, concurrent.futures as cf, math, os, pickle, re, sys, tempfile, unicodedata
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "towns"))
from towns import N, REL, Z, one

# (countries whose regions are so small that there'd be a message every few minutes: only the country is said. Typically under 45 km across)
SMALL = set("NR MT UM MC SM MO SC BM JE LI IM GU YT BB TV MS PW GG AG CK KY LC VG HK SI DM AD WF VC GD PR RE AS SH CV SG CX MP MU LU TC MK TT BH KN WS VI FO ST ME MQ KM MV JM MD MH".split())

def alphabets(s): return {unicodedata.name(c, "?").split()[0].split("-")[0] for c in s if c.isalpha()}

def tidy(local, en, cc):
    """The name to show: a name in two languages gives the one English uses, if it's one of them."""
    local = re.sub(r"\s*\([^)]*\)", "", local or "").strip(); en = re.sub(r"\s*\([^)]*\)", "", en or "").strip()
    if cc == "PL": local = re.sub(r"^Woj\.? ", "", local)
    parts = [p.strip() for p in re.split(r"\s*/\s*|\s+-\s+", local) if p.strip()]
    if len(parts) > 1: local = en if en in parts or en else parts[0]
    # (Morocco's are written in three alphabets, one after the other. Japanese mixes its own)
    if en and "LATIN" in alphabets(local) and len(alphabets(local)) > 1: local = en
    return local.replace("|", " "), en.replace("|", " ")

def label(cc, code, local, en):
    local, en = tidy(local, en, cc)
    if not local: return cc + "||"
    # (no code on file: its name tells it from the others)
    return "%s|%s|%s" % (code or cc + "-" + local.replace("|", " "), local, en)

def shape_rows(args):
    import numpy as np, pyarrow.compute as pc, pyarrow.dataset as ds, pyarrow.fs as pf, shapely
    path, frag, box, tmp = args
    f = pf.S3FileSystem(anonymous=True, region="us-west-2"); b = pc.field
    q = b("subtype").isin(["region", "country", "dependency"]) & (b("class") == "land")
    if box: q = q & (b("bbox", "xmin") < box[2]) & (b("bbox", "xmax") > box[0]) & (b("bbox", "ymin") < box[3]) & (b("bbox", "ymax") > box[1])
    took = collections.Counter(); d = ds.dataset(path, filesystem=f, format="parquet"); buf = collections.defaultdict(list)
    for t in d.to_batches(columns=["subtype", "country", "region", "names", "geometry"], filter=q, batch_size=200):
        for r in t.to_pylist():
            cc = r["country"] or ""
            # (X.. are disputed areas with no country's code, but Kosovo)
            if len(cc) != 2 or cc[0] == "X" and cc != "XK": continue
            k = int(r["subtype"] == "region")
            if k and cc in SMALL: continue
            n = r["names"] or {}; name = label(cc, r["region"], n.get("primary"), dict(n.get("common") or []).get("en")) if k else cc + "||"
            g = shapely.from_wkb(r["geometry"]); took[cc, k] += 1
            def proj(p):
                la = np.radians(np.clip(p[:, 1], -85, 85)); return np.stack([(p[:, 0] + 180) / 360 * 2 ** Z, (1 - np.log(np.tan(la) + 1 / np.cos(la)) / np.pi) / 2 * 2 ** Z], 1)
            g = shapely.transform(g, proj).simplify(0.35 / N)
            if not g.is_valid: g = shapely.make_valid(g)
            if g.is_empty: continue
            x0, y0, x1, y1 = g.bounds; ar = g.area
            # (cut into columns first, then each into squares: a whole country cut thousands of times over takes for ever)
            for x in range(max(0, math.floor(x0)), min(2 ** Z - 1, math.floor(x1)) + 1):
                col = shapely.clip_by_rect(g, x, y0 - 1, x + 1, y1 + 1)
                if col.is_empty: continue
                _, a, _, z = col.bounds
                for y in range(max(0, math.floor(a)), min(2 ** Z - 1, math.floor(z)) + 1):
                    c = shapely.clip_by_rect(col, x, y, x + 1, y + 1)
                    if not c.is_empty: buf[x, y].append((k, ar, name, shapely.to_wkb(c)))
    for (x, y), l in buf.items():
        with open("%s/%d_%d.%d" % (tmp, x, y, frag), "wb") as o:
            for r in l: pickle.dump(r, o)
    return took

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
    print("%d squares, %.1f MB; %d regions in %d countries, %d countries in all" % (n, mb, sum(v for k, v in took.items() if k[1]), len({k[0] for k in took if k[1]}), len({k[0] for k in took})))
    if n < a.least: sys.exit("::error::Too few squares: not published")
