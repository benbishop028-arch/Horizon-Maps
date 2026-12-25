#!/usr/bin/env python3
"""The areas to build lanes for, as the workflow's matrix: plan.py <all_areas.jsonl> <typed areas, or "all">."""
import json, sys

known = [json.loads(l)["path"] for l in open(sys.argv[1], encoding="utf-8")]
want = sys.argv[2].strip().lower()
if want in ("", "all"):
    # each place once: not the parts of a country that is there whole, and Great Britain and Ireland rather than the UK's own pieces
    paths = [p for p in known if not p.startswith("europe/united-kingdom") and not any(p != q and p.startswith(q + "/") for q in known)]
    if "europe/great-britain" not in paths: paths.append("europe/great-britain")
else:
    paths = [p.strip().strip("/") for p in want.replace("\n", ",").split(",") if p.strip()]
paths = sorted(set(paths))
if len(paths) > 256: raise SystemExit("Too many areas in one run (%d): the most is 256" % len(paths))
print("areas=" + json.dumps([{"path": p, "tag": "-".join(p.split("/")[1:] or [p])} for p in paths]))
