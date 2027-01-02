# Horizon Plus: the plan without TomTom

Agreed with the owner on 23 December 2026: build ideas 1, 3, 4, 7 and 8 below. **Rule: nothing that's free today moves behind Plus.**
TomTom is being removed from the Google Play version. The GitHub version has no Plus, and keeps its box for your own API key.
**What Plus adds is only on Google Play, never in a published GitHub version** (owner, 24 December 2026). Test builds from Actions still have routes
without downloading, live chargers, trip sharing and the Horizon traffic test, so the owner can try them; publishing leaves them out.

## The split (agreed with the owner on 24 December 2026)

| | Free | Plus |
|---|---|---|
| 3D map, landmarks, lanes | Yes | Yes |
| Directions and voice, speed cameras, limits | Yes | Yes |
| Android Auto | Yes | Yes |
| Our own search | Yes | Yes |
| Offline maps that update themselves, and routes from a downloaded area | Yes | Yes |
| Shared road reports | Yes | Yes |
| Satellite view (EOX 2016 photos) | Yes | Yes |
| Routes without downloading an area first | No | Yes |
| Live chargers | No | Yes |
| Live trip sharing | No | Yes |
| 8 extra 3D cars and 6 extra themes | No | Yes |
| Horizon live traffic, better arrival times and faster routes | No | Yes, once proven, and only where it works |
| Commute alerts | No | Yes, once traffic is proven |

### To make the app match the split (Google Play version)

- [x] New Plus screen, setup page and Settings banner that say this
- [x] Routes from our own road files for Plus (they take over once TomTom is out). Don't sell Plus before every area's road files are up, Europe included
- [x] Satellite for everyone, from EOX
- [ ] Live chargers and trip sharing: follow Plus already. The extra cars and themes do too, once Plus is switched on
- [x] TomTom out of the Play version and the key server
- [x] HERE live traffic for Plus, on phones and Android Auto only, never on head units (not tried on a real device yet)
- [x] The key server then only has to check the subscription

## What gets built

- [ ] **1. Live chargers.** "3 of 6 free" on chargers, from the charging networks' own open data instead of TomTom. (Built 23 December 2026 with
      two networks: MFG EV Power, which has the Morrisons ones, and Clenergy EV. About 1,280 sites, most of them not on OpenStreetMap, so the app adds
      them to its charger lists.) Plus only on Play. A charger with no recent answer shows nothing, never an old answer.
      - Still to ask for access (free, by law): Gridserve, Shell Recharge, bp pulse, Ionity, Blink, Fastned, Osprey, InstaVolt, GeniePoint, Tesla.
        Shell, bp pulse, Ionity and Blink all come through Eco-Movement, so one kind of feed covers the four. Keys go in GitHub secrets only
      - char.gy is open but doesn't say whether a charger is in use
      - [x] Netherlands, France and Finland (24 December 2026), from each country's national open data: about 83,000 sites in all. Operators that
            only send a list once a night are left out, as that isn't live (E-Flux, Laadnet and Opcharge in the Netherlands, and a few more)
      - [ ] Privacy policy: the app now fetches chargers in squares about 28 km across, so roughly which area can be seen. Add it before the next Play release
      - Next: Germany (Mobilithek: the owner has to sign up, then subscribe to each network's feed). Spain's site was down when tried; its data may move
        in January 2027. Switzerland's old file has been empty since 18 December, its new one needs finding. Belgium's gives one charger at a time, and
        Portugal's has to be asked for or bought
- [x] **3. Live trip sharing.** (Built 23 December 2026; the web address `trip.hrznmaps.com` has to be added once in Cloudflare.) A link that shows where you are and when you'll arrive, until you get there. Needs a small web page and our server.
      - The link can't be guessed. It stops on arrival, when you stop sharing, or after a few hours at most, and the position is then deleted
      - Only the latest position is kept, never the trail
      - The person opening it needs no app and no account
      - Mockups first (the button, the "sharing" sign and the web page). The privacy policy and Play's Data safety form must cover it
- [ ] **4. Commute alerts.** "The M27 is slow, leave 12 minutes early", before a usual trip. Needs Horizon traffic to be proven first.
      The app has "Leave by" reminders to build on. Usual trips are worked out on the phone and stay there.
- [ ] **7. Offline maps that update themselves.** The app side was already there and free (Settings > Offline maps > Update automatically).
      What was missing is new maps to fetch.
      - [x] "Build country packs" runs by itself every Tuesday night from 19 January 2027: about 34 of the 435 areas a week, oldest first, so
            each is redone about every three months. The app now waits for a build to finish going up, never mixes two, and asks on a hotspot
      - [ ] Publish an app version with those changes before 19 January (or move the date in the workflow)
      - [ ] England & Wales: the owner runs "Build country packs" for `ew`, mode full. Once it's built, point the app at it
            (PackRegions.kt, `url`: today it still downloads from the old HeadUnitOrbis repository)
- [x] **8. Extra looks.** Eight new 3D cars and six new map themes (Black & Gold, Synthwave, Blueprint, Cherry Blossom, Carbon & Ice, Aurora), all made by us, so there is no licence to keep to. Only on Google Play with Plus: the GitHub version doesn't have them (owner, 24 December 2026). When Plus goes on sale, put them in the changelog and back in the settings search. Seven old themes that hardly changed the map or looked poor were removed; the rest stay free.

**Order:** 7 (small), 3 (needs nothing else), 1 (once the feeds are found), 8, then 4 once traffic is proven.

Not chosen: phone and head unit in sync, best time to leave, mileage report.

## Weather and satellite: may a paid app use them? (checked 23 December 2026)

| Service | Used for | In a paid app? |
|---|---|---|
| EOX satellite, 2016 photos (the ones the app uses) | Free satellite | Yes, with credit (CC BY 4.0, read from their own service list). The 2018 and newer photos are not allowed |
| Open-Meteo | Weather, and hill heights for electric cars | Not on the free service: non-commercial only. Paid plan reported as $29 a month for 1 million requests |
| RainViewer | Rain radar | Not on the free service: personal and educational use only |
| MET Norway | Weather in the Play version, through our server (`server/weather.js`) | Yes, free, with credit (CC BY 4.0), paid apps included |

- [ ] Don't switch the 2016 satellite address for a newer year: the licence is different.
- [x] In the Play version, the weather comes from MET Norway, through our server with a cache. The GitHub version keeps Open-Meteo. The chance of rain is
      only given for some countries.
- [ ] (Left out of the Play version since January 2027 until this is known: `EuFuel.portugalOk`.) Fuel prices in Portugal: check that the government's price service (DGEG) may be used in a paid app. One source says its prices can't be reused commercially
- [ ] The rain radar goes from the Play version by itself once Plus is switched on (`Weather.radar`). A replacement: EUMETNET's OPERA radar (Europe, CC BY 4.0) may do; how to get
      access isn't clear yet. Rain on the map comes from the weather, so it isn't affected.
- [x] Hill heights for electric cars come from free elevation tiles on Amazon Open Data instead (notz, #715).
- [ ] The privacy policy on hold should also say that the Play version sends your rough position to our server for the weather, and it isn't kept.
- [ ] Open-Meteo's and RainViewer's own pages couldn't be opened from here, only search results quoting them: read them in full first.

## Changelog lines to put back when Plus goes on sale

Give each a headline with "Google Play" in it, so the GitHub app leaves it out of What's new.

- Horizon's own live traffic, a first test: in Settings, under Shown on the map, "Traffic from" can be switched from TomTom to Horizon (test). It works out the traffic from buses and motorway signs, so far only around Southampton, the M27 and the M3. A hollow route line means the traffic there isn't known. Arrival times still come from TomTom
- Routes with nothing downloaded: with no API key, trips now work straight away, and across borders too. Great Britain is ready, and other countries are being added. The app gets just the roads a trip needs and keeps them, so the same area works with no signal afterwards. On mobile data it asks before a download of more than 10 MB (Settings > Offline maps)
- Share your trip live: on a route, open More and tap Share trip to send someone a link. They can watch where you are and when you'll arrive in any web browser, with no app or account. On a head unit, scan the code with your phone. It shows only the town you're going to, stops when you arrive, and only your latest position is ever kept
- Live chargers: the charger lists show how many are free right now, such as "3 of 6 free", with no API key needed. It covers most public networks in the Netherlands, France and Finland, and MFG EV Power (including Morrisons) and Clenergy EV in Great Britain. Chargers that weren't in the app before are added to the lists too. More countries and networks to follow
