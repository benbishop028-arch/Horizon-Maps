"""Makes zones/world.json.gz: every low emission, clean air and charging zone in the world, from OpenStreetMap (ODbL), for the app's warnings.

  python3 zones.py --out world.json.gz [--had old.json.gz] [--from answer.json]

A list of {"n": name, "r": [[lat, lon, lat, lon, ...], ...]}: each zone's outlines, to about 15 metres. It stops without writing anything
when the map servers don't answer, or when far fewer zones than last time come back.
"""
import argparse, datetime, gzip, json, math, re, sys, time, urllib.parse, urllib.request

KINDS = ("low_emission_zone", "congestion_charge", "clean_air_zone")
ASK = "[out:json][timeout:180];(" + "".join('relation["boundary"="%s"];way["boundary"="%s"];' % (k, k) for k in KINDS) + ");out geom;"
HOSTS = ("https://overpass-api.de/api/interpreter", "https://overpass.private.coffee/api/interpreter", "https://overpass.kumi.systems/api/interpreter")

def ask():
    for go in range(8):
        for h in HOSTS:
            try:
                r = urllib.request.Request(h, urllib.parse.urlencode({"data": ASK}).encode(), {"User-Agent": "HorizonNav-zones"})
                j = json.load(urllib.request.urlopen(r, timeout=240))
                # (a server that runs out of time or memory still says 200, with a remark and only some of the zones)
                if j.get("elements") and "remark" not in j: return j
                print(h, "gave only part of an answer")
            except Exception as e: print(h, type(e).__name__, getattr(e, "code", ""))
        time.sleep(60)
    sys.exit("::error::None of the map servers answered. Run it again later")

def rings(ways):
    """Joins the pieces of an outline into closed rings; an outline with a gap in it is left out."""
    left, out = [w for w in ways if len(w) > 1], []
    while left:
        r = left.pop(0); go = True
        while r[0] != r[-1] and go:
            go = False
            for i, w in enumerate(left):
                if w[0] == r[-1]: r = r + w[1:]
                elif w[-1] == r[-1]: r = r + w[::-1][1:]
                else: continue
                left.pop(i); go = True; break
        if r[0] == r[-1] and len(r) > 3: out.append(r)
    return out

def simpler(p, by=15.0):
    # (a ring's two ends are the same place: cut in two at the point furthest from there)
    k = 111320 * math.cos(math.radians(p[0][0])); xy = [((b - p[0][1]) * k, (a - p[0][0]) * 111320) for a, b in p]
    far = max(range(len(p)), key=lambda i: math.hypot(*xy[i])); keep, todo = {0, far, len(p) - 1}, [(0, far), (far, len(p) - 1)]
    while todo:
        a, b = todo.pop(); (ax, ay), (bx, by_) = xy[a], xy[b]; dx, dy = bx - ax, by_ - ay; d2 = dx * dx + dy * dy or 1; most, at = by, 0
        for i in range(a + 1, b):
            t = max(0, min(1, ((xy[i][0] - ax) * dx + (xy[i][1] - ay) * dy) / d2)); d = math.hypot(xy[i][0] - ax - t * dx, xy[i][1] - ay - t * dy)
            if d > most: most, at = d, i
        if at: keep.add(at); todo += [(a, at), (at, b)]
    return [p[i] for i in sorted(keep)]

OTHERS = re.compile(r"franchised bus|snorfiets|electromagnetic|poids lourds|\blkw\b|\btruck|\blorr", re.I)
HEAVY = re.compile(r"^(low_emission_zone:|toll:|charge:)?(hgv|goods|bus|coach|minibus|tourist_bus)(:conditional)?$")
CARS = re.compile(r"^(low_emission_zone:|toll:|charge:)?(motor_vehicle|motorcar|vehicle|access|toll|charge)(:conditional)?$")

def for_cars(t):
    """Whether an ordinary car may be kept out or charged: not a zone only for lorries, vans, buses or mopeds. Unsure counts as yes."""
    if OTHERS.search(t.get("name", "") + " " + t.get("name:en", "")) or t.get("low_emission_zone") == "hgv": return False
    if re.match(r"(goods|hgv|weight>)[^@]*@", t.get("access:note", "")): return False
    # (Hong Kong's are written as "no motor vehicles, but these buses may": they are only for old buses)
    if t.get("low_emission_zone:motor_vehicle") == "no": return False
    return any(CARS.match(k) for k in t) or not any(HEAVY.match(k) for k in t)

def zones(j, today):
    out = []
    # (the pieces of a bigger zone's outline are often marked as zones themselves)
    pieces = {m["ref"] for e in j["elements"] if e["type"] == "relation" and e.get("tags", {}).get("boundary") in KINDS for m in e.get("members", []) if m["type"] == "way" and "ref" in m}
    day = lambda v: v if re.match(r"\d{4}(-|$)", v) else ""
    for e in j["elements"]:
        t = e.get("tags", {})
        if t.get("boundary") not in KINDS or (e["type"] == "way" and e.get("id") in pieces) or not for_cars(t): continue
        if day(t.get("start_date", ""))[:10] > today or day(t.get("opening_date", ""))[:10] > today or (t.get("end_date", "")[:4].isdigit() and t["end_date"][:10] < today[:len(t["end_date"][:10])]): continue
        pts = lambda g: [(round(q["lat"], 5), round(q["lon"], 5)) for q in g if q]
        ways = [pts(e["geometry"])] if e["type"] == "way" and e.get("geometry") else [pts(m["geometry"]) for m in e.get("members", []) if m["type"] == "way" and m.get("role") != "inner" and m.get("geometry")]
        r = [s for s in (simpler(x) for x in rings(ways)) if len(s) > 3]
        if r: out.append({"n": (t.get("name") or t.get("official_name") or "")[:80], "r": [[v for q in s for v in q] for s in r]})
    return sorted(out, key=lambda z: (z["n"] == "", z["n"]))

if __name__ == "__main__":
    a = argparse.ArgumentParser(); a.add_argument("--out", required=True); a.add_argument("--had"); a.add_argument("--from", dest="src"); a = a.parse_args()
    l = zones(json.load(open(a.src)) if a.src else ask(), datetime.date.today().isoformat())
    n = len(json.load(gzip.open(a.had))) if a.had else 0
    if len(l) < 50 or len(l) < 0.8 * n: sys.exit("::error::Only %d zones, and %d last time: not published" % (len(l), n))
    with open(a.out, "wb") as f, gzip.GzipFile("", "wb", 9, f, 0) as g: g.write(json.dumps(l, ensure_ascii=False, separators=(",", ":")).encode())
    print("%d zones, %d outlines, %d points (%d last time)" % (len(l), sum(len(z["r"]) for z in l), sum(len(r) // 2 for z in l for r in z["r"]), n))
