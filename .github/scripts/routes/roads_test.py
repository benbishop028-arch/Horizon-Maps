"""
Checks route files with only roads a vehicle can use against the full ones, for routes with nothing downloaded (SEARCH_ROUTES_PLAN.md,
part B). Both are made from the same map data by the "Test roads-only route files" workflow. Three questions, answered in a report:

  1. How big are they, packed for download?
  2. Do they give the same routes, turn by turn, for a car and a lorry?
  3. Does a trip still work with only the few pieces a phone would fetch, and how much is that to download?

  python3 -I roads_test.py --full full.json --roads roads.json --trips trips.json [--out results.json]
"""
import argparse, collections, concurrent.futures, difflib, gzip, json, math, multiprocessing, os, tempfile, time

SIZE = {0: 4.0, 1: 1.0, 2: 0.25}   # degrees along a side of a piece: main roads, middling roads, local roads
TURN = {1: "start", 2: "start right", 3: "start left", 4: "arrive", 5: "arrive right", 6: "arrive left", 7: "becomes", 8: "continue", 9: "slight right", 10: "right", 11: "sharp right", 12: "U-turn", 13: "U-turn",
        14: "sharp left", 15: "left", 16: "slight left", 17: "ramp ahead", 18: "ramp right", 19: "ramp left", 20: "exit right", 21: "exit left", 22: "keep ahead", 23: "keep right", 24: "keep left", 25: "merge",
        26: "roundabout", 27: "leave roundabout", 28: "ferry", 29: "leave ferry", 37: "merge right", 38: "merge left"}
ENDS = 120                          # km from an end that middling roads are fetched for: the same as RoadPieces.ENDS_KM
WIDTHS = (2, 5)                     # km of local roads fetched round each end


def path_of(level, tile):
    s = str(tile); s = s.zfill(-(-len(s) // 3) * 3)
    if level == 2: s = s.zfill(9)
    else: s = s.zfill(6)
    return "%d/%s.gph" % (level, "/".join(s[i:i + 3] for i in range(0, len(s), 3)))


def pieces(root):
    """Every piece in a folder: (level, tile) -> (path, south, west, bytes)."""
    out = {}
    for d, _, fs in os.walk(root):
        for f in fs:
            if not f.endswith(".gph"): continue
            p = os.path.join(d, f); r = os.path.relpath(p, root)
            lv, t = r[:-4].split(os.sep, 1); lv = int(lv); t = int(t.replace(os.sep, ""))
            if lv not in SIZE: continue
            assert path_of(lv, t) == r.replace(os.sep, "/"), r
            s = SIZE[lv]; c = int(360 / s)
            out[lv, t] = (p, t // c * s - 90, t % c * s - 180, os.path.getsize(p))
    return out


def packed(p):
    with open(p, "rb") as f: return len(gzip.compress(f.read(), 6))


def km(a, b): return math.hypot((a[0] - b[0]) * 111.2, (a[1] - b[1]) * 111.2 * math.cos(math.radians((a[0] + b[0]) / 2)))


def to_box(p, la, lo, s): return km(p, (min(max(p[0], la), la + s), min(max(p[1], lo), lo + s)))


def wanted(all_, a, b, local):
    """The pieces a phone would fetch: local roads round each end, middling and main roads along the way."""
    d = km(a, b); n = max(2, int(d / 3)); line = [(a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n) for i in range(n + 1)]
    wide = {0: max(10, d * 0.1), 1: max(10, d * 0.15)}
    out = []
    for (lv, t), (_, la, lo, _) in all_.items():
        s = SIZE[lv]
        if lv == 2: hit = to_box(a, la, lo, s) <= local or to_box(b, la, lo, s) <= local
        else: hit = (lv == 0 or min(to_box(a, la, lo, s), to_box(b, la, lo, s)) <= ENDS) and any(to_box(p, la, lo, s) <= wide[lv] for p in line)
        if hit: out.append((lv, t))
    return out


def ask(actor, a, b, costing):
    """A route boiled down to what matters: seconds, km, and each turn with its road names, exit numbers and roundabout exit."""
    q = {"locations": [{"lat": a[0], "lon": a[1]}, {"lat": b[0], "lon": b[1]}], "costing": costing, "units": "kilometers"}
    try: t = actor.route(q)["trip"]
    except Exception as e: return {"error": str(e)[:120]}
    return {"s": t["summary"]["time"], "km": t["summary"]["length"], "turns": turns(t), "shape": t["legs"][0]["shape"]}


def turns(t):
    out = []
    for leg in t["legs"]:
        for m in leg["maneuvers"]:
            ex = [x["text"] for x in m.get("sign", {}).get("exit_number_elements", [])]
            out.append([m["type"], m.get("street_names", []), ex, m.get("roundabout_exit_count", 0)])
    return out


def along(actor, shape):
    """The directions for one exact line, whichever way the router would have gone itself."""
    try: return turns(actor.trace_route({"encoded_polyline": shape, "costing": "auto", "shape_match": "map_snap"})["trip"])
    except Exception as e: return "error: " + str(e)[:100]


def actor_for(cfg, tiles=None):
    import valhalla
    c = json.loads(json.dumps(cfg)); c["mjolnir"].pop("tile_extract", None); c["mjolnir"].pop("traffic_extract", None)
    if tiles: c["mjolnir"]["tile_dir"] = tiles
    # (else it refuses a trip because the pieces in the middle, never needed, aren't there)
    c["loki"]["use_connectivity"] = False
    c["service_limits"]["trace"].update(max_distance=300000.0, max_shape=60000)
    return valhalla.Actor(c)


def trip(job):
    name, a, b, full, roads, tmp = job
    os.dup2(2, 1)   # (the engine's own messages, kept out of the report)
    allp = pieces(roads["mjolnir"]["tile_dir"]); r = {"name": name, "km": round(km(a, b))}
    f, g = actor_for(full), actor_for(roads)
    for c in ("auto", "truck"): r[c] = [ask(f, a, b, c), ask(g, a, b, c)]
    sh = r["auto"][0].get("shape")
    if sh and r["km"] <= 100: r["line"] = [along(f, sh), along(g, sh)]
    for w in WIDTHS:
        use = wanted(allp, a, b, w)
        with tempfile.TemporaryDirectory(dir=tmp) as d:
            for k in use:
                p = os.path.join(d, path_of(*k)); os.makedirs(os.path.dirname(p), exist_ok=True); os.symlink(allp[k][0], p)
            t = time.time(); few = ask(actor_for(roads, d), a, b, "auto")
            r["few%d" % w] = {"route": few, "pieces": use, "secs": round(time.time() - t, 2)}
    return r


def near(x, y, by=0.02): return "error" not in x and "error" not in y and abs(x["s"] - y["s"]) <= max(20, by * x["s"]) and abs(x["km"] - y["km"]) <= max(0.3, by * x["km"])


def main():
    ap = argparse.ArgumentParser()
    for x in ("--full", "--roads", "--trips"): ap.add_argument(x, required=True)
    ap.add_argument("--out"); o = ap.parse_args()
    full, roads, T = (json.load(open(x)) for x in (o.full, o.roads, o.trips))
    P = {"full": pieces(full["mjolnir"]["tile_dir"]), "roads": pieces(roads["mjolnir"]["tile_dir"])}
    ctx = multiprocessing.get_context("spawn")
    with concurrent.futures.ProcessPoolExecutor(os.cpu_count(), mp_context=ctx) as x:
        z = {k: dict(zip(v, x.map(packed, [q[0] for q in v.values()], chunksize=8))) for k, v in P.items()}
        with tempfile.TemporaryDirectory() as tmp:
            R = list(x.map(trip, [(n, a, b, full, roads, tmp) for n, a, b in T]))
    print("# Roads-only route files\n\n## Size, packed\n\n| | Everything | Roads only | Pieces | Middle piece | Biggest |\n|---|---|---|---|---|---|")
    for lv, nm in ((0, "Main roads"), (1, "Middling roads"), (2, "Local roads")):
        s = {k: sorted(v for (l, _), v in z[k].items() if l == lv) or [0] for k in z}; q = s["roads"]
        print("| %s | %.0f MB | %.0f MB | %d | %.2f MB | %.1f MB |" % (nm, sum(s["full"]) / 1e6, sum(q) / 1e6, len(q), q[len(q) // 2] / 1e6, q[-1] / 1e6))
    print("| **All** | **%.0f MB** | **%.0f MB** | %d | | |" % (sum(z["full"].values()) / 1e6, sum(z["roads"].values()) / 1e6, len(z["roads"])))
    print("\n## Same routes?\n")
    n = len(R)
    for c, w in (("auto", "Car"), ("truck", "Lorry")):
        ok = [r for r in R if "error" not in r[c][0]]
        print("- %s: %d of %d the same time and distance (within 2%%), %d with exactly the same turns, road names and exits (the rest pick another street somewhere)" % (
            w, sum(near(*r[c]) for r in ok), len(ok), sum(r[c][0].get("turns") == r[c][1].get("turns") for r in ok)))
    L = [r for r in R if "line" in r and not any(isinstance(x, str) for x in r["line"])]
    print("- Directions for the very same line (trips up to 100 km): %d of %d identical (%d couldn't be compared)" % (sum(r["line"][0] == r["line"][1] for r in L), len(L), sum("line" in r for r in R) - len(L)))
    for r in L:
        x, y = r["line"]
        if x == y: continue
        say = lambda l: "; ".join("%s %s%s" % (TURN.get(m[0], m[0]), "/".join(m[1]) or "(no name)", " exit " + "/".join(m[2]) if m[2] else "") for m in l) or "nothing"
        kx, ky = ([json.dumps(m) for m in l] for l in (x, y))
        d = [(x[a:b], y[c:e]) for op, a, b, c, e in difflib.SequenceMatcher(None, kx, ky, False).get_opcodes() if op != "equal"]
        print("  - %s: %d steps, now %d. %s" % (r["name"], len(x), len(y), " | ".join("%s -> %s" % (say(p), say(q)) for p, q in d)))
    print("- No route in the full files either: %d of %d" % (sum("error" in r["auto"][0] for r in R), n))
    print("\n## With only the pieces a phone would fetch\n\n(Compared with the same trip on all the roads-only pieces. \"Local\" leaves out the main roads piece, which is fetched once and kept.)\n")
    print("| Trip | km | " + " | ".join("%d km: same? | download | local" % w for w in WIDTHS) + " |\n|---|---|" + "---|---|---|" * len(WIDTHS))
    good = collections.Counter()
    for r in sorted(R, key=lambda r: r["km"]):
        row = [r["name"], str(r["km"])]
        for w in WIDTHS:
            f = r["few%d" % w]; g = r["auto"][1]; same = near(g, f["route"])
            good[w] += same
            say = "yes" if same else "no route" if "error" in f["route"] else "%+.0f%% time" % (100 * (f["route"]["s"] / g["s"] - 1)) if "s" in g else "?"
            mb = [sum(z["roads"][tuple(k)] for k in f["pieces"] if not local or k[0]) / 1e6 for local in (0, 1)]
            row += [say, "%.0f MB" % mb[0], "%.0f MB" % mb[1]]
        print("| " + " | ".join(row) + " |")
    print("\n" + "; ".join("%d km of local roads round each end: %d of %d the same" % (w, good[w], n) for w in WIDTHS))
    diff = [r for r in R if not near(*r["auto"])]
    if diff:
        print("\n## Different with roads only (car)\n")
        for r in diff: a, b = r["auto"]; print("- %s: %s, now %s" % (r["name"], *("%d min, %.1f km" % (x["s"] / 60, x["km"]) if "s" in x else x["error"] for x in (a, b))))
    if o.out: json.dump({"trips": R, "packed": {k: {"%d/%d" % q: v for q, v in d.items()} for k, d in z.items()}}, open(o.out, "w"))


if __name__ == "__main__": main()
