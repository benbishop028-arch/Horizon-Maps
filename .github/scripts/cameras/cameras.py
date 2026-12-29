"""Makes cameras/world.bin.gz: every speed camera and red-light camera in the world, from OpenStreetMap (ODbL), for the app's warnings.

  python3 cameras.py --out world.bin.gz [--had old.bin.gz] [--from answer.json ...]

Read by SpeedCams.kt: "HCAM", a version byte (1), the number of cameras, then for all of them, from south to north: the latitudes (each as
the step from the one before), the longitudes (both in 1/100000 degree), which way each checks traffic (degrees, -1 not known) and what it
checks (1 traffic lights). It stops without writing anything when the map servers don't answer or far fewer cameras than last time come back.
"""
import argparse, array, gzip, json, struct, sys, time, urllib.parse, urllib.request

# (in strips from west to east: one question for the whole world is often turned away)
STRIPS = (-180, -100, -80, -30, 3, 10, 20, 60, 110, 180)
HOSTS = ("https://overpass-api.de/api/interpreter", "https://overpass.private.coffee/api/interpreter", "https://overpass.kumi.systems/api/interpreter")
LEAST = 30000

def question(w, e):
    b = "(-60,%d,80,%d)" % (w, e)
    return ('[out:json][timeout:240];(node["highway"="speed_camera"]%s;node["enforcement"="traffic_signals"]%s;);out;'
            'rel["type"="enforcement"]["enforcement"="traffic_signals"]%s->.rl;.rl out;node(r.rl:"device");out;') % (b, b, b)

def ask(w, e, tries=10, question=question):
    for go in range(tries):
        for h in HOSTS:
            try:
                r = urllib.request.Request(h, urllib.parse.urlencode({"data": question(w, e)}).encode(), {"User-Agent": "HorizonNav-cameras"})
                j = json.load(urllib.request.urlopen(r, timeout=300))
                # (a server that runs out of time or memory still says 200, with a remark and only some of the cameras)
                if j.get("elements") and "remark" not in j: return j["elements"]
                print(h, "gave only part of an answer")
            except Exception as x: print(h, type(x).__name__, getattr(x, "code", ""), flush=True)
        time.sleep(60)
    sys.exit("::error::None of the map servers answered. Run it again later")

CARD = {n: i * 22.5 for i, n in enumerate("N NNE NE ENE E ESE SE SSE S SSW SW WSW W WNW NW NNW".split())}

def facing(t):
    v = (t.get("direction") or t.get("camera:direction") or "").strip().upper()
    if v in CARD: return int(CARD[v])
    try: return int(round(float(v))) % 360
    except (ValueError, OverflowError): return -1

def cameras(elements):
    """(lat, lon, facing, what) for each camera, once each."""
    red = {m["ref"] for e in elements if e["type"] == "relation" for m in e.get("members", []) if m["type"] == "node" and m.get("role") == "device"}
    out = {}
    for e in elements:
        if e["type"] != "node" or "lat" not in e: continue
        t = e.get("tags", {}); k = (round(e["lat"] * 1e5), round(e["lon"] * 1e5)); d, w = out.get(k, (-1, 0))
        out[k] = (facing(t) if facing(t) >= 0 else d, w | (t.get("enforcement") == "traffic_signals" or e.get("id") in red))
    return [(a, o, d, int(w)) for (a, o), (d, w) in sorted(out.items())]

def pack(l):
    def col(kind, v):
        a = array.array(kind, v)
        if sys.byteorder == "little": a.byteswap()
        return a.tobytes()
    lat = [c[0] for c in l]
    return b"HCAM\x01" + struct.pack(">i", len(l)) + col("i", [b - a for a, b in zip([0] + lat, lat)]) + col("i", [c[1] for c in l]) + col("h", [c[2] for c in l]) + bytes(c[3] for c in l)

def count(f): return struct.unpack(">i", gzip.open(f).read(9)[5:])[0]

if __name__ == "__main__":
    p = argparse.ArgumentParser(); p.add_argument("--out", required=True); p.add_argument("--had"); p.add_argument("--from", dest="src", nargs="*"); p.add_argument("--least", type=int, default=LEAST); a = p.parse_args()
    l = cameras([e for f in a.src for e in json.load(open(f))["elements"]] if a.src else [e for w, x in zip(STRIPS, STRIPS[1:]) for e in ask(w, x)])
    n = count(a.had) if a.had else 0
    if len(l) < a.least or len(l) < 0.8 * n: sys.exit("::error::Only %d cameras, and %d last time: not published" % (len(l), n))
    z = gzip.compress(pack(l), 9, mtime=0)
    with open(a.out, "wb") as f: f.write(z)
    print("%d cameras (%d last time), %d of them at traffic lights, %d with a direction, %d KB" % (len(l), n, sum(c[3] for c in l), sum(c[2] >= 0 for c in l), len(z) // 1024))
