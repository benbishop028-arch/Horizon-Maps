"""Traffic test: collects open traffic data for a while into a folder. Separate from the app.

  python3 collect.py <folder> <minutes>

Bus and coach positions (Bus Open Data Service) every 20 seconds; motorway signs, lowered limits and closures (National Highways)
every few minutes. The keys come from the environment and are never printed or saved: errors show only what kind they were.
"""
import datetime, gzip, json, os, sys, threading, time, urllib.error, urllib.parse, urllib.request
import xml.etree.ElementTree as ET

W, S, E, N = -1.65, 50.80, -1.00, 51.27          # Southampton, the M27 and the M3 up to Basingstoke
BODS = os.environ.get("BODS_URL", "https://data.bus-data.dft.gov.uk/api/v1/datafeed/")
NH = os.environ.get("NH_URL", "https://api.data.nationalhighways.co.uk")
BODS_KEY = os.environ.get("BODS_API_KEY", "").strip()
NH_KEY = os.environ.get("NATIONAL_HIGHWAYS_KEY", "").strip()
GAP = float(os.environ.get("NH_GAP", "6.5"))      # National Highways allows 10 requests a minute
BUS_EVERY = float(os.environ.get("BUS_EVERY", "20"))
stop = threading.Event()
lock = threading.Lock()


class SameHost(urllib.request.HTTPRedirectHandler):
    """A redirect to another site is not followed, so a key can't be handed to it."""
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        if urllib.parse.urlsplit(newurl)[:2] != urllib.parse.urlsplit(req.full_url)[:2]:
            raise urllib.error.HTTPError("", code, "redirected elsewhere", headers, None)
        return super().redirect_request(req, fp, code, msg, headers, newurl)


opener = urllib.request.build_opener(SameHost)


def get(url, headers=None):
    req = urllib.request.Request(url, headers={"User-Agent": "traffic-test/1.0", "Accept-Encoding": "gzip", **(headers or {})})
    with opener.open(req, timeout=40) as r:
        b = r.read()
        return (gzip.decompress(b) if r.headers.get("Content-Encoding") == "gzip" else b), r.headers


def why(e):
    """What went wrong, without the address (it has the key in it)."""
    return f"HTTP {e.code}" if isinstance(e, urllib.error.HTTPError) else type(e).__name__


class Out:
    def __init__(self, folder):
        os.makedirs(folder, exist_ok=True)
        self.f = {n: gzip.open(os.path.join(folder, n + ".jsonl.gz"), "at", encoding="utf-8") for n in ("buses", "highways", "log")}

    def put(self, name, row):
        with lock:
            self.f[name].write(json.dumps(row, separators=(",", ":")) + "\n")

    def close(self):
        with lock:
            for f in self.f.values(): f.close()


def local(tag): return tag.rsplit("}", 1)[-1]


def vehicles(xml):
    """(vehicle, operator, line, time of the position, lat, lon) for each vehicle in a SIRI-VM answer."""
    for a in ET.fromstring(xml).iter():
        if local(a.tag) != "VehicleActivity": continue
        v = {}
        for x in a.iter():
            if x.text and x.text.strip(): v.setdefault(local(x.tag), x.text.strip())
        try: yield v.get("OperatorRef", "") + "/" + v["VehicleRef"], v.get("OperatorRef", ""), v.get("PublishedLineName", v.get("LineRef", "")), v["RecordedAtTime"], float(v["Latitude"]), float(v["Longitude"])
        except (KeyError, ValueError): continue


def buses(out):
    url = BODS + "?" + urllib.parse.urlencode({"boundingBox": f"{W},{S},{E},{N}", "api_key": BODS_KEY})
    last, wait = {}, BUS_EVERY
    while not stop.is_set():
        t = time.time(); row = {"t": round(t), "what": "buses"}
        try:
            body, _ = get(url); n = new = 0
            for v, op, line, at, lat, lon in vehicles(body):
                n += 1
                if last.get(v) == at: continue
                last[v] = at; new += 1
                out.put("buses", [round(t), v, op, line, at, round(lat, 6), round(lon, 6)])
            row.update(ok=1, n=n, new=new, bytes=len(body)); wait = BUS_EVERY
        except Exception as e:
            row.update(ok=0, why=why(e)); wait = min(300, wait * 2)
        out.put("log", row)
        stop.wait(max(1, wait - (time.time() - t)))


def stamp(hours): return (datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(hours=hours)).strftime("%Y-%m-%dT%H:%M:%S")


FEEDS = {   # name: (every so many seconds, path, what to ask for)
    "signs": (180, "/dvms/v1.0/vms", lambda: {"bBox": f"{S},{W},{N},{E}"}),
    "limits": (300, "/sma/v1.0/speedManagedAreas", lambda: {"speedRestrictionType": "unplanned", "startDateTime": stamp(-24), "endDateTime": stamp(2)}),
    "closures": (600, "/roads/v2.0/closures", lambda: {"closureType": "unplanned", "startDateTime": stamp(-24), "endDateTime": stamp(2)}),
}


def highways(out):
    due, prev = {k: 0.0 for k in FEEDS}, {}
    while not stop.is_set():
        name = min(due, key=due.get)
        if due[name] > time.time(): stop.wait(min(5, due[name] - time.time())); continue
        every, path, ask = FEEDS[name]; t = time.time(); due[name] = t + every
        row = {"t": round(t), "what": name}
        try:
            url, pages, size = NH + path + "?" + urllib.parse.urlencode(ask()), [], 0
            for _ in range(15):
                body, h = get(url, {"Ocp-Apim-Subscription-Key": NH_KEY, "X-Response-MediaType": "application/json"})
                size += len(body)
                if body.strip(): pages.append(json.loads(body))
                stop.wait(GAP)
                nxt = h.get("x-next")
                if not nxt or stop.is_set(): break
                if nxt.startswith("http"): new = nxt
                elif nxt.startswith("/"): new = NH + nxt
                else:
                    p = urllib.parse.urlsplit(url); q = dict(urllib.parse.parse_qsl(p.query)); q["pageCursor"] = nxt
                    new = p._replace(query=urllib.parse.urlencode(q)).geturl()
                if urllib.parse.urlsplit(new)[:2] != urllib.parse.urlsplit(NH)[:2] or new == url: break
                url = new
            row.update(ok=1, pages=len(pages), bytes=size)
            same = json.dumps(pages, sort_keys=True)
            if prev.get(name) != same: prev[name] = same; out.put("highways", {"t": round(t), "what": name, "pages": pages})
        except Exception as e:
            row.update(ok=0, why=why(e)); stop.wait(GAP)
        out.put("log", row)


def main():
    folder, minutes = sys.argv[1], float(sys.argv[2])
    if not BODS_KEY and not NH_KEY: sys.exit("No keys: add the secrets BODS_API_KEY and NATIONAL_HIGHWAYS_KEY")
    out = Out(folder)
    ts = [threading.Thread(target=f, args=(out,), daemon=True) for f, k in ((buses, BODS_KEY), (highways, NH_KEY)) if k]
    for t in ts: t.start()
    end = time.time() + minutes * 60
    while time.time() < end: time.sleep(min(30, max(0.05, end - time.time())))
    stop.set()
    for t in ts: t.join(60)
    out.close()
    print("Collected for", minutes, "minutes")


if __name__ == "__main__": main()
