"""
Cuts an area's search files (searchdb.py) into small pieces, so the app can fetch just the places it needs instead of the whole
area (SEARCH_ROUTES_PLAN.md, part A). Every piece is a search file like any other, in the same format, so the app reads it with the
same code. OpenStreetMap's data and the other open data stay in separate files here too.

  python3 -I pieces.py --region pack-great-britain --built 2026-12-21 --out DIR search-osm.sqlite search-open.sqlite

  DIR/main-osm.gz, main-open.gz          towns, suburbs, airports and stations, and postcode districts of the whole area: where to look next
  DIR/towns.gz                           its cities and towns alone: for searches just over the border
  DIR/<lat>_<lon>_<size>-osm.gz, -open.gz  everything in one square. lat and lon are its south-west corner and size its side, in
                                         steps of 0.05 degrees. Busy squares are cut into four until each is small
  DIR/near-<lat>_<lon>.gz                fuel, chargers, car parks, food...: only the "near" table, in squares of 0.5 degrees
  DIR/index.json                         the squares, with each file's size: [lat, lon, size, osm bytes, open bytes], and in
                                         "near" those of the near files: [lat, lon, bytes]

A street's house numbers go with the street, even where the road crosses into the next square.
"""
import argparse, collections, gzip, json, multiprocessing, os, re, sqlite3, sys, tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import searchdb

NEAR = 10          # a "near" square's side, in steps
STEP = 5000        # 0.05 degrees, in the files' own units (degrees x 100 000)
TOP = 32           # the largest square, in steps (1.6 degrees)
KINDS = ("osm", "open")
# rough packed bytes for a row: only for deciding where to cut
COST = {"place": 75, "addr": 13, "postcode": 11}
FAR = ("Airport", "Aerodrome", "Station", "Train station", "Railway Station")   # found from anywhere, like towns
# ...and from the OpenStreetMap file, the well known ones of these (see build_search.py)
KNOWN = ("Attraction", "Zoo", "Theme park", "Water park", "Aquarium", "Museum", "Gallery", "Castle", "Stadium", "Mall", "Hospital", "University",
         "Theatre", "Arts centre", "Events venue", "Conference centre", "Exhibition centre", "Ferry terminal", "Outlet mall", "Archaeological site", "Pier")
# whole postcodes that come in their hundreds of thousands (Britain, the Netherlands, Canada, Ireland), and how much of the end goes to leave
# the part that says where to look: the same as WHOLE_POSTCODES in SearchPieces.kt
WHOLE = [(re.compile(r), n) for r, n in ((r"[a-z]{1,2}[0-9][a-z0-9]?[0-9][a-z]{2}", 3), (r"[1-9][0-9]{3}[a-z]{2}", 2), (r"[a-z][0-9][a-z][0-9][a-z][0-9]", 3), (r"[a-z][0-9][0-9w][a-z0-9]{4}", 4))]
MOST_PLACES, MOST_POSTCODES = 80_000, 150_000   # in the whole area's list, which every phone there fetches
SMALL = ("Locality", "Isolated dwelling", "Other Settlement")   # named fields and lone farms: only in their own square

SCHEMA = """
PRAGMA page_size=4096; PRAGMA journal_mode=OFF; PRAGMA synchronous=OFF;
CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT);
CREATE TABLE place(id INTEGER PRIMARY KEY, kind INTEGER, cat TEXT, name TEXT, area TEXT, cell TEXT, lat INTEGER, lon INTEGER, weight INTEGER);
CREATE TABLE addr(street INTEGER, num TEXT, pc TEXT, lat INTEGER, lon INTEGER);
CREATE TABLE postcode(key TEXT PRIMARY KEY, label TEXT, lat INTEGER, lon INTEGER) WITHOUT ROWID;
"""


def split(cells, a, b, size, limit):
    """The squares (a, b, size) that share out cells, a dict of (row, column) -> bytes, none over limit unless it can't be cut."""
    if not cells: return []
    if size == 1 or sum(cells.values()) <= limit: return [(a, b, size)]
    h = size // 2; out = []
    for i in (a, a + h):
        for j in (b, b + h):
            out += split({k: v for k, v in cells.items() if i <= k[0] < i + h and j <= k[1] < j + h}, i, j, h, limit)
    return out


def squares(cells, limit):
    big = collections.defaultdict(dict)
    for (r, c), v in cells.items(): big[r // TOP * TOP, c // TOP * TOP][r, c] = v
    return sorted(s for (a, b), q in big.items() for s in split(q, a, b, TOP, limit))


def write(path, src, meta, where, sort):
    """One search file at path (packed), from the rows of src that where picks. Returns its size, or 0 when there are none."""
    tmp = path + ".tmp"
    if os.path.exists(tmp): os.remove(tmp)
    db = sqlite3.connect("file:%s" % tmp, uri=True); db.executescript(SCHEMA)
    db.execute("ATTACH ? AS s", ("file:%s?mode=ro&immutable=1" % src,))
    n = 0
    for table, cond in where.items():
        n += db.execute("INSERT INTO main.%s SELECT * FROM s.%s WHERE %s ORDER BY %s" % (table, table, cond, sort[table])).rowcount
    if n == 0: db.close(); os.remove(tmp); return 0
    db.execute("CREATE INDEX addr_street ON addr(street, num)")
    db.execute('CREATE VIRTUAL TABLE place_fts USING fts4(content="place", name, area, cell, tokenize=unicode61)')
    db.execute("INSERT INTO place_fts(place_fts) VALUES('rebuild')"); db.execute("INSERT INTO place_fts(place_fts) VALUES('optimize')")
    db.executemany("INSERT INTO meta VALUES (?,?)", list(meta.items()))
    db.commit(); db.close()
    with open(tmp, "rb") as f, open(path, "wb") as o:
        with gzip.GzipFile(filename="", mode="wb", fileobj=o, compresslevel=9, mtime=0) as z: z.write(f.read())
    os.remove(tmp)
    return os.path.getsize(path)


SORT = {"place": "id", "addr": "street, num", "postcode": "key"}


def piece(job):
    out, srcs, metas, (a, b, s) = job
    row = [a, b, s]
    for k in KINDS:
        if k not in srcs: row.append(0); continue
        box = "lat >= %d AND lat < %d AND lon >= %d AND lon < %d" % (a * STEP, (a + s) * STEP, b * STEP, (b + s) * STEP)
        row.append(write(os.path.join(out, "%d_%d_%d-%s.gz" % (a, b, s, k)), srcs[k], metas[k],
                         {"place": box, "addr": "street IN (SELECT id FROM s.place WHERE kind = 5 AND %s)" % box, "postcode": box}, SORT))
    return row


def near_files(out, src, meta):
    """The near table in squares: small files of their own, as a trip can cross many of the big ones. Returns [lat, lon, bytes] for each."""
    db = sqlite3.connect("file:%s?mode=ro" % src, uri=True)
    if not db.execute("SELECT 1 FROM sqlite_master WHERE name = 'near'").fetchone(): return []
    sq = collections.defaultdict(list)
    for r in db.execute("SELECT kind, lat, lon, tags FROM near ORDER BY kind, lat, lon, tags"): sq[r[1] // STEP // NEAR * NEAR, r[2] // STEP // NEAR * NEAR].append(r)
    db.close(); rows = []
    for (a, b), l in sorted(sq.items()):
        path = os.path.join(out, "near-%d_%d.gz" % (a, b)); tmp = path + ".tmp"
        if os.path.exists(tmp): os.remove(tmp)
        n = sqlite3.connect(tmp)
        n.executescript("PRAGMA page_size=4096; PRAGMA journal_mode=OFF; PRAGMA synchronous=OFF; CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT); " + searchdb.NEAR_SQL)
        n.executemany("INSERT INTO near VALUES (?,?,?,?)", l); n.executemany("INSERT INTO meta VALUES (?,?)", list(meta.items()))
        n.execute("CREATE INDEX near_at ON near(kind, lat)"); n.commit(); n.close()
        with open(tmp, "rb") as f, open(path, "wb") as o:
            with gzip.GzipFile(filename="", mode="wb", fileobj=o, compresslevel=9, mtime=0) as z: z.write(f.read())
        os.remove(tmp); rows.append([a, b, os.path.getsize(path)])
    return rows


def pick_main(path, where):
    """Notes in the database at path what goes in the whole area's list: the places that where picks (the best known, if there are too many) and postcodes."""
    db = sqlite3.connect(path); db.execute("CREATE TABLE mainpl(id INTEGER PRIMARY KEY)"); db.execute("CREATE TABLE mainpc(key TEXT PRIMARY KEY)")
    db.execute("INSERT INTO mainpl SELECT id FROM place WHERE %s ORDER BY kind > 2, weight DESC, kind, id LIMIT %d" % (where, MOST_PLACES))
    parts = collections.defaultdict(lambda: [0, 0, 0]); other = []
    for key, lat, lon in db.execute("SELECT key, lat, lon FROM postcode"):
        n = next((n for r, n in WHOLE if r.fullmatch(key)), 0)
        if not n: other.append(key); continue
        p = parts[key[:-n]]; p[0] += lat; p[1] += lon; p[2] += 1
    # (too many of another kind: only found near you, as before)
    if len(other) <= MOST_POSTCODES: db.executemany("INSERT INTO mainpc VALUES (?)", [(k,) for k in other])
    have = set(other)
    for k, (la, lo, n) in sorted(parts.items()):
        if k not in have: db.execute("INSERT INTO postcode VALUES (?,?,?,?)", (k, k.upper(), round(la / n), round(lo / n)))
        db.execute("INSERT OR IGNORE INTO mainpc VALUES (?)", (k,))
    db.commit(); db.close()


def sort_by_place(src, dst):
    """A copy of src with its rows findable by position, so hundreds of squares can be picked out of it quickly."""
    if os.path.exists(dst): os.remove(dst)
    db = sqlite3.connect(dst); db.executescript(SCHEMA)
    db.execute("ATTACH ? AS s", (src,))
    for t in ("place", "addr", "postcode"): db.execute("INSERT INTO main.%s SELECT * FROM s.%s ORDER BY %s" % (t, t, "rowid" if t != "postcode" else "key"))
    db.execute("CREATE INDEX place_at ON place(lat, lon)"); db.execute("CREATE INDEX postcode_at ON postcode(lat, lon)")
    db.execute("CREATE INDEX addr_street ON addr(street, num)")
    cells = collections.Counter()
    for t in ("place", "postcode"):
        for lat, lon, n in db.execute("SELECT lat, lon, 1 FROM %s" % t): cells[lat // STEP, lon // STEP] += COST[t]
    for lat, lon, n in db.execute("SELECT p.lat, p.lon, count(*) FROM addr a JOIN place p ON p.id = a.street GROUP BY a.street"): cells[lat // STEP, lon // STEP] += n * COST["addr"]
    db.execute("ANALYZE"); db.commit(); meta = dict(db.execute("SELECT k, v FROM s.meta")); db.close()
    return cells, meta


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--region", required=True); ap.add_argument("--built", required=True); ap.add_argument("--out", required=True)
    ap.add_argument("--limit", type=int, default=2_000_000, help="cut a square that would be over this many bytes")
    ap.add_argument("--jobs", type=int, default=os.cpu_count() or 2)
    ap.add_argument("files", nargs="+")
    o = ap.parse_args()
    os.makedirs(o.out, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=o.out) as tmp:
        nears = []
        srcs, metas, cells = {}, {}, collections.Counter()
        for f in o.files:
            db = sqlite3.connect("file:%s?mode=ro" % f, uri=True); kind = db.execute("SELECT v FROM meta WHERE k='kind'").fetchone()[0]; db.close()
            if kind not in KINDS or kind in srcs: raise SystemExit("%s: not one file of each kind" % f)
            srcs[kind] = os.path.join(tmp, kind + ".db")
            c, m = sort_by_place(f, srcs[kind]); cells.update(c)
            metas[kind] = {k: m[k] for k in ("format", "kind", "built", "sources", "thin") if k in m} | {"region": o.region}
            if kind == "osm": nears = near_files(o.out, f, metas[kind])
        sq = squares(cells, o.limit)
        # the whole area's towns, airports and stations, and the first halves of its postcodes
        names = lambda l: ",".join("'%s'" % x for x in l)
        far = "(kind <= 4 AND cat NOT IN (%s)) OR (kind = 6 AND cat IN (%s))" % (names(SMALL), names(FAR))
        known = " OR (kind = 6 AND weight > 0 AND (cat IN (%s) OR (cat = 'Place of worship' AND (name LIKE '%%cathedral%%' OR name LIKE '%%minster%%'))))" % names(KNOWN)
        for k in srcs: pick_main(srcs[k], far + (known if k == "osm" else ""))
        mains = [write(os.path.join(o.out, "main-%s.gz" % k), srcs[k], metas[k], {"place": "id IN (SELECT id FROM s.mainpl)", "postcode": "key IN (SELECT key FROM s.mainpc)"}, SORT) if k in srcs else 0 for k in KINDS]
        # just its cities and towns, for phones over the border
        towns = write(os.path.join(o.out, "towns.gz"), srcs["osm"], metas["osm"], {"place": "kind <= 2"}, SORT) if "osm" in srcs else 0
        with multiprocessing.Pool(o.jobs) as p: rows = p.map(piece, [(o.out, srcs, metas, s) for s in sq], chunksize=1)
    rows = [r for r in rows if r[3] or r[4]]
    json.dump({"format": 1, "region": o.region, "built": o.built, "step": 0.05, "main": mains, "towns": towns, "pieces": rows, "near": nears},
              open(os.path.join(o.out, "index.json"), "w"), separators=(",", ":"))
    z = sorted(r[3] + r[4] for r in rows)
    print("%s: %d pieces, %.0f MB in all; half are under %.2f MB, the biggest is %.1f MB; the whole area's list is %.1f MB" % (
        o.region, len(z), sum(z) / 1e6, z[len(z) // 2] / 1e6, z[-1] / 1e6, sum(mains) / 1e6))
    if nears: print("Fuel, parking, food and so on: %d files, %.1f MB in all, the biggest is %.2f MB" % (len(nears), sum(r[2] for r in nears) / 1e6, max(r[2] for r in nears) / 1e6))


if __name__ == "__main__": main()
