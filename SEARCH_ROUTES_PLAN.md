# Online search and routes plan: from here to no TomTom search or routes

The goal: anyone can search and get a route with a signal, without a TomTom key and without downloading an area first. Everything comes
from our own files and one small server of our own. Traffic is a separate plan: [TRAFFIC_PLAN.md](TRAFFIC_PLAN.md).

## The short version

| | How | Runs where | Rough cost |
|---|---|---|---|
| **Search** | The app quietly fetches small search files for the places it needs | On the phone, from files.hrznmaps.com | Under $1 a month |
| **Routes** | The app asks our server, which uses the same route engine as offline routes | One rented server | About €9 a month for Britain, €16.50 or more for Europe |

**The route server is on hold** (owner's decision, 23 December 2026: no new monthly costs). Routes from small files instead are being tested: see part B. Search goes ahead, as it uses the storage we
already have. Until then, routes with nothing downloaded still need a TomTom key or Plus.

Search needs no server because the files are small. Routes do need one, because the route files are not.

## What was measured (23 December 2026)

**Search files.** England and Wales is 328 MB packed: 1.1 million streets, 5.2 million house numbers, 1.6 million postcodes and
businesses from two sources. Split by area so no piece is much over 2 MB, that's about 460 pieces, half of them under 0.65 MB. The middle of
Southampton is one piece of about 2 MB. (Worked out from the full file's size; the real pieces need a small index each, so they may be a little bigger.)

**Route files.** The old plan was for the app to fetch "route pieces" too, guessed at a few MB a trip. Measured on the Great Britain file, packed:

| Trip from Southampton | To download |
|---|---|
| Winchester | about 59 MB |
| Portsmouth | about 65 MB |
| London | about 156 MB |
| Edinburgh | about 148 MB |

That is too much for mobile data and for a head unit, so that plan is dropped.

**Mapricot** (mapricot.com), tested as a ready-made replacement, about 290 searches across England and Wales: postcodes 42 of 44, but
0 of 130 street names, few house numbers missing from OpenStreetMap, and no fuel, parking, charger or supermarket types. Its routes have
no turn types, exit numbers or lanes. Not used. Worth another look if it adds streets.

## What it can't be

- **House numbers.** The open map has about 5.2 million for England and Wales, a small part of all homes. For the rest the app goes to the
  right street, or the postcode if one is typed, and says it isn't the exact house. TomTom is better at this.
  (24 other countries' official house numbers are added from their open data: `.github/scripts/search/house_numbers.py`. The UK has no
  open list. To try: Ordnance Survey's OS Open UPRN, where every address is but not its number, to place unknown numbers better.)
- **Satellite.** Not part of this. The free EOX photos stay.
- **Never down.** One small server will sometimes be off. The app must always have something to fall back on.

---

## Part A. Search

### Step A1. Cut up the search files
- [x] "Build search files" also makes small area pieces, plus a list of which piece covers where
- [x] One small file per country: towns, suburbs, postcode districts and well-known places, so the app knows where "Leeds" or "LS1" is
- [ ] Britain first. Check the real sizes, then the other countries

**Check:** real sizes are close to the ones above.

Tried on 23 December with all of Great Britain: 614 pieces, 326 MB in all, half of them under 0.45 MB and the biggest 2.7 MB, plus a
4.2 MB list for the whole country. No streets, places, house numbers or postcodes were lost.

### Step A2. The app uses them
- [x] When the map opens, fetch the piece for where you are, in the background
- [x] When you type a town or postcode somewhere else, fetch that place's piece ("Oxford Street, London" fetches central London)
- [x] Reuse the offline search code, so results look the same with or without a download
- [x] Keep pieces on the device up to a limit (say 150 MB, oldest removed first), so places you've been still work with no signal
- [x] A downloaded area is always used first
- [x] Photon, today's free search, is still asked when our files find nothing

**Check:** typing feels instant on the owner's head unit, and the map doesn't stutter while a piece arrives.

Built on 23 December, for people with no TomTom key. Not tried on a real device yet.

### Step A3. Make the answers better
- [x] House number not known: work out its place from the numbers either side, else show the street, and say it's approximate
- [x] Never offer the same street in another city above the right town
- [x] Fuel, parking, chargers, food and groceries near you and along the route, from the same files
- [x] Run the same searches used on Mapricot (287), and keep them as a test for every future change (`.github/scripts/search/check`)

**Check:** at least as good as Mapricot on postcodes and places, and nearly every street found.

Built on 24 December. Fuel, parking and the rest, and well known places from anywhere, need the search files built again first
(Build search files, area `gb`, upload yes). Not tried on a real device yet.

---

## Part B. Routes

**New direction, 23 December 2026: no server.** Every hosted choice (our own server, Mapricot, free public servers) costs too much, isn't
dependable enough, or gets dearer with each country. So routes go the same way as search: files on our own storage, and the phone does the
work. The files were too big because they also hold footpaths and cycleways. Estimated without those, a first trip from Southampton is about
30 MB to Winchester or Portsmouth and 45 to 65 MB to London, about 20 MB of it main roads that are fetched once and kept.

- [x] A test build, "Test roads-only route files" in Actions: both kinds of file from the same map data, 40 real trips compared
- [x] Run it. **Check:** sizes near the estimates, routes as good as today's offline ones, and trips that work with only the pieces a phone would fetch
  - First run, 23 December: all of Great Britain is 667 MB instead of 1,033 MB. 38 of 40 car trips had the same time and distance. Most trips over
    30 km found no route from only a few pieces: the engine's own pre-check gives up when it sees gaps between them. With that check off
    ("use_connectivity" in its settings), the three trips retried gave exactly the same route as with every piece. Second run needed for all 40
  - Second run, 23 December: passed. All 40 trips were the same with only their own pieces, with 2 km of local roads round each end. A first trip
    downloads 39 MB for Winchester or Portsmouth, 58 to 66 MB for London, 98 MB for Edinburgh; 28 MB of that is main roads, kept for later trips
  - Lorries: 34 of 39 trips had the same time and distance. The other 5 haven't been looked into
  - Lost turns: in Lyndhurst and on Pines Way in Bath the only other way was a footpath, so nothing is missing. In Buckingham (A422) you go straight
    on, so the old "left" was wrong. Round Ambury in Bath the two versions differ and it isn't explained yet
- [x] "Build road files" in Actions: makes the pieces for Great Britain, plans the 40 trips from them, and only then puts them on the storage
- [x] The app side (RoadPieces.kt): GitHub version only, with no key and no downloaded area. On Wi-Fi it quietly gets the main roads and the
      local ones round you; on mobile data it asks before more than 10 MB; on Android Auto it says to start the trip on the phone
- [ ] The owner runs "Build road files", then tries it on the phone, the head unit and Android Auto
- [ ] The owner decides whether the free Google Play version gets this too (online routes are part of Plus there now)
- [x] Rebuild every month by itself (the 22nd, from January 2027), checked against the 40 trips and the build before
- [x] Every country, 24 December (written, not run yet). Roads: the world in eight areas, each built in one go, so a trip can cross borders inside an
      area. Search: every country cut into pieces; near a border both sides are searched; the USA's and Canada's towns are in one list each.
      `areas.json.gz` tells the app what's there, so new countries appear with no app update
  - Long trips now get middling roads only within 120 km of each end: 40 of 40 British trips still the same, half of them under 48 MB
  - Tried with Belgium, Luxembourg, the Netherlands and two US states for search. Roads across a border have not been tried yet
- [ ] The owner runs "Build road files" for asia and europe (every other area is up), then "Build search files" (all 1/2, then all 2/2)
  - Built whole, both ran out of GitHub's six hours on 24 December. They are now built in parts that overlap (Asia 2, Europe 5: .github/scripts/routes/split.py). A trip with no part that has all its stops (such as Madrid to Berlin) needs a downloaded area
- [ ] Once europe-north-west's road files are up and the app version using them is out: delete roads/pack-great-britain from the storage (ask first)

The steps below are the older server plan, kept in case it's ever wanted.


### Step B1. Try the route server, Britain only
- [ ] Rent one small server (8 GB memory). The owner makes the account; Claude writes everything that runs on it
- [ ] Put Valhalla on it (the route engine already in the app) with the Great Britain route file we already build
- [ ] Measure how fast it answers and how many routes a minute it can do

**Check:** a Southampton to Edinburgh route comes back in under two seconds, and the server copes with many people at once.

### Step B2. Keep it safe and private
- [ ] Only our key server can reach it, so nobody else can use it up
- [ ] A fair daily limit for each install, as Plus has now
- [ ] Starts, ends and routes are not written down anywhere
- [ ] A check every few minutes that tells the owner if it's down

### Step B3. The app uses it
- [ ] The answers have the same layout as offline routes, so turn arrows, exits, voice and lanes keep working
- [ ] Other routes, avoiding tolls, motorways and ferries, stops on the way, lorry sizes, clean air zones, walking and cycling
- [ ] A switch in Settings on the GitHub version while testing: routes from TomTom or Horizon. Mockup first
- [ ] Order to try: our server, then a downloaded area, then a plain message offering the download

**Check:** the owner drives with it for a week. Turns, exits and arrival times are as good as offline routes, and it reroutes quickly.

### Step B4. More countries
- [ ] Join countries together so trips can cross borders. Test whether Europe can be built on GitHub's free machines (memory, disk, 6-hour limit). If not, build it on a rented machine for a few hours
- [ ] Move to a bigger server for Europe (16 GB or more). Europe probably needs that much, and the whole world at least 32 GB: check on a real build
- [ ] New route files about once a month, swapped in without a gap

### Step B5. Put Horizon traffic in the routes
- [ ] The engine can take live speeds and closed roads. Feed it ours, from the traffic plan
- [ ] That does step 5 of the traffic plan: arrival times with traffic, and routes round jams, worked out on the server and not on the head unit

---

## Part C. The switch-over
- [ ] A release or two with both choices on the GitHub version
- [ ] Update the privacy policy and Play's Data safety form: our server gets the start and end of each trip; the search files show us only the rough area. Both see the IP address
- [ ] Take TomTom routes and search out of the Play version, then decide about the GitHub version
- [ ] Reword Plus to match what it really gives

## What order

Search first (A1 to A3): it's cheaper, needs no server, and helps everyone straight away. B1 can be tried at any time, as it doesn't touch the app.
B5 waits for the traffic plan.

## Costs

| | Rough cost |
|---|---|
| Search files for every country | Under $1 a month: $0.015 per GB a month after 10 GB free, downloads free |
| Route server, Britain | About €9 a month (Hetzner, 8 GB) |
| Route server, Europe | About €16.50 a month (Hetzner, 16 GB), or more if Europe needs it |
| Key server | Already running. $5 a month if it outgrows Cloudflare's free plan |

Hetzner's prices went up twice in 2026 and its cheaper servers are sometimes sold out, so check on the day. Other companies rent the same kind of server.

## Decisions for the owner

1. **Who gets online routes?** Suggested: search free for everyone, online routes part of Plus on Play, as each one uses the server. Offline routes stay free.
2. **The GitHub version:** the same online routes with a daily limit, or keep the TomTom key as the only way?
3. **How far to go:** Britain only, Europe, or the world. Suggested: Britain, then Europe if people use it.

## What could go wrong

- **The server goes down or fills up.** Downloaded areas still work; the app says so plainly.
- **Someone abuses it.** Only the key server can reach it, with limits for each install.
- **Search pieces use too much data.** Keep pieces small, keep them on the device, and add "Wi-Fi only" if testers ask.
- **OpenStreetMap's licence.** Keep the "© OpenStreetMap contributors" credit and keep its data in its own files, as now.
- **It's a server to look after.** Updates need to be automatic, or it becomes the owner's second job.

## If we want to stop early

After part A, everyone has a better free search and no server is needed. After B3, Britain works without TomTom except for traffic and sharp satellite.
