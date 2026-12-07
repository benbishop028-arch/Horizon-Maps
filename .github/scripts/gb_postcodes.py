#!/usr/bin/env python3
"""
Builds a pack's postcodes.tsv for Great Britain from Ordnance Survey's Code-Point Open (free, Open Government Licence), with the
postcodes found in OpenStreetMap kept only where Code-Point Open has none (Northern Ireland, very new postcodes).

The file keeps the format the app has always read, so older app versions work with it unchanged:
    key \t display \t lat \t lon
key = the postcode in lower case without spaces ("so171bj"), display = as written ("SO17 1BJ"), sorted by key (byte order).
It also gets one line per postcode district ("so17 \t SO17 \t lat \t lon"), at the middle of the district's postcodes (as
postcodes.io gives it), so typing "SO17" with no signal finds the district at once.

Usage:
  gb_postcodes.py --zip codepo_gb.zip --out data/postcodes.tsv [--osm data/postcodes.tsv] [--countries E,W] [--bbox w,s,e,n]
--countries keeps only England (E), Wales (W) and/or Scotland (S); --bbox keeps only postcodes inside the box (lon/lat).
"""
import argparse, csv, io, math, os, re, sys, zipfile

COUNTRY = {"E92000001": "E", "W92000004": "W", "S92000003": "S"}
UNIT = re.compile(r"^([A-Z]{1,2}[0-9][A-Z0-9]?) ?([0-9][A-Z]{2})$")


def bng_to_wgs84(E, N):
    """British National Grid easting/northing (OSGB36) to WGS84 latitude/longitude, in degrees.

    The Transverse Mercator inverse on the Airy 1830 ellipsoid (Ordnance Survey's published formulae), then the standard
    OSGB36 -> WGS84 Helmert shift. Accurate to a few metres: far finer than a postcode, which covers about 15 homes.
    """
    a, b = 6377563.396, 6356256.909
    F0 = 0.9996012717
    lat0, lon0 = math.radians(49.0), math.radians(-2.0)
    N0, E0 = -100000.0, 400000.0
    e2 = 1 - (b * b) / (a * a)
    n = (a - b) / (a + b)
    lat, M = lat0, 0.0
    for _ in range(100):
        lat = (N - N0 - M) / (a * F0) + lat
        dl, sl = lat - lat0, lat + lat0
        Ma = (1 + n + 1.25 * n * n + 1.25 * n ** 3) * dl
        Mb = (3 * n + 3 * n * n + 21.0 / 8 * n ** 3) * math.sin(dl) * math.cos(sl)
        Mc = (15.0 / 8 * n * n + 15.0 / 8 * n ** 3) * math.sin(2 * dl) * math.cos(2 * sl)
        Md = 35.0 / 24 * n ** 3 * math.sin(3 * dl) * math.cos(3 * sl)
        M = b * F0 * (Ma - Mb + Mc - Md)
        if abs(N - N0 - M) < 0.00001:
            break
    s, c, t = math.sin(lat), math.cos(lat), math.tan(lat)
    nu = a * F0 / math.sqrt(1 - e2 * s * s)
    rho = a * F0 * (1 - e2) / (1 - e2 * s * s) ** 1.5
    eta2 = nu / rho - 1
    VII = t / (2 * rho * nu)
    VIII = t / (24 * rho * nu ** 3) * (5 + 3 * t * t + eta2 - 9 * t * t * eta2)
    IX = t / (720 * rho * nu ** 5) * (61 + 90 * t * t + 45 * t ** 4)
    X = 1 / (c * nu)
    XI = 1 / (c * 6 * nu ** 3) * (nu / rho + 2 * t * t)
    XII = 1 / (c * 120 * nu ** 5) * (5 + 28 * t * t + 24 * t ** 4)
    XIIA = 1 / (c * 5040 * nu ** 7) * (61 + 662 * t * t + 1320 * t ** 4 + 720 * t ** 6)
    dE = E - E0
    phi = lat - VII * dE ** 2 + VIII * dE ** 4 - IX * dE ** 6
    lam = lon0 + X * dE - XI * dE ** 3 + XII * dE ** 5 - XIIA * dE ** 7
    # OSGB36 (Airy) -> cartesian -> Helmert -> WGS84
    s, c = math.sin(phi), math.cos(phi)
    nu = a / math.sqrt(1 - e2 * s * s)
    x, y, z = nu * c * math.cos(lam), nu * c * math.sin(lam), (1 - e2) * nu * s
    tx, ty, tz, sc = 446.448, -125.157, 542.060, -20.4894e-6
    rx, ry, rz = (math.radians(v / 3600.0) for v in (0.1502, 0.2470, 0.8421))
    x2 = tx + (1 + sc) * x - rz * y + ry * z
    y2 = ty + rz * x + (1 + sc) * y - rx * z
    z2 = tz - ry * x + rx * y + (1 + sc) * z
    a2, b2 = 6378137.0, 6356752.3141
    e22 = 1 - (b2 * b2) / (a2 * a2)
    p = math.hypot(x2, y2)
    la = math.atan2(z2, p * (1 - e22))
    for _ in range(10):
        nu2 = a2 / math.sqrt(1 - e22 * math.sin(la) ** 2)
        la = math.atan2(z2 + e22 * nu2 * math.sin(la), p)
    return math.degrees(la), math.degrees(math.atan2(y2, x2))


def nospace(pc):
    return pc.replace(" ", "")


def read_codepoint(path):
    """Every postcode in the Code-Point Open zip: {"SO171BJ": ("SO17 1BJ", "E", lat, lon)}. Rows with no position are skipped."""
    out = {}
    skipped = 0
    with zipfile.ZipFile(path) as z:
        names = [n for n in z.namelist() if re.match(r"(?i)^data/csv/[a-z]+\.csv$", n)]
        if len(names) < 100:
            sys.exit("Code-Point Open: expected about 120 area files in Data/CSV, found %d: has the download changed?" % len(names))
        for name in names:
            with z.open(name) as raw:
                for row in csv.reader(io.TextIOWrapper(raw, encoding="utf-8", newline="")):
                    if len(row) < 5 or row[0] == "Postcode":
                        continue
                    pc = " ".join(row[0].upper().split())
                    if not UNIT.match(pc):
                        m = UNIT.match(nospace(pc)[:-3] + " " + nospace(pc)[-3:]) if len(nospace(pc)) >= 5 else None
                        if not m:
                            skipped += 1
                            continue
                        pc = m.group(1) + " " + m.group(2)
                    try:
                        q, e, n = int(row[1]), float(row[2]), float(row[3])
                    except ValueError:
                        skipped += 1
                        continue
                    # quality 90: no position at all (the file gives 0, 0)
                    if q >= 90 or (e == 0 and n == 0):
                        skipped += 1
                        continue
                    lat, lon = bng_to_wgs84(e, n)
                    out[nospace(pc)] = (pc, COUNTRY.get(row[4].strip(), ""), lat, lon)
    print("Code-Point Open: %d postcodes with a position (%d skipped)" % (len(out), skipped))
    if len(out) < 1500000:
        sys.exit("Code-Point Open: only %d postcodes: the download looks incomplete" % len(out))
    return out


def read_osm(path):
    """The postcodes found in OpenStreetMap (the old postcodes.tsv): [(key, display, lat, lon)]."""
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


def build(cp, osm, countries=None, bbox=None):
    """The lines of the new postcodes.tsv (sorted), from Code-Point Open [cp] and the OpenStreetMap postcodes [osm]."""
    def inside(lat, lon):
        return bbox is None or (bbox[0] <= lon <= bbox[2] and bbox[1] <= lat <= bbox[3])

    rows = {}  # key -> (display, lat, lon)
    # the countries each district is in (to leave out OpenStreetMap postcodes that belong to another pack)
    district_cc = {}
    for k, (pc, cc, lat, lon) in cp.items():
        district_cc.setdefault(pc.split(" ")[0], set()).add(cc)
        if countries and cc not in countries:
            continue
        if not inside(lat, lon):
            continue
        rows[k.lower()] = (pc, lat, lon)
    from_cp = len(rows)
    added = 0
    for key, disp, lat, lon in osm:
        up = nospace(disp.upper())
        if up in cp:
            continue  # Code-Point Open has it: its position wins (and it may belong to another pack)
        m = UNIT.match(disp.upper().strip())
        if m and countries and district_cc.get(m.group(1)) and not (district_cc[m.group(1)] & set(countries)):
            continue  # a district Code-Point Open puts wholly in another country
        if key in rows or not key:
            continue
        rows[key] = (disp, lat, lon)
        added += 1
    # one line per district, at the middle of its postcodes (only real full postcodes count)
    sums = {}
    for key, (disp, lat, lon) in rows.items():
        m = UNIT.match(disp.upper())
        if not m:
            continue
        s = sums.setdefault(m.group(1), [0.0, 0.0, 0])
        s[0] += lat; s[1] += lon; s[2] += 1
    lines = []
    for d, (la, lo, n) in sums.items():
        # (an OpenStreetMap entry that is just the district, "SO17", gives way to the real middle of its postcodes)
        rows.pop(d.lower(), None)
        lines.append((d.lower().encode("utf-8"), "%s\t%s\t%.5f\t%.5f\n" % (d.lower(), d, la / n, lo / n)))
    for key, (disp, lat, lon) in rows.items():
        lines.append((key.encode("utf-8"), "%s\t%s\t%.5f\t%.5f\n" % (key, disp, lat, lon)))
    lines.sort(key=lambda x: x[0])
    print("postcodes: %d from Code-Point Open, %d from OpenStreetMap only, %d districts" % (from_cp, added, len(sums)))
    return [l for _, l in lines]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--zip", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--osm")
    ap.add_argument("--countries")
    ap.add_argument("--bbox")
    a = ap.parse_args()
    countries = [c.strip().upper() for c in a.countries.split(",")] if a.countries else None
    bbox = [float(v) for v in a.bbox.split(",")] if a.bbox else None
    lines = build(read_codepoint(a.zip), read_osm(a.osm), countries, bbox)
    tmp = a.out + ".new"
    with open(tmp, "w", encoding="utf-8") as o:
        o.writelines(lines)
    os.replace(tmp, a.out)
    print("wrote %s: %d lines, %.1f MB" % (a.out, len(lines), os.path.getsize(a.out) / 1e6))


if __name__ == "__main__":
    main()
