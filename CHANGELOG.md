# Changelog

Everything that has changed in Horizon Nav, newest first. Each version lists what's new, what's improved and what's fixed. Changes that are ready but not published yet are under Unreleased.

## Unreleased

### Fixed
- Map credit on Android Auto: it is smaller and stays at the bottom, then fades after 10 seconds instead of sitting on the map. Settings › Data and credits always has it

## 1.0.1577 — 2 Jan 2027

### New
- Routes with nothing downloaded, with Horizon Plus (Google Play version): trips work straight away, across borders too. The app fetches just the roads a trip needs and keeps them, so the same area works with no signal afterwards. On mobile data it asks before a download of more than 10 MB
- Live chargers with Horizon Plus (Google Play version): charger lists show how many are free right now, such as "3 of 6 free". It covers most public networks in the Netherlands, France and Finland, and MFG EV Power and Clenergy EV in Great Britain
- Share your trip live with Horizon Plus (Google Play version): send someone a link and they can watch where you are and when you'll arrive, in any web browser. It stops when you arrive, and only your latest position is kept
- More cars and map themes with Horizon Plus (Google Play version): 8 extra 3D cars and 6 extra themes, such as Synthwave, Blueprint and Aurora
- Four 3D models for Horizon Plus (Google Play version): drive as a Hippie Van, a Dolphin, Saint Nicholas or Santa’s Sleigh. Choose one under Model shape in Settings (thanks to mronion212, #934)

### Improved
- Fuel prices in Portugal (Google Play version): no longer shown there, as the official prices may not be allowed in an app with a paid subscription. Petrol stations are still listed
- Fuel for each vehicle: choose what it runs on when you add or edit a vehicle in Settings (thanks to desko1973, #953)
- Invitation to Horizon Maps (GitHub version): it is now for everyone, and only appears once anyone can install it
- Smoother map on a route: finding the 3D buildings that hide your route takes far less work (thanks to SonicBjork, #950)

### Fixed
- Search bar on Android Auto: with the cards on the right it could hang in the middle of the map. It now sits in the top left corner, level with Android Auto's buttons
- Report on Android Auto: it no longer goes from the buttons during a route when the demo drive is switched on
- Map credit on Android Auto: it stays at the bottom, in two lines if need be, instead of jumping to the top of the map
- Subscribing to Horizon Plus (Google Play version): if the app was opened with no signal, the page said Plus wasn't on sale until the app was restarted. It now keeps trying and shows the prices once it has a connection
- Fuel and electricity prices: outside Britain the box now asks for euros or dollars, such as 1.899, instead of cents. A price you typed before still counts the same (thanks to catman-hugo, #954)
- Close the app when the car disconnects: it now works on phones where Android Auto never says the car has gone, by watching the car's Bluetooth too, and when you drive with just the phone. It has moved from Settings › Android Auto to Settings › Turn & trip cards › Arriving, and is still off unless you turn it on (thanks to SonicBjork, #951)

## 1.0.1569 — 2 Jan 2027

### New
- Start by itself after a voice request: a place you ask for by voice can start after the countdown too, instead of waiting for a tap. Off unless you switch it on (Settings › Routes & vehicle › Starting a route) (thanks to JoCarBin, #923)
- GPX tracks: tap one of a track's named points to go straight there, or to join the track there and follow the rest (thanks to JoCarBin, #924)
- "Slow down" only when you're further over: have it said 5 or 10 over the beep instead of with it, and give the speed alert its own volume (Settings › Speed & limits › Over the limit) (thanks to read-my-comments on Reddit)
- No background: your speed and the limit sign can sit straight on the map, with no card behind them, on phones and Android Auto (Settings › Speed & limits › Speedometer). Off unless you switch it on (thanks to bug67, #938)
- Sound button during a route on Android Auto: under Report, each tap goes to sound on, alerts only or muted. Settings › Android Auto › Sound button on the map turns it off (thanks to em-pi-three, #940)
- Prices at a fuel stop: pull up at a fuel station on your trip and its card shows what each fuel costs there, until you drive off or close it. Only where the app knows the prices (thanks to ZarulOfficial, #928 and #927)
- Malaysia's fuel prices: RON95, RON97 and diesel, updated each week, on a fuel station's card and when you stop at one. Diesel in Sabah and Sarawak has its own price (thanks to ZarulOfficial, #926)
- Motorcycle: a third kind of vehicle beside Car and Lorry (Settings › Routes & vehicle), with a 3D motorcycle as your arrow on the map. Routes are the same as a car's, and it can be one of your saved vehicles (thanks to David, by email)
- Battery level on Android Auto: with an electric car, set how full the battery is now while choosing a route, as on the phone (thanks to marcpapi-dotcom, #948)
- Eco routes: you now get one eco route, marked with a green leaf, beside the fastest ones instead of eco routes only. It comes first, except for an electric car when it saves too little battery for the extra time. Off unless you turn it on in Settings › Routes (thanks to notz, #797)
- Electric cars: every route you can choose shows how much battery it takes and what you'd arrive with, and other routes offered while you drive say how much more or less they take (thanks to notz, #797)

### Improved
- Fuel brands: with Only these chosen, the map shows just your brands too. In the Netherlands, Circle K now also finds TotalEnergies stations (thanks to mronion212, #880)
- Average speed checks: the app now warns about them with no route set too, as you come up to one, drive in and when your average is too high. They need to be on OpenStreetMap (thanks to Jacko98-98, #946, and RichRatsch on Reddit)
- Android Auto cards line up: the turn card starts level with the Report button, and the road name ends level with the trip card and your speed, whatever the size of your arrow or 3D model (thanks to mronion212, #935 and #899)
- Recent places as you search: tap "Where to?" on a phone held upright and Home, Work and your last places are listed straight away, making way for results as you type (thanks to em-pi-three, #942)
- Places far away load sooner: when you open a place from search, its 3D buildings, trees and other drivers' reports come first. They used to wait behind everywhere the map flew over on the way, which could take about a minute
- Your own 3D model: its pictures and lettering stay sharp instead of going blurry (thanks to mronion212, #933)

### Fixed
- Android Auto: the map's credit no longer covers the name of the road you're on (thanks to woutervandenbroek12-bit, #949)
- Estimated speed limits in Botswana: smaller country roads now say 80 instead of 120 (thanks to iam-malc, #857)
- Other drivers' reports: they now show wherever you move the map to, not only within about 30 km of you
- Roundabouts: the turn card keeps the roundabout, its exit number and how far it is to your exit until you have left it, and the next turn is only spoken after that (thanks to mronion212, #932)
- Arriving on Android Auto: the summary with your distance and time no longer flickers (thanks to em-pi-three, #937)
- Fuel & charging: numbers such as 5,4 or 5.0 can be typed normally, with a comma or a point (thanks to mronion212, #939)
- Search as a button: tapping it shows your recent places first, and the keyboard waits until you tap the search bar. Closing the keyboard no longer closes everything (thanks to Jacko98-98, #944, and mariogrc on Reddit)
- Fuel prices in Spain: when the ministry's usual address is out of order, the app tries its other one (thanks to Zriel88, #931)
- Route line on the street: the blue line follows the streets as the map draws them, instead of running beside them or through houses where the two maps don't match. Where the app can't be sure which street it is, the line stays as it was. You can turn it off with "Line on the street" in Settings (thanks to CroniX-Business and ZarulOfficial, #783)
- Electric cars on small head units: the Start button is no longer cut off when you choose a route

## 1.0.1563 — 2 Jan 2027

### New
- Belgian Dutch voice: pick "Nederlands (België)" as the voice language in Settings › Language to hear directions in a Belgian voice, if your phone has one (thanks to Dixet, #900)
- Fuel prices in Slovenia: live prices from the official goriva.si, with no key needed (thanks to em-pi-three, #912)
- Switches for lit windows and shops: turn off the lights in the windows of 3D buildings (Settings › 3D & light), or the names and icons of shops and other places (Settings › Shown on the map) (thanks to giangigiugiangigia, #920)
- Road name in the colours of road signs: under your arrow, such as green in the US, or blue on motorways and green on other roads in the UK (Settings › Layout & buttons › Road name colour › Road signs) (thanks to bug67, #907)
- Altitude on Android Auto: your height above sea level, above your speed (Settings › Android Auto › Altitude) (thanks to bug67, #907)
- Switch vehicle by the car's Bluetooth: link a saved vehicle to a car once, and the app switches to it when your phone connects, with an Undo button. Never in the middle of a route (Settings › Routes & vehicle › Your vehicles) (thanks to SirColeslaw, #909)

### Improved
- Motorway exits announced sooner: at motorway speed the exit is now first called out 2 miles (3 km) ahead, then your lane at about a mile (thanks to shoman94, #835)
- Saved vehicles remember more: each one now keeps its own fuel or electric settings, battery, and arrow or 3D model, as well as its size. Choose each vehicle once and set it up to start (thanks to SirColeslaw and desko1973, #909, #901)
- Tram stops: they have their own teal icon on the map, so they no longer look like train stations (thanks to em-pi-three, #911)
- Road name on phones: bigger to start with, so it's easier to read at a glance. If you've set your own size, it stays (Settings › Layout & buttons › Road name size) (thanks to mronion212, #899)
- Android Auto map credit: the blue "i" under the trip card is gone. The map makers' names are in small text instead, where nothing covers them (thanks to mronion212, #918)
- Orange Report button on Android Auto: once Android Auto's own buttons fade, Report is the same orange as on the phone, on wide touch screens. In Android Auto's own row it's still black or white, as Android Auto decides that (thanks to joebGer19 and bug67, #916, #907)
- Fuel brands from a list: tick the ones you want instead of typing them, or search for and add another (Settings › Fuel & charging › Fuel brands) (thanks to mronion212, #880)

### Fixed
- Avoiding clean air zones on long trips: the route kept out of only some of them, so it could still go through one, with the warning saying so. TomTom now keeps out of them itself, and if its route still goes into one, the app asks once more for a way round it (thanks to jhahvhi, #914)
- Saved places in the right spot: Home, Work and favourites now sit on the place itself on the map, not on the road beside it. One saved in an older version may need its address choosing once more (thanks to mronion212, #919)
- Jammed GPS: when the phone's GPS suddenly says you're in another city or country, the app goes by Wi-Fi and phone masts until the GPS makes sense again (thanks to Dotancom, #862, #908)
- Storage tanks: more round tanks and silos are shown without windows, including big ones the map data draws with only a few corners (thanks to bug67, #903)
- Keyboard opening by itself: it no longer comes back after you've picked a result, and waits for a tap on the search box when you add a place or change its address (thanks to desko1973, #802)
- Long road names on Android Auto: a name too long to fit beside the cards now goes on two lines instead of disappearing (thanks to mronion212, #899)

## 1.0.1561 — 31 Dec 2026

### New
- Reports shared with Pusula Maps: police, crashes, hazards and cameras reported by drivers using Pusula Maps, another navigation app, now show on your map too, and a tap says which app each came from. Yours go to its drivers only if you say yes: the app asks once, and you can change it in Settings › Alerts › Reports from other drivers
- Street names on Android Auto: show all, main roads only or none, in Settings, under the car screen sizes (thanks to em-pi-three, #840)
- Head unit launchers: the navigation notification now also carries the lanes, distance and time left, the next camera and the destination, plus the speed limit with no route (thanks to iam-malc, #857)
- Voice language: have the screens in one language and spoken directions and warnings in another, in Settings › Language (thanks to zyonee, #672)
- Turn list on your phone: while Android Auto shows the map, your phone lists every turn still to come, with distances and times (thanks to mronion212, #858)
- Phone battery on Android Auto: choose which corner it sits in and how big it is, in Settings › Android Auto (thanks to prozorowicz-leszek, #856)
- Chimes for turns: a new sound choice that plays a short chime before each turn instead of speaking it, while warnings are still spoken (thanks to bitDealer, #839)
- Time to the next turn: when it's more than 5 minutes away, the turn card shows how long that is and the time you'll get there (thanks to RichRatsch, #820)
- Bigger place icons on Android Auto: they have their own size in Settings, under the car screen sizes, up to a new Largest (thanks to Dotancom, #889)
- GPX tracks: if you leave the track, the app can now show the way back to it instead of finding a new route, in Settings › GPX tracks (thanks to JoCarBin, #885)
- Altitude: your height above sea level can now show above your speed, on phones and head units. Switch it on in Settings › Speed & limits (thanks to Inaccurate21, #867)
- Last route: the last route you drove, stops included, now waits under the search bar for 2 days, so you can start it again in one tap (thanks to Inaccurate21, #867)
- Road number by the turn arrow: the number of the road you're turning into now shows next to the white arrow on the map, where the road has one (thanks to desko1973, #819)
- Change a favourite's address: search for the new one, use where you are, or move a pin on the map; its name stays the same. In Settings › Places & trips (thanks to Inaccurate21, #867)
- Arrow in the middle on Android Auto: a new switch keeps your arrow in the middle of the car screen, unless a card would cover it. Settings › Android Auto › Card positions, off unless you turn it on (thanks to leedank93, #896)
- Phone temperature on Android Auto: your phone's temperature can show beside its battery level, amber when it's warm and red when it's hot. Settings › Android Auto › Phone battery, off unless you turn it on (thanks to desko1973, #891)
- Fuel brands you prefer: name the brands your fuel card covers, and choose whether they come first or are the only ones shown. It works for the Fuel button, fuel stops along your route and the suggested fuel stop, with "Show all" for that one search. The fuel icons on the map itself still show every brand. Settings › Fuel & charging › Fuel brands (thanks to mronion212, #880)
- Saved vehicles: keep several vehicles, each with its own size, weight and top speed, and switch between them in one tap. With two or more, the route page shows which one a route is for, and changing it works the route out again. Settings › Routes & vehicle › Your vehicles (thanks to mronion212, #876)
- Pause at your stops: when you park at a stop, directions wait and a card shows which stop it is and where you go next. They carry on by themselves when you drive off, or when you tap Carry on. Speed camera and other warnings stay on (thanks to mronion212, #877)
- Remote buttons: give the buttons of a Bluetooth remote, handlebar controller or keyboard a job each: zoom, centre the map, report, mute, repeat the last instruction or go home. They work on phones and head units while the app is on the screen, not on Android Auto. Settings › Layout & buttons › More settings › Remote buttons (thanks to JoCarBin, #828)
- Three more languages: Galician, Lithuanian and Filipino, for the screens, spoken directions and voice commands. The voice itself comes from your phone, so it needs one for that language. Tell us if any wording sounds wrong (thanks to maceirasgz-cpu, #801, kubaaa203, #712, burrowsp110-boop, #706)
- Whole trips in the search bar: type or say "home to supermarket" or "London to Brighton", pick a place from the list, and the route between the two opens. Home, Work and your saved places work by name. For phones and head units, not Android Auto (thanks to decentcarrots, #897)
- Close with the car: a new switch closes the app on your phone, and ends its trip, about 10 seconds after Android Auto disconnects, by cable or wireless. Opening another app on the car screen doesn't count. Settings › Android Auto, off unless you turn it on (thanks to SonicBjork, #705)

### Improved
- Level crossings: warned from further out, with the distance counting down until you have crossed (thanks to johnlspencer02-design, #817)
- Roundabouts: the arrow on the road now shows when you go straight over too, and reaches the exit on big ones (thanks to shoman94, #832)
- Subscribing on a car head unit in the Google Play version: it now says first that live traffic and better address search don't work there, and why
- Estimated speed limits: on roads with no known limit, the estimate now goes by the usual limits of about 40 countries, South Africa included, instead of one set for most of the world (thanks to iam-malc, #857)
- Roundabouts: the map stays close and flat until you have left the roundabout, instead of zooming out halfway round (thanks to shoman94, #832)
- Back button: it now closes what is open over the map first (a place, a list, a track or a route you haven't started) before leaving the app (thanks to Inaccurate21, #867)
- Turn card: the turn after next now says how far on it comes, such as "Then turn left in 100 m" (thanks to fahadfadi, #887)
- Android Auto split screen: the turn card moves up to the top of the map once Android Auto's own buttons have faded, instead of leaving a gap above it (thanks to frjunakovic, #883)
- Android Auto with the speed at the top right: the speed now sits in the corner with the Report button under it, once Android Auto's own buttons have faded (thanks to TheHairforce, #886)
- Road numbers in Norway: the turn card now also shows the number of a local road, such as 1458, when the map has it (thanks to desko1973, #819)
- Back button on a route: it now asks you to press again before leaving the app, so one press by accident doesn't take the map away (thanks to Inaccurate21, #867)
- Planning a route for later: a "Save for later" button on the route page, and "Plan a route" under Saved to choose the start, stops and destination with nothing started (thanks to Inaccurate21, #867)
- GPX tracks are followed more closely: with an API key and a signal, the app checks where the route would cut a corner off your track and brings it back onto it (thanks to prozorowicz-leszek, #845)
- Your own 3D model keeps its own size: changing it no longer changes the size of the arrow or the built-in car too (thanks to mronion212, #878)
- Catalan: about 80 wordings corrected by a native speaker (thanks to MiquelVillarta, #823)
- Dutch: directions with one turn after another, lanes, delays and roadworks read more naturally, on screen and spoken (thanks to mronion212, #859)
- Less memory after unplugging: the map and trip from Android Auto are now fully cleared from memory when the car disconnects

### Fixed
- Traffic lights off your route: one for each junction, the nearest to you, instead of the far side's as well (thanks to karthikeyansr-lgtm, #821)
- Street name: it now changes where the road's name changes partway along a straight road, at a crossroads say (thanks to LaevaertK, #777)
- GPX tracks: a stop added while following one is now visited where it comes along the track, not before its start (thanks to prozorowicz-leszek, #845)
- Report button on Android Auto: the triangle stays yellow in day mode instead of turning black (thanks to joebGer19, #784)
- GPX files: "Open with" and "Share" from your browser, messages or file manager now add the track and show it on the map (thanks to JoCarBin and prozorowicz-leszek, #824, #841)
- Search from a launcher: a launcher's Search button now opens the search box, ready to type (thanks to iam-malc, #844)
- Compass button: tapping it while looking elsewhere on the map now only turns the map north up, without jumping back to you (thanks to Rod911, #861)
- A crash during setup: the app could close while you were setting Home and Work (thanks to djsocux, #825)
- A crash on Android 9 and older: the app could close on opening, or as you searched (thanks to riyad1616, #894)
- Turn card: "carry on" is no longer shown as if it were a turn, so the card goes straight to the next real one (thanks to SelfmadestromDE, #863)
- Rain on the map: phones with a Mali graphics chip, such as the Galaxy A54, now get simpler drops, which should stop the map flashing black (thanks to Giunpy79, #888)
- Your own 3D model: it keeps its colours instead of turning grey. Fine details such as lettering still look soft (thanks to ZarulOfficial, #870)
- TomTom search: when TomTom is only asked too quickly, the app waits a moment and tries again instead of saying your key wasn't accepted (thanks to hvdwolf, #831)
- Search without a TomTom key: a shop near you is no longer missed when the first ones found are far away, and adding a stop looks along your whole route, not only around you (thanks to mronion212, #873)
- Downloaded maps near a border: the app now uses the country you are really in, not a neighbour's map that is empty there (thanks to baroba-be, #892)
- Driving past an exit: the map no longer zooms in as if you were leaving there; the lanes still show (thanks to shoman94, #842)
- Android Auto split screen: in a tall, narrow part of the screen your arrow is now in the middle instead of a little to one side (thanks to bug67, #875)
- 3D buildings: round storage tanks and silos no longer have windows (thanks to bug67, #829)
- Settings search: "Keep the arrow to the side" only comes up in the Classic look, the only one where it does anything (thanks to leedank93, #896)
- Other routes while driving: a route only says "Similar traffic" when there's live traffic for both, instead of guessing without any (thanks to mronion212, #872)
- Destination and stop pins: the pin stays on the place itself, while the route still takes you to its entrance (thanks to mronion212, #871)
- Offline maps in more languages: large offline maps can now be downloaded on phones set to languages that write numbers with their own digits, such as Persian and Marathi
- Ending a trip straight away: starting a route or a map download and stopping it again at once could close the app
- Tidier screens: fixed cut-off, squeezed and overlapping words and buttons on small phones, upright head units, short car screens, with large text and in many languages

## 1.0.1546 — 30 Dec 2026

### New
- Tolls in Italy: the route cards now show about what the motorway tolls cost for a car, next to the fuel cost, so you can compare them with the route without tolls. Where only part of the toll is known, the card says "Toll over" that amount. The rates update by themselves, without a new version of the app (thanks to ToX82, #814)
- Tunnel code for lorries (GitHub version): with Hazardous goods on, choose your load's ADR tunnel code (B to E) in Settings › Routes › Vehicle, and online routes keep out of tunnels closed to it (thanks to cornedewit-droid, #677)
- Stops in GPX files: named waypoints saved in the file now show on the map as numbered stops, and on the track's card with how far along each is. Import a file again to get its stops (thanks to JoCarBin, #710)
- App colours: choose System in Settings › Map style to match the app's cards and buttons to your wallpaper, on Android 12 and later (thanks to millienmax, #676)
- Live traffic with Horizon Plus (Google Play version): slow, queuing and closed roads show in colour around you and along your route, from HERE. Roadworks, closures and accidents come with it: roadworks and closures are on the map with or without a route, closed roads have a red and white line, and you get a warning before any on your route. It works on phones and Android Auto, not on car head units
- When roads reopen with Horizon Plus (Google Play version): tap a closed road or roadworks sign on the map to see when it ends, where that's known, and how far away it is. On phones
- House numbers with Horizon Plus (Google Play version): when the free maps don't have a house number, HERE finds it when you stop typing or press search. It works on phones and Android Auto, not on car head units. A saved one is kept as the address with its road's place on the free maps, and the exact house is looked up again when you set off
- Tap a report on the map: see what it is, who it's from and how far away. Tell other drivers it's still there or gone, or hide one from an official traffic service, such as Spain's DGT, from your map and warnings. On phones and head units
- Save the exact spot: when you arrive at a saved address the maps only know roughly (marked "Approximate"), the arrival card can save the spot where you stopped
- Traffic wherever you look with Horizon Plus (Google Play version): drag the map to another town and its traffic shows after a second. Zoom in close for the smaller roads. On phones and Android Auto
- Live traffic in arrival times with Horizon Plus (Google Play version): slow traffic ahead on your route is added to the time left, on phones and Android Auto
- Faster routes with Horizon Plus (Google Play version): when traffic on your route is holding you up, the app looks for a quicker way round and offers it if it saves three minutes or more. The routes you choose from before setting off show their times with traffic too. On phones and Android Auto
- Your trip: the start, your stops and the destination are now in one list. Drag stops into place, turn one into the destination, or tap Best order for the quickest way round them all. You see the new times first, and nothing changes until you tap Apply route (thanks to mronion212, #855)

### Improved
- Route choice on phones held upright: the start and destination are at the top and the routes side by side, so much more of the map shows
- Setup in the Google Play version: Horizon Plus opens inside the setup card, instead of filling the screen
- Your places: the saved list shows how long the drive takes, in the traffic's colour where that's known, instead of only how far it is
- App icon: a tidier map behind the arrow, in the day and night icons
- Arrival times on long trips: routes planned on your device now allow for the usual traffic over the whole drive, not just at the time you set off
- Home and Work in the Google Play version: they show how long the drive takes instead of how far it is, once the roads there are on your device
- Satellite view: street and town names are white with a thin dark edge, easier to read over the photos (thanks to domekrap, #778)
- Google Play version: routes, search and maps no longer use TomTom, so there is no API key to add. The GitHub version keeps it
- Long trips: routes planned on your device now come with other ways to choose from on trips over 150 km (93 miles) too
- Trip card: "No live traffic" is gone. It now says "No signal" instead, and only when there's no internet connection
- Search with a house number and a UK postcode, such as "12 SO17 1BJ": it finds the house where the maps have it, or the middle of the postcode
- Sharing your trip with Horizon Plus (Google Play version): the message now says when you'll arrive as well as giving the link, and you can choose to add where you're going (thanks to mronion212, #854)
- Android Auto: with no route, the search folds to a round button while you drive and comes back when you park. Turn it off in Settings › Android Auto › Small search button while driving (thanks to mronion212, #843)
- Android Auto: long road names on the turn card carry on to a second line instead of being cut off (thanks to mronion212, #843)
- Lanes: on fast roads the route line moves into your lane earlier, and where several lanes are right for your turn it picks the one that suits the turn after it (thanks to mronion212, #846)

### Fixed
- Arriving: "Your destination is on the left" or "on the right" is said for house addresses too, instead of only "You have arrived" (thanks to banditelvis721)
- Speed limit sign: with no signal to look up the next road, the last road's limit no longer stays up for miles (thanks to banditelvis721)
- Offline routes over a border: with both areas downloaded, the route now takes the main road across instead of a mountain track
- Average speed checks that didn't show: they now come with the app's own list for the whole world, so they show without signal and no longer depend on a busy map server (thanks to RichRatsch, #820)
- Offline routes that stopped just before a town over a border: with both areas downloaded, the route now goes all the way there (thanks to toas-koas, #731, #792)
- Roundabout pictures: the arrow points where your exit really is, and only roads that are there are drawn, on online routes too (thanks to desko1973, #803)
- Searching for a road near you: roads a few kilometres away are found without adding the town, instead of only ones of the same name far away
- Postcodes in search: a UK road no longer shows the postcode of the road next to it. Houses still show their own
- Lanes: with two junctions close together, the lanes shown for your turn are no longer taken from the next junction (thanks to mronion212, #846)

## 1.0.1517 — 29 Dec 2026

### New
- Music at full volume during alerts: turn off Settings › Sound & voice › Lower the music for alerts, and beeps and spoken alerts such as speed cameras play over your music without turning it down. Spoken directions still lower it (thanks to ahmaddxb, #788)
- Camera pop-up until you're past: turn on Settings › Alerts › Cameras › Keep pop-up until past, and the speed camera banner stays until you pass the camera instead of going after a few seconds (thanks to ahmaddxb, #790)
- For car launchers: the navigation notification now carries the speed limit too, so your launcher can show its own sign (thanks to iam-malc, #791)

### Improved
- Route line: smoother close in on TomTom routes, without small zigzags on straight streets (thanks to CroniX-Business, #782)
- Android Auto: the Report button is the same yellow triangle whichever side the cards are on (thanks to joebGer19, #784)
- Your car on the map: zoomed in close, it now grows with the road instead of looking tiny in its lane (thanks to CroniX-Business, #779)
- Dutch: clearer and more natural wording for directions, alerts and settings (thanks to mronion212, #805)
- Check for updates: if it can't check because Offline mode is on, it now says so (thanks to nonoclub, #810)
- Your places: names and groups can be up to 60 letters long instead of 24 (thanks to luis-knd, #804)
- Places on the map: petrol stations, chargers and car parks have icons half as big again, and shops and other places a little bigger. Choose Small, Normal or Large in Settings › On the map › Place icon size (thanks to desko1973, #806, Inaccurate21, #813, and Dotancom, #794)
- Pedestrian crossings on your route are drawn over the route line, so you can still see them as you come up to one (thanks to mronion212, #775)
- STOP and Give Way signs and box junctions on your route show from about 800 m (half a mile) before them, like the speed limit signs, instead of all along the road ahead (thanks to desko1973, #799)

### Fixed
- Long drives: turns, voice and the distance left no longer fall behind the map, by up to 300 m after 100 km on TomTom routes (thanks to joebGer19, #786)
- Android Auto: the map no longer stays in day colours after dark when Android Auto itself has gone dark (thanks to joebGer19, #785)
- 3D buildings: lorries and overhead signs no longer stand on motorways and main roads as if they were houses (thanks to CroniX-Business, #781)
- 3D car and arrow: they keep their size when you move a tilted map by hand, instead of shrinking towards the top (thanks to CroniX-Business, #780)
- Road name under your arrow: city streets that also have a road number (like Heron Road in Ottawa) show their name instead of just the number, and the name now shows without a route even with speed limits switched off or no signal (thanks to AdventurousLack7619 and mariogrc)
- 3D car and arrow: no longer drawn too big when Map sharpness is below 100% (thanks to stingone, #812)
- Rain on the map: the raindrops no longer tear up the route line while you drive (thanks to shoman94, #807)
- Live traffic: a route that was planned from your downloaded map now gets live traffic once there's signal, instead of saying "No live traffic" for the whole trip (thanks to toas-koas, #776)
- Problem reports: "Send on GitHub" no longer fails as too long, whatever language you write in (thanks to Dotancom, #794)
- Keyboard: it no longer slides up by itself over your saved places, on the main screen or in Start from; it waits for a tap on the search box (thanks to desko1973, #800, #802)
- Android Auto: with Turn card on By steering wheel, the cards are now on the driver's side, not the passenger's (thanks to joebGer19, #811)
- Next turn on the turn card: set to When close, it only shows once you're near the first of the two turns, instead of the whole way there (thanks to desko1973, #809)

## 1.0.1512 — 28 Dec 2026

### Fixed
- Android Auto split screen: the speedometer no longer slides under the app beside the map once the buttons fade, and it stays put when a new speed limit is coming up (thanks to JMonkeyy64)
- Electric cars: battery at arrival only shows once your car shares its battery level or you've set it on the route screen. Before that it was a guess that started from 80% (thanks to JMonkeyy64)

## 1.0.1510 — 28 Dec 2026

### New
- Android Auto: the Report button now stays on screen when the other buttons fade, on recent versions of Android Auto. Switch it off in Settings › Android Auto (thanks to joebGer19, #768)
- Use the whole screen sideways: turn off Settings › Screen & theme › Keep clear of the camera when sideways and the buttons and cards go right to the edge (thanks to shoman94, #766)
- STOP signs, Give Way signs and speed bumps: the next one on your route shows how far away it is, right beside the sign on the map, instead of a pop-up. Bumps in a row get one alert, saying how long they go on for (thanks to JMonkeyy64)
- Camera warning distance: choose to be warned 500 m or 1 km before speed cameras, in Settings › Alerts (thanks to rookie2009)
- Road name colour: the road under your arrow can now be white with black writing instead of blue, on the phone, head units and Android Auto. In Settings › Layout & buttons and Settings › Android Auto (thanks to AdventurousLack7619)
- Fuel stop on every route: set Settings › Fuel & charging › Suggest a fuel stop to Always and the route screen shows the best-value station on the way, with one tap to add it. It's also on Android Auto now, and works without an API key (thanks to Last_Lion_437)

### Improved
- Android Auto in left-hand drive cars: the turn and trip cards are back on the left unless you choose otherwise, in Settings › Android Auto › Turn card (thanks to joebGer19, #769)
- Route choice: says "Avoiding motorways" when that setting is on, with a button to use them again, on the phone, head units and Android Auto. The first-time setup now says "Roads to avoid"
- Roadworks, traffic and accidents: you're warned about 2 km (1 mile) before and again just before, instead of once up to 8 km ahead, and told how long the stretch is. Once you're in it the card shows how much is left. Choose how early in Settings › Alerts › How early to warn (thanks to SelfmadestromDE, #771)
- Settings: every size slider now has 100% in the middle, the usual size always reads 100% (Button size said 140% on head units), and the example turn can be folded away sideways too
- Settings › Layout & buttons: position choices that only work sideways are no longer offered on an upright screen
- Other drivers' reports: tap one on the map and it now says "From Horizon", so it's clear which app it came from

### Fixed
- Route line: close in, it's no longer wider than the street it runs along. On Android Auto it was also drawn about one and a half times too thick
- Lanes: on roads with several lanes, the lanes shown for a turn no longer change or disappear part of the way to it (thanks to Last_Lion_437)
- Android Auto split screen: on a narrow part of the screen the cards fit inside it with an even gap, the demo drive's buttons no longer cover the turn card, and the road name moves clear of the cards or steps aside (thanks to JMonkeyy64)
- Demo drive: at 2× and 4× the speedometer shows a normal driving speed instead of up to 389 km/h, and the speed warnings follow it (thanks to JMonkeyy64)
- Give Way signs on the map now point down, like the real sign
- Speed cameras: the warning could come as late as 200 m before the camera when the connection was slow or missing. It now comes at about 500 m, or sooner at speed (thanks to rookie2009)
- Parking and other places nearby: "Paid", "Free", "Car park" and similar words are now in your language (thanks to JMonkeyy64)
- First-time setup: "Unpaved roads" now shows as ticked when they're being avoided, which they are unless you change it
- Roadworks and traffic: the distance is now to where they start, not to the middle or the end of a long stretch, and pieces of one jam are announced once (thanks to SelfmadestromDE, #771)
- Android Auto: the turn and trip cards no longer stay small for the rest of the drive after one busy junction, they go back to full size a few seconds later. The side they're on is now easier to find: Settings › Android Auto › Turn card (thanks to joebGer19, #769)
- Settings examples: Day / Night now changes the cards too, the Turn & trip cards and Speed & limits examples are no longer squashed, and the Android Auto one looks like your car screen
- Android Auto: after a split screen or the app list, the speed and your arrow no longer stay further in than before (thanks to shoman94, #767)

## 1.0.1497 — 28 Dec 2026

### New
- Change the destination while choosing a route: tap it, under the start, to pick another address or saved place. Your start, stops and leaving time stay as they are
- American English: pick English (US) in Settings › General › Language for traffic circle, highway, railroad crossing, gas and more, on screen and in the voice. Phones set to US English in the US get it by themselves

### Improved
- Settings search: finds settings by their American names too, so "highway" or "freeway" finds Avoid motorways, and you can say "avoid highways"

### Fixed
- Scheduling a route: the panel no longer jumps while you spin the time. The arrival time updates once the wheels stop

## 1.0.1494 — 28 Dec 2026

### New
- Schedule routes: when you plan a route from another address, the button now lets you pick a day and time, and you're reminded when it's time to leave, even with the app closed. Schedule as many as you like, or save one without a time. A Demo route button plays it through first

### Improved
- Arrive by: pick the day and time by swiping instead of tapping plus and minus, and plan more than one trip at once

### Fixed
- The question about sharing your reports on Android Auto: on a small screen the trip card no longer covers part of it
- Bits of blue on the route line: the start of the part you've already driven is now fully grey, and the white turn arrows no longer show a sliver of blue on the inside of a bend

## 1.0.1491 — 28 Dec 2026

### New
- Search for a kind of place: type or say "gym", "pharmacy", "grocery", "cash machine near me" or "Walmart near me" and press Search to see the nearest ones as numbered pins on the map, with the list beside them. Tap a pin to pick it, and again to go. Works in every language the app has, along your route, and on Android Auto (thanks to plankmax0, #748)
- Town under the road name is back: it shows which town or district you're driving through, on a second line under the road name. It needs no key now. Switch on "Town or district after the road name" in Settings › Layout & buttons
- Next appointment: switch it on in Settings and an appointment with an address shows under the search bar from 3 hours before, with when to leave
- Find contacts in the search (GitHub version): switch it on in Settings, then type a name to go to their saved address. Names stay on your device
- Choose from contacts (Google Play version): pick someone's address when you add a place
- Welcome to a new state or country: a message when you cross into another state, region, province or country, almost anywhere in the world, with the usual speed limits and emergency number for a new country. Said out loud while navigating. Switch it off in Settings › Alerts
- Route line at night: if the route is too bright on the dark map, make it Softer or Dark in Settings › Arrow & route line. It works with every colour, on the phone, head unit and Android Auto (thanks to Wrong_Distance_2840)
- Arrival times that learn how you drive: after about half an hour of clear roads, arrival times adjust to how fast you usually go, with or without an API key. It stays on your device, and there's a switch under Settings › Routes & vehicle › Learn my usual pace (thanks to Cirrus-Nova)
- More in the first setup: your language, miles or kilometres, the vehicle and fuel, roads to avoid, day or night, the voice, warnings and sharing road reports can all be set the first time you open the app. You can go through it again from Settings
- Places card on Android Auto (GitHub version): fuel, chargers, food, coffee and parking open in a card at the bottom left, with the distance, the time each adds and the price or free chargers. Tap one to add it as a stop; your next turn and the map stay in view (thanks to Murky-Obligation-379)
- Start from another address: when choosing a route, tap Your location at the top to type any address or pick a saved or recent place to start from. The drive never starts by itself then, and the cross goes back to where you are (thanks to desko1973, #637)
- Save a trip for Android Auto: plan it on your phone, tap Save for Android Auto, and the car screen offers it with a Start button the next time it connects. Your phone doesn't navigate meanwhile, and a trip you don't use clears itself after 12 hours (thanks to 40percentgit, #607)

### Improved
- 3D trees reach as far as the buildings: trees now go out to the distance instead of bunching round your arrow, with simpler ones far off that turn into detailed ones as you get closer, and they grow in smoothly instead of popping up. The seasonal lights and decorations now reach as far as the trees do, instead of appearing as you get closer
- Tidier trees in tree-filled towns and parks: where thousands of trees are on the map a few metres apart, as in some cities, they are now spaced out like the rest so they no longer crowd the map, and none grows out of a building
- Clearer pins for nearby places: the pins for fuel, food and other places have their number inside, and the one you pick turns green and grows
- Simpler settings: each page now opens with just the settings most people change, plus any you've changed yourself. Tap More settings at the bottom for the rest, or turn on Show all settings in Settings › General to see everything at once. The settings search still finds them all (thanks to Wrong_Distance_2840)
- Bigger miles on the trip card: the distance left is now closer in size and weight to the arrival time (thanks to Cirrus-Nova)
- Clearer motorway exits: the turn card now says it's an exit, with its number if it has one, and shows the places on its sign, instead of the name of a road or roundabout further on (thanks to desko1973, #760)
- Translations: thousands of missing phrases filled in. Tamil, Telugu, Korean, Catalan and Albanian no longer show much of the app in English, and the last gaps in every other language are gone
- See your route past 3D buildings: a building or landmark standing in front of the route ahead turns see-through, so you can see the route, its road and what's around it. It turns solid again once it's out of the way
- New Android Auto layout for tall screens: bigger cards in one neat column on the left, the speed in the bottom right corner, and the turn card right at the top once Android Auto's own buttons have hidden (thanks to Murky-Obligation-379)
- Android Auto on Google Play, search bar and side menus: with no route there's a Where to? bar on the map, with small buttons for sound, reports, places and settings. Settings, reports and places open in a panel beside the map instead of covering it (on a recent Android Auto; older ones still use the whole screen). Search bar and places on the map, in Settings › Android Auto, turns the bar off
- Android Auto microphone: the search screen has one that listens straight away, and so does the search bar in the Google Play version. Allow the microphone once on your phone, in Settings › Android Auto (thanks to domekrap, #699)
- Android Auto for left-hand drive: the cards are now on the right and the speed on the left, next to you, with your arrow a little towards the driver as it is in the app. It follows Driving side in Settings, and Settings › Android Auto › Card positions on the car screen can put the cards on either side
- Motorway exits with names: where junctions have a name and no number, as in Poland, the turn card now shows the name beside Exit (thanks to desko1973, #720)
- More room on Android Auto in left-hand drive: on a touchscreen, the route overview, other routes and report buttons are now in a slim strip on the left instead of along the top, so the turn card has the top of the screen and the arrival time stays up during a warning on small screens
- Android Auto with no route: with just the search bar up, your arrow now sits a little to the driver's side of the middle, the same place as in the app with the recent places folded. It was pushed too far across

### Fixed
- Speed camera warnings that never came: cameras mapped as facing you were taken for ones checking the other direction and left out, which silenced most of those mapped with a direction in Germany, Czechia, Turkey, Russia and Brazil, and some in other countries. Which carriageway a camera stands by is now checked too, so ones on the other side of a motorway or dual carriageway stay quiet. In Germany, France and Switzerland warnings are still off until you switch off "Off where they're banned" in Settings › Alerts
- Wrong roundabout exits and wrong side of the road on offline routes: in the USA, Germany, France, Spain, the Netherlands, Poland, Brazil and many more, routes from downloaded maps counted roundabout exits from the wrong side ("second exit" nearly every time) and could end across the road from where you're going. Maps you've already downloaded are put right by themselves, with nothing to download again (thanks to gigapus, #761, #762)
- Street names no longer sit on your route: names of crossing roads, and of your own road spelt another way, could still be written over the line
- Labels on other routes in Android Auto stay off your arrow and the turn card, and are smaller on a tall screen (thanks to Murky-Obligation-379)
- Round car screens on Android Auto (Mini): the turn card, the trip card, the speed and your arrow stay inside the circle, instead of sliding under the car's own controls in the corner. Settings › Android Auto › Round screen turns it on or off by hand (thanks to SanStarko, #763)
- Android Auto card sizes: with a bigger Card size the arrival time was cut off, and on short screens the trip card covered the turn card. Both now always fit, and Settings › Android Auto › Trip card size sets the arrival time's card on its own (thanks to lucslav, #662)

## 1.0.1475 — 27 Dec 2026

### New
- Distance behind the car: Settings › Zoom & tilt, or the settings on Android Auto, to have the map follow you from further back or closer on a route
- Your own speed cameras and speed-check zones: add one from the Report button as you pass it, or tap a spot on the map. You're warned as you come up to it, and they stay on your device. Settings › Alerts › My cameras and zones
- A real sky: tilt the map to about 70° or more to see blue sky and clouds that match the weather, grey on dull days, with evening and night clouds. Settings › 3D & light › Sky that matches the weather
- Speedometer ring in the Horizon theme: your speed now sits in a ring that fills towards the limit, in the app and on Android Auto, without the small "mph" or "km/h" so the number is bigger. Prefer plain figures? Turn it off in Settings > Speed & limits.

### Improved
- Progress bar shows what's ahead again: in the Horizon theme the bar on the trip card is blue with its traffic, and has cameras, roadworks, services and the finish marked on it, on Android Auto too (thanks to joebGer19, #750)
- Android Auto trip card: Search and any other extra buttons stay on the same line as End, a little smaller when space is tight, so the card no longer grows a mostly empty extra line
- One-way arrows on access roads: narrow one-way roads, such as access roads and car park lanes, now have small arrows too when you zoom in close (thanks to desko1973, #747)
- House numbers on a tilted map: zoom right in with no route on, and the houses near the middle of the map now show their numbers with the map tilted too (thanks to desko1973, #747)
- Tilt up to 80°: Settings › Zoom & tilt lets you tilt the map further, enough to see the sky (it stopped at 60°), on Android Auto too (thanks to CroniX-Business, #759). Auto stays as it was
- Easier to read on big screens: on large head units that came out tiny, such as 1920 x 1080 and 1920 x 720 ones, text, cards and buttons are now sized up automatically (turn it off in Settings > Screen & theme)
- Clearer driver's display: your arrow is much bigger, looks like the one you picked (or your car) and has its own size setting, and the lanes to use now show on its card.
- Easier to read on Android Auto: bigger speed, arrival time, distance and alerts on the car screen, and small writing is larger; the cards stay the same size (thanks to CroniX-Business, #758)
- Clearer footpaths: footpaths and cycle paths are thin solid lines instead of dashes, and squares are filled in (thanks to CroniX-Business, #756)
- Choosing a route on Android Auto: the routes are now in a card at the top left, one under another as in the app, so the map beside it shows the whole route

### Fixed
- Setup: the card now sits above the keyboard while you type, so a tall keyboard no longer covers the box when you add Home, Work or your API key
- Traffic lights face the right way: with no route on, the lights across a dual carriageway or a big junction were all turned towards you; each one now faces the traffic on its own road, on the right side of it (thanks to zaheerhakim, #749)
- Tidier layout on every screen size: the Add a stop list no longer has buttons or the speed drawn over it, panels cover the cards behind them, the arrival card no longer lies over the search bar, and big card sizes no longer overlap on low, wide screens
- Android Auto layout: the sound button and the speed keep clear of your recent places, and on small sharp car screens words and arrival times are no longer cut short
- Roundabout arrows match everywhere: the driver's display, the list of turns, the notification and the small floating window now show the exit you really take, like the turn card.
- Battery on Android Auto: the phone's own screen now goes off as usual while the car screen has the map. It used to stay lit for the whole drive, and the phone kept working out a map nobody could see. Following a route on the phone also uses less on phones with a fast (90 or 120 Hz) screen (thanks to Prefaberg, #752)
- Zooming in stops in time: you could zoom in until the 3D buildings and the map fell apart; it now stops while everything still looks right (thanks to CroniX-Business, #755)
- Your car stays out of the sky: with the map tilted and zoomed in close, your car or arrow and the road name under it could show up in the sky once you were behind the view (thanks to CroniX-Business, #754)
- No more names in the sky: with the map tilted far back, the names of streets and places behind you hung in the sky, some upside down (thanks to CroniX-Business, #753)
- Android Auto, small screens: the speed slides back into its corner once Android Auto's own buttons have hidden, instead of leaving a gap beside it (thanks to CroniX-Business, #757)

## 1.0.1465 — 26 Dec 2026

### New
- Dutch Caribbean download: Aruba, Bonaire, Curaçao, Sint Maarten, Saba and Statia now have a small offline area of their own, so you no longer need all of Central America
- One-way arrows: zoom in close and one-way streets show which way the traffic goes (thanks to desko1973, #716)
- Fix map: spotted a mistake on the map? Tap the place, then "Fix map" to tell the people who make it (thanks to desko1973, #716)
- Settings › Speed & limits › Also show by your speed: switch off to see upcoming speed limits only as signs on the route (thanks to desko1973, #727)

### Improved
- Rain on the map looks more like rain: lots of see-through streaks, thin and thicker, near and far, the close ones falling fastest, pale blue by day and deeper blue at night, gently bending the map behind them. The slowest devices get simpler streaks, and you can switch rain off in Settings › Weather › Rain on the map
- Dawn: the map now has its own soft early-morning colours, with pink sunlight on the buildings. It used to look almost the same as night. The cards stay dark, so it never glares
- Update prompt: a fresher look, and it now shows straight away under the search bar instead of being tucked away in the list of recent places
- Seasonal decorations: Christmas now runs from 1 to 31 December, and Halloween from 16 October to 1 November
- Hill shading: softer and clearer, so ridges and valleys look like hills, and you can see them at night. The shadows no longer come out nearly black (thanks to Boring_Floor9741 on Reddit)
- Trip card: it now says "No live traffic" when a route was planned from your downloaded maps, instead of showing the time in green as if the roads were clear
- Turn card: a motorway exit that's still miles away now shows its exit number and the places on its sign, not just the road number (thanks to d3stiny999, #730)
- Closed roads: now striped red and white like a barrier, on the map and on your route, so they can't be mistaken for heavy traffic (thanks to fm4547379-create, #728)
- Google Play version: the app takes up less space, as Google Play now asks for
- Android Auto: with another app over the map, the phone does much less work, so it stays cooler, and the map is smooth straight away when you go back to it (thanks to CroniX-Business, #738)
- Battery: the app no longer wakes the phone at every screen refresh while you use another app (thanks to CroniX-Business, #737)
- Driving: the map does much less needless work as it moves, which helps slower head units most (thanks to CroniX-Business, #736)
- Route bar: it is only drawn again when its arrow has really moved, instead of all the time, which saves battery (thanks to CroniX-Business, #739)
- Turn card: smoother over the last stretch before a turn, on the phone, head units and Android Auto. It looks the same (thanks to CroniX-Business, #740)
- Lane guidance: more motorway and dual carriageway exits now show which lane to be in, even where nobody has mapped the arrows. The app works it out from how many lanes carry on and how many leave
- Offline areas: downloads now include the lanes, so lane guidance and the lanes on the map work there without a signal. Download your area again to add them
- Lane guidance in towns: at junctions, traffic lights and roundabouts where nobody has mapped the arrows, the app now shows which outside lane to be in for your turn, and leaves out bus lanes
- Android Auto cards: the turn card stays full size when the turn is far away (Settings › Android Auto › Full turn card when the turn is far off), the arrow for the turn after is bigger, the trip card's buttons share one line when they fit, and your speed is bigger with no mph or km/h under it (thanks to fahadfadi, #743)
- Android Auto: the time label on other routes and the speed limit signs on your route are half as big again, so they're easier to read on a wide screen. Settings > Limit sign size on the route still changes the signs (thanks to joebGer19, #745)

### Fixed
- Routes go to the road your address is on: a route to a house could end on the road behind it, with no way through. It now ends on the street in the address, and so do any stops. A route from your home, work, a saved place or somewhere you've just been starts on its street too. Works with or without an API key
- Update prompt: it could miss a new version, or say you were up to date when it hadn't been able to check. It now checks more reliably, tries again soon if it can't, and keeps looking while the app is open
- 3D trees: in woods they stopped in a circle around you. They now thin out gradually into the distance
- Rain and snow: they no longer stop and start while you're standing still
- Long trips: looking for a faster route no longer freezes the screen for a moment every couple of minutes (thanks to CroniX-Business, #735)
- Android Auto: after unplugging, the car screen's part of the app now stops completely. It used to carry on in the background, using battery and memory, and each reconnect added another (thanks to CroniX-Business, #734)
- Roundabouts on offline routes: the arrow now points the way you really leave. Where people drive on the right, the first exit was shown going left
- Android Auto: when you drag the map, your car and its road name now stay at your real position instead of moving along with your finger (thanks to CroniX-Business, #742)
- Android Auto: with the lanes set to Close-up picture, they no longer show twice. They're now only on the turn card (thanks to desko1973, #732)
- Routes from a downloaded map: when the map's roads stop before your destination, just over a border say, it no longer says you've arrived there. It plans the rest of the route as soon as it can (thanks to toas-koas, #731)
- Street names and road numbers: road numbers were left off most roads, and street names only showed close in. Both now show much more, and the name of the road you're following is back, beside the route line instead of on it (thanks to desko1973, #733)
- Home and Work on an upright screen: on some phones the keyboard still opened by itself, and Home and Work stayed hidden after you closed it. They now come back whenever the keyboard isn't up, and the small bar at the top of the card brings them back too (thanks to desko1973, #717)
- Android Auto switching to dark: the 3D buildings no longer go dark before the map does, and a short bridge in daylight no longer turns the map dark and back again (thanks to joebGer19, #745)

## 1.0.1445 — 26 Dec 2026

### New
- Next turn while another app is open: on Android Auto, the next turn stays in the car's bar when you switch to your music or another app. Tap it to come back (thanks to Brainsie, #726)
- Miles and yards: short distances in yards instead of feet, on screen and spoken, under Settings > General > Units (thanks to clayts450, #723)
- Calmer traffic colours: turn on Only show heavier traffic in Settings to leave out light slowing, such as waiting at traffic lights (thanks to fm4547379-create, #722)
- Several speed limits ahead: when limits change less than half a mile apart, up to three show together, nearest first, with a sign on the map at each. Further apart, only the next one shows (thanks to desko1973, #719)

### Improved
- Electric cars, better hills: the battery estimate now uses detailed height maps instead of 100 spot checks, and keeps them on your device so a route you've seen online has its hills offline too (thanks to notz, #715)
- Setting Home and Work: tap an empty Home or Work button to use where you are now, or search for the address (thanks to rippyblogger)
- Hazard radar in town: it covers the next half mile (1 km) at town speeds instead of 2 miles, so crossings and bumps no longer pile up on it (thanks to desko1973, #718)
- 3D buildings at night: roofs and walls stand out more from the ground, with a soft light edge round each roof
- Street lamps: the posts no longer fade to nothing when you zoom out, and are brighter at night
- Smoother in big cities: with the 3D buildings on, only the buildings on the screen are drawn, so places like central London should move much more freely
- Smoother with lots of places in view: shops, cafés and other places on the map are drawn in one go rather than one by one, which was the main cause of the stutter in busy city centres, most of all with the map tilted
- Easier to find the area to download: searching for an island or small country (Curaçao, Aruba, Barbados, Qatar, Hong Kong...) now shows the bigger area that has it, and country names can be typed in your own language

### Fixed
- Keyboard opening by itself: on an upright screen the keyboard could slide up over Home and Work as the app opened, and come back when you closed it. It now opens only when you tap the search bar (thanks to desko1973, #717)
- An old trip coming back: a place you had sent to Horizon Nav from another app could show up again as a new route when you reopened it from the recent apps list. It's now used only once (thanks to ALF32004, #724)
- Rerouting on newer roads: if the online routes don't know the road you're on, the new route comes from your downloaded map, instead of sending you back to the old route over and over (thanks to rippyblogger)
- Missing 3D buildings: houses added to our building files since you last opened a place now show straight away, instead of only after restarting the app a day later
- The distance to the next turn no longer shows "0.1 ft" for a moment as it changes from miles to feet
- Building shadows no longer darken the route line in narrow streets

## 1.0.1437 — 25 Dec 2026

### New
- A new map, free and with no key: the app now draws its own 3D map from OpenStreetMap, with buildings, trees, street lamps and thousands of real 3D landmarks around the world. It works on the phone, head unit, Android Auto and the driver's display, and with no signal in areas you've downloaded. Landmark models by Codriver (CC BY 4.0) and the Landmarks library
- Used your own Mapbox key? The app no longer uses Mapbox. For online routes, the best address search, live traffic and sharp satellite, add a free TomTom key under API key in Settings › Keys & accounts. Without one, routes come from the area you've downloaded, and search is free. Areas saved with "Mapbox map with no signal" are deleted to free space
- A new look, called Horizon: rounded floating cards, one small dock of buttons and more of the map showing, on phones, head units and Android Auto. To go back, pick Classic in Settings › Screen & theme › App theme
- New Settings: a fresh look, every setting on the page you'd expect, and a preview so you can see each change as you make it. Settings that no longer did anything are gone, and the search finds all the others
- Your lanes on the map: before a turn, the route line moves into the lane you need and turns into a softly glowing green lane that carries on round the turn. Lanes, arrows and crossings load from Horizon's own files, and widen, join and split smoothly
- Closures, roadworks and queues in England, the Netherlands, France, Finland, Luxembourg, New Zealand, Western Australia, British Columbia, Quebec, Toronto and 21 US states, with no key: they show on the map, and the app finds a way round a closed road on your route. Where a closure is planned but may not have begun, it says "Road may be closed"
- More 3D buildings all over the world: farms, villages and houses OpenStreetMap doesn't have yet now show in 3D, also in downloaded areas. Houses near you have sloped roofs, and tall buildings have windows by day
- Free satellite photos: Satellite now works with no key (Sentinel-2 cloudless by EOX), good from further out but blurry close in. With your own API key the photos are sharp
- Seasonal decorations: the 3D trees follow the time of year, as far as you can see, with snow, lights and presents at Christmas, blossom in spring, autumn leaves and pumpkins at Halloween. In December, tilt the map right back at night and watch for Santa's sleigh. Switch it off in Settings › 3D & light
- Low emission zones all over the world: the warning before a low emission, clean air or charging zone, and avoiding them, now work in many more countries, with about 165 zones in Germany, France, Spain, Italy, the Netherlands and others
- New arrow and app icon: a rounded arrow with a glowing ring, larger than before, in 3D or flat and in any colour. When your GPS is poor, a soft ring shows it's a rough guess
- Dawn light: Map look now has Dawn as well as Dusk, to keep the map in the soft morning light all the time
- Fuel prices in Portugal: every petrol station in mainland Portugal, from the government's price service (DGEG), free and with no key (thanks to andretiagogr, #612)
- Electric cars, learned from your driving: on Android Auto the app can learn how your car really uses its battery, and shows what it has learned in Settings › Fuel & charging (thanks to notz, #659)
- Small extras: a Groceries button for the shortcuts, numbered stops on the trip's progress bar, and a Data and credits page in Settings › About
- House numbers in search for 24 countries, among them the United States, Canada, Australia, Brazil, Mexico, Italy, Japan and Switzerland: millions more addresses can be found with no API key, from each country's official open data (they arrive as the search files are rebuilt)

### Improved
- Lighter and smoother: the app uses less memory and moves the map more smoothly, above all on slow head units. Settings › Performance › Map sharpness lowers how much the screen has to draw, and if the app keeps freezing it turns down what slows the map most by itself (thanks to CroniX-Business, #570)
- Search with no key or no signal: streets, house numbers, postcodes, towns and businesses are found quickly, small spelling slips are forgiven, and with a downloaded area nothing you type leaves your device. Areas you already have get the new search files when you update them. Search files for places you haven't downloaded start with Great Britain, with other countries being added
- Android Auto at a readable size: cards, buttons and text at 100% are now about as big as Android Auto's own, up to twice as big on small car screens. If you had changed Overall size, your screen stays the same (thanks to CroniX-Business, #681; windrush50, #680; N8-Yue, #629)
- Android Auto follows more of your settings: chevrons, route glow, the other routes' colour, street lamps and traffic light size match your phone
- Clearer route line: bends and roundabouts are smooth curves, the line fills the street close in, 3D buildings right beside it turn see-through, and road names no longer sit on top of it
- Calmer map: fewer icons in cities and on a route, with petrol stations, chargers, food, groceries and car parks in their own colours. Traffic lights and street lamps no longer pile up when you zoom out
- Nicer light and weather: softer shadows by day, darker nights with gentle moonlight, a proper dawn, and rain that looks like rain. Lakes, rivers and the coast have a soft edge
- Electric cars, better battery estimate: it now allows for motorway speed, cold weather and hills, and says "on arrival" so it's clear it isn't a live reading from the car (thanks to notz, #659)
- Electric cars, next trip's battery: the level estimated for your arrival becomes the starting level for your next trip. You can still change it (thanks to Dixet, #675)
- Toll-free routes: with your API key, a route without tolls is offered next to the normal one when it's worth taking (thanks to andretiagogr, #611)
- No GPS signal: in a car park or garage the map now says when the signal is gone, and no longer jumps to a rough guess streets away
- Street lamps stay in towns: out in the countryside the app no longer guesses street lamps along every road (thanks to TheHairforce, #633)
- Upright screens: Re-centre has its own button, and the row with Home and Work slides to your other saved places
- Hill shading: lakes and the sea stay flat, the shades are softer at night, and it downloads less (thanks to notz, #701)
- Deleting saved routes: every route in your Saved list now has an X to remove it (thanks to fjunakovic, #642)
- Offline maps update more safely: a new one downloads by itself only once all of it is online and there's room for it, and on a phone's hotspot the app asks first. England & Wales has been brought up to date
- Tidier map themes: Faded, Grey, Arctic, Pastel, Neon, Forest and Sepia are gone. If you used one, you get the closest one that's left. Custom themes you made keep their colours
- What's new: after an update this card lists every change since your last version, with no signal needed. Tap a change to read all of it
- More private: OpenStreetMap look-ups no longer use a server run by Mail.ru in Russia
- Weather in the Google Play version: it now comes from MET Norway through our own server, so the weather service never sees your phone. The chance of rain is only shown in countries where MET Norway gives one
- More private on Google Play: the free version no longer contacts the Horizon key server when it starts
- Clearer Horizon Maps Plus screen (Google Play version): it shows what Plus adds and what's always free, and the prices fit on screen in landscape
- Speed limits with no API key: the limit now changes as you pass the sign, and stays the same each time you drive a road. The app fetches just the roads around you and ahead, a few KB at a time, and keeps them, instead of asking a busy server as you go
- Classic look: the screen has less to work out with each GPS position while you drive
- Route settings that need an API key (eco routes, a route without tolls, tolls by country, faster routes) now say so when there isn't one
- Translations: 90 phrases that still showed in English (saved routes, speed limit alerts, voice, turn card and own-arrow settings) are now in all the app's languages
- Warnings match with no route too: with the Horizon look, speed cameras, driver reports and other warnings are now the same coloured strip whether or not you're on a route (across the top of the search card, or a card of its own on wide screens and Android Auto), and a camera's shows how far away it is
- Average speed checks easier to read: the limit, your average and the speed to keep to are bigger on the turn card
- Clearer map icons: speed bumps use your country's own warning sign (a red triangle or a yellow diamond), traffic lights are a little bigger, and your destination and parked car have new pins to match the report ones
- Clearer cards on other routes: the cards on the map saying how much quicker or slower another route is have a new look with bigger writing and a coloured badge, and the one you've tapped is outlined in yellow
- Easier menus and pop-ups: bigger Switch and Keep buttons when a faster route is found, bigger buttons for moving and removing stops, and Map options uses the whole width of a wide screen, with Fuel, Food and Parking beside Toilets
- More 3D buildings in Great Britain and Lithuania: villages and estates in Britain that were mostly empty now have their houses, and Lithuania has more farms and houses, from each country's own open map (they arrive over a day or so)
- Speed cameras: they show straight away everywhere, with no area downloaded and no signal, from a small list of the world's cameras that updates itself
- Speed cameras on your route: they now show on the route overview and however far you zoom out, like the traffic lights
- Other routes without a key: a new trip now offers up to two other ways to go, such as a shorter one, next to the fastest. Trips over about 90 miles, or with stops, still show one.
- Other routes easier to see: in light mode the other ways to go are now dark grey with a white edge, instead of a pale grey that got lost among the roads. Dark mode, and any colour you picked yourself, stay as they were.

### Fixed
- Android Auto arrow keeping up: on a route, the arrow no longer falls behind the car and then jumps forward (thanks to SonicBjork, #530)
- Android Auto cards: a place's card is no longer hidden behind the trip card, warnings are no longer squeezed on a narrow split screen, and short screens show as many car parks as fit (thanks to Dotancom, #618)
- Car data: the switch for using the car's speed, battery level and position can be switched off again (thanks to Penfold64, #666)
- Quickest route: with Prefer simpler routes and Prefer main roads both off, the quickest route is now always chosen first (thanks to fm4547379-create, #656)
- Closed lanes and exits: a closed lane, slip road or opposite side of a motorway no longer counts as your road being closed, so you're not sent off the motorway (thanks to andi73-t900, #704)
- Lane advice matches the lane picture: the text could name different lanes from the picture, and a lane about to end is no longer picked for an exit on the other side (thanks to Dixet, #714)
- Speed limit change sign: the round sign where the limit changes is back, also on offline routes (thanks to SonicBjork, #702)
- Traffic lights and cameras on the right side: they now stand on the right of the road in countries that drive on the right (thanks to desko1973, #684)
- Clean air zone list: each zone shows once, in your language (thanks to desko1973, #634)
- Nearest shop first: when a search only finds places far away, the app looks again near you (thanks to Jazz30-06, #709)
- Route strip after a wrong turn: it no longer jumps back to the start when the route is planned again (thanks to yurividal, #638)
- Walking back to your car: the walk no longer ends a minute after you set off (thanks to Penfold64, #683)
- Reports from other drivers: they show up within a minute or two instead of up to seven, and a report made with no signal is sent once it's back
- Your position: the arrow keeps to the road better with no route, and the map finds you again when you come back to the app after a while
- Sharp left and right arrows, and U-turn lanes, are drawn clearly
- Avoid tolls only in: choosing countries to avoid tolls in now works with online routes
- Smaller fixes: slow, older search answers no longer pop up after you've moved on, closing the keyboard takes you back to the map, busy servers no longer leave gaps in a downloaded area, and messages are clearer when a route can't be planned
- Avoiding tolls, ferries, car trains and unpaved roads: these choices now also work on routes made without an API key or without signal, where they did nothing before
- Closures and roadworks after a bad start: if there was no signal when the app first looked for them, they stayed away until the app was restarted. It now keeps trying
- Android Auto, plugged in and out many times: each connection left some memory in use behind it. It is now given back
- Landmarks, shadows and seasonal decorations after switching between the phone and Android Auto: the map could stop taking changes to them until the app was restarted
- Android 8: the app no longer closes when the voice is set to come out of the phone's speaker and to play like the chimes
- Speed bump warnings: they come about six seconds before the bump, show a speed bump sign instead of only a chime, and a road full of bumps gives one warning ("Speed bumps for 400 yd") instead of one after another. Stop signs now show on screen as well as chime
- Offline routes to a car-free square or shopping street: the route now goes to the nearest street you can drive to, instead of failing
- Other routes: the list shows how many minutes faster or slower each route is in full, instead of cutting the words off
- Weather advice: shown in your language, with a picture that matches the weather
- Cards on other routes: they now stand a little way along their own line instead of right at the junction, and two never sit on top of each other
- Trees stay put: 3D trees no longer vanish and come back beside where they were as you move, turn or tilt the map, and their snow, lights and presents line up with them

## 1.0.1202 — 7 Dec 2026

### New
- Keep my zoom while driving: a new switch in Settings > Map style (off by default). On, the zoom you choose with pinch, + or − stays while you drive, and Re-centre only puts the car back in the middle instead of resetting the zoom (thanks to mrumruf, #623)
- Albanian: Shqip is now a language you can choose in Settings, with the core wording (turn instructions, the main screens, alerts, distances); anything not translated yet shows in English, and it's chosen by itself on an Albanian phone (thanks to rasp8957, #614)
- Settings preview of the cards: Turn card & lanes, Screen & sizes and Android Auto now show a small copy of your screen with an example turn: the real turn card, speedometer (with the ring, big sign and clock if you use them), map buttons and road name, and the trip card, at their true size and place on the screen, as you set them, so every size slider shows its change. It stays at the top while you scroll the settings, in landscape too, and each change shows straight away, with no demo drive needed (thanks to ole1993 on Reddit)
- Reports from other drivers: police, crashes, hazards, broken-down cars, mobile cameras, roadworks and closed roads reported by other Horizon drivers now show on your map, and you're warned out loud and on screen as you come up to one on your side of the road. Tap Still there or Gone (big buttons, on the head unit and Android Auto too) to keep a report going or clear it. Reports fade by themselves after a while, and a green tick marks ones another driver has confirmed. Only reports round you and along your route ahead are fetched, and the last ones are kept for when there's no signal. The first time you report something, the app asks whether to share your reports; you can change that, hide police or mobile camera reports, or turn the whole thing off in Settings > Alerts > Reports from other drivers. No name, account, route or speed is ever sent: just the report and a random ID you can renew
- Roadworks and Road closed reports: two new buttons in the report panel, on the phone, the head unit and Android Auto
- Horizon app theme: a new look you can pick in Settings > Screen > App theme, modelled on Mapbox's navigation demo, by day and by night. Flat near-black panels by night and white ones by day; a turn card with a big distance and a smaller unit, in your Turn card colour (matching road signs unless you've picked another, and Blue is now one of the choices); map buttons, the close buttons and the search box as rounded squares, each map button (zoom too) on its own, with a compass needle and a solid orange Report button; the speed limit sign on top of a block with your speed; End as a red square on the trip card; your places as solid coloured squares. The map itself looks the same as in Classic. It covers the map screen, pop-ups, settings, setup and Android Auto. Classic stays the default

### Improved
- Road signs on warnings: the school warning now shows two children and the speed bump warning a hump, and the warning switches in Settings > Alerts (cameras, average speed, wrong way, speed bumps, bends, schools, level crossings and stop signs) show the sign you will see on the map (thanks to desko1973, #621)
- Online lookups: routes, searches, weather, fuel prices and the Met Office now share one careful way of connecting, so a bad signal no longer leaves connections hanging open, and the problem report now says why a lookup failed (thanks to CroniX-Business, #571)
- Route line colour: pick the colour of your route on the map in Settings > Route line (blue, pink, orange, green, purple, red, yellow or white), without needing Custom colours (thanks to mrumruf, #623)
- Offline maps: each downloaded area now says Up to date when nothing newer has been published, and shows Update only when there is newer map data (thanks to desko1973, #610)
- Feedback and Request a language: the same big buttons as the app's other pop-ups. The reports note in Settings now points to the orange Report button on the map
- A clearer map on a head unit or a phone held sideways: with no route, a slightly longer search bar sits on its own at the top with the weather under it, and your saved places run along the bottom as slim buttons (Home, Work and your starred places with their drive time, green when clear or orange with hold-ups, or how far away they are until it comes in, then saved routes and Add). Tap the search bar or its arrow for a panel with Fuel, Food, Coffee and Parking, notices and your recent places; moving the map or driving off puts it away again
- Android Auto matches the app: with no route, the search bar, Home and Work and the round buttons sit together in one panel, no bigger than before, and Home and Work show their drive time in green when the road is clear or orange when there are hold-ups. Search, Stops and Settings have the same rounded corners as the app, a round close button and places as tiles with a Go button, and small writing is a little bigger. The trip card is the same size as before
- The cards on the map (trip card, average speed check, planned trip, map updates, the suggestion and resume cards, recent places and search results) now have the same rounded corners as the turn card, and the green suggestion cards have one soft shadow like the rest
- Settings, setup and what's new match the rest of the app: bigger titles and a taller search box in Settings, taller rows with bigger writing, readable section headings, cards without outlines, and setup's Next as a big button across the bottom with Back under it
- Pop-ups look the same everywhere: the same rounded corners as the panels, a picture at the top, a bigger title, and the main action as a big button across the bottom with Cancel under it (Add a place, Set Home and Work, Arrive by, Save this route, the Mapbox key and others)
- A cleaner bottom panel on an upright phone: only the panel itself has a shadow now, with everything inside it flat on a light grey, so it no longer looks like cards piled on a card. Home and Work show the traffic on their own tiles (green when it's clear, orange with the delay), so the separate Traffic now box and the matching suggestion are gone. Fuel, Food… are round buttons with their names under them, recent places each have a Go button, and pulling the panel up moves the map buttons and speed sign out of the way instead of the speed sign landing on the zoom buttons
- Easier to read and tap: panels are now solid by default instead of see-through, so writing stands out over a busy map (Settings > Glass panels brings the see-through look back). The smallest writing on the map screen and its panels is a little bigger, and on a head unit the map buttons start bigger, about 72 across (Settings > Button size changes it; a size you've already set is kept)
- Fuel on the way: on a route, the list of petrol stations (and other places) ahead can be sorted by Least detour, shows the minutes each one adds in bigger writing (green when it's barely out of the way), and each has its own Add button. The Fuel button on the trip sheet opens it with the least detour first
- Quicker to get going: each search result has its own Go button, and in Other routes each way has a Switch button, so you no longer have to tap a route twice to switch to it (on Android Auto it's still tap, then tap again)
- A clearer map screen: the weather shows just under the search bar (on a screen held sideways or a head unit, in the bottom corner away from the speed sign). Sideways, Home, Work and the Fuel, Food… buttons are slimmer so they no longer cover half the map. Home and Work are bigger, with the drive time in blue, and the Fuel, Food, Parking… buttons now have their names under them. Re-centre sits with the zoom buttons once you've moved the map. On a route, the trip sheet has four big buttons of the same size: Fuel (petrol stations on your route), Add stop, Sound (it says in words whether it's on, alerts only or muted) and End
- One look for the panels: Map options, the route choice, the place card, the report menu, Add a stop, the nearby list and See all locations now share the same rounded corners, spacing and header, with the title in the same size and the same round close button in the same place, so the app feels made as one. The routes in the route choice are now tiles, with yours edged in blue
- Report button and menu: reporting now has its own button under the zoom buttons, apart from the others as in Google Maps: an orange warning triangle with a plus, on a button with an orange edge. It opens a new, bigger menu, "What do you see?", with the road you're on and big round buttons in the same colours and pictures as the pins on the map; on a head unit it opens in the middle of the screen. Settings > Map buttons > Report still hides the button
- New report icons: reports and incidents on the map are now bold coloured pins, half as big again as the old icons, a different colour and picture for each type (blue police shield, red crash, yellow hazard, orange broken-down car, purple mobile camera, pink queue, orange cone for roadworks, red no-entry for closed roads), so you can tell them apart at a glance
- UK postcodes with no signal: the downloaded UK areas (England & Wales, Great Britain, England, Scotland, Wales and the English counties) now have every postcode in England, Scotland and Wales, about 1.7 million, from Ordnance Survey instead of the few that OpenStreetMap has. Type a whole postcode with or without the space, in any case ("so17 1bj"), the start of one ("SO17 1") for the nearest few, a district on its own ("SO17") to go to its middle, or a house number and postcode ("12 SO17 1BJ") to go to that house when the offline address list has it. The pin is the middle of the postcode (about 15 homes), not the exact house, and the result says so. Areas you've already downloaded get the new postcodes as a small update once their area has been rebuilt (only the postcode file is downloaded). Settings > About & backup > Map and postcode data shows where the data comes from
- Postcodes with no signal in other countries too: a postcode typed in any downloaded area ("75001", "1012 AB", "90210", "K1A 0B1", "00-950") is now found in that area's offline postcode list, with or without the space, and the start of one ("1012") gives the nearest few. These lists come from OpenStreetMap, so how complete they are depends on the country: very good in the Netherlands, patchy in Canada and Ireland. Works with the areas you already have, nothing to download again
- US ZIP codes with no signal: the downloaded US states now have every ZIP code, about 34 000 across the country, from the US Census Bureau, instead of only the ones mapped in OpenStreetMap. Type a ZIP code ("90210"), the start of one ("9021") for the nearest few, or a ZIP+4 ("90210-1234"). The pin is the middle of the ZIP code's area. ZIP codes used only for PO boxes aren't in the Census list, so those still come from OpenStreetMap where it has them. Areas you've already downloaded get them as a small update once their area has been rebuilt
- Belisha beacons: the 3D beacons are about six times as big at driving zoom (but not as tall, so they no longer tower over the street) and grow as you zoom out, so they're easy to see, and a new switch, Settings > On your route > 3D Belisha beacons, brings back the flat pictures if you prefer them (thanks to karthikeyansr-lgtm, #605)
- Moonlight on the TomTom and OpenStreetMap maps: Moonlight at night and Moon strength (Settings > Light & 3D) now work there too. A pale blue light from the moon lights one side of each building and casts long soft shadows, with the night colours kept as they are
- A route without tolls now works with TomTom routes too: when the fastest TomTom route uses toll roads, the route choice also offers a "No tolls" route, with how much longer it takes, and marks the routes that have tolls, as it already did with Mapbox. Switch it off under Settings › Routes › Avoid › Offer a route without tolls

### Fixed
- Lines under the turn card: the road works, speed camera and other lines under the turn card now take the card's colour, so a blue card no longer has a green strip (thanks to TheHairforce, #616)
- Roundabout picture: the roads drawn round the roundabout on the turn card are now the real ones, so the exit you take lines up with its number (thanks to desko1973, #613)
- Motorway exits with TomTom routes: the turn card arrow now points to the side of the exit instead of straight on (thanks to TheHairforce, #617)
- At home: the Home marker no longer sits under your arrow and road name while you're there (the same for Work and your starred places, within about 100 m). It comes back as you drive off
- Petrol stations, chargers and car parks: tapping their round icons on the map now opens the place card, as other places do, with the price of your fuel where the app can get it (the UK with Fuel Finder, and France, Austria, Italy, Spain, Germany and parts of Australia) and a charger's plugs or a car park's details from OpenStreetMap
- Speed cameras zoomed out: the camera signs showed over whole counties when zoomed right out, covering the map. They now show from town level in, like the other road signs
- Settings kept jumping: changing Text and button size or Text size made the page jump up or down, so you lost your place. It now stays where you were
- Moonlight at night: with "Sun in its real place" on, Moonlight did nothing while the real moon was down (most evenings around a new moon). Now there's always a moon with Moonlight on: from where the real one is when it's up, otherwise a low moon in the south-west

## 1.0.1171 — 6 Dec 2026

### New
- Box junctions: yellow box junctions on your route now show on the map as a small yellow criss-cross badge when you're zoomed in, like the STOP and Give Way signs. They come from OpenStreetMap, so only mapped ones show, and only when online. Switched with Settings > On your route > Stop signs (thanks to karthikeyansr-lgtm, #603)
- Night looks like dusk: a new switch in Settings > Day and night keeps the map in the softer evening light at night instead of going fully dark, on both the Mapbox and TomTom maps. Off to start with.

### Improved
- Belisha beacons: now real 3D models, a black and white pole with an amber globe on each kerb of a zebra crossing, like the map's own lamp posts, instead of flat pictures (the flat ones come back if the map can't load the model).
- TomTom map: a softer, cleaner look closer to TomTom's own maps. Soft, even light with buildings gently shaded at their base, no dark building outlines, far buildings fading out sooner instead of turning into jagged slivers when tilted, and place icons (schools, parks, car parks) shown as on the Mapbox map. Different areas now have their own colours, as on the Mapbox map: parks green, woods a deeper green, schools sand, hospitals pink and car parks grey, instead of everything the same grey. With the Horizon colours, the colours follow the Mapbox map's: a light ground, warm beige buildings, blue-grey roads with darker main roads and soft yellow motorways, clear green parks and fresher water; at night a deep navy ground, slate buildings and lighter roads, with a faint warm glow low on the buildings on Full detail, and the route a deeper blue with a white edge by day. Other colour themes and Custom colours keep their colours but get the new light and shading. On Full map detail, buildings also cast shadows from the sun; the Shadows and Sun in its real place switches (Settings > Light & 3D) now show with the TomTom map too, so shadows can be turned off on a slow head unit. The Mapbox map is unchanged.
- TomTom map, as on the Mapbox map: on Full detail the route now shows faintly through 3D buildings that stand in front of it (with Route ribbon on), and shop and place icons rest while you're driving and come back when you stop, so there's less for the head unit to draw on the move.
- OpenStreetMap map: now looks like the TomTom and Mapbox maps. The same colours (warm beige buildings, blue-grey roads with darker main roads and soft yellow motorways, greener parks and darker woods, sand schools and pink hospitals; a navy ground and slate buildings at night), the same soft light and shading on buildings, with shadows and a faint night glow on Full detail, the route showing faintly through buildings, and shop and place icons resting while you drive. The Shadows and Sun in its real place switches (Settings > Light & 3D) now show with it too. Other colour themes and Custom colours keep their colours.
- Search as a button now works on Android Auto too (Settings > Places & trips): with no route, a small round search button in the corner instead of the search bar and the buttons under it, and it stays when the other buttons fold away (thanks to usamac, #586)
- Offline map downloads carry on while the app is in the background or the screen is off, with the progress in a notification, so a big map no longer stops when you leave the page (thanks to Eckengucker88, #599)
- Driver's display turn card: it now has the same colour as the main screen's turn card (Settings > Map look > Turn card colour, or the road signs' colours), and its arrow is the same notched arrow picture as the main card's, on the card's colour, not a plain text arrow on a darker square (thanks to zoidbergdk, #602)
- Driver's display: at a roundabout the turn card now says which exit to take ("Take exit 2"), not just the arrow (thanks to joel941703-hash, #587)
- Android Auto turn card: the "Then" arrow is bigger, so it's easy to see on a small head unit, and follows the Android Auto Turn arrow size setting (thanks to fahadfadi, #589)
- Turn card: a road that has only a number (E6, Rv 22, 169) now shows it in a rectangle, as road numbers look on the map (thanks to desko1973, #598)
- Speed limit with no route: the roads round you are looked up over a wider area, so a slow server is less likely to leave the next stretch unknown and the sign changing late (thanks to bigmini-89, #600)
- Walking and cycling routes: planned on your phone from the downloaded map when you have one, so they work with no signal and no longer wait on an online service (Plus, or when no keys are set up); the online services are still the backup.

### Fixed
- School warning: a Give Way sign next to the route could set off a "School ahead" warning during school times. Only real schools warn now
- Traffic lights outside the downloaded map: a stretch of route that ran past the edge of the downloaded area was taken from the downloaded files only, so the lights stopped at its edge. Such a stretch is now searched online, with the downloaded lights added (thanks to zoidbergdk, #601)
- Lane guidance on a wide screen with the lane close-up picture: the turn card no longer shows its own lane strip as well, so there is one lane picture instead of two one after the other (thanks to desko1973, #597)
- OpenStreetMap map at dusk and dawn: the screen went dark with the evening light but the map stayed in its day colours. It now has its own evening look, as the TomTom map does, then night (and Night looks like dusk works with it).
- TomTom map at dusk and dawn: the screen went dark with the evening light but the TomTom map stayed in its day colours. It now switches to its own evening look, a lighter, slightly violet version of the night colours, then to night.
- Roundabout exit arrow: on the turn card it now points the way the route line leaves the roundabout, not the way the exit road happens to point at the junction, so it matches the route shown on the map (Mapbox routes; thanks to fahadfadi, #589).
- Turn card: the small arrow for the turn after the next now follows the Turn arrow size setting and is a little bigger by default, on the phone, head unit and Android Auto (thanks to fahadfadi, #589).
- Petrol, charger and car park icons on a head unit: they came out far bigger than on a phone; they now follow the screen's size setting like the other signs on the map.
- Belisha beacons: crossings close together (both sides of a junction or a dual carriageway) no longer pile up five or six poles; one pair is shown for the group.

## 1.0.1154 — 4 Dec 2026

### Improved
- A place's card and choosing a route, tidied up: the place's card says what and where the place is, how far and when you'd arrive, with Go as the big button and Save, Share and Start here as small buttons, and the map moves so you and the place both show above it. Choosing a route is one solid panel: the routes as rows (two the same are shown once), Leave and Stop as two small buttons that open their choices, and a ⋯ button with Favourite, Set as home or work, Save route, Send to car, Fly over route and Demo, each with its name. The countdown waits while one of these is open
- Places nearby on the map: tapping Fuel, Food, Coffee, Parking or Toilets now zooms the map out to show you and the places found as numbered pins, with the list numbered to match. Tap a row to see its pin (tap again to go), or tap a pin to find its row. On an upright phone the list is in the bottom panel; on a route the pins show but the map keeps following you. Closing the list puts the map back on you
- Petrol stations, chargers and car parks: shown on the map as clear round icons that stay on while you drive (the map's other place labels still rest while moving), on the phone, head unit and Android Auto, and from a little further out than the map's own labels, at about twice the size so they're easy to see. Choose which in Settings > On the map > Places on the map; car parks are off to start with (thanks to desko1973, #577)
- Saved places when zoomed out: Home, Work and your starred places now stay on the map when you zoom out to a region view, as small icons without names (where they sit close together, some give way, Home and Work first). The names come back as you zoom in (thanks to lifeofmikey1 on Reddit)
- Compass with no route: on a phone, standing or walking slowly with no route, the arrow and the map turn with the phone's compass so they show the way you face. It waits until you haven't driven for 10 minutes, as a compass is unreliable in a car
- Walking and cycling: directions and the voice carry on with the phone in your pocket or another app open, and going to another app keeps the small picture-in-picture window with the next turn, as on a drive. The arrow turns with the phone's compass when you walk slowly or stand still, so it points the way you face. On a bike the voice also tells you about a turn about 200 m ahead, not only just before it. The bottom card shows when you'll arrive
- Road name: a new choice in Settings > While driving, "Where the road name goes", puts it under your arrow (as now), in a steady pill at the bottom of the screen, or turns it off. The old switch only covered the pill at the bottom, so the name under your arrow stayed when you turned it off (thanks to marcpapi-dotcom, #582)
- Lane guidance: the big lane picture on the turn card is now a road picture: the road ahead in perspective with the arrows painted on it and the lane you need lit. It's smaller than the old picture and in proportion on any screen (its height goes with the card's width), follows your Turn card height setting and sits lower on a short screen. The junction close-up uses it too. Classic strip is still there in Settings > Turn card > Lane guidance style (thanks to karthikeyansr-lgtm, #575)
- Close road view: a new switch in Settings > Lanes and junctions keeps the map close behind you with the lane markings showing the whole way, not just near junctions. It eases back out a little at motorway speeds so you can still see ahead. Off unless you turn it on (thanks to karthikeyansr-lgtm, #573)
- Your arrow: a quarter smaller by default on phones, head units and Android Auto, as it looked too big. If you set your own Arrow size it stays as you set it
- Driver's display: the turn card now looks like the main screen's (green, with the arrow, the distance and the road, and the time left, distance and arrival underneath), and you can move it up or down so your car's own pictures don't cover it: Android Auto settings > Driver's display card. The driver's display also shows the same map and colours as the main car screen, kept flat, in the same day or night light. Switch Same look on the driver's display off for Mapbox's plainer map, which is lighter for the phone (thanks to zoidbergdk, #566)
- Walk or cycle to any place: the route choice now has Walk and Cycle buttons beside Start. Tap one and it grows into the start bar, and the walking or cycling route shows on the map in blue with its time and distance. It starts when you tap it, with no countdown. A place's card has Walk and Cycle buttons too, with about how long each takes. On the way the voice says each turn as you come to it (switch this off in Settings > Sound & voice > Walking and cycling directions), and the screen stays on. No key is needed: without a Mapbox or TomTom key (or if they can't find a way) the route comes from OpenStreetMap's free walking and cycling services, which are sent where you are and where you're going. On the phone only: head units and Android Auto keep Start navigation as before
- Walking: the turn card also shows the turn after next when it comes soon after ("Then ↰ in 80 ft"), the time left follows your own walking pace once you have walked a couple of minutes, the map is flatter so the streets and your line are easier to read, the turn card is green with white writing (like the driving one) so it stands out from the map, and End is red
- Police warnings: a new switch in Settings > Alerts > Hazards turns off the warning line and voice for police directing traffic. They still show on the map (thanks to desko1973, #569)
- Languages other than English: the app now loads only the language you use instead of all 47, so it uses less memory and opens faster on slower head units (thanks to CroniX-Business, #570)
- Road name: the town or district now goes on a second, smaller line under the street name, so long street names aren't cut short. A new switch, Settings > Screen & sizes > Full turn card when the turn is far off, keeps the full two-line turn card (distance and exit on top, road underneath) the whole way instead of one slim line (thanks to desko1973, #574)

### Fixed
- Voice search on the car screen: the delay after saying a place is shorter. The microphone now decides you've finished after a shorter pause, and when a search has to be asked again beyond your search country, the first results show straight away instead of waiting for the second round (thanks to nonoclub, #584)
- Zoomed-out map: road closures, roadworks and warnings now appear only from about city-street view, and number-plate camera badges from closer in, so a wide map isn't covered in them
- Driver's display (the map behind the steering wheel): with no Mapbox token (the free version, or none entered), it was left blank. It now shows the OpenStreetMap map, as the main screen does (thanks to Venus1504, #583)
- Walking and cycling: the speed limit sign no longer shows, peeking out from under the walk's bottom card
- Road name: with the 3D car, the road name now sits below the car instead of over its back half (thanks to marcpapi-dotcom, #582)
- Android Auto: choosing another route no longer puts you hundreds of metres ahead on it for a moment, with the directions to match; it carries on from where you are (thanks to Mikrz, #580)
- Search: when you type a street and a town ("Beogradska 43, Novi Banovci"), results that name that town now come first, so a village with a similar name isn't offered in its place (thanks to smajser, #581)
- Clean air zones: if the download fails the first time, the app tries once more by itself, and tapping Update while it is already downloading waits for that download instead of showing nothing (thanks to desko1973, #568)
- Brazilian Portuguese: phrases translated by hand for Brazil are shown again, instead of being replaced by ones converted from European Portuguese (thanks to CroniX-Business, #570)
- Roundabouts: the arrow on the turn card no longer runs into the other exits or the road you come in on. It points in clean steps (left, half-left, straight on and so on) (thanks to karthikeyansr-lgtm, #578)
- Traffic lights and Belisha beacons: the map's street names are no longer drawn over them, and the road name under your arrow now also steps aside for the flat traffic light and beacon badges, not only the 3D lights (thanks to karthikeyansr-lgtm, #567)
- Driver's display: road names and numbers are no longer hidden under the route line, and the map's edges (the white edges of the buildings especially) are smoothed instead of jagged. Road names also stay on top of the route on the TomTom and OpenStreetMap maps and the Lightest map detail (thanks to zoidbergdk, #566)
- Walking: the walk line is blue (it was the pink of a GPX track), the search bar is hidden while you walk like it is on a route so the turn card no longer sits on top of it, and the Re-centre button now sits above the card at the bottom instead of under it. It only shows when you have moved or zoomed the map away, and tapping it keeps the walk's close zoom

## 1.0.1130 — 3 Dec 2026

### Improved
- Speed limits: choose where they come from in Settings > Screen & sizes > Speed display > Speed limit source. Auto works as before; pick Mapbox or TomTom to use that one whether or not you're following a route, so the sign no longer changes when you start navigating. Where it has no limit for the road, OpenStreetMap fills in. The Google Play edition offers Auto and TomTom (thanks to marcpapi-dotcom, #527, #562)
- Day and night: a new Dusk choice keeps the map in the soft evening light all the time, with the cards dark to match. It's in Settings > Map > Day and night, and in the car screen's own Day and night setting (thanks to karthikeyansr-lgtm, #559)
- Your places: when you import from Google Maps you now choose where the places go: straight into Your places, a Google Maps folder, or a folder you name. Each folder also has an Ungroup button that takes its places out and keeps them (thanks to usamac, #542)
- Road name: optionally show the town or district after the street name under your arrow, for streets that run through more than one town. It is left off while it can't be checked, so it never shows the wrong town. Switch it on in Settings > While driving; it needs your Mapbox key (thanks to desko1973, #513)
- Cameras: red-light cameras mapped on OpenStreetMap (either way they can be mapped there) now get warnings ("Red-light camera ahead") and a red camera badge with a small traffic light on it, so you can tell them from speed cameras (thanks to scaccale-blip, #529)
- Android Auto: traffic lights and the faster-route cards on the map are about 30% larger, so they are easier to read (thanks to Dotancom, #517)
- Screen & sizes and Android Auto settings: a small picture of the screen stays at the top and changes as you move the card and speedometer sizes and positions (thanks to desko1973, #533, #534)

### Fixed
- Android Auto: in full screen, Android Auto's own zoom and re-centre buttons should come back again when you turn a car's rotary knob or tap the map, instead of staying hidden after a few seconds (thanks to corocota1975 and joebGer19, #521, #455)
- Day / night: in Auto, the screen's cards, search bar and buttons now go dark together with the map in the dusk and dawn light, instead of staying white on a dark map. On head units, Auto also switches to day about 45 minutes after sunrise and to night a few minutes after sunset (thanks to Dixet, #523)
- Google Maps import: places from the newer Google export (which keeps the name and position in a different place in the file) are now found and imported. Places the file has no position for are left out, instead of being put in the wrong spot (thanks to Lifeofmikey, #545)
- Driver's display: the map behind the steering wheel now follows the same day / night as the main car screen (including your Day, Night, phone or sun setting), instead of staying dark all day (thanks to joel941703-hash, #553, #524)
- Faster route on Android Auto: when the voice says a faster route is available, the car screen now shows the Switch and Keep buttons too (thanks to zaheerhakim, #525)
- Trip card on Android Auto: the time, arrival and distance no longer run into each other (thanks to choquettecarl-cmd, #507)
- Trip card on Android Auto: time left, arrival time and distance keep a clear gap between them on every screen size (#554)
- Settings: the screen now fills the whole display, behind the camera notch, instead of leaving a black bar (thanks to karthikeyansr-lgtm, #519)
- Road name: it steps out of the way when the lane sign or a traffic light is drawn over it (thanks to karthikeyansr-lgtm, #557)
- Android Auto: on cars whose GPS sends no speed, your arrow no longer falls behind you while following a route, and the speedometer shows your speed instead of 0. Problem reports now say how the car sends its position (thanks to SonicBjork and ajg0001, #530, #531)
- Fly over route: the phone's screen no longer switches off part way through the flight (thanks to karthikeyansr-lgtm, #560)
- Speedometer: with a larger text size, the speed and km/h no longer spill out of the circle. Make the speedometer bigger with its own size setting instead (thanks to Dotancom, #517)

## 1.0.1117 — 1 Dec 2026

- Small fixes and improvements

## 1.0.1116 — 1 Dec 2026

### Improved
- Google Play edition on Android Auto: search, settings, stops and reports now open Android Auto's own screens, and a Search button joins the row of buttons, so the car map shows only the map and driving information, as Google asks
- Pop-ups: your arrow no longer slides sideways towards a warning pop-up (such as a traffic jam) on a portrait head unit; it just moves up clear of it
- Smoother driving: the turn card and lane checks do less work several times a second, which helps slower head units
- Location pop-up: if your phone's location is switched off when the app opens, it now asks whether to turn it on and takes you to the right settings page (thanks to the reporter, #520)
- Turn card: the distance and the exit number (roundabout exit, motorway junction) are on the top line, and the road number and street on the line below (thanks to the reporter, #511)
- Traffic light size: a new setting under Settings › On your route makes the traffic lights on the map smaller or bigger (thanks to the reporter, #496)
- Time left: a traffic jam that was already in the route's time is no longer added a second time as an incident, which could make the arrival time far too late (thanks to the reporter, #514)
- Auto day/night: when your unit doesn't switch its own mode, the app now waits about 25 minutes after sunrise before going to day, closer to when the car's own screens do (thanks to the reporter, #523)
- Charging and fuel stop suggestion: the box in the route overview is no longer far too tall, and the Add stop button stays visible (thanks to the reporter, #538)
- Belisha beacons: only zebra crossings in Britain and Ireland get beacons now. Before, an English (UK) phone abroad, or any marked crossing in Britain, could show them everywhere (thanks to the reporter, #506)
- Pedestrian crossings on the map only show within about 500 m ahead on a route, instead of from 2 km away (thanks to the reporter, #510)
- Sort favourites: your choice of Nearest or A–Z is remembered (thanks to the reporter, #539)
- Polish: the "arrival" label on the trip card is translated (and in every other language too) (thanks to the reporter, #536)
- Roundabouts: the roundabout symbol stays on the turn card until you leave the roundabout (thanks to the reporter, #512)
- Simpler car screen on Google Play: the Google Play edition now shows only the map and driving information on the Android Auto screen, as Google asks. The fuel and charging costs, weather on the route, advice for the conditions, fuel prices on places and the Demo button are no longer drawn there. They are all still on your phone, and the GitHub edition is unchanged

## 1.0.1109 — 29 Nov 2026

### Improved
- The map follows your keys and is never blank: left on automatic, it is Mapbox's map when a Mapbox token is entered (whatever other key there is), TomTom's map when there is only a TomTom key, and OpenStreetMap's, which needs no key, when there is neither. Adding a Mapbox token switches the map to Mapbox's straight away, and a map you picked yourself is used while its key is there

## 1.0.1107 — 29 Nov 2026

- Small fixes and improvements

## 1.0.1106 — 29 Nov 2026

- Small fixes and improvements

## 1.0.1105 — 29 Nov 2026

### Improved
- Settings are easier to find: a new Basics page comes first, with Language and Units (miles or km, clock, temperature, driving side) and shortcuts to Day and night, Sound & voice, Offline maps, Keys & accounts and Android Auto. Satellite now sits with the map options, Turn card colour with the turn card, and the Map buttons with the other on-map options. Sound & voice has the voice fixes together under "Voice not working?", Android Auto starts with "Setting it up", Performance has a "Slow head unit? Try these" shortcut group, and each part of the settings list now has its own colour. Searching for "miles", "km" or "mph" now finds the distance setting
- Night brightness: it now starts a little brighter, and the slider's 100% is that new normal night light (what used to be 80%), so the slider goes from 40% to 250%. If you had set your own night brightness, the map looks exactly as it did; only the percentage shown for it is different (Settings › Light & 3D, the map's brightness control and the custom colours)

### Fixed
- Demo drive time left and arrival time: when you skip ahead or play at 2x or 4x, the time left now follows the distance left straight away instead of lagging behind by minutes (it said 7 minutes with 0.3 miles to go)
- Speed limit changing late on the car screen: on Android Auto the new limit is now looked for further ahead (about 1.5 to 3 seconds at your speed, up to 45 m), so the sign changes as you reach the new limit instead of after it (thanks to timblr1989, #494)

## 1.0.1100 — 29 Nov 2026

### Fixed
- A phone that runs hot stops starting with the heavy drawing: if the phone reaches "severe" heat once, or "moderate" on three different days, the app counts it as a weaker device from the next start, so Moonlight at night, Sun in its real place, rain and snow, shadows and the other extras stop starting on. Anything you have set yourself is kept (thanks to Dotancom, #489)
- Roundabout picture in the "Then at the roundabout…" line pointed the wrong way: the small picture for a roundabout coming straight after a turn was drawn from the general left/right/ahead of the manoeuvre. It now points where that exit really leaves the roundabout, as the big arrow does
- Update said "Verification failed": when a new version has only just been published, GitHub can briefly hold the new app file next to the old checksum (or the other way round), so the downloaded file failed its check. The app now asks again for the matching checksum, and tries the download once more a little later, before giving up

## 1.0.1096 — 29 Nov 2026

### Improved
- Voice assistant destinations wait for a tap: when Gemini or Google Assistant sends a destination ("navigate to …"), the route choice no longer counts down and starts the first route by itself, so you can look at the other routes first; it shows Tap to start. Destinations you pick yourself still use the countdown in Settings (Berk, by email)

## 1.0.1094 — 29 Nov 2026

### Fixed
- Polish, sharp bend warning: it now says "Zwolnij do 40 km/h" (slow down to 40 km/h) instead of "Pokonaj go z prędkością 40 km/h" (thanks to desko1973, #491)

## 1.0.1092 — 29 Nov 2026

### Improved
- Walk mode on the phone: when you drive to a car park near your destination, the arrival card has Walk to <destination>, and the Your car card's Walk back now walks you back to where you parked. Both stay in the app: a walking route with a line on the map, the next turn and how far it is, the minutes and distance left, and an End button; the map moves in closer, and it finishes by itself with "You've reached ..." when you get there (with Walk back from the destination). Walking routes come from your Mapbox token or TomTom key; with neither, or no signal, walking directions open in another maps app
- Next services card: tap it to add the services as a stop on your way (it goes in its place among your other stops, and a small + shows it can be tapped)

### Fixed
- Arrow off the road on Android Auto after the last update: the phone's own GPS now stands in for a slow car feed only when the car sends a position less often than every 3.5 seconds, the phone's fix is a good one (within 25 m), and it agrees with where the car says it is; otherwise the car's position is used, as before (thanks to Dotancom, #489)
- Screen freezes on Android Auto: the turn notification is now posted on a thread of its own, so a slow phone no longer freezes the car screen while the system catches up (thanks to Dotancom, #489)
- Car parks shown only as "Car park": when OpenStreetMap has no name for some of the car parks near your destination, TomTom's or Mapbox's list is asked too, and the named ones come first (thanks to Dotancom, #490)
- Arrive on your side of the road only where it matters: on a quiet street (a residential road, signed under about 40 mph and with no route number) the route no longer goes up the road to turn round just to put your destination on the kerb side. It is planned plainly to the door, and if you are level with the destination while the route still goes on past it, it is planned again once from there. Main roads, motorways and dual carriageways keep arriving on your side, as before
- Walk back to your car opened as a drive: on some phones Horizon Nav itself answered the walking request and started driving there. Now it walks you there itself, or opens another maps app and never Horizon Nav

## 1.0.1088 — 29 Nov 2026

### Improved
- New starting settings: Night brightness starts at 50%, the turn card colour is Match road signs, and the default zoom starts 4 steps further out (Settings › Map style › Default zoom). The heavier drawing now starts to suit the device: on a stronger one (about 4 GB of memory and six or more processor cores) Moonlight at night, Sun in its real place, rain and snow on the map and the real 3D model arrow start on; on a weaker one shadows, street lamps, 3D street furniture, building facades, 3D landmarks and 3D trees start off, the map starts in Lite detail and the arrow is the 3D arrow. Anything you have already set yourself stays as it is, and Reset in Default zoom goes back to the new starting zoom

## 1.0.1085 — 29 Nov 2026

### Improved
- All the map colour sets on the TomTom and OpenStreetMap maps: besides Horizon, Twilight and Custom, Settings › Map › Colours now also offers Faded, Grey, Ember, Mono Night, Forest, Arctic, High Contrast, Sepia, Neon, Pastel and Match my car there, as on Mapbox's map. Each one recolours the map's ground, water, parks, roads, buildings and names; the route, warnings and your car keep their own colours
- Horizon colours on the TomTom and OpenStreetMap maps now match Mapbox's: at night Horizon is slate blue there too, as on Mapbox's map, where it used to be the same deep purple-blue as Twilight. The day colours are unchanged, and Twilight stays as it was on every map
- Horizon colours are now the starting look on Mapbox's map: until you pick something else in Settings › Map › Colours, the map uses the app's own soft Horizon colours (slate blue at night) instead of Mapbox's plain ones. Mapbox's own colours are still one tap away in the same place, and anyone who has already picked a look keeps it

## 1.0.1083 — 29 Nov 2026

### Improved
- Save as my route from the Trip log: each of your last 8 trips in Settings › Places & trips › Trip log now has a Save as my route button, for when you missed the one at the end of the drive or the pin wasn't where you parked. It keeps the roads you really drove, and shows Saved once it has been. The phone now keeps the road of each of those 8 trips (a small file each); trips made before this update don't have the button (thanks to d3stiny999, #468)
- Android Auto, turn card keeps growing with Overall size: the turn card (and the trip card under it) stopped getting wider part-way up while its writing kept growing, so it got cramped even with room on the screen. It may now take up to half the screen's width at the largest sizes (thanks to magnazan, #487)

### Fixed
- Average speed check, wrong figures and a line that vanished: the average and the "safe speed" were started again part-way through a check whenever the app refreshed the route's signs and cameras, so they came out wrong for the rest of the check. On Android Auto the check's line was also dropped as the turn card grew for the next turn, just before the end camera; it now stays until the check is over, including on the arrival card and beside a lorry's limit warning, and a reroute inside a check no longer starts the average again (thanks to magnazan, #486)
- Android Auto, arrow moving in jumps: on cars that send their own position only every few seconds, the arrow moved about once every 5 seconds once a route started. The phone's GPS is now used while the car's comes in slowly, so the arrow moves smoothly again (thanks to nazfalas, #483)
- "Park here" missing after the app was closed: if the phone closed the app just after you stopped (some phones' cleaners do), the button to save where you parked didn't come back when you opened it again. The app now remembers you were driving (thanks to joel941703-hash, #485)

## 1.0.1079 — 28 Nov 2026

### Improved
- Belisha beacons shorter and apart: both beacons of a zebra crossing are now drawn together, short, with one pole on each side of the road; drawn separately they stood on top of each other at driving zoom and looked tall (thanks to karthikeyansr-lgtm, #481)

### Fixed
- Zebra crossings, Belisha beacons, speed bumps and stop signs missing on some roads: the route was sent to the map data as a line with a point every 250 m, which on a winding town road ran well clear of the road itself, so things on the road were missed there and found elsewhere. The line now follows the road within a few metres (thanks to karthikeyansr-lgtm, #481)

## 1.0.1075 — 28 Nov 2026

### Improved
- Recent places easy to see: on a phone held sideways with no route, "Recent places" and "3 more notices" are now card rows with an icon and an arrow, so they show over the map (they were blue text straight on the map and blended in)

### Fixed
- Your arrow off to the wrong side with no route on a phone held sideways: it sat towards the search bar and your places instead of slightly away from them, as the map buttons down the other edge pushed it over

## 1.0.1071 — 28 Nov 2026

### Improved
- Android Auto, quick screen sizes: Settings › Android Auto has Car screen size: Compact, Standard, Large and Extra large, as quick choices for the Overall size (the slider still sets any size)
- Android Auto, a car with an odd screen size: when a car reports a screen size that doesn't match its resolution (so its text can come out too small or too big), the phone asks once, while the car is connected, whether the text is the right size: Too small makes it a third bigger, Too big a quarter smaller, It's fine leaves it. The problem report also names the car screen's size and layout, so each new screen can be checked automatically
- Landscape home screen on a phone held sideways (under 480 dp tall): the left column shows Home, Work and your places, then the two most important notices, a line saying how many more there are, and "Recent places ›" for the rest; tapping either opens it as before, and moving the map folds it again. On a phone the map buttons are at the bottom right with no route too. "Show every notice" keeps everything showing
- Android Auto text size goes up to 200% (it stopped at 150%), for cars where even the largest setting left the text small (thanks to a Reddit tester)
- Landscape, cards sized to the screen: the turn card and trip card are sized as a share of the screen's width (about 30%, never under 90% or over 125% of the old fixed size), so a wide head unit or tablet gets bigger cards and a phone held sideways gets slightly smaller ones (a head unit's are never smaller than before). The card size and width sliders still work on top
- Landscape on a phone held sideways (a screen under 480 dp tall; 7-inch head units keep the full card): the trip card is slim, as on the upright sheet: the thinner route bar and the figures with Add stop and End, with the next stop and fuel cost only where Settings › On an upright screen says to keep them showing, and one line under the turn card unless "Always show services and weather" is on
- Landscape on a phone, buttons within reach (with the same switch, off to start with): the map buttons are at the bottom right, with the speed beside them. Report, map options and sound stay there and the rest (and zoom) go under More. Head units and tablets keep them at the top. "Map buttons within reach" in Settings puts them back at the top
- Upright home screen, fewer notices: with no route, the folded bottom sheet shows Home, Work and your saved places, then only the two most important notices (a planned trip, where you left the car, when to leave, the weather and fuel, the offline map, updates), with a line saying how many more there are. Pull the sheet up or tap that line for the rest. On a short screen it's just how many there are. "Show every notice" in Settings keeps them all showing, as before
- Upright home screen, search bar at the bottom (a switch, off to start with): the search sits just above the sheet within reach of a thumb, with the results above it and the keyboard under it, and the top of the screen is all map. Settings › Trip card › On an upright screen › Search bar at the bottom
- Upright home screen, buttons within reach (with the same switch): with no route the map buttons are at the bottom right too, so they don't move when you set off. On a short screen the compass, report and zoom go under More
- Upright route screen on a small phone, with the buttons within reach switched on: when the buttons and the speed won't both fit down the right-hand side, the speed (and the pop-ups with it) goes to the other side instead of the buttons running over it
- Use where I am now for any saved place: Add a place (Settings › Places, and the Save this place sheet) has the same one-tap "Use where I am now" as Set Home and Set Work, which fills in the address from where you are (thanks to yordaniel3men2-bit, #477)
- Media bar shows the song where notification access can't be given: for music apps that announce what's playing to other apps (the phone's own music app, many local players, and Spotify with "Device broadcast status" switched on in its settings) the bar now shows the title and artist on the GitHub edition too, with no permission. It's dropped if something else starts playing, and apps that announce nothing (such as YouTube Music) still show just "Media" (thanks to SmackedRS)
- Upright screen, a slimmer trip sheet: on a phone held upright the bottom sheet now shows just the thin route bar and the figures with Add stop and End, so more of the map shows. Pull it up for the next stop, services and weather, fuel cost and the actions (a faster route and arriving still show by themselves), and it puts the turn card to one line while it's up. Settings › Trip card › On an upright screen has switches to keep any of those showing all the time
- Upright screen, buttons within reach (a switch, off to start with, so they stay at the side): the map buttons sit at the bottom right, above the speed, where a thumb reaches them, instead of at the top. Sound and map options stay, with the rest (and zoom) under a More button; on a short screen (under 640 dp, or a split-screen half) the turn card and trip sheet are one line each and only More is left. Settings › Trip card › On an upright screen › Map buttons within reach turns it on
- Upright tablets and foldables: a tablet held upright, a foldable opened out or an upright head unit now gets the upright layout, with the cards kept to a comfortable width in the middle, instead of small cards in the corners of a tall screen
- Small text: the trip sheet's small labels (the captions under the figures, the next stop, services and weather, the faster route line) are never drawn smaller than 11 sp as you see it. On a small phone they were about 9 sp

### Fixed
- Long tunnels: when the GPS goes in a tunnel, the arrow now carries on along the route for as long as the rest of the tunnel takes at your speed (kept to the tunnel's speed limit) and stops at its far end, instead of stopping after two minutes and turning on the spot while the car drove on. TomTom routes now say where their tunnels are (Mapbox's already did); where a route doesn't, it carries on for five minutes on a fast road instead of two (thanks to desko1973, #480)
- Directions said the street names two or three times: a sign listing "Josep Street", "Josep Street" and "Jose Street" (one road, spelled differently) had every spelling read out; the same name is now said once. The call right before the junction is now just what to do ("take the second exit"), not the road names again after they were said earlier in the approach
- A roundabout announced twice on TomTom routes: the instruction for leaving the roundabout, a few metres after the one for entering it, was read out and shown as a second roundabout ("at the roundabout, take the second exit" again after 50 m); it's now folded into the first, as Mapbox's are
- Serbian in Latin script throughout: a number of lines added in recent updates were in Cyrillic, mixed in with the rest of the Latin text (thanks to Dzambas, #479)

## 1.0.1056 — 28 Nov 2026

### Improved
- Sizes that suit every screen: the rules for how big things are and which layout a screen gets are now in one place, and checked automatically against 20-odd real car screens, phones and head units on every build, so a fix for one screen can't quietly break another. On Android Auto, the signs on the map now follow the same size as the cards (they were worked out separately and didn't always agree), and a small screen that reports a very sharp picture no longer gets cards made for a big one
- Room for the map: when the cards beside the map would cover too much of it (a large Overall size, or a small landscape screen), they're drawn a size smaller and the services and car park cards are left off, on Android Auto and in the app. The problem report now says the car screen's size and which layout it got
- Android Auto trip card with several buttons: with three or more buttons on it, the figures go on top and the buttons in a row underneath, so the card stays narrow and the road and the street name under your arrow stay clear
- Android Auto turn card keeps its size: once you've set its own width, height or arrow size (Settings › Android Auto › Advanced car-screen sizes), changing Overall size no longer changes it. Putting them back to 100% has it follow Overall size again. The button that opens those settings is now in the app's colour, so it's easy to find
- Pop-ups clear of the turn card: on a short screen, such as a phone in landscape, a pop-up that would cover the turn card and its lanes now shows on the other side, above the speedometer
- Speed bumps on the map only when close: their markers show about 100 m ahead (a little further at speed), not all along the route from far off (thanks to desko1973, #476)
- Calmer alerts: only speed cameras, sharp bends, traffic jams and the wrong-way warning pop up on screen to start with, and only one at a time (one that comes while another shows waits its turn; a camera goes first). The other warnings are still said or chimed, and Settings › Alerts › Hazards › "Other warnings as pop-ups" brings their pop-ups back. A new speed limit is now just said, and only when it's lower than the one before, with no chime or pop-up (Settings › Alerts › Speed has "Also when it goes up", and the chime and pop-up can be turned back on there), and isn't said over a direction or another warning: the sign by the speedometer still changes and pulses
- Fewer repeated directions: the "…then at the roundabout take the 2nd exit" part is no longer added to the early call-out well before a turn, and is only said when the next move really comes straight after (about 10 seconds on), not whenever it was within 450 m

### Fixed
- Android Auto search: what you'd typed was wiped out after three letters on some cars, so a search never got further. While it searches, the list now says "Searching…" instead of switching to Android Auto's spinner, which emptied the search box. The search button also goes straight to the search screen with the keyboard (and Home, Work, recent and saved places), instead of the app's search card first and then that (thanks to Dry-Secretary2456)
- Sending a report froze a slow head unit for several seconds after a crash: the crash record is now read quickly, in the background, and the report also says why the app was stopped, where Android recorded it (thanks to MAIS-dev, #475)
- U-turn arrow the wrong way round where they drive on the left (India, Britain…): the turn card and the driver's display showed a U-turn going round to the left; it now goes round to the right (thanks to Srikanth1022v, #474)
- Taken past the door and round the block near the destination: a route planned again on the way could go right past where you're going and on for 800 m just to arrive on your side of the road. That's now checked on re-planned routes too, and the plain way is used when it's quicker (thanks to Srikanth1022v, #474)
- Road names hidden under traffic on the TomTom and OpenStreetMap maps: the green of free-flowing roads (and the other traffic colours) was drawn over the names; it now goes under them, as on the Mapbox map
- Re-routing on head units whose GPS sends no speed: since the last update, going off the route might not have found a new route on those units, as they looked as if they were standing still
- Zebra crossing stripes on Android Auto: they're now drawn to the width of the road on the car screen too (they could come out too big or too small there)
- Belisha beacons that seemed to be missing: on sharp phone screens they were drawn only a few pixels across, so they couldn't be made out at zebra crossings. They're now sized like the stop signs (much bigger on phones, a little bigger on head units and Android Auto), and zebras in Ireland get them too (thanks to karthikeyansr-lgtm, #427)

## 1.0.1053 — 28 Nov 2026

### Fixed
- Belisha beacons at every zebra crossing: crossings drawn with their stripes but no beacons were ones mapped a different way in OpenStreetMap (crossing_ref=zebra, or in Britain any marked crossing with no signals, which is a zebra by law). The beacons are also about 60% bigger and show from further out (thanks to karthikeyansr-lgtm, #427)

## 1.0.1051 — 28 Nov 2026

### Improved
- The problem report says where a crash in the map's own code happened (the signal and the first library or function names), to track down crashes that leave nothing else behind (thanks to MAIS-dev, #460)

### Fixed
- Map stuck in night light: choosing Day or Night in Settings could leave the map as it was when the app already looked that way, and the map is never left in the settings preview's Day or Night light now

## 1.0.1049 — 28 Nov 2026

### New
- Use the car's GPS: a switch in Settings › Android Auto and in the car's own settings. Off uses only the phone's GPS for your position and direction, for cars whose own GPS is slow or gives a wrong direction (the 3D car turning sideways, the map lagging). On by default, as it was (thanks to AlixzanderDB)
- Dim the screen in tunnels: Settings › Screen › "Dim the screen in tunnels" dims the screen while your route goes through a tunnel, day or night (it needs the route to know about the tunnel, which Mapbox routes do) (thanks to desko1973, #471)

### Improved
- OpenStreetMap map not appearing: the check that explains a blank map now asks about OpenFreeMap (where that map comes from) instead of Mapbox, and says what's wrong: its server not answering, nothing being drawn, or the connection being blocked. The problem report says the result too (thanks to karthikeyansr-lgtm, #464)
- Lighter on slow head units: standing still (at a red light or parked with a route), the route isn't re-drawn every second, the driven line isn't re-sent, the flowing light and blinking lane arrows pause, and it no longer re-plans over and over when parked beside the road. In the background the map isn't asked to draw at all and the app wakes up ten times a second instead of at every screen refresh. Driving with the app in front is unchanged (thanks to stingone, #463)
- Search finds places abroad: when a search in your own country finds nothing (or only a couple of places once you've finished typing), it's asked again everywhere, so a city in another country is found without changing the Search country setting (thanks to hvdwolf, #469)
- Signs and cards on the Android Auto map are sized from the car screen itself (the same share of it on every car screen) and grow with Overall size: they were huge on some screens and tiny on others (thanks to desko1973, #470)

### Fixed
- Warnings about things above a tunnel: speed bumps, schools and crossings on a road over or beside a tunnel are no longer warned about, or drawn, while you drive through it (thanks to desko1973, #471)
- Wrong school warnings: a school is only warned about when it's close to your road (about 60 m), not when it's 90 m off, such as one near a roundabout at the end of the street (thanks to joel941703-hash, #462)

## 1.0.1046 — 27 Nov 2026

### Improved
- Choosing a route shows only the speed cameras on the route, not every camera round you
- Android Auto full-screen: a tap on the map now sends the screen to the car again, to bring Android Auto's own buttons back (they stayed hidden on some cars; please tell me if it helps) (thanks to joebGer19, #455)

### Fixed
- Turn card colours by country: Match road signs had them the wrong way round for Norway, Poland and Hungary (motorways are blue and main roads green there, as in Britain, Germany, France and Spain) and used the wrong colours in some other countries. The table now follows the list of countries sent in (thanks to desko1973, #431)
- Other-route cards and signs on Android Auto grow with Overall size: at 180% the "9 min slower" cards stayed tiny (thanks to joebGer19, #455)

## 1.0.1044 — 27 Nov 2026

### Improved
- Sending a report: if a newer version of the app is out, the Feedback screen says so and offers Update now first, with a reminder to check the problem is still there before sending (Send anyway is still there). On Google Play, it reminds you to check for a newer version. The problem report also says where the last speed limit came from (the route, TomTom, Mapbox, OpenStreetMap or a downloaded area), to help with wrong limits
- Driver's display: its writing is bigger by default and there's a Driver's display text size setting (Android Auto settings: Smaller, Normal, Larger, Largest). The phone battery badge on the car screen has a bigger number and colours: green while charging, amber under 30%, red under 15%. Junction zoom is now in the Android Auto settings too (thanks to joel941703-hash, #451)
- Android Auto position: the arrow and the distance to the next turn run about half a second ahead of the last GPS fix, so you're no longer drawn slightly behind where you are as you pass a junction (thanks to yurividal, #450)
- Search box staying put: when search results appear while you type, the field and keyboard stay where they are (thanks to desko1973, #442)

### Fixed
- Clearing recent destinations also clears the places the app has learned you usually go to, which were still suggested ("Usually around …") after clearing (thanks to Dotancom, #457)
- Turn card off-centre: with no "Then" line or lanes under it, the arrow and writing sat higher than the middle of the card (the progress bar's room was all below them); they're now centred (thanks to desko1973, #448)
- Signs and the cards on other routes tiny on Android Auto: after the size update the "Same time" cards, the speed limit signs on the route and the other map signs came out very small on the car screen. They now keep a readable size there (thanks to TheHairforce, #449)
- Services list: "Motorway services" now finds only real motorway service areas (it showed a block of flats and nothing else), and a search for services with no route looks 30 km round you instead of 6 (thanks to d3stiny999, #446)
- Charging stations list hidden behind the route panels: when adding a stop while choosing a route, the list now comes in front of the weather, stops and departure bars (thanks to Dixet, #454)

## 1.0.1041 — 26 Nov 2026

### New
- Hide speed limits: Settings › Screen & sizes › Speed display › Show speed limits switches the limit sign, the warnings for going over it and the limit signs on the map off, for roads where the limits shown aren't right (thanks to a tester in Germany)
- A route without tolls: when the fastest route uses toll roads, the route choice also offers a "No tolls" route, with how much longer it takes, and marks the routes that have tolls. Switch it off under Settings › Routes › Avoid › Offer a route without tolls (thanks to Luís Pedro Antunes)

### Improved
- The time cards on the other routes ("Same time", "5 min slower") are about 30% smaller, size with the screen like the other signs on the map, and sit a little way along their own route instead of right on the junction, so cards of routes leaving the same point no longer pile on top of each other (thanks to joel941703-hash, #444)
- Typing while driving is no longer locked by default: the search box stays open when the speed reads high (a passenger, or a GPS blip). The lock is still there under Settings › Sound & voice › Lock typing while driving (thanks to desko1973, #442)

## 1.0.1038 — 26 Nov 2026

### Fixed
- Route overview while driving: it now fills all the map left clear by the turn card, the trip card and the map buttons, instead of being squeezed small and partly hidden under the turn card
- The next stop's arrival time now shows on a phone held upright too, under the route bar (it only showed on wider screens)

## 1.0.1036 — 26 Nov 2026

### New
- Choose how speed cameras are warned about: Settings › Alerts › Cameras › How picks chime and voice, voice only, chime only or the screen only, and Camera pop-up turns the banner on screen on or off (thanks to jvetsuypens, #436)
- Close from the notification: the app's notification has a Close button, which ends the route and closes the app, as Close Horizon Nav in the menu does (thanks to desko1973, #439)
- Stops easier to follow: each stop on the way now has an orange numbered pin with its name on the map, seen at every zoom (on the route overview too), and while driving the trip card shows the next stop with when you'll get there and how far it is (thanks to d3stiny999, #437)
- Motorway services only: the Services list along the route can show just motorway services, without rest and picnic areas. Your choice is remembered (thanks to d3stiny999, #437)

### Fixed
- Route overview while driving: it now fills all the map left clear by the turn card, the trip card and the map buttons, instead of being squeezed small and partly hidden under the turn card
- Android Auto route overview too small: the route preview, the overview and the other-routes view on the car screen squeezed the route into the top third, as if the phone's route panel were covering the rest. They now fit it into the space beside the cards, using the whole height (thanks to neilch0111, #441)

## 1.0.1034 — 26 Nov 2026

### Improved
- UK fuel prices update by themselves: with your Fuel Finder details added, prices now refresh in the background when the app is opened or comes back to the screen (at most every half hour), on the same Wi-Fi or mobile data setting as the offline data (Settings › Offline maps › Update automatically), and Settings › Fuel prices shows when they were last updated, even after an app update (thanks to ricres77, #428)

## 1.0.1032 — 26 Nov 2026

### Improved
- Routes to a house address plan quicker: the street the house is on is looked up while the search results are showing, so picking one doesn't wait for it (it could wait 10 seconds or more), and search results come up a little faster as you type
- Alerts (speed cameras, traffic, hazards) no longer cover the speed limit sign: they stop short of its corner
- Speed limit signs on the route are a little smaller
- Signs on the map the same size on every screen: saved places, speed limit signs, give way and stop signs, cameras, roadworks, closures, speed bumps and traffic lights are now sized like the rest of the screen's buttons and text, so they're easy to read and grow with bigger screens (and the car screen), and they're always a little wider than the route line. They change less as you zoom in and out. They were tiny on some screens and huge on others. The size sliders still make them bigger or smaller

### Fixed
- The same house listed twice in search: when two search services found the same address, spelt a little differently ("Alder Holt" and "Alderholt"), it was shown twice, and one of them could take you to the road behind the house. It's now listed once, with the postcode, and the route goes to the street the house is on

## 1.0.1027 — 26 Nov 2026

### New
- Turn card in road-sign colours: a new Turn card colour, Match road signs, gives the card the colour of the country's signs for the road you're on: motorway colours on a motorway (blue in the UK, green in Scandinavia, Italy and much of central Europe), main-road colours elsewhere, fading across when you join or leave (thanks to desko1973, #431)
- Phone battery on the car screen: an optional badge with your phone's battery level beside the speedometer on Android Auto (Settings › Android Auto › Phone battery, off unless switched on) (thanks to joel941703-hash, #430)
- Macedonian: the whole app, its spoken directions and Android Auto in Macedonian (Македонски). Phones without a Macedonian voice read it with the Bulgarian or Serbian one (thanks to skywalkermkd, #432)
- Offline data updates by itself: newer offline map data, speed limits, cameras and town names now download in the background when you're not driving, on Wi-Fi by default (Settings › Offline maps › Update automatically: Wi-Fi, mobile data too, or off to be asked) (thanks to ricres77, #428)

### Improved
- Android Auto driver's display: the next turn (arrow, distance and road) now shows with the time left, distance and arrival, in a bar at the top where the car's own bar along the bottom can't hide it, and the map zooms in a little for a turn (thanks to joel941703-hash, #430)
- Signs on the map the same size on every screen: saved places, speed limit signs, give way and stop signs, cameras, roadworks, closures, speed bumps and traffic lights are now sized like the rest of the screen's buttons and text, so they're easy to read and grow with bigger screens (and the car screen), and they're always a little wider than the route line. They change less as you zoom in and out. They were tiny on some screens and huge on others. The size sliders still make them bigger or smaller
- Other-route bubbles on the map ("Same time", "+3 min") are about a quarter smaller, and road names no longer run over them or over the lane sign at a junction (thanks to karthikeyansr-lgtm, #429)

### Fixed
- TomTom search results in your language: places came back with English names wherever TomTom had one (Taiwan, for one); they now use the app's language, or the local name (thanks to nonoclub, #433)

## 1.0.1022 — 26 Nov 2026

### New
- Limit sign size on the route: a size setting (On the map › On your route) for the speed limit signs drawn where the limit changes, which are also half as big again to start with

### Improved
- Saved places on the map: their icons are twice the size, so they're easier to spot
- "Park here": only offered once you've driven and stopped, not all the time, and not on the phone while Android Auto is connected (where you parked is saved by itself when you unplug)
- Automatic UI size on the phone and head unit: it now really goes by the screen, as Settings says. Ordinary phones and head units stay as they are; narrow phones and small or squarish screens get the cards a little smaller (down to 85%), so the map has room
- Prefer main roads after a missed turn: the new route keeps to main roads too, instead of sending you back through side streets (#402)

## 1.0.1019 — 26 Nov 2026

### New
- Zebra crossings without a route: in towns, the crossings round you are now painted on the road too (with Belisha beacons at zebras), not only those on a route. They're looked up as you drive under about 40 mph, about every 500 m (thanks to karthikeyansr-lgtm, #427)
- Circle the car when stopped: an optional setting (Light & 3D › Map view) that slowly circles the camera round your car after you've been stopped a while, and comes back round as soon as you move off. Choose when it starts, how fast it goes and which way (thanks to ZarulOfficial, #376)
- Android Auto uses the car's own data: its speed (the dashboard's figure) for the speedometer and speed warnings, and on an electric car its real battery level for the arrival estimate, charging stops and eco routes. Allow it in Settings › Android Auto › Car data; without it, GPS and the battery % you set are used as before (thanks to notz, #409)

### Improved
- Car picture as your arrow: it now turns about its rear wheels like a real car, so the front leads round a corner instead of the back swinging out, and the arrow or car no longer wobbles on straight roads (thanks to karthikeyansr-lgtm, #424)
- Hazard radar card: in landscape it's now the same width as the trip card under it (thanks to bijindas, #425)

### Fixed
- Add-stop button on the portrait trip sheet: no more ragged octagon-shaped shadow round it with Glass panels on

## 1.0.1016 — 26 Nov 2026

### New
- Junction zoom: a "Further" option keeps more of the roads round a turn in view, as well as Closer and Closest (thanks to José Antonio Arriaga)
- Hazard sign size: roadworks, closure and hazard signs on the map have their own size setting (On the map › On your route), and are a little bigger to start with (thanks to Strong_Force1302)

### Improved
- Android Auto speed limit pop-up and upcoming limit: both now follow Speed-limit sign size, so they can be made bigger on a small car screen (thanks to José Antonio Arriaga)
- Traffic when driving without a route: the traffic lines are wider and solid, so slow and stopped traffic stands out (thanks to José Antonio Arriaga)
- Spanish (Mexico): sharp turns are now "da vuelta cerrada a la derecha / izquierda" instead of the harsher "gira bruscamente" (thanks to José Antonio Arriaga)
- TomTom map with a key it turns down: the message now says the map is a separate TomTom product to switch on for your key, as the key can still work for routes and search (thanks to José Antonio Arriaga)

### Fixed
- Android Auto: Horizon no longer calls out speed limit changes, speeding or cameras while another app such as Waze is on the car screen and no Horizon route is running (it does if Speed alert in the background is on) (thanks to pc4096)

## 1.0.1014 — 26 Nov 2026

### New
- Avoid motorways on short trips: Avoid motorways can now be Never, Always or Short trips, with how short you choose (10 to 50 miles, or 15 to 80 km). Offline routes now keep off motorways too when asked (thanks to kr-nn, #413)
- Junction zoom: a new setting (Turn card & lanes › Lanes and junctions) to bring the map closer for lanes and junctions, so the lit lanes are bigger and easier to read on a small screen (thanks to mini-mie, #415)

### Improved
- Prefer main roads for online routes too: of the routes Mapbox offers, one that keeps to main roads rather than residential streets and lanes goes first (labelled Main roads) when it's only a few minutes slower, and faster routes through small roads aren't suggested on the way (thanks to d3stiny999, #402)

## 1.0.1012 — 26 Nov 2026

### New
- Junction signs on the turn card: the exit number in its own black badge, and the road number as a small UK-style sign with the towns from the junction sign beside it (#403, #407)
- Route overview: when a journey has intermediate stops, each route option now shows the distance to each stop and its estimated arrival time as well as the final destination's distance and arrival time. Distances follow the app's selected units (#405).
- Chargers along your route: the route overview now retains TomTom charger power, connector types and provider names, and adds live free/total connector counts when the operator supplies them. Availability checks run in small batches after the list appears. Provider, speed and detour filters apply to charger-specific results (#343)

### Improved
- Smaller app: the download leaves out code and pictures the app never uses, so it installs and updates faster
- Smaller route downloads: routes no longer fetch road-shield picture data that the app doesn't show, which helps on a weak signal
- Smoother on slow head units: an alert popping up or going away now redraws only the popup, not the whole map screen
- Live charger availability: checks up to 15 chargers at a time, so a long route doesn't use up a lot of your TomTom allowance
- Trip card on narrow landscape and split-screen layouts: the remaining time, arrival time and distance stay together; action buttons move to a second row when there isn't enough room (#399).
- Navigation-end diagnostics: when the app decides you've arrived, the problem report now records the trigger, remaining route, distance from destination, speed and how long the vehicle had been stationary. This helps identify false arrivals without changing the arrival rules (#370).
- Prefer main roads on offline car routes: an optional soft preference for higher-class roads in downloaded-map routing. It does not exclude local roads, and does not affect online or lorry routing (#402).
- More of the app in Catalan, Korean, Tamil and Telugu: settings, Android Auto, offline maps, alerts, notifications, weather, fuel prices and the start-up screens, with English only where a translation is still missing

### Fixed
- Compass on a route in the new portrait layout: the compass (and its tap for North up) is back on the side of the map while navigating (thanks to ILDEMONICO, #421)
- Road name while driving without a route: the name at the bottom no longer runs under the speedometer; a long name is shortened instead (thanks to ILDEMONICO, #421)
- Android Auto Overall size: the setting was being applied twice since the last update (130% looked like 169%, 70% like 49%). It's the size you pick again; if things now look smaller, turn it up a little (#418)
- Android Auto on squarer car screens (such as Renault's upright ones): the cards are sized for the screen's shape, so they no longer fill it (thanks to joel941703-hash, #418)
- Screen brightness at night: the Brightness slider now works like your phone's own, so a low setting is really dim, and "Dim the screen at night" no longer overrides auto-brightness (thanks to benkkwok, #417)
- Android Auto 3D view on a warm phone: cool running now keeps a gentler 3D view instead of a flat map, and your Android Auto tilt setting still applies, up to a moderate tilt (thanks to nonoclub, #414)
- Android Auto: a route started on the car screen (Home, Work or any other) no longer cancels itself after a few seconds. The phone app, whose GPS rests while it's put away, still thought you were where you last opened it (often home), so it decided you'd already arrived and ended the trip on both screens (thanks to carlb051, #419, #360)
- Changelog: each release's changes are listed under its own version and date again, so you can see which fix is in the version you have (thanks to ILDEMONICO, #420)
- Junction place names are back on the turn card: the towns on the sign (Southampton, Portsmouth) show beside the small road sign, or on a short line underneath when the card is narrow
- Route overview no longer tilts into 3D when the map changes between day and night
- Demo drive: keep genuine GPS separate from simulated positions, restore the pre-demo route-matching baseline and rebuild GPS glide anchors when it ends, preventing the demo endpoint from contaminating the next journey.
- Navigation start: keep GPS matching constrained to the opening part of the route until the vehicle is moving, and ignore remembered travel direction while stationary, preventing a nearby return leg from making the journey jump ahead.
- Prevent initial GPS matching from jumping to a later, nearby section of a looping route.
- Restore the saved 2D / 3D map angle after a style reload, including the reload that follows an app update.
- Give motorway exit numbers a separate black-and-white badge, distinct from green-and-yellow UK A-road numbers.
- Clean view now switches directly between Full view and Map only; old saved Minimal view choices migrate to Full view.
- Draw speed-bump and raised-table markers on the active route using the existing OpenStreetMap hazard lookup, without extra network requests.
- Make Zebra-crossing beacons visible from slightly farther out and recognise crossings tagged with crossing:markings=zebra.
- Fill missing arrival instructions across all supported languages, and add the missing road-closure, distance and rerouting prompts for Korean, Tamil and Telugu. Existing translations are kept, including Catalan's corrected wording (#408).

## 1.0.896 — 25 Nov 2026

### Improved
- Search uses less data: as you type, a half-typed search that's been replaced stops straight away instead of finishing its lookups in the background
- Smoother on slow head units: the map screen (phone, head unit and Android Auto) is no longer redrawn every few metres as the distance to the next turn counts down; only the turn card is
- Less writing to storage while driving: the note that lets a trip carry on after a restart is saved in a small file of its own instead of rewriting all your settings every 20 seconds
- Chargers along long routes are found about three times faster
- Fewer map lookups: the country you're in is checked again only after driving 15 km, not every 2 minutes, which saves data on head units
- Planning offline towards a place outside your downloaded maps gives up after about 10 seconds instead of trying for minutes on slow head units

### Fixed
- Closed roads stay avoided: once a route had gone round a closure, the next reroute or faster-route check could send you straight back into it. Closures you've been routed round are now kept off for the rest of the trip
- Long closed roads are avoided along their whole length, not just their first 600 m or so
- Head units with weak GPS: after a minute with no GPS, the phone network's rougher position is used again on a route, so the arrow doesn't stay frozen on an estimate
- Speed limits no longer disappear in slow traffic and at junctions, where a shaky heading meant no road matched; roads crossing yours are still never used
- Offline route messages are short and plain, and no longer show the exact coordinates of where you are and where you're going
- Saved My routes: ignore provider-generated “waypoint reached/left” shaping-point instructions in turn guidance and spoken navigation, while retaining normal turns and real saved stops (#400).
- Upcoming turns: translate the arrival wording and road-connection text instead of displaying English fragments in Croatian, Bosnian and Serbian (#401).

## 1.0.891 — 25 Nov 2026

### Fixed
- Arrival locator: when dismissing the arrival card, discard stale route-glide and camera anchors and recenter on the latest GPS fix, so the arrow returns to the car rather than remaining at the destination view.
- Offline cross-country routing: check downloaded road coverage before calling Valhalla, route safely to the edge when the destination is outside downloaded areas, join supported legs across multiple downloaded areas (including intermediate stops), and give clearer errors when the starting point or a road is not covered (#396).
- Android Auto overall size: apply the saved car-screen scale to the actual UI density while retaining the screen-fit cap, so changing Overall size visibly resizes the interface again (#397).

## 1.0.884 — 25 Nov 2026

### New
- Border information: when GPS confirms a country change while driving, show a notification with typical passenger-car speed limits and the emergency number. Unknown defaults are labelled as unavailable rather than guessed; road signs always take precedence (#389).

### Improved
- Android Auto search and quick-access cards: make the search bar, Home, Work, saved and Recent place backgrounds more opaque over the map (#390).
- Road-closure routing: only avoid full-road closures matched to the active route, use short segment-sized avoidance areas rather than broad bounding boxes, and keep nearby lane closures and unrelated incidents from forcing detours.

### Fixed
- Tunnel positioning: while following an active route, ignore network-location fixes with missing or worse-than-30-metre accuracy even after GPS has been unavailable for two minutes. Keep the existing two-minute dead-reckoning limit so the locator does not assume constant movement indefinitely (#391).
- Lane guidance: reject lane-marking geometry running against the direction of travel, preventing nearby opposing carriageways from pulling lane guidance onto the wrong side of the road.
- Route-line alignment (#386): retain more of the routing engine's original route geometry when drawing the main route, completed section and alternatives, helping the blue line follow tighter bends and corners.
- Speed-bump warning: keep the warning visible for 5 seconds instead of 3.5 seconds (#387).

## 1.0.878 — 25 Nov 2026

### New
- Give Way signs: show mapped Give Way signs on the active route alongside STOP signs, using the existing route-sign setting and filtering out signs that cannot be matched confidently to the road being followed (#385). School warning signs are not included because available map data cannot reliably distinguish actual roadside signs from nearby school locations.
- Separate speed-warning voices: "Say \"Slow down\"" controls speech when you exceed a road's speed limit; "Say \"Slow down\" at top speed" controls speech only when you reach your chosen maximum. The top-speed beep and voice remain enabled by default when a top speed is set, and can be separated (thanks to Dotancom, #345)

### Fixed
- Alternative routes: keep the locator matched to the car's position and direction when switching routes, preserve continuous trip progress, anchor map cards at the branch point, and switch routes with one tap on a map card while retaining two-tap confirmation in the routes list.
- Android Auto alternative-route panel: now follows the car-card size setting and automatically scales down on narrow or short screens, leaving more of the map visible without changing the phone app (#374)
- Polish saved-place menus: translate the saved, recent, name and distance labels instead of leaving them in English (#380)
- Speed limits: avoid borrowing a nearby crossing or one-way road's limit when the car is travelling along a different road (#381)
- Traffic lights and locator: recognise lights mapped slightly off the road centreline, avoid hiding the next light at a junction, and treat motorway carriageways as one-way when snapping the arrow (#378)
- Chargers along a route: search long routes in separate sections so TomTom's 20-result limit does not hide chargers farther along the journey; the detour setting also controls the off-route search distance (#343)

## 1.0.873 — 24 Nov 2026

### Fixed
- Full screen on phones with a camera notch and Android 9 to 14: the map now reaches up round the camera, as it already did on Android 15, instead of stopping at a black band. Cards and buttons stay clear of the notch (#271)
- Traffic lights, speed limits and other OpenStreetMap look-ups: a server that has just failed is now tried after the others for a few minutes, so two servers being down no longer stops every search, and the maps.mail.ru server works on Android 10 (#271)

## 1.0.870 — 24 Nov 2026

### Improved
- Compass keeps up: the compass on the side now always follows the way the map is turned, so its red mark stays on north whether you're following your arrow, have turned the map by hand, or looked around
- Tap a place on TomTom and OpenStreetMap maps: tapping a shop, station or other place now opens its card with the drive time and Go, as it already did on the Mapbox map (thanks to Branko Knez)

### Fixed
- Road numbers on TomTom routes: the road number (such as E39) shows beside the street name on the turn card again when your route comes from TomTom, as it does for Mapbox routes (thanks to desko1973, #371)

## 1.0.867 — 24 Nov 2026

### New
- Your own map colours on TomTom and OpenStreetMap: Settings › Map › Colours now offers Horizon, Twilight and Custom on those maps too, so you can pick your own ground, water, parks, road and building colours, day and night (thanks to desko1973, #355)
- Chargers along your route: with a route active, the Chargers button now shows the same overview as "Add a stop": every charger along the route pinned on the map and listed with the detour it adds, using your provider, speed and detour settings, with an Add as stop button (thanks to Seali7Aut, #343)
- Turn card colour: Settings › Map look › Turn card colour lets you choose green, black, dark grey, navy or purple behind the next turn, with white writing (thanks to the Android Auto testers)
- Search as I type: Settings › Search › Search as I type can be switched off, so results only appear when you press the keyboard's search key and you can type the whole address first (thanks to the testers)
- Bar height: Settings › Sizes on the car screen › Bar height makes the Android Auto search bar slimmer to leave more map (thanks to the testers)
- Charger detour: Settings › Your electric car › Charger detour (5, 10 or 15 minutes) sets how far off your route a charger can be and still be listed, so chargers a few minutes from the main road show up too (thanks to Seali7Aut, #343)

### Improved
- Longer offline routes: planning a longer trip from a big downloaded map (like all of England) now uses less memory, and if the phone still runs short it says the route couldn't be planned instead of closing the app (thanks to squirrel_blocks on Reddit)
- Search results: the address under a place name can now use two lines, so more of the street and town can be read (thanks to the testers)
- Battery: if you park for 30 minutes with a route or the background speed alert left running and the app out of sight, the background service and GPS now rest by themselves, and start again when you open the app (thanks to the Reddit report)
- Speed limit announcements: Warnings only mode no longer announces limit changes, and a limit that flips back to the one you just left within a short stretch (50, 30, 50) isn't announced again (thanks to the testers)
- Roomier map in portrait while navigating: the next services now appear as a slim line under the turn card only when they are within about 5 km, and further off they are a chip in the trip sheet along with the weather advice, so nothing needs hiding with Clean view to see the map

### Fixed
- Voice prompts: the same prompt is no longer spoken twice within a few seconds, which stops prompts repeating in a loop (thanks to the testers)
- Speed limit: on a road with different limits each way, when the direction isn't known the lower one is shown (thanks to the testers)

## 1.0.863 — 24 Nov 2026

### New
- Keep the screen on without a route: Settings › Screen › Keep the screen on without a route stops a phone's screen switching off while you just watch the map and traffic. It's off by default, as it uses more battery (thanks to sprice17, #369)

## 1.0.861 — 24 Nov 2026

### New
- Map buttons: Settings › Map buttons lets you choose which buttons show on the map (compass, report, sound, other routes, clean view, overview). There is also a new Overview button, off until you turn it on, that shows the whole route for a few seconds and then goes back to following you (thanks to ILDEMONICO, #335)
- Compass: the red mark on the map's N button now moves round the edge and always points to real north, so you can see which way the map is turned (thanks to ILDEMONICO, #335)
- Speed alert in the background: Settings › Alerts › Speed alert in the background keeps the alert going while another app is in front, with or without a route (thanks to ILDEMONICO, #335)

### Improved
- Android Auto on small screens: on small, low-resolution car screens (such as 7" 1024×600) the cards and text are now smaller and the position arrow scales down with the screen, so more of the map is visible (thanks to qpkqkma, #367)

## 1.0.859 — 24 Nov 2026

### New
- Clean view: a new eye button on the map while you navigate. Tap it to switch between everything, a minimal view (turn card, speed and trip card only) and just the map. It remembers your choice (thanks to jorgesanz6, #358)
- Speed alert sound: choose a double beep, a rising siren or a low buzz for going over the limit or your top speed, so it can't be mistaken for the camera and hazard beeps. Settings › Alerts (thanks to ILDEMONICO, #335)
- Charger filter: Settings › Your electric car now has Charger speed (Any, 22, 50 or 150 kW+) and Only these providers (e.g. Ionity, Tesla). The Chargers list on the phone, head unit and Android Auto then only shows the ones that match, with a "Filter" bar on the phone and head unit to remind you. Chargers whose speed isn't known are still shown. How many are free already shows with a TomTom key (thanks to Seali7Aut, #343)

### Improved
- The little fold-down arrow on the search bar now only shows in landscape, as in portrait the recent places are in the pull-up panel

### Fixed
- Sun in its real place: the sun's light and shadows now fade out at sunset instead of staying on all evening (thanks to ILDEMONICO, #335)
- Problem reports now show why a trip counted as arrived, to help track down routes that cancel themselves (thanks to carlb051, #360)

## 1.0.857 — 24 Nov 2026

### New
- Park here: when no parking spot is saved, the "Your car" card on the phone now has a Park here button that saves where you are right now, so Walk back can take you to your car even when you didn't use Android Auto (thanks to joel941703-hash, #359)
- Report a traffic jam: a Traffic jam button in Report here (phone, head unit and Android Auto, and by voice: "report traffic"). It puts a red queue badge on your map for an hour, and warns you when you come up to it, like the other reports. Reports are kept on your own device, so other drivers don't see them (thanks to Dotancom, #352)
- Voice boost: Settings › Sound & voice › Voice and volume › Voice boost makes the spoken directions up to 18 dB louder, for when they are too quiet next to the music over Android Auto or Bluetooth. Moving it up turns on "Play the voice like the chimes", which it needs. Off (0 dB) by default (thanks to Mirrrik, #362)
- Android Auto: the left-column trip card now shows live fuel cost and distance driven when Live fuel cost is enabled, as the bottom bar does (thanks to ZarulOfficial, #353)
- Quick reports on Android Auto: a megaphone on the trip card opens a small panel over the map (Police, Crash, Hazard, Broken down, Mobile camera); one tap reports where you are, and it closes by itself after 8 seconds. It can be switched off under Settings › Android Auto › Buttons on the trip card (thanks to sagarraul06-glitch, #290)

### Fixed
- The 3D buildings setting is reapplied when the map finishes loading, so a change made during loading isn't lost (#358)
- Traffic colours no longer cover the white arrow at the next turn (#356)
- The report button uses a megaphone instead of a flag, so it is easier to distinguish from a destination (#335)
- The speed limit sign on the route, and the lorry height and weight signs, never showed on the map: Mapbox refused the layer they're drawn on because of how its size was written, so it was never added. Now it is, at the right size on Android Auto too (thanks to SonicBjork)

## 1.0.852 — 24 Nov 2026

### Fixed
- Car parks near the end of a route are back, as their own card under the turn card again (phone, head unit and Android Auto) instead of lines of the turn card, where a fix for them opening and closing over and over had taken them away for good. If the first look finds no car parks (the map service didn't answer), it's tried again a few times (thanks to Dotancom, #324)

## 1.0.850 — 24 Nov 2026

### New
- Bigger 3D models for your arrow: a .glb over 8 MB (as models made with AI tools like Meshy often are) has its pictures made smaller as it's picked, so it fits; the shape isn't changed. Up to 48 MB can be picked (thanks to HukarStudio, Reddit)
- "Slow down" in words: Settings › Alerts › Say "Slow down" speaks it after the beep when you go over the limit, and Top speed alert gives a speed of your own (say 120 km/h) that beeps and says "Slow down" once as you reach it, whatever the limit is. Both are off by default (thanks to Dotancom, #345)
- Pause the music for the voice: Settings › Sound & voice › Pause the music for the voice stops the music while the directions are spoken and carries on after, for when lowering it isn't enough. How far the music drops when lowered is up to your music app (thanks to bluelions25, #338)

### Fixed
- Roundabouts on head units outside Britain: the turn card's roundabout picture went the British way round (clockwise) in the Netherlands and other countries that drive on the right. Most head units can't look up which country they're in, so it was never known; it's now asked of Mapbox when the unit can't tell (thanks to Dixet, #285)
- Two-finger tilt works more often: moving two fingers up or down tilts the map even when they aren't held quite level, instead of moving the map (thanks to ILDEMONICO, #335)
- The trip card's End and Add stop buttons are always on the screen. On a wide screen with large text, the time, arrival and distance pushed them off the right edge, so there was no way to end the route (thanks to neilch0111, #341)
- Android Auto: the trip card starts with just Add stop and End, so it stays small and clear of your arrow; add Search, Report and the others under Settings › Android Auto › Buttons on the trip card (thanks to robertoflorez76-gif, #350)
- The traffic colours on the trip card's route bar can be seen: a short patch of traffic on a long trip was averaged away into the blue, so the bar looked clear while the map showed amber. Patches now show in their own colour on a thicker bar, with the blending only at their edges (thanks to bijindas, #336)
- Car parks near the end of a route (Android Auto) come back: the fix for the lines opening and closing over and over took them away for good, because the card was judged before it had settled. It now waits for the card to settle first, and if the first look finds no car parks (the map service didn't answer) it's tried again a few times (thanks to Dotancom, #324)
- Germany: speed limits outside towns. Roads marked "no limit" that aren't motorways, and those marked rural, now show 100 km/h, instead of keeping the 70 or showing nothing (thanks to TheHairforce, #351)
- The speed limit sign on the route, and the lorry height and weight signs, never showed on the map: Mapbox refused the layer they're drawn on because of how its size was written, so it was never added. Now it is (thanks to SonicBjork)

## 1.0.846 — 23 Nov 2026

- Small fixes and improvements

## 1.0.844 — 23 Nov 2026

### New
- Speed limit sounds on their own: Settings › Alerts › Speed limit sounds turns off just the speed limit's beeps and voice (over the limit, and when it changes), while cameras, hazards and other alerts still sound (testers' group)
- Pop-up when the limit changes can be switched off (Settings › Alerts): the sign by your speedometer still pulses, and the sign on the route ahead still shows (thanks to karthikeyansr, #328)
- My routes: save the way you drove. When you arrive, "Save as my route" on the arrival card keeps the roads you really took (on the phone you can name it; on Android Auto it's saved with a name like "Home → Work"). Next time you go from near the same start to the same place, it's in the route choice as "Your route", first and picked, with how it compares with the fastest ("+2 min", "3 min faster"). Save more than one for the same trip and the one driven nearest this time of day comes first, so a morning and an evening way each come up at their own time. Driving it, a reroute brings you back onto it, and there are no "Faster route found" prompts. Settings › Places & trips › My routes lists them, to show on the map, rename or delete, and to choose whether a saved route is offered, started on straight away or not offered. They're in backups too (thanks to igalshe-ai, #321)

### Fixed
- Portrait, on a route: a warning (traffic jam, camera…) now shows under the turn card instead of on top of it, where it hid the turn and the distance
- Dim the screen at night now really dims: it's half of what the screen is at, never brighter. It used to set a fixed 50%, which is brighter than most screens at night (testers' group)
- Rain on the map on a clear day: outside Europe and North America the weather service's rainfall figures are estimates, and a trace of forecast drizzle put rain on the map in sunshine. A clear sky is now taken as dry, and it takes more than a trace (thanks to pc4096)
- A trip that ended by itself while you were stopped on the way (at a shop, say) is kept for 3 hours, so back in the car it's offered again: "Resume trip" on the phone, and on Android Auto a "Carry on to …" card that starts the route by itself after 10 seconds unless you tap "Not now", like Waze. Also a "Carry on" button in Android Auto's own row, for rotary knobs (thanks to pc4096)

## 1.0.839 — 23 Nov 2026

### New
- Picture in picture on phones: on a route, going to the home screen or another app keeps the map going in a small window, with the next turn and the time left, like Google Maps. Tap it to come back. Settings › While driving › Picture in picture (on by default; not on head units, or while Android Auto has the map) (thanks to Srikanth1022v, #301)
- Traffic colours on your route line and on the trip card's route bar now blend into each other where the traffic changes, instead of changing in one step. The same colours as before; Settings › On the map › Blend traffic colours to switch it off (#334)
- Voice through the phone speaker: Settings › Sound & voice › Voice comes out of › Phone speaker keeps the spoken directions and chimes on the phone while music plays over Bluetooth (Android 9 and later; not for Android Auto, which uses the car's speakers) (thanks to benkkwok, #314)
- Turn card sizes: new sliders under Settings › Screen & sizes › Advanced display sizes (and Settings › Android Auto › Advanced car-screen sizes for the car screen): "Turn arrow size" (the arrow on its own, up to twice as big), "Turn card width" (how far the card reaches across the map) and "Turn card height" (the room above and below the writing). The card size slider only made what's in the card bigger, not the card narrower (thanks to ZarulOfficial, #317)
- The speed limit sign flashes while you're over by more than a margin you choose: Settings › Alerts › Flash the sign when over, with one margin for towns (limits up to 60 km/h or 40 mph, 10 by default) and one outside them (15 by default), in km/h or mph or as a share of the limit (thanks to desko1973, #323)
- Live fuel cost: what the trip has really cost so far, from the distance you've driven, as a line under the trip card's figures (phone, head unit and Android Auto), and the total on the arrival card. It uses the economy and price you've set for the fuel estimate; off by default, under Settings › Fuel & charging › Live fuel cost (thanks to ZarulOfficial, #316)
- Android Auto: the search bar and places can fold away after 30 seconds to 5 minutes without a touch, for a clean map; a touch anywhere brings them back. Settings › Android Auto › Hide them after (Never by default) (thanks to ZarulOfficial, #315)
- Android Auto: Cool running, for phones that get hot. 30 frames a second, a flat map with the lighter detail, and no street lamps or falling rain or snow. "Automatic" turns it on when the phone says it's getting hot and off once it's cool; "Always" keeps it on. Settings › Android Auto › Cool running (Off by default) (thanks to TheDMAl, #327)
- New switch in Settings › Sound & voice › Voice and volume: "Play the voice like the chimes". On head units that lower the music for the beeps but not for the spoken directions, the app now plays the voice itself, the way it plays the chimes, so the music is lowered for it too. Off by default (thanks to bluelions25, #331)

### Fixed
- Send feedback (and Request a language) on a short, wide head unit screen: the window now scrolls, so its Send and Copy buttons can be reached; they were below the bottom of the screen (thanks to bluelions25, #329)
- Picture in picture: your arrow sits low in the small window, so more of the road ahead shows, and clear of the time along the bottom (it was in the middle)
- Picture in picture: the map now zooms out and your arrow shrinks to suit the small window (and again if you resize it), so the road ahead can be seen; both go back to normal when the app is full size again
- The upright phone's trip sheet: End is now the round red X, as it is everywhere else, instead of a wide red "End" button (thanks to Dotancom, #318)
- Android Auto with a rotary knob: with "Search bar and places on the map" off (the setting for knob cars), Stop, sound and Report stay in Android Auto's own row of buttons, where the knob can reach them. Touching the screen while parked used to move them onto the trip card, out of the knob's reach (thanks to corocota1975, #333)
- Your position when the app opens: an old remembered GPS position (from your last drive, say) is no longer taken for a live one. Standing still at the start, the arrow stayed where the phone last was until you drove off; it now moves to where you are as soon as the phone knows (thanks to neilch0111, #300)
- The next services is a card of its own under the turn card again (phone, head unit and Android Auto), instead of a line joined to the bottom of the turn card
- Android Auto: "Set home" and "Set work" now save the place you pick. Before, they started a route to it and the slot stayed empty (thanks to TheDMAl, #326)
- The over-the-limit chime now sounds once when you go over, like other navigation apps, instead of every 9 seconds for as long as you're over. It sounds again once you're back at the limit, or when the limit changes (thanks to TheDMAl, #327)
- Search: a result far away no longer comes before a nearer street or shop that matches as well (a city 700 km off used to be listed first). A place searched for with its town still comes first (thanks to TheDMAl, #327)
- The coming speed limit change now shows about 15 seconds before it (at least 250 m), instead of up to 45 seconds early in town (thanks to desko1973, #319)
- "Police directing traffic" in Polish now reads "Ruch sterowany przez policję", and it no longer shows in English when TomTom sends it in English (thanks to desko1973, #332)
- "Walk back" to your parked car now opens walking directions in Google Maps. On some phones it opened a driving app instead (thanks to Dotancom, #320)
- The car park lines near the end of a route no longer open and close over and over on the turn card (Android Auto and the phone) (thanks to Dotancom, #324)

## 1.0.827 — 23 Nov 2026

### Fixed
- Settings' live map preview re-centres on you when it opens and uses a gentler view, zoomed out as far as the 3D buildings still show, in its short box, so it shows your map instead of mostly sky (it also showed the wrong place if you'd moved the map)

## 1.0.825 — 23 Nov 2026

### Fixed
- Street lamps the app places along streets (where few are mapped) no longer stand in the road: at a dual carriageway or a junction, the left kerb of one road could be on another; a lamp is now only placed well clear of every street's middle (#296)
- Settings' live preview: a long "Live preview" label (Polish, say) no longer runs under the Day / Night / Now tabs

## 1.0.822 — 23 Nov 2026

### Fixed
- Voice channel (Settings › Sound): three more choices, Notification, Alarm and Ringtone, for head units that play the navigation channel at the music's volume; some units call one of these Broadcast (#307)
- Settings tidied: everything that sets the map's angle (tilt, tilt with speed, flatten at turns, the traffic view when stopped) is now together in Light & 3D › Map view; where your arrow sits is in Your arrow; the lane data diagnostics switch is in Performance › Diagnostics
- Fewer boxes over the map: the average speed check, next services, car parks near the end, a lorry's limit ahead and advice for the conditions are now lines along the bottom of the turn card instead of cards stacked under it (only as many as leave the trip card clear on a short screen), and "Faster route found" is a strip across the top of the trip card instead of a box above it. On Android Auto and the app
- New portrait layout (on by default; Settings › Screen & sizes): on an upright screen with no route, just the search bar at the top with Settings beside it, and the map buttons half-way down the clear map; Home, Work, your places, the music controls, the road name while driving and notices are in a sheet along the bottom, pulled up (or its handle tapped) for your recent places. Everything keeps its own look
- Portrait sheet: the weather now and the cheapest of your fuel nearby (with Fuel Finder set up; tap to go) as two small chips, and where you parked while you're away from the car; pulled up, a place sent from your phone (it opens the sheet) and the drive to Home and Work now with any traffic
- Portrait sheet: "Leave by 08:04 for Work" from 45 minutes before the time you usually set off for Home or Work (learnt from at least three of your trips there), earlier by any traffic on the way; and a line when you're outside every map you've downloaded, to get this area
- Portrait layout on a route (with New portrait layout): the trip card is a sheet along the bottom with the time left, a larger arrival time, the distance and End, pulled up for add a stop, share your arrival, overview, report, map options, the next turns and the music; in the last stretch it shows which side the destination is on and car parks near it. Roadworks and cameras are lines of the turn card, which is one slim line on long straights; warnings pop up just under it; the lanes stay in the turn card; only sound and other routes stay on the map; the speed is bottom left
- Routes to a house address now end on the street the house is on: the address point is often in the middle of the plot, and the route ended on whichever road was nearest that, sometimes the one behind the house. Mapbox's own point on the street is used where it gives one, and otherwise the nearest point on the named street
- What's new only shows changes you haven't seen yet: each card's changes are remembered, so installing a build in between (or two the same day) no longer brings the same changes back on the next card
- Settings' live map preview re-centres on you when it opens and uses a gentler, more zoomed-out view in its short box, so it shows your map instead of mostly sky (it also showed the wrong place if you'd moved the map)

## 1.0.806 — 22 Nov 2026

### Fixed
- Re-centring while stopped now gives your usual 3D view: the flat traffic view (shown after 30 seconds stopped) came straight back, so re-centre always looked top-down (#312)
- Map screen with no route: with the recents panel folded away, your arrow now sits slightly off centre away from the search bar (a third as far as with the panel down) instead of dead centre

## 1.0.804 — 22 Nov 2026

- Small fixes and improvements

## 1.0.803 — 22 Nov 2026

### Fixed
- Works on newer phones that use 16 KB memory pages (Google Play now requires this): the map libraries are switched to Mapbox's 16 KB build

## 1.0.801 — 22 Nov 2026

### Fixed
- Android Auto search: a long place name now wraps onto a second line before it is cut short, so results that start the same ("Johnsonville Fish…") can be told apart (thanks to pc4096)
- Android Auto: new slider in Settings › Android Auto › Sizes, "Speed-limit sign size", to make the limit sign bigger beside the speedometer; and the compact speedometer now follows day and night instead of always being black (thanks to pc4096)

## 1.0.799 — 22 Nov 2026

### Fixed
- The "Take it at …" sharp-bend warning now stays on screen until the end of the bend, instead of going out after 7 seconds (at lower speeds that was before the bend started) (#309)

## 1.0.797 — 22 Nov 2026

### New
- Català: Catalan, with the core wording (turn instructions, the main screens, alerts, distances); anything not translated yet shows in English, and it's chosen by itself on a Catalan phone (GitHub #310)

### Fixed
- Android Auto: roadworks ahead now show once, as the line on the turn card, instead of also popping up a second warning. New switch in Settings › Hazards: "Roadworks warnings", to turn the roadworks line and voice off (accidents and closures still warn) (#309)
- Incidents from Mapbox that say "Police directing traffic" now show in Polish, German, French, Spanish, Italian, Dutch and Portuguese instead of just "Police" (#297)
- Turn card: when a road has a name and a number (road 169, E39), the number now shows in a small badge beside the name, outside the UK (where the UK road badges already do this). Not spoken (#297)

## 1.0.792 — 22 Nov 2026

### New
- Add a stop on Android Auto in one tap: a pin button at the end of the trip card's route bar (as on the phone; it takes no extra room) opens the stops card, which now has Fuel, Charging, Food and Coffee along the route straight away; the one picked is added as a stop. Before, stops were only reached by tapping the trip card's figures, and fuel on the way was under Add a stop › Categories. It's added once to trip cards whose buttons were picked by hand too, and can be switched off under Settings › Android Auto › Buttons on the trip card
- 한국어: Korean, with the core wording (turn instructions, the main screens, alerts, distances); anything not translated yet shows in English, and it's chosen by itself on a Korean phone (GitHub #305)
- తెలుగు: Telugu, with the core wording (turn instructions, the main screens, alerts, distances); anything not translated yet shows in English, and it's chosen by itself on a Telugu phone (GitHub #302)

### Fixed
- Your own locator picture no longer shows as a white box: a picture saved with a solid white background (rather than a see-through one) now has the white around it made see-through. It's on by default and can be switched off under Settings › Your arrow › Remove white background (thanks to the #303 reporter)
- The arrival time no longer jumps up and down while you drive: the time left is now smoothed over about half a minute, so a traffic figure that flips between route refreshes doesn't swing the arrival by several minutes (#298)
- Android Auto trip card: the figures no longer run into each other ("19:206.2 …") with only one or two buttons picked; on a narrow card they now share its width and their text shrinks a little to fit
- The arrow on the route bar is smooth again: it was the map's large locator picture shrunk in one go, which left its edges jagged
- Android Auto route choice on a narrower screen: the Start (or Start demo drive) button is no longer cut off at the bottom of the card; with more routes than fit, the routes scroll instead
- Warning banners (rain, hazards and so on) now have room for a third line, so on a wide, short head unit screen (1280 x 480) the rain warning is no longer cut off (#308)
- The speed bump warning now comes at least 100 m before the bump, also at town speeds (it was about 70 to 85 m; thanks to desko1973, #309)
- Words that were always English now follow the app's language: the hazard line on the Android Auto turn card ("Roboty drogowe za 1 km", not "... in 1 km") and the card on another route ("1 min wolniej", "Podobny ruch"; thanks to desko1973, #297)

## 1.0.787 — 21 Nov 2026

### New
- Quick reports on Android Auto: a flag on the trip card opens a small panel over the map (Police, Crash, Hazard, Broken down, Mobile camera); one tap reports where you are, and it closes by itself after 8 seconds. It can be switched off under Settings › Android Auto › Buttons on the trip card (thanks to sagarraul06-glitch, #290)
- Português (Brasil): Brazilian Portuguese, with Brazil's own words (tela, celular, salvar, pedágio, rotatória, "Calculando…") and voice, chosen by itself on a Brazilian phone (thanks to wberaldo, #284)

## 1.0.785 — 21 Nov 2026

### New
- Multi-stop journey history: remember the destination and every stop as soon as the route is planned, so it can be previewed again with the same stops and fresh traffic

### Improved
- Quick reports on the map: open Police, Crash, Hazard, Broken down and Mobile camera from a button above the zoom controls, without opening Map options (thanks to ricres77, #275)

### Fixed
- Routes start straight away when TomTom refuses your key: a refused key (or a used-up daily limit) was mistaken for "no signal", so instead of switching to Mapbox the route waited for a signal that was already there, starting late or not at all, with "Weak signal" on screen. It now switches to Mapbox at once and says why (thanks to jerzdevil22, #269, #281, #291)
- The speed limit sign on the map now shows where the limit changes even when the route has no limit for the stretch you're on (common with Mapbox's data); it used to appear only rarely (thanks to SonicBjork, #257)
- Android Auto search waits for you to finish typing: it searched half a second after the third letter, and the results replaced the keyboard on some cars long before the name was finished. It now waits for a longer pause and keeps the keyboard up (thanks to joebGer19, #293)
- Android Auto no longer gets stuck in night mode after a run of tunnels or underpasses: day and night now settle for a second before the map changes, and the car screen checks every 20 seconds that it matches what the car says (thanks to joebGer19, #292)
- Malayalam wording: refine Delete, fuel use and price, fuel-stop suggestions and the map-selection label (thanks to bijindas, #244)
- Streetlights loading: queue every missing OpenStreetMap area instead of silently skipping requests while another area is downloading; carry on to the next area even when one request times out (thanks to joel941703-hash, #282)
- Roundabout direction: the highlighted path now follows the country's traffic rules, independently of the steering-wheel and screen layout settings, including the turn card, Android Auto and navigation notification (thanks to Dixet, #285)
- Route progress after rerouting: keep the completed part of the journey, so the progress bar carries on instead of jumping back towards the start (thanks to yurividal, #287)
- Speed camera warnings while navigating: only use cameras matched to the active route, not nearby cameras on parallel or opposite roads when route matching finds none (thanks to d3stiny999, #286)
- Stop signs after rerouting: clear the previous route's results, ignore late replies from the old route, and don't guess when the sign's road cannot be identified (thanks to jvricardo1, #280)
- Spanish incident labels and speed limits: translate incident badges on the phone, and clear a route-derived limit when the route has no known limit for the current stretch so live road data can take over (thanks to pimpampumpam, #283)

## 1.0.778 — 20 Nov 2026

### Improved
- Battery: on a phone, the screen now goes off as usual while you're only looking at the map, and stays on just while you're following a route (it stayed on the whole time the app was open). Head units keep it on as before
- Battery: with another app in front and no route, the map's per-frame work stops completely, instead of waking the phone at every screen refresh
- Problem reports now say what the app did in the background today: how long GPS ran (with and without a route) and how many online requests were made, by which part of the app, to track down battery drain
- Battery: a trip the phone carried on with after Android Auto was unplugged with the car parked now ends after 10 minutes of not driving, so GPS and guidance don't keep running in your pocket as you walk away

## 1.0.776 — 20 Nov 2026

### New
- Upcoming speed limits you can read: the sign on the route where the limit changes is now the same sign as your main one (the red ring, or the white board in the US and Canada), about twice the size, on a white halo, and road names move out of its way instead of covering it. The small sign by your limit with how far it is now looks like the main one too. Both are under Settings › Alerts › Upcoming speed limits

### Fixed
- The "next 3 km" hazard card no longer grows to fill half the screen: in languages with long names (Polish "Próg zwalniający"), its "next 3 km" was squeezed to a letter or two per line, so the card got very tall and jumped in size as the distance counted down. It now stays on one line, and a long name is cut short instead (thanks to ChrisSantosGarage)
- The demo drive at 2x and faster: the view now turns as fast as the demo takes the bends, instead of falling behind and showing the fields beside the route (thanks to jhahvhi)
- TomTom's map now shows names in the app's language where TomTom has them (it stayed in the local language, Arabic in the UAE, as the label translation only worked on Mapbox's map) (thanks to zaheerhakim)

## 1.0.774 — 20 Nov 2026

### New
- Home, Work and starred places on the map: as well as your favourites, Home (a house on blue), Work (a briefcase on amber) and the starred places in Your places now show on the map, and a tap opens the place with Go. Settings › On the map › Saved places has one "Saved places icons" slider for the size of them all
- The faded roads on the turn arrow sit at tidy angles: the arrow is drawn at a set angle for each kind of turn, but the other roads came at their real angles, so one could stick out at an odd angle beside it. They're now set to the nearest 45 degrees, on the side they really are

### Fixed
- The arrow stays in the middle when the recents panel folds away: with just the search bar left at the top, the arrow was pushed further to the side than with the whole panel down. Anything that ends above the arrow now leaves it centred

## 1.0.772 — 20 Nov 2026

### New
- Android Auto follows the car again by itself: if the map was moved by hand and the car then drives off, it goes back to following the car after a few seconds, so the arrow doesn't drive off the screen (thanks to fjunakovic)

### Improved
- Media controls are off on a new install (Settings › While driving › Media controls to turn them on). Anyone who already has the app keeps them as they were

### Fixed
- The map no longer zooms in and out on the way to a motorway exit: the lanes on the turn card kept vanishing and coming back between about 1.9 and 1 km before the junction (the road under you was sometimes not read in time), and the closer lane view's zoom came and went with them. Once a junction is known to be on a motorway, it stays that way (thanks to jhahvhi)
- Fuel cost on the route cards: "≈ £2.10" in place of "Fuel about £2.10", as the pump icon already says what it is, so the amount isn't cut off with two or three routes side by side (thanks to clayts450)
- The road name pill now sits above the media controls however tall they are: on a phone held sideways, with the song's name showing, they overlapped (thanks to desko1973)
- Problem reports on Xiaomi phones say when the phone's own cleaner closed the app as the screen locked, in place of "closed by you"

## 1.0.770 — 20 Nov 2026

### Fixed
- Routes to a spot held on the map no longer go down footpaths or into private sites to get close: when the spot isn't on a road open to cars (a footpath, a pedestrian street, a park or a works site), the route goes to the nearest public road and says how far away that is. Car parks and ordinary roads are left as they are (thanks to karthikeyansr-lgtm)
- Problem reports say how the app really ended: Android's own record (swiped away, closed for low memory, crashed in the map's code, not responding) is now in the report, and swiping the app away no longer shows as "closed by Android" or counts towards turning the drawing down (thanks to joel941703-hash)

## 1.0.768 — 20 Nov 2026

### New
- Speed cameras beep again just before you pass: after the warning about 500 m ahead, a short second beep comes about 4 seconds before the camera (thanks to joel941703-hash)
- Home and Work from where you are: Set Home and Set Work have a Use where I am now button, showing the address it found, so you can save it while parked outside without typing the address (thanks to jvricardo1)
- Average speed checks show how far through you are: a bar under the distance left fills as you go, green, amber when you need to ease off for the rest, and red over the limit (thanks to joel941703-hash)
- Move favourites to Your places: each favourite has Move to Your places, and Move all puts every one in a Favourites group there, so the row next to Home and Work stays short (thanks to Dixet)

### Improved
- Google Maps import goes into Your places: the places are filed in a Google Maps group, not starred, so 50 imported places fold into one row instead of filling the tiles next to Home and Work. The import button is now under Your places (thanks to Dixet and Xundey)
- Your places list: the groups are in A–Z order, and the places are A–Z until the app knows where you are (then nearest first) (thanks to Dixet)
- "Weak signal" in place of "No signal" when the phone is connected but the route service can't be reached, and the problem report now lists the last few connection problems with Android's own reason, to find out why (thanks to jerzdevil22)
- Malayalam: SUV, USA, the UK road signs and living turn card switches, Import Google Maps, the search bar settings and Recent destinations, in the wording suggested (thanks to bijindas)

### Fixed
- A favourite's star on its card: a place saved a little way from where it shows on the map (often the case with imported places) showed an empty star, and tapping it took the favourite away. The card now finds it the same way the star does (thanks to Dixet)

## 1.0.766 — 20 Nov 2026

### New
- Tamil language: add Tamil to the language selector and automatic phone-language detection, with core navigation and interface translations and English fallback for untranslated text (thanks to the tester who asked for it).

### Improved
- Speed-limit changes on the map: show a road-sign marker at the route position of the next posted speed-limit change, alongside the existing distance countdown (thanks to the tester who asked for it).
- Favourites sorting: show saved favourites alphabetically by default, with an A–Z / Nearest choice in Places & trips; Android Auto favourites are alphabetised too (thanks to the tester who asked for it).
- Android Auto built-in GPS: use the car's Car App API 3 location feed when the head unit provides it, while keeping phone GPS as an automatic fallback (thanks to the tester who asked for it).

### Fixed
- Malayalam Light & 3D settings: refine the Moonlight at night and 3D hills and valleys labels using the reviewer's suggested wording (thanks to the tester who asked for it).
- Opposite-direction hazards and cameras: tighten route matching for directionless point alerts and require line incidents to follow the route's direction, reducing false warnings from nearby carriageways (thanks to the tester who asked for it).

## 1.0.764 — 20 Nov 2026

### Improved
- TomTom map labels: use the app-selected language for translated place and road names, with the original name as fallback (thanks to the tester who asked for it).

### Fixed
- Malayalam map settings: add the suggested Malayalam labels for font names and map providers, and refine the translations for The map and HD roads (thanks to the tester who asked for it).

## 1.0.758 — 20 Nov 2026

- Small fixes and improvements

## 1.0.757 — 20 Nov 2026

### New
- Google Maps favourites import: import individual saved places from a Google Takeout Saved Places.json file, preserving names and coordinates and skipping duplicates; favourites are no longer limited to 20 (thanks to the tester who asked for it)

## 1.0.755 — 20 Nov 2026

### Improved
- Android Auto alternative routes: keep the route text at a readable size on short screens, scrolling the list when space is limited instead of shrinking the whole panel (thanks to the tester who asked for it)

### Fixed
- Android Auto alternative routes: fix the missing Compose layout import so the release build compiles (thanks to the tester who asked for it)
- Malayalam: translate the Android Auto setting label as “അൻഡ്രോയിഡ് ഓട്ടോ” (thanks to the tester who asked for it)
- False freeze reports: when a phone went to sleep or Android paused the app in the background, the problem report could record a "freeze" that never happened. Those are now ignored, so a freeze in the report is a real one (thanks to Dotancom)

## 1.0.750 — 20 Nov 2026

### New
- Favourites on the map: your saved places show as yellow stars with their names (smaller, without names, while navigating). Tap one for its card, with Go. Switch it off in Settings › On the map › Favourites on the map (thanks to Xundey)
- Name a favourite as you save it: after tapping the star on a place's card, a box filled in with its name lets you call it something of your own straight away (thanks to Xundey)
- Weather from the Met Office: in the UK, a free Met Office key (Settings › Keys & accounts › Weather) gives the current weather for rain on the map, the light and weather advice, usually more accurately than before. If it fails, the app carries on with Open-Meteo (thanks to yurividal)
- Settings › Weather: everything the weather changes is now in one place, with rain, snow and fog on the map each switched on or off separately (thanks to yurividal)
- Android Auto: Sound button on the map: a switch in Settings › Android Auto (and the car's own settings) to leave the sound button off the map when not navigating, for more room (thanks to yurividal)
- Vietnamese: the whole app in Tiếng Việt, on the phone, head unit and Android Auto, with spoken directions ("Sau 200 mét, rẽ trái", "tại vòng xuyến, đi theo lối ra thứ 2"). Picked by itself on a phone set to Vietnamese, or in Settings › Sound & voice › Language (thanks to hi3utr)
- Malayalam: the whole app in മലയാളം, on the phone, head unit and Android Auto, with spoken directions. Picked by itself on a phone set to Malayalam, or in Settings › Sound & voice › Language. Needs a Malayalam voice on the phone for the spoken directions (thanks to bijindas)

### Improved
- Android Auto: Overall size goes much further: the size was held at the most that kept the screen on the roomy side of every layout change, and the ones that only change the spacing held it to about 112-134% on most cars, whatever was set. The layout is now picked from the screen at 100%, the spacing grows smoothly, and the size is only held back where the cards would no longer fit (thanks to magnazan)
- Android Auto: the "Then…" line wraps: a long street name on the next-turn line now goes onto a second line before it's cut short (thanks to fjunakovic)
- Map names in the app's language: place and road names on the map follow the app's language where Mapbox has them, instead of the phone's, so with the app in English the map no longer shows Arabic names in the UAE (thanks to zaheerhakim)
- Traffic incidents in your language: TomTom's incident descriptions now come in the app's language where TomTom has it, and Mapbox's (only ever in English) are named in your language as an incident or police, so "Police directing traffic" no longer shows in English in Polish (thanks to desko1973)

### Fixed
- Android Auto: Recent places running under the sound button: the suggestion card and Recent rows now fit the room actually left above the bottom-left buttons (thanks to yurividal)
- Music stays quiet after an alert: the beep and the spoken alert each lowered the music and gave it back separately, and some cars through Android Auto kept it lowered. They now share one hold, given back once when both are done, and never held for more than 90 seconds. The problem report also shows when the music was lowered and given back (thanks to ajg0001)
- Android Auto: stars, street lamps and headlights by day: with a car (or Android Auto) that keeps the screen dark all day, they now wait for sunset where you are, as on the phone (thanks to bijindas)
- Android Auto: turns missing from the car's own displays: the turn arrow sent to the dashboard and head-up display is back to the plain arrow for each kind of turn, as the picture sent for a few versions made the turn disappear on VW's display (thanks to desko1973)
- Android Auto: other route cards too small: the cards on other routes ("3 min faster") came out about a third of their size on the car screen and couldn't be read; they're now the same size as on the phone (thanks to desko1973)

## 1.0.748 — 20 Nov 2026

### Improved
- One arrow size: the arrow had two size sliders, one in Your arrow & route line and one in Screen & sizes, and they multiplied each other, so turning both up made the arrow huge. There's now just Arrow size; if you'd changed both, they're combined so your arrow stays the size it was
- Overcast light is one choice: Off, In rain or snow, or Always, in place of the Overcast light and Weather light switches, which overlapped (Overcast on made Weather light do nothing)
- Map source only offers what works: the free version always uses OpenStreetMap, so the choice is gone there; Plus offers Mapbox and OpenStreetMap; and TomTom's map shows once a TomTom key is entered
- Auto-start countdown hides when auto-start is off, as it does nothing then

### Fixed
- Search with Mapbox: Keys & accounts › Use now covers search as it says, so Mapbox there searches with Mapbox too. The separate Search with setting, which could disagree with it, is gone

## 1.0.743 — 20 Nov 2026

### New
- Map brightness in Map options: a slider under Day and Night sets how bright the map is, for whichever of day and night is showing. Set each once and the brightness changes with the time of day. Day brightness is new; night brightness is the one in Settings › Light & 3D (thanks to mjdshibly)

### Improved
- Turn arrows show the real junction: the faint roads beside the arrow are now the roads that really meet there, from the route data, so a T-junction no longer shows a road straight on and a bend shows none (thanks to mjdshibly)
- Turn card progress bar: it now appears only once it starts filling, about 450 m before the turn, instead of sitting empty for kilometres (thanks to mjdshibly)

### Fixed
- Android Auto sizes above 150%: raising Overall size made the app think the car screen was smaller, so it switched to the cramped small-screen layouts (squashed cards, missing labels, a smaller speedometer) and kept more and more room for Android Auto's own buttons. The layout is now chosen from the screen's real size, Android Auto's buttons get the same room at any size, and Overall size goes only as far as that layout still fits; the setting says how far that is ("Up to 160% fits this car's screen"). Text that can't fit is cut off neatly, and the stop number badge grows with Text size (thanks to magnazan, for the detailed report)

## 1.0.741 — 19 Nov 2026

### Improved
- Turn card at motorway exits: the blue "EXIT 4" strip is gone. The exit number badge beside the road name already shows it, and the strip's arrows always pointed right, even for an exit on the left (thanks to mjdshibly)

### Fixed
- Faded lane arrows: in the big lane picture the faded arrows (lanes not to use) had brighter patches where their lines joined and where two arrows share a stem. Each lane's arrows are now drawn as one shape, so the faded ones are evenly faded (thanks to mjdshibly)

## 1.0.739 — 19 Nov 2026

### Fixed
- Roundabout arrows pointing the wrong way: on Mapbox routes the turn card's roundabout arrow often pointed somewhere other than the exit you take. It was drawn from the road's direction at the next turn after the roundabout rather than at the exit itself; the app now asks Mapbox for the exit's own position, so the arrow shows the exit you really take (thanks to mjdshibly)

## 1.0.737 — 19 Nov 2026

- Small fixes and improvements

## 1.0.736 — 19 Nov 2026

### Fixed
- Floating windows: in a freeform or split-screen window (Taskbar and similar), the app no longer hides the bars, which also hid the window's own title bar, so the window couldn't be dragged, resized or made full screen. Full screen still applies when the app has the whole screen (thanks to Grouchy_Promotion)

## 1.0.734 — 19 Nov 2026

### New
- Android Auto: Search bar and places on the map: a switch in Settings › Android Auto (and in the car's own settings) to leave the search bar, Home and Work and the shortcut buttons off the map when you're not navigating. For cars with a rotary knob and no touchscreen, which can't reach them: the map gets the whole screen, and Places (★) in Android Auto's own buttons still has Search, Home, Work and your saved places (thanks to wass0035)

### Improved
- Hazard radar without crossings: switching off Zebra crossings (Settings › On the map) now takes pedestrian crossings off the hazard radar too, so it only lists what matters to you as a driver (thanks to joel941703)

### Fixed
- Words left in English: the hazard radar (Crossing, Speed bump, School, Bend left…, "now" and "in 1.2 km"), the traffic note on the "where you're going" suggestion (light traffic and so on), its Home and Work, the average speed card, the weather "in 20 min", "then" on the turn card and "usual" on a place's speed limit are now translated into every language (thanks to joel941703)

## 1.0.732 — 19 Nov 2026

### Fixed
- TomTom incidents: almost every check for accidents, roadworks and closures from TomTom was being turned down, because the app asked for a detail under a name TomTom doesn't use. They now come through, so TomTom incidents show on the map and are announced on your route again (thanks to bijindas, who spotted it in TomTom's usage stats)

## 1.0.730 — 19 Nov 2026

### New
- Español (México): Spanish for Mexico and most of Latin America, with tú ("gira a la derecha", "toma la salida"), glorieta, gasolinera and tráfico, and a Mexican voice. Picked by itself on phones set to Spanish in Mexico, Central and South America (Argentina and Uruguay keep their own) and the US, or in Settings › Sound & voice › Language (thanks to the tester who asked for it)

## 1.0.728 — 19 Nov 2026

### Improved
- Problem reports: now include what ended the last few routes (which screen, and whether it was to Home, Work or elsewhere, never the place itself), to track down a route that cancels itself (thanks to carlb051)
- Always night in daylight: with the map set to Always night, the stars, lit street lamps and headlight beam now only come on once it's actually dark outside, so the map stays dark by day without looking like the middle of the night (thanks to bijindas)

### Fixed
- Crash picking a search result: tapping a result while "See all locations" was showing at the top of the list could close the app on some phones (thanks to DJSatan)

## 1.0.725 — 19 Nov 2026

### New
- Ukrainian: the whole app in Українська, with spoken directions, roundabout exits and voice commands. Picked by itself on a phone set to Ukrainian, or in Settings › Sound & voice › Language (thanks to Naryma, who has offered to check the wording)
- Spain: live incidents from the DGT: accidents, roadworks, closures, hazards and the connected V16 beacons of broken-down cars, from the DGT National Access Point (nap.dgt.es), free and with no key. They show on the map round you and are announced on your route like TomTom's, and work even without a TomTom key. Incidents TomTom already has aren't repeated, and the file is only downloaded again when the DGT has changed it. Catalonia and the Basque Country publish theirs separately and aren't included yet (thanks to franciscoserranoadt)

## 1.0.722 — 19 Nov 2026

### Improved
- Bolder lane view: the big lane picture before a junction has thicker arrows, lane markings and road edges, so it reads at a glance. On roads with many lanes the arrows stay a little slimmer so they don't run into each other (thanks to karthikeyansr-lgtm)
- Searched places lit up: pick a search result and the map now centres the place in the part of the screen the search bar and its card leave clear, with its building highlighted in blue (lighter at night, and raised with the 3D buildings). Places without a building just show the pin

## 1.0.719 — 19 Nov 2026

### New
- Android Auto: the place card: tap a shop or business on the car's map, or pick a search result, and a simple card shows whether it's open, how far it is and when you'd arrive, a petrol station's price or a charger's plugs, with Go (and Add stop on a route)
- Android Auto: your saved places under the search bar: Home and Work are joined by your starred places and favourites, as many as fit, with All for the rest. The list below now shows recent places only, so nothing appears twice
- Android Auto: where you're probably heading: the green suggestion card from the app ("Work · 18 min") now shows under the search bar on the car too, with Go
- Android Auto: fuel prices in Add a stop: each petrol station in the car's Add a stop list shows the price of your fuel, with a Cheapest button at the top to sort by price
- Android Auto: clean air zones and weather on the route choice: a warning when a route goes into a clean air or low emission zone, with Avoid zones, and the weather along the way on larger car screens
- Android Auto: parking and services: car parks near your destination and the next motorway services now show on the car screen, as in the app. Tap a car park to drive there
- Android Auto: Big speed limit sign: the switch is now in the car's own settings too, and works with the compact speedometer

### Improved
- Place card docked like Add a stop: tapping a search result now closes the keyboard, moves the map to the place and opens its card along the bottom of the screen (or down the driver's side on a head unit or a phone held sideways), instead of in the middle over the map. Works in day and night colours
- Arrival card figures grouped: time left, arrival and distance to go now sit together on the left of the card instead of spread across it

## 1.0.714 — 19 Nov 2026

### Fixed
- Fuel and charging costs in rupees, kroner and more: the cost on the route options is now shown in the currency of the country you're driving in, and outside pound, euro and dollar countries the price box takes the price as normally written (₹107.40 a litre), where it used to read it as paise and show the cost 100 times too small (thanks to bijindas)

## 1.0.712 — 19 Nov 2026

### New
- Send your arrival time: a new button on the trip card opens your phone's share menu with a message ready ("On my way to …, arriving about 10:42") and a map link, to send by WhatsApp, text or anything else. It shows while you're stopped, so nobody picks a contact while driving (thanks to Dotancom)
- Fuel prices in Spain: every petrol station's live prices from the Spanish Ministry for the Ecological Transition (free, no key), in the fuel list, Cheapest in Add a stop and the fuel stop suggestions. Kept on the device and refreshed every few hours, so prices still show if the service is down for a while (thanks to franciscoserranoadt)

### Improved
- Settings back button stays put: on phones held upright, the back arrow and the page name now sit in a bar at the top of each settings page instead of scrolling away, and the settings fade softly at the top and bottom edges (thanks to yurividal)

## 1.0.707 — 19 Nov 2026

### New
- Place preview: tap a shop or business on the map, or a search result, and a card shows what it is, whether it's open now and until when, Go with the drive time, Add stop, and Save, Call, Website, Share and Start here, then the address, opening hours, a petrol station's price or a charger's plugs. The details come from OpenStreetMap; Call and Website hide while you're moving (thanks to Dry-Secretary2456)
- Learns your regular journeys: the app remembers how long your usual trips (the commute, the school run) really take at different times of day, and once it has seen a trip twice it uses that for the arrival time. Kept only on your phone
- Arrival times that know the usual traffic: routes planned from your downloaded map (the free version, or anywhere without signal) now allow for the hold-ups that are normal at that time of day, more in the weekday rush hours and in towns than on motorways. Worked out on your phone, with nothing sent anywhere

### Improved
- Fuel estimate on Android Auto: the route choice on the car screen now shows roughly what each route costs in fuel or charging, as on the phone (thanks to pc4096)
- Battery now, by 1%: the − and + by the battery on the route screen now go up and down 1% at a time, and keep going while held, instead of jumping in tens (thanks to Dry-Secretary2456)
- Clearer Plus description: Settings now says Horizon Maps Plus adds detailed 3D buildings and landmarks (the free version already has simpler 3D buildings), satellite and live traffic
- Free 3D hills: in the free version, hills and 3D terrain now come from free open elevation data (Terrain Tiles on Amazon's open data programme) instead of Mapbox
- Free search, more reliable: without keys, search looks in your downloaded country pack and saved places first, and only asks OpenStreetMap's free online search when they don't have enough, and not on every letter you type. Those free services ask apps not to search as you type, and could otherwise start turning the app away
- Horizon Maps Plus uses its data more sparingly: with Plus, traffic on your route is checked every 6 minutes (4 in queues) and faster routes every 8, one route service is asked at a time, and nearby incidents and the suggested-destination card refresh less often. Routes still follow the traffic. The app with your own keys is unchanged

### Fixed
- Still navigating after parking: switching the car off within 400 m of your destination now ends the trip, on Android Auto and on the phone, even if you parked too far from the door for the arrival to be noticed. Starting the app again right by the destination no longer picks the trip back up either (thanks to pc4096)
- Music or radio stopping after directions: when a second direction came while the first was still being spoken, the app asked to lower the music again and never gave the first request back, so on some head units the music or radio stopped for good. The music is now always handed back once the voice has finished (thanks to adernev)

## 1.0.702 — 19 Nov 2026

### Fixed
- Satellite view blank for some people: since late October Mapbox has been turning away its satellite pictures for many people ("too many requests"), even well inside their limits. If you have a TomTom key, TomTom's satellite pictures now take their place automatically, with Mapbox's roads and names on top. Without a TomTom key, the app still explains what's happening (thanks to atnr, Matattack99)

## 1.0.700 — 19 Nov 2026

### New
- Street names in other alphabets spoken: when a street name is in letters your voice can't read (a Hebrew name with an English voice, say), it's now said in the phone's voice for those letters instead of being skipped. Works for Hebrew, Arabic, Cyrillic, Greek, Thai, Chinese, Japanese, Korean and more, if the phone has that voice (thanks to Dotancom)

### Improved
- Clearer map while you look around: dragging or zooming the map with no route tucks away everything under the search bar, so you can see the map. Tap the search bar or its arrow, or re-centre, to bring it back (thanks to TouristCreepy1884)
- Street lamps on Android Auto: the car screen now follows your Street lamps setting, like the trees and 3D details (thanks to ChrisSantosGarage)

### Fixed
- Android Auto not following you: with no route running and the phone locked, Android could hold back location updates, so the arrow froze or stayed where you started. Location now keeps running the whole time the map is on Android Auto (thanks to timblr1989)

## 1.0.697 — 18 Nov 2026

### Fixed
- Roundabout arrow: the arrowhead now sits clear of the ring on a short stem, so it reads as an arrow again, especially in the small icon on the "Then" line

## 1.0.695 — 18 Nov 2026

### Improved
- New turn arrows: the arrows on the turn card are bolder, bend in a smooth curve and have a notched head, with the road you're leaving shown faintly behind them. Roundabouts show the other exits faintly too, with the exit number in the middle on a soft disc. The big lane arrows are unchanged. Android Auto's turn card gets the same arrows, including the roundabout with its real exit and number (thanks to karthikeyansr-lgtm)
- Turn card corners: slightly rounder again

### Fixed
- Numbers off-centre: the exit number in the roundabout icon and the number on the round speed limit sign sat slightly high; both are now exactly in the middle (thanks to karthikeyansr-lgtm)

## 1.0.693 — 18 Nov 2026

### New
- Fuel prices in Add a stop: tap the fuel icon in Add a stop and each petrol station along your route shows the price of your fuel, with the cheapest in green and the detour time under it. A new Cheapest tab sits next to Least detour, and priced stations the map search missed are added to the list. Prices come from the same place as the fuel list (Fuel Finder in the UK, and the price services in France, Austria, Italy, Germany and NSW)

### Improved
- Add a stop: the Fuel, Charger, Coffee, Food, Services and Toilets buttons are now the same round coloured icons as under the search bar, in one row

## 1.0.691 — 18 Nov 2026

### Fixed
- Add a stop on a phone held upright: the panel and the list of places along the route now sit along the bottom, with the places shown on the map above them (the list covered them). The first screen now has the same look as the list (the same solid panel, round buttons, tiles and blue), and neither lets the map show through the text

## 1.0.689 — 18 Nov 2026

### Improved
- Headlight beam: about half as wide, so it lights the road ahead rather than the buildings either side (thanks to liamstears)

### Fixed
- Headlight beam with your own 3D model: no more odd dark patch round the car. The beam now starts at the front of your model instead of having a car-shaped box cut out of it that didn't match your model's shape (thanks to liamstears)

## 1.0.687 — 18 Nov 2026

### Improved
- Add a stop: now a panel down the side with your route still on the map, instead of a box over everything. Tapping Fuel, Charger, Coffee, Food, Services or Toilets lists those places along your route in the same panel, each with the time it adds and shown on the map, rather than adding one you hadn't seen. The arrow goes back. Search sits at the top, clear of the keyboard, and the map only zooms out while places along the route are listed

## 1.0.685 — 18 Nov 2026

### Fixed
- Offline mode: the downloaded country map now shows. With Offline mode on, Mapbox's map engine was kept off the network so strictly that it couldn't load the downloaded map from the unit itself either, leaving a blank map with only street names and traffic lights on it (thanks to Johnm76)
- Phone held upright: the turn card no longer goes off the right of the screen as a turn comes up (it now grows evenly from the middle), and the map buttons sit lower, between the turn card and the trip card, with or without the Settings button above them
- What's new: an update with no new notes no longer shows a card saying "No release notes were found"; the card only appears when there's something new to tell you

## 1.0.683 — 18 Nov 2026

- Small fixes and improvements

## 1.0.681 — 18 Nov 2026

- Small fixes and improvements

## 1.0.679 — 18 Nov 2026

### New
- Russian: the whole app in Russian (Русский), on the phone, head unit and Android Auto, with spoken directions ("Через 200 м поверните налево", "выполните второй съезд") and Russian voice commands. Phones set to Russian pick it up by themselves; others can choose it in Settings › Sound & voice › Language (thanks to Zerux)

### Improved
- Phone held upright, on a route: the turn card takes the full width and the map buttons sit underneath it, instead of being squeezed in beside it
- Phone held sideways: the big lane picture is lower on short screens, so the turn card no longer reaches down behind the trip card and hides the "Then" line (thanks to fahadfadi)

## 1.0.677 — 18 Nov 2026

### Improved
- Search with both: with a TomTom key and a Mapbox token, search now asks both at the same time and puts their results together (the same place listed once, the nearest exact match first). Before, Mapbox was only asked when TomTom found fewer than four places, so a nearer street of the same name could be missing (thanks to jvricardo1)

## 1.0.675 — 18 Nov 2026

### New
- Big speed limit sign: a new switch in Settings › Speed display swaps them round, with the speed limit sign big where the speedometer was and your speed small beside it. Your speed still turns amber and red near and over the limit (thanks to ole1993)

### Fixed
- Arriving: a route that went right past your destination and round to come back (to arrive on your side of the road) is now spotted, and the plain way is used unless it's slower. And stopping within about 40 m of your destination now counts as arriving, however much route is left (thanks to Nubber99)
- Backup: Restore no longer closes the app on a phone or unit where the usual file picker is missing. It tries the older picker, and says so if neither is there. Back up gets the same protection (thanks to franciscoserranoadt)

## 1.0.673 — 18 Nov 2026

### Fixed
- Media bar: the song's name now shows with more music apps; some send it in a different place, which left the bar saying just "Media" (thanks to bijindas)
- TomTom's map: when TomTom won't show its map with your key (even if the key still plans routes), Mapbox's map now shows instead with a note saying why. Before, the refusal was mistaken for a Mapbox token problem and no map showed at all (thanks to zedje85)
- Feedback reports no longer include your TomTom key or Mapbox token: they're blanked out wherever they appear, including in the address of a map that failed to load (thanks to zedje85)

## 1.0.671 — 18 Nov 2026

### Improved
- Choosing another route with the phone held sideways: the Routes panel sits beside the buttons (scrolling if it's long), the turn card goes to one line on the other side, the speed, Re-centre button and trip card step aside, and the map fits the routes in between. The panel no longer covers the screen or the turn card (thanks to fahadfadi)
- Other routes: tap a route once to see it (shown in yellow on the map), then tap it again to switch to it. This works in the Routes panel and on the map's route labels (thanks to fahadfadi)
- Start navigation on phones: it gets the bigger share of the row and stays on one line, and Fly over route may use two lines, so long wordings (like Dutch) are no longer cut off (thanks to smikkelvriend)

### Fixed
- Fuel cost on the route options: a price typed in euros or pounds per litre (2.15 or 2,15) is now understood as well as cents or pence (215); it was read as 2.15 cents. The same goes for the electricity price (thanks to smikkelvriend)
- Settings: the on-screen keyboard no longer covers the box you're typing in; the settings scroll above it (Android 11 and newer, with full screen on) (thanks to smikkelvriend)
- Roundabouts on the car's own displays: Android Auto is now told which way each roundabout exit goes, so a car's head-up display or dashboard draws the right exit instead of always a right turn (thanks to desko1973)
- Your own 3D model: its glow is now the same size round it as round the built-in car (with some models it covered nearly the whole screen), and the headlight beam and road name under it are placed to fit it too (thanks to Matattack99)

## 1.0.668 — 18 Nov 2026

### Improved
- Choosing another route on a phone: with the phone held upright, Other routes now opens as a panel along the bottom instead of in the middle of the map. The turn card goes to one line, the speed signs, speedometer, Re-centre button and trip card step aside, and the map zooms to fit the routes above the panel. Head units and Android Auto are unchanged (thanks to smikkelvriend)
- UK road signs on the "Then" line: the road numbers in the turn card's "Then" line now show as the same blue, green and white signs, in their place in the sentence (thanks to karthikeyansr)

### Fixed
- UK road signs: roads like A1(M) now show as one blue motorway sign instead of a green A1 with "(M)" after it, and a road number written with a space ("M 25") now gets its sign too (thanks to karthikeyansr)

## 1.0.662 — 18 Nov 2026

### Improved
- UK road numbers as signs on the turn card: motorways in blue with white, A roads in green with yellow and B roads in white with black, as on the real signs. The turn card's corners are also a little less rounded (thanks to karthikeyansr)

### Fixed
- Says why satellite or your own model didn't show: when Mapbox's servers turn down satellite pictures (a problem on Mapbox's side since late October), or can't load your 3D model, a message now says so and what to try, and the feedback report includes Mapbox's reason (thanks to Matattack99)

## 1.0.660 — 18 Nov 2026

### Fixed
- Own 3D models that were invisible: a model whose file scales itself down (common in models from Sketchfab and other sites) came out far too small to see. Models are now measured the way the map draws them, and ones picked before are measured again once (thanks to Matattack99)
- Says why satellite or your own model didn't show: when Mapbox turns down satellite pictures for your token, or can't load your 3D model, a message now says so and what to try, and the feedback report includes Mapbox's reason (thanks to Matattack99)

## 1.0.658 — 18 Nov 2026

### New
- Avoid car trains: a new switch next to Avoid ferries keeps your route off trains that carry cars, such as the Channel Tunnel shuttle and the Alpine tunnel trains. If a car train is the only way there, it is still used (thanks to Resul9704). Car trains are now also recognised from OpenStreetMap's list of car-train lines, as Mapbox gives some of them (such as Brig–Iselle) as ordinary driving. Mapbox's routes can't reliably leave a car train out, so with the switch on and a TomTom key, TomTom plans the routes (it can); without a key, Mapbox's other suggested routes are tried first

## 1.0.656 — 18 Nov 2026

### Fixed
- Satellite at night: with Night chosen (or after dark), satellite photos were dimmed until they hardly showed, so it looked as though satellite wasn't on. They now show in daylight at night (the screen's own night dimming still applies) (thanks to Matattack99)
- Your own 3D model with satellite: switching satellite on swapped the real 3D model for the built-in car picture. The model now shows on satellite too. Feedback reports also say which map is really on screen and what's drawing your arrow (thanks to Matattack99)

## 1.0.654 — 18 Nov 2026

### New
- Fuel prices in Italy: the fuel list and fuel stop suggestions show prices across Italy, from the government's own daily price list (MIMIT), with no key needed. The list is fetched at most once a day and kept on the device (thanks to TheDMAI)
- LPG (Autogas): a new choice under Your fuel. Prices show in Italy, France and Australia (NSW); elsewhere the list shows stations mapped as selling LPG (thanks to TheDMAI)
- Avoid car trains: a new switch next to Avoid ferries keeps your route off trains that carry cars, such as the Channel Tunnel shuttle and the Alpine tunnel trains. If a car train is the only way there, it is still used (thanks to Resul9704). Car trains are now also recognised from OpenStreetMap's list of car-train lines, as Mapbox gives some of them (such as Brig–Iselle) as ordinary driving

### Fixed
- Satellite view on Android Auto: the car screen now shows satellite view when it's switched on, instead of always staying on the drawn map, which made it look as though satellite didn't work. Feedback reports now also say whether satellite is on and the last error the map gave

## 1.0.650 — 18 Nov 2026

### New
- Automatic backup: Settings › About › Backup can now back up by itself once a day to a folder you choose, either replacing the last file or keeping the last 7 (thanks to bijindas)
- Clock on the map: a small clock with the speedometer, for head units whose status bar is covered (Settings › While driving › Clock on the map) (thanks to bijindas)

### Improved
- GPX tracks in backups: Back up and Restore now include your GPX tracks, with their groups, as well as your settings and saved places (thanks to bijindas)
- "Navigate" for GPX tracks: the button that drives a track now says Navigate instead of "Drive this" (thanks to bijindas)
- The moon in its real place: with "Sun in its real place" on (Settings › Light, weather & 3D), the night light and shadows now come from where the moon really is, as bright as it is full, and there are no shadows once it has set. Before, night shadows always came from the same side (thanks to dubrava4ever)

### Fixed
- Night map by day on phones: with the phone's dark mode switched on, Auto kept the map dark all day. On a phone, Auto now follows sunrise and sunset, and a new "Phone's dark mode" choice matches the phone's own light / dark setting for anyone who wants that (thanks to lukaszsakul)
- Average speed checks on Android Auto: the average speed card (your average so far, the limit, how far is left and what keeps you under) now shows under the turn card on the car screen too, not just on the phone. While it shows, it takes the place of the speed camera line, and its colours are deeper on a light card (thanks to magnazan)
- Stop signs on side roads: the "Stop sign ahead" warning no longer goes off for stop signs on the side streets you pass, only for ones on your own road facing your way (thanks to dubrava4ever)

## 1.0.647 — 18 Nov 2026

### New
- Avoid car trains: a new switch next to Avoid ferries keeps your route off trains that carry cars, such as the Channel Tunnel shuttle and the Alpine tunnel trains. If a car train is the only way there, it is still used (thanks to Resul9704)

### Fixed
- Squashed settings: in languages with long words, a setting's name could be squeezed to one word or even one letter per line when it had buttons beside it. The buttons now move onto their own line underneath when there isn't room (thanks to fjanakovic)
- Time left easier to read in daylight: on a light card the green, amber and red time left are now deeper shades, so they stand out against white (thanks to magnazan)

## 1.0.644 — 18 Nov 2026

### New
- Close Horizon Nav: a button at the bottom of Map options ends any route, stops the GPS and closes the app, so nothing keeps running in the background (thanks to pc4096)

### Improved
- Tidier Settings: While driving has its own page (road name, arrow, tunnels, media controls, locking), so Screen & sizes is shorter. Weather now sits with the light (Light, weather & 3D). Everything about the search bar is in one group, Under the search bar, and Map lettering is part of Colours and lettering. Settings search finds everything in its new place
- Choose which of your places sit next to Home and Work: each place in Settings › Places & trips › Your places has a star. Starred ones show in the row under the search bar, and a switch hides them all. Every place is still in search and the Your places shortcut (thanks to bijindas)
- Folders in Your places and Your tracks: the shortcut lists show your folders first, then what's in no folder. Tap a folder to open it, and ‹ goes back. This works on Android Auto too (thanks to bijindas)
- Fuel cost on each route: the route options show roughly what each route costs in fuel (or charging) on its own card. It used to sit at the far end of the Stops row, out of sight (thanks to pc4096)

### Fixed
- Arriving in a big car park: stopping for a minute within 250 m of your destination now counts as arriving, so the route ends when you park, not only at the shop's front door (thanks to pc4096)
- Routes left running in the background: a route still going after half an hour parked, with the app put away, now ends by itself, stopping the GPS (thanks to pc4096)

## 1.0.641 — 17 Nov 2026

### Improved
- Update card: now styled like the What's new card, showing your version and the new one, and how many changes are new, improved and fixed. "What's in it" folds open to the headlines of everything since your version. It fits a short landscape screen too

## 1.0.638 — 17 Nov 2026

### Improved
- Trip card progress bar: the coloured bar now has rounded ends
- Recent places under the search bar: all of them show in the list, which scrolls, instead of three with an "All" / "Less" switch
- Headlight under the 3D car: the beam starts under the 3D car and no longer shines over its roof, and it no longer flickers. On a route it comes on once you first move off, then stays on to the end, even when you stop at lights; with no route it shows while you are moving (thanks to liamstears)

## 1.0.636 — 17 Nov 2026

### Improved
- Turn card: the progress bar now sits a little way inside the card, so its rounded corners no longer hide the last few seconds. At a roundabout, the exit number is written large inside a bigger ring, on the turn card and in the "then" line, so the "then" line only needs the road name (thanks to karthikeyansr-lgtm)
- Add a stop from the trip card: the trip card has an add-stop button again, next to End route. It opens your stops, where you can add one on the way

## 1.0.634 — 17 Nov 2026

### New
- Help test Horizon Maps on Google Play: a one-off invitation to join the testers for the coming Google Play version, with a QR code for head units. It never shows while you are driving, and a banner at the top of Settings opens it any time

## 1.0.626 — 17 Nov 2026

### Improved
- Headlight under the 3D car: with the 3D car or the flat arrow, the beam now lies on the road under it instead of being drawn over its roof (thanks to liamstears)
- Road name at the bottom stays put: driving without a route, the road name at the bottom no longer swaps with the bubble under your arrow every time you slow down. It stays for a minute after you stop (thanks to liamstears)
- Clearer traffic note when stopped: the note now reads "Showing traffic while you’re stopped" (thanks to liamstears)
- Turn card: smaller, road-sign corners, so the progress bar along the bottom shows right to the end. A roundabout in the "then" line now shows its exit number inside the icon, so long road names fit (thanks to karthikeyansr-lgtm)

## 1.0.624 — 17 Nov 2026

### Fixed
- Driving the route the wrong way: turning round, or setting off the other way along the route, now finds a new route in about 2 seconds. Your arrow follows you instead of freezing, facing backwards, with the map standing still (thanks to jvricardo1)
- Map not appearing: if the map still hasn't loaded after 25 seconds with no error, the app now checks with Mapbox itself and says what's in the way: a blocked server (private DNS or an ad blocker), the head unit's clock, the token, or the connection

## 1.0.622 — 17 Nov 2026

### Fixed
- Arrow running into the junction: stopping at a junction no longer leaves your arrow out in the middle of the road you are turning into. The arrow slows with you and moves back to where you really are (thanks to jvricardo1)
- Night sky behind the camera notch: the starry fade at the top of the map now reaches the top of the screen, instead of starting below the notch with a hard edge

## 1.0.619 — 17 Nov 2026

### New
- Your places and Your tracks shortcuts: two new buttons for the row under the search bar (Settings › Places & trips › Shortcuts). One lists your saved places, the other your GPX tracks, nearest first, on the phone and on Android Auto (thanks to bijindas)
- Map lettering: choose a wider, bolder font for road and place names on the map (Settings › Map style › Map lettering): Roboto, Open Sans, Inter, Lato or Montserrat (thanks to karthikeyansr-lgtm)
- Stops on Android Auto: tap the trip card's figures while navigating for the stops on the way, each with when you get there. Move them earlier or later, take one off or add one, then Update route (thanks to yurividal)
- Search while navigating on Android Auto: the trip card has a search button (Settings › Android Auto › Buttons on the trip card). A place picked while driving is asked about: Add as a stop, or Go here instead (thanks to yurividal)
- "Add a stop" by voice: "Hey Google, add a stop at…" while navigating adds it as the next stop and keeps where you're going, on Android Auto and on the phone (thanks to yurividal)
- Arrival time for each stop: the car's trip card shows the next stop and when you get there, and the stops editor on the phone shows the time for each (thanks to yurividal)

### Fixed
- Voice "add a stop" replaced the destination: asking the Assistant to add a stop while navigating threw the trip away and went to the stop instead (thanks to yurividal)
- Stops set back from the road: a stop more than 80 m from the road (a pin in the middle of a car park) was never counted as reached, so the route went back to it the next time it was worked out (thanks to yurividal)

## 1.0.616 — 17 Nov 2026

### New
- Groups for GPX tracks, and tracks in the search: file your tracks in groups that fold open (the folder button on each track, in Settings › Places & trips › GPX tracks), and type a track's name in the search bar to find it (thanks to bijindas)
- Road name and heading switch separately: "Heading E" after the road name when driving without a route now has its own switch, so you can keep just the road (Settings › Screen & sizes › While driving) (thanks to liamstears)

### Improved
- Saved places all in one row: your own places, favourites and saved routes are now all in the scrolling row under the search bar, which always ends with an "Add a place" tile. The list below it is just recent places
- Getting ready for Google Play: the build can now also make a Google Play edition of the app, called Horizon Maps so it's easy to tell apart (installed beside this one, updated by Play, without the self-updater). Nothing changes in this version

### Fixed
- Google Play Protect no longer blocks installing: the media bar's song and artwork needed notification access, which Play Protect now blocks in apps installed from a file. The GitHub edition's media bar keeps back, play / pause and next without the song (thanks to desko1973)
- One headlight beam, from under the car: the beam is now a single cone at about half the brightness (it looked like two beams on top of each other), starting under the car so it seems to come from the headlights rather than the windscreen (thanks to liamstears)

## 1.0.607 — 17 Nov 2026

### New
- GPX tracks: import a .gpx file (from Komoot, Strava, Garmin or your own recording) in Settings › Places & trips › GPX tracks. Show puts it on the map; Drive follows it to the end with the usual spoken turns, carrying on from where you join it, and a reroute keeps you on the track (thanks to bijindas)
- Search as a button: with no route, the search bar and its buttons can fold into one round search button in the corner, so the map has the whole screen and your arrow sits in the middle. Settings › Places & trips › Search bar (thanks to vishnauth-bit)
- Auto zoom can be turned off: the map then keeps one steady zoom instead of following your speed and the junctions, and + and − still change it. Settings › Map style, under Default zoom (thanks to vishnauth-bit)
- Cantonese voice for Hong Kong: a new 繁體中文（香港・粵語） choice in the language list speaks the directions in Cantonese, and Hong Kong and Macau phones pick it by themselves (thanks to benkkwok)
- Media controls: back, play / pause and next at the bottom of the driving screen while music or radio plays on the head unit, from any app. Give it notification access (Settings › Screen & sizes › While driving › Song and artwork) and it shows the song, artist and artwork too. It only appears while something is playing, sits in the free space beside the trip card, and can be turned off in the same place (thanks to mrEnmi)

### Improved
- Quicker rerouting: a wrong turn is now noticed on the first GPS reading when you're clearly on another road, and the new route is asked for twice at once (the early request and a fresh one from where you are), using whichever answers first. An early request made from too far back is no longer used, as it gave a route starting behind you (thanks to karthikeyansr-lgtm)

### Fixed
- Headlight beam behind the car: at night the beam started well behind the arrow or car and shone back over it, as if the light came from nowhere. It is now drawn from the car's own spot on screen, so it comes out of the front and lights the road ahead, flat on the road at any tilt (thanks to liamstears)
- Shortcuts under the search bar can all be turned off: taking off the last one used to bring all five standard ones straight back. Now the row just goes away, and Reset brings the standard ones back (thanks to rookie2009)

## 1.0.603 — 16 Nov 2026

- Small fixes and improvements

## 1.0.602 — 16 Nov 2026

### New
- Norwegian: Horizon Nav now speaks Norsk bokmål: directions, screens, Android Auto and voice commands ("kjør hjem", "naviger til Bergen"). Pick it in Settings › Sound & voice › Language, or it follows a phone set to Norwegian (thanks to mthjensen)
- What's new, any time: missed the update notes? Settings › About & backup › Version now has a What's new button that brings the card back (thanks to leedank93)

### Fixed
- Arrow on the wrong side of a divided road: with no route running, the arrow could jump to the other carriageway when the GPS drifted towards the middle, as if driving against the traffic. It now keeps to the side going your way, even before the speed-limit roads have loaded (thanks to leedank93)

## 1.0.600 — 16 Nov 2026

### New
- Marathi: Horizon Nav now speaks मराठी: directions, screens, Android Auto and voice commands ("पुण्याला जा", "घरी चल"). Pick it in Settings › Sound & voice › Language, or it follows a phone set to Marathi. Place names on the map and in search stay in English, as Mapbox and TomTom have no Marathi (thanks to samadhanraut)

## 1.0.598 — 16 Nov 2026

### New
- Trip card as a column in split screen: in Android Auto's split screen, the trip card can now be a narrow column on the left under the turn card instead of a bar along the bottom, leaving the road ahead of the car clear. Settings › Android Auto › Trip card in split screen (thanks to Simsam53)

### Fixed
- 3D buildings switch: turning 3D buildings off left landmarks and building fronts standing, and Android Auto's map kept all its 3D buildings and trees whatever the settings. Both now follow the switches (thanks to VITMAD1964)

## 1.0.595 — 16 Nov 2026

### Improved
- Faster rerouting after a missed turn: the new route is now asked for as soon as you start to leave the old one, before it is certain you have, and with both a TomTom key and a Mapbox token both are asked at once and the first answer is used. It used to take 6 to 8 seconds (thanks to karthikeyansr-lgtm)

## 1.0.593 — 16 Nov 2026

### Improved
- Dutch wording: "Glazen panelen" is now "Transparante panelen", and the Screen and sizes summary says "transparantie" (thanks to hvdwolf)

## 1.0.591 — 16 Nov 2026

### New
- Search card on Android Auto: tapping the search bar on the car screen now opens a card over the map with Recent, Categories and Saved down the side, instead of Android Auto's full-screen search. Tap a place to go, drag to scroll, or tap the bar in the card to type on the car's keyboard, where your saved and recent places are now listed until you type (thanks to yurividal)
- Voice search on Android Auto listens straight away: the microphone button on the car screen now starts listening as soon as it's tapped (through the car's microphone where the phone allows it), and lists the results in the search card. Allow the microphone first in Settings › Android Auto › Voice search on the car screen; until then the button opens Android Auto's search screen, which has a microphone of its own (thanks to yurividal)
- Settings card on Android Auto: the settings button on the car screen now opens a card beside the map with three pages (Driving, Map, Display), switches, choices you can see all at once and − / + for sizes, instead of one long list to tap through. Cars that don't pass taps on to the app keep Android Auto's list (thanks to yurividal)
- Backups can include your API keys: Settings › Backup has a new switch, Include API keys. With it on, the backup file holds your TomTom and Mapbox keys and Restore brings them back; with it off (as it starts), neither key is in the file. Before, the TomTom key was never backed up while the Mapbox one always was (thanks to yurividal)
- Home and Work buttons can each be left off: Settings › Places & trips › Home and Work under the search bar (or the car's own settings). It applies to the app and Android Auto alike (thanks to yurividal)

### Improved
- Short car screens look like the app: on a short Android Auto screen the trip strip now has the route bar over its figures, showing how far along you are, and the speed sits bottom right, as on a phone held sideways. Split screen keeps the bare strip (thanks to yurividal)
- A smaller trip card on Android Auto: by default it now has just the button that ends the route. Route overview and Other routes are round buttons among Android Auto's own in the top corner, which fold away when they're not needed (the sound button gives way to them: Voice guidance is the first thing in the car's settings). Settings › Android Auto › Buttons on the trip card puts any of them back (thanks to yurividal)
- Top right speed position on Android Auto: the speedometer is now right in the top right corner of the car screen instead of part-way down and in from the edge. It makes way when a touch brings Android Auto's own buttons up, and comes back when they fold away (thanks to yurividal)
- Speedometer ring in the top right on Android Auto: the next speed limit now sits under the ring and the limit sign on its bottom left, so the ring itself stays up in the corner (thanks to yurividal)
- Compact speedometer: the next speed limit on the route is now inside the pill, after a thin line, instead of a second chip stacked on top of it (thanks to yurividal)
- Route choice on Android Auto: on most car screens it's now a slim column down the left, with the routes one under the other, so the routes on the map can be seen beside it. Across the bottom it covered nearly the whole of a short screen (thanks to yurividal)
- Android Auto has the app's look: the cards on the car screen now use the same colours as the map screen on the phone, and are see-through with Glass panels on (in Settings, under Screen), instead of plain solid cards (thanks to yurividal)
- Trip card on Android Auto: under the turn card, it's now the same width as the turn card, so the two line up (thanks to yurividal)
- One setting for where the speedometer goes on Android Auto: Settings › Android Auto › Card positions › Speedometer is now Bottom left, Bottom right, Under the turn card or Top right. There used to be a second one, "Speed position on the car screen", further down, and the first did nothing unless the second was on Bottom (thanks to yurividal)
- Fewer buttons on the Android Auto map: the 2D / 3D button is gone from the top corner. The view is changed in the car's settings, under Map (thanks to yurividal)
- Android Auto's Stop button: left out while the trip card's red button is on the screen, on cars that pass taps on to the app, since both ended the route. "End route" is also the first row of the car's own settings (thanks to yurividal)
- Search on Android Auto: the list shows a spinner while it's searching, and says when nothing matched instead of "Searching…" for good. (thanks to yurividal)
- Arrival card on Android Auto: Done, Save place, Route back and Nearest parking can be tapped on cars that pass taps on (thanks to yurividal)

### Fixed
- Missing translations: in 20 of the languages (including Swedish, Turkish, Arabic and Kannada), the newest settings such as Groups and Top speed for arrival times were still in English. They are now translated
- Favourites in settings: a favourite's name and address no longer squeeze into a one-letter column beside its buttons on a phone; the buttons sit on their own line under it (thanks to yurividal)
- Speed position on the car screen (Settings › Android Auto on a phone): the choices ran off the side of the screen, so Top right couldn't be seen without swiping the row. They now wrap onto a second line (thanks to yurividal)
- Alerts on Android Auto: an alert beside the turn card (a sharp bend, a camera) could overlap the turn card's edge. It now starts where the turn card ends (thanks to yurividal)
- Arrival card on Android Auto: it now comes up top left, where the turn card was, instead of the middle of the map (thanks to yurividal)
- Other routes on Android Auto: the button only zoomed the map out to the grey routes. It now also opens the routes box, as in the app, listing your route and each other way with its time, arrival and how it compares; tap one to switch. The other cards step aside while it's open, so the routes on the map can be seen (thanks to yurividal)
- Shortcuts under the search bar on Android Auto: the car screen always showed the same fixed buttons, whatever was picked and in whatever order in Settings › Places & trips. It now shows yours, in your order (the first four on a short car screen) (thanks to yurividal)
- Arrival card on a short car screen: it ran off the bottom, squashing "Nearest parking" and losing the buttons. It's now lower, and drawn smaller when it still wouldn't fit (thanks to yurividal)
- Leaving Android Auto's split screen: the cards and your arrow could stay in the tile's half of the screen until the next turn. They now go back as soon as Android Auto gives the map the whole screen (thanks to yurividal)
- Search on Android Auto: a search spoken or typed just as Android Auto's voice input came up could be dropped, leaving the words in the search box and an empty list, so it had to be said again (thanks to yurividal)

## 1.0.590 — 16 Nov 2026

- Small fixes and improvements

## 1.0.588 — 16 Nov 2026

### New
- Argentine Spanish (Español rioplatense): directions and screens with "vos" and local words (doblá, mantenete, auto, estacionamiento, celular). Phones set to Spanish in Argentina or Uruguay pick it up by themselves, or choose Español (Argentina) in Settings › Sound & voice › Language (thanks to ParquePatricense)

### Improved
- Saved places while driving: your own places and favourites now follow Home and Work in the row under the search bar, which scrolls sideways, so they are one tap away even while you drive and the Saved & recent list is folded away (thanks to Seali7Aut)

## 1.0.586 — 16 Nov 2026

### Fixed
- Full screen round the camera: on phones with a camera notch (such as the Samsung S24 Ultra), full screen left a black band across the top. The map now runs right up round the camera, while the cards and buttons stay clear of it

## 1.0.584 — 16 Nov 2026

### Fixed
- Day and night on a phone: Auto now simply follows the phone's own light or dark setting. For the map to change at sunrise and sunset instead, pick Sun times

## 1.0.582 — 16 Nov 2026

### New
- Bosnian and Kannada: Horizon Nav now speaks Bosanski and ಕನ್ನಡ: directions, screens, Android Auto and voice commands. Pick them in Settings › Sound & voice › Language, or they follow a phone set to either (thanks to enesvrabac-lab and srinidhisharma)
- Groups for your places: file your own places in groups (Family, Customers…) in Settings › Places & trips › Your places. A group shows as one row in the saved list that opens to its places (thanks to bijindas)
- Top speed for arrival times: in Settings › Routes › Vehicle, set the speed you actually drive at (for vans, lorries or towing) and routes are timed no faster than that (thanks to clayts450)
- Sun times on the car screen: Day and night on Android Auto can now follow sunrise and sunset, for cars that go dark whenever the headlights are on, even in daylight (thanks to SonicBjork and nickblears-rgb)

### Improved
- Average speed checks: looked up on their own with a longer wait for busy servers, tried again sooner, and kept on your device, so a road you have driven before shows its check straight away, even with no signal (thanks to magnazan)

### Fixed
- Map dark all day on a phone: with Day and night on Auto, a phone set to dark theme kept the map in night colours in daylight. On phones Auto now follows sunrise and sunset
- Rain on the car screen: a patch between the turn card and the trip card stayed free of rain and snow. The weather now covers the whole map

## 1.0.579 — 15 Nov 2026

### New
- Swedish: Horizon Nav now speaks Swedish (Svenska): directions, screens, Android Auto and voice commands. Pick it in Settings › Sound & voice › Language, or it follows a phone set to Swedish

## 1.0.577 — 15 Nov 2026

### Improved
- Route choice on a phone held sideways: the route panel is now a column down the left with the routes shown beside it, instead of covering nearly the whole map
- Fly over route: the route panel steps aside while the flight plays, so you can see it, with a small Stop button to end it

### Fixed
- Black map after Settings or the demo: now and then only the top part of the map showed and the rest stayed black until the app was restarted. The map now always fills the screen again
- Speed limit sign off the edge: with the speed set to the right on a left-hand-drive layout, the limit sign could sit off the edge of the screen. It now always sits on the side facing the middle

## 1.0.575 — 15 Nov 2026

### Fixed
- Headlight beam: the beam now shines from the front of your arrow, rather than starting underneath it

## 1.0.573 — 15 Nov 2026

### New
- Compact speedometer on Android Auto: an optional small dark pill with the limit sign and your speed side by side (Settings › Android Auto › Speedometer style on the car screen, or Speedometer style in the car's own settings). It's small enough to sit top right even on a short car screen (thanks to yurividal)

### Improved
- Android Auto follows your settings straight away: the map theme and your own colours, map detail, your arrow or car (its kind, model, colour and size), the road name and camera sizes, the 3D extras and the light now change on the car screen as you change them, instead of after reconnecting (thanks to yurividal)
- Speed position on Android Auto: the choices are now Bottom corner, Under the turn card and Top right, each against a card or a corner instead of floating half-way up the side beside Android Auto's own buttons (thanks to yurividal)
- Android Auto split screen: while navigating, the trip strip is a bar along the bottom edge of the map's tile, centred (thanks to yurividal)
- Button size and Card size on Android Auto now also cover the trip card's buttons, the round shortcut buttons and the route choice cards (thanks to yurividal)

### Fixed
- Route choice on a phone: with Fly over route and Demo both on, they now share a row of their own, so Start navigation is no longer squeezed into a column of broken words; the route labels stay on one line, and the "Starting from" pill no longer covers the buttons
- Your arrow in the camera strip: since the Android 16 update, part of the arrow could show in the black strip at the top of the screen on phones with a camera notch. It now stays on the map
- Speed position on Android Auto did nothing on a short car screen, or with the trip card on the right: the speedometer stayed bottom left whatever was picked (thanks to yurividal)

## 1.0.570 — 15 Nov 2026

### New
- Compact speedometer on Android Auto: an optional small dark pill with the limit sign and your speed side by side (Settings › Android Auto › Speedometer style on the car screen, or Speedometer style in the car's own settings). It's small enough to sit top right even on a short car screen

### Improved
- Android Auto follows your settings straight away: the map theme and your own colours, map detail, your arrow or car (its kind, model, colour and size), the road name and camera sizes, the 3D extras and the light now change on the car screen as you change them, instead of after reconnecting
- Speed position on Android Auto: the choices are now Bottom corner, Under the turn card and Top right, each against a card or a corner instead of floating half-way up the side beside Android Auto's own buttons
- Android Auto split screen: while navigating, the trip strip is a bar along the bottom edge of the map's tile, centred
- Button size and Card size on Android Auto now also cover the trip card's buttons, the round shortcut buttons and the route choice cards

### Fixed
- What's new after skipping an update: the card no longer shows stray text like "(567, ### 1.0.567" between the notes of each version
- Speed position on Android Auto did nothing on a short car screen, or with the trip card on the right: the speedometer stayed bottom left whatever was picked

## 1.0.567 — 15 Nov 2026

### Improved
- Ready for Android 16: Horizon Nav is now built for Android 16 (as Google Play requires). On newer phones it keeps clear of the camera notch and, with Full screen off, of the status and navigation bars, exactly as before

## 1.0.565 — 15 Nov 2026

### Fixed
- Android Auto speedometer position: on shorter car screens the speedometer was always kept bottom left, whatever you chose. Settings › Android Auto › Speedometer (Bottom right) and Speed position on the car screen (Middle, Top) now move it there too

## 1.0.563 — 15 Nov 2026

### Improved
- Map preview in Settings on a phone: on the map pages (Map style, Light & 3D, On the map, Your arrow) the live preview now stays at the top while you scroll the settings, as it does in landscape, so you can see each change as you make it

## 1.0.561 — 15 Nov 2026

### New
- Reorder your shortcuts: Settings › Places & trips › Shortcuts under the search bar now has a "Your order" list with up and down arrows to move each one

### Fixed
- Shortcuts in Settings on a phone: the buttons now wrap onto as many lines as they need, instead of the last one being squashed into a column of single letters

## 1.0.559 — 15 Nov 2026

### Fixed
- Camera alerts in France, Germany and Switzerland: the message saying they're switched off there now shows only the first time in each country instead of every time the app opens, and names the switch that keeps them on ("Off where they're banned" in Settings › Alerts)

## 1.0.557 — 15 Nov 2026

### Fixed
- Signing key: Horizon Nav updates are now signed with a new key kept only in GitHub Secrets, with Android's key rotation so it updates over the current version as normal

## 1.0.554 — 15 Nov 2026

### New
- Arabic, Hebrew and Urdu: the whole app, the spoken directions and the voice commands, read right to left. The inside of the turn card, trip card, search and settings is laid out right to left, while where the cards sit on the map still follows your driving side

## 1.0.552 — 15 Nov 2026

### New
- Turkish and Serbian: the whole app, the spoken directions and the voice commands are now in Türkçe and Srpski (Latin script). Pick them in Settings › Sound & voice › Language, or leave it on Phone's language

## 1.0.550 — 15 Nov 2026

### Fixed
- Always day on Android Auto: the car screen's own Always day / Always night now wins. With the phone set to Night (or to follow a dark phone), picking Always day on the car still left the car's map dark.
- Average speed checks shown as plain speed cameras: the cameras at the start and end of a check are now announced as the average speed check, instead of a "Speed camera" alert that hid it, and the check is warned about as early as a camera would be. If the search along the route fails on a busy server, the checks are now looked up on their own so they aren't missed.

### New
- Landmarks in directions: when a turn is at traffic lights or a stop sign, the turn card says "At the lights" (with the distance and road below) and the voice says "At the traffic lights, turn right onto…", or "At the second set of lights" when there's one set before it. With more lights on the way it says the distance as before. Turn it off in Settings › Sound & voice › Landmarks in directions
- Your own 3D model: Settings › Your arrow › Real 3D model › Your model loads a .glb file of your own (up to 8 MB) as the arrow, sized to match the built-in car whatever scale it was made at, with Turn to point it the way you drive and the size slider to fine-tune it. If it can't be shown, the built-in car stands in. Works on Android Auto too.

### Improved
- Trip card: the voice, sound and stops buttons are gone from the trip card, leaving just End (and chargers in an electric car). Sound is now a big button at the top right while navigating, and Voice and Stops are in Map options › This trip

## 1.0.547 — 14 Nov 2026

### Fixed
- Average speed check limits outside the UK: a check's limit was always read as British, so one mapped as "60" (km/h) showed as 95 km/h. It's now read in the units of the country the check is in, and the card never shows a limit higher than the road's own signed limit.
- Disappearing from Android Auto after an update: updating from inside the app now asks Android's installer to record Google Play as the installer, which is what Android Auto checks before listing an app from outside the Play Store. Before, an in-app update could quietly take Horizon Nav out of Android Auto (found by marcocebrian). Problem reports now include this install record.

## 1.0.545 — 14 Nov 2026

### Fixed
- Disappearing from Android Auto after an update: updating from inside the app now asks Android's installer to record Google Play as the installer, which is what Android Auto checks before listing an app from outside the Play Store. Before, an in-app update could quietly take Horizon Nav out of Android Auto (found by marcocebrian). Problem reports now include this install record.

## 1.0.543 — 14 Nov 2026

### Fixed
- Speed cameras along the route: the cameras on a planned route now show along all of it while you choose the route or start a demo, not only within 10 km of where you are. A stretch of road whose cameras couldn't be looked up (a busy server) is now tried again, instead of being skipped for the rest of the trip.

### New
- Hungarian: Horizon Nav can now be used in Magyar, chosen in Settings or picked up from the phone, with spoken directions and voice commands.

## 1.0.541 — 14 Nov 2026

### New
- Malay: Horizon Nav can now be used in Bahasa Melayu, chosen in Settings or picked up from the phone, with spoken directions and voice commands.
- Croatian: Horizon Nav can now be used in Hrvatski, chosen in Settings or picked up from the phone, with spoken directions and voice commands.

## 1.0.539 — 14 Nov 2026

### Fixed
- Headlight beam: no longer flickers or vanishes for a moment, and no longer slows the map. It now moves with the arrow the way Mapbox moves its own location marker, instead of being redrawn up to 15 times a second.

## 1.0.537 — 14 Nov 2026

### Fixed
- Closing on start: 1.0.535 closed straight away on some Android 13 head units (Unisoc), because of the new spoken roundabout exits. It opens again.

## 1.0.535 — 14 Nov 2026

### New
- Simplified Chinese, Slovak and Danish: Horizon Nav can now be used in 简体中文, Slovenčina and Dansk, with spoken directions and voice commands in each. Chinese phones now pick Simplified or Traditional by themselves.

### Improved
- Removing a report: a report made by mistake can be taken back with Undo on the "saved here" message, and tapping one of your reports on the map (phone or Android Auto) offers Remove or Keep for just that one.

## 1.0.532 — 14 Nov 2026

### New
- Greek, Czech and Finnish: Horizon Nav can now be used in Ελληνικά, Čeština and Suomi, chosen in Settings or picked up from the phone, with spoken directions and voice commands in each.

## 1.0.530 — 14 Nov 2026

### New
- Romanian, Basque and Traditional Chinese: Horizon Nav can now be used in Română, Euskara and 繁體中文, chosen in Settings or picked up from the phone. Directions and voice commands work in all three, and on a Hong Kong or Macau phone the Chinese voice speaks Cantonese.

## 1.0.528 — 14 Nov 2026

### Fixed
- Streets missing from the map (GitHub #78, Reddit): in some countries Mapbox's HD roads hid the ordinary streets, leaving only main roads. HD roads (lane markings, turn arrows, 3D overpasses) are now a setting under Settings › Map style, on by themselves only in the UK; elsewhere switch them on if they show properly.
- Speed limit rules abroad: away from the UK, the app worked out the usual limits from the phone's language region, so an English (UK) phone in France got British rules. It now uses the country you're actually in (GitHub).

### New
- Card positions: Settings › Screen and sizes › Card positions puts the turn card top left or right, the trip card under it or bottom left, centre or right, and the speedometer bottom left or right, with a live picture as you choose. On Android Auto (Settings › Android Auto): the trip card and speedometer (GitHub).
- Start from here: press and hold the map, then Start from here, and routes are planned from that spot instead of your GPS position (a "Starting from …" pill shows until you tap it, or until you drive off with a GPS fix) (GitHub #88).

## 1.0.524 — 14 Nov 2026

### Fixed
- Searching by name or address with a TomTom key: if TomTom's classic search refuses the key (newer keys can come with only the newer "Orbis" APIs), the same search is now tried on TomTom's Orbis service, so shops, places and addresses are found again instead of only postcodes. If TomTom refuses both, the app now says why once, instead of quietly showing thin results.

### New
- Sharp bend warnings: bends that need slowing for are striped yellow with black chevrons on the route, and about 9 seconds before each a yellow chevron sign says "Sharp bend · take it at 25 mph" with a chime (only when you're going faster than that). Worked out from the route's shape; junction turns don't count. Settings › Warnings › Sharp bends.
- Headlight beam: after dark, a soft cone of light lies on the road ahead of your arrow while you're moving, longer at speed. Settings › Your arrow › Headlight beam at night.
- Destination lit up on arrival: the building stays lit while the arrival card is up, its entrance (the side nearest where you pulled up) gets a marker, and a dotted line shows the walk from the suggested parking. Settings › Arrival › Light up your destination.

## 1.0.522 — 13 Nov 2026

### Fixed
- Speedometer on short Android Auto screens: it now stays put in the bottom-left corner, with the one-line trip strip beside it while navigating. In the bottom right it slid with Android Auto's zoom buttons, covered the Mapbox logo and moved up the side to make room for the trip strip (GitHub #67).

## 1.0.520 — 13 Nov 2026

### Fixed
- Arrow back in the middle with the cards folded: on a wide screen, with Home, Work and Saved & recent folded away (just the search bar left), the arrow now goes back to the middle, as in Waze; it stayed off to the side because the search bar on its own still counted as a card beside it (GitHub #79).

## 1.0.518 — 13 Nov 2026

### Fixed
- Rain and snow on Android Auto: Weather effects now show on the car screen too (they were only ever drawn on the phone), along with the weather haze towards the horizon.
- Rain effect missing while it rained: the effect went by the hour's weather summary, which often says "cloudy" during showers. It now also checks the rain and snow actually falling in the current quarter hour, and looks every 10 minutes instead of 20.

### New
- Demo drive controls: while a demo plays, the map shows its speed (tap to switch 1×, 2× and 4× without restarting), a skip-to-the-next-turn button (jumps to about 250 m before the next junction) and a stop button. On Android Auto: End demo, the speed, Skip turn and Settings.
- Demo on the route choice: with the demo drive switched on, a Demo button sits beside Start; choose it and Start (or the countdown) begins the trip as a demo drive. On Android Auto too.

## 1.0.516 — 12 Nov 2026

### Fixed
- Lane arrows at back-to-back roundabouts: on the way into the first of two roundabouts close together, the lane picture showed the second one's lanes. Each turn now only shows its own lanes.

## 1.0.514 — 12 Nov 2026

### New
- Keep the arrow to the side: a new switch (Android Auto settings, and Settings › Screen & sizes › While driving) keeps the arrow off to the side on a wide screen when the cards fold away, instead of gliding back to the middle.

### Improved
- Chime volume: on the head unit the speeding, limit-change and camera chimes now play on the same channel as the spoken directions (they were on the music channel at full strength), so the head unit's volume turned during a direction turns them down too. Settings › Sound & voice › Chime volume sets them against the voice, with a sample beep.

## 1.0.512 — 12 Nov 2026

### Fixed
- Headlights mode on Teyes and FYT-type units: these units pass the lights on in their own setting instead of switching Android's night mode, so Headlights never went dark. It now reads that too, with a "Lights signal is reversed" switch for the few units that have it the other way round.

### New
- Slovenian: the whole app, spoken directions and voice commands are now in Slovenian (Settings › Sound & voice › Language, or it follows the phone) (GitHub #75).

## 1.0.510 — 11 Nov 2026

### New
- Trip bar on the driver's display: with a route, the map behind the steering wheel shows time left · distance · arrival in a small bar at the bottom centre, as Google Maps does.

## 1.0.508 — 11 Nov 2026

### Fixed
- Wrong-way warnings on divided roads: a GPS drifting towards the middle no longer puts the arrow on the other carriageway or warns that you're going the wrong way. The warning now needs a sharp fix, no road your way nearby, and is never given while you're following your route.
- "Going to …?" suggestion: switching off "Suggest where you're going" now hides the habit suggestion too (GitHub #73).

### New
- Android Auto matches the phone: Day and night on the car now has "Same as your phone", so the car screen goes light or dark with the phone (GitHub #69).

### Improved
- Driver's display map: the map behind the steering wheel is zoomed further out (and further still at speed), the arrow follows the car's Arrow size, and the car settings have a new "Driver's display zoom" (Closer to Furthest out).

## 1.0.506 — 11 Nov 2026

### Fixed
- Traffic pill position: the "Traffic round you" pill sits at the top between the turn card and the map buttons when there's room, and otherwise just above the arrival time card instead of over it.

## 1.0.504 — 11 Nov 2026

### Fixed
- Trip card showing through the add-a-stop panel: the time, arrival and distance card now steps aside while the add-a-stop (or all locations) panel is open, and comes back when it closes. Searching a shop also leaves out places that only mention it (a Western Union counter inside a Sainsbury's).
- Android Auto on small screens and split screen (#67): the car screen now picks its layout from the space Android Auto leaves for the map instead of shrinking everything. On a short screen (like 800 × 480): a smaller search bar, Home and Work as slim pills, one row of shortcuts plus ⋯, icon-only Report and Places buttons, a narrower turn card with the lanes inside it, a one-line trip card and a smaller speed sign, laid out side by side so nothing overlaps. In a split-screen tile: just the turn, a one-line trip strip and the speed.

## 1.0.500 — 11 Nov 2026

### New
- Add a stop, seen along your route: when adding a stop, "See them along your route" (or the keyboard's search key) shows every match on the map along the rest of the route, each labelled with the time it adds, in a panel sorted by Least detour, Soonest or Nearest, with how far ahead and how far off the route each one is. Tap one, then Add as a stop. On Android Auto it's a list sorted by detour.
- Bulgarian: the whole app, spoken directions and Android Auto, in Settings › Sound & voice › Language (or follows the phone). Voice commands work in Bulgarian too. Spoken directions need a Bulgarian text-to-speech voice installed (Google's has one).

## 1.0.498 — 11 Nov 2026

### Fixed
- "Traffic round you" over the search box: the stopped-in-traffic view now only comes on after you've been driving (not with the phone lying still, e.g. when sharing a place from another app), its note sits at the bottom where it can't cover the search box, and tapping it (✕) goes back to the normal view.

## 1.0.496 — 10 Nov 2026

### Fixed
- Mapbox logo halfway down the car screen: on Android Auto it was pushed down by a gap meant to clear the phone's top bar, made bigger by the car display's high density. It now sits in the corner.

## 1.0.494 — 10 Nov 2026

### Fixed
- Wrong side on arrival: "your destination is on the right" for a place on the left. The side is now worked out from where the place actually is against the way you're driving, and the route service's own left / right is only used when that's too close to call.
- Speed limit sign squashed on Android Auto: the US and Canadian board's words are sized from the sign itself, so a larger car-screen text size can't squash them; the board is a little bigger next to the speedometer; and the next-limit tag above no longer overlaps it, and shows the board instead of a round sign in the US and Canada.

## 1.0.492 — 10 Nov 2026

### Fixed
- Your own locator picture on Android Auto: the car screen now shows your picture too, instead of the arrow.

### New
- Delay labels on queues: each queue of a minute or more ahead on your route gets a small "+8 min" pill where it starts, red for heavy traffic and amber for slow. While choosing a route, the other routes' queues show too, dimmed. Each one goes once you're past it.
- Speed limit changes, your way: Settings › Alerts › Speed › How: chime and voice, voice only, or chime only. With both, the voice now waits for the chime to finish so it isn't lost under it.

### Improved
- Arriving on your side without going round the block: when arriving on the kerb side of your destination would mean an extra loop of turns at the end, the route is checked without it, and the simpler one is used when it's clearly quicker or shorter (e.g. straight on and turn across into the drive).
- Street lamps where they really are: the lamps on the map now come from OpenStreetMap online too (not only from an offline pack), so real lamp positions show wherever people have mapped them. Guessed lamps fill in only the gaps, and roads OpenStreetMap marks as unlit stay dark. In cities with every lamp mapped, guessed ones only go on roads marked lit. Fetched once per area, kept for a month, never in offline mode.

## 1.0.488 — 10 Nov 2026

### New
- Prefer simpler routes switch: Settings › Routes › Choosing a route. When a route is only a minute or so slower but has far fewer turns, it's picked first, and it's now labelled Simplest (it used to say Shortest, which made it look like the app defaulted to the shortest route). Switch it off to always start on the fastest.

## 1.0.486 — 10 Nov 2026

### Fixed
- Crash tapping a place on the map: tapping a place that has no name in Mapbox's data closed the app. Nameless places are now ignored, and anything else going wrong in a map tap can no longer close the app.

## 1.0.484 — 10 Nov 2026

### Fixed
- Lane picture under the turn card on Android Auto: on a short car screen it ran on underneath the trip card. It now shrinks to fit the gap, and is left out when even a small one wouldn't fit (the lanes still show in the turn card).

### New
- Choose the trip card buttons on Android Auto: Settings › Android Auto › Buttons on the trip card turns Overview, Other routes, Sound and End on or off, with a Normal, Large or Extra large button size. Fewer buttons make the card narrower, so more of the map stays clear.

## 1.0.480 — 10 Nov 2026

### Fixed
- Slip-road turns count down to the slip road: when the turn is at the far end of a slip road (common where a main road has no exit numbers), the turn card, the lit lane and the voice now count down to where the slip road leaves the main road ("take the exit on the left"), then to the turn at the end of it. They used to count down to the far end, past where you had to move over.

## 1.0.478 — 10 Nov 2026

### New
- Thai, Japanese and Indonesian: the whole app, spoken directions and Android Auto, in Settings › Sound & voice › Language (or follows the phone). Voice commands work in all three too. Directions are spoken with the phone's or head unit's own voice for that language, so it needs a Thai, Japanese or Indonesian text-to-speech voice installed.

## 1.0.476 — 9 Nov 2026

### Fixed
- Dashboard and head-up display in feet: on Android Auto, the car's own dashboard and head-up display now show feet close to a turn (then miles), the same as the app, instead of yards.

### New
- Save route: the bookmark on the route options is now Save route. It keeps the destination, your stops and the road you picked ("Croke Park via M9"). Saved routes show under the search bar (and in Places on Android Auto); tap one to plan the same way again with that day's traffic, swipe it away to delete.
- Red pin where you tap: tapping or holding the map drops a red pin on the exact spot while its card is open.

### Improved
- Send to car sends the whole trip: from the route options it now sends your stops and the road you picked too, not just the destination. The car's card says how many stops are coming.
- Headlights mode follows only the lights: with Day and night set to Headlights, the map goes dark in tunnels and back to day straight after, without the sunset and sunrise tint. Settings shows whether your head unit has been seen switching with the lights, and what the lights signal says right now. The Android Auto screen works the same way when it follows the car.

## 1.0.474 — 9 Nov 2026

### Fixed
- Tapped spot hidden behind route options: on a phone, the card for a spot you tap while choosing a route (Go / Add as a stop) now shows on top of the route options instead of behind them.

## 1.0.470 — 9 Nov 2026

### New
- See all locations: search for a shop or chain (Lidl, Sainsbury's, Costa…) and, when there are several nearby, "See all N locations" shows them all. A panel lists them by Quickest (drive time with today's traffic), Nearest or On my route, and the map zooms out to show each as its logo with the drive time. Tap a pin or a row, then Go or Add as a stop. "Search this area" looks again wherever you move the map. On Android Auto it's a list.
- Logos in search results: shops and brands show their own logo (taken from their website, or a built-in list of common chains). Logos are kept on the unit after the first time, and the usual pin shows without a signal or in offline mode.

## 1.0.464 — 9 Nov 2026

### New
- Your own shortcuts: choose which round "find nearby" buttons show under the search bar (up to 5, in your order) from Fuel, Charging, Food, Coffee, Parking, Toilets and Services, in Settings › Places & trips. Reset brings back the usual ones.
- Offline mode: a master switch in Settings › Offline maps. Nothing goes online and the app stops looking for a signal, so there is no more flickering and retrying with a weak or missing connection. Everything comes from the downloaded pack. Downloads you start yourself still work.
- Add a stop while planning: hold on the map on the route options screen, then tap "Add as a stop" on the card. It goes on the route being planned, and you can add as many as you like.

## 1.0.462 — 8 Nov 2026

### Fixed
- Traffic colours that never faded: a jam or incident painted on the route line could stay red after it cleared, as each refresh was built on the already-painted line. Each refresh now starts from the route service's own traffic and adds TomTom and incidents on top.
- Missed-turn detection: made safer against GPS drift in town. It only triggers beyond the GPS's own error and at a sharper angle, so approaching a turn never sets off a reroute.
- Postcode district search: a district on its own ("M25", "B1") is also how roads are named, so it now shows third, and a search for the M25 still shows the motorway first.
- Route overview on Android Auto: the route now fills the screen instead of sitting in the top third (it left room for a panel that isn't there on the car), so it's zoomed in further and the place names are easier to read.

### New
- Italian, Portuguese and Polish: the whole app (screens, Android Auto, spoken directions, alerts and spoken commands) is now also in Italiano, Português and Polski. Portuguese uses the Brazilian voice on a Brazilian phone.
- Request a language: Settings › Sound & voice › "Missing your language?" opens a GitHub issue filled in with the language wanted, whether the person can help check the wording, and their phone's language.
- Languages (part 3c, the last part): the whole app is now in Dutch, German, French and Spanish. This adds the first-time setup, the Offline maps page, the donate and What's new screens, and the settings search (search in your language or in English). Spoken commands work in each language, such as "naar huis", "nächste Tankstelle", "signaler accident" and "ir a Madrid", with voice search listening in that language. Lorry height and weight warnings are spoken in it too.
- Languages (part 3b): Settings are now in Dutch, German, French and Spanish too. That covers every page, option, description and button, the Custom theme and Your themes, and fuel, Android Auto, keys, feedback and backup. A setting found with the settings search is still highlighted in any language.
- Languages (part 3a): the phone's main screens are now in Dutch, German, French and Spanish too. That covers the map and its buttons, map options, search, Home and Work, saved and recent places, route choice, stops, plan-ahead, arrival, nearby lists, place cards, the alert banners, the update and Mapbox key screens, ETA sharing and the app's pop-up messages. Changing the language updates the screen straight away.
- Languages (part 2): the Android Auto screens are now in Dutch, German, French and Spanish too. That covers the map buttons, trip card, route choice, Places, Search, Report, Other routes, nearby lists and car settings. The alert banners (cameras, limits, incidents, zones and the rest) are translated on the phone and in the car.
- Languages (part 1): spoken directions, voice alerts and the turn card in Dutch, German, French and Spanish, as well as English. Set in Settings › Sound & voice › Language ("Phone's language" by default). Route instructions and search results come in the same language. The rest of the app follows in the next updates.

### Improved
- Custom theme live preview: every change shows on the preview at the top as you make it, even while a slider is still moving. Nothing is kept until you press Save. Leave without saving (or press Undo changes) and the map goes back to how it was. Giving it a name also keeps it under Your themes.

## 1.0.458 — 8 Nov 2026

### Fixed
- Missed turns noticed sooner: driving straight past a turn, the arrow no longer carries on round the turn you didn't take. It follows you straight away and a new route is asked for in about 2 seconds (it used to wait until you were 40 m or more off the route).

## 1.0.456 — 8 Nov 2026

### Improved
- Traffic from both services: on a Mapbox route with a TomTom key, TomTom also times the same road at every traffic refresh. Each stretch of the route line shows whichever service says it's worse, and the time left and arrival time use the longer of the two, so a jam either one knows about is counted.
- Time left in queues: traffic is refreshed every 2 minutes instead of 3 while you're crawling along, so the arrival time catches up with a jam sooner.
- Simpler routes: when planning, a route with clearly fewer turns is chosen over one that's only up to about a minute and a half quicker, so it keeps to the main roads instead of cutting through back streets. The quicker one is still offered to pick.

## 1.0.454 — 8 Nov 2026

### Fixed
- Speeding beep on Android Auto: now plays on the navigation channel (like the spoken directions), so it is heard over the radio or the car's own music too. Before, it only reached the speakers while Android Auto was the sound source.

## 1.0.452 — 8 Nov 2026

### Fixed
- Lanes at two slip roads close together: the second junction's lanes no longer light up at the first one, which made it look like the exit to take.
- Lanes lit too generously: where Mapbox picks the lanes to be in, only those are lit now, not every lane that could work.

### New
- Postcode search: typing a UK postcode now shows the postcode itself at the top of the results (not just addresses in it), on the phone and Android Auto. A half-typed one ("SO17 1") lists the postcodes it could be, and a district ("SO17") works too.

## 1.0.448 — 8 Nov 2026

### New
- Battery estimate toggle: electric car drivers can hide the battery % on the trip card (phone and Android Auto) in Settings › Fuel › Your electric car.

## 1.0.446 — 8 Nov 2026

### Fixed
- Next speed limit: no longer shows a strange "0 in 700 m" sign above the speed when the road ahead has no known limit.
- Car turn card: the "then" line for the turn after next now shows on small Android Auto screens too.
- Pinch zoom on Android Auto: zooms smoothly around the middle of the map instead of jumping about.

## 1.0.444 — 7 Nov 2026

### Improved
- Android Auto split screen: in the narrow part of the screen the app's cards and buttons now shrink further by themselves, so they fit beside the map. The Overall size setting (Settings > Android Auto, or the car's own Settings) still sets them bigger or smaller, 40% to 300%.

## 1.0.442 — 7 Nov 2026

### Fixed
- Small Android Auto screens (GitHub, Pioneer SPH-DA160): on 7-inch 800 x 480 units the turn card left out the lanes, the junction close-up and the driving advice, as if the screen were too small. Lanes now always show on the car's turn card, and the close-up and advice show unless the screen is really short.
- Services on the route bar with the services card off: switching off Next services card now takes them off the route bar too.

### Improved
- Android Auto: Route overview and Other routes buttons on the trip card (beside sound and end), and Route overview in the car's Settings too.
- Android Auto arrow size now goes down to 30% (was 60%), for small car screens where even 60% looked big.

## 1.0.438 — 7 Nov 2026

### New
- 3D flags: a tall red flag at where you're going, and smaller amber ones at your stops, standing above the buildings so you can see them from a distance. On by default; Settings > Your arrow & route line > Route line.
- Hill shading: soft shading on hillsides, so valleys and ridges show even on a flat map, with its own day and night shades. Off by default; Settings > Light & 3D > 3D.
- What's here: holding on the map now shows a card first: the road as its own sign (blue motorway, green A road, white B road), a mini speed limit sign, what the land is and the area with their own icons and colour, how far it is from you, and Go (or Add as a stop while driving) and a star to save it. On by default; switch it off in Settings > On the map > Holding on the map to go straight there as before.

## 1.0.436 — 7 Nov 2026

### New
- Arrive on your side of the road: routes bring you to the kerb side of where you're going, so you don't have to cross the traffic (Mapbox and offline routes). On by default; Settings > Routes > Choosing a route.
- Next speed limit ahead: a small sign above the limit shows the next limit on your route and how far it is, from about half a mile away. On by default; Settings > Alerts > Speed.
- What's here: holding on the map now shows the road, its speed limit and the area first, with Go (or Add as a stop while driving). On by default; switch it off in Settings > On the map > Holding on the map to go straight there as before.
- Junction pictures: Mapbox's pictures of motorway junctions, with the lanes to use, in the last kilometre before one. Off by default (Settings > Turn card & lanes > Lanes and junctions); they only show where Mapbox has them and for accounts it offers them to.

## 1.0.434 — 7 Nov 2026

### Improved
- Horizon colours: now a cool moonlight blue at night (ground, buildings and the whole map's tint), so it's clearly different from Twilight's purple.

## 1.0.432 — 6 Nov 2026

### New
- Custom theme: a Custom tile in Settings > Map style > Colours. Pick the theme it starts from, then change the ground, water, parks, roads, main roads and buildings, and the route line's colour, separately for day and night, plus the route line's width and the night brightness. The live preview at the top shows the Day or Night colours you're editing. Save it under a name (Your themes) to pick again later, and reset a part, a day or night, or everything. It starts as exactly the theme you had, so nothing changes until you change something.

## 1.0.430 — 6 Nov 2026

### Fixed
- Traffic jams not added to the route: a jam could be announced ("Traffic jam ahead") without the time left going up or the route line turning amber or red. TomTom's incident details were read wrongly (the kind of incident as a word when it's a number, and the delay under the wrong name), and a jam with no delay given was skipped. Now every jam ahead colours the route (amber, red when it's major), and its hold-up is added to the time left when the route's own traffic doesn't already have it.
- TomTom roadworks and closures not recognised: the same misreading meant TomTom's closures and roadworks weren't known as such, so they weren't avoided or shown round about. Fixed with the above.

## 1.0.428 — 6 Nov 2026

### Fixed
- Freezing head units not helped: when the map locked the screen up and Android closed the app (the unit itself kept running), it didn't count, so the map's drawing was never turned down for that unit. A lock-up now counts, and turns the drawing down a step straight away at the next start (Lite map at a lower sharpness, then Lightest), with a message saying so.

## 1.0.426 — 6 Nov 2026

### New
- More map colours: Ember (warm and dark), Mono Night (greys, with only the route and warnings in colour), Forest, Arctic, High Contrast, Sepia, Neon, Pastel, and Match my car (a hint of your car's interior lighting colour, with how strong). In Settings > Map style > Colours.
- Light and weather: a new group in Settings > Light & 3D, with Night brightness, Moonlight at night (moved here) and its Moon strength, Shadows on or off, Sun in its real place (by day, light and shadows from where the sun really is), Overcast light (soft daylight, no hard shadows) and Weather light (greyer light when it's raining). Everything starts as before.
- Moonlight at night: a switch in Settings > Light & 3D > Light and weather. Like dusk, but from the moon: at night the map gets a low, pale blue light from one side with long soft shadows, in place of Mapbox's flat night light. The night sky, street lamps and your colours stay. Off to start with.
- Twilight map colours: a new choice in Settings > Map style > Colours: the deep purple-blue night, more purple than Horizon (its ground and buildings lavender at night).
- Tilt settings: Settings > Light & 3D > 3D view sets how far the 3D map tilts, separately for a wide screen, a tall screen and Android Auto (30° to 65°, or Auto as before).
- Default zoom: set your own normal zoom for when you're not on a route. Zoom with + and − on the map and tap "Make this my default", or use the slider in Settings > Map style, where Reset puts it back. Auto zoom still pulls out at speed and moves in at junctions, round your setting.

### Improved
- More accurate arrival times: the map now uses the actual time for each remaining road segment instead of spreading the whole journey time evenly by distance. Live incident delays are added only when they are not already included in the route's traffic estimate.
- Android Auto voice search keeps a recognised destination when the speech service reports an error after returning partial text, and also submits usable text if listening times out.
- Mapbox is now notified when Android reports low memory, giving it a chance to release native map resources and reduce the risk of freezes.
- Settings reorganised: Map look is split into Map style (colours, day and night, map detail) and Light & 3D (light and weather, 3D, tilt, sky), Glass panels and the Mapbox logo position move to Screen & sizes, and Feedback has its own group at the top of About & backup. Settings search finds everything in its new place, and settings open where you left them.
- Live map preview in settings: the map style, light, on-the-map and arrow pages show the real map at the top, so changes show as you make them, with Day / Night buttons to check the night look in daylight.
- Pictures in settings: the lane styles, where the speed display sits, and the arrow styles are shown as small pictures to pick from.
- Other routes: picking a route (or closing the Routes box) goes straight back to following you on the map.
- Behind the scenes: the light and weather settings only ever change the map from the right place in the app (a change from the car screen could have come from elsewhere and upset the map), and stop cleanly when the map closes; the driver's display, like the main car screen, now stays open when Android resizes it; the Routes box shows "Looking" while a check already under way finishes, rather than "No other routes".

## 1.0.424 — 6 Nov 2026

### New
- Other routes button: while navigating, a button on the map (under map options) folds out a Routes box, as in Google Maps: your route and each other way with its time, how it compares, arrival time, distance, the road it goes by and the traffic. Tap one in the box or on the map (where they're shown in grey) to switch. On Android Auto it's the first row in Settings, as a list you can pick from with a touch or the knob.

## 1.0.422 — 6 Nov 2026

### Fixed
- Routes through closed roads: a road closure on your route ahead now makes the route find a way round it, and known closures nearby are kept out of new routes (by TomTom, Mapbox and offline routes alike). A closure with no way round (the only road to where you're going) is still used.
- Live alternatives not always showing: they're now looked for every 2 minutes (was 3), in slow traffic too (they were skipped under about 7 mph), up to the last 5 minutes of the trip (was 10), half a minute after a reroute, and from both route services when you have keys for both.
- Android Auto split screen (GitHub #44): with Horizon Nav in the small part of the screen, only the right-hand part of the map showed, not centred, so the route and cards were out of view. The map now fits the part Android Auto gives it, and is laid out again when that part changes size.
- Arrow turning off the road at lights (GitHub #42): slowing down, the GPS's direction swings about and the arrow turned into a car park or plaza beside the road until you moved off. It now keeps your last real direction and stays on the road down to a crawl.

### New
- Other routes button: while navigating, a button on the map (under map options) shows the other ways to go any time, in grey with how they compare; tap one to switch. On Android Auto it's the first row in Settings, as a list you can pick from with a touch or the knob.
- Roadworks and road closures round about (GitHub #45): with a TomTom key, roadworks and closures within about 7 km are shown on the map whether or not you're on a route, as Google Maps and Waze show them (before, only those on your route showed).

## 1.0.420 — 6 Nov 2026

### New
- More map colours: Ember (warm and dark), Mono Night (greys, with only the route and warnings in colour), Forest, Arctic, High Contrast, Sepia, Neon, Pastel, and Match my car (a hint of your car's interior lighting colour, with how strong). In Settings > Map look > Colours.
- Light and weather: a new group in Settings > Map look, with Night brightness, Moonlight at night (moved here) and its Moon strength, Shadows on or off, Sun in its real place (by day, light and shadows from where the sun really is), Overcast light (soft daylight, no hard shadows) and Weather light (greyer light when it's raining). Everything starts as before.
- Moonlight at night: a switch in Settings > Map look > Light and weather. Like dusk, but from the moon: at night the map gets a low, pale blue light from one side with long soft shadows, in place of Mapbox's flat night light. The night sky, street lamps and your colours stay. Off to start with.
- Twilight map colours: a new choice in Settings > Map look > Colours: the deep purple-blue night, more purple than Horizon (its ground and buildings lavender at night).

### Improved
- Horizon colours: a little more lilac.

## 1.0.413 — 6 Nov 2026

### New
- Glowing buildings: a switch in Settings > Map look > 3D. At night the buildings glow blue from within, with a Glow slider to turn it up or down (it lights the buildings only). They keep the shape of Mapbox's own, with the same slightly rounded corners and edges. While they glow, the detailed building fronts are hidden; landmarks stay. Off to start with.

## 1.0.411 — 6 Nov 2026

### Improved
- Android Auto with a rotary knob or buttons: a Places button is now on every car's top row. It opens a list the knob can move through, with Search first, then the fuel, food and parking shortcuts and saved places (the search bar and chips drawn on the map can't be reached by a knob).
- Android Auto Settings while navigating: the Settings button now stays while you navigate (Stop, Sound, Report, Settings). 2D / 3D has moved to the first row of the car's Settings.

## 1.0.409 — 6 Nov 2026

### New
- Custom map colours: a Custom tile in Settings > Map look > Colours, with an editor over the live map. Day and night each get their own colours for the ground, water, parks, roads, main roads, buildings, coloured areas and labels, plus night brightness, an overall tint, glowing buildings and underglow. It starts as the theme you had, so nothing changes until you change something.

## 1.0.406 — 5 Nov 2026

### New
- Moonlight map colours: a new choice in Settings > Map look > Colours. At night it's Horizon's night, with the buildings a clearer blue and a soft blue glow on the ground round each one, as if light spills out of them. By day it's the same as Horizon.

## 1.0.402 — 5 Nov 2026

### New
- Moonlight map colours: a new choice in Settings > Map look > Colours. At night the map is a lighter blue, like Google Maps at night, and the buildings are a brighter blue that looks softly lit from inside (a softer, even night light with no hard shadows). By day it's the same as Horizon.

## 1.0.400 — 5 Nov 2026

### New
- Speed camera size: a slider in Settings > On the map > On your route, from 50% to 350%, to make the red speed camera badge on the map smaller or bigger (on the head unit, phone and Android Auto).

## 1.0.398 — 5 Nov 2026

### Fixed
- Crash with the driver's display: on cars that show the map behind the steering wheel (seen on a Jaguar), the app could crash as soon as Android Auto started, because that map had nothing to tell it when to start and stop. It now has.

### New
- Twilight map colours: a new choice in Settings > Map look > Colours. It's the Horizon colours as they were, with the deeper purple-blue night.

### Improved
- Horizon colours: the night map is now a dark slate blue with just a touch of purple (less obviously purple than before), with the buildings a lighter slate blue. Same brightness as before. The old purple look is now called Twilight.

## 1.0.396 — 5 Nov 2026

### Improved
- Horizon theme at night: buildings now stand out lighter than the ground instead of being the same shade, on the phone, head unit and Android Auto. Day keeps its own colours.

## 1.0.388 — 4 Nov 2026

### Improved
- Horizon theme at night: buildings are now a soft lavender-blue, a step lighter than the ground, instead of the same dark shade as it, so they stand out (walls and roofs still take the light and shadow). Day keeps its own building colours.

## 1.0.386 — 4 Nov 2026

### Fixed
- Fuel prices on Android Auto: euro and Australian prices showed as pence ("178.9p"); they now show the local way (€1.789, 189.9c).

### New
- Charger availability: the charging list shows how many chargers are free right now ("8 of 12 free", red when none are), with each charger's top power and plug types, and the suggested charging stop on a long electric trip says how many are free there. Live counts use your TomTom key, where the charger's operator shares them; others say "No live info".
- Lorry check: with Lorry chosen, the route choice checks the height, weight, width and length limits along the whole route in the background and says "no limits under your lorry" or which it found (e.g. "1 low bridge (3.9 m)").
- Lorry parks: a "+ Lorry park" stop on the route options, and Lorry parks in place of Parking on the map page, finding lorry parks and services that take lorries (from OpenStreetMap), with opening hours, spaces and showers where mapped.
- Speed sign position on Android Auto: bottom, middle or top of the side, separate from the phone's (Settings > Android Auto, or the car's own Settings > More settings).
- Send a crash report from Settings: the problem report now has a Send report button, which sends it with your unit's details like Feedback does.

### Improved
- Parking at your destination: the car parks offered near the end of a trip now show their price, opening hours and spaces where OpenStreetMap has them.
- Your car on the phone: the phone now remembers where you parked at the end of any drive (not only after Android Auto), and the "Your car" card offers Walk back once you've walked away from it.
- "Hey Google, navigate to …" on Android Auto: a place asked for by name or address now starts its route to the top result by itself (the route choice shows where to, with Cancel), instead of leaving a list to tap while driving.

## 1.0.384 — 4 Nov 2026

### Fixed
- Turn notification with Android Auto on: only the car screen updates it now, so it no longer flicks between two slightly different distances.
- Speed cameras on a route are matched again whenever a fresh search finds different cameras, not only when the number found changes.
- Feedback report: it now lists the lanes for the next turn exactly as the route data gives them (which way each lane goes, and the ones to use), so a junction with the wrong lane arrows can be traced.

### Improved
- Android Auto settings: on cars that only allow a few rows in a list, the rest now go on a "More settings" page (the last ones used to be cut off). The most used come first: voice, map direction, day and night, route options. "Locator arrow scale" is now "Arrow size" and only changes the car screen's arrow (it used to change the phone's arrow too), and "Map UI scale" is "Overall size", matching the app's Settings > Android Auto.
- Settings tidied: speed camera icons (On the map) and speed camera warnings (Alerts) now say which is which, and the speed sign size says it's for this screen only (Android Auto has its own).
- Smoother lanes: while the junction's road is still being looked for, the lanes are only redrawn once it's found, instead of every second.
- Problem report: crash reports now say which version and when, and one left over from before an update says so (it may already be fixed), so an old report isn't mistaken for a new problem.
- Lane guidance on the map: all the lanes are drawn on the road again, with the lane to use lit up and its arrows and the other lanes in a darker road colour with clear white lines (so they no longer fade into the map), as the view zooms in before the junction. They're laid out on the road itself (centred on a motorway or one-way road; on a two-way road all on your side of the middle), at a slimmer width, so they no longer spill over the verge; only where the map has no road there is just your lane drawn, under the route line. The route line moves into the lit lane as you come up to the junction, so the two always line up (it keeps looking for the junction's road as you get closer, and moves over even where the lane list only starts at the junction itself, so it no longer happens only some of the time). Settings > Turn card & lanes > Lanes shown as also offers a close-up picture of the junction's lanes under the turn card, or the sign over the road from the last few versions.

## 1.0.375 — 4 Nov 2026

### Fixed
- Day and night following the head unit: its night mode is now checked every 1.5 seconds (it was every 4) and straight away when the system's night mode setting changes. The feedback report now shows when each night signal last changed, to track down units that are still slow.
- Traffic in the time left: with Mapbox routes the time left could stay green with red traffic on the map, because the delay was measured against the usual time for that hour, so everyday rush-hour traffic counted as none. The delay is now the time the amber and red stretches take over their no-traffic time, so the time left turns amber or red and shows "+X min traffic" when there is traffic. (The arrival time already included the traffic.)
- Speed cameras on a route: cameras found by the search round you are now matched to the route too, so ones the route search missed are shown and warned about. A camera now has to be within 30 m of the route's line (it was 45 m from a point on it), and one mapped twice gives one alert, so cameras on a road alongside no longer set off alerts.
- Speed cameras without a route: a camera now has to be close to the line you're driving along (within 30 to 40 m to the side) rather than within an angle ahead, which took in cameras on other roads up to a few hundred metres away.
- Road name under the arrow: it now comes from the road the map draws under you, so it changes as soon as the road does (it used to stay on the old road until the next turn, or until a new route, and could vanish when the lookups failed). On the phone, head unit and Android Auto (GitHub #35, #36).

### New
- Tilt settings: Settings > Map look > 3D view sets how far the 3D map tilts, separately for a wide screen, a tall screen and Android Auto (30° to 65°, or Auto as before).
- Full screen switch: Settings > Screen & sizes > Screen. Off keeps the status and navigation bars showing, so a head unit's own bar (climate, home button) isn't covered by the map.
- North up on Android Auto: a "Map direction" row in Android Auto's Settings switches between North up and turning with you, remembered for the car (GitHub #39).
- Fuel prices in Australia: New South Wales and Tasmania prices from the NSW government's FuelCheck, with a free API key and secret from api.nsw.gov.au, in cents a litre.

## 1.0.373 — 4 Nov 2026

### New
- Lorry routes: Settings > Routes > Vehicle can now be set to Lorry, with its height, width, length, weight, axle weight and hazardous goods. Routes from TomTom and offline routes then keep off low bridges, weight limits and lorry bans for that size; Mapbox routes use the height, width and weight. A lorry never gets a car route as a fallback. Each route shows a lorry badge: blue when every measurement was used, amber when only height and weight could be (Mapbox).
- Low bridge and weight limit warnings: for a lorry on a route, height, weight, width and length limits on the road ahead show as signs on the map, and one the lorry is over gets a red card under the turn card and a spoken warning at about 1 km and again at 300 m. On the phone, head unit and Android Auto.

### Improved
- Settings easier to scan: long lists are split under more headings (3D, Sky and satellite; Speed, Cameras, Hazards, Zones and reminders; Directions, Voice and volume; Brightness, Sizes, Speed display; and on Android Auto, Sizes on the car screen and Setting it up). Nothing has moved section, and the settings search finds everything, now including "Show petrol stations too".

## 1.0.370 — 3 Nov 2026

### New
- Next turn in the notification: while you navigate, Horizon Nav's notification now shows the turn arrow, distance, road and arrival time, marked as a navigation notification. Car launchers, smartwatches and other screens that show navigation notifications can pick it up. Switch it off in Settings > Guidance > Turn card.

## 1.0.368 — 3 Nov 2026

### Fixed
- Trip card figures running together in portrait: with an electric car (a fourth figure and a fifth button), or any time they don't fit on one line, the buttons now go on a line under the figures.
- Miles in metric settings: with kilometres chosen, settings now say km, km per kWh, litres per 100 km and cents, and the route's fuel or charging cost shows in your own currency. Saved figures stay the same.

### New
- Speed position: Settings > Screen & sizes > Speed position moves the speed limit and speedometer to the middle or top of its side (away from the cards), for when your hand covers it at the bottom.
- Map on the driver's display: on cars whose Android Auto offers it, the screen behind the steering wheel now shows the map following you, with your route (it used to show only the app's icon). Switch it off in Android Auto's Settings > Map on the driver's display.

### Improved
- Electric cars: with Electric chosen as your fuel, the map page shows Charging first and Toilets instead of the petrol Fuel button (on the phone and Android Auto). Settings > Fuel > Show petrol stations too brings it back.
- Android Auto settings: the 12 / 24-hour clock can be set from the car too.
- Search while navigating on Android Auto: the Report screen now has a Search tile, for finding a stop on the way.

## 1.0.363 — 3 Nov 2026

### Fixed
- Android Auto cards white on a dark map: around sunset the map's light dims to dusk before the car switches to night, and the cards stayed white. They now go dark with the map (unless "Always day" is picked).
- Arrow lagging behind in stop-start traffic: after stopping, the arrow now moves off again as soon as you do. It used to wait until you were going about 9 mph, or had moved up to 20 m.

### New
- Number-plate cameras on the map: Flock and other automatic number-plate (ALPR) cameras mapped on OpenStreetMap now show as a purple eye badge, within about 10 km of you as you drive. Tap one to see what it is. Shown only, no alerts; switch them off in Settings > Map.
- Smaller offline downloads: big countries now open up to show their regions in Choose an area (Germany's states, France's regions, England's counties, and regions of Italy, Spain, Poland, the Netherlands, Russia, India, Japan, Indonesia and Brazil), each a much smaller download than the whole country.
- Near you: Choose an area now starts with the area you're in (your region or state, or all of the country).
- Clock setting: Settings > Screen & sizes > Units can now set 12 or 24-hour times by hand, as well as following the device.
- Smaller offline areas: Singapore and Brunei can now be downloaded on their own, instead of together with Malaysia.

### Improved
- Cooler, longer-lasting phone: when the phone gets warm or battery saver is on, the map draws fewer frames a second (30, or 20 when hot), whatever frame rate is chosen. The feedback report now says how warm the phone was.
- Zoom out further: − now goes two steps further out than before, for an overview of the traffic around you, and that zoom is remembered too.
- North up remembered: if you leave the map north up, it opens that way next time, on the phone and on Android Auto separately.

## 1.0.361 — 2 Nov 2026

### Fixed
- Offline routes failing with "Exceeded maximum circumference for exclude_polygons": with areas to avoid switched on (such as clean air zones), offline routes failed when an area was too big for the offline router. Big areas are now left out of offline routes, and if the router still refuses, the route is planned without them instead of failing.
- Route stopping at a border: with no signal and a destination outside your downloaded maps, the route used to end at the edge of the map as if that were the destination. It now says the map ends there, doesn't announce "you have arrived" at the border, and plans the rest of the way as soon as there's signal.
- "No signal" with signal: when the head unit's date and time are wrong, every secure connection fails and looked like no signal. The app now spots this and tells you to check the date and time.
- Place names for shared offline areas: the towns and villages download now covers every country in the area, for example Singapore and Brunei as well as Malaysia, and the Gulf States pack's countries.
- Android Auto speed sign jumping: on some screens it kept jumping between beside the cards and above them as their text changed. It now stays put unless there's clearly room.

## 1.0.358 — 31 Oct 2026

### Fixed
- Update failing with "No such file or directory": trying an update again (or after an earlier try) no longer deletes the file it has just downloaded, so Update works again, including saving to Downloads for AAEnabler.
- Android Auto arrow under the cards: on cars that report their screen oddly (seen on a Uconnect 8.4), your arrow was pushed left under the turn and trip cards. It now always moves clear of them, and the feedback report includes the car screen's layout.

### Improved
- Better routes with TomTom and Mapbox together: with a TomTom key and a Mapbox token (and routes left on Auto), a new route is now asked of both at once. The quicker one comes first, and a different road from the other is offered as another choice.
- Clock times follow your device: arrival and leave-by times now use the phone's or head unit's own 12 or 24-hour setting (for example 4:52 pm instead of 16:52).

## 1.0.355 — 31 Oct 2026

### Fixed
- Mapbox key "401" errors: a refusal no longer switches the map off straight away. Horizon Nav now asks Mapbox what's wrong with the token and says so plainly (mistyped or cut short, deleted or replaced, or out of date), and if Mapbox says the token is fine the map just loads again. A token that looks cut short or mistyped is flagged as you paste it, and the feedback report says what Mapbox made of the token.

## 1.0.353 — 31 Oct 2026

### Fixed
- Map shaking when stopped: standing still at lights or parked, the map no longer drifts and turns with the GPS's small wobbles (it was worst on Android Auto, where it shook all the time). It now stays put until you actually move off.

### New
- Report on Android Auto: a Report button (where the Search button was) opens Police, Crash, Hazard, Broken down and Mobile camera; one tap saves the report where you are, as on the phone. Search is still in the search bar on the map, or at the top of Places on cars that don't pass taps on to the map.
- Zoom remembered: the zoom you set with + and − when you're not on a route is kept for next time, on the phone and on Android Auto separately. Tap Re-centre while the map is following you to go back to automatic zoom.

### Improved
- Fold away everything on Android Auto: the arrow in the search bar now folds away Home and Work and the fuel, charging, food, coffee and parking buttons as well as Saved & recent.
- Your side of divided roads: on dual carriageways and other divided roads, your arrow now sits on the side you're driving on, not whichever side the GPS happened to be nearer.

## 1.0.350 — 31 Oct 2026

### Fixed
- Closer to 3D lane guidance: where the real painted lanes are found, the lit-up lanes now start 150 m before the junction (was 110 m), the route line sits in your lane from there and bends through the junction, and a small lane bubble rides on the road just ahead of your arrow showing the lanes to use. Where the real lanes can't be matched, the overhead lane sign is shown instead.

## 1.0.348 — 31 Oct 2026

### Fixed
- The traffic view when stopped no longer kicks in while you wait at a turn, and "Your car" is only saved when the car has stopped (switching apps on the car screen mid-drive could save it).
- Mapbox's lane data on TomTom routes: Mapbox draws the lanes on the map, so its own lane list suits them best. With a Mapbox token, a TomTom route now gets Mapbox's lane list in the background, junction by junction, wherever Mapbox's route goes the same way (other junctions keep TomTom's). It uses one extra Mapbox request per route and can be switched off in Settings > Turn card. The feedback report says which lane list was used.
- Lane sign over the road: coming up to a junction with lane guidance, a sign now stands over the road at the junction, like a motorway gantry, with the lanes to use lit up. It replaces the lane strips painted across the road, which often sat a lane or two out from the real lanes. Where the map has real lane data that matches the lanes you need (on many motorways), the lanes are still painted on the road, exactly over the real ones, with the route line through them. With Demo mode on, a short message says which was used (also in the feedback report).
- Where lanes are painted on the road, the route line runs through the lit-up lanes right up to the junction and carries smoothly into the turn arrow, then eases back onto the road over the next 25 m, with no gap or step where the lane guidance ends.

### New
- Default zoom: set your own normal zoom for when you're not on a route. Zoom with + and − on the map and tap "Make this my default", or use the slider in Settings > Map look, where Reset puts it back. Auto zoom still pulls out at speed and moves in at junctions, round your setting.
- Traffic overview when stopped: after 30 seconds stopped at lights or in a queue, the map pulls back to a top-down view of the traffic round you, and goes back as soon as you move off. On by default; switch it off in Settings > On the map.
- Where you parked: when Android Auto disconnects, the phone remembers where the car was. A "Your car" card shows how long ago and how far, with a Walk button and a car pin on the map, for 2 days or until you're back in the car.
- Send places from your phone: pair the phone with the head unit once (Settings > Places & trips), then "Send to car" on the phone's route screen. The head unit offers it the next time it's on (within 12 hours) and starts it after a few seconds. Places go through a free message relay, scrambled with your pairing code.

## 1.0.341 — 30 Oct 2026

### Fixed
- Road name under your arrow: it no longer jumps to a side road for a moment at junctions (a new name now has to be confirmed, unless you've clearly turned), it clears in car parks and when it's out of date instead of showing the last road, and after an unnamed slip road it no longer shows the exit sign's text as the road name.
- Trees on Android Auto: the car map is now drawn at close to the phone's zoom, so Mapbox's 3D trees and other close-up detail show there too (it used to sit so far out that they never appeared). Map text on the car screen is a little smaller as a result.

## 1.0.339 — 30 Oct 2026

### Fixed
- Head units that restart while Horizon Nav is open (reported on a built-in Android 9 unit): the app now notices when the whole unit restarted soon after opening it or while driving, and after two it switches to safer drawing one step at a time, starting with drawing the map in the app's own window, which is gentler on some built-in units. What happened just before goes in the feedback report. The background journey-time suggestion also no longer runs the offline router, which loads large files into memory.
- Updating with AAEnabler: if you installed Horizon Nav with AAEnabler, Update now saves the new version to your Downloads folder to install with AAEnabler, so it stays in Android Auto (updating inside the app used to take it out).
- Missing 3D buildings: the clear area kept round your arrow no longer cuts through buildings. With no route there's no longer a straight strip ahead (it went through buildings on bends), and on a route the strip is narrower, so buildings in narrow streets stay.
- The offline maps page now points to Settings > Keys & accounts for the Mapbox token (it still said "Search & keys").

## 1.0.337 — 29 Oct 2026

### New
- Donate: Horizon Nav is free with no ads, and you can now support it with a donation: Settings > About > Donate, with a QR code to scan on your phone or a button to open PayPal. A one-off card also asks, a day or so after installing (never while you're driving).

## 1.0.335 — 29 Oct 2026

### Fixed
- Adding a stop on the way (fuel, coffee and so on) no longer hangs: along the route Mapbox is asked first, a few points at once, and a search that gets stuck on a slow server now gives up after 30 seconds as it should (it could spin for minutes).

### Improved
- The arrow in the search bar that folds Saved & recent away is back, and Android Auto has it too.

## 1.0.331 — 29 Oct 2026

### Improved
- Android Auto map page matches the app: Home and Work tiles with the drive time, five round buttons for fuel, charging, food, coffee and parking, and Saved & recent with your first few places (as many as fit) and "All" for the rest, in place of the long scrolling row of chips. Your arrow also sits in the middle of the clear map there when you're not navigating.

## 1.0.327 — 29 Oct 2026

### Fixed
- Fuel, parking and other nearby searches: they now use Mapbox's category search, which finds the nearest places of that kind, instead of a text search that often came back empty and fell through to the busy free OpenStreetMap servers ("HTTP 429", "HTTP 502"). Along a route, when those servers are busy, Mapbox is asked instead, and errors are in plain words.
- 2D / 3D is remembered: the map no longer starts in 3D every time if you'd left it in 2D.

### New
- 2D / 3D on Android Auto: a 2D / 3D button in Android Auto's own buttons, as in the app (while navigating it takes the Demo button's place unless Demo is switched on in Settings).

### Improved
- Android Auto speed sign: it sits right up against the edge of the screen when Android Auto's buttons hide, and just beside them when they show.

## 1.0.325 — 29 Oct 2026

### Fixed
- Android Auto trip card on wide screens: it no longer stretches right across a very wide car screen with its sound and end-route buttons hidden under Android Auto's own buttons; it's now just as wide as its figures and buttons.

## 1.0.323 — 29 Oct 2026

### Fixed
- Road name overlap: driving with no route, the road name under your arrow no longer sits on top of the "Heading NW" pill at the bottom (the pill already shows the road, so the one under the arrow steps aside while it's up).
- Junctions: the view now flattens towards 2D as you reach turns and roundabouts as intended, instead of swinging low enough to fill the screen with horizon. The junction close-up only applies at slip roads, exits and forks, where it moves closer and a little flatter.

### Improved
- Arrow centred in the clear map: when you're not navigating, your arrow sits in the middle of the map between the search panel and the buttons, instead of dead centre behind them.
- Fewer buttons on the map: just the compass and map options stay up while you drive. Zoom appears when you touch the map or stop, voice and sound are on the trip card, 3D / 2D and sound are quick switches at the top of map options, and Settings is beside the buttons when you're not navigating (and in map options at any time).

## 1.0.321 — 29 Oct 2026

### Improved
- Map buttons grouped: compass, map options, 3D and sound sit together in one panel at the top right with the zoom buttons straight under it, and Settings just to its left. If zoom would touch the speedometer on a short screen, it moves beside the panel instead.

## 1.0.319 — 29 Oct 2026

### Improved
- Map buttons grouped: compass, map options, 3D and sound sit together in one panel under the Settings button. Zoom stays halfway down the right-hand edge, and only moves up beside the panel if it would touch it or the speedometer.
- Car types for the real 3D model: the hatchback, estate, SUV, pickup, van and sports car now have their own 3D models too, not just the saloon, and the car type picker shows for the real 3D car.
- Map options redesigned: Standard or Satellite as two picture cards, a quick Auto / Day / Night switch, and the map layers as tiles that light up when on. Reports fit on one row, and in landscape the panel is wider, in two columns, so nothing needs scrolling.

## 1.0.317 — 29 Oct 2026

### Improved
- What's new in landscape: the card now spreads across the screen, with the title and Let's go button on the left and the changes in two columns on the right.
- Tidier map page: Home and Work are two tiles showing the drive time, and fuel, charging, food, coffee and parking are five round buttons that always fit. Saved & recent shows three places with "All" for the rest, and your own saved places are in it too.
- Map buttons grouped: compass, map options, 3D and sound sit together in one panel with zoom under it, and Settings is in the search bar. On shorter screens zoom moves beside the panel so it stays clear of the speedometer.

## 1.0.315 — 29 Oct 2026

- New "Say road names" setting (Settings > Sound): turn it off for just the directions, e.g. "In 200 metres, turn left".
- Bioethanol (E85) as a fuel type: the fuel list then shows stations mapped as selling E85, with prices in France.
- Live fuel prices outside the UK: France and Austria by themselves, and Germany with a free Tankerkönig key (Settings > Fuel). Prices show the local way, e.g. €1.789.
- Avoid tolls in chosen countries only (Settings > Routes): a route that would pay a toll in one of them is planned without toll roads.
- Road name size: a slider for the name of the road you're on, under your arrow (Settings > Display, and for Android Auto in the car-screen sizes).
- Car type for the car arrow: saloon, hatchback, estate, SUV, pickup, van or sports, in any colour (Settings > Your arrow).
- New option (Settings > Map, off unless chosen): free-flowing main roads in green on the traffic map, as well as slow traffic in amber and red.
- Stop signs on your route are shown on the map, with a short chime before each one, where OpenStreetMap has them.
- Home and Work can be set or changed from Settings, and favourites can be renamed or made Home or Work.
- Easier stops: one-tap buttons in the stops box add the best fuel, charger, coffee, food, services or toilets along the route, plus your saved places; holding on the map while driving adds it as a stop.
- Electric cars: set your battery level and the least you want to arrive with on the route options; a charging stop is suggested when the trip needs one (with the charge you'll arrive at it with), the trip card shows the battery you'll arrive with and a Chargers ahead button, and Eco route uses TomTom's electric eco routing.

### Improved
- Settings reorganised: 15 smaller sections in four groups (Map, Driving, You, Device), each split into short headed lists, with Android Auto in a section of its own. Search still finds every setting.
- What's new card redesigned: each change on its own card with an icon, a headline and a short description, sorted under New, Improved and Fixed.

## 1.0.311 — 29 Oct 2026

### Changes
- The What's new card after an update now shows the changes straight away, even with no connection: the notes are built into the app instead of fetched from GitHub, which often refused.

## 1.0.308 — 29 Oct 2026

### Changes
- Traffic on the roads around you now stays on the map while you navigate (it used to vanish as soon as a route started). Settings > Map can still limit it to your route.
- Adding a TomTom key no longer switches the map to TomTom's flat map, which made the 3D buildings and models disappear. Maps that were switched that way go back to the 3D Mapbox map once (TomTom's map can still be picked in Settings).
- Satellite view now works with the downloaded map chosen, and stays visible at night instead of going almost black.
- When the map can't load for want of a working Mapbox key (missing, pasted with hidden characters, or turned down by Mapbox), a box now says so and lets you paste a new one, instead of a blank map with stars. Stray spaces and invisible characters are now taken out of pasted keys.
- Big 3D buildings beside the road no longer vanish as you drive past them (the clear-view area round your arrow is tighter).
- Offline maps > Around home is no longer squashed to one side.
- Spoken directions: a new Voice channel setting (Settings > Sound) for head units where the beeps sound but the voice doesn't; a clear message when there's no text-to-speech voice or language installed; and alerts no longer cut a direction off half way.
- Outside the UK and Ireland, motorway exits are now called "exit 12" rather than "junction 12".
- If the app fails to start several times in a row (for example when the graphics driver crashes), it starts with the heaviest 3D features turned down and says so.
- Android Auto: fixed a black car screen when Android Auto starts the app before it has been opened on the phone (after an update, for example); the turn card uses the compact lane strip so it no longer grows huge at junctions; Settings explains how to get the app into Android Auto, and the update card warns AAEnabler users that updating removes it from Android Auto.

## 1.0.305 — 29 Oct 2026

### Changes
- Left-hand drive: the speedometer moves back to the bottom left (the cards are on the right), so the turn card no longer covers it; the speed limit sign stays on the screen side of it. The exit banner no longer repeats what the road sign on the turn card already says.

## 1.0.303 — 29 Oct 2026

### Changes
- Android Auto: the speedometer sits down in the bottom-right corner again, level with the trip card, instead of floating halfway up the screen.
- Android Auto, tidier screen: hazards ahead now sit along the bottom of the turn card, the sound button has moved onto the trip card, the "Use the right lane" line is gone where the lane arrows already show it, the trip card has a slimmer progress bar and bigger labels, and while the next turn is far away the turn card shrinks to one line.
- Android Auto: the car arrow and route line are a little bigger, so they stand out from the buildings.

## 1.0.301 — 29 Oct 2026

### Changes
- Android Auto with left-hand drive: your arrow no longer hides under the turn and trip cards, and the speed limit sign no longer runs off the right-hand edge of the screen.

## 1.0.299 — 29 Oct 2026

### Changes
- Fix lane guidance pushing the route line and lane strips off the road at ordinary junctions. Lanes are now lined up with the road only on motorway and trunk carriageways; elsewhere the lane to be in is drawn under the route line, and lane strips are only painted on the last stretch before the junction.
- Add alternative-route line colour customisation, with a pale blue-grey default for better contrast against grey roads.
- Fix the map zooming in and out far too slowly while driving (it could take 10 seconds or more to close in for a turn), and the map starting zoomed out twice as far as intended.
- Fix roundabout arrows pointing the wrong way: they now show the direction the real exit goes, rather than guessing from the exit number.
- The "Look for updates by itself" switch works again, and automatic update and map-data checks run at most every half hour instead of every time the app opens or the connection comes back.
- Changing the alternative-route colour now applies straight away.
- The car screen's "Navigation arrow size" now sizes the arrow on the map (as on the phone) instead of the turn card.
- Stop the speedometer covering the trip card on left-hand-drive layouts, and stop the exit banner repeating what the road sign on the turn card already says.
- Smoother map drawing: the map is no longer capped at 30 frames a second on top of the camera's own pacing, which made it judder.
- No TomTom key is built into the app any more (anyone could pull it out of a shared APK); paste your own in Settings if you use TomTom search.

## 1.0.292 — 28 Oct 2026

### Changes
- Move the road-and-heading pill to the top of the map while driving without a route, preventing it from overlapping the road-name pill beneath the locator.
- Improve Android package-installer access to downloaded update APKs by explicitly granting the content URI through ClipData as well as intent flags.

## 1.0.290 — 28 Oct 2026

### Changes
- Improve Android package-installer access to downloaded update APKs by explicitly granting the content URI through ClipData as well as intent flags.

## 1.0.286 — 28 Oct 2026

### Changes
- Fetch the installed release notes directly by tag as a fallback if GitHub's releases-list API fails, while retaining notes for skipped releases on multi-version upgrades.
- Automatically fit the Android Auto speedometer and speed-limit sign to the available display area to prevent edge clipping, including split-screen layouts.
- Add a dedicated Android Auto speedometer/speed-limit sign size slider.

## 1.0.284 — 28 Oct 2026

### Changes
- Automatically fit the Android Auto speedometer and speed-limit sign to the available display area to prevent edge clipping, including split-screen layouts.
- Add a dedicated Android Auto speedometer/speed-limit sign size slider.

## 1.0.282 — 28 Oct 2026

### Changes
- Automatically fit the Android Auto speedometer and speed-limit sign to the available display area to prevent edge clipping, including split-screen layouts.
- Add a dedicated Android Auto speedometer/speed-limit sign size slider.

## 1.0.280 — 28 Oct 2026

### Changes
- Show all published release notes newer than the installed version, including releases skipped during an update.

_Add only changes made since the previous published release. This section is cleared automatically after a successful publish._

## 1.0.278 — 28 Oct 2026

### Added
- Added settings to enable or disable automatic route starting and configure its countdown from 3 to 30 seconds.

### Improved
- Increased the Android Auto locator arrow lateral clearance from overlay cards and widened the collision band so it adapts more reliably to full-screen and split-screen map layouts.

### Improved
- Expanded Android Auto map UI scaling range from 60–160% to 40–300%.
- Added Android Auto map settings controls for adjusting overlay UI scale and locator arrow scale. The Android Auto template interface uses tap-to-cycle scale levels rather than a continuous slider.

### Improved
- Increased the Android Auto locator arrow scale to almost twice its previous size.
- Fixed the What's New card to use the app's resolved day/night theme rather than a default dark palette.

## 1.0.276 — 28 Oct 2026

### Improved
- Increased the Android Auto locator arrow lateral clearance from overlay cards and widened the collision band so it adapts more reliably to full-screen and split-screen map layouts.

### Improved
- Expanded Android Auto map UI scaling range from 60–160% to 40–300%.
- Added Android Auto map settings controls for adjusting overlay UI scale and locator arrow scale. The Android Auto template interface uses tap-to-cycle scale levels rather than a continuous slider.

### Improved
- Increased the Android Auto locator arrow scale to almost twice its previous size.
- Fixed the What's New card to use the app's resolved day/night theme rather than a default dark palette.

## 1.0.274 — 28 Oct 2026

### Improved
- Expanded Android Auto map UI scaling range from 60–160% to 40–300%.
- Added Android Auto map settings controls for adjusting overlay UI scale and locator arrow scale. The Android Auto template interface uses tap-to-cycle scale levels rather than a continuous slider.

### Improved
- Increased the Android Auto locator arrow scale to almost twice its previous size.
- Fixed the What's New card to use the app's resolved day/night theme rather than a default dark palette.

## 1.0.272 — 28 Oct 2026

### Improved
- Added Android Auto map settings controls for adjusting overlay UI scale and locator arrow scale. The Android Auto template interface uses tap-to-cycle scale levels rather than a continuous slider.

### Improved
- Increased the Android Auto locator arrow scale to almost twice its previous size.
- Fixed the What's New card to use the app's resolved day/night theme rather than a default dark palette.

## 1.0.270 — 28 Oct 2026

### Improved
- Increased the Android Auto locator arrow scale to almost twice its previous size.
- Fixed the What's New card to use the app's resolved day/night theme rather than a default dark palette.

## 1.0.268 — 28 Oct 2026

### Improved
- Increased the map locator arrow size by approximately 22% to make it easier to see.
- Fixed the What's New card to use the app's resolved day/night theme rather than a default dark palette.

## 1.0.266 — 28 Oct 2026

### Improved What's New appearance
- Added a light/day-mode colour scheme for the What's New card, using the app's active theme so text and release notes remain readable in both day and night modes.

### Fixed initial map zoom
- Apply the initial two-step zoom-out after the lane zoom floor, so the first-open overview adjustment is not overridden while stationary.
- Keep the existing automatic zoom behaviour once movement is detected.

## 1.0.264 — 28 Oct 2026

### Fixed initial map zoom
- Apply the initial two-step zoom-out after the lane zoom floor, so the first-open overview adjustment is not overridden while stationary.
- Keep the existing automatic zoom behaviour once movement is detected.

## 1.0.262 — 28 Oct 2026

### Improved initial map zoom
- Start with the map approximately two zoom-out button presses farther out when the app is first opened.
- Once movement is detected, automatically return to the existing speed-based zoom behaviour.

### Improved Android Auto display scaling
- Adjusted turn-guidance arrow scaling so it is not unintentionally multiplied by the navigation card scale.
- Made the interface scale respond to the available display's short edge and aspect ratio.
- Made map rendering scale adapt to the Android Auto viewport to help reduce excessive zoom on some displays.

## 1.0.260 — 28 Oct 2026

### Improved Android Auto display scaling
- Adjusted turn-guidance arrow scaling so it is not unintentionally multiplied by the navigation card scale.
- Made the interface scale respond to the available display's short edge and aspect ratio.
- Made map rendering scale adapt to the Android Auto viewport to help reduce excessive zoom on some displays.

## 1.0.258 — 28 Oct 2026

<!-- Add entries here before the next publish, for example:

### Added
- Describe a new app feature.

### Improved
- Describe an improvement to existing app behaviour.

### Fixed
- Describe a bug fix.
-->

## 1.0.256 — 28 Oct 2026

<!-- Add entries here before the next publish, for example:

### Added
- Describe a new app feature.

### Improved
- Describe an improvement to existing app behaviour.

### Fixed
- Describe a bug fix.
-->

## 1.0.254 — 28 Oct 2026

<!-- Add entries here before the next publish, for example:

### Added
- Describe a new app feature.

### Improved
- Describe an improvement to existing app behaviour.

### Fixed
- Describe a bug fix.
-->

## 1.0.252 — 28 Oct 2026

<!-- Add entries here before the next publish, for example:

### Added
- Describe a new app feature.

### Improved
- Describe an improvement to existing app behaviour.

### Fixed
- Describe a bug fix.
-->

## 1.0.250 — 28 Oct 2026

<!-- Add entries here before the next publish, for example:

### Added
- Describe a new app feature.

### Improved
- Describe an improvement to existing app behaviour.

### Fixed
- Describe a bug fix.
-->

## 1.0.246 — 28 Oct 2026

### Improved in-app updates
- Show the installed and available app versions in the update prompt.
- Display release notes in the update prompt when the release provides them.
- Show download progress as a percentage and downloaded/total megabytes.
- Improve update failure messages, including checksum verification failures, timeouts, and cancellations.
- Only open the APK in a browser when the device has no download service, avoiding a browser fallback that could bypass checksum verification after other download failures.
- Keep update detection working if `version.json` is missing or malformed by falling back to the version number in the release title or notes.

## 1.0.244 — 28 Oct 2026

### Changes
- Preserve a separate, versioned GitHub Release for every published build, with generated release notes.
- Continue updating the fixed `app` release assets so existing in-app update checks remain compatible.
- Validate the APK, checksum, and version metadata during the publish workflow.

## 1.0.239 — 27 Oct 2026

## What's changed in Horizon Nav 1.0.239

### Changes
- Sync Horizon Nav source from uploaded ZIP [skip ci] (b85964e)
- Add files via upload (d234816)

## 1.0.237 — 27 Oct 2026

## What's changed in Horizon Nav 1.0.237

### Changes
- Sync Horizon Nav source from uploaded ZIP [skip ci] (68d1bf8)
- Add files via upload (94c3908)
- Add files via upload (bbf9a65)

## Earlier versions

Builds before 1.0.234 replaced the single download each time, so their notes weren't kept.

<!-- For whoever prepares a build: add each change under "## Unreleased" (### New, ### Improved or ### Fixed), written as "Headline: what it does"; the app's What's new card shows the headline in bold. Only app changes, not build or GitHub maintenance. After a version is published, move its entries into a "## 1.0.N — date" section below. -->
