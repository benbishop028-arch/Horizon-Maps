"""Makes the live collector's area file (server/traffic/area.json) from the roads and marks here, with each road's usual speed when known.

  python3 area.py [usual.json from map.py]

Run it again whenever roads.txt, marks.txt or the usual speeds change. The pieces are numbered the same way everywhere, and "version"
changes with the roads, so the app never puts new colours on old roads.
"""
import hashlib, json, os, sys
from map import ll, marks
from report import HERE, K, Roads

r, m = Roads(), marks(); n = len(r.len)
u = json.load(open(sys.argv[1])) if len(sys.argv) > 1 else {"usual": [0] * n, "fast": [0] * n}
if len(u["usual"]) != n: sys.exit("The usual speeds are for other roads: run map.py again")
near = lambda p: [round(c, 1) for c in p]
lines = [[c for q in l for c in ll(q)] for l in r.line]
refs = sorted(set(r.ref))
area = dict(name="southampton", box=[-1.65, 50.80, -1.00, 51.27], k=K, version=hashlib.sha256(json.dumps([lines, r.ref, r.two]).encode()).hexdigest()[:10],
    refs=refs, ref=[refs.index(x) for x in r.ref], motorway="".join("1" if k == "motorway" else "0" for k in r.kind), lines=lines,
    two="".join("1" if t else "0" for t in r.two), left=True,   # two: both ways share this line, so each is drawn on its own side; left: they drive on the left
    stops=[c for p, *_ in m["s"] for c in near(p)], junctions=[[*near(p), x] for p, x in m["j"]], usual=u["usual"], fast=u["fast"])
out = os.path.join(HERE, "..", "..", "..", "server", "traffic", "area.json")
json.dump(area, open(out, "w", encoding="utf-8"), separators=(",", ":")); print(n, "pieces,", os.path.getsize(out) // 1024, "KB, version", area["version"])
