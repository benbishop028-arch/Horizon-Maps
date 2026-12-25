"""
The search file format (shared by build_search.py and read by the app's OfflineSearchDb.kt). One SQLite file, opened read-only
on the phone. FTS4, not FTS5: FTS4 is built into every Android version the app runs on, FTS5 isn't.

  meta(k, v)                       format, region, kind ("osm" or "open"), built, sources (comma separated source ids)
  place(id, kind, cat, name, area, lat, lon, weight)
                                   towns, streets and places. kind: 1 city, 2 town, 3 village, 4 suburb or hamlet, 5 street,
                                   6 a place (shop, business, landmark); cat is its type in words ("Supermarket"), area the
                                   town it's in. lat/lon are degrees x 100 000 (whole numbers take less room than decimals).
  place_fts(name, area, cell)      FTS4 index over place (content="place"), tokenizer unicode61, so every word of a name or its
                                   town can be found by its first letters ("tes* sou*"). cell is the 1 degree square the place
                                   is in, as one word ("c50758", see cell()), so a search can ask for nearby squares first:
                                   "high st* cell:c50758". prefix="2" keeps two-letter beginnings ("st*") quick to look up.
  addr(street, num, pc, lat, lon)  house numbers: street is the place id of the street (kind 5). With "thin" in meta, those the app can
                                   place to within 25 m from their neighbours are left out (house_numbers.py)
  near(kind, lat, lon, tags)       (OpenStreetMap file only) fuel, chargers, car parks, food and so on, with or without a name, for
                                   "what's near me". kind is NEAR below; tags the few tags the app shows, as JSON.
  postcode(key, label, lat, lon)   key = lower case, no spaces ("so171bj"); label as written ("SO17 1BJ"). Districts too ("so17").

Two files are never mixed: search-osm.sqlite holds OpenStreetMap data only (ODbL), search-open.sqlite the other open data
(Ordnance Survey, Overture places and addresses), each with its own sources in meta.
"""
import json, math, os, re, sqlite3, sys, unicodedata

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import house_numbers

FORMAT = 1
KIND = {"city": 1, "town": 2, "village": 3, "suburb": 4, "hamlet": 4, "street": 5, "place": 6}
# (the app has the same numbers: NearFiles.kt)
NEAR = {"fuel": 1, "charging": 2, "parking": 3, "food": 4, "coffee": 5, "groceries": 6, "toilets": 7, "services": 8, "lorrypark": 9}
NEAR_SQL = "CREATE TABLE near(kind INTEGER, lat INTEGER, lon INTEGER, tags TEXT);"
# how far a town reaches, in km, when a street or shop is given the nearest one as its "area"
REACH = {1: 15.0, 2: 7.0, 3: 2.5, 4: 1.5}


def norm(s):
    """Lower case, accents off, punctuation as spaces: the key two spellings of one street name share."""
    s = unicodedata.normalize("NFKD", s.lower())
    s = "".join(c for c in s if not unicodedata.combining(c))
    return " ".join(re.split(r"[^\w]+", s)).strip()


def cell(lat, lon):
    """The 1 degree square a point is in, as a word: "c" + (floor(lat) + 90) * 360 + (floor(lon) + 180). The app makes the same."""
    return "c%d" % ((int(math.floor(lat)) + 90) * 360 + int(math.floor(lon)) + 180)


def e5(x):
    return int(round(x * 100000))


class Towns:
    """Every named town and suburb, on a 0.1 degree grid, so each street or shop can be given the town it's in."""
    def __init__(self):
        self.grid = {}

    def add(self, name, kind, lat, lon):
        if kind not in REACH or not name: return
        self.grid.setdefault((int(math.floor(lat * 10)), int(math.floor(lon * 10))), []).append((name, kind, lat, lon))

    def near(self, lat, lon):
        gy, gx = int(math.floor(lat * 10)), int(math.floor(lon * 10))
        best, score = "", 1.0
        cl = math.cos(math.radians(lat))
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                for (name, kind, y, x) in self.grid.get((gy + dy, gx + dx), ()):
                    d = math.hypot((y - lat) * 111.2, (x - lon) * 111.2 * cl)
                    s = d / REACH[kind]
                    # (a suburb beats the city it's in when both reach: it says more)
                    if kind == 4: s *= 0.8
                    if s < score: best, score = name, s
        return best


class Writer:
    def __init__(self, path, region, kind, built, sources):
        if os.path.exists(path): os.remove(path)
        self.db = sqlite3.connect(path)
        self.db.execute("PRAGMA page_size=4096")
        self.db.execute("PRAGMA journal_mode=OFF")
        self.db.execute("PRAGMA synchronous=OFF")
        self.db.executescript("""
            CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT);
            CREATE TABLE place(id INTEGER PRIMARY KEY, kind INTEGER, cat TEXT, name TEXT, area TEXT, cell TEXT, lat INTEGER, lon INTEGER, weight INTEGER);
            CREATE TABLE addr(street INTEGER, num TEXT, pc TEXT, lat INTEGER, lon INTEGER);
            CREATE TABLE postcode(key TEXT PRIMARY KEY, label TEXT, lat INTEGER, lon INTEGER) WITHOUT ROWID;
        """ + (NEAR_SQL if kind == "osm" else ""))
        self.meta = {"format": str(FORMAT), "region": region, "kind": kind, "built": built, "sources": ",".join(sources)}
        self.streets = {}   # (norm name, norm area or grid cell) -> [id, weight]
        self.seen = set()
        self.next_id = 1
        self.places = []
        self.addrs = []
        self.nears = []
        self.counts = {"places": 0, "streets": 0, "addresses": 0, "postcodes": 0}

    def _flush(self):
        if self.places:
            self.db.executemany("INSERT INTO place VALUES (?,?,?,?,?,?,?,?,?)", self.places); self.places = []
        if self.addrs:
            self.db.executemany("INSERT INTO addr VALUES (?,?,?,?,?)", self.addrs); self.addrs = []
        if self.nears:
            self.db.executemany("INSERT INTO near VALUES (?,?,?,?)", self.nears); self.nears = []

    def place(self, kind, cat, name, area, lat, lon, weight=0):
        name = (name or "").strip()
        if not name: return None
        key = (kind, norm(name), round(lat, 2), round(lon, 2))
        if key in self.seen: return None
        self.seen.add(key)
        pid = self.next_id; self.next_id += 1
        self.places.append((pid, kind, cat or "", name, area or "", cell(lat, lon), e5(lat), e5(lon), int(weight)))
        self.counts["places"] += 1
        if len(self.places) >= 50000: self._flush()
        return pid

    def near(self, kind, tags, lat, lon):
        self.nears.append((NEAR[kind], e5(lat), e5(lon), json.dumps(tags, ensure_ascii=False, separators=(",", ":"))))
        self.counts["nearby"] = self.counts.get("nearby", 0) + 1
        if len(self.nears) >= 50000: self._flush()

    def street(self, name, area, lat, lon):
        """The street's place id, made the first time it's seen in that town (or, with no town, that 2 km square)."""
        name = (name or "").strip()
        if not name: return None
        k = (norm(name), norm(area) if area else (round(lat * 50), round(lon * 50)))
        s = self.streets.get(k)
        if s: s[1] += 1; return s[0]
        pid = self.next_id; self.next_id += 1
        self.places.append((pid, KIND["street"], "", name, area or "", cell(lat, lon), e5(lat), e5(lon), 0))
        self.streets[k] = [pid, 1]
        self.counts["streets"] += 1
        if len(self.places) >= 50000: self._flush()
        return pid

    def address(self, street, num, pc, area, lat, lon):
        num = (num or "").strip()
        sid = self.street(street, area, lat, lon)
        if sid is None or not num: return
        self.addrs.append((sid, num.lower(), (pc or "").strip().upper(), e5(lat), e5(lon)))
        self.counts["addresses"] += 1
        if len(self.addrs) >= 100000: self._flush()

    def postcodes(self, rows):
        """rows: (key, label, lat, lon). Later rows don't replace earlier ones."""
        n = 0
        for key, label, lat, lon in rows:
            cur = self.db.execute("INSERT OR IGNORE INTO postcode VALUES (?,?,?,?)", (key, label, e5(lat), e5(lon)))
            n += cur.rowcount
        self.counts["postcodes"] += n

    def thin(self):
        """Leaves out the house numbers the app can place by itself."""
        self._flush(); self.db.execute("CREATE TABLE addr2(street INTEGER, num TEXT, pc TEXT, lat INTEGER, lon INTEGER)")
        rows, of, out, n = [], None, [], 0
        def done():
            nonlocal n
            for r in house_numbers.needed(rows): out.append((of,) + r); n += 1
        for r in self.db.execute("SELECT street, num, pc, lat, lon FROM addr ORDER BY street, num"):
            if r[0] != of:
                if rows: done()
                of, rows = r[0], []
                if len(out) >= 100000: self.db.executemany("INSERT INTO addr2 VALUES (?,?,?,?,?)", out); out.clear()
            rows.append(r[1:])
        if rows: done()
        self.db.executemany("INSERT INTO addr2 VALUES (?,?,?,?,?)", out)
        self.db.execute("DROP TABLE addr"); self.db.execute("ALTER TABLE addr2 RENAME TO addr")
        print("House numbers: %d, of which %d are stored and the app places the rest" % (self.counts["addresses"], n))
        self.counts["stored"] = n; self.meta["thin"] = "1"

    def finish(self):
        self._flush()
        # a street's weight is how many house numbers it has (so the busy High Street comes before a lane of the same name)
        self.db.executemany("UPDATE place SET weight=? WHERE id=?", [(w, i) for (i, w) in self.streets.values() if w > 1])
        self.db.execute("CREATE INDEX addr_street ON addr(street, num)")
        if self.meta["kind"] == "osm": self.db.execute("CREATE INDEX near_at ON near(kind, lat)")
        self.db.execute('CREATE VIRTUAL TABLE place_fts USING fts4(content="place", name, area, cell, prefix="2", tokenize=unicode61)')
        self.db.execute("INSERT INTO place_fts(place_fts) VALUES('rebuild')")
        self.db.execute("INSERT INTO place_fts(place_fts) VALUES('optimize')")
        for k, v in self.counts.items(): self.meta["count_" + k] = str(v)
        self.db.executemany("INSERT INTO meta VALUES (?,?)", list(self.meta.items()))
        self.db.commit()
        self.db.execute("VACUUM")
        self.db.close()
        return self.counts
