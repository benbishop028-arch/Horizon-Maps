#!/usr/bin/env python3
"""
Updates the list of lane files the app reads: index.py --old old.json --plan plan.txt --out index.json --gone gone.txt <area>.json ...
plan.txt is what plan.py says for "all": the list is complete once every one of those areas is in it.
gone.txt gets the names of the files no longer listed, to delete from the storage.
"""
import argparse, json

ap = argparse.ArgumentParser()
ap.add_argument("--old"); ap.add_argument("--plan", required=True); ap.add_argument("--out", required=True); ap.add_argument("--gone", required=True); ap.add_argument("infos", nargs="+")
a = ap.parse_args()
try: areas = {x["tag"]: x for x in json.load(open(a.old, encoding="utf-8"))["areas"]}
except (OSError, ValueError, KeyError, TypeError): areas = {}
gone = []
for f in a.infos:
    n = json.load(open(f, encoding="utf-8"))
    o = areas.get(n["tag"])
    if o and o["file"] and o["file"] != n["file"]: gone.append(o["file"])
    areas[n["tag"]] = {k: n[k] for k in ("tag", "file", "built", "size", "box")}
# "complete": every area is here, so a place with no lanes listed really has none (until then the app asks elsewhere for it)
missing = [x["tag"] for x in json.loads(open(a.plan).read().split("=", 1)[1]) if x["tag"] not in areas]
out = {"format": 1, "source": "© OpenStreetMap contributors", "licence": "ODbL 1.0, https://opendatacommons.org/licenses/odbl/1-0/",
       "complete": not missing, "areas": [areas[t] for t in sorted(areas)]}
json.dump(out, open(a.out, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
open(a.gone, "w").write("".join(g + "\n" for g in gone))
print("%d areas, %.0f MB in all" % (len(areas), sum(x["size"] for x in areas.values()) / 1e6))
if missing: print("Still missing: " + ", ".join(missing))
