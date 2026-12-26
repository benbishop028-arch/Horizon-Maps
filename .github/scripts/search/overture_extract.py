#!/usr/bin/env python3
"""
Reads one area's Overture Maps "places" (businesses and landmarks), and for the countries allowed its "addresses", straight
from Overture's public copy on Amazon S3 (no account or key), and writes them as small TSV files for build_search.py.

Only the "places" and "addresses" themes are read. The base, buildings, divisions and transportation themes are never used
(ODbL, and transportation includes TomTom data).

  overture_extract.py --bbox w,s,e,n [--country GB] --places out/places.tsv [--addresses out/addresses.tsv] [--release 2026-12-16.0]

places.tsv:    name \t category \t locality \t postcode \t lat \t lon \t sources (comma separated Overture dataset names)
addresses.tsv: street \t number \t postcode \t town \t lat \t lon \t source dataset

Places from Foursquare are left out (any record with a Foursquare source): their licence asks for a NOTICE file to be kept with
the data, which we haven't been able to read and copy yet. Places Overture marks as closed, or with a low confidence, are left
out too, so the list stays small and useful.
"""
import argparse, os, struct, sys, urllib.request, re
import pyarrow.dataset as ds
import pyarrow.fs as pafs
import pyarrow.compute as pc

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import house_numbers

BUCKET = "overturemaps-us-west-2"
# addresses only for the countries in house_numbers.py, whose licences are in sources.json. Anything else is refused here, so a typo in
# the workflow can't add another country's data.
ADDRESS_COUNTRIES = house_numbers.COUNTRIES
MIN_CONFIDENCE = 0.75


def latest_release():
    with urllib.request.urlopen(f"https://{BUCKET}.s3.amazonaws.com/?list-type=2&prefix=release/&delimiter=/", timeout=60) as r:
        names = re.findall(r"<Prefix>release/([^<]+)/</Prefix>", r.read().decode())
    return sorted(names)[-1]


def point(wkb):
    """lat, lon of a WKB point (Overture places and addresses are points)."""
    if wkb is None or len(wkb) < 21: return None
    bo = "<" if wkb[0] == 1 else ">"
    t = struct.unpack(bo + "I", wkb[1:5])[0]
    if t % 1000 != 1: return None
    x, y = struct.unpack(bo + "dd", wkb[5:21])
    return y, x


def clean(s):
    return (s or "").replace("\t", " ").replace("\n", " ").strip()


def title(s):
    """"SOUTHAMPTON" -> "Southampton" (some sources write towns in capitals); mixed case is left as it is."""
    return s.title() if s.isupper() else s


def dataset(theme, kind, release, bbox):
    fs = pafs.S3FileSystem(anonymous=True, region="us-west-2")
    d = ds.dataset(f"{BUCKET}/release/{release}/theme={theme}/type={kind}", filesystem=fs, format="parquet")
    w, s, e, n = bbox
    f = (pc.field("bbox", "xmin") <= e) & (pc.field("bbox", "xmax") >= w) & (pc.field("bbox", "ymin") <= n) & (pc.field("bbox", "ymax") >= s)
    return d, f


def places(release, bbox, country, out):
    d, f = dataset("places", "place", release, bbox)
    cols = ["geometry", "names", "confidence", "basic_category", "addresses", "sources", "operating_status"]
    kept = skipped_fsq = 0
    with open(out, "w", encoding="utf-8") as o:
        for b in d.to_batches(columns=cols, filter=f, batch_size=50_000):
            for r in b.to_pylist():
                name = clean((r.get("names") or {}).get("primary"))
                if not name: continue
                if (r.get("confidence") or 0) < MIN_CONFIDENCE: continue
                if (r.get("operating_status") or "open") != "open": continue
                srcs = sorted({(x.get("dataset") or "").strip() for x in (r.get("sources") or []) if x})
                if any(x.lower() == "foursquare" for x in srcs): skipped_fsq += 1; continue
                # businesses known only from company registers (BrightQuery) are mostly people's home addresses (a plumber, a
                # consultant), not places anyone drives to: left out, which also keeps the file small
                if {x.lower() for x in srcs} - {"overture"} <= {"brightquery"}: continue
                adr = (r.get("addresses") or [None])[0] or {}
                if country and adr.get("country") and adr["country"].upper() not in country.upper().split(","): continue
                p = point(r.get("geometry"))
                if not p: continue
                cat = clean(r.get("basic_category")).replace("_", " ")
                o.write("%s\t%s\t%s\t%s\t%.5f\t%.5f\t%s\n" % (name, cat, title(clean(adr.get("locality"))), clean(adr.get("postcode")).upper(), p[0], p[1], ",".join(srcs)))
                kept += 1
    print("Overture places kept:", kept, "left out (Foursquare):", skipped_fsq)


def addresses(release, bbox, countries, out):
    countries = countries.upper().split(",")
    if set(countries) - ADDRESS_COUNTRIES:
        raise SystemExit("Overture addresses are only used for " + ", ".join(sorted(ADDRESS_COUNTRIES)))
    d, f = dataset("addresses", "address", release, bbox)
    f = f & pc.field("country").isin(countries)
    kept = left = 0
    cols = ["country", "geometry", "street", "number", "postcode", "postal_city", "address_levels", "sources"]
    with open(out, "w", encoding="utf-8") as o:
        for b in d.to_batches(columns=cols, filter=f, batch_size=100_000):
            last = None
            for cc, geo, street, num, pc_, city, levels, srcs in zip(*(b.column(c).to_pylist() for c in cols)):
                src = ((srcs or [{}])[0] or {}).get("dataset") or ""
                if src.startswith(house_numbers.NOT): left += 1; continue
                t = house_numbers.tidy(cc, clean(street), clean(num)); p = point(geo)
                if not t or not p: continue
                lv = [clean(x.get("value")) for x in (levels or []) if x and x.get("value")]
                # (the United States and Canada: the first is the state or province)
                if cc in ("US", "CA"): lv = lv[1:]
                town = house_numbers.title(clean(city) or (lv[-1] if lv else ""))
                row = (t[0], t[1], clean(pc_).upper(), town, "%.5f" % p[0], "%.5f" % p[1], clean(src))
                # (flats come one after the other)
                if row == last: continue
                last = row; o.write("\t".join(row) + "\n"); kept += 1
    print("Overture addresses kept:", kept, "left out for their licence:", left)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--bbox", required=True)
    ap.add_argument("--country", default="", help="ISO code, or several with commas between; empty = the box only")
    ap.add_argument("--places")
    ap.add_argument("--addresses")
    ap.add_argument("--address-countries", default="", help="whose addresses: ISO codes, comma separated (empty = --country)")
    ap.add_argument("--release")
    a = ap.parse_args()
    bbox = [float(x) for x in a.bbox.split(",")]
    rel = a.release or latest_release()
    print("Overture release", rel)
    if a.places: places(rel, bbox, a.country, a.places)
    if a.addresses: addresses(rel, bbox, a.address_countries or a.country, a.addresses)
    with open((a.places or a.addresses) + ".release", "w") as o: o.write(rel)
