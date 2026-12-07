#!/usr/bin/env python3
"""
Builds a US state pack's postcodes.tsv from the US Census Bureau's ZIP Code Tabulation Areas (ZCTAs, the Gazetteer file:
one line per ZIP code area with a point inside it; a US government work, in the public domain), with the ZIP codes found in
OpenStreetMap kept where the Census list has none (ZIP codes used only for PO boxes or by one company, and ZIP+4 codes).

The file keeps the format the app has always read: key \t display \t lat \t lon, sorted by key (byte order).

Usage: us_zips.py --zip 2026_Gaz_zcta_national.zip --out data/postcodes.tsv [--osm data/postcodes.tsv] [--bbox w,s,e,n]
"""
import argparse, io, os, re, sys, zipfile

ZIP5 = re.compile(r"^\d{5}$")


def read_census(path):
    """{"90210": (lat, lon)} from the Gazetteer zip (a pipe- or tab-separated text file with a header line)."""
    out = {}
    with zipfile.ZipFile(path) as z:
        names = [n for n in z.namelist() if n.lower().endswith(".txt")]
        if not names:
            sys.exit("Census ZCTA file: no .txt inside the zip: has the download changed?")
        with z.open(names[0]) as raw:
            text = io.TextIOWrapper(raw, encoding="utf-8", errors="replace")
            head = text.readline().rstrip("\r\n")
            sep = "|" if "|" in head else "\t"
            cols = [c.strip().upper() for c in head.split(sep)]
            try:
                gi, la, lo = cols.index("GEOID"), cols.index("INTPTLAT"), cols.index("INTPTLONG")
            except ValueError:
                sys.exit("Census ZCTA file: expected GEOID, INTPTLAT and INTPTLONG columns, found %s" % cols)
            for line in text:
                p = [c.strip() for c in line.rstrip("\r\n").split(sep)]
                if len(p) <= max(gi, la, lo) or not ZIP5.match(p[gi]):
                    continue
                try:
                    out[p[gi]] = (float(p[la]), float(p[lo]))
                except ValueError:
                    pass
    print("Census ZIP code areas: %d" % len(out))
    if len(out) < 30000:
        sys.exit("Census ZCTA file: only %d ZIP codes: the download looks incomplete" % len(out))
    return out


def read_osm(path):
    out = []
    if not path or not os.path.exists(path):
        return out
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) < 4:
                continue
            try:
                out.append((p[0], p[1], float(p[2]), float(p[3])))
            except ValueError:
                pass
    return out


def build(census, osm, bbox=None):
    def inside(lat, lon):
        return bbox is None or (bbox[0] <= lon <= bbox[2] and bbox[1] <= lat <= bbox[3])

    rows = {}
    for z, (lat, lon) in census.items():
        if inside(lat, lon):
            rows[z] = (z, lat, lon)
    from_census = len(rows)
    added = 0
    for key, disp, lat, lon in osm:
        # a 5-figure ZIP code the Census list has: its point wins (and it may belong to the next state); anything else is kept
        if (ZIP5.match(key) and key in census) or key in rows or not key:
            continue
        rows[key] = (disp, lat, lon)
        added += 1
    lines = sorted(((k.encode("utf-8"), "%s\t%s\t%.5f\t%.5f\n" % (k, d, la, lo)) for k, (d, la, lo) in rows.items()), key=lambda x: x[0])
    print("ZIP codes: %d from the Census, %d from OpenStreetMap only" % (from_census, added))
    return [l for _, l in lines]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--zip", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--osm")
    ap.add_argument("--bbox")
    a = ap.parse_args()
    bbox = [float(v) for v in a.bbox.split(",")] if a.bbox else None
    lines = build(read_census(a.zip), read_osm(a.osm), bbox)
    tmp = a.out + ".new"
    with open(tmp, "w", encoding="utf-8") as o:
        o.writelines(lines)
    os.replace(tmp, a.out)
    print("wrote %s: %d lines, %.2f MB" % (a.out, len(lines), os.path.getsize(a.out) / 1e6))


if __name__ == "__main__":
    main()
