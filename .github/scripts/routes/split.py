"""
The areas the road files are built in ("Build road files"). Europe and Asia are too big to build in one go on GitHub's machines (the working
files fill the disk, and the build takes longer than the six hours allowed), so each is built as a few parts that overlap: a trip across
borders is planned with a part that has both its ends. The app needs to know nothing about this: it uses the smallest area with all the
stops (RoadPieces.kt).

Each part is a box: west, south, east, north, in whole degrees. It is built with MARGIN degrees more all round, so a trip near the edge can
still use the roads just outside; only places inside the box count as in the area.

  python3 -I split.py --plan "all"               what to build, for the workflow (GITHUB_OUTPUT lines)
  python3 -I split.py --box europe-north         the box to cut out, margin included, for osmium
  python3 -I split.py --inside europe-north      the box itself ("" for an area built whole)
"""
import argparse, json, sys

WHOLE = ["australia-oceania", "central-america", "south-america", "russia", "africa", "north-america"]
PARTS = {
    "asia": {
        "asia-west": (25, -12, 98, 56),             # Turkey's neighbours to India and Bangladesh
        "asia-east": (87, -13, 155, 56),            # Bangladesh to Japan and Indonesia
    },
    "europe": {
        "europe-north-west": (-12, 43, 15, 61),     # Britain, Ireland, France, the Low Countries, Germany, the Alps
        "europe-south-west": (-32, 32, 13, 52),     # Spain, Portugal (with Madeira and the Azores), France, Switzerland, Italy down to Rome, southern England
        "europe-central": (5, 43, 25, 59),          # Germany, Poland, Czechia, Austria, Hungary, northern Italy, Denmark
        "europe-south-east": (6, 34, 30, 50),       # Italy, Austria, the Balkans, Greece, Hungary, Romania, southern Germany, Istanbul
        "europe-east": (20, 34, 52, 53),            # Turkey, Greece, Bulgaria, Romania, Ukraine, Moldova, the Caucasus
        "europe-north": (-25, 53, 42, 82),          # Scandinavia, Finland, the Baltics, Iceland, Scotland, northern Germany and Poland
    },
}
MARGIN = 1


def parent(area): return next((c for c, p in PARTS.items() if area in p), None)


def inside(area): c = parent(area); return PARTS[c][area] if c else None


def box(area):
    w, s, e, n = inside(area)
    return max(-180, w - MARGIN), max(-85, s - MARGIN), min(180, e + MARGIN), min(85, n + MARGIN)


def plan(text):
    """The areas to build, and for each continent built in parts, which parts to cut out of it."""
    ask = [x.strip().lower() for x in text.split(",") if x.strip()]
    if ask == ["all"]: ask = WHOLE + list(PARTS)
    out = []
    for a in ask:
        if a not in WHOLE and a not in PARTS and not parent(a):
            sys.exit("Areas are: all, " + ", ".join(WHOLE + [x for c, p in PARTS.items() for x in [c, *p]]))
        out += [x for x in PARTS.get(a, [a]) if x not in out]
    if not out: sys.exit("No areas given")
    cut = [{"continent": c, "parts": [x for x in out if x in p]} for c, p in PARTS.items() if any(x in p for x in out)]
    return out, cut


def main():
    ap = argparse.ArgumentParser(); ap.add_argument("--plan"); ap.add_argument("--box"); ap.add_argument("--inside"); o = ap.parse_args()
    if o.plan is not None:
        areas, cut = plan(o.plan)
        print("areas=" + json.dumps([{"area": a, "from": parent(a) or ""} for a in areas])); print("cut=" + json.dumps(cut))
    elif o.box: print(",".join(map(str, box(o.box))))
    elif o.inside: print(",".join(map(str, inside(o.inside) or ())))


if __name__ == "__main__": main()
