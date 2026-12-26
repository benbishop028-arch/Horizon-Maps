"""The offline map areas most in need of a rebuild, for the weekly run of "Build country packs".

oldest_packs.py <PackRegions.kt> <owner/repo> [how many]   prints them as Geofabrik paths, comma separated

An area is as old as the older of its roads and its map, so one whose map build failed comes round again the week after. Areas built in the
last 75 days are left alone. Ones that were never (fully) built get a few tries a week at most: some may never work, and mustn't crowd out the rest.
"""
import datetime, json, os, subprocess, sys
from concurrent.futures import ThreadPoolExecutor

FRESH_DAYS, TRIES = 75, 3


def tag(path):
    p = path.split("/")
    return "pack-" + "-".join(p[1:] if len(p) > 1 else p)


def age(assets):
    """The date of the older of roads and map ("" when either is missing). A file in parts is as new as its newest part."""
    def newest(name):
        return max((a["updated_at"] for a in assets if a["name"] == name or a["name"].startswith(name + ".part")), default="")
    return min(newest("tiles.tar"), newest("map.pmtiles"))


def pick(dates, today, n):
    """dates: {path: date or ""}; paths that couldn't be looked up aren't in it."""
    cut = (today - datetime.timedelta(days=FRESH_DAYS)).isoformat()
    never = sorted(p for p, d in dates.items() if not d)
    # (a different few each week)
    k = today.isocalendar()[1] * TRIES % len(never) if never else 0
    never = (never[k:] + never[:k])[:min(TRIES, n)]
    old = sorted((d, p) for p, d in dates.items() if d and d[:10] < cut)
    return [p for d, p in old[:n - len(never)]] + never


def look(repo, path):
    for _ in range(3):
        r = subprocess.run(["gh", "api", "repos/%s/releases/tags/%s" % (repo, tag(path))], capture_output=True, text=True)
        if r.returncode == 0: return path, age(json.loads(r.stdout)["assets"])
        if "404" in r.stderr: return path, ""
    return path, None


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    out = subprocess.run([sys.executable, "-I", os.path.join(here, "search", "all_areas.py"), sys.argv[1]], capture_output=True, text=True, check=True).stdout
    paths = ["ew", "cut/singapore", "cut/brunei", "cut/dutch-caribbean"] + [json.loads(l)["path"] for l in out.splitlines()]
    with ThreadPoolExecutor(8) as ex: got = dict(ex.map(lambda p: look(sys.argv[2], p), paths))
    dates = {p: d for p, d in got.items() if d is not None}
    if len(dates) < 0.9 * len(paths): sys.exit("Couldn't look up enough areas (%d of %d)" % (len(dates), len(paths)))
    n = int(sys.argv[3]) if len(sys.argv) > 3 else -(-len(paths) // 13)
    l = pick(dates, datetime.date.today(), n)
    print("%d areas, %d never fully built; this week: %s" % (len(paths), sum(not d for d in dates.values()), ", ".join("%s (%s)" % (p, dates[p][:10] or "new") for p in l)), file=sys.stderr)
    print(",".join(l))
