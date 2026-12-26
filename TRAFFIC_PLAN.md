# Traffic data plan: from here to no TomTom traffic

The goal: Horizon's own traffic, made from open data and from drivers who choose to help, replaces TomTom's in the Google Play version. Our
server collects the data and the app only talks to our server, so no keys go in the app.

The work now is three parts: **1. live traffic from buses and motorway signs, 2. usual traffic from bus timetables, 3. speeds from drivers.**
Everything after them is under "Later". The ideas behind it are in [ROADMAP.md](ROADMAP.md) under "Traffic data plan".

## Rules for all of it

- **Plus only:** live traffic colours, usual traffic, arrival times that include traffic, and routes round jams. **Free:** closures, crashes and drivers' reports.
- **The published GitHub version gets none of the Plus side** (owner, 24 December 2026). It keeps its own API key box.
- **Unknown is never shown as clear.** Old or missing data shows no traffic.
- **"Live" is only for what was measured in the last few minutes.** Timetable speeds are always called "usual traffic".
- **Before someone subscribes,** the app shows whether their area is covered.
- **Nothing may slow the DuDu7 head unit:** nothing heavy on the main thread, nothing worked out again on every frame, small files.
- **App changes:** a mockup before anything looks different, new text in every language, a CHANGELOG line, and the owner's yes before anything is
  uploaded.
- **Don't use TomTom's data** to build, correct or check ours. Compare by driving.

## Where things are (25 December 2026)

| Built and working | Still missing |
|---|---|
| The live collector: buses twice a minute, signs every third minute, one small file for Southampton, the M27 and the M3 | A normal weekday to judge it by: the full day so far was 23 to 24 December, in the school holidays |
| The app draws it on the roads and the route line, behind "Traffic from" in Settings: off by default, test builds only | Unknown and clear still look the same on the trip card's route bar |
| Traffic over 10 minutes old is not shown | |
| Usual town speeds, from that one full day | Usual speeds by day and hour |

## Part 1. Buses and motorway signs (live)

**1a. Finish step 1: a normal weekday**
- [x] Quick check, the map tool, and a full day (23 to 24 December): about a third of the main roads known in the daytime, 40 to 50% of the motorways
- [ ] A full day on a Tuesday, Wednesday or Thursday from 12 January 2027, once schools are back
- [ ] The owner notes real jams that day (once parked): road, direction, time
- [ ] Set new usual speeds from that day

**Check:** most of the noted jams are on the map, and few are invented. The pass mark is written here before the results are looked at.

**1b. Finish step 2: Southampton in the app**
- [x] Collector, the file, the colours on the roads and the route line, the temporary switch (off, not in the Play version)
- [x] Show unknown roads as unknown: a hollow route line, and on the map moving roads always green (option A, chosen by the owner on 25 December). Built, not yet tried on a device
- [x] Routes planned with no key get the colours too (they had none)
- [ ] The same on the trip card's route bar, where not known is still plain blue. Mockup first
- [x] Count only buses that gave a speed in the last 15 minutes
- [ ] Try it with the collector stopped, one source missing, and no signal: the colours must go, not freeze
- [ ] Measure the time and memory it takes on the DuDu7, with the switch on and off

**Check:** the owner drives with it on the head unit for a week. No slowdowns, and the colours match the road.

## Part 2. Bus timetables (usual traffic)

A bus timed at 9 minutes at 6am and 15 at 5pm, between the same two stops on the same route, is mostly being held up by traffic. Timetables
cover far more roads and hours than one day of collecting, and work with no signal.

**2a. The test, for Southampton.** In GitHub Actions, apart from the app and the collector.
- [x] The tool: `.github/scripts/timetables`, run from Actions > Timetable test. Timetables from the Bus Open Data Service: no account needed (Southampton is in its South West file). Open Government Licence
- [x] Compare the same route, direction and pair of stops, early or late against each hour. Weekdays, Saturdays and Sundays apart
- [x] Turn the extra minutes into a speed for the road between the stops
- [x] First look, for 13 January 2027 (tried on 25 December): the busiest hours are 8am and 3 to 5pm, and the slow roads are believable (Bitterne towards town in the morning and back in the afternoon, Portswood, Shirley, Millbrook)
- [ ] **The weak spot is how much it covers.** One stop in five has a real time, so only about 1 in 5 of the main road pieces get an answer
- [ ] Compare it with the January weekday's live buses

| What gets in the way | How it is allowed for |
|---|---|
| Many stops have no real time of their own, only one filled in between two timed stops | Only measure between stops the operator really timed. **Check this first:** if too few are marked, the idea may not work |
| Times are whole minutes | Only stretches of 5 minutes or more, and the average of many buses |
| More passengers at busy times, so longer at stops | Take off an allowance for each stop, measured from our own live bus data |
| Spare time so the bus isn't early, mostly at the end of a route | Leave out the last stretch, and any with a planned wait |
| Bus lanes: the bus passes the queue | Mark those roads as not known |
| The same time printed all day | It says nothing about traffic: not known, not clear |

**The pass mark, against the live data from the January weekday,** on roads that both know:
- of the slowest quarter of stretches live at busy times, at least 6 in 10 are also in the timetables' slowest quarter (luck alone would give 1 in 4)
- the busiest morning and afternoon hours are within an hour of the live ones on at least 7 stretches in 10
- no more than 1 in 5 of the stretches it calls slow were moving well all day
- with fewer than 24 separate stretches to compare, it is neither a pass nor a fail

Buses against buses share the same faults, so the owner's noted jams and the motorway signs are looked at too. **If it fails: stop and tell the owner.**
Nothing below is started.

**2b. If it passes**
- [ ] Use it as the starting usual speed for each road, day and hour, until our own measured speeds replace it, road by road
- [ ] Build it in GitHub Actions as small files for each area, kept on the device so they work with no signal. Rebuilt when timetables change
- [ ] In the app: called "usual traffic", with its own look so it can't be taken for live. Mockup first
- [ ] Other areas of England only after checking a second city the same way

**Check:** the owner can tell usual from live at a glance, and a sample of roads feels right at busy and quiet times.

## Part 3. Driver speeds (alongside 1b)

Buses miss quiet roads, nights and Sundays. Drivers fill those gaps. The full design, and the wording to approve, are in [DRIVER_SPEEDS.md](DRIVER_SPEEDS.md).

**What the driver agrees to**
- Google Play version only. Off unless switched on, asked for on its own, and never a condition of subscribing
- Only while the app is open and you're driving, on the phone's screen or the car's. It stops when the app is closed or in the background
- Main roads only at first. The start and end of each trip are never sent: at least 1 km and 3 minutes each

**What the phone does**
- [ ] Match the drive to numbered road pieces on the phone, off the main thread
- [ ] Hold each speed back until the trip has carried on well past it, as that is the only way to leave out the end
- [ ] Send only: road piece, direction, speed, and the time to the nearest 5 minutes. Never GPS points, a trip ID, an account or an install ID
- [ ] Small batches every few minutes, in mixed order, at slightly random times, when traffic is normal too
- [ ] Nothing kept to send later if there is no signal for long. Switching it off deletes anything waiting

**What the server does**
- [ ] Split a batch up as soon as it arrives, and never store which pieces came together: a few pieces in a row are still a bit of a trip
- [ ] Not store internet addresses with speeds
- [ ] Turn away impossible speeds and floods of made-up ones
- [ ] Delete single speeds once they have been added up, within a day at most

**Counting different drivers without knowing who they are.** With no ID, one car passing five times looks like five drivers. So the phone sends a
one-time code with each speed, made from a secret that never leaves it, the road piece and the date. The same car on the same piece that day gives
the same code, so it counts once. On any other piece or day the code is different, so codes can't be joined into a trip.

**The minimum: 3 different drivers** (owner, 25 December 2026), with the published speed rounded to 5 mph. It is on the low side, so the rounding,
the codes and leaving out trip ends all have to be in place first.
- Live: 3 in the last 15 minutes. Until many people use it, this will rarely happen, and that is the price of being safe
- Usual: 3 on the same day, on at least 3 different days. (Three days alone isn't enough: the codes change daily, so one person's drive to work would count as three)
- Below that nothing is published, not even that somebody was there

**Before it is switched on for anyone**
- [ ] The privacy policy, the wording in the app (mockup first) and Play's Data safety form. A stretch of road is small enough to count as *precise* location on
      that form, so it is declared as collected, and as optional
- [ ] The owner checks the wording against UK data protection rules (the ICO's guidance), as consent has to be clear and easy to take back
- [ ] The owner's own test drives, in a test build that sends only to a test store

**Check:** the owner is happy with the wording, the stored data really has nothing in it that joins up a trip, and the DuDu7 is no slower.

## The order

1. **Done 25 December:** the timetable test tool (2a), and unknown roads shown hollow (1b).
2. **Early January:** what is left of 1b. Privacy wording and the design for part 3, for the owner to approve.
3. **From 12 January:** the normal weekday (1a). Then judge the live map and the timetables against it.
4. **After that:** the owner's week of driving (1b), usual traffic in the app if it passed (2b), and driver speeds in test builds (3).

## What has to be replaced

TomTom's traffic does five jobs in the app. "Finished" means all five have an answer.

| Job | Replaced by |
|---|---|
| 1. Colours on roads on the map | Live: buses, signs, drivers. Otherwise usual traffic, marked as usual |
| 2. Colours on your route line | The same speeds, matched to the route |
| 3. Arrival times that include traffic | The route's normal time plus our delays (step 5) |
| 4. Faster routes round jams | Comparing several routes with our delays added (step 5) |
| 5. Incidents: queues, closures, roadworks | National Highways, Street Manager, drivers' reports (step 6) |

**What it can't be.** TomTom covers most roads in many countries. Ours only knows roads with buses, signs or, later, Horizon drivers on
them. So it replaces TomTom area by area, and a road we know nothing about is shown as not known, never as clear.

**Not part of this plan:** TomTom's routes, search and satellite photos. But steps 5 and 9 need routes that don't come from TomTom. The
app has those for downloaded areas (the offline router); routes for people with no key and nothing downloaded are in [SEARCH_ROUTES_PLAN.md](SEARCH_ROUTES_PLAN.md).

# Later

The earlier numbers are kept. Steps 1 and 2 are now part 1, and step 7 is part 3. Each step ends with a check; if it fails, we fix it or stop there.

### Step 3. Make the colours trustworthy
- [ ] Usual speeds by day and hour, built from several weeks of collecting (kept every 15 minutes since 24 December). They take over from the timetables (part 2) road by road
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
- [ ] Usual motorway speeds (buses and their timetables say little there) from National Highways' road sensors (WebTRIS), for stretches with no sign
- [ ] London separately: check whether its buses are in the same data, and Transport for London's terms if not

**Check:** testers in at least three other cities say it's right, and running costs are known.

### Step 5. Arrival times and faster routes
- [ ] Work out the delay on a route from our speeds, and add it to the arrival time
- [ ] Use usual traffic (part 2) where there is nothing live, and say when an arrival time leans on it
- [ ] Plus only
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
- [ ] Horizon traffic comes on in the Play version, for Plus, in every area that passed its check. Privacy policy, Data safety form and credits updated first
- [ ] The live traffic moves from the public storage to behind the key server, which already checks subscriptions. The file of roads stays free to download, as it is made from OpenStreetMap
- [ ] **The list of covered areas stays public, and the Plus screen says "covered" or "not covered yet" for where you are, before you subscribe.** Mockup first
- [x] The GitHub version does not get Horizon traffic: it keeps its own API key entry (owner, 24 December 2026). The test choice is only in test builds, never in a published one
- [ ] Take out what is left of TomTom traffic in the Play version, its part of the key server, and the temporary switch
- [ ] In places we don't cover, the app says so plainly

**Finished when** all five jobs above work without TomTom in every area we call covered.

## What the owner needs to do

| When | What |
|---|---|
| Now | Run "Deploy traffic collector", and try the hollow line in a test build |
| From 12 January | Start the full day on a normal weekday, and note real jams once parked |
| Part 2 | Read the result with me: carry on, or stop |
| Part 3 | Approve the privacy wording and the in-app wording, and fill in the Data safety form |
| After part 1 | A week of driving with it on the head unit |
| Steps 3 and 4 | Keep noting jams, and find testers in other cities |
| Step 6 | Sign up for Street Manager |

## Costs

- **The data is free.** Buses, signs, limits and closures are under the Open Government Licence, with a credit in the app.
- **Timetables:** built in GitHub Actions, so nothing extra to run.
- **The collector:** already running on Cloudflare's paid plan. All of England may need more than that, or a small server of its own.
- **Driver speeds:** a small cost for each batch sent. Worked out and shown to the owner before it is switched on.
- **Downloads by phones:** small files from the storage the app already uses.

## What could go wrong

- **Buses aren't cars.** They stop, use bus lanes and are slower. If step 3 can't fix that, town colours stay a rough guide.
- **Timetables are what an operator planned,** perhaps a year ago. They can't know about today, and may be padded.
- **Too few buses** at night, on Sundays and on country roads, and at first too few drivers to fill the gap.
- **People may not trust it with their speeds.** Then part 3 stays small, and parts 1 and 2 have to stand by themselves.
- **A feed changes or stops.** The app shows nothing rather than something wrong, and the collector tells the owner.

## If we want to stop early

Each of these is useful by itself: after part 1, live traffic around Southampton for Plus; after part 2, usual traffic that works offline; after
step 4, live colours for England for Plus. Closures, roadworks and crashes stay free for everyone, whatever happens to the rest.
