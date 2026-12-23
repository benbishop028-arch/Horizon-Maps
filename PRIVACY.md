# Horizon Maps privacy policy

Last updated: 7 December 2026

Horizon Maps is a navigation app for phones, car head units and Android Auto. This policy explains what information the app uses, where it goes, and the choices you have. It also applies to Horizon Nav, the same app published on GitHub.

## The short version

- There is no account and no sign-in.
- There are no adverts, and no advertising or tracking libraries.
- The developer runs one small server (see below). It does not store your location, searches or trips. If you choose to share road reports, it keeps those reports until they run out.
- Your saved places, recent places, trip log, GPX tracks and settings are stored only on your device.
- To show maps and work out routes, the app sends your location and searches to the map and data services listed below.

## Information stored on your device

The app stores your home, work and saved places, recent searches and destinations, your trip log, imported GPX tracks and your settings. These stay on your device. Uninstalling the app, or clearing its storage, deletes them.

## Information sent to services the app uses

To work, the app sends requests to these services. A request contains only what is needed to answer it, such as a position, an area of the map, a route's start and end, or the words you searched for. Like any internet request, each service also sees your device's IP address.

- **OpenFreeMap:** map tiles, fonts and symbols. It receives the area of the map you're looking at, plus your IP address, as any website does. [OpenFreeMap](https://openfreemap.org)
- **EOX:** free satellite photos, used when no TomTom key is set. It receives the area of satellite photo you're looking at, plus your IP address. [EOX](https://s2maps.eu)
- **TomTom:** routes, traffic, search and satellite photos. [TomTom privacy notice](https://www.tomtom.com/privacy/)
- **The Horizon Maps key server (Google Play edition only):** a small server run by the developer, hosted on Cloudflare. It is only used if you have Plus (shared road reports are covered separately below). About once an hour while the app is open, the app sends it a random ID made when you installed the app, the app's version and your Google Play purchase token, and the server asks Google Play whether your subscription is active. Plus then passes your TomTom requests through the same server, which adds the developer's own TomTom key so no key is in the app. It does not log or store your position, searches or trips, and it does not pass your device's IP address on to TomTom. Like any web server, it has to receive your IP address to answer you, but it does not keep it. The random ID and the purchase token are used for those checks and are not saved. To save TomTom traffic, the incidents round you are asked for as a slightly larger box on a coarse grid (about 10 km squares), and the answer for that square is kept for 90 seconds and shared with other Plus users in the same square. The kept answer holds only the incidents, nothing about who asked.
- **DGT (Spain):** when you are in Spain, the app downloads the DGT's public file of live traffic incidents (nap.dgt.es). It is the same file for everyone: no position or other information about you is sent.
- **OpenStreetMap services (Nominatim, Photon, Overpass):** place search, addresses, speed limits and road details near you, and which country you are in (asked with a rounded position).
- **Open-Meteo and RainViewer:** the weather and rain radar for your area. With Live weather switched on, an electric car also asks Open-Meteo for the temperature where you are, and for the heights of about 100 points spread along your route (to work out how hills and cold change the battery use). Those points are the route's shape, so Open-Meteo can see where you are heading. Nothing else about you is sent.
- **Terrain Tiles (Amazon Web Services open data):** ground heights for the hill shading, only with Hill shading switched on. It receives the area of the map you're looking at, plus your IP address.
- **Postcodes.io:** looking up UK postcodes you search for.
- **Fuel price services** (the UK government's Fuel Finder and similar official services in other countries): fuel prices near you or along your route, only when you use fuel features.
- **GeoNames:** town names for offline use, downloaded only when you choose offline maps.
- **Lane data (Cloudflare R2):** to draw road lanes, the app downloads small pieces of road data, each covering an area about 11 km across, from the same storage of the developer's. Your IP address and which pieces are downloaded can be seen, so roughly which area the map is showing, but not where in it you are. Nothing else about you is sent.
- **Horizon's own live traffic (Cloudflare R2, a test, only with "Traffic from" set to Horizon):** the app downloads one small traffic file about once a minute, from the same storage, while you are near the test area. It is the same file for everyone: only your IP address, and that you are in or near that area, can be seen. The traffic comes from buses and motorway signs, not from anyone using the app.
- **3D landmarks (Cloudflare R2):** the app downloads 3D models of well-known buildings near the part of the map you are looking at, from the same storage (or, if it can't be reached, from a second copy on GitHub Pages). Your IP address and which models are downloaded can be seen, so roughly which area the map is showing, but not where you are, your route or who you are. Nothing is downloaded while 3D landmarks are switched off.
- **Offline search files (Cloudflare R2):** when you download an offline area, the app also downloads that area's search files from the developer's storage, hosted on Cloudflare R2. It is the same file for everyone: only which area is downloaded and your IP address are seen. Searching these files happens on your device, so nothing you type is sent. With no TomTom key, the app also downloads small search files (Great Britain only for now) for the area round you and for towns you search for. Your IP address and which files are downloaded can be seen, so roughly which area you are in or searching, but not what you typed.
- **Road files (Cloudflare R2):** with no TomTom key and no downloaded area, the app downloads small road files from the same storage (Great Britain only for now) for the area round you and for the trips you plan. Your route is worked out on your device. Your IP address and which files are downloaded can be seen, so roughly which areas a trip starts in, passes through and ends in, but not the addresses or the route.
- **Offline packs (GitHub):** the offline maps you choose are downloaded from GitHub. They are the same files for everyone: nothing about you is sent. The UK packs include postcodes from Ordnance Survey's Code-Point Open (Contains Ordnance Survey data © Crown copyright and database right 2026. Contains Royal Mail data © Royal Mail copyright and database right 2026. Contains National Statistics data © Crown copyright and database right 2026), and the US packs include ZIP codes from the U.S. Census Bureau, so postcodes can be found with no signal, on the device.

## Optional features

- **Voice search:** when you tap the microphone, your speech is turned into text by your device's speech recognition service (usually Google's). The app receives only the text.
- **Send to car:** if you pair your phone with a head unit, places you send travel through ntfy.sh, a free message relay. They are scrambled with your pairing code, so only your paired devices can read them.
- **Now playing:** if you give the app notification access, it reads the song title and artist from your music app's notification to show them on the map. This stays on your device.
- **Sharing your ETA:** when you choose to share, the app hands a message to the app you pick. Nothing is sent unless you do this.
- **Reports from other drivers:** if you choose to share your reports, a report you make (its type, such as police or hazard, its position, and which way you were going) is sent to the developer's report server, hosted on Cloudflare, and shown on other Horizon drivers' maps. With it goes a random ID made on your device, not linked to you, your purchase or any account; Settings can make a new one at any time. No name, email, route, speed or trip is sent. To show other drivers' reports, the app asks the server for the area of the map you're looking at and the road ahead, on a coarse grid (about 10 km squares), and the answer for each square is shared with others for 90 seconds. Tapping Still there or Gone sends that answer with the same random ID. On the server, the random ID is kept only as a scrambled code that changes every day, used to stop floods of reports and duplicate votes; it can't be turned back into your ID. Reports are deleted when they run out (from under an hour to a few days, depending on the type) and votes after 15 days. You can turn showing and sharing off in Settings > Alerts > Reports from other drivers.
- **Reporting a problem:** the app can open a pre-filled GitHub issue in your browser. Nothing is sent unless you submit it yourself.

## Location

The app uses your precise location to show where you are, give directions and find places near you. While you navigate, it keeps using your location with a visible notification, so directions continue when the screen is off or another app is in front. It does not collect location when you are not using it or navigating.

## Purchases

If you subscribe, Google Play handles the payment. The developer does not receive your card details. The app checks with Google Play whether your subscription is active, and the key server checks the same thing using your purchase token.

## Children

The app is not directed at children under 13.

## Changes to this policy

If this policy changes, the new version will be published at this same address with a new date.

## Contact

Email the developer at the address shown on the app's Google Play page, or open an issue at [github.com/benbishop028-arch/Horizon-Maps](https://github.com/benbishop028-arch/Horizon-Maps/issues).
