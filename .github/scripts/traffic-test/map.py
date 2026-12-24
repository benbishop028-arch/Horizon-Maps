"""Traffic test: turns what was collected into a traffic map and a list of jams.

  python3 map.py <folder with the collected files in it> <map.html to write> [usual.json to write, for area.py]

Town roads: from the buses. The time spent standing at bus stops is taken out, buses close together on a road are put together, and a
road is only called slow against its own usual speed that day. Motorways: also from the journey times on the signs ("J11 6 mins").
"""
import collections, datetime, heapq, json, math, os, re, statistics, sys, zoneinfo
from report import HERE, K, Roads, find, rows, texts_of_sign, turn, when, xy

MPH, WIN, UK = 2.23694, 900, zoneinfo.ZoneInfo("Europe/London")
def ll(p): return round(p[1] / 111320.0, 5), round(p[0] / K, 5)
def clock(t): return datetime.datetime.fromtimestamp(t, UK).strftime("%a %H:%M")
def pct(v, p): v = sorted(v); return v[min(len(v) - 1, int(p * len(v)))]
def heading(l): return math.degrees(math.atan2(l[-1][0] - l[0][0], l[-1][1] - l[0][1]))


def marks():
    m = {"j": [], "p": [], "s": []}
    for l in open(os.path.join(HERE, "marks.txt"), encoding="utf-8"):
        if l[0] == "#": continue
        q = l.strip().split("|"); m[q[0]].append((xy(*map(float, q[1].split(","))), *q[2:]))
    return m


def legs(root, stops):
    """(vehicle, time, from, to, metres a second): each bus's drive in steps of 80 m or more, without its time at bus stops."""
    grid = collections.defaultdict(list)
    for (p, *_) in stops: grid[int(p[0] // 40), int(p[1] // 40)].append(p)
    def stop_near(x, y): return any(math.hypot(p[0] - x, p[1] - y) < 35 for i in (-1, 0, 1) for j in (-1, 0, 1) for p in grid.get((int(x // 40) + i, int(y // 40) + j), ()))
    track = collections.defaultdict(set)
    for t, v, op, line, at, lat, lon in rows(root, "buses"):
        p = when(at)
        if p is not None and -60 < t - p < 300: track[v].add((p, *xy(lat, lon)))
    for v, ps in track.items():
        ps = sorted(ps); a, spent, still = ps[0], 0.0, 0.0
        for q, r in zip(ps, ps[1:]):
            dt = r[0] - q[0]; d = math.hypot(r[1] - q[1], r[2] - q[2])
            if dt <= 0: continue
            if dt > 75 or d / dt > 38: a, spent, still = r, 0.0, 0.0; continue   # (a gap or a jump: start again from here)
            if d < 12: still += dt
            else: still = 0.0
            if still > 240: a, spent = r, 0.0; continue                            # (a break or the end of the line, not traffic)
            if not (d < 12 and stop_near(q[1], q[2])): spent += dt
            m = math.hypot(r[1] - a[1], r[2] - a[2])
            if m < 80: continue
            if spent > 0 and m / spent < 38: yield v, r[0], (a[1], a[2]), (r[1], r[2]), m / spent
            a, spent = r, 0.0


class Motorways:
    """Which pieces lie between a sign and a junction, going the way the traffic goes."""
    def __init__(self, roads, junctions):
        self.r, self.out, self.edges = roads, collections.defaultdict(list), []
        for p, l in enumerate(roads.line):
            if roads.kind[p] != "motorway": continue
            for a, b in zip(l, l[1:]):
                e = (self.key(a), self.key(b), math.hypot(b[0] - a[0], b[1] - a[1]), p, a, b); self.edges.append(e); self.out[e[0]].append(e)
        self.at = collections.defaultdict(list)    # (road, junction) -> where on the carriageways
        for (q, n) in junctions:
            for e in self.near(q, 20): self.at[roads.ref[e[3]], n].append(e)
        self.memo = {}
    def key(self, p): return round(p[0]), round(p[1])
    def near(self, q, far):
        o = []
        for e in self.edges:
            a, b = e[4], e[5]
            if abs(a[0] - q[0]) > 400 and abs(b[0] - q[0]) > 400: continue
            dx, dy = b[0] - a[0], b[1] - a[1]; t = max(0, min(1, ((q[0] - a[0]) * dx + (q[1] - a[1]) * dy) / (dx * dx + dy * dy or 1)))
            d = math.hypot(q[0] - a[0] - t * dx, q[1] - a[1] - t * dy)
            if d < far: o.append((d, e))
        return [e for _, e in sorted(o, key=lambda x: x[0])]
    def way(self, q, road, n):
        """(metres, pieces) from [q] to junction [n] of [road], or None."""
        k = (q, road, n)
        if k in self.memo: return self.memo[k]
        goal, best = {e[0] for e in self.at.get((road, n), ())}, None
        for start in self.near(q, 60)[:4] if goal else ():
            dist, prev, heap = {start[1]: 0.0}, {}, [(0.0, start[1])]
            while heap:
                d, u = heapq.heappop(heap)
                if d > dist[u] or d > 60000: continue
                if u in goal:
                    if best is None or d < best[0]:
                        ps, x = [start[3]], u
                        while x in prev: x, p = prev[x]; ps.append(p)
                        best = (d, frozenset(ps))
                    break
                for e in self.out.get(u, ()):
                    if d + e[2] < dist.get(e[1], 1e12): dist[e[1]] = d + e[2]; prev[e[1]] = (u, e[3]); heapq.heappush(heap, (d + e[2], e[1]))
        self.memo[k] = best
        return best


def clear(by):
    """A stretch's speed by its signs when the road is clear: the quicker of what they say at night (10pm to 6am; not the usual,
    as roads are often closed for work then). They show whole minutes, so on a
    short stretch that is well under the real speed, and comparing with 70 mph would show a queue all day. None: too few readings."""
    night = [s for w, s in by.items() if w * WIN % 86400 // 3600 in (22, 23, 0, 1, 2, 3, 4, 5)]
    return max(40, pct(night, 0.75)) if len(night) >= 8 else max(45, pct(by.values(), 0.9)) if len(by) >= 8 else None

def sign_times(words, road):
    """[(road, junction, minutes)] from a sign: "J5 3 MINS / J7 7 MINS", "TO J14 / 5 MINS", "M3 J9 12 MINS"."""
    return [(m[1] or road, m[2], int(m[3])) for m in re.finditer(r"(?:\b([AM]\d+) ?)?\bJ(\d+)\s*(?:/\s*)?(\d+)\s?MINS?\b(?! DELAY)", words.upper())]


def main():
    root, page = sys.argv[1], sys.argv[2]
    roads, mk = Roads(), marks(); log = list(rows(root, "log"))
    if not log: sys.exit("Nothing was collected.")
    w0, w1 = min(r["t"] for r in log) // WIN, max(r["t"] for r in log) // WIN; wins = range(w0, w1 + 1)
    N = len(roads.len); head = [heading(l) for l in roads.line]; mid = [l[len(l) // 2] for l in roads.line]

    # ---- buses: speeds on each piece, with the pieces just before and after put together
    got = collections.defaultdict(lambda: collections.defaultdict(list))
    for v, t, a, b, s in legs(root, mk["s"]):
        m = math.hypot(b[0] - a[0], b[1] - a[1]); brg = math.degrees(math.atan2(b[0] - a[0], b[1] - a[1])); n = max(1, math.ceil(m / 40))
        for p in {roads.at(a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n, brg) for i in range(n + 1)} - {None}: got[p][int(t // WIN)].append((v, s * MPH))
    cell = collections.defaultdict(list)
    for p in range(N): cell[roads.ref[p], int(mid[p][0] // 400), int(mid[p][1] // 400)].append(p)
    def close(p, far=350):
        gx, gy = int(mid[p][0] // 400), int(mid[p][1] // 400)
        return [q for i in (-1, 0, 1) for j in (-1, 0, 1) for q in cell.get((roads.ref[p], gx + i, gy + j), ())
                if turn(head[q], head[p]) < 50 and math.hypot(mid[q][0] - mid[p][0], mid[q][1] - mid[p][1]) < far]
    speed = [dict() for _ in range(N)]                       # piece -> {window: (mph, vehicles)}
    for p in range(N):
        near = [q for q in close(p) if q in got]; own = {w for q in close(p, 180) if q in got for w in got[q]}
        for w in own:
            by = collections.defaultdict(list)
            for q in near:
                for v, s in got[q].get(w, ()): by[v].append(s)
            speed[p][w] = (statistics.median([len(x) / sum(1 / max(s, 0.5) for s in x) for x in by.values()]), len(by))
    whole = collections.defaultdict(list)
    for p in range(N): whole[roads.ref[p]] += [s for s, n in speed[p].values()]
    usual = [pct([s for s, n in speed[p].values()], 0.75) if len(speed[p]) >= 8 else pct(whole[roads.ref[p]], 0.75) if len(whole[roads.ref[p]]) >= 8 else None for p in range(N)]

    # ---- motorway signs
    mw, signs, snaps = Motorways(roads, mk["j"]), {}, [r for r in rows(root, "highways") if r["what"] == "signs"]
    polls = {r["t"] // WIN for r in log if r["what"] == "signs" and r["ok"]}; bysign = [dict() for _ in range(N)]; nt = nok = 0
    for w in wins:
        if w not in polls: continue
        snap = next((r for r in reversed(snaps) if r["t"] < (w + 1) * WIN), None); found, now = [], {}
        for sid, where, road, lat, lon, words in texts_of_sign(snap["pages"]) if snap else ():
            if not words: continue
            now[sid] = (where, lat, lon, words)
            q = xy(lat, lon); done, spent, before = 0.0, 0, frozenset()
            for r, n, mins in sorted(sign_times(words, road), key=lambda x: x[2]):
                nt += 1; way = mw.way(q, r, n)
                if way is None: continue
                nok += 1; d, ps = way
                # (signs show whole minutes: on a short stretch that alone can look like a queue, so it gets the benefit of the doubt)
                if d - done > 1200 and mins > spent: found.append((d - done, (d - done) / 1609.34 / (max(0.5, mins - spent - (1 if d - done < 5000 else 0.5)) / 60), ps - before)); done, spent, before = d, mins, ps
        for L, s, ps in sorted(found, key=lambda x: -x[0]):  # (the shortest stretch last: it says the most about where it's slow)
            if s < 130:
                for p in ps: bysign[p][w] = min(s, 70)
        for sid, x in now.items():
            g = signs.setdefault(sid, [round(x[1], 5), round(x[2], 5), x[0], []])
            if not g[3] or g[3][-1][1] != x[3]: g[3].append([w - w0, x[3]])
        for sid, g in signs.items():
            if sid not in now and g[3] and g[3][-1][1]: g[3].append([w - w0, ""])

    # ---- colours: 1 free, 2 slow, 3 very slow; 4 to 6 the same from one bus only (less sure); 0 not known
    codes, val = [], [dict() for _ in range(N)]
    for p in range(N):
        # (a motorway with a long-term lower limit is only slow against that, but never against less than 45 mph)
        signed = clear(bysign[p]) or 65
        for w in wins:
            if w in bysign[p]: s, n, u = bysign[p][w], 9, signed
            elif w in speed[p] and usual[p]: (s, n), u = speed[p][w], usual[p]
            else: continue
            k = s / u; val[p][w] = ((1 if k > 0.7 or s > 45 else 2 if k > 0.42 else 3) + (0 if n > 1 else 3), s, u)
        codes.append("".join(str(val[p][w][0]) if w in val[p] else "0" for w in wins))

    if len(sys.argv) > 3:   # (only what was measured on that very piece or road; 0 = not known)
        fast = [round(clear(b) or 0) for b in bysign]
        json.dump(dict(usual=[round(u, 1) if u else 0 for u in usual], fast=fast), open(sys.argv[3], "w"), separators=(",", ":"))

    # ---- jams: slow pieces next to each other, at the same time or just after
    slow, seen, jams = {(p, w) for p in range(N) for w, x in val[p].items() if x[0] in (2, 3)}, set(), []
    for s in sorted(slow):
        if s in seen: continue
        seen.add(s); todo, group = [s], []
        while todo:
            p, w = todo.pop(); group.append((p, w))
            for q in close(p):
                for x in (w - 1, w, w + 1):
                    if (q, x) in slow and (q, x) not in seen: seen.add((q, x)); todo.append((q, x))
        ps, ws = {p for p, _ in group}, sorted({w for _, w in group}); length = sum(roads.len[p] for p in ps)
        if length < 300: continue
        x, y = statistics.mean(mid[p][0] for p in ps), statistics.mean(mid[p][1] for p in ps); h = head[min(ps, key=lambda p: math.hypot(mid[p][0] - x, mid[p][1] - y))]
        ref = roads.ref[group[0][0]]; pool = mk["j"] if roads.kind[group[0][0]] == "motorway" else mk["p"]
        if pool is mk["j"]: pool = [j for j in pool if (ref, j[1]) in mw.at and any(math.hypot(e[4][0] - j[0][0], e[4][1] - j[0][1]) < 400 for e in mw.at[ref, j[1]])] or mk["p"]
        near = min(pool, key=lambda m: math.hypot(m[0][0] - x, m[0][1] - y))
        jams.append(dict(road=ref, way=["north", "east", "south", "west"][round((h % 360) / 90) % 4] + "bound", near=("J" if len(near) == 2 else "") + near[1], a=ws[0] - w0, b=ws[-1] - w0 + 1,
            mph=round(statistics.median(val[p][w][1] for p, w in group)), usual=round(statistics.median(val[p][w][2] for p, w in group)), miles=round(length / 1609.34, 1), at=ll((x, y)),
            score=sum(roads.len[p] * (1 - min(1, val[p][w][1] / val[p][w][2])) for p, w in group)))
    jams.sort(key=lambda j: -j.pop("score")); jams = jams[:60]

    data = dict(start=w0 * WIN, times=[clock(w * WIN) for w in wins], codes=codes, refs=[roads.ref[p] for p in range(N)], big=[int(roads.kind[p] in ("motorway", "trunk")) for p in range(N)],
        lines=[[c for q in l for c in ll(q)] for l in roads.line], places=[[*ll(p), n, k] for p, n, k in mk["p"] if k in ("city", "town", "suburb", "village")],
        speeds=[{w - w0: round(x[1]) for w, x in v.items()} for v in val], usual=[round(u) if u else 0 for u in usual], signs=list(signs.values()), jams=jams)
    html = open(os.path.join(HERE, "map.html"), encoding="utf-8").read().replace("/*DATA*/null", json.dumps(data, separators=(",", ":")).replace("<", "\\u003c"))
    open(page, "w", encoding="utf-8").write(html)
    def until(j): a, b = clock((w0 + j["a"]) * WIN), clock((w0 + j["b"]) * WIN); return b[4:] if a[:3] == b[:3] else b
    say = [f"# Traffic map\n\n{clock(w0 * WIN)} to {clock((w1 + 1) * WIN)} (UK time). Journey times on signs that could be placed on the road: {nok} of {nt}.\n\n## Slowest places\n"]
    if len(wins) < 12: say.append("Too short a run to know each road's usual speed, so this only compares each road with itself.\n")
    if jams: say.append("| Road | Near | When | Speed | Usual | Length |\n|---|---|---|---|---|---|")
    say += [f"| {j['road']} {j['way']} | {j['near']} | {clock((w0 + j['a']) * WIN)} to {until(j)} | {j['mph']} mph | {j['usual']} mph | {j['miles']} mi |" for j in jams[:40]]
    text = "\n".join(say); print(text)
    if os.environ.get("GITHUB_STEP_SUMMARY"): open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8").write(text + "\n")


if __name__ == "__main__": main()
