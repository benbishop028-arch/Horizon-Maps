#!/usr/bin/env python3
"""
The postcodes found in OpenStreetMap, for "extras only" runs (a full build makes the same list with the house numbers):
each postcode at the middle of the points and buildings that carry it, written as the pack's postcodes.tsv
(key \t display \t lat \t lon, sorted by key).

Usage: osm_postcodes.py <exported .geojsonseq of nwr/addr:postcode> <out postcodes.tsv>
"""
import json, sys

pcs = {}
with open(sys.argv[1], encoding="utf-8") as f:
    for line in f:
        line = line.strip().lstrip("\x1e")
        if not line:
            continue
        try:
            ft = json.loads(line)
        except Exception:
            continue
        pc = ((ft.get("properties") or {}).get("addr:postcode") or "").replace("\t", " ").strip().upper()
        g = ft.get("geometry") or {}
        c = g.get("coordinates")
        if not pc or not c:
            continue
        if g.get("type") == "Point":
            p = (c[1], c[0])
        elif g.get("type") == "Polygon":
            r = c[0]
            k = len(r) - 1 if len(r) > 1 else 1
            p = (sum(q[1] for q in r[:k]) / k, sum(q[0] for q in r[:k]) / k)
        else:
            continue
        a = pcs.setdefault(pc, [0.0, 0.0, 0])
        a[0] += p[0]; a[1] += p[1]; a[2] += 1
lines = sorted((pc.replace(" ", "").lower(), pc) for pc in pcs)
with open(sys.argv[2], "w", encoding="utf-8") as o:
    for key, pc in sorted(lines, key=lambda x: x[0].encode("utf-8")):
        a = pcs[pc]
        o.write("%s\t%s\t%.5f\t%.5f\n" % (key, pc, a[0] / a[2], a[1] / a[2]))
print("OpenStreetMap postcodes:", len(pcs))
