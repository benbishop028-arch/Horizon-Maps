#!/usr/bin/env python3
"""
Adds freshly built search files to the manifest the app reads (manifest.json at the top of the search files' storage).

  manifest.py --old manifest.json --out manifest.json built/pack-x/search-osm.sqlite.gz.json ...

Each argument is the sidecar build_search.py wrote (<file>.json), with "file" (the path in the storage, like
"pack-x/search-osm.sqlite.gz") and "size" (the download size) added by the workflow. An area's entry of the same kind is
replaced; everything else in the old manifest is kept. The credits screen in the app is made from this file, so every
source's licence and exact credit lines are in it.
"""
import argparse, datetime, json, os

ap = argparse.ArgumentParser()
ap.add_argument("--old")
ap.add_argument("--out", required=True)
ap.add_argument("sidecars", nargs="+")
a = ap.parse_args()

m = {"format": 1, "files": []}
if a.old and os.path.exists(a.old) and os.path.getsize(a.old) > 0:
    try: m = json.load(open(a.old, encoding="utf-8"))
    except ValueError: print("The old manifest couldn't be read: starting a new one")
files = {(f["region"], f["kind"]): f for f in m.get("files", [])}
for p in a.sidecars:
    s = json.load(open(p, encoding="utf-8"))
    for k in ("region", "kind", "file", "size", "built", "sources"):
        if k not in s: raise SystemExit(p + ": missing " + k)
    files[(s["region"], s["kind"])] = s
    print("manifest:", s["region"], s["kind"], s["size"] // 1048576, "MB")
m["format"] = 1
m["updated"] = datetime.datetime.utcnow().strftime("%Y-%m-%dT%H:%MZ")
m["files"] = [files[k] for k in sorted(files)]
with open(a.out, "w", encoding="utf-8") as o: json.dump(m, o, ensure_ascii=False, indent=1)
