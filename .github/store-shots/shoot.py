"""Runs the real app in an emulator, drives it along a made-up trip through London and saves what's on its screen.

  python3 shoot.py <phone|unit> <day|night> <drive> <out folder>
"""
import json, math, os, subprocess, sys, threading, time
from xml.sax.saxutils import escape
kind, look, drive, out = sys.argv[1:5]; os.makedirs(out, exist_ok=True)
APP = "com.headunit.nav.public.dev"; D = json.load(open(os.path.join(os.path.dirname(__file__), "drives.json")))[drive if drive in ("thames", "city") else "thames"]; T0 = time.time()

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
    p = "%s/%s-%s-%s-%03d-%s.png" % (out, kind, look, drive, n, name); n += 1
    d = adb("exec-out", "screencap", "-p")
    if d[:4] == b"\x89PNG": open(p, "wb").write(d); print("%4d s %s %.5f,%.5f" % (time.time() - T0, os.path.basename(p), *at), flush=True)

# the GPS: once a second, on another thread, so a slow screenshot doesn't stop the car
at = D["line"][0] if drive in ("thames", "city") else [51.50405, -0.11665]; speed = 0.0; held = False; run = True
def gps():
    global at
    i, t = 0, time.time()
    while run:
        now = time.time(); go = 0 if held else speed * (now - t); t = now
        while go > 0 and i + 1 < len(D["line"]):
            b = D["line"][i + 1]; d = far(at, b)
            if d <= go: at = b; go -= d; i += 1
            else: at = [at[0] + (b[0] - at[0]) * go / d, at[1] + (b[1] - at[1]) * go / d]; go = 0
        adb("emu", "geo", "fix", "%.6f" % at[1], "%.6f" % at[0], "12", "10", "%.1f" % (speed * 1.944), quiet=True)
        time.sleep(max(0.05, 1 - (time.time() - now)))

adb("root"); time.sleep(4); adb("wait-for-device")
sh("wm size %s; wm density %s; settings put system accelerometer_rotation 0; settings put secure location_mode 3; settings put global auto_time 0; settings put secure immersive_mode_confirmations confirmed; settings put system time_12_24 24" % (("1080x2340", 420) if kind == "phone" else ("1920x1080", 260)))
# (midday today: the sun is up, and the web's certificates still hold)
sh("date %s; cmd uimode night %s; settings put global hide_error_dialogs 1; settings put secure anr_show_background 0; settings put global heads_up_notifications_enabled 0; settings put system screen_off_timeout 1800000; svc power stayon true" % (time.strftime("%m%d1230%Y", time.gmtime()), "yes" if look == "night" else "no"))
for p in ("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "POST_NOTIFICATIONS"): sh("pm grant %s android.permission.%s" % (APP, p), quiet=True)
sets = {"setupdone": "true", "theme": look, "seasonal": "false", "wxrain": "false", "wxsnow": "false", "wxfog": "false", "voice": "false",
        "playinvite": "never", "roadsmobile": "true", "arrowsize2": "85", "keepzoom": "true", "freezoom": "-0.6"}
if drive == "choice": sets["autostartroute"] = "false"   # (no invitation to test, and the roads fetched without asking)
xml = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n" + "".join('<string name="%s">%s</string>\n' % (k, escape(v)) for k, v in sets.items()) + "</map>\n"
adb("shell", "run-as %s sh -c 'mkdir -p shared_prefs && cat > shared_prefs/drive_launcher.xml'" % APP, data=xml.encode())
threading.Thread(target=gps, daemon=True).start(); time.sleep(3)
sh("logcat -c; monkey -p %s -c android.intent.category.LAUNCHER 1" % APP)
def ask(s): sh("am start -n %s/com.headunit.launcher.MainActivity --es shot '%s'" % (APP, s))
time.sleep(40)
ask("slot,home,51.5226,-0.1571,Home"); ask("slot,work,51.5152,-0.0722,Work")
for s in (20, 20): time.sleep(s); shot("home")
if drive == "looks":
    for name, v in (("eye", "51.5022,-0.1215,15.6,215,62"), ("eye2", "51.5015,-0.1222,15.1,205,66"), ("bridge", "51.5066,-0.0765,15.5,315,62"), ("bridge2", "51.5055,-0.0754,16.0,330,60"),
                    ("city", "51.5130,-0.0825,15.4,225,62"), ("city2", "51.5115,-0.0845,15.0,200,66"), ("pauls", "51.5128,-0.0975,15.8,150,62"), ("parliament", "51.4998,-0.1250,16.0,285,60"),
                    ("shard", "51.5075,-0.0860,15.3,20,64")):
        ask("look," + v); time.sleep(25); shot(name); time.sleep(20); shot(name); time.sleep(15); shot(name)
    run = False; open("%s/%s-%s-%s-log.txt" % (out, kind, look, drive), "wb").write(adb("logcat", "-d", "-t", "3000", "*:W")); sys.exit()
if drive == "choice":
    # the route choice, and its times to leave (a tap on "Leave"), for a few trips
    for name, to in (("oxford", "51.7520,-1.2577?q=51.7520,-1.2577(Oxford)"), ("brighton", "50.8225,-0.1372?q=50.8225,-0.1372(Brighton)"), ("windsor", "51.4839,-0.6044?q=51.4839,-0.6044(Windsor%20Castle)"),
                     ("wembley", "51.5560,-0.2796?q=51.5560,-0.2796(Wembley%20Stadium)")):
        sh("am start -a android.intent.action.VIEW -d 'geo:%s' -p %s" % (to, APP))
        for _ in range(7): time.sleep(6); shot(name)
        sh("input tap %s" % ("220 2064" if kind == "phone" else "135 551"))
        for _ in range(3): time.sleep(4); shot(name + "-leave")
        ask("end"); time.sleep(12)
    run = False; open("%s/%s-%s-%s-log.txt" % (out, kind, look, drive), "wb").write(adb("logcat", "-d", "-t", "3000", "*:W")); sys.exit()
sh("am start -a android.intent.action.VIEW -d 'geo:%s,%s?q=%s,%s(Tower%%20of%%20London)' -p %s" % (*D["to"], *D["to"], APP))
for _ in range(14): time.sleep(4); shot("choose")
speed = 8.4
ask("zoom,-0.7")
end = time.time() + 1100
while time.time() < end and far(at, D["line"][-1]) > 60:
    # (the car stands still a moment before each picture, its speed still showing: the emulator draws the map seconds late, and the arrow ran ahead of it)
    time.sleep(6); held = True; ask("hold"); time.sleep(6); shot("drive"); ask("go"); held = False
speed = 0.0; time.sleep(5); shot("end"); run = False
open("%s/%s-%s-%s-log.txt" % (out, kind, look, drive), "wb").write(adb("logcat", "-d", "-t", "3000", "*:W"))
