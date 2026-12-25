#!/usr/bin/env python3
"""
Checks a finished landmark library before it is copied to the app's storage: every landmark the app or the library's own lists name has a
model, the distant copies are there, and no file is damaged. Usage: check_landmarks.py LIBRARY_DIR APP_INDEX_JSON
"""
import glob, gzip, json, os, struct, sys


def main():
    lib, index = sys.argv[1:3]
    files = os.listdir(lib + "/models"); have = set(files)
    ids = {e["id"] for e in json.load(open(index))}
    tiles = json.load(open(lib + "/manifest.json"))["tiles"]
    absent = [t for t in tiles if not os.path.exists(f"{lib}/index/12/{t}.json")]
    for f in glob.glob(lib + "/index/12/*/*.json"): ids |= {e["id"] for e in json.load(open(f))}
    missing = sorted(i for i in ids if i + ".lm.gz" not in have)
    far = sum(f.endswith(".far.lm.gz") for f in files); bad = []
    for f in files:
        try:
            b = gzip.open(f"{lib}/models/{f}").read(); n = struct.unpack("<i", b[:4])[0]
            if n <= 0 or n % 3 or len(b) != 12 + n * 12: bad.append(f)
        except Exception: bad.append(f)
    print("landmarks", len(ids), "distant copies", far, "missing", missing[:10], "damaged", bad[:10], "lists missing", absent[:10])
    if missing or bad or absent or far < 3000: sys.exit("the library isn't complete: nothing is uploaded")


if __name__ == "__main__":
    main()
