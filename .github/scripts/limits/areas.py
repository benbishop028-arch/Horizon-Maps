#!/usr/bin/env python3
"""Makes app/src/main/assets/limitareas.txt: which downloadable area's speed limit file (limits.bin) covers which part of the world.

  python3 -I areas.py DIR OUT      (DIR: the start of each area's limits.bin, up to the end of its list of squares, named by the area's id)

A line for each area: its id, then the zoom-9 squares (row x 512 + column) it has roads in, as runs "first+more" counted from the end of the
run before, all in base 36. The biggest areas come first and the ones inside them are left out (Hampshire, with England & Wales there), so
there are few borders to cross. One whose own list is too long to fetch on the road (over 2.5 MB) is only used where nothing smaller covers it,
and over 4 MB not at all: the app asks OpenStreetMap there, as before.
"""
import array, os, sys

MOST, HANDY = 4_100_000, 2_500_000


def b36(n):
    s = ""
    while True:
        n, d = divmod(n, 36); s = "0123456789abcdefghijklmnopqrstuvwxyz"[d] + s
        if n == 0: return s


def main(src, out):
    areas = []
    for a in sorted(os.listdir(src)):
        b = open(os.path.join(src, a), "rb").read()
        if b[:4] != b"HNL1" or int.from_bytes(b[4:8], "big") != 14: sys.exit(f"{a}: not a limits file")
        n = int.from_bytes(b[8:12], "big")
        v = array.array("I", b[12:12 + 12 * n])
        if sys.byteorder == "little": v.byteswap()
        # (the squares at zoom 12 decide what's covered by smaller areas; a border square of a neighbour hides nothing there)
        z12 = {(k >> 14 >> 2) * 4096 + ((k & 16383) >> 2) for k in v[0::3]}
        z9 = {(k >> 14 >> 5) * 512 + ((k & 16383) >> 5) for k in v[0::3]}
        areas.append((n * 12, a, z12, z9))
    areas.sort(key=lambda x: (x[0] > HANDY, -x[0], x[1]))
    seen, keep, left = set(), [], []
    for size, a, z12, z9 in areas:
        if size > MOST or (z12 and len(z12 - seen) <= 0.002 * len(z12)): left.append(a); continue
        seen |= z12; keep.append((a, z9))
    with open(out, "w") as f:
        for a, z9 in keep:
            runs, last, s = [], 0, sorted(z9)
            i = 0
            while i < len(s):
                j = i
                while j + 1 < len(s) and s[j + 1] == s[j] + 1: j += 1
                runs.append(b36(s[i] - last) + ("+" + b36(j - i) if j > i else "")); last = s[j]; i = j + 1
            f.write(a + " " + " ".join(runs) + "\n")
    print(len(keep), "areas,", os.path.getsize(out), "bytes; left out:", ", ".join(left))


main(*sys.argv[1:3])
