"""Scores what the app's search found (found.json, from SearchCheck.kt) against searches.json, both in the folder given."""
import collections, json, math, os, sys


def metres(a, b): return math.hypot((a[0] - b[0]) * 111320, (a[1] - b[1]) * 111320 * math.cos(math.radians(a[0])))


d = sys.argv[1]
want, found = (json.load(open(os.path.join(d, f), encoding="utf-8")) for f in ("searches.json", "found.json"))
kinds = collections.defaultdict(collections.Counter)
for w, f in zip(want, found):
    far = [metres(r[2:4], w["right"]) for r in f["r"]]
    how = "nothing" if not far else "first" if far[0] <= w["within"] else "in the top 5" if min(far[:5]) <= w["within"] else "wrong"
    kinds[w["kind"]][how] += 1
    if how != "first": print("%-26s %-44s %s" % (w["kind"], w["q"], how + (": %s, %s" % tuple(f["r"][0][:2]) if f["r"] else "")))
print()
for k, v in kinds.items(): print("%-26s %d of %d first, %s" % (k, v["first"], sum(v.values()), dict(v)))
ms = sorted(f["ms"] for f in found); print("half took under %.0f ms, the slowest %.0f ms" % (ms[len(ms) // 2], ms[-1]))
