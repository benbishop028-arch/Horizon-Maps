# Horizon Maps privacy policy

Last updated: 31 December 2026

Horizon Maps is a navigation app for phones, car head units and Android Auto. This policy explains what information the app uses, where it goes, and the choices you have. It also applies to Horizon Nav, the same app published on GitHub.

## The short version

- There is no account and no sign-in.
- There are no adverts, and no advertising or tracking libraries.
- The developer runs one small server and a store of map files (see below). The server does not store your location, searches or trips, unless you choose to share a trip: then it keeps your latest position until the trip ends. If you choose to share road reports, it keeps those reports until they run out, and passes them to Pusula Maps only if you say yes to that as well.
- Your saved places, recent places, trip log, GPX tracks and settings are stored only on your device.
- To show maps and work out routes, the app sends your location and searches to the map and data services listed below.

## Information stored on your device

The app stores your home, work and saved places, recent searches and destinations, your trip log, imported GPX tracks and your settings. If your car shares its speed or fuel level over Android Auto, the app shows them but doesn't send them anywhere. These stay on your device. Uninstalling the app, or clearing its storage, deletes them.

## Information sent to services the app uses

To work, the app sends requests to these services. A request contains only what is needed to answer it, such as a position, an area of the map, a route's start and end, or the words you searched for. Like any internet request, each service also sees your device's IP address.

- **OpenFreeMap:** map tiles, fonts and symbols. It receives the area of the map you're looking at, plus your IP address, as any website does. [OpenFreeMap](https://openfreemap.org)
- **EOX:** free satellite photos, used when no API key is set. It receives the area of satellite photo you're looking at, plus your IP address. [EOX](https://s2maps.eu)
- **TomTom (GitHub edition only):** routes, traffic, search and satellite photos, only with your own TomTom API key. It receives your position, where you are going, what you search for, your IP address and which key is used. [TomTom privacy notice](https://www.tomtom.com/privacy/)
- **HERE (Google Play edition with Plus, on phones and Android Auto):** live traffic. While the map is on the screen with Live traffic on, the app asks for map squares about 3 km and 25 km across round you, or along the next part of your route, and about 100 km across for the rest of it. When you choose between routes, or it looks for a way round a queue, it asks for the squares along those routes too. When you move the map somewhere else and leave it still, it asks for the squares on the screen. The requests go through the developer's server (below), so HERE sees which squares are asked for but not your IP address, your exact position or who you are. The traffic is held in memory only and is not saved on your device. If you search for a house number that the free maps don't have, by pressing search or when you stop typing for a moment, HERE also receives the words you searched for and your position rounded to about 1 km, through the same server and without your IP address or who you are. What HERE finds is not saved on your device. If you save such an address, or it is in your recent places, the app keeps the address you typed with the position its own maps have for that road or postcode, and asks HERE for the house again when you set off to it. [HERE privacy notice](https://www.here.com/en-gb/privacy)
- **The Horizon Maps key server (Google Play edition only):** a small server run by the developer, hosted on Cloudflare. For Plus, it is only used if you subscribe (the weather and shared road reports are covered separately below). About once an hour while the app is open, the app sends it a random ID made when you installed the app, the app's version and your Google Play purchase token, and the server asks Google Play whether your subscription is active. The traffic requests above pass through the same server, which adds the developer's HERE key so no key is in the app. It does not log or store which squares you ask for or which addresses you search for, and it does not pass your device's IP address on. Like any web server, it has to receive your IP address to answer you, but it does not keep it. The purchase token is used for the check and is not saved. To keep to a daily limit, it keeps a count of how many squares and addresses each subscription has asked for that day, under a scrambled code made from the purchase token that can't be turned back into it.
- **DGT (Spain):** when you are in Spain, the app downloads the DGT's public file of live traffic incidents (nap.dgt.es). It is the same file for everyone: no position or other information about you is sent.
- **OpenStreetMap services (Nominatim, Photon, Overpass):** place search, addresses, speed limits and road details near you, and which country you are in (asked with a rounded position). These are free public servers run by different volunteers and organisations. They receive the words you search for and the area round you or your route.
- **OpenStreetMap walking and cycling routes (routing.openstreetmap.de):** used when there is no TomTom key and no downloaded area, or if TomTom fails. It receives where the walk or ride starts and ends.
- **Weather:** in the GitHub edition, Open-Meteo receives your position to give the weather there. In the Google Play edition the app asks the developer's server instead, which gets the weather from MET Norway: your position is rounded first, MET Norway never sees your IP address, and nothing about who asked is saved. With Live weather switched on, an electric car also asks for the temperature where you are.
- **RainViewer:** the rain radar. It receives the area of the map you're looking at, plus your IP address.
- **Met Office:** UK weather, only if you add your own free Met Office key. It receives your position to about 10 metres, and your key.
- **Terrain Tiles (Amazon Web Services open data):** ground heights for the hill shading (only with Hill shading switched on), the heights along an electric car's route, to work out how hills change the battery use, and the height of the ground where you are for Altitude (only with Altitude switched on, and only when your device's GPS doesn't give it). For the hill shading it receives the area of the map you're looking at; for the battery estimate and Altitude, the free elevation map pictures (tiles) for the areas your route crosses or you are in, a few kilometres wide each, so Amazon can see roughly where you are or are heading. All of them also receive your IP address. No account, key or other personal details are sent. The route's pictures are kept on the device (up to 150 MB), so a route seen once gets its hills offline too; with no connection only pictures already kept are used.
- **Postcodes.io:** looking up UK postcodes you search for.
- **Fuel price services** (the UK government's Fuel Finder, similar official services in other countries, and Tankerkönig in Germany): fuel prices near you or along your route, only when you use fuel features. Some are sent your position; others give the same list to everyone.
- **Google (shop logos):** to show the logo of a chain such as a supermarket or fuel brand, the app asks Google's icon service for that brand's website icon. Google sees the brand and your IP address, not your position. Logos are then kept on your device.
- **Shared map links:** if you open or share a short Google Maps link with the app, it follows the link to find the place, as a browser would.
- **GeoNames:** town names for offline use, downloaded only when you choose offline maps.
- **Lane data (Cloudflare R2):** to draw road lanes, the app downloads small pieces of road data, each covering an area about 11 km across, from the same storage of the developer's. Your IP address and which pieces are downloaded can be seen, so roughly which area the map is showing, but not where in it you are. Nothing else about you is sent.
- **3D landmarks (Cloudflare R2):** the app downloads 3D models of well-known buildings near the part of the map you are looking at, from the same storage (or, if it can't be reached, from a second copy on GitHub Pages). Your IP address and which models are downloaded can be seen, so roughly which area the map is showing, but not where you are, your route or who you are. Nothing is downloaded while 3D landmarks are switched off.
- **Offline search files (Cloudflare R2):** when you download an offline area, the app also downloads that area's search files from the developer's storage, hosted on Cloudflare R2. It is the same file for everyone: only which area is downloaded and your IP address are seen. Searching these files happens on your device, so nothing you type is sent. With no API key, the app also downloads small search files for the area round you and for towns you search for. Your IP address and which files are downloaded can be seen, so roughly which area you are in or searching, but not what you typed.
- **Closures and roadworks (Cloudflare R2):** in England, the Netherlands, France, Finland, Luxembourg, New Zealand, Western Australia, British Columbia, Quebec, Toronto and 21 US states, the app downloads official road closures, roadworks and queues from the developer's storage every few minutes, in squares of about 28 km, for the area round you and along your route. Your IP address and which squares are downloaded can be seen, so roughly which area you are in or driving through, but not your route or where you are going. The information comes from public road authorities, not from anyone using the app.
- **Extra 3D buildings (Cloudflare R2):** to draw buildings that OpenStreetMap doesn't have, the app downloads files that each cover a square up to about 50 km across, from the same storage. Your IP address and which files are downloaded can be seen, so roughly which area the map is showing. An offline area's download brings all of its own.
- **Low emission and congestion zones (Cloudflare R2):** one file for the whole world, the same for everyone.
- **Speed cameras (Cloudflare R2):** one file for the whole world, the same for everyone.
- **State and country boundaries (Cloudflare R2):** for the welcome message when you cross a border, the app downloads files that each cover a square of up to about 150 km across. They are the same for everyone: only your IP address and which squares are downloaded can be seen. Switched off in Settings, nothing is downloaded.
- **Road files (Cloudflare R2; Google Play edition with Plus):** with no downloaded area, the app downloads small road files from the same storage for the area round you and for the trips you plan. Your route is worked out on your device. Your IP address and which files are downloaded can be seen, so roughly which areas a trip starts in, passes through and ends in, but not the addresses or the route.
- **Live chargers (Cloudflare R2; Google Play edition with Plus):** how many chargers are free, from the charging networks' open data. In Great Britain it is one file for everyone; elsewhere it comes in squares of about 28 km, so which squares you look at can be seen, with your IP address.
- **GitHub:** the offline maps you choose are downloaded from GitHub, as are the list of what's new and, for routes in Italy, the motorway toll rates. Speed limits for the roads around you come from the same files, in squares about 1.5 km across, so which squares are downloaded, and so roughly where you are, can be seen with your IP address. The GitHub edition also checks there for updates. They are the same files for everyone: only your IP address and which files (or parts of them) are downloaded can be seen. The UK packs include postcodes from Ordnance Survey's Code-Point Open (Contains Ordnance Survey data © Crown copyright and database right 2026. Contains Royal Mail data © Royal Mail copyright and database right 2026. Contains National Statistics data © Crown copyright and database right 2026), and the US packs include ZIP codes from the U.S. Census Bureau, so postcodes can be found with no signal, on the device.

## Optional features

- **Voice search:** when you tap the microphone, your speech is turned into text by your device's speech recognition service (usually Google's), which may send it to its own servers. On the phone the app receives only the text. On Android Auto the app listens through the car's microphone and passes the sound straight to that service. The app never keeps the sound or sends it anywhere else.
- **Send to car:** if you pair your phone with a head unit, places you send travel through ntfy.sh, a free message relay. They are scrambled with your pairing code, so only your paired devices can read them. The relay keeps a message for up to 12 hours.
- **Now playing:** if you give the app notification access, it reads the song title and artist from your music app's notification to show them on the map. This stays on your device.
- **Contacts:** in the GitHub edition, if you switch on Find contacts in search and allow it, the app reads the names and addresses in your contacts so you can search for people. In the Google Play edition the app can't read your contacts: you pick one contact in your device's own list, and the app sees only that one's name and address. In both, contact names are not sent anywhere by this feature. The address of a contact you search for or pick is sent to the search service in use (the OpenStreetMap services, or TomTom in the GitHub edition with your own key) to find it on the map. What you type in the search box is searched for online as usual.
- **Calendar:** if you switch on Show my next appointment and allow it, the app reads the appointments of the next three hours on your device. The address of the next one is sent to the search service, and its position to the route service, to work out when to leave. Its title, time, guests and notes are not sent anywhere. Where the addresses are is kept on your device, and deleted when both of these are switched off.
- **Sharing your ETA:** when you choose to share, the app hands a message to the app you pick. Nothing is sent unless you do this.
- **Sharing a trip live (Google Play edition with Plus):** if you tap Share trip and send the link, anyone who has the link can see where you are on a map, the route ahead, the name of the town you're going to and when you'll arrive. While it's on, the app sends these to the developer's server, hosted on Cloudflare, every 10 to 30 seconds. Each position replaces the one before, so where you've been is never kept. Your exact destination is never sent, nor your position within about a kilometre of it. To find the town's name, the app asks OpenStreetMap about the area round your destination. Sharing stops when you arrive, end the trip or tap Stop, after an hour without contact, or after 8 hours. Your position is then deleted, and the rest is deleted within about an hour and a quarter. The app's random ID is kept as a scrambled code to limit how many trips can be shared, and deleted within two days. The web page gets its map from OpenFreeMap and its map software from jsDelivr, which see the internet address of the person looking.
- **Reports from other drivers:** if you choose to share your reports, a report you make (its type, such as police or hazard, its position, and which way you were going) is sent to the developer's report server, hosted on Cloudflare, and shown on other Horizon drivers' maps. With it goes a random ID made on your device, not linked to you, your purchase or any account; Settings can make a new one at any time. No name, email, route, speed or trip is sent. To show other drivers' reports, the app asks the server for the area of the map you're looking at and the road ahead, on a coarse grid (about 10 km squares), and the answer for each square is shared with others for 90 seconds. Tapping Still there or Gone sends that answer with the same random ID. On the server, the random ID is kept only as a scrambled code that changes every day, used to stop floods of reports and duplicate votes; it can't be turned back into your ID. Reports are deleted when they run out: usually within hours, and at most 14 days after they were made (roadworks). Votes are deleted with their report, or after 15 days at the latest. You can turn showing and sharing off in Settings > Alerts > Reports from other drivers.
- **Sharing reports with Pusula Maps:** Horizon swaps road reports with Pusula Maps, another navigation app run by a different developer. This only happens to your reports if you say yes to it: it is a separate choice from sharing with Horizon drivers, and it is off until you do. For each report you agreed to share, Pusula Maps' server gets the type of report, its position, which way you were going if that is known, when it was made, when it runs out, how many drivers said it is still there or gone, and a number for that one report. It does not get your random ID, your name, your email, your internet address, your route or your speed. Pusula Maps shows these reports to its own drivers and has agreed to delete them when they run out and not to pass them on. You can turn this off at any time in Settings > Alerts > Reports from other drivers; reports you make after that are not sent. Reports from Pusula Maps' drivers also show on your map. The app never contacts Pusula Maps itself: the two servers talk to each other. [Pusula Maps privacy policy](https://pusulamaps.com/privacy)
- **Reporting a problem:** the app can open a pre-filled GitHub issue in your browser. Nothing is sent unless you submit it yourself.

## Location

The app uses your precise location to show where you are, give directions and find places near you. While you navigate, it keeps using your location with a visible notification, so directions continue when the screen is off or another app is in front. It does not collect location when you are not using it or navigating.

If you don't allow location, you can still look at the map and search, but directions won't follow you.

## Purchases

If you subscribe, Google Play handles the payment. The developer does not receive your card details. The app checks with Google Play whether your subscription is active, and the key server checks the same thing using your purchase token.

## How long information is kept

- **On your device:** until you delete it, clear the app's storage or uninstall the app.
- **On the developer's server:** only shared road reports and votes, and trips while you share them, for the times given above. Other positions, searches, trips and purchase tokens are not kept.
- **By the other services:** each one decides for itself how long it keeps its records. See its own privacy policy.

## Your choices and rights

- You can turn off shared reports, live weather, traffic and 3D landmarks in Settings, or use Offline mode so the app sends nothing.
- You can take away location, microphone or notification access in your device's settings at any time.
- The developer holds no name, email or account for you, so usually can't tell which reports were yours. You can still ask what is held, or ask for a report to be deleted, using the contact details below: say where and when it was made.
- If you are in the UK or the EU, you also have the right to complain to your data protection authority (in the UK, the Information Commissioner's Office, ico.org.uk).

## Security and where information goes

Everything the app sends is encrypted on the way (HTTPS). Some of the services above, including Cloudflare, Google, GitHub and Amazon, may handle requests outside your country. Your information is never sold, and never used for adverts.

## Children

The app is not directed at children under 13.

## Changes to this policy

If this policy changes, the new version will be published at this same address with a new date.

## Contact

Email the developer at the address shown on the app's Google Play page, or open an issue at [github.com/benbishop028-arch/Horizon-Maps](https://github.com/benbishop028-arch/Horizon-Maps/issues).
