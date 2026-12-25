"""Makes server/traffic/motorways.json, which turns what a motorway sign says into a stretch of road.

  pip install mapbox-vector-tile requests
  python3 motorways.py signs.json      (signs.json: a list of the pages National Highways' /dvms/v1.0/vms gives for all of England)

"signs" has the road for a kilometre after each sign; "next" has, for each road and each way along it, the road from a junction to the next.
"lines" are latitude, longitude in 100,000ths of a degree, each after the first as the difference from the one before. The roads come from
OpenFreeMap's tiles (OpenStreetMap data, ODbL). Run it again now and then: a sign it doesn't know is left out until then.
"""
import collections, concurrent.futures as cf, json, math, os, re, sys, time
import mapbox_vector_tile, requests

Z, N, HERE = 12, 4096, os.path.dirname(os.path.abspath(__file__))
M = 111320.0; K = M * math.cos(math.radians(52.5))          # metres to a degree, near enough to measure with anywhere in England
KEEP = os.environ.get("TILES", "tiles")

def ll(x, y):
    n = 2 ** Z; return math.degrees(math.atan(math.sinh(math.pi * (1 - 2 * y / n)))), x / n * 360 - 180
def tile_of(lat, lon):
    n = 2 ** Z; return (lon + 180) / 360 * n, (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * n
xy = lambda lat, lon: ((lon + 2) * K, (lat - 52.5) * M)
back = lambda x, y: (y / M + 52.5, x / K - 2)

def find(o, key):
    if isinstance(o, dict):
        for k, v in o.items():
            if k == key: yield v
            else: yield from find(v, key)
    elif isinstance(o, list):
        for v in o: yield from find(v, key)

signs = {}
for units in find(json.load(open(sys.argv[1])), "vmsControllerStatus"):
    for u in units:
        for s in u.get("vmsStatus", []):
            at = s["vmsStatus"].get("vmsStatusExtensionG", {}).get("vmsLocation", {}).get("locPointLocation", {})
            p = at.get("pointByCoordinates", {}).get("pointCoordinates"); d = at.get("supplementaryPositionalDescription", {})
            if p: signs[u["vmsControllerReference"]["idG"]] = (p["latitude"], p["longitude"], (d.get("roadInformation") or [{}])[0].get("roadName", ""), d.get("locationDescription", ""),
                d.get("supplementaryPositionalDescriptionExtensionG", {}).get("direction", ""))
print(len(signs), "signs")

# ---------------- the roads
web = requests.Session(); url = web.get("https://tiles.openfreemap.org/planet", timeout=30).json()["tiles"][0]
def fetch(t):
    f = os.path.join(KEEP, "%d-%d.pbf" % t)
    if not os.path.exists(f):
        for go in range(4):
            try: r = web.get(url.format(z=Z, x=t[0], y=t[1]), timeout=30); r.raise_for_status(); break
            except requests.RequestException:
                if go == 3: raise
                time.sleep(3)
        open(f, "wb").write(r.content)
    return t, open(f, "rb").read()
def read(t, b):
    lines, marks, out = [], [], set()
    for name, l in (mapbox_vector_tile.decode(b, default_options={"y_coord_down": True}) if b else {}).items():
        for f in l["features"]:
            p, g = f["properties"], f["geometry"]
            if name == "transportation" and p.get("class") in ("motorway", "trunk") and p.get("oneway") == 1 and not p.get("ramp"):
                for c in [g["coordinates"]] if g["type"] == "LineString" else g["coordinates"] if g["type"] == "MultiLineString" else []:
                    lines.append([xy(*ll(t[0] + x / N, t[1] + y / N)) for x, y in c])
                    for x, y in c:
                        if p["class"] == "motorway": out |= {(t[0] + dx, t[1] + dy) for dx, dy, yes in ((-1, 0, x <= 0), (1, 0, x >= N), (0, -1, y <= 0), (0, 1, y >= N)) if yes}
            if name == "transportation_name" and p.get("subclass") == "junction" and p.get("ref"):
                for c in [g["coordinates"]] if g["type"] == "Point" else g["coordinates"]: marks.append((*xy(*ll(t[0] + c[0] / N, t[1] + c[1] / N)), p["ref"].upper().replace(" ", "")))
    return lines, marks, out

os.makedirs(KEEP, exist_ok=True); grid = collections.defaultdict(list); marks = collections.defaultdict(set); STEP, CELL = 20, 60
todo, done = {tuple(map(int, tile_of(la, lo))) for la, lo, *_ in signs.values()}, set()
with cf.ThreadPoolExecutor(6) as pool:
    while todo:
        done |= todo; more = set()
        for t, b in pool.map(fetch, sorted(todo)):
            lines, ms, out = read(t, b); more |= out
            for x, y, ref in ms: marks[int(x // 200), int(y // 200)].add((round(x), round(y), ref))
            for l in lines:
                for (ax, ay), (bx, by) in zip(l, l[1:]):
                    d = math.hypot(bx - ax, by - ay)
                    if d < 0.5: continue
                    h = math.atan2(by - ay, bx - ax); n = max(1, math.ceil(d / STEP))
                    for i in range(n): x, y = ax + (bx - ax) * i / n, ay + (by - ay) * i / n; grid[int(x // CELL), int(y // CELL)].append((x, y, h))
        todo = more - done
print(len(done), "tiles,", sum(map(len, grid.values())), "points,", sum(map(len, marks.values())), "junction marks")

turn = lambda a, b: abs(math.atan2(math.sin(a - b), math.cos(a - b)))
def close(x, y):
    for i in (-1, 0, 1):
        for j in (-1, 0, 1): yield from grid.get((int(x // CELL) + i, int(y // CELL) + j), ())
def onward(p):
    """The next bit of the same road: ahead, close by, and as straight on as there is."""
    x, y, h = p; best, cost = None, 1e9
    for q in close(x, y):
        dx, dy = q[0] - x, q[1] - y; go = dx * math.cos(h) + dy * math.sin(h); off = abs(dy * math.cos(h) - dx * math.sin(h))
        if go < 6 or go > 55 or off > 3 + go * 0.35 or turn(q[2], h) > 0.6: continue
        c = go + off * 6 + turn(q[2], h) * 60
        if c < cost: best, cost = q, c
    return best
def junction(x, y):
    for i in (-1, 0, 1):
        for j in (-1, 0, 1):
            for mx, my, ref in marks.get((int(x // 200) + i, int(y // 200) + j), ()):
                if math.hypot(mx - x, my - y) < 22: yield ref

# ---------------- where each sign is, and what follows it
WAY = dict(northBound=math.pi / 2, southBound=-math.pi / 2, eastBound=0, westBound=math.pi)
def start(lat, lon, way):
    """The carriageway a sign is for. Its direction decides between the two, but roads wander, so only roughly."""
    x, y = xy(lat, lon); l = sorted((math.hypot(q[0] - x, q[1] - y), q) for q in close(x, y)); l = [a for a in l if a[0] < 45]
    if way in WAY:
        good = [a for a in l if turn(a[1][2], WAY[way]) < 1.75]
        if good and l and good[0][0] < l[0][0] + 25: return good[0][1]
    return l[0][1] if l else None

def simple(p, by=4.0):
    keep, todo = {0, len(p) - 1}, [(0, len(p) - 1)]
    while todo:
        a, b = todo.pop(); (ax, ay), (bx, by_) = p[a][:2], p[b][:2]; d = math.hypot(bx - ax, by_ - ay) or 1; far, at = by, 0
        for i in range(a + 1, b):
            o = abs((p[i][0] - ax) * (by_ - ay) - (p[i][1] - ay) * (bx - ax)) / d
            if o > far: far, at = o, i
        if at: keep.add(at); todo += [(a, at), (at, b)]
    return [p[i] for i in sorted(keep)]
lines, index = [], {}
def line(p):
    q = [tuple(round(v * 1e5) for v in back(x, y)) for x, y, *_ in simple(p)]; k = tuple(q)
    if k not in index: index[k] = len(lines); lines.append([*q[0], *(v for a, b in zip(q, q[1:]) for v in (b[0] - a[0], b[1] - a[1]))])
    return index[k]
num = lambda j: int(re.match(r"\d+", j)[0]) if re.match(r"\d", j) else -99

after, nxt, lost = {}, collections.defaultdict(lambda: collections.defaultdict(dict)), 0
for id_, (lat, lon, road, words, way) in signs.items():
    p = start(lat, lon, way)
    if not p: lost += 1; continue
    path = [p]
    while p and len(path) < 200 and sum(math.dist(a[:2], b[:2]) for a, b in zip(path[-1:], path)) < 1000:
        p = onward(p)
        if p: path.append(p)
        if len(path) * STEP > 1100: break
    if len(path) > 5: after[id_] = line(path)
    # (and on past the next few junctions, for the stretches between them)
    if not re.fullmatch(r"M\d+|A\d+M", road): continue
    p, path, last, seen, gone = start(lat, lon, way), [], None, set(), 0
    while p and gone < 60000:
        path.append(p); gone += 20
        for ref in junction(*p[:2]):
            if ref == last: continue
            if last and abs(num(ref) - num(last)) <= 2 and len(path) > 5 and way:
                old = nxt[road][way].get(last)
                if not old or old[0] == ref: nxt[road][way].setdefault(last, (ref, line(path)))
            elif last: gone = 1e9
            last, path = ref, [p]
        p = onward(p)

out = dict(credit="© OpenStreetMap contributors (ODbL)", lines=lines, signs=after, next={r: {w: {a: list(b) for a, b in j.items()} for w, j in ws.items()} for r, ws in nxt.items()})
f = os.path.join(HERE, "..", "..", "..", "server", "traffic", "motorways.json"); json.dump(out, open(f, "w", encoding="utf-8"), separators=(",", ":"), ensure_ascii=False)
print(len(after), "signs placed,", lost, "not near a road;", sum(len(j) for ws in nxt.values() for j in ws.values()), "stretches on", len(nxt), "roads;", os.path.getsize(f) // 1024, "KB")
