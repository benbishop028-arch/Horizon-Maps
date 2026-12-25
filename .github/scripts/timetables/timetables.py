"""Usual traffic from bus timetables: the test for Southampton (part 2a of TRAFFIC_PLAN.md). Separate from the app and the live collector.

  python3 timetables.py <timetables.zip> [--day 2027-01-13] [--lanes lanes.json] [--live <folder from the traffic test>] [--out stretches.json]

A bus timed at 9 minutes at 6am and 15 at 5pm between the same stops on the same route is mostly held up by traffic. This compares each hour
with early and late, on the stretches the timetable is precise enough about, and says in plain words which roads and hours look slow. With
--live it also compares that with where the buses really were slow that day, against pass marks fixed before anyone saw the results.

The zip is the Bus Open Data Service's GTFS file. Open Government Licence v3.0.
"""
import argparse, collections, csv, datetime, io, json, math, os, statistics, sys, zipfile
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "traffic-test"))
from report import Roads, turn, xy

BOX = (-1.65, 50.80, -1.00, 51.27)              # (the same as the live collector's)
QUIET = lambda h: h < 6.5 or 20 <= h < 24        # early and late: hardly any traffic
MORNING, AFTERNOON = range(6, 11), range(14, 20)
SHORTEST, DWELL = 5, 4.0                         # minutes, as times are whole minutes; extra seconds at each stop when busy, until measured
SLOW, WELL = 0.7, 0.85                           # of the quiet speed: slow (as in the live traffic), and moving well
MARK_TOP, MARK_HOUR, MARK_FALSE, MARK_LEAST = 0.6, 0.7, 0.2, 24   # the pass marks (TRAFFIC_PLAN.md) and the fewest stretches worth judging by
avg = statistics.fmean


def table(z, name):
    try: f = z.open(name)
    except KeyError: return
    with f: yield from csv.DictReader(io.TextIOWrapper(f, encoding="utf-8-sig", newline=""))
def clock(s):
    h, m, x = s.split(":"); return int(h) * 60 + int(m) + int(x) / 60
def running(z, day):
    """The services that run on [day]."""
    d, name, on = day.strftime("%Y%m%d"), day.strftime("%A").lower(), set()
    for r in table(z, "calendar.txt"):
        if r[name] == "1" and r["start_date"] <= d <= r["end_date"]: on.add(r["service_id"])
    for r in table(z, "calendar_dates.txt"):
        if r["date"] == d: (on.add if r["exception_type"] == "1" else on.discard)(r["service_id"])
    return on


class Timetable:
    """The buses of one day that serve the area."""
    def __init__(self, path, day):
        z = zipfile.ZipFile(path); w, s, e, n = BOX; self.stop, self.name, inside = {}, {}, set()
        for r in table(z, "stops.txt"):
            try: a, o = float(r["stop_lat"]), float(r["stop_lon"])
            except ValueError: continue
            self.stop[r["stop_id"]] = xy(a, o); self.name[r["stop_id"]] = r["stop_name"]
            if s < a < n and w < o < e: inside.add(r["stop_id"])
        on = running(z, day); route = {r["route_id"]: (r.get("agency_id", ""), r.get("route_short_name") or r.get("route_long_name", "")) for r in table(z, "routes.txt")}
        trips = {r["trip_id"]: (*route.get(r["route_id"], ("", "?")), r.get("direction_id", ""), r.get("shape_id", "")) for r in table(z, "trips.txt") if r["service_id"] in on}
        self.calls, self.marked = collections.defaultdict(list), collections.Counter()
        for r in table(z, "stop_times.txt"):
            if r["trip_id"] not in trips: continue
            t = r.get("timepoint", ""); real = t != "0"   # (the format says blank means a real time)
            if r["stop_id"] in inside: self.marked["real" if t == "1" else "filled in" if t == "0" else "not said"] += 1
            if r["arrival_time"] and r["departure_time"]: self.calls[r["trip_id"]].append((int(r["stop_sequence"]), r["stop_id"], clock(r["arrival_time"]), clock(r["departure_time"]), real))
        for k in [k for k, c in self.calls.items() if not any(q[1] in inside for q in c)]: del self.calls[k]
        for c in self.calls.values(): c.sort()
        self.trips = {k: trips[k] for k in self.calls}; want = {t[3] for t in self.trips.values() if t[3]}; self.shape, self.inside = collections.defaultdict(list), inside
        for r in table(z, "shapes.txt"):
            if r["shape_id"] in want: self.shape[r["shape_id"]].append((int(r["shape_pt_sequence"]), xy(float(r["shape_pt_lat"]), float(r["shape_pt_lon"]))))
        for k in self.shape: self.shape[k] = [p for _, p in sorted(self.shape[k])]


def between(line, a, b):
    """The part of a bus's road from stop a to stop b (b after a), or None when they aren't on it."""
    def nearest(p, start):
        best = (1e9, 0, None)
        for i in range(start, len(line) - 1):
            (x, y), (u, v) = line[i], line[i + 1]; dx, dy = u - x, v - y
            t = max(0, min(1, ((p[0] - x) * dx + (p[1] - y) * dy) / (dx * dx + dy * dy or 1))); q = (x + t * dx, y + t * dy); d = math.hypot(p[0] - q[0], p[1] - q[1])
            if d < best[0] - 1: best = (d, i, q)
            elif best[0] < 40 and d > 400: break      # (past it: a later pass of the same stop is another matter)
        return best
    da, i, p = nearest(a, 0); db, j, q = nearest(b, i)
    return [p, *line[i + 1:j + 1], q] if da < 60 and db < 60 and j >= i else None
def long(l): return sum(math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(l, l[1:]))
def pieces(roads, line):
    """{road piece: metres of it} along a line."""
    o = collections.Counter()
    for a, b in zip(line, line[1:]):
        d = math.hypot(b[0] - a[0], b[1] - a[1])
        if d < 1: continue
        h = math.degrees(math.atan2(b[0] - a[0], b[1] - a[1])); n = max(1, round(d / 25))
        for i in range(n):
            p = roads.at(a[0] + (b[0] - a[0]) * (i + 0.5) / n, a[1] + (b[1] - a[1]) * (i + 0.5) / n, h)
            if p is not None: o[p] += d / n
    return o


class Stretch:
    """The road between two really timed stops, on one route: only the buses that go the usual way there."""
    def __init__(self, key, tt, roads, sample):
        self.route, self.stops, self.hours, self.why = key[0], key[1:], {}, ""
        ways = {w: (between(tt.shape[w], tt.stop[self.stops[0]], tt.stop[self.stops[1]]) if w in tt.shape else None) for w in {x[2] for x in sample}}
        size = {w: long(l) if l else 0 for w, l in ways.items()}; usual = collections.Counter(round(size[x[2]], -2) for x in sample).most_common(1)[0][0]
        near = [x for x in sample if abs(size[x[2]] - usual) <= max(60, 0.03 * usual)]; self.runs = [x[:2] for x in near]; self.way = statistics.median(x[3] for x in near)
        l = ways[near[0][2]]
        self.line = l; self.m = long(l) if l else 0; self.on = pieces(roads, l) if l else {}
        self.title = tt.name[self.stops[0]] + " to " + tt.name[self.stops[-1]]
        self.ref = collections.Counter({roads.ref[p]: 0 for p in self.on}); [self.ref.update({roads.ref[p]: m}) for p, m in self.on.items()]
    def work(self, dwell, lanes):
        """Sets the share of the quiet speed for each hour, or says why it can't be known."""
        quiet = [t for d, t in self.runs if QUIET(d / 60)]; by = collections.defaultdict(list)
        for d, t in self.runs: by[int(d // 60)].append(t)
        if len(quiet) < 2: self.why = "too few early or late buses"; return self
        q = avg(quiet)
        if q < SHORTEST: self.why = "too short"; return self
        if not self.line: self.why = "no line of its road"; return self
        if sum(self.on.values()) < 0.5 * self.m: self.why = "not on the main roads"; return self
        if sum(m for p, m in self.on.items() if p in lanes) > 0.25 * self.m: self.why = "bus lanes"; return self
        if self.m / (q * 60) > 31: self.why = "impossibly fast"; return self
        hour = {h: avg(v) for h, v in by.items() if len(v) >= 2 and h < 24}
        if len(hour) < 6: self.why = "too few hours"; return self
        if max(hour.values()) - min(hour.values()) < 0.5: self.why = "the same time all day"; return self
        on = self.way                                  # (stops on the way, where the longer wait isn't traffic)
        self.hours = {h: min(1.0, q / max(0.1, t - (0 if QUIET(h + 0.5) else on * dwell / 60))) for h, t in hour.items()}
        self.kmh = self.m / q * 0.06; return self
    def worst(self, hours):
        k = [h for h in hours if h in self.hours]; return min(k, key=lambda h: self.hours[h]) if k else None


def stretches(tt, roads, dwell=DWELL, lanes=frozenset()):
    legs, first = {}, collections.defaultdict(list)
    for k, c in tt.calls.items():
        real = [i for i, q in enumerate(c) if q[4]]; o = legs[k] = []
        # (the last stretch of a route is left out: spare time is hidden there)
        for a, b in list(zip(real, real[1:]))[:-1]:
            fine = all(q[1] in tt.inside for q in c[a:b + 1]) and not any(q[3] - q[2] >= 1 for q in c[a + 1:b])
            o.append((c[a], c[b], b - a - 1) if fine else None)
            if fine: first[tt.trips[k][:3], c[a][1], c[b][1]].append(c[b][2] - c[a][3])
    # (times are whole minutes, so stretches that are too short by themselves are joined to the next, the same way for every bus)
    quick = {k: sorted(v)[len(v) // 10] for k, v in first.items()}; runs = collections.defaultdict(list)
    for k, o in legs.items():
        route, shape = tt.trips[k][:3], tt.trips[k][3]; start = None
        for x in [*o, None]:
            if x is None or (start and start[1][1] != x[0][1]): start = None
            if x is None: continue
            a, b, on = x
            if start and b[1] != start[0][1] and not a[3] - a[2] >= 1: start = [start[0], b, start[2] + on + 1, start[3] + quick[route, a[1], b[1]]]
            else: start = [a, b, on, quick[route, a[1], b[1]]]
            if start[3] >= SHORTEST: runs[route, start[0][1], b[1]].append((start[0][3], b[2] - start[0][3], shape, start[2])); start = None
        if start: runs[route, start[0][1], start[1][1]].append((start[0][3], start[1][2] - start[0][3], shape, start[2]))
    return [Stretch(k, tt, roads, v).work(dwell, lanes) for k, v in runs.items() if len(v) >= 8]


def apart(l):
    """The stretches with several routes over the same road counted once: the one with most buses speaks for them."""
    kept, have = [], collections.Counter()
    for s in sorted(l, key=lambda s: -len(s.runs)):
        if sum(m for p, m in s.on.items() if p in have) <= 0.5 * sum(s.on.values()): kept.append(s); have.update(s.on.keys())
    return kept


class Live:
    """How fast the buses really went on each road piece in each hour of the collected day."""
    def __init__(self, folder, roads):
        from map import UK, legs, marks
        stops = marks()["s"]; got = collections.defaultdict(lambda: collections.defaultdict(list)); self.roads = roads; days = collections.Counter()
        for v, t, a, b, s in legs(folder, stops):
            at = datetime.datetime.fromtimestamp(t, UK); days[at.date().isoformat()] += 1
            h = math.degrees(math.atan2(b[0] - a[0], b[1] - a[1])); n = max(1, math.ceil(math.hypot(b[0] - a[0], b[1] - a[1]) / 40))
            for p in {roads.at(a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n, h) for i in range(n + 1)} - {None}: got[p][at.hour].append(s)
        self.v = {p: {h: len(s) / sum(1 / max(x, 0.3) for x in s) for h, s in by.items()} for p, by in got.items()}; self.days = dict(days)
    def hours(self, s):
        """The share of the quiet speed in each hour along a stretch, where at least 60% of it was heard from."""
        time = {}
        for h in range(24):
            k = [(m, self.v[p][h]) for p, m in s.on.items() if h in self.v.get(p, ())]; m = sum(x[0] for x in k)
            if m >= 0.6 * sum(s.on.values()): time[h] = sum(a / b for a, b in k) / m
        q = [t for h, t in time.items() if QUIET(h + 0.5)]
        if len(q) < 2 or len(time) < 8: return {}
        return {h: min(1.0, avg(q) / t) for h, t in time.items()}


def dwell_of(folder):
    """The extra seconds a bus really stands at each stop at busy times, from the live positions; None: too little to tell."""
    from map import UK, marks
    from report import rows, when
    grid = collections.defaultdict(list)
    for i, (p, *_) in enumerate(marks()["s"]): grid[int(p[0] // 40), int(p[1] // 40)].append((i, p))
    def stop(x, y):
        k = [(math.hypot(p[0] - x, p[1] - y), i) for a in (-1, 0, 1) for b in (-1, 0, 1) for i, p in grid.get((int(x // 40) + a, int(y // 40) + b), ())]
        return min(k)[1] if k and min(k)[0] < 35 else None
    track, stood, passed = collections.defaultdict(set), collections.Counter(), collections.Counter()
    for t, v, op, line, at, lat, lon in rows(folder, "buses"):
        p = when(at)
        if p is not None and -60 < t - p < 300: track[v].add((p, *xy(lat, lon)))
    for ps in track.values():
        ps, last, wait = sorted(ps), None, 0.0
        for a, b in zip(ps, ps[1:]):
            dt, d = b[0] - a[0], math.hypot(b[1] - a[1], b[2] - a[2]); h = datetime.datetime.fromtimestamp(a[0], UK).hour
            band = "quiet" if QUIET(h + 0.5) else "busy" if h in (7, 8, 16, 17) else ""
            if dt <= 0 or dt > 75 or d / dt > 38: last = None; continue
            if d < 12:
                wait += dt; s = stop(a[1], a[2])
                if s is not None and band and wait < 120: stood[band] += dt      # (longer than that is a planned wait)
            else: wait = 0.0
            for i in range(max(1, int(d // 25))):
                f = i / max(1, int(d // 25)); s = stop(a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f)
                if s is not None and s != last and band: passed[band] += 1
                if s is not None: last = s
    return max(0.0, stood["busy"] / passed["busy"] - stood["quiet"] / passed["quiet"]) if min(passed["busy"], passed["quiet"]) >= 500 else None


def judge(good, live):
    """What the two say about the same stretches: (lines of the report, passed or not, or None when there is too little to judge by)."""
    both = [(s, l) for s in apart(good) if (l := live.hours(s))]; busy = [7, 8, 9, 16, 17, 18]
    low = lambda d: min((d[h] for h in busy if h in d), default=1.0)
    o = [f"Stretches both know: **{len(both)}**", ""]
    if len(both) < MARK_LEAST: return o + [f"**Too few to judge by** (at least {MARK_LEAST} are needed). Neither a pass nor a fail."], None
    order = sorted(both, key=lambda x: low(x[0].hours)); n = len(both) // 4; quarter = {id(s) for s, _ in order[:n]}
    top = sorted(both, key=lambda x: low(x[1]))[:n]; hit = sum(id(s) in quarter for s, _ in top)
    same = all_ = 0
    for s, l in both:
        for part in (MORNING, AFTERNOON):
            a = s.worst(part); k = [h for h in part if h in l]
            if a is None or len(k) < 3 or min(l[h] for h in k) > WELL: continue       # (no busiest hour to find)
            all_ += 1; same += abs(a - min(k, key=lambda h: l[h])) <= 1
    slow = [(s, l) for s, l in both if min(s.hours.values()) < SLOW]; wrong = sum(min(l.values()) > WELL for _, l in slow)
    marks = [("The slowest quarter live, also in the timetables' slowest quarter (25% would be luck)", f"{hit} of {n}", f"{MARK_TOP:.0%} or more", hit / n >= MARK_TOP),
             ("Busiest hour within an hour of the live one", f"{same} of {all_}", f"{MARK_HOUR:.0%} or more", all_ > 0 and same / all_ >= MARK_HOUR),
             ("Called slow, but moving well all day", f"{wrong} of {len(slow)}", f"{MARK_FALSE:.0%} or fewer", len(slow) > 0 and wrong / len(slow) <= MARK_FALSE)]
    ok = all(m[3] for m in marks)
    o += ["| Test | Result | Pass mark | |", "|---|---|---|---|"] + [f"| {a} | {b} | {c} | {'pass' if d else '**fail**'} |" for a, b, c, d in marks]
    o += ["", "**Passed.**" if ok else "**Failed: stop here and look at why.**", "", "The slowest quarter live, to check against the jams noted by hand and the motorway signs:", "",
          "| Road | Between | Live | Timetable |", "|---|---|---|---|"]
    return o + [f"| {road(s)} | {s.title} | {low(l):.0%} | {low(s.hours):.0%} |" for s, l in top], ok
def road(s): return ", ".join(r for r, _ in s.ref.most_common(2))


def main():
    a = argparse.ArgumentParser(); a.add_argument("zip"); a.add_argument("--day", default="2027-01-13"); a.add_argument("--lanes"); a.add_argument("--live"); a.add_argument("--out"); a = a.parse_args()
    day = datetime.date.fromisoformat(a.day); roads = Roads(); tt = Timetable(a.zip, day); lanes = set()
    if a.lanes and os.path.exists(a.lanes):
        try:
            for w in json.load(open(a.lanes))["elements"]:
                l = [xy(p["lat"], p["lon"]) for p in w.get("geometry", [])]; lanes.update(pieces(roads, l)); lanes.update(pieces(roads, l[::-1]))
        except (ValueError, KeyError): lanes = set()
    dwell = dwell_of(a.live) if a.live else None
    l = stretches(tt, roads, DWELL if dwell is None else dwell, lanes); good = [s for s in l if s.hours]; n = sum(tt.marked.values())
    print(f"# Usual traffic from timetables: Southampton, {day:%A %d %B %Y}\n\n{len(tt.calls)} buses that day, {n} calls at stops in the area.\n")
    if not tt.calls: sys.exit("::error::No buses that day: the timetables don't reach that far, or it's the wrong region")
    print("## Are the times real?\n\n| Time at the stop | Share |\n|---|---|"); [print(f"| {k} | {v / n:.0%} |") for k, v in tt.marked.most_common()]
    if tt.marked["real"] < 0.05 * n: print("\n**Hardly any stops are marked as really timed, so this can't be trusted.**")
    print(f"\n## What could be used\n\n**{len(good)}** stretches of {len(l)}, on {len({p for s in good for p in s.on})} of {len(roads.len)} road pieces. Counting each road once: **{len(apart(good))}** (at least {MARK_LEAST} are needed for a fair comparison). "
          f"Bus lanes: {'known on ' + str(len(lanes)) + ' pieces' if lanes else '**not known this time**'}. Extra time at each stop when busy: {DWELL if dwell is None else dwell:.0f} s ({'a guess' if dwell is None else 'measured'}).\n\n| Left out because | Stretches |\n|---|---|")
    [print(f"| {k} | {v} |") for k, v in collections.Counter(s.why for s in l if s.why).most_common()]
    print("\n## The slowest\n\nThe speed in the slowest hour, against early and late.\n\n| Road | Between | Route | Slowest hour | Speed |\n|---|---|---|---|---|")
    for s in sorted(apart(good), key=lambda s: min(s.hours.values()))[:25]: h = s.worst(range(24)); print(f"| {road(s)} | {s.title} | {s.route[1]} | {h}:00 | {s.hours[h]:.0%} |")
    hours = {h: [s.hours[h] for s in good if h in s.hours] for h in range(24)}
    print("\n## Through the day\n\n| Hour | Average speed against quiet | Stretches |\n|---|---|---|"); [print(f"| {h}:00 | {avg(v):.0%} | {len(v)} |") for h, v in hours.items() if v]
    ok = None
    if a.live: v = Live(a.live, roads); print("\n## Against the live buses\n\nCollected on: " + ", ".join(sorted(v.days)) + "\n"); o, ok = judge(good, v); print("\n".join(o))
    if a.out: json.dump([{"route": s.route, "between": s.title, "roads": dict(s.ref), "metres": round(s.m), "quiet_mph": round(s.kmh / 1.609, 1), "hours": {h: round(x, 2) for h, x in sorted(s.hours.items())}, "pieces": sorted(s.on)} for s in good], open(a.out, "w"))
    print("\nTimetables: Bus Open Data Service, Department for Transport. Open Government Licence v3.0. Roads and stops © OpenStreetMap contributors.")


if __name__ == "__main__": main()
