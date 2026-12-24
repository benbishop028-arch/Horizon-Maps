# Traffic data plan: from here to no TomTom traffic

The goal: Horizon's own traffic, made from open data, replaces TomTom's as the app's traffic source, including in the Google Play
version. Our server collects the data and the app only talks to our server, so no keys go in the app.

The ideas behind it, and later extras, are in [ROADMAP.md](ROADMAP.md) under "Traffic data plan". This page is the order to do them in.

## What has to be replaced

TomTom's traffic does five jobs in the app. "Finished" means all five have an answer.

| Job | Replaced by | Step |
|---|---|---|
| 1. Colours on roads on the map | Buses (towns), journey time signs and coaches (motorways) | 2 to 4 |
| 2. Colours on your route line | The same speeds, matched to the route | 2 |
| 3. Arrival times that include traffic | The route's normal time plus our delays | 5 |
| 4. Faster routes round jams | Comparing several routes with our delays added | 5 |
| 5. Incidents: queues, closures, roadworks | National Highways, Street Manager, drivers' reports | 6 |

**What it can't be.** TomTom covers most roads in many countries. Ours only knows roads with buses, signs or, later, Horizon drivers on
them. So it replaces TomTom area by area, and a road we know nothing about is shown as not known, never as clear.

**Not part of this plan:** TomTom's routes, search and satellite photos. But steps 5 and 9 need routes that don't come from TomTom. The
app has those for downloaded areas (the offline router); routes for people with no key and nothing downloaded are in [SEARCH_ROUTES_PLAN.md](SEARCH_ROUTES_PLAN.md).

## The steps

Each step ends with a check. If it fails, we fix it or stop there, before spending effort on the next one.

### Step 1. Prove it (now)
- [x] Quick check: both keys work, about 414 buses live around Southampton, and signs with journey times on the M27 and M3
- [x] Traffic map tool, to see what was collected
- [x] Full day, 23 to 24 December: about a third of the main roads known in the daytime, and 40 to 50% of the motorways (from the signs). Not known elsewhere
- [ ] Compare it with real jams the owner noted down
- [ ] A normal weekday in January, once schools are back

**Check:** the map shows the jams that were really there, and doesn't invent many that weren't.

### Step 2. Live traffic in the app, Southampton only
- [ ] Live collector: every minute or two, reads the buses and signs and publishes one small file on files.hrznmaps.com
- [ ] Test how heavy that is, then choose where it runs (see Costs)
- [x] Usual speeds for each road, from the full day (24 December; a normal weekday in January will do better)
- [ ] The app draws that file on the roads and on the route line
- [ ] A temporary switch in Settings: traffic from TomTom or Horizon. Off by default, not in the Play version. Mockup first
- [ ] If the file is old or missing, the app shows no Horizon traffic rather than old traffic

**Check:** the owner drives with it on the head unit for a week. No slowdowns, and the colours match the road.

### Step 3. Make the colours trustworthy
- [ ] Usual speeds by day and hour, built from several weeks of collecting
- [ ] Leave out bus lanes, where buses pass a queue
- [ ] Tell traffic lights and bus stops from real queues
- [ ] Both directions right on every road
- [ ] Keep a score: jams it got right, missed and invented, from the owner's and testers' notes

**Check:** over two normal weeks, most noted jams are shown and false ones are rare. The exact pass mark is set after step 1.

### Step 4. All of England
- [ ] Add areas one at a time: Hampshire first, then big cities, then the rest
- [ ] Split the traffic file into areas, so a phone only downloads what's near it
- [ ] All the motorway signs, plus coaches where there are enough of them
- [ ] Lowered motorway limits as a clue that a queue is building: used when signs or coaches agree, as they can run late and are also set for roadworks
- [ ] Usual motorway speeds from National Highways' road sensors (WebTRIS), for stretches with no sign
- [ ] London separately: check whether its buses are in the same data, and Transport for London's terms if not

**Check:** testers in at least three other cities say it's right, and running costs are known.

### Step 5. Arrival times and faster routes
- [ ] Work out the delay on a route from our speeds, and add it to the arrival time
- [ ] Allow for the parts we know nothing about, using usual speeds
- [ ] Ask for several routes and pick the best one with our delays in it
- [ ] Offer a faster route on the way, as now, only when we're sure enough of the jam

**Check:** on test drives, arrival times are about as close as TomTom's.

### Step 6. Incidents
- [x] Closures and queue warnings from National Highways' closure lists and signs, for all of England (24 December). Built, not yet tried on a real drive
- [x] Route round closed roads
- [x] Roadworks from Street Manager: built
- [ ] The owner's free sign-up for it
- [ ] Lowered motorway limits, as a clue to a queue (see step 4)
- [ ] Rebuild the list of signs and stretches (.github/scripts/roads) now and then
- [ ] Shown with drivers' own reports, without showing the same thing twice

**Check:** a closure on the owner's route appears, and disappears once it's over.

### Step 7. Fill the gaps
Buses can't cover quiet roads, or nights and Sundays.
- [ ] Anonymous speeds from Horizon drivers who agree to it. Off unless switched on, with the start and end of each trip left out
- [ ] Privacy policy, Play's Data safety form and the wording in the app, all before it's switched on for anyone

**Check:** the owner is happy with the wording, and coverage goes up. This one depends on how many people use the app.

### Step 8. Beyond England
- [ ] Scotland, Wales and Northern Ireland: check what live bus and road data each one shares
- [x] Closures, roadworks and crashes in Finland and France (`server/traffic/abroad.js`)
- [x] The same in the Netherlands, Luxembourg, New Zealand, Western Australia, British Columbia, Quebec, Toronto and 21 US states (`server/traffic/world.js`)
- [ ] Need a free sign-up or key: Norway, Sweden, Slovenia (b2b.nap.si, CC BY-SA), Queensland, New South Wales, Ontario, Alberta, and the US states marked "key" in
      data.transportation.gov/d/69qe-yiui (Texas, California, New York, Ohio, Colorado and others)
- [ ] Wisconsin: its feed works, but turns away requests from Cloudflare. Ask 511wi@dot.wi.gov to let the collector in
- [ ] Looked at and left out: New Jersey (gives when the notice was made, not when the work is), Omaha and Austin (building permits, with "closed" roads that are open), South Australia (turns away anyone outside Australia)
- [ ] Open to read, but with no clear licence: Alabama, Louisiana, Lithuania, the Northern Territory (roadreport.nt.gov.au), Germany (verkehr.autobahn.de; Mobilithek is the other way) and Flanders (verkeerscentrum.be). Ask them first
- [ ] New Zealand's terms don't allow charging for its data: closures there have to stay free
- [ ] Closures and roadworks in Norway: free, but the owner has to order a login first (datex@vegvesen.no sends it)
- [ ] Other countries, starting where Horizon has most users: official speeds first (the Netherlands has them), then live buses
- [ ] Check every feed's licence before using it, and add its credit line

**Check:** each country has its own yes or no. Countries without good data keep the choices they have now.

### Step 9. The switch-over
- [ ] Horizon traffic becomes the default in every area that passed its check
- [ ] Add it to the Play version, with the privacy policy, Data safety form and credits updated
- [ ] On the Play version, Horizon traffic is for Plus subscribers only: the live traffic moves from the public storage to behind the key server, which already checks subscriptions. The file of roads stays free to download, as it is made from OpenStreetMap
- [x] The GitHub version does not get Horizon traffic: it keeps its own API key entry (owner, 24 December 2026). The test choice is only in test builds, never in a published one
- [ ] A release or two with TomTom traffic still there as a choice, in case something was missed
- [ ] Take out TomTom traffic: the map colours, the incidents, and the key server's part. Take out the temporary switch
- [ ] In places we don't cover, the app says so plainly

**Finished when** all five jobs at the top work without TomTom in every area we call covered.

## What the owner needs to do

| When | What |
|---|---|
| Step 1 | Note real jams (once parked), and start the January run |
| Step 2 | Approve the switch mockup and where the collector runs, add the keys there, then test on the head unit |
| Steps 3 and 4 | Keep noting jams, and find testers in other cities |
| Step 6 | Sign up for Street Manager |
| Step 7 | Decide whether to collect drivers' speeds at all |
| Step 9 | Update the privacy policy and Play forms, and decide when TomTom traffic goes |

## Costs

- **The data is free.** Buses, signs, limits and closures are under the Open Government Licence, with a credit in the app.
- **Running the collector:** probably not free. Cloudflare's free plan allows 10 milliseconds of work each time, and reading this much bus data
  very likely takes more. Its paid plan starts at $5 a month. All of England may need more than that, or a small server of its own. Step 2
  measures this before anything is paid for.
- **Downloads by phones:** small files from the storage the app already uses.

## What could go wrong

- **Buses aren't cars.** They stop, use bus lanes and are slower. If step 3 can't fix that, town colours stay a rough guide.
- **Too few buses** at night, on Sundays and on country roads. Only step 7 really fixes that.
- **A feed changes or stops.** The app shows nothing rather than something wrong, and the collector tells the owner.
- **TomTom's terms.** Don't use TomTom's data to build or correct ours. Compare by driving, not by copying.

## If we want to stop early

Each of these is useful by itself: after step 2, live traffic around Southampton; after step 4, free traffic colours for England in every
version of the app; after step 6, most of what TomTom traffic does, in England.
