#!/usr/bin/env python3
"""
Builds the downloadable landmark set for the MapLibre map from the open landmark library at https://landmarks.barrelman.dev
(3D models are CC0; map placement data is (c) OpenStreetMap contributors, ODbL).

For each landmark it writes a compact model file (models/<id>.lm.gz), and for each map tile (zoom 12) a small list of the landmarks in it,
with their outlines (index/12/<x>/<y>.json), plus manifest.json. The app downloads only the tiles and models near the map.

Usage: build_dataset.py OUT_DIR [--glb-dir DIR] [--limit N]
  (models are downloaded into --glb-dir, default OUT_DIR/../glb, and reused if already there)

Model file format (little-endian, then gzip): int32 vertexCount, float32 scale, float32 height, then per vertex (12 bytes):
int16 x,y,z (times scale; axes east, south, up, in metres from the landmark's anchor), int8 nx,ny,nz (normalised), uint8 r,g,b.
Triangles are flat shaded and not indexed. Windows (the library names those parts "window...", "glass") are written as pure blue
(0,0,255), which the app draws as light blue glass.
"""
import gzip, json, math, os, struct, sys, urllib.request
from concurrent.futures import ThreadPoolExecutor
from multiprocessing import Pool
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import glb

BASE = "https://landmarks.barrelman.dev"
ZOOM = 12


def get(url, tries=3):
    for i in range(tries):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "horizon-nav-landmark-build"}), timeout=90) as r: return r.read()
        except Exception:
            if i == tries - 1: raise


def srgb(c):
    c = np.clip(np.asarray(c, dtype=np.float64), 0, 1)
    return np.where(c <= 0.0031308, c * 12.92, 1.055 * np.power(c, 1 / 2.4) - 0.055)


def tile(lon, lat):
    n = 2 ** ZOOM
    x = int((lon + 180.0) / 360.0 * n); y = int((1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * n)
    return x, y


def is_glass(name):
    n = name.lower()
    return n.startswith("window") or "glass" in n


def convert(job):
    a, glb_path, out = job
    try:
        T, names, cols = glb.triangles(glb_path)
        if len(T) == 0: return dict(id=a["id"], err="no triangles")
        # The library bakes each model's authored bearing into the mesh ("Authored bearing (baked)" in its own viewer),
        # so only the published heading (0 for every model today) is applied. glTF axes: x east, y up, z south.
        th = math.radians(a.get("heading", 0)); c, s = math.cos(th), math.sin(th)
        x = T[:, :, 0].copy(); z = T[:, :, 2].copy()
        T[:, :, 0] = x * c - z * s; T[:, :, 2] = x * s + z * c
        T = T[:, :, [0, 2, 1]]                                  # -> east, south, up
        e1 = T[:, 1] - T[:, 0]; e2 = T[:, 2] - T[:, 0]; nn = np.cross(e1, e2); ln = np.linalg.norm(nn, axis=1); ok = ln > 1e-9
        glass = np.array([is_glass(n) for n in names])[ok]
        T = T[ok]; nn = -nn[ok] / ln[ok, None]                  # (the axis swap mirrors the model, so flip the normal)
        C = (srgb(cols[ok]) * 255 + 0.5).astype(np.uint8)
        C[glass] = (0, 0, 255)
        base = T[:, :, 2].min()
        T[:, :, 2] -= min(0.0, base)                            # (nothing below the ground)
        mx = float(np.abs(T).max()); q = mx / 32767.0
        top = float(T[:, :, 2].max())
        V = np.round(T.reshape(-1, 3) / q).astype(np.int16)
        N = np.round(np.repeat(nn, 3, axis=0) * 127).astype(np.int8)
        Cc = np.repeat(C, 3, axis=0)
        rec = np.concatenate([V.view(np.uint8).reshape(-1, 6), N.view(np.uint8).reshape(-1, 3), Cc], axis=1)
        raw = struct.pack("<iff", len(V), q, top) + rec.tobytes()
        gz = gzip.compress(raw, 9, mtime=0)
        open(f"{out}/models/{a['id']}.lm.gz", "wb").write(gz)
        # the outline: the model seen from above, a little wider
        from shapely.geometry import Polygon, MultiPolygon
        from shapely.ops import unary_union
        polys = []
        for tri in T:
            xy = tri[:, :2]; ar = abs((xy[1, 0] - xy[0, 0]) * (xy[2, 1] - xy[0, 1]) - (xy[2, 0] - xy[0, 0]) * (xy[1, 1] - xy[0, 1]))
            if ar > 0.05: polys.append(Polygon(xy))
        try:
            u = unary_union(polys).buffer(4.0, join_style=2).simplify(2.5)
        except Exception:
            from shapely.geometry import MultiPoint
            u = MultiPoint([tuple(p) for p in T.reshape(-1, 3)[:, :2]]).convex_hull.buffer(4.0, join_style=2).simplify(2.5)
        geoms = list(u.geoms) if isinstance(u, MultiPolygon) else [u]
        lon0, lat0 = a["anchor"]; kx = 111320 * math.cos(math.radians(lat0)); ky = 110574
        rings = []
        for g in geoms:
            if g.is_empty: continue
            r = [[round(lon0 + px / kx, 6), round(lat0 - py / ky, 6)] for px, py in g.exterior.coords]
            if len(r) >= 4: rings.append(r)
        return dict(id=a["id"], name=a["name"], lon=lon0, lat=lat0, h=round(top, 1), fp=rings, size=len(gz))
    except Exception as e:
        return dict(id=a["id"], err=repr(e)[:160])


def main():
    args = [x for x in sys.argv[1:] if not x.startswith("--")]
    out = args[0]; opts = sys.argv[1:]
    glb_dir = opts[opts.index("--glb-dir") + 1] if "--glb-dir" in opts else os.path.join(os.path.dirname(os.path.abspath(out)), "glb")
    limit = int(opts[opts.index("--limit") + 1]) if "--limit" in opts else None
    os.makedirs(out + "/models", exist_ok=True); os.makedirs(glb_dir, exist_ok=True)
    latest = json.loads(get(BASE + "/api/v1/latest.json"))
    cat = json.loads(get(BASE + latest["catalogue"]))
    assets = json.loads(get(BASE + cat["assets"]))["assets"]
    if limit: assets = assets[:limit]
    print("library", latest["release"], len(assets), "landmarks", flush=True)

    def fetch(a):
        p = f"{glb_dir}/{a['id']}.glb"
        if not os.path.exists(p) or os.path.getsize(p) == 0:
            open(p, "wb").write(get(BASE + a["lods"]["low"]["url"]))
        return p
    with ThreadPoolExecutor(12) as ex: paths = list(ex.map(fetch, assets))
    with Pool(os.cpu_count() or 2) as pool: res = pool.map(convert, [(a, p, out) for a, p in zip(assets, paths)], chunksize=8)
    bad = [r for r in res if "err" in r]; ok = [r for r in res if "err" not in r]
    print("converted", len(ok), "failed", len(bad), bad[:5], flush=True)
    tiles = {}
    for r in ok:
        x, y = tile(r["lon"], r["lat"]); tiles.setdefault((x, y), []).append(r)
    for (x, y), items in tiles.items():
        os.makedirs(f"{out}/index/{ZOOM}/{x}", exist_ok=True)
        json.dump(items, open(f"{out}/index/{ZOOM}/{x}/{y}.json", "w"), separators=(",", ":"))
    json.dump(dict(version=latest["release"] + "-r2", count=len(ok), zoom=ZOOM, tiles=[f"{x}/{y}" for (x, y) in sorted(tiles)],
                   attribution="3D models: landmarks.barrelman.dev (CC0). Placement data (c) OpenStreetMap contributors, ODbL."),
              open(out + "/manifest.json", "w"), separators=(",", ":"))
    print("tiles", len(tiles), "model MB", sum(r["size"] for r in ok) / 1e6, flush=True)


if __name__ == "__main__":
    main()
