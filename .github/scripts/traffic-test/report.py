"""Traffic test: says in plain words what was collected.  python3 report.py <folder with the collected files in it>"""
import collections, datetime, glob, gzip, json, math, os, statistics, sys

HERE = os.path.dirname(os.path.abspath(__file__))
K = math.cos(math.radians(51.0)) * 111320.0
def xy(lat, lon): return lon * K, lat * 111320.0
def rows(root, name):
    for f in sorted(glob.glob(os.path.join(root, "**", name + ".jsonl.gz"), recursive=True)):
        try:
            with gzip.open(f, "rt", encoding="utf-8") as g:
                for l in g: yield json.loads(l)
        except (EOFError, OSError, ValueError): continue   # (a part cut short: what came before still counts)
def when(s):
    try: return datetime.datetime.fromisoformat(s.replace("Z", "+00:00")).timestamp()
    except ValueError: return None
def turn(a, b): return abs((a - b + 180) % 360 - 180)
def med(v): return statistics.median(v) if v else 0


class Roads:
    """The main roads in pieces of up to 250 m, each way counted by itself."""
    def __init__(self):
        self.len, self.ref, self.kind, self.grid = [], [], [], collections.defaultdict(list)
        for l in open(os.path.join(HERE, "roads.txt"), encoding="utf-8"):
            if l.startswith("#") or not l.strip(): continue
            ref, kind, one, pts = l.strip().split("|"); p = [xy(*map(float, q.split(","))) for q in pts.split()]
            self.way(ref, kind, p)
            if one == "0": self.way(ref, kind, p[::-1])
    def way(self, ref, kind, p):
        room = 0.0
        for a, b in zip(p, p[1:]):
            d = math.hypot(b[0] - a[0], b[1] - a[1])
            if d < 0.5: continue
            n = max(1, math.ceil(d / 250)); brg = math.degrees(math.atan2(b[0] - a[0], b[1] - a[1]))
            for i in range(n):
                if room < d / n: self.len.append(0.0); self.ref.append(ref); self.kind.append(kind); room = 250.0
                room -= d / n; self.len[-1] += d / n
                q = [(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t) for t in (i / n, (i + 1) / n)]
                seg = (len(self.len) - 1, q[0], q[1], brg)
                for gx in range(int((min(q[0][0], q[1][0]) - 30) // 250), int((max(q[0][0], q[1][0]) + 30) // 250) + 1):
                    for gy in range(int((min(q[0][1], q[1][1]) - 30) // 250), int((max(q[0][1], q[1][1]) + 30) // 250) + 1): self.grid[gx, gy].append(seg)
    def at(self, x, y, brg):
        best, bd = None, 25.0
        for pc, a, b, h in self.grid.get((int(x // 250), int(y // 250)), ()):
            if turn(h, brg) > 35: continue
            dx, dy = b[0] - a[0], b[1] - a[1]; t = max(0, min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)))
            d = math.hypot(x - a[0] - t * dx, y - a[1] - t * dy)
            if d < bd: best, bd = pc, d
        return best


def find(o, key):
    """Every value called [key], however deep."""
    if isinstance(o, dict):
        for k, v in o.items():
            if k == key: yield v
            yield from find(v, key)
    elif isinstance(o, list):
        for v in o: yield from find(v, key)
def shape(o, depth=0):
    """What the data looks like: the names in it, with one example of each."""
    if isinstance(o, dict): return {k: shape(v, depth + 1) for k, v in list(o.items())[:14]} if depth < 24 else "..."
    if isinstance(o, list): return [shape(o[0], depth + 1)] if o else []
    return o[:60] if isinstance(o, str) else o


def main():
    root = sys.argv[1]; out = []; say = out.append
    log = list(rows(root, "log")); roads = Roads()
    if not log: print("Nothing was collected."); return
    start = min(r["t"] for r in log); hours = (max(r["t"] for r in log) - start) / 3600
    f = lambda t: datetime.datetime.fromtimestamp(t, datetime.timezone.utc).strftime("%d %b %H:%M")
    say(f"# Traffic test\n\nFrom {f(start)} to {f(max(r['t'] for r in log))} (UTC), {hours:.1f} hours. Southampton, the M27 and the M3.\n")
    say("| Source | Requests | Worked | Problems |\n|---|---|---|---|")
    for w in ("buses", "signs", "limits", "closures"):
        r = [x for x in log if x["what"] == w]; bad = collections.Counter(x.get("why") for x in r if not x["ok"])
        say(f"| {w} | {len(r)} | {sum(x['ok'] for x in r)} | {', '.join(f'{k} x{v}' for k, v in bad.items()) or 'none'} |")

    # ---- buses and coaches
    track, ops, late = collections.defaultdict(list), collections.defaultdict(set), []
    for t, v, op, line, at, lat, lon in rows(root, "buses"):
        p = when(at); ops[op].add(v)
        if p is None: continue
        late.append(t - p)
        if t - p < 300: track[v].append((p, lat, lon))
    say(f"\n## Buses and coaches\n\n{len(ops) and sum(map(len, ops.values()))} vehicles from {len(ops)} operators. "
        f"At any one time: {med([x['n'] for x in log if x['what'] == 'buses' and x['ok']]):.0f} (typical). A position is {med(late):.0f} s old when it arrives (typical).\n")
    gaps, seen, speeds, who = [], collections.defaultdict(set), collections.defaultdict(list), collections.defaultdict(set)
    for v, ps in track.items():
        ps = sorted(set(ps))
        for (t0, a0, o0), (t1, a1, o1) in zip(ps, ps[1:]):
            dt = t1 - t0
            if dt <= 0: continue
            if dt < 600: gaps.append(dt)
            x0, y0 = xy(a0, o0); x1, y1 = xy(a1, o1); d = math.hypot(x1 - x0, y1 - y0)
            if dt > 90 or d < 15 or d / dt > 38: continue
            brg = math.degrees(math.atan2(x1 - x0, y1 - y0)); hit = set(); n = max(1, math.ceil(d / 40))
            for i in range(n + 1):
                p = roads.at(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, brg)
                if p is not None: hit.add(p)
            for p in hit: seen[p].add(int(t1 // 900)); who[p].add(v)
            for r in {roads.ref[p] for p in hit}: speeds[r].append(d / dt * 2.23694)
    say(f"Time between two positions of the same vehicle: {med(gaps):.0f} s (typical).\n")
    # (the share of each road, by length, that at least one vehicle drove along in a quarter of an hour, averaged over 07:00 to 19:00)
    first, last = int(start // 900), int(max(r["t"] for r in log) // 900)
    wins = [w for w in range(first, last + 1) if 7 <= (w * 900 % 86400) / 3600 < 19]; day = bool(wins); wins = set(wins or range(first, last + 1))
    say(f"**How much of each road had a bus or coach in any 15 minutes** ({'7am to 7pm' if day else 'whole test, no daytime in it'}), both directions counted:\n")
    say("| Road | Length, both ways | Covered in any 15 min | Covered at least once | Vehicles | Typical speed |\n|---|---|---|---|---|---|")
    tot = collections.defaultdict(lambda: [0.0, 0.0, 0.0, set()])
    for p, ln in enumerate(roads.len):
        s = seen.get(p, set()) & wins
        for key in (roads.ref[p], "All motorways" if roads.kind[p] == "motorway" else "All other main roads"):
            c = tot[key]; c[0] += ln; c[1] += ln * len(s) / len(wins); c[2] += ln * bool(s); c[3] |= who.get(p, set())
    for r in sorted(tot, key=lambda r: (not r.startswith("All"), not r.startswith("M"), -tot[r][0])):
        L, a, b, vs = tot[r]
        if L < 4000: continue
        say(f"| {r} | {L / 1609.34:.0f} mi | {100 * a / L:.0f}% | {100 * b / L:.0f}% | {len(vs)} | {f'{med(speeds[r]):.0f} mph' if speeds.get(r) else '-'} |")
    mw = collections.Counter(v.split("/")[0] for v in tot["All motorways"][3])
    say(f"\nOperators seen on the motorways: {', '.join(f'{k} ({n})' for k, n in mw.most_common(15)) or 'none'}.")

    # ---- National Highways
    hw = collections.defaultdict(list)
    for r in rows(root, "highways"): hw[r["what"]].append(r)
    msgs, signs, blank = collections.Counter(), set(), 0
    for r in hw["signs"]:
        for group in find(r["pages"], "vmsStatus"):
            if not isinstance(group, list): continue
            for s in group:
                sid = next((x for x in find(s, "externalIdentifier") if isinstance(x, str)), json.dumps(s, sort_keys=True)[:60]); signs.add(sid)
                words = " / ".join(" ".join(w.split()) for tl in find(s, "textLine") for w in (tl if isinstance(tl, list) else [tl]) if isinstance(w, str) and w.strip())
                if words: msgs[words] += 1
                else: blank += 1
    say(f"\n## Motorway signs\n\n{len(signs)} signs, {len(msgs)} different messages, changed {max(0, len(hw['signs']) - 1)} times. Readings with no words: {blank}.\n")
    for m, n in msgs.most_common(40): say(f"- {m} ({n})")
    q = sum(1 for m in msgs if "QUEUE" in m.upper() or "CONGEST" in m.upper()); mins = sum(1 for m in msgs if " MIN" in m.upper())
    say(f"\nMessages about queues: {q}. Messages with minutes in them: {mins}.")
    for w, title in (("limits", "Lowered speed limits (all of England)"), ("closures", "Closures and incidents (all of England)")):
        say(f"\n## {title}\n\nChanged {max(0, len(hw[w]) - 1)} times.")
        if not hw[w]: continue
        lim = collections.Counter(round(float(x) / 1.609344) for x in find(hw[w][-1]["pages"], "temporarySpeedLimit") if isinstance(x, (int, float)))
        if lim: say("\nLimits in the last answer: " + ", ".join(f"{k} mph x{v}" for k, v in sorted(lim.items())) + ".")
        pub = [r["t"] - p for r in hw[w] for x in find(r["pages"], "publicationTime") if isinstance(x, str) and (p := when(x if x[-1] == "Z" or "+" in x else x + "Z"))]
        if pub: say(f"\nThe answer was {med(pub) / 60:.0f} minutes old when it arrived (typical).")
        names = collections.Counter(x for x in find(hw[w][-1]["pages"], "roadName") if isinstance(x, str))
        if names: say("\nRoads: " + ", ".join(f"{k} ({v})" for k, v in names.most_common(15)) + ".")
    text = "\n".join(out); print(text)
    if os.environ.get("GITHUB_STEP_SUMMARY"): open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8").write(text + "\n")
    print("\n---- what the National Highways data looks like (one example of each) ----")
    for w, r in hw.items():
        if r: print(w + ":", json.dumps(shape(r[-1]["pages"]))[:6000])


if __name__ == "__main__": main()
