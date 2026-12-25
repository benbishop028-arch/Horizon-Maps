#!/usr/bin/env python3
"""
The app's list of which areas of the world have small files on the storage, and where (PieceAreas.kt). Made again after every build, from
the lists of the areas themselves:

  python3 -I areas.py --kind search|roads --dir DIR --out areas.json.gz [--country FILE]

DIR has a folder for each area with its index.json. --country: a file of lines "pack-france FR". Areas are written with the squares of one
degree they have something in, as runs: the first square (degrees north of the south pole x 360 + degrees east of 180 west) and how many follow.

With --towns DIR2 it also joins the lists of towns of countries that come in several areas (the USA's states, Canada's provinces), so a town
in another state is found: DIR/<area>/main-osm.gz -> DIR2/all-us/<date>/main-osm.gz, and "groups" in the list says which date.
"""
import argparse, collections, datetime, gzip, json, os, sqlite3, sys, tempfile

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "search"))

OLD = {"roads": {"pack-great-britain": "europe-north-west"}}   # one that a bigger area has taken over
MOST = 80_000


def cells(kind, ix):
    out = set()
    if kind == "roads":
        for lv, t, *_ in ix["pieces"]:
            if lv == 2: out.add(t // 1440 // 4 * 360 + t % 1440 // 4)
        # (one part of a continent has some roads from round it too, which don't make those places part of it)
        if "inside" in ix:
            w, s, e, n = ix["inside"]
            out = {c for c in out if s <= c // 360 - 90 < n and w <= c % 360 - 180 < e}
        return out
    per = round(1 / ix["step"])
    sq = [(a, b, s) for a, b, s, *_ in ix["pieces"]] + [(a, b, 10) for a, b, _ in ix.get("near", [])]
    for a, b, s in sq:
        for i in range(a // per, (a + s - 1) // per + 1):
            for j in range(b // per, (b + s - 1) // per + 1): out.add((i + 90) * 360 + (j + 180) % 360)
    return out


def runs(c):
    out = []
    for x in sorted(c):
        if out and out[-1][0] + out[-1][1] + 1 == x and out[-1][1] < 359: out[-1][1] += 1
        else: out.append([x, 0])
    return out


def towns(files, out, cc, built):
    import pieces
    with tempfile.TemporaryDirectory() as tmp:
        all_ = os.path.join(tmp, "all.db"); db = sqlite3.connect(all_); db.executescript(pieces.SCHEMA); meta = None
        for f in files:
            p = os.path.join(tmp, "one.db")
            with gzip.open(f) as z, open(p, "wb") as o: o.write(z.read())
            db.execute("ATTACH ? AS s", (p,))
            meta = meta or dict(db.execute("SELECT k, v FROM s.meta"))
            db.execute("INSERT INTO place(kind,cat,name,area,cell,lat,lon,weight) SELECT kind,cat,name,area,cell,lat,lon,weight FROM s.place WHERE kind <= 2 OR (kind = 6 AND weight > 0)")
            db.execute("INSERT OR IGNORE INTO postcode SELECT * FROM s.postcode"); db.commit(); db.execute("DETACH s"); os.remove(p)
        db.execute("DELETE FROM place WHERE id NOT IN (SELECT id FROM place ORDER BY kind > 2, weight DESC, id LIMIT %d)" % MOST)
        n = db.execute("SELECT count(*) FROM place").fetchone()[0]; db.commit(); db.close()
        d = os.path.join(out, "all-" + cc.lower(), built); os.makedirs(d, exist_ok=True)
        z = pieces.write(os.path.join(d, "main-osm.gz"), all_, meta | {"region": "all-" + cc.lower(), "built": built}, {"place": "1", "postcode": "1"}, pieces.SORT)
        print("all of %s: %d towns and well known places, %.1f MB" % (cc, n, z / 1e6))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--kind", choices=("search", "roads"), required=True); ap.add_argument("--dir", required=True); ap.add_argument("--out", required=True)
    ap.add_argument("--country"); ap.add_argument("--towns"); ap.add_argument("--built", default=datetime.date.today().isoformat())
    o = ap.parse_args()
    cc = dict(l.split() for l in open(o.country) if len(l.split()) == 2) if o.country else {}
    ids = sorted(d for d in os.listdir(o.dir) if os.path.exists(os.path.join(o.dir, d, "index.json")))
    ids = [i for i in ids if OLD.get(o.kind, {}).get(i) not in ids]
    if not ids: sys.exit("No areas at all: the list is left as it is")
    areas = []
    for i in ids:
        with open(os.path.join(o.dir, i, "index.json")) as f: c = cells(o.kind, json.load(f))
        areas.append({"id": i, "cc": cc.get(i, ""), "cells": runs(c)})
    groups = {}
    if o.towns:
        by = collections.defaultdict(list)
        for a in areas:
            f = os.path.join(o.dir, a["id"], "main-osm.gz")
            if a["cc"] and os.path.exists(f): by[a["cc"]].append(f)
        for c, l in sorted(by.items()):
            if len(l) > 1: towns(l, o.towns, c, o.built); groups[c] = o.built
    text = json.dumps({"format": 1, "areas": areas, "groups": groups}, separators=(",", ":")).encode()
    with open(o.out, "wb") as f: f.write(gzip.compress(text, 9, mtime=0))
    print("%d areas, %d squares, %.0f KB to download" % (len(areas), sum(r[1] + 1 for a in areas for r in a["cells"]), os.path.getsize(o.out) / 1e3))


if __name__ == "__main__": main()
