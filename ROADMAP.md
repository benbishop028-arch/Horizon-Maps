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

## After the move to MapLibre (come back to these)

- **Routes and search without a TomTom key.** Online routes need the user's own free TomTom key (or Plus). Without one, people get offline routes in downloaded areas, and search through Photon, Nominatim and postcodes.io. Search is fine as it is: Photon is the best free choice, and running our own search server would cost about €40 a month or more. For routes, see the plan just below this list.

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

- **What Horizon Plus gives.** For now, Plus on Google Play mostly gives the TomTom features (routes, traffic, satellite and so on) through the app's key server, so subscribers don't need their own key. Revisit whether that's the right offer.
  Still to do for Plus: let people use their own TomTom key alongside Plus; reword the Plus screen, which still lists "3D map" as a Plus feature although everyone has it now (mockup first); and check TomTom's terms before sending traffic map tiles or sharp satellite photos through the key server.
- **Before the next Google Play release (the owner does these).** The Play version now uses the MapLibre map instead of Mapbox:
  - Update the privacy policy: the app now fetches map data from OpenFreeMap and satellite photos from EOX, and no longer contacts Mapbox.
    Wording ready in PRIVACY.md: OpenFreeMap (map tiles, fonts and symbols; gets the area of the map you look at and your IP address), EOX (free satellite photos when no TomTom key is set; gets the area of satellite photo and your IP address), TomTom (routes, traffic, search and satellite photos). Key server: done. The MapLibre app no longer gets a Mapbox token, and the free version no longer contacts the key server; the policy wording in PRIVACY.md is updated to match. Later, once nearly everyone has the MapLibre version, remove the Mapbox secrets from the key server (see "Retiring Mapbox" in server/README.md).
  - Update Play Console's Data safety form to match (add OpenFreeMap and EOX, remove Mapbox).
  - Check the store listing and screenshots for any mention of Mapbox.

### Plan: routes with no key and no download

**The idea in plain words.** The app's own route engine (the one used for offline routes) works out the route on the phone. Instead of needing a whole country downloaded first, it downloads only the small "route pieces" along the trip, a few MB, from cheap online storage. There's no sign-up, no daily limit and no server doing the work, and busy days cost nothing extra.

**Checked so far.** The route engine in the app (valhalla-mobile 0.6.4) can't download pieces by itself: it was built without internet support. So the app has to fetch the pieces first, then hand the folder to the engine. The pack builder already makes these pieces (Valhalla routing tiles) for every country.

**Steps**
1. **Pack builder** (`build-country-packs.yml`): as well as `tiles.tar`, keep the loose route pieces and upload them to Cloudflare R2, into a new folder per build (for example `routes/2027-01/2/000/123/456.gph`) plus a small `version.json`. Pieces from different builds must never be mixed.
2. **Borders.** Pieces are built per country today, so a trip across a border would break. Build bigger joined-up areas instead (Europe, North America and so on). Europe may be too big for GitHub's free build machines (disk, memory, 6-hour limit), so test that first. If it doesn't fit, build pieces in big overlapping regions, or use a paid build machine for this one job.
3. **App: choosing pieces.** The engine uses three sizes of piece: big for motorways, medium, and small for local streets. For a trip, fetch the small pieces only around the start and the end (about 25 km), and the bigger pieces along a band around the straight line between them. If no route is found, widen the band and try once more.
4. **App: download and keep.** Fetch in the background (never on the main thread), a few at a time, with a progress line on the route card. Keep the pieces on the device for next time, up to a size cap (say 300 MB, oldest removed first). Clear them when a new build is published.
5. **App: when to use it.** Only when there's no TomTom key, no Plus and no downloaded area covering the trip. For very long trips (say over 800 km), suggest downloading the area instead.
6. **Fallback.** If the pieces can't be downloaded, say so in plain words and offer the offline download.

**What the owner needs to do**
- Create an R2 storage bucket in Cloudflare with a public web address. It's the same account as the key server.
- Add an R2 upload key to GitHub Secrets for the pack builder. Claude will give exact steps and never sees the key.
- Add the new storage to the privacy policy: it sees the IP address and roughly which area a trip is in.

**Cost (rough):** about $1–2 a month for Europe and North America (R2 storage is $0.015 per GB a month after 10 GB free, and downloads are free). Reads are free for the first 10 million a month.

**Slow head units:** downloads and the cap keep memory use small, but long trips mean more pieces. Test on the owner's head unit, with and without signal, before release.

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
