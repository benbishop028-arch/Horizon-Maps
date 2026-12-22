#!/usr/bin/env python3
"""
Carries over the landmark models that build_dataset.py does not make, from the files already published.

Two sets of models live only on the `landmark-data` branch: the 679 that used to be built into the app (listed in
app/src/main/assets/landmarks/index.json, which the app still relies on), and the light distant copies (<id>.far.lm.gz). A rebuild that
published only its own output wiped them twice (16 and 21 December 2026), and most landmarks vanished from the map.

Usage: keep_published.py OUT_DIR PUBLISHED_DIR INDEX_JSON
Copies every model in PUBLISHED_DIR that OUT_DIR lacks, then fails (so nothing is published) if any landmark the app lists has no model or
the distant copies are missing.
"""
import json, os, shutil, sys


def main():
    out, old, index = sys.argv[1:4]
    have = set(os.listdir(out + "/models")); kept = 0
    for f in sorted(os.listdir(old + "/models")):
        if f.endswith(".lm.gz") and f not in have:
            shutil.copyfile(f"{old}/models/{f}", f"{out}/models/{f}"); kept += 1
    now = set(os.listdir(out + "/models"))
    missing = [e["id"] for e in json.load(open(index)) if e["id"] + ".lm.gz" not in now]
    far = sum(f.endswith(".far.lm.gz") for f in now)
    print("kept", kept, "published models; now", len(now) - far, "models and", far, "distant copies; missing", len(missing), missing[:10])
    if missing or far < 3000: sys.exit("not publishing: models the app needs would be lost")


if __name__ == "__main__":
    main()
