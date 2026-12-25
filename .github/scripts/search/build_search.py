#!/usr/bin/env python3
"""
Builds one area's search files (format: searchdb.py). Two files, never mixed:

  build_search.py osm  --region pack-x --named named.geojsonseq --addr addr.geojsonseq --out search-osm.sqlite
      File A: OpenStreetMap only (towns, streets, house numbers, postcodes, places). The input is what the pack builder already
      makes with osmium (the "lists" job): named things, and everything with a house number.

  build_search.py open --region pack-x --out search-open.sqlite [--bbox w,s,e,n]
                       [--os-names opnames.zip --os-countries E,W,S] [--codepoint codepo_gb.zip]
                       [--overture-places places.tsv] [--overture-addresses addresses.tsv --address-country NL]
      File B: the other open data. Only the sources in sources.json can be used.

Each also writes <out>.json beside it: the area, the build date, counts and every source's credit lines, for manifest.py.
"""
import argparse, csv, datetime, io, json, os, re, sys, zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(1, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))   # gb_postcodes.py
import house_numbers, searchdb
from searchdb import KIND, Towns, Writer

HERE = os.path.dirname(os.path.abspath(__file__))
SOURCES = json.load(open(os.path.join(HERE, "sources.json"), encoding="utf-8"))


def source(sid, **extra):
    if sid not in SOURCES: raise SystemExit("Unknown source " + sid + ": add it to sources.json first, with its licence")
    s = {k: v for k, v in SOURCES[sid].items() if k not in ("credit_from", "datasets")}
    s["id"] = sid
    s.update(extra)
    return s


def today():
    return datetime.date.today().isoformat()


# ------------------------------------------------------------------ File A: OpenStreetMap

ROADS = {"motorway", "trunk", "primary", "secondary", "tertiary", "unclassified", "residential", "living_street", "pedestrian",
         "road", "motorway_link", "trunk_link", "primary_link", "secondary_link", "tertiary_link", "service", "track"}
PLACE_KIND = {"city": 1, "town": 2, "village": 3, "suburb": 4, "quarter": 4, "neighbourhood": 4, "hamlet": 4, "borough": 4,
              "isolated_dwelling": 4, "locality": 4}
POI_KEYS = ("amenity", "shop", "tourism", "leisure", "office", "railway", "aeroway", "healthcare", "historic")


def features(path):
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.strip().lstrip("\x1e")
            if not line: continue
            try: ft = json.loads(line)
            except Exception: continue
            g = ft.get("geometry")
            if g: yield ft.get("properties") or {}, g


def mid(g):
    c = g["coordinates"]
    t = g["type"]
    if t == "Point": return c[1], c[0]
    if t == "LineString": p = c[len(c) // 2]; return p[1], p[0]
    if t == "Polygon":
        r = c[0]; k = max(1, len(r) - 1)
        return sum(p[1] for p in r[:k]) / k, sum(p[0] for p in r[:k]) / k
    if t == "MultiPolygon":
        r = c[0][0]; k = max(1, len(r) - 1)
        return sum(p[1] for p in r[:k]) / k, sum(p[0] for p in r[:k]) / k
    return None


def label(v):
    return v.replace("_", " ").replace(";", ", ").strip().capitalize()


# ---- fuel, chargers, car parks, food... for "what's near me", named or not (searchdb.py, near)

NEAR_TAGS = ("name", "brand", "operator", "opening_hours", "addr:street", "access", "parking", "fee", "charge", "park_ride", "capacity", "capacity:hgv",
             "hgv", "cuisine", "wheelchair", "shower", "amenity:shower", "highway", "fuel:e85", "fuel:lpg")
# (car parks the public can't use, as in the app's PublicParking.kt, which looks at the names too)
SHUT = {"private", "no", "customers", "permit", "residents", "employees", "staff", "delivery", "destination", "military"}
OWN = {"garage_boxes", "garage_box", "carports", "carport", "sheds"}


def public(t):
    if t.get("access") in SHUT or t.get("parking") in OWN: return False
    return bool(t.get("name") or t.get("access") in ("yes", "public", "permissive") or t.get("fee") == "yes" or t.get("charge") or
                t.get("park_ride", "no") != "no" or t.get("parking") == "multi-storey" or t.get("operator") or t.get("brand"))


def near_kinds(t):
    am, shop, hw = t.get("amenity"), t.get("shop"), t.get("highway")
    lorry = t.get("hgv") in ("designated", "yes")
    if am == "fuel": yield "fuel"
    if am == "charging_station" and t.get("access") not in ("private", "no"): yield "charging"
    if am == "parking" and public(t): yield "parking"
    if am in ("restaurant", "fast_food"): yield "food"
    if am == "cafe": yield "coffee"
    if shop in ("supermarket", "convenience", "grocery"): yield "groceries"
    if am == "toilets" and t.get("access") not in ("private", "no", "customers"): yield "toilets"
    if hw in ("services", "rest_area"): yield "services"
    if (am == "parking" and (lorry or t.get("parking") == "truck")) or (hw == "services" and lorry): yield "lorrypark"


def add_near(w, t, m):
    for k in near_kinds(t):
        w.near(k, {x: str(v)[:80] for x, v in t.items() if x in NEAR_TAGS or x.startswith("socket:")}, m[0], m[1])


def build_osm(a):
    w = Writer(a.out, a.region, "osm", a.built, ["osm"])
    towns = Towns()
    # 1. towns first, so every street and shop can be given the town it's in
    for pr, g in features(a.named):
        kind = PLACE_KIND.get(pr.get("place") or "")
        name = (pr.get("name") or "").strip()
        if kind and name:
            m = mid(g)
            if m:
                towns.add(name, kind, m[0], m[1])
                pop = pr.get("population") or "0"
                try: pop = int(re.sub(r"[^0-9]", "", pop) or 0)
                except Exception: pop = 0
                w.place(kind, label(pr.get("place")), name, "", m[0], m[1], pop)
    # 2. streets and places
    for pr, g in features(a.named):
        name = (pr.get("name") or "").strip()
        m = mid(g)
        if not m: continue
        add_near(w, pr, m)
        if not name or pr.get("place"): continue
        hw = pr.get("highway")
        if hw:
            if hw in ROADS: w.street(name, towns.near(*m), m[0], m[1])
            continue
        cat = None
        for k in POI_KEYS:
            if pr.get(k) and pr[k] not in ("yes", "no"): cat = label(pr[k]); break
        # (well known enough to have a Wikipedia or Wikidata entry: a little ahead of others, and in the list for the whole country)
        if cat: w.place(KIND["place"], cat, name, towns.near(*m), m[0], m[1], 1000 if pr.get("wikidata") or pr.get("wikipedia") else 0)
    # 3. house numbers, and postcodes as the middle of their addresses
    pcs = {}
    if a.addr:
        for pr, g in features(a.addr):
            num = (pr.get("addr:housenumber") or "").strip()
            street = (pr.get("addr:street") or pr.get("addr:place") or "").strip()
            m = mid(g)
            if not num or not street or not m: continue
            pc = (pr.get("addr:postcode") or "").strip().upper()
            area = (pr.get("addr:city") or "").strip() or towns.near(*m)
            w.address(street, num, pc, area, m[0], m[1])
            if pc:
                s = pcs.get(pc)
                if s: s[0] += m[0]; s[1] += m[1]; s[2] += 1
                else: pcs[pc] = [m[0], m[1], 1]
    # (the key is letters and digits only, as the app types it: "00-950" and "1017 SE" become "00950" and "1017se")
    w.postcodes(("".join(ch for ch in pc.lower() if ch.isalnum()), pc, s[0] / s[2], s[1] / s[2]) for pc, s in sorted(pcs.items()))
    counts = w.finish()
    sidecar(a, "osm", counts, [source("osm")])


# ------------------------------------------------------------------ File B: other open data

def licence_lines(zf):
    """The "Contains ..." lines of the licence.txt inside an Ordnance Survey download, exactly as written there."""
    for n in zf.namelist():
        if n.lower().endswith("licence.txt"):
            raw = zf.read(n)
            try: txt = raw.decode("utf-8")
            except UnicodeDecodeError: txt = raw.decode("cp1252")
            return [l.strip() for l in txt.splitlines() if l.strip().startswith("Contains")]
    raise SystemExit("No licence.txt in the Ordnance Survey download: its credit lines can't be copied, so it isn't used")


def in_box(b, lat, lon):
    return b is None or (b[0] <= lon <= b[2] and b[1] <= lat <= b[3])


OS_POPULATED = {"City": 1, "Town": 2, "Village": 3, "Hamlet": 4, "Suburban Area": 4, "Other Settlement": 4}
OS_ROADS = {"Named Road", "Section Of Named Road"}
# from Open Names' "other" and "transportNetwork" types: the kinds of place people drive to
OS_PLACES = {"Railway Station", "Bus Station", "Airport", "Airfield", "Hospital", "Hospice", "Vehicular Ferry Terminal",
             "Passenger Ferry Terminal", "Harbour", "Road User Services", "Higher or University Education", "Further Education",
             "Secondary Education", "Primary Education"}
OS_COUNTRY = {"England": "E", "Wales": "W", "Scotland": "S"}


def os_names(w, zpath, bbox, countries):
    from gb_postcodes import bng_to_wgs84
    zf = zipfile.ZipFile(zpath)
    lines = licence_lines(zf)
    n = 0
    for name in sorted(x for x in zf.namelist() if x.startswith("Data/") and x.endswith(".csv")):
        with zf.open(name) as f:
            for r in csv.reader(io.TextIOWrapper(f, encoding="utf-8-sig")):
                if len(r) < 30: continue
                typ, local = r[6], r[7]
                if countries and OS_COUNTRY.get(r[29], "") not in countries: continue
                kind = OS_POPULATED.get(local)
                road = local in OS_ROADS
                if not kind and not road and local not in OS_PLACES: continue
                try: lat, lon = bng_to_wgs84(float(r[8]), float(r[9]))
                except ValueError: continue
                if not in_box(bbox, lat, lon): continue
                # Welsh and Gaelic names too: the second name gets its own entry, so either can be typed
                names = [x for x in (r[2], r[4]) if x]
                area = r[18] if r[18] not in names else (r[21] or "")
                for nm in names:
                    if kind: w.place(kind, local, nm, r[24] or r[21], lat, lon)
                    elif road: w.street(nm, area, lat, lon)
                    else: w.place(KIND["place"], local.split(",")[0], nm, area, lat, lon)
                n += 1
    print("OS Open Names:", n)
    return lines


def codepoint(w, zpath, bbox, countries):
    """Code-Point Open through the pack builder's own script (the same postcodes as the pack's postcodes.tsv)."""
    import subprocess, tempfile
    zf = zipfile.ZipFile(zpath)
    lines = licence_lines(zf)
    tmp = tempfile.NamedTemporaryFile(suffix=".tsv", delete=False).name
    args = [sys.executable, "-I", os.path.join(HERE, "..", "gb_postcodes.py"), "--zip", zpath, "--out", tmp]
    if countries: args += ["--countries", ",".join(sorted(countries))]
    if bbox: args += ["--bbox=" + ",".join(str(x) for x in bbox)]
    subprocess.run(args, check=True)
    rows = []
    with open(tmp, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) >= 4: rows.append((p[0], p[1], float(p[2]), float(p[3])))
    os.remove(tmp)
    w.postcodes(rows)
    print("Code-Point Open postcodes:", len(rows))
    return lines


def census_zips(w, zpath, bbox):
    """US ZIP codes from the Census Bureau's Gazetteer, through the pack builder's own script (the same as the packs' list)."""
    import subprocess, tempfile
    tmp = tempfile.NamedTemporaryFile(suffix=".tsv", delete=False).name
    args = [sys.executable, "-I", os.path.join(HERE, "..", "us_zips.py"), "--zip", zpath, "--out", tmp]
    if bbox: args += ["--bbox=" + ",".join(str(x) for x in bbox)]
    subprocess.run(args, check=True)
    rows = []
    with open(tmp, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) >= 4: rows.append((p[0], p[1], float(p[2]), float(p[3])))
    os.remove(tmp)
    w.postcodes(rows)
    print("Census ZIP codes:", len(rows))


def overture_places(w, path, towns_hint):
    known = SOURCES["overture_places"]["datasets"]
    used, skipped = set(), 0
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) < 7: continue
            ds = {x.strip().lower() for x in p[6].split(",") if x.strip()} - {"overture"}
            # a source whose licence we haven't copied: the record isn't used
            if not ds or not ds <= set(known): skipped += 1; continue
            if w.place(KIND["place"], p[1].capitalize(), p[0], p[2], float(p[4]), float(p[5])): used |= ds
    if skipped: print("Overture places left out (source not in sources.json):", skipped)
    return [known[d] for d in sorted(used)]


def overture_addresses(w, path):
    n = 0
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) < 6: continue
            w.address(p[0], p[1], p[2], p[3], float(p[4]), float(p[5]))
            n += 1
    print("Overture addresses:", n)


def build_open(a):
    bbox = [float(x) for x in a.bbox.split(",")] if a.bbox else None
    countries = set(a.os_countries.split(",")) if a.os_countries else None
    ids = []
    if a.os_names: ids.append("os_open_names")
    if a.codepoint: ids.append("os_codepoint_open")
    if a.census_zips: ids.append("us_census_zcta")
    if a.overture_places: ids.append("overture_places")
    if a.overture_addresses:
        ccs = [c.strip().lower() for c in (a.address_country or "").split(",")]
        if not ccs[0] or {c.upper() for c in ccs} - house_numbers.COUNTRIES: raise SystemExit("Addresses are only allowed for " + ", ".join(sorted(house_numbers.COUNTRIES)))
        ids += ["overture_addresses_" + c for c in ccs]
    if not ids: print("Nothing for this area's open data file"); return
    w = Writer(a.out, a.region, "open", a.built, ids)
    used = []
    rel = ""
    for f in (a.overture_places, a.overture_addresses):
        if f and os.path.exists(f + ".release"): rel = open(f + ".release").read().strip()
    if a.os_names: used.append(source("os_open_names", credit=os_names(w, a.os_names, bbox, countries)))
    if a.codepoint: used.append(source("os_codepoint_open", credit=codepoint(w, a.codepoint, bbox, countries)))
    if a.census_zips:
        census_zips(w, a.census_zips, bbox)
        used.append(source("us_census_zcta"))
    if a.overture_places:
        lines = overture_places(w, a.overture_places, None)
        used.append(source("overture_places", credit=SOURCES["overture_places"]["credit"] + lines, release=rel))
    if a.overture_addresses:
        overture_addresses(w, a.overture_addresses)
        w.thin()
        for c in ccs:
            s = source("overture_addresses_" + c, release=rel); states = s.pop("states", {})
            # (the United States: the nation's own, and the state's counties)
            used.append(s | {"credit": s["credit"] + states.get(a.region.replace("pack-us-", ""), [])})
    counts = w.finish()
    sidecar(a, "open", counts, used)


def sidecar(a, kind, counts, sources):
    info = {"region": a.region, "kind": kind, "built": a.built, "counts": counts, "sources": sources,
            "unpacked": os.path.getsize(a.out)}
    with open(a.out + ".json", "w", encoding="utf-8") as o: json.dump(info, o, ensure_ascii=False, indent=1)
    print(kind, a.out, os.path.getsize(a.out) // 1048576, "MB", counts)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest="cmd", required=True)
    o = sub.add_parser("osm")
    o.add_argument("--named", required=True)
    o.add_argument("--addr")
    for p in (o, sub.add_parser("open")):
        p.add_argument("--region", required=True)
        p.add_argument("--out", required=True)
        p.add_argument("--built", default=today())
    b = sub.choices["open"]
    b.add_argument("--bbox")
    b.add_argument("--os-names")
    b.add_argument("--os-countries")
    b.add_argument("--codepoint")
    b.add_argument("--census-zips")
    b.add_argument("--overture-places")
    b.add_argument("--overture-addresses")
    b.add_argument("--address-country")
    a = ap.parse_args()
    if a.cmd == "osm": build_osm(a)
    else: build_open(a)
