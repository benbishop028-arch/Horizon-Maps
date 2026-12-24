"""
Packs the roads-only route files for the app's storage, so a phone with nothing downloaded can fetch just the pieces a trip needs
(SEARCH_ROUTES_PLAN.md, part B; the app's side is RoadPieces.kt). Then checks what was packed: real trips are planned with only the
pieces the app would fetch, unpacked from the very files to be published, and compared with the same trips on every piece.
It fails, so nothing is published, when too many differ.

A trip in the list may also have its time and distance in an earlier build that was checked (seconds, km): most must still be close to it.

  python3 -I pieces.py --config roads.json --trips trips/europe.json --region europe --built 2026-12-24 --out DIR
"""
import argparse, concurrent.futures, gzip, json, multiprocessing, os, sys, tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import roads_test as rt

LOCAL = 2       # km of local roads round each end: the same as RoadPieces.LOCAL_KM
ENOUGH = 0.95   # how many of the trips must come out the same


def pack(job):
    src, dst = job
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(src, "rb") as f: b = f.read()
    z = gzip.compress(b, 9, mtime=0)
    with open(dst, "wb") as f: f.write(z)
    return len(z), len(b)


def trip(job):
    name, a, b, cfg, out, tmp = job
    os.dup2(2, 1)   # (the engine's own messages, kept out of the report)
    allp = rt.pieces(cfg["mjolnir"]["tile_dir"]); use = rt.wanted(allp, a, b, LOCAL)
    with tempfile.TemporaryDirectory(dir=tmp) as d:
        for k in use:
            p = os.path.join(d, rt.path_of(*k)); os.makedirs(os.path.dirname(p), exist_ok=True)
            with gzip.open(os.path.join(out, rt.path_of(*k) + ".gz")) as f, open(p, "wb") as g: g.write(f.read())
        few = rt.ask(rt.actor_for(cfg, d), a, b, "auto")
    return name, rt.ask(rt.actor_for(cfg), a, b, "auto"), few, use


def main():
    ap = argparse.ArgumentParser()
    for x in ("--config", "--trips", "--region", "--built", "--out"): ap.add_argument(x, required=True)
    o = ap.parse_args()
    cfg = json.load(open(o.config)); P = rt.pieces(cfg["mjolnir"]["tile_dir"])
    keys = sorted(P); T = json.load(open(o.trips))
    ctx = multiprocessing.get_context("spawn")
    with concurrent.futures.ProcessPoolExecutor(os.cpu_count(), mp_context=ctx) as x, tempfile.TemporaryDirectory() as tmp:
        size = dict(zip(keys, x.map(pack, [(P[k][0], os.path.join(o.out, rt.path_of(*k) + ".gz")) for k in keys], chunksize=8)))
        R = list(x.map(trip, [(t[0], t[1], t[2], cfg, o.out, tmp) for t in T]))
    # the engine's settings: the app puts in its own folders
    c = json.loads(json.dumps(cfg))
    for k in ("tile_extract", "traffic_extract", "admin", "timezone", "landmarks", "transit_dir", "transit_feeds_dir", "tile_dir"): c["mjolnir"].pop(k, None)
    c["loki"]["use_connectivity"] = False
    json.dump({"format": 1, "region": o.region, "built": o.built, "config": c, "pieces": [[lv, t, *size[lv, t]] for lv, t in keys]},
              open(os.path.join(o.out, "index.json"), "w"), separators=(",", ":"))
    mb = lambda ks: sum(size[k][0] for k in ks) / 1e6
    print("%s, built %s: %d pieces, %.0f MB (main roads %.0f, middling %.0f, local %.0f), biggest %.1f MB, list %.0f KB\n" % (
        o.region, o.built, len(keys), mb(keys), *(mb([k for k in keys if k[0] == l]) for l in (0, 1, 2)), max(v[0] for v in size.values()) / 1e6,
        os.path.getsize(os.path.join(o.out, "index.json")) / 1e3))
    good = 0
    for name, whole, few, use in R:
        ok = "error" not in whole and rt.near(whole, few); good += ok
        if not ok: print("- %s: %s with every piece, %s with only its own" % (name, *("%d min, %.1f km" % (x["s"] / 60, x["km"]) if "s" in x else x["error"] for x in (whole, few))))
    dl = sorted(mb(r[3]) for r in R)
    print("- %d of %d trips the same with only their own pieces; a first trip downloads %.0f to %.0f MB, half of them under %.0f" % (good, len(R), dl[0], dl[-1], dl[len(dl) // 2]))
    if good < min(ENOUGH * len(R), len(R) - 1): sys.exit("Too many trips came out differently: not published")
    was = [(t, r[1]) for t, r in zip(T, R) if len(t) > 3]
    off = [(t, w) for t, w in was if "error" in w or not rt.near({"s": t[3][0], "km": t[3][1]}, w, 0.05)]
    for t, w in off: print("- %s: %d min, %.1f km before, now %s" % (t[0], t[3][0] / 60, t[3][1], w.get("error") or "%d min, %.1f km" % (w["s"] / 60, w["km"])))
    if was: print("- %d of %d trips are close to an earlier build that was checked" % (len(was) - len(off), len(was)))
    if len(off) > 0.15 * len(was): sys.exit("Too many trips have changed since the build that was checked: not published")


if __name__ == "__main__": main()
