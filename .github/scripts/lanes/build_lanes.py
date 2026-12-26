#!/usr/bin/env python3
"""
One area's lane data for the map's painted lanes, from the roads build_lanes.sh picked out of OpenStreetMap.

Two files: <tag>-<date>.bin, the roads in blocks of 5 x 5 of the app's lane squares (0.1 x 0.15 degrees, about 11 km), each packed on its
own so a phone fetches only the blocks round it; and <tag>-<date>.idx, where each block is in it. A road is in every block it passes
through. A block's lines are what the app saves on the phone (LaneShapes.save / load in the app), so keep the two the same.
"""
import argparse, datetime, gzip, json, math, os, re, struct

SQ_LAT, SQ_LON, N = 0.02, 0.03, 5
BIG = {"motorway", "motorway_link", "trunk", "trunk_link", "primary"}
COUNTED = {"primary_link", "secondary", "secondary_link", "tertiary", "tertiary_link"}       # only with a lane count
ROUND = {"secondary", "tertiary", "unclassified", "residential"}
CARRIES = {"trunk", "primary", "secondary", "tertiary", "unclassified", "residential", "living_street", "service"}   # roads a crossing or line is on


def fast(v):
    t = (v or "").strip().lower()
    if not t: return -1
    if any(x in t for x in ("national", "nsl", "motorway")) or t == "none": return 1
    if any(x in t for x in ("urban", "zone")) or t in ("walk", "living_street"): return 0
    m = re.search(r"[0-9]+", t)
    if not m: return -1
    return 1 if float(m.group()) * (1.609 if "mph" in t else 1) >= 63 else 0


def clean(t): return re.sub(r"[|\n\r]", " ", t or "").strip()
def num(t):
    try: return int((t or "").split(";")[0].strip())
    except ValueError: return None
def squares(pts): return {(math.floor(y / SQ_LAT), math.floor(x / SQ_LON)) for x, y in pts}


def point(i, t, c):
    k = {"crossing": "_crossing", "give_way": "_giveway", "stop": "_stop"}.get(t.get("highway"))
    if not k: return None
    if k == "_crossing" and not (t.get("crossing") in ("zebra", "uncontrolled", "marked") or t.get("crossing_ref") == "zebra"): return None
    d = t.get("direction", "")
    return "-%d|%s|-1|0|%.6f,%.6f|0|%s||||0|-1" % (i, k, c[0], c[1], d if d in ("forward", "backward") else "")


SHUT = {"bus:lanes": ("designated",), "psv:lanes": ("designated",), "access:lanes": ("no", "private"), "vehicle:lanes": ("no",), "motor_vehicle:lanes": ("no",)}


def more(t, n, one, rev):
    """
    "x", the lanes each way (0 not known) and what the outside ones are, as LaneShapes.moreOf in the app. In the place that says 1 for a
    roundabout, where the app's older versions take anything else for "no roundabout".
    """
    middle = not one and ((num(t.get("lanes:both_ways")) or 0) > 0 or t.get("centre_turn_lane") == "yes" or "turn:lanes:both_ways" in t)

    def shut(way):
        f, listed = 4 if middle else 0, False
        for k, bad in SHUT.items():
            l = [x.strip() for x in t.get(k + way, "").split("|")]
            if len(l) < 2: continue
            listed |= k in ("bus:lanes", "psv:lanes")
            f |= (l[0] in bad) | (l[-1] in bad) << 1
        if not listed and (any((num(t.get(k + w)) or 0) > 0 for k in ("lanes:bus", "lanes:psv") for w in ("", way)) or
                           any(t.get(k) == "lane" for k in ("busway", "busway:left", "busway:right", "busway:both"))): f |= 3
        return f
    n = n if n and n > 0 else 0
    if one:
        f = shut("")
        return "x%d,0,%d,0" % (n, f & 4 | (f & 1) << 1 | f >> 1 & 1 if rev else f)
    a, b = max(num(t.get("lanes:forward")) or 0, 0), max(num(t.get("lanes:backward")) or 0, 0)
    if not middle:
        if not a and not b and n % 2 == 0: a = b = n // 2
        elif not a and 0 < b < n: a = n - b
        elif not b and 0 < a < n: b = n - a
    return "x%d,%d,%d,%d" % (a, b, shut(":forward"), shut(":backward"))


def road(i, t, pts, on_point):
    hw = t.get("highway", "")
    if t.get("tunnel", "no") != "no" or len(pts) < 2: return None
    rnd = t.get("junction") in ("roundabout", "circular")
    if not (hw in BIG or (hw in COUNTED and "lanes" in t) or (rnd and hw in ROUND) or (hw in CARRIES and on_point)): return None
    ow = t.get("oneway", "")
    rev = ow == "-1"
    one = ow in ("yes", "1", "true") or rev or rnd or (ow != "no" and (hw == "motorway" or hw.endswith("_link")))
    turn = (t.get("turn:lanes") or ("" if one else t.get("turn:lanes:forward", ""))).strip()
    back = "" if one else t.get("turn:lanes:backward", "").strip()
    if rev:
        pts = pts[::-1]
        if turn: turn = "|".join(turn.split("|")[::-1])
    n = num(t.get("lanes"))
    return "%d|%s|%d|%d|%s|%d|%s|%s|%s|%s|%s|%d" % (i, hw, n if n and n > 0 else -1, one, ";".join("%.6f,%.6f" % tuple(p) for p in pts),
        t.get("bridge", "no") != "no", clean(t.get("ref")), clean(t.get("name")), clean(turn.replace("|", "/")), clean(back.replace("|", "/")), "1" if rnd else more(t, n, one, rev), fast(t.get("maxspeed")))


def rows(path):
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.strip("\x1e\n ")
            if not line: continue
            o = json.loads(line)
            yield o["properties"], o["geometry"]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--in", dest="src", required=True); ap.add_argument("--tag", required=True); ap.add_argument("--out", required=True)
    a = ap.parse_args()
    blocks, marks, count = {}, set(), 0

    def add(line, pts):
        nonlocal count
        count += 1
        for b in {(s[0] // N, s[1] // N) for s in squares(pts)}: blocks.setdefault(b, []).append(line)
    for t, g in rows(a.src):
        if g["type"] == "Point":
            c = g["coordinates"]
            l = point(t["@id"], t, c)
            if l: marks.add((round(c[0], 7), round(c[1], 7))); add(l, [c])
    for t, g in rows(a.src):
        if g["type"] == "LineString":
            c = g["coordinates"]
            l = road(t["@id"], t, c, any((round(x, 7), round(y, 7)) in marks for x, y in c))
            if l: add(l, c)
    if not blocks:
        # (noted all the same, so the list knows this area was looked at)
        os.makedirs(a.out, exist_ok=True)
        json.dump({"tag": a.tag, "file": "", "built": datetime.date.today().strftime("%Y%m%d"), "size": 0, "box": [0, 0, -1, -1]}, open(os.path.join(a.out, a.tag + ".json"), "w"))
        print("%s: no roads with lanes here" % a.tag); return
    day = datetime.date.today().strftime("%Y%m%d")
    # (the time too: a file is never replaced by a different one of the same name, or a phone's copy of its .idx would no longer fit it)
    base = "%s-%s" % (a.tag, datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d%H%M"))
    os.makedirs(a.out, exist_ok=True)
    index, at = {}, 0
    with open(os.path.join(a.out, base + ".bin"), "wb") as f:
        for b in sorted(blocks):
            z = gzip.compress("\n".join(blocks[b]).encode("utf-8"), 9, mtime=0)
            f.write(z); index["%d_%d" % b] = [at, len(z)]; at += len(z)
    with open(os.path.join(a.out, base + ".idx"), "wb") as f:
        f.write(gzip.compress(json.dumps({"format": 1, "blocks": index}, separators=(",", ":")).encode(), 9, mtime=0))
    la = [b[0] for b in blocks]; lo = [b[1] for b in blocks]
    info = {"tag": a.tag, "file": base, "built": day, "size": at, "roads": count,
            "box": [min(la), min(lo), max(la), max(lo)]}
    with open(os.path.join(a.out, a.tag + ".json"), "w") as f: json.dump(info, f)
    big = max(v[1] for v in index.values())
    print("%s: %d roads and marks, %d blocks, %.1f MB, largest block %d KB" % (a.tag, count, len(index), at / 1e6, big // 1024))


if __name__ == "__main__": main()
