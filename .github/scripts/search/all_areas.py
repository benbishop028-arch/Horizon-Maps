#!/usr/bin/env python3
"""
Every area the app offers for download, read from the app's own list (PackRegions.kt), so "all" in the Build search files
workflow always matches what people can download. Prints one JSON line per area: {"path": ..., "cc": ...}. The cut-out areas
(cut/...) are left out: they have no Geofabrik extract of their own.

Usage: all_areas.py app/src/main/kotlin/com/headunit/launcher/PackRegions.kt
"""
import json, re, sys

src = open(sys.argv[1], encoding="utf-8").read()
body = src[src.index("val all: List<PackRegion> = buildList {"):]
body = body[:body.index("\n    }\n")]   # (to the end of the list only)
out, lists = [], {}

# the named lists: pairs ("albania" to ("Albania" to "AL")) or plain slugs ("alabama")
for m in re.finditer(r"val (\w+) = listOf\((.*?)\n\s*\)", body, re.S):
    text = m.group(2)
    pairs = re.findall(r'"([^"]+)" to \("[^"]*" to "([^"]*)"\)', text)
    lists[m.group(1)] = pairs if pairs else [(s, None) for s in re.findall(r'"([^"]+)"', text)]

for line in body.splitlines():
    m = re.search(r'add\(r\("[^"]*", "([^"]+)", "[^"]*", "([^"]*)"\)\)', line)
    if m: out.append((m.group(1), m.group(2))); continue
    m = re.search(r'for \(\(?(\w+)(?:, \w+\))? in (\w+)\) add\(r\("[^"]*", "([^"$]*)\$\w+", [^,]+, (?:"([^"]*)"|\w+\.second)\)\)', line)
    if m:
        for slug, cc in lists[m.group(2)]:
            out.append((m.group(3) + slug, cc if cc is not None else m.group(4)))

# regions inside big countries: sub("germany", "europe/germany", "DE", listOf(t("bayern", ...), ...)), or a plain list of
# slugs turned into t(...) by .map { }
starts = [m for m in re.finditer(r'sub\("[^"]+", "([^"]+)", "([^"]*)", listOf\(', body)]
for i, m in enumerate(starts):
    block = body[m.end():starts[i + 1].start() if i + 1 < len(starts) else len(body)]
    if ").map {" in block: slugs = re.findall(r'"([^"]+)"', block[:block.index(").map {")])
    else: slugs = re.findall(r't\("([^"]+)"', block)
    for slug in slugs: out.append((m.group(1) + "/" + slug, m.group(2)))

seen = set()
for path, cc in out:
    if path.startswith("cut/") or path in seen: continue
    seen.add(path)
    print(json.dumps({"path": path, "cc": cc or ""}))
