#!/bin/zsh
# Renders out/*.svg into transparent 1200x660 PNGs (3x the 400x220 drawing) with the local headless Chrome, then into
# WebP for the app (app/src/main/res/drawable-nodpi/lv_*.webp). Needs: node gen.js first; python3 with Pillow.
set -e
cd "${0:A:h}"
CH=~/.local/share/browsers/chrome-headless-shell
mkdir -p png
for f in out/*.svg; do
  n=${f:t:r}
  print -r -- "<!doctype html><html><head><style>html,body{margin:0;background:transparent}svg{width:1200px;height:660px;display:block}</style></head><body>$(cat $f)</body></html>" > png/$n.html
  $CH --headless --default-background-color=00000000 --hide-scrollbars --screenshot=$PWD/png/$n.png --window-size=1200,660 file://$PWD/png/$n.html 2>/dev/null
  rm png/$n.html
done
python3 -I - "$PWD" <<'EOF'
import sys, os
from PIL import Image
here = sys.argv[1]
res = os.path.join(here, '..', '..', 'app', 'src', 'main', 'res', 'drawable-nodpi')
os.makedirs(res, exist_ok=True)
for f in sorted(os.listdir(os.path.join(here, 'png'))):
    if not f.endswith('.png'): continue
    im = Image.open(os.path.join(here, 'png', f)).convert('RGBA')
    out = os.path.join(res, 'lv_' + f[:-4] + '.webp')
    im.save(out, 'WEBP', quality=88, method=6)
    print(f, os.path.getsize(out))
EOF
