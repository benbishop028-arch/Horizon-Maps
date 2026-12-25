"""python3 -m unittest timetables_test.py: made-up buses on Southampton's real roads, where the right answer is known."""
import contextlib, csv, datetime, gzip, io, json, math, os, sys, tempfile, unittest, zipfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import timetables as T
from map import ll
from report import Roads
DAY = datetime.date(2027, 1, 13)
ROADS = Roads()


def lines(n, least=3500):
    """[n] bits of real road of about [least] metres, each made of pieces that follow on from each other."""
    start = {}
    for i, l in enumerate(ROADS.line):
        if ROADS.kind[i] != "motorway": start.setdefault((round(l[0][0]), round(l[0][1])), []).append(i)
    used, out = set(), []
    for i in range(len(ROADS.line)):
        if i in used or ROADS.kind[i] == "motorway": continue
        ps, l, own = [i], list(ROADS.line[i]), {i}
        while T.long(l) < least:
            nxt = [j for j in start.get((round(l[-1][0]), round(l[-1][1])), []) if j not in used and j not in own and T.turn(math.degrees(math.atan2(l[-1][0] - l[-2][0], l[-1][1] - l[-2][1])), math.degrees(math.atan2(ROADS.line[j][1][0] - ROADS.line[j][0][0], ROADS.line[j][1][1] - ROADS.line[j][0][1]))) < 60]
            if not nxt: break
            own.add(nxt[0]); l += ROADS.line[nxt[0]][1:]
        if T.long(l) >= least and math.hypot(l[-1][0] - l[0][0], l[-1][1] - l[0][1]) > 0.6 * least: used |= own; out.append(l)
        if len(out) == n: break
    return out
def part(l, a, b):
    """The point [f] of the way along."""
    want, o = [a * T.long(l), b * T.long(l)], []
    for w in want:
        for p, q in zip(l, l[1:]):
            d = math.dist(p, q)
            if w <= d: o.append((p[0] + (q[0] - p[0]) * w / d, p[1] + (q[1] - p[1]) * w / d)); break
            w -= d
        else: o.append(l[-1])
    return o


def busy(h, peak): return 1.0 if h < 7 or h >= 20 else peak if h in (8, 17) else 1 + (peak - 1) * 0.4
def make(path, routes, marks=True, waits=False):
    """A GTFS file: each of [routes] is (line, slowest hour's times as long). Stops at 5%, 50% and 95%, and one just past the end."""
    F = {"stops": [["stop_id", "stop_name", "stop_lat", "stop_lon"]], "routes": [["route_id", "agency_id", "route_short_name"]], "trips": [["route_id", "service_id", "trip_id", "direction_id", "shape_id"]],
         "stop_times": [["trip_id", "arrival_time", "departure_time", "stop_id", "stop_sequence", "timepoint"]], "shapes": [["shape_id", "shape_pt_lat", "shape_pt_lon", "shape_pt_sequence"]],
         "calendar": [["service_id", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday", "start_date", "end_date"], ["wk", 1, 1, 1, 1, 1, 0, 0, "20270101", "20270601"], ["sun", 0, 0, 0, 0, 0, 0, 1, "20270101", "20270601"]],
         "calendar_dates": [["service_id", "date", "exception_type"]]}
    t = lambda m: f"{int(m) // 60:02d}:{int(m) % 60:02d}:00"
    for r, (l, peak) in enumerate(routes):
        F["routes"].append([r, "X", str(r)])
        for i, p in enumerate(l): F["shapes"].append([r, *ll(p), i])
        for i, f in enumerate((0.05, 0.5, 0.95, 1.0)): F["stops"].append([f"{r}-{i}", f"Stop {r}-{i}", *ll(part(l, f, f)[0])])
        for h in range(5, 23):
            for m in (0, 20, 40):
                for s in ("wk", "sun"):
                    k = f"{r}-{h}-{m}-{s}"; F["trips"].append([r, s, k, 0, r]); a = h * 60 + m; b = a + round(9 * busy(h, peak)); mid = (a + b) // 2
                    F["stop_times"] += [[k, t(a), t(a), f"{r}-0", 1, 1], [k, t(mid), t(mid + (3 if waits else 0)), f"{r}-1", 2, 0 if marks else ""], [k, t(b), t(b), f"{r}-2", 3, 1], [k, t(b + 9), t(b + 9), f"{r}-3", 4, 1]]
    with zipfile.ZipFile(path, "w") as z:
        for n, rows in F.items():
            s = io.StringIO(); csv.writer(s).writerows(rows); z.writestr(n + ".txt", s.getvalue())
def drive(folder, routes, moved=0):
    """What the traffic test would have collected with buses going at those speeds, their slow hours [moved] later."""
    os.makedirs(folder, exist_ok=True); day = datetime.datetime(2027, 1, 13, tzinfo=datetime.timezone.utc).timestamp()
    with gzip.open(os.path.join(folder, "buses.jsonl.gz"), "wt") as f:
        for r, (l, peak) in enumerate(routes):
            for h in range(5, 23):
                for m in (0, 30):
                    v = T.long(l) / 540 / busy(h - moved, peak); at = day + h * 3600 + m * 60; n = int(T.long(l) / v / 20)
                    for i in range(n):
                        a, o = ll(part(l, i / n, i / n)[0]); f.write(json.dumps([at + i * 20, f"X/{r}-{h}-{m}", "X", str(r), datetime.datetime.fromtimestamp(at + i * 20, datetime.timezone.utc).isoformat(), a, o]) + "\n")
    return folder


class TimetableTest(unittest.TestCase):
    @classmethod
    def setUpClass(c): c.dir = tempfile.TemporaryDirectory(); c.lines = lines(60)
    @classmethod
    def tearDownClass(c): c.dir.cleanup()
    def good(self, routes, day=DAY, dwell=0, lanes=frozenset(), **k):
        p = os.path.join(self.dir.name, "t.zip"); make(p, routes, **k); tt = T.Timetable(p, day); return tt, T.stretches(tt, ROADS, dwell, lanes)

    def test_finds_the_slow_hour_and_leaves_the_last_stretch_out(self):
        tt, l = self.good([(self.lines[0], 2.0)]); self.assertEqual(54, len(tt.calls)); self.assertEqual(1, len(l)); s = l[0]
        self.assertEqual("", s.why); self.assertAlmostEqual(0.5, s.hours[8], 1); self.assertAlmostEqual(1.0, s.hours[5], 1); self.assertIn(s.worst(T.AFTERNOON), (17,)); self.assertGreater(len(s.on), 5)
    def test_longer_waits_at_stops_are_not_traffic(self):
        a = self.good([(self.lines[0], 1.5)])[1][0].hours[8]; b = self.good([(self.lines[0], 1.5)], dwell=60)[1][0].hours[8]; self.assertGreater(b, a + 0.03)
    def test_same_time_all_day_says_nothing(self): self.assertEqual("the same time all day", self.good([(self.lines[0], 1.0)])[1][0].why)
    def test_bus_lanes_are_not_known(self): self.assertEqual("bus lanes", self.good([(self.lines[0], 2.0)], lanes=set(range(len(ROADS.line))))[1][0].why)
    def test_planned_waits_are_left_out(self): self.assertEqual([], self.good([(self.lines[0], 2.0)], waits=True)[1])
    def test_only_that_days_buses(self):
        self.assertEqual(54, len(self.good([(self.lines[0], 2.0)], datetime.date(2027, 1, 17))[0].calls)); self.assertEqual(0, len(self.good([(self.lines[0], 2.0)], datetime.date(2028, 1, 12))[0].calls))
    def test_a_stop_passed_twice_uses_the_first_way_round(self):
        l = [(0, 0), (1000, 0), (1000, 1000), (0, 1000), (0, 0), (-1000, 0)]; self.assertAlmostEqual(1000, T.long(T.between(l, (0, 0), (1000, 0))), 0); self.assertIsNone(T.between(l, (0, 0), (500, 5000)))
    def judged(self, routes, really, moved=0):
        return T.judge([s for s in self.good(routes)[1] if s.hours], T.Live(drive(os.path.join(self.dir.name, f"live{moved}{len(really)}{really[0][1]}"), really, moved), ROADS))
    def test_passes_when_they_agree_and_fails_when_they_dont(self):
        n = len(self.lines); self.assertGreaterEqual(n, 45); routes = [(l, 1.25 + 1.25 * i / n) for i, l in enumerate(self.lines)]
        o, ok = self.judged(routes, routes); self.assertTrue(ok, "\n".join(o))
        o, ok = self.judged(routes, [(l, 1.25 + 1.25 * (n - 1 - i) / n) for i, l in enumerate(self.lines)]); self.assertFalse(ok, "\n".join(o))
        o, ok = self.judged(routes, routes, 3); self.assertFalse(ok, "\n".join(o))
    def test_too_little_is_neither(self): r = [(l, 2.0) for l in self.lines[:5]]; self.assertIsNone(self.judged(r, r)[1])
    def test_the_report_reads_through(self):
        p, live = os.path.join(self.dir.name, "r.zip"), drive(os.path.join(self.dir.name, "liver"), [(l, 2.0) for l in self.lines[:5]]); make(p, [(l, 2.0) for l in self.lines[:5]]); out = os.path.join(self.dir.name, "o.json"); sys.argv = ["x", p, "--live", live, "--out", out]
        with contextlib.redirect_stdout(io.StringIO()) as s: T.main()
        self.assertIn("Too few to judge", s.getvalue()); self.assertEqual(5, len(json.load(open(out))))


if __name__ == "__main__": unittest.main()
