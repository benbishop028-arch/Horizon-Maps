"""
Tidies the official house numbers of each country (Overture's addresses) into what people type, and leaves out those the app can work
out by itself. Used by overture_extract.py and searchdb.py.
"""
import bisect, math, re

# (countries where OpenStreetMap already has practically every house number are left out, as a second copy would only double the
# download: the Netherlands, Germany, Austria, Poland, Czechia, Slovakia, Denmark, Norway, Serbia, Lithuania, Luxembourg, Liechtenstein,
# Taiwan, New Zealand and the Faroes. Portugal's gives no licence, and Greenland's terms haven't been read)
COUNTRIES = {"AU", "BE", "BR", "CA", "CH", "CL", "CO", "EE", "ES", "FI", "FR", "HK", "HR", "IS", "IT", "JP", "LV", "MX", "NC", "PF", "SG", "SI", "US", "UY"}
# areas of the app that hold another country's too
ALSO = {"asia/malaysia-singapore-brunei": ["SG"], "asia/china": ["HK"]}
# data sets under an agreement made with one user, a licence that is only assumed, or one of their own that we haven't read
NOT = ("us/mi/allegan", "us/mi/kent", "us/mi/muskegon", "us/ca/santa_cruz", "us/nv/carson")

# whole words, for names some sources write short: people's short forms are made whole by the app before it looks
WORDS = {"CA": {"st": "Street", "ave": "Avenue", "av": "Avenue", "rd": "Road", "dr": "Drive", "cres": "Crescent", "crt": "Court", "ct": "Court", "blvd": "Boulevard",
                "pl": "Place", "ln": "Lane", "terr": "Terrace", "hwy": "Highway", "cir": "Circle", "pky": "Parkway", "pkwy": "Parkway", "sq": "Square", "trl": "Trail",
                "gdns": "Gardens", "hts": "Heights", "line": "Line", "rte": "Route"}}
ROADS_CO = {"CL": "Calle", "KR": "Carrera", "CR": "Carrera", "AV": "Avenida", "AC": "Avenida Calle", "AK": "Avenida Carrera", "DG": "Diagonal", "TV": "Transversal", "CT": "Carretera"}


def title(s):
    """"21ST AVENUE" -> "21st Avenue", "VIA DELL'ARCO" -> "Via Dell'Arco": for names written in capitals; others are left as they are."""
    if not s.isupper(): return s
    return re.sub(r"[^\W\d_]+", lambda m: m[0].capitalize() if not (m.start() and (s[m.start() - 1].isdigit() or s[m.start() - 1] in "'\u2019" and len(m[0]) == 1)) else m[0].lower(), s)


def tidy(cc, street, num):
    """The street and number as they are typed, or None for one without either."""
    street = re.sub(r"\s+", " ", street or "").strip(); num = re.sub(r"\s+", " ", num or "").strip()
    if cc == "CO":
        # "KR 57" and "38C 30" -> "Carrera 57 # 38C" and "30": the way it's written there, "Carrera 57 # 38C-30"
        k, _, rest = street.partition(" "); street = (ROADS_CO.get(k.upper(), title(k)) + " " + title(rest)).strip(); a, _, b = num.rpartition(" ")
        if a and b.isdigit(): street, num = street + " # " + a, b
    else:
        street = title(street)
        if cc in WORDS:
            w = street.split(" ")
            # (only at the end, or before a direction: "St Clair Avenue" stays)
            for i in (len(w) - 1, len(w) - 2):
                if i > 0 and w[i].lower().strip(".") in WORDS[cc] and (i == len(w) - 1 or w[-1].upper() in ("N", "S", "E", "W", "NE", "NW", "SE", "SW")): w[i] = WORDS[cc][w[i].lower().strip(".")]; break
            street = " ".join(w)
    # "12 - 14" and "12-14" are found as 12; "12 A" as 12a
    m = re.fullmatch(r"0*(\d{1,5})\s?([A-Za-z]?)(\s?[-\u2013/]\s?\d{1,5}\s?[A-Za-z]?)?", num)
    if m and not (m[3] and "/" in m[3]): num = m[1] + m[2].lower()
    if not street or not re.search(r"[1-9]", num) or not re.search(r"\w", street): return None
    return street, num


# ---- leaving out the numbers the app places by itself ----

CLOSE = 25.0    # metres: a number is left out when the app would put it within this of its real place


def metres(a, b):
    return math.hypot((a[0] - b[0]) * 1.112, (a[1] - b[1]) * 1.112 * math.cos(math.radians(a[0] / 1e5)))   # (degrees x 100 000)


class Estimate:
    """The app's SearchQuery.estimate: where a number is, from the ones known in its street. known: {number: (lat, lon)}."""
    def __init__(self, known):
        self.known = known; self.all = sorted(known); self.side = [[n for n in self.all if n % 2 == p] for p in (0, 1)]

    def _from(self, l, n, gap, end):
        i = bisect.bisect_left(l, n); lo = l[i - 1] if i else None; hi = l[i] if i < len(l) else None
        if lo is not None and hi is not None and hi - lo <= gap:
            a, b = self.known[lo], self.known[hi]
            if metres(a, b) < 390:
                f = (n - lo) / (hi - lo); return a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f
        c = [x for x in (lo, hi) if x is not None and abs(x - n) <= end]
        return self.known[min(c, key=lambda x: abs(x - n))] if c else None

    def at(self, n):
        if n in self.known: return self.known[n]
        return self._from(self.side[n % 2], n, 40, 8) or self._from(self.all, n, 20, 5)


def number(s):
    m = re.match(r"\d{1,9}", s); return int(m[0]) if m else None


def needed(rows):
    """Of a street's rows (number, postcode, lat, lon; in the order of the number's text, as the app reads them), those to keep."""
    seen, l, twice = {}, [], False
    for r in rows:
        o = seen.get(r[0])
        if o and metres(o[2:], r[2:]) < 150: continue          # (flats of one house)
        if o: twice = True
        seen[r[0]] = r; l.append(r)
    if twice or len(l) < 4: return l                            # (two roads of one name: nothing can be worked out)
    first = {}
    for r in l:
        n = number(r[0])
        if n is not None: first.setdefault(n, r)
    keep = set()
    for p in (0, 1):
        N = sorted(n for n in first if n % 2 == p); i = 0
        while i < len(N):
            keep.add(N[i]); best = i + 1; a = first[N[i]][2:]; j = i + 2
            while j < len(N) and N[j] - N[i] <= 40:
                b = first[N[j]][2:]
                if metres(a, b) >= 390: break
                ok = True
                for k in range(i + 1, j):
                    f = (N[k] - N[i]) / (N[j] - N[i])
                    if metres((a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f), first[N[k]][2:]) > CLOSE: ok = False; break
                if ok: best = j
                elif j - best > 3: break
                j += 1
            i = best
    out = [r for r in l if number(r[0]) is None or number(r[0]) in keep and first[number(r[0])] is r]
    have = {r[0] for r in out}
    # and every one left out is looked up as the app will: any it would get wrong goes back in
    for _ in range(6):
        known = {}
        for r in l:
            n = number(r[0])
            if r[0] in have and n is not None: known.setdefault(n, r[2:])
        e = Estimate(known); more = []
        for r in l:
            if r[0] in have: continue
            q = e.at(number(r[0]))
            if q is None or metres(q, r[2:]) > CLOSE + 1: more.append(r[0])
        if not more: return [r for r in l if r[0] in have]
        have.update(more)
    return l
