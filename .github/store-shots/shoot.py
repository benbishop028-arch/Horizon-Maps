"""Runs the real app in an emulator, drives it along a made-up trip through London and saves what's on its screen.

  python3 shoot.py <phone|unit> <day|night> <drive> <out folder>
"""
import json, math, os, subprocess, sys, threading, time
from xml.sax.saxutils import escape
kind, look, drive, out = sys.argv[1:5]; os.makedirs(out, exist_ok=True)
APP = "com.headunit.nav.public.dev"; D = json.load(open(os.path.join(os.path.dirname(__file__), "drives.json")))[drive]; T0 = time.time()

def adb(*a, data=None, quiet=False):
    try: r = subprocess.run(["adb", *a], input=data, capture_output=True, timeout=90)
    except subprocess.TimeoutExpired: print("slow:", a[:4], flush=True); return b""
    if r.returncode and not quiet: print("adb", a[:5], r.stderr.decode()[:300], flush=True)
    return r.stdout
def sh(c, **k): return adb("shell", c, **k)
def far(a, b): return math.hypot((a[0] - b[0]) * 111320, (a[1] - b[1]) * 111320 * math.cos(math.radians(a[0])))

n = 0
def shot(name):
    global n
    p = "%s/%s-%s-%02d-%s.png" % (out, kind, look, n, name); n += 1
    d = adb("exec-out", "screencap", "-p")
    if d[:4] == b"\x89PNG": open(p, "wb").write(d); print("%4d s %s %.5f,%.5f" % (time.time() - T0, os.path.basename(p), *at), flush=True)

# the GPS: once a second, on another thread, so a slow screenshot doesn't stop the car
at = D["line"][0]; speed = 0.0; run = True
def gps():
    global at
    i, t = 0, time.time()
    while run:
        now = time.time(); go = speed * (now - t); t = now
        while go > 0 and i + 1 < len(D["line"]):
            b = D["line"][i + 1]; d = far(at, b)
            if d <= go: at = b; go -= d; i += 1
            else: at = [at[0] + (b[0] - at[0]) * go / d, at[1] + (b[1] - at[1]) * go / d]; go = 0
        adb("emu", "geo", "fix", "%.6f" % at[1], "%.6f" % at[0], "12", "10", "%.1f" % (speed * 1.944), quiet=True)
        time.sleep(max(0.05, 1 - (time.time() - now)))

adb("root"); time.sleep(4); adb("wait-for-device")
sh("wm size %s; wm density %s; settings put system accelerometer_rotation 0; settings put secure location_mode 3; settings put global auto_time 0; settings put secure immersive_mode_confirmations confirmed; settings put system time_12_24 24" % (("1080x2340", 420) if kind == "phone" else ("1920x1080", 260)))
# (midday today: the sun is up, and the web's certificates still hold)
sh("date %s; cmd uimode night %s; settings put global heads_up_notifications_enabled 0; settings put system screen_off_timeout 1800000; svc power stayon true" % (time.strftime("%m%d1230%Y", time.gmtime()), "yes" if look == "night" else "no"))
for p in ("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "POST_NOTIFICATIONS"): sh("pm grant %s android.permission.%s" % (APP, p), quiet=True)
sets = {"setupdone": "true", "theme": look, "seasonal": "false", "wxrain": "false", "wxsnow": "false", "wxfog": "false", "voice": "false",
        "playinvite": "never", "roadsmobile": "true"}   # (no invitation to test, and the roads fetched without asking)
xml = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n" + "".join('<string name="%s">%s</string>\n' % (k, escape(v)) for k, v in sets.items()) + "</map>\n"
adb("shell", "run-as %s sh -c 'mkdir -p shared_prefs && cat > shared_prefs/drive_launcher.xml'" % APP, data=xml.encode())
threading.Thread(target=gps, daemon=True).start(); time.sleep(3)
sh("logcat -c; monkey -p %s -c android.intent.category.LAUNCHER 1" % APP)
for s in (20, 25, 30): time.sleep(s); shot("home")
sh("am start -a android.intent.action.VIEW -d 'geo:%s,%s?q=%s,%s(Tower%%20of%%20London)' -p %s" % (*D["to"], *D["to"], APP))
for _ in range(14): time.sleep(4); shot("choose")
speed = 9.0
end = time.time() + 420
while time.time() < end and far(at, D["line"][-1]) > 60: shot("drive"); time.sleep(3)
speed = 0.0; time.sleep(5); shot("end"); run = False
open("%s/%s-%s-log.txt" % (out, kind, look), "wb").write(adb("logcat", "-d", "-t", "3000", "*:W"))
