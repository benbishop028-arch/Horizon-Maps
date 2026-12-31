# Horizon Nav: to-do list

Rebuilt on 29 October 2026 (bugs updated 2 November 2026) from the Reddit threads (r/Androidheadunits and r/AndroidAuto), GitHub issues and messages passed on directly, and checked against the code. The numbers are new; they don't match the older list.

Move items to **Done** as they ship, and add new requests at the bottom of the right list.

## Bugs still open

- **A notice when installing an offline map** on a 2 GB head unit (Head-Whole5462, r/Androidheadunits). Screenshot not seen yet: ask for it again.
- **"Well, what now?"** (Opposite-Working727, r/Androidheadunits). Screenshot not seen yet: ask what it shows.

## Features requested

2. **Change the app's language.** Asked on r/Androidheadunits. Parked for now.
6. **Import saved places from Google Maps** (from a Google Takeout file).
7. **Copy offline map packs from another device.** For example, download on a phone or PC at home and copy them across by USB, for when the car can't reach home Wi-Fi.
9. **Swap the search bar for a search icon**, for people who want even more of the map on show.
10. **Choose where your arrow sits on screen.** Requested on Android Auto, for one car where the centre felt too far left. The automatic centring added since may cover this. Check before building.
11. **Radarbot integration** for speed cameras on the route. Radarbot doesn't offer a public way in, so this may not be possible. The app's own camera data is used instead.
12. **Map options on Android Auto.** Layers such as traffic and satellite, and reports. Android Auto only allows a few buttons of its own, so this needs a different approach there.
13. **Android Auto voice search.** Pressing Android Auto's own mic and asking for a place says "Sorry, I didn't understand". "Navigate to …" with the app named may already work. Needs testing.
14. **Motorcycle option.** Asked on Reddit (December 2026) and said to be on the list. First check how good the motorcycle routes are, with and without an API key, and what riders want most: twistier roads, avoiding motorways, or something else.

### Ideas from JMonkeyy64 (Reddit, 28 December 2026)

- [ ] **Offline maps:** choose several countries at once and let them download one after another; show the map's date and whether
  there's an update more clearly; check that a trip across two downloaded areas works well, on the map and for the route.
- [ ] **Official Dutch speed limits** (NDW/WKD, NWB), by direction and time of day, and temporary limits. He may look into how to match
  them to the roads and how often they change. Check the licence first.
- [ ] **NDW's measured speeds** for the Netherlands: belongs with the traffic plan (`TRAFFIC_PLAN.md`), never shown as a speed limit.
- [ ] **Advisory speeds on bends** from OpenStreetMap signs, beside the app's own worked-out bend warnings.
- [ ] **Clearer way back to your position** on Android Auto once the map has been moved.
- [ ] **Smaller parking list** on Android Auto.
- [ ] **Live traffic lights** (Dutch UDAP): much later, as it needs authorised access.
- He offered to help with Dutch wording, split screen testing and the speed limit research.

## After the move to MapLibre (come back to these)

- **Routes and search without a TomTom key.** Online routes need the user's own free TomTom key (or Plus). Without one, people get offline routes in downloaded areas, and search through Photon, Nominatim and postcodes.io. Our own online search and routes would replace this: see the plan just below this list.

- **Traffic data plan** (live traffic without TomTom). The idea: our own server collects open traffic data and the app only talks to our server, so no keys go in the app and it can work in the Play version. **The steps, in order, are in [TRAFFIC_PLAN.md](TRAFFIC_PLAN.md).** The eight parts behind it:
  - **Buses as traffic sensors.** England's Bus Open Data Service shares live bus positions (about every 10 seconds, free, needs an account). Speeds between stops, compared with what's normal for that stretch and time, show jams on town roads. Leave out bus lanes and time at stops. Start with a small test for one city (Southampton suggested), run apart from the app for a week or two and checked against the real roads. The account's key goes in GitHub or Cloudflare secrets, never in the app.
  - **Buses in other countries.** The same trick with live bus positions elsewhere, found through the Mobility Database (a public list of transport feeds from over 99 countries; only some have live positions). Do this after the English test works. Check each feed's licence and how often it updates before using it.
  - **Coaches as motorway sensors.** The same trick as the buses, for motorways: National Express, FlixBus and others run on them all day. Coaches are limited to about 62 mph, so only speeds well below that count as slow traffic. Check first that their live positions really are in the Bus Open Data Service (one site says so; the official pages only list coach timetables).
  - **Motorway signs.** The live text on England's motorway and main A road signs ("Queue ahead", "J8 25 mins"), from National Highways, about every 3 minutes, free with an account. If the minutes are in it, they give a real speed for that stretch. Check that first.
  - **Lowered motorway speed limits.** Smart motorways drop to 50 or 40 when traffic builds up, so a lowered limit with no roadworks suggests a queue. Same National Highways account, every 5 minutes, but can run about 20 minutes behind. Most useful when it agrees with the coaches or the signs.
  - **Official road feeds.** National Highways (England: closures, temporary speed limits and motorway signs, no live speeds found), the Netherlands (NDW, real speeds), France and others; Spain's incidents are already in the app. The report server has a place for these (`SOURCES` and `FEEDS`). Check each feed's licence first.
  - **"Usual traffic" on motorways and main A roads (England).** National Highways' WebTRIS service publishes average speeds from its road sensors, every 15 minutes going back years, with no key. Turn it into a small file of how fast each stretch usually is by day and hour, built now and then like the search files, so it works offline too. It shows typical traffic, not today's. Try the M27 first. Check the licence (listed only as "open").
  - **Roadworks (England).** The government's Street Manager service says when roadworks and street works start and stop (free, Open Government Licence, needs registering). It sends updates to a server, so the report server would receive them and the app would show them and warn on the route.
  - **Next step:** a one-day test, separate from the app (Actions > Traffic test: quick check first, then a full normal weekday; then Actions > Traffic map draws it with a time slider): collect buses and coaches around Southampton, the M27 and M3, plus the motorway signs and lowered limits, to see what is really there and how often it updates. The two free accounts' keys (Bus Open Data and National Highways) are in GitHub secrets.
  - Later idea: **official diversions.** National Highways' Diversion Routes data lists the agreed diversions for closed motorways and main A roads. Together with its closures, the app could show the official diversion. Same free account; check the licence and what is in it first.
  - Later idea: **official speed limits on motorways and main A roads.** National Highways' Road Limits & Features data could check or correct the limits the app already has. Same free account; check the licence and what is in it first.
  - Later, maybe: anonymous speeds from Horizon drivers who agree to it (needs privacy policy and Play form changes), and an "Open in Waze" button. Also check TomTom's terms on the key server sharing one saved incident answer between several users.

- **Speed bumps and average speed checks with no route.** Today both are only warned about on a route, as they are found along it. Without one, the app would look
  them up around you and match them to the road you're on, as it does for speed cameras. For average speed checks that means knowing which way you'll go, so the
  end of the check may only be known once you reach it. Do it after the Christmas release, and keep the lookups light for slow head units.
- **3D buildings still missing in some countries.** Measured on 25 December 2026 in 3,236 random villages and towns: buildings stand along 71% of the streets (40% from OpenStreetMap alone; it never reaches 100%, and scattered villages, as in Lithuania, score low with nothing missing). Emptiest: Oman, Morocco, North and South Korea, Papua New Guinea, Saudi Arabia, Mongolia, the Emirates, parts of Iraq, Iran and Central Asia. Microsoft's own newest files have nothing more there. GlobalBuildingAtlas does, but is non-commercial, so not for Plus. South Korea has a national set (data.go.kr 15029175): check its licence and whether it can be downloaded without a Korean login. A country with an open map of its own is added under COUNTRIES in .github/scripts/buildings/buildings.py.
- **Reporting a map error** (asked for in #716). A link that opens OpenStreetMap at the right place, and says plainly that routes made with a TomTom key come from TomTom's map, which has its own feedback page.
- **More natural voices** (asked for on Reddit, 28 December 2026). The app speaks with the phone's own text-to-speech voice, which sounds robotic
  on some phones. First step: a voice picker in Settings that plays each voice already on the phone, best quality first; free, and no work for a
  slow head unit. Voices of our own would be a bigger job: a download per language, licences that fit the app, and heavy to run on a slow head unit.
- **Arrows on one-way streets** (asked for in #716). Mockup first; must not cost a slow head unit anything when zoomed out.
- **Hills in 3D** (asked for in #725). The ground itself rising and falling on the tilted map, not just shaded. Free height tiles exist (the ones the electric
  car battery estimate uses). A big job: roads, the route line, the arrow, buildings and trees would all have to sit on the slopes, and it could slow a head unit.
  If built, off by default. Hill shading is already in Settings.
  Asked for again on Reddit after the Christmas release. Checked on 26 December 2026: MapLibre is building real 3D terrain itself (maplibre-native #4190, still a
  draft, no release date; not in 13.8.1). It lifts the ground, roads, route line, labels and the map's own buildings. Still to do by us once it's released: stand
  our own buildings, landmarks, trees, lamps, shadows and the arrow on the slopes, then measure it on the head unit. Known gaps there: a Vulkan memory crash when
  zooming at full tilt (we use OpenGL), and no speed figures for slow devices. Wait for the release rather than draw the hills ourselves.

- **What Horizon Plus gives.** **The plan, and which weather and satellite services a paid app may use, are in [PLUS_PLAN.md](PLUS_PLAN.md).** The split between free and Plus was agreed on 24 December 2026: no TomTom in the Play version; the GitHub version keeps its box for your own API key.
- **Before the next Google Play release (the owner does these).** The Play version now uses the MapLibre map instead of Mapbox:
  - Update the privacy policy: the app now fetches map data from OpenFreeMap and satellite photos from EOX, and no longer contacts Mapbox.
    Wording ready in PRIVACY.md: OpenFreeMap (map tiles, fonts and symbols; gets the area of the map you look at and your IP address), EOX (free satellite photos when no TomTom key is set; gets the area of satellite photo and your IP address), TomTom (routes, traffic, search and satellite photos). Key server: done. The MapLibre app no longer gets a Mapbox token, and the free version no longer contacts the key server; the policy wording in PRIVACY.md is updated to match. Later, once nearly everyone has the MapLibre version, remove the Mapbox secrets from the key server (see "Retiring Mapbox" in server/README.md).
  - Update Play Console's Data safety form to match (add OpenFreeMap and EOX, remove Mapbox).
  - Check the store listing and screenshots for any mention of Mapbox.

### Plan: search and routes with no key and no download

**The steps, in order, are in [SEARCH_ROUTES_PLAN.md](SEARCH_ROUTES_PLAN.md).** In short: search from small files of our own that the app
fetches as needed, and routes from a small server of our own running the same engine as offline routes. The earlier idea of fetching
"route pieces" to the phone was measured at 60 to 150 MB a trip, so it was dropped.

**Later:** a smaller "routes and search only" area download, without the map, a fraction of the full area's size.

## Can't be fixed in the app

- **The app not showing up in Android Auto on some phones**, especially GrapheneOS and LineageOS, or without installing through AAEnabler. Android Auto only lists unofficial apps under certain conditions; the app shows a note about AAEnabler.
- **Some speed limits are wrong.** They come from the map data (OpenStreetMap). Wrong limits can be corrected on openstreetmap.org.
- **Live police alerts from other drivers.** Reports are now shared between Horizon drivers, but they're only as good as the number of people reporting nearby, so expect gaps until more drivers use it.

## Done (from these requests)

- Custom default zoom, with reset.
- Traffic overview when stopped (with a setting).
- Remember where you parked (phone, after Android Auto).
- Send a destination from your phone to the head unit.
- Search tip to add a Mapbox key when the free servers are busy.
- Trees missing on Android Auto (GitHub #19): the car map is now drawn at close to the phone's zoom.
- Wrong road name under the arrow (GitHub #20).
- AAEnabler not finding the update file (GitHub #19): updates are now saved to Downloads for AAEnabler installs.
- The in-app update download stalling at full size.
- Turn-by-turn voice silent for one user.
- Updating no longer takes the app out of Android Auto for AAEnabler installs: the new version is saved to Downloads to install with AAEnabler.
- Missing 3D buildings: the "keep the road ahead clear" area no longer cuts through buildings. There's no straight line ahead without a route, and the strip along a route is narrower.
- The old "Search & keys" name on the offline maps page.
- Crash on start on a Teyes CC3 2K (Android 10).
- Black screen on Android Auto.
- Satellite view not working.
- Android Auto support, and the Android Auto layout fixes: the trip card no longer covers the arrow, the speed sign sits in the corner, the card is sized for wide screens, and the map page matches the app.
- 2D / 3D on Android Auto, and the map remembers 2D or 3D between drives (GitHub #17).
- Car types for the arrow (saloon, hatchback, estate, SUV, pickup, van, sports), including the real 3D model.
- Your own picture as the locator.
- Bigger / smaller speedometer and speed limit sign.
- Road name size.
- Voice without road names.
- "Exit" rather than "junction" outside the UK.
- Stop signs on the map with a chime.
- km/h and kilometres.
- Colour for the other route lines.
- Light traffic shown in green (optional, main roads only).
- E85 / bioethanol.
- Live fuel prices in France, Austria and Germany.
- Avoid tolls only in chosen countries.
- Electric car planning: battery, charge level at arrival, and charging stops along the route.
- Easier stops: one-tap fuel, coffee and so on along the route.
- Change Home and Work, and rename favourites.
- Report police, crashes and hazards without a route.
- Quick report access on the phone map: open Police, Crash, Hazard, Broken down and Mobile camera without first opening Map options (GitHub #275).
- The Saved & recent list can be folded away or swiped off.
- Offline maps for many more countries, and several areas at once.
- Mapbox key working on a second device (stray spaces in pasted keys are removed).
- The fuel and parking search errors (HTTP 429 / 502) fixed.
- Adding a stop no longer hangs.
- A donate link.
- The whole head unit restarting on a built-in Android 9 unit (Snapdragon 8155).
- Crashes on a Teyes CC3 (Android 10), and freezes on a Pixel 10 Pro XL.
- Black screens on Android Auto and in the app.
- In-app update failing with "No such file or directory" (GitHub #29).
- Android Auto only working when parked.
- Lane guidance: the lane sign over the road, tested on the M27.
- Android Auto: the arrow under the cards (GitHub #28), the map shaking when stopped, the speed sign jumping, and a Report button.
- Zoom remembered between drives (GitHub #24), on the phone and Android Auto separately.
- Your arrow on your side of divided roads.
- Lorry (HGV) routes with the lorry's height, width, length, weight and hazardous goods, and warnings for low bridges and weight limits ahead (luk34dd0, r/coolgithubprojects).
- The next turn in the notification, for car launchers and watches that read navigation notifications (Nubber99, Agama launcher). Agama's own list of supported apps is up to its developer.
- Mapbox 401 errors: Mapbox is asked what's wrong with the token, and the map isn't switched off when it's fine.
- Routes from TomTom and Mapbox compared, quicker one first.
- Clock times follow the device's 12 / 24-hour setting.
- Routes stopping at a border with no signal.
- "No signal" when the head unit's date and time are wrong.
- Town names for every country in a shared offline pack (Singapore and Brunei with Malaysia).
- Offline routes failing with "Exceeded maximum circumference for exclude_polygons".
- README: Android Auto install guide (KingInstaller), keys, privacy and troubleshooting.
- Smaller offline packs: Singapore and Brunei on their own, regions inside big countries, and "Near you" in Choose an area (GitHub #31). Region packs still need building with the Build country packs workflow.
- Flock and other number-plate (ALPR) cameras on the map.
- Clock setting (12 / 24-hour), North Up remembered (GitHub #27), zoom out further (GitHub #33).
- Android Auto cards white on a dark map at dusk; arrow lag after stopping and battery / heat (GitHub #34).
- Map on the driver's display (Android Auto instrument cluster, on cars that offer it). Untested on a real car yet.
- Clock row in Android Auto's settings; Search tile on the Android Auto Report screen.
- Speed position: bottom, middle or top (Nubber99).
- Electric cars: petrol Fuel button hidden unless wanted; trip card fits in portrait; metric units in settings (vastila).

## Swapping road reports with Pusula Maps

Built on the server (`server/partners.js`) and in the app. Receiving Pusula Maps' reports is on (31 December 2026); sending ours is off.

- Their speed cameras can be fixed or mobile (one kind for both), so the app calls them "Speed camera" and leaves out one it already knows.
- Waiting for: a first real report to arrive, and their yes to not passing our reports on.
- Before sending is switched on: privacy policy and Play Data safety updated, the app version that asks drivers published, and a
  written yes from Pusula Maps' developer to the ground rules (own drivers only, nothing about who, deleted when they run out).
- On the day: add the "What's new" line about it.
- Agreed on both sides (28 December 2026): share the reports, and a tap on one says which app it came from. Horizon's part of that is done.

### Ground rules both developers agree in writing

- Only reports made by our own drivers are sent, never ones received from the other.
- Nothing that identifies a driver is sent, and neither of us tries to work it out.
- Reports are deleted when they run out, and are not passed on or sold.
- Each app follows the law on police and camera warnings in the countries it is used in.
- Each app has a privacy policy that says this.
- Either of us can stop at any time.

### Draft wording, for the day sending is switched on (not published)

#### Privacy policy

Add this after the "Reports from other drivers" paragraph:

> - **Sharing reports with Pusula Maps:** Horizon swaps road reports with Pusula Maps, another navigation app run by a different developer. This only happens to your reports if you say yes to it: it is a separate choice from sharing with Horizon drivers, and it is off until you do. For each report you agreed to share, Pusula Maps' server gets the type of report, its position, which way you were going if that is known, when it was made, when it runs out, how many drivers said it is still there or gone, and a number for that one report. It does not get your random ID, your name, your email, your internet address, your route or your speed. Pusula Maps shows these reports to its own drivers and must delete them when they run out. You can turn this off at any time in Settings > Alerts > Reports from other drivers; reports you make after that are not sent. Reports from Pusula Maps' drivers may also show on your map. The app never contacts Pusula Maps itself: the two servers talk to each other. [Link to Pusula Maps' own privacy policy.]

In "The short version", after "it keeps those reports until they run out", add:

> , and it passes them to Pusula Maps only if you say yes to that as well.

Change "Last updated" to the day you publish it.

#### Google Play Data safety form

- Location > Precise location: "Collected" as now. Change "Shared" to **Yes**. Purpose: App functionality. Users can choose: Yes (optional).
- App activity > Other user-generated content (the report type), if it is listed there now: same change, "Shared" to **Yes**, App functionality, optional.
- Nothing else changes: no name, email, device ID or usage data is passed on.

Google does have an exception where data a user clearly agreed to pass on need not be called "shared". Saying Yes is the safer answer, and it matches the policy above.

## To pick up later (noted 28 December 2026)

- **#764:** post there when Play open testing is ready to join, as promised. The issue is closed, so it is easy to forget.
- **When open testing starts:** reword the GitHub app's Play invite (`ui/PlayInvite.kt`) and its translations; put the new store
  pictures up once that version is on Play; check TomTom's terms allow the API key box in the Play version.
- **Reddit:** check the latest comments have had a reply (avoiding motorways, US wording, voice commands).
- **Waiting on others:** #751 (Android Auto), #752 (battery use), and the rest of a freeze report sent on Reddit.
- **Small jobs:** Ireland's welcome message names each county, and could name just the country; decide whether to delete the old
  `shots` folder on storage (look inside first).
- **Parked:** the Met Office rain forecast test for the UK.
