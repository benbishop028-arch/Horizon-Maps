"""Makes cameras/averages.json.gz: every average speed check in the world, from OpenStreetMap (ODbL), for the app's warnings.

  python3 averages.py --out averages.json.gz [--had old.json.gz] [--from answer.json ...]

Read by RouteExtras.kt (AvgList): {"zones": [[id, name, limit as mapped, [lat, lon, ...] where it starts, [lat, lon, ...] where it ends], ...]}, places in 1/100000
degree. It stops without writing anything when the map servers don't answer or far fewer checks than last time come back.
"""
import argparse, gzip, json, sys
from cameras import ask

# (each has some: a strip with none looks the same as a server that didn't answer properly)
STRIPS = (-180, 3, 10, 20, 180)
LEAST = 500

def question(w, e):
    return '[out:json][timeout:240];rel["enforcement"="average_speed"](-60,%d,80,%d)->.r;.r out body;node(r.r);out skel qt;' % (w, e)

def zones(elements):
    at = {e["id"]: (round(e["lat"] * 1e5), round(e["lon"] * 1e5)) for e in elements if e["type"] == "node" and "lat" in e}
    out = {}
    for e in elements:
        if e["type"] != "relation": continue
        p = {"from": [], "to": [], "": []}
        for m in e.get("members", []):
            if m["type"] == "node" and m["ref"] in at: p[m["role"] if m.get("role") in ("from", "to") else ""] += at[m["ref"]]
        s, d, t = p["from"] or p[""], p["to"] or p[""], e.get("tags", {})
        if s and d: out[e["id"]] = [e["id"], t.get("name", ""), t.get("maxspeed", ""), s, d]
    return [out[k] for k in sorted(out)]

if __name__ == "__main__":
    p = argparse.ArgumentParser(); p.add_argument("--out", required=True); p.add_argument("--had"); p.add_argument("--from", dest="src", nargs="*"); p.add_argument("--least", type=int, default=LEAST); a = p.parse_args()
    l = zones([e for f in a.src for e in json.load(open(f))["elements"]] if a.src else [e for w, x in zip(STRIPS, STRIPS[1:]) for e in ask(w, x, question=question)])
    n = len(json.load(gzip.open(a.had))["zones"]) if a.had else 0
    if len(l) < a.least or len(l) < 0.8 * n: sys.exit("::error::Only %d average speed checks, and %d last time: not published" % (len(l), n))
    z = gzip.compress(json.dumps({"zones": l}, ensure_ascii=False, separators=(",", ":")).encode(), 9, mtime=0)
    with open(a.out, "wb") as f: f.write(z)
    print("%d average speed checks (%d last time), %d KB" % (len(l), n, len(z) // 1024))
