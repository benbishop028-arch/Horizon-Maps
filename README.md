# Horizon Nav

Free sat nav for Android car head units, that also runs on Android Auto. No ads, no account and no tracking. Made by one person in their spare time, and a lot of it comes from your feedback here and on Reddit.

⬇️ **[Download the latest version](https://github.com/benbishop028-arch/Horizon-Maps/releases/tag/app)**: install the APK, and the app updates itself from then on.

⚙️ **[Every setting explained](SETTINGS.md)**: what each option in Settings does.

🔌 **[Using Horizon from other apps](INTEGRATION.md)**: for launcher and app developers: starting navigation and showing the next turn.

📘 **[Follow Horizon on Facebook](https://www.facebook.com/share/1A3uRerwsQ/)**: news, updates and questions.

💙 **[Support development](https://www.paypal.me/BBishop462)**: totally optional. The app stays free.

---

## Features

### 🗺️ The map
- Smooth 3D map with buildings, landmarks and trees, and optional 3D hills
- Your locator: a 3D car (saloon, hatchback, estate, SUV, pickup, van or sports) in any colour, an arrow, or your own picture
- 2D / 3D view, remembered between drives
- Day, night, auto and headlight-linked themes, plus satellite view
- Your zoom and North Up are remembered, and you can set your own default zoom
- Traffic overview when you're stopped (can be switched off)
- Junction close-ups at exits and slip roads

### 🧭 Navigation
- Routes with live traffic when you add a TomTom key. Without a key you still get offline routes and OpenStreetMap search, and routes with nothing downloaded first (Great Britain now, other countries as their files are added)
- Offline maps and offline routing for every country, several areas at once. Big countries can be downloaded a region at a time (a German state, an English county...), and the app suggests the area you're in
- Lane guidance on the turn card, plus a lane sign over the road at junctions
- Speed limits, speed cameras, average-speed zones and stop signs, with spoken warnings
- Flock and other number-plate (ALPR) cameras shown on the map (can be switched off)
- Faster-route suggestions while you drive
- Avoid tolls, motorways or ferries, or tolls only in chosen countries
- Lorry (HGV) routes: enter your lorry's height, width, length and weight, and routes avoid low bridges, weight limits and lorry bans, with a lorry check on each route, warnings for limits ahead, and lorry parks along the way
- Electric car planning: battery level, charge at arrival and charging stops, live charger availability, and Charging in place of the petrol button on the map page
- Live fuel prices in the UK, France, Austria and Germany, plus E85
- One-tap stops along the route: fuel, charging, coffee, food, services and toilets
- Report police, crashes, hazards, broken-down cars, mobile cameras, roadworks and closed roads, on the head unit, phone or Android Auto, and share them with other Horizon drivers (you choose)
- Voice guidance with or without road names, km/h or mph, 12 or 24-hour clock
- Move the speed limit and speedometer to the bottom, middle or top of the screen

### 📱 Phone and car
- Full Android Auto support, with the same map page as the app, and search and reports from the car screen
- The map on your driver's display (the screen behind the steering wheel), on cars whose Android Auto offers it
- The next turn in the notification, for car launchers and smartwatches that show navigation notifications
- Send a destination from your phone to the head unit
- Remembers where you parked (on the phone), with prices and opening hours for car parks at your destination
- Resumes your trip if the head unit restarts mid-journey

---

## Installing

### On a head unit or phone
1. Download the APK from the [download page](https://github.com/benbishop028-arch/Horizon-Maps/releases/tag/app) and open it.
2. Allow installing from unknown sources if it asks.
3. Open Horizon Nav and follow the setup: location permission, units, and your keys (see below).
4. For no-signal driving, download your area in **Settings › Offline maps**. "Near you" at the top of Choose an area suggests your region, which is a much smaller download than the whole country.

### On Android Auto
Android Auto only lists apps from outside the Play Store once you allow it:

1. Open Android Auto's settings on your phone (Settings › Connected devices › Android Auto, or the Android Auto app).
2. Scroll to the bottom and tap **Version** about 10 times until developer settings are on.
3. Open the ⋮ menu › **Developer settings**, and tick **Unknown sources**.
4. Back in Android Auto's settings, open **Customise launcher** and make sure **Horizon Nav** is ticked.

**Still not showing?** On some phones Android Auto ignores apps installed straight from the APK. Install it with one of these instead:

- **[KingInstaller](https://github.com/fcaronte/KingInstaller/releases)**: open the Horizon Nav APK with it. This has worked for most people who couldn't get it to show.
- **AAEnabler**: open the APK with it. If you use AAEnabler, update through it too. Updating from inside the app removes Horizon Nav from Android Auto, so the app saves new versions to your Downloads folder for AAEnabler to install instead.

Phones running **GrapheneOS, LineageOS** or other versions of Android without Google's own apps may not be able to show it on Android Auto at all. It still works on the phone itself.

### On iPhone (unofficial)
There's no official iPhone version, but **[peterdsp](https://github.com/peterdsp)** has made an independent iPhone and CarPlay app based on Horizon Nav: **[horizon-ios](https://github.com/peterdsp/horizon-ios)**. It's a separate project, not made or supported here, so please send questions and bug reports about it to that project.

---

## 🔑 Your free TomTom key (optional)

The map needs no key. A TomTom key adds online routes, the best address search, live traffic and sharp satellite photos. The app has no keys built in, so nothing goes through a server of mine. You add your own once, in **Settings › Keys & accounts**.

**TomTom**
1. Sign up at [developer.tomtom.com](https://developer.tomtom.com). On a phone, switching the browser to desktop view helps.
2. Open your dashboard and copy your API key (the default one is fine, with Routing and Search ticked).
3. Paste it into the TomTom box.

**Good to know**
- **Without a key** you still get the map, offline routes (download an area first, or let the app get the roads each trip needs by itself, where it has them), OpenStreetMap search and free satellite photos.
- **Cost:** TomTom has a free allowance that one person's driving won't use up.
- **One key on several devices** (phone and head unit) is fine.
- **Lorry drivers:** add the TomTom key. It's the only online service that checks every measurement (length, axle weight and hazardous goods as well as height and weight).

---

## 🔒 Privacy: what leaves the car

No account, no ads and no tracking. The only Horizon Nav server is the one for reports from other drivers, which you can switch off. The app talks directly to these services, and only for the feature you're using:

| Service | What it gets | What for |
|---|---|---|
| OpenFreeMap | The area of the map you're looking at (and your IP address, as with any website) | Map tiles, fonts and symbols |
| EOX | The area of satellite photo you're looking at | Free satellite photos (when no TomTom key is set) |
| TomTom (with your key) | Your position and destination | Routes, search, traffic, satellite photos, speed limits |
| OpenStreetMap services (Overpass, Nominatim, Photon) | The area around you | Speed cameras, number-plate cameras, speed limits, lorry height and weight limits, traffic lights, search, and the "Near you" area suggestion |
| Open-Meteo (in the Google Play version, our own server instead, which asks MET Norway without saying who for), RainViewer | Your rough position (for electric cars also about 100 points along your route) | Weather and the rain radar (only when Live weather is switched on); for electric cars also the temperature and hills for the battery estimate |
| Fuel price services (UK, France, Austria, Germany) | The area you're searching | Fuel prices |
| GitHub | Nothing about you | Checking for and downloading updates |
| ntfy.sh | The place you send, under your pairing code | "Send to car" from your phone (only if you pair a phone) |
| Horizon report server (Cloudflare) | The map area you're looking at; your reports and Still there / Gone taps with a random ID, if you share | Reports from other drivers (can be switched off) |

**Stays on the device:** saved places, recent destinations, the trip log and your settings. Your own reports too, unless you choose to share them with other drivers.

**Works with no signal** (once you've downloaded an area): the map, routes, search for downloaded places and UK postcodes, speed limits, speed cameras and traffic lights.

**Where the offline data comes from:** maps, places, addresses, speed limits and cameras from OpenStreetMap (© OpenStreetMap contributors, ODbL). UK postcodes in the offline packs for Great Britain from Ordnance Survey's Code-Point Open, under the Open Government Licence: Contains Ordnance Survey data © Crown copyright and database right 2026. Contains Royal Mail data © Royal Mail copyright and database right 2026. Contains National Statistics data © Crown copyright and database right 2026. US ZIP codes in the US packs from the U.S. Census Bureau's ZIP Code Tabulation Areas (Gazetteer files, public domain).

**Needs signal:** live traffic, online search, weather, fuel prices and updates.

---

## 🛠️ Troubleshooting

- **The APK download stops at 100% and never finishes:** this is the browser, not the app. Try another browser, or once it's installed, update from inside the app (Settings › About & backup).
- **Blank map:** the free map needs internet. Check you have signal, or download an area for offline use. TomTom features need your key in Settings › Keys & accounts.
- **"No signal" all the time, even though there is signal:** check the head unit's **date and time**. When they're wrong, every secure connection fails and looks like no signal.
- **Laggy on a slower head unit:** in Settings, turn off Shadows and Trees in parks, and lower the Map sharpness.
- **Phone getting hot or the battery draining on Android Auto:** set the frame rate to Auto (60 uses a lot of battery). The app also draws fewer frames by itself when the phone gets warm.
- **Driver's display shows only the app icon:** your car's Android Auto may not offer that screen to navigation apps. If it does but causes trouble, turn it off in Android Auto's Settings › Map on the driver's display.
- **An area says it "hasn't been built yet":** that region's pack isn't ready. Pick the whole country for now, or try again later.
- **Spoken directions missing:** check your device's text-to-speech voice is installed. If you hear the beeps but not the voice, try Settings › Sound › Voice channel › Media.
- **Lorry: "No route found":** no route could be found that your lorry fits. Check the measurements in Settings › Routes › Vehicle. Lorry routes are only as good as the limits on the map, so always follow the road signs.

---

## 💬 Feedback and bug reports

Bug reports, ideas and screenshots are very welcome, in [GitHub Issues](https://github.com/benbishop028-arch/Horizon-Maps/issues) or on Reddit.

The best way to report a problem: **Settings › About & backup › Feedback or a problem**. It sends a report with your app version and head unit details, which makes it much quicker to fix. Please include it in your issue.

⚠️ **Lane guidance** is the hardest part to get right. Some roads line up with the map's painted lanes and some don't, so tell me how it looks on yours.

See [CHANGELOG.md](CHANGELOG.md) for what's changed in each version.

---

## 🙌 Contributors

A big thank you to the people who have sent code, not just reports:

- **[yurividal](https://github.com/yurividal)**: Android Auto settings that apply straight away, the new speedometer positions and compact style, the split-screen trip bar, and wider Button and Card sizes ([#128](https://github.com/benbishop028-arch/Horizon-Maps/pull/128)); then the search and settings cards, voice search, the routes box and the app's look on the car screen ([#144](https://github.com/benbishop028-arch/Horizon-Maps/pull/144))
- **[Smile9799](https://github.com/Smile9799)**: fixes that got the app's automatic tests compiling and passing again

Thanks for all the testing! 🙏

---

## 📄 Licence

Horizon Nav is free software under the **[GNU General Public License v3.0](LICENSE)**. You can use, study, change and share it, and anything you build from it and share must also be released under the GPL with its source code.
