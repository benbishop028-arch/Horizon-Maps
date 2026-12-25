# Live traffic collector

A small Cloudflare Worker, separate from the key server. Every minute it reads where the buses are (Bus Open Data Service, twice) and, every
third minute, what the motorway signs say (National Highways). It works out how fast each stretch of main road is moving and puts small
files on the app's storage, in the folder `traffic`. It is step 2 of [TRAFFIC_PLAN.md](../../TRAFFIC_PLAN.md); so far Southampton, the M27 and the M3.

| File | What it is |
|---|---|
| `index.json` | The areas there are, and the credits to show |
| `southampton-<version>.json` | The roads, in numbered pieces. Only changes when the roads do, so the app keeps it |
| `southampton.json` | The traffic now: one figure and one speed (mph) for each piece, and when it was last heard (`at`) |
| `southampton-memory.json` | What the collector remembers from one minute to the next. Not for the app |
| `history/...` | The traffic every 15 minutes, for working out what's usual by day and hour |

The figures: 0 not known, 1 moving, 2 slow, 3 very slow, and 4, 5, 6 the same from only one bus. A town road stays 0 until its usual speed is
known, but its speed is there.

- `core.js`: the sums. `worker.js`: the fetching and storing. `area.json`: the roads, made by `.github/scripts/traffic-test/area.py`.
- Tests: `node --test server/traffic/test/*.test.mjs`
- Two keys, kept as the Worker's own secrets and never in a file or a log: `BODS_API_KEY`, `NATIONAL_HIGHWAYS_KEY`.
- It needs Cloudflare's Workers paid plan: each minute takes a few times the 10 milliseconds the free plan allows.

## Live chargers

The same Worker, every third minute: `chargers.js` reads how many chargers are free from each network's own open data and puts one file,
`chargers/live.json`, on the storage (about 35 KB for the app to fetch). The app fetches the whole file, so it never says where it is.

- A network that stops answering keeps its last answer for ten minutes, then goes from the file. The app also drops anything that old.
- So far: MFG EV Power and Clenergy EV, whose feeds need no key. To add one, put a line in `NETWORKS`; one with a key also needs an Actions secret.
- char.gy's feed is open too, but only says whether a charger works, not whether it is in use, so it isn't read.

### Whole countries

`europe.js` reads three national files: the Netherlands (NDW, CC0), France (transport.data.gouv.fr, Licence Ouverte 2.0) and Finland (Fintraffic,
CC BY 4.0), every five minutes each. A country is one file, `chargers/<id>.bin`, cut into squares of a quarter of a degree; the app fetches the
start of it and then only the squares it needs. `chargers/countries.json` lists the countries, so a new one needs no app update.

- `chargers/places-<id>.gz`: where each charger is, in France and Finland, read once a day. Not for the app.
- An operator with nothing new for half an hour is left out (2 hours with under 500 chargers, 6 with under 100): some send everything a few
  times a day. So is a charger that has said "busy" for
  over a day.
- Each reading of the Netherlands takes about 5 seconds of work (186 MB unpacked), the others under 2.

## Closures, roadworks and queues

Every third minute, `roads.js` makes `incidents/gb.bin`: everything getting in drivers' way in England now, in the same kind of squares as the
chargers. `incidents/countries.json` lists the countries, so a new one needs no app update.

| From | What |
|---|---|
| National Highways' closure lists | Closed roads and lanes on motorways and big A roads. Hard shoulder works, and works that haven't begun, are left out. A closure that is due but that nobody has said has begun is "may be closed" |
| National Highways' signs | "M3 CLOSED J12 TO J11" (once two signs say so), "J13-J12 30MIN DELAY", and queues, crashes and blocked lanes just past a sign. Old messages, and ones about later ("29 DEC", "9PM-6AM"), are left out |
| Street Manager (`works.js`) | Roadworks on all of England's other roads, once signed up |

| Finland: Digitraffic (`abroad.js`) | Roadworks, closures, crashes and warnings, with their lines. CC BY 4.0 |
| Netherlands: NDW, and Luxembourg: CITA (`abroad.js`) | Closures, roadworks, crashes and breakdowns on motorways, every 3 minutes. A closed carriageway whose traffic is moved over is given as roadworks |
| US states, British Columbia, Quebec, Toronto, New Zealand, Western Australia (`world.js`) | Mostly roadworks and closures, every 9 minutes. California (Caltrans and the Highway Patrol) every 3, with crashes. Illinois every 3. The credits are in `LANDS` in `roads.js` |
| France: Bison Futé (`abroad.js`) | The same for the state's roads, with only the two ends of each stretch: the app finds the road between them. Licence Ouverte 2.0 |

- One country is made each minute: `gb.bin`, `fi.bin`, `fr.bin`. To add one, write a reader in `abroad.js` and add it to `LANDS` in `roads.js`.
- `motorways.json` turns a sign's words into a stretch of road. Made by `.github/scripts/roads/motorways.py`; run it again now and then for new signs.
- A source that doesn't answer keeps its last answer for 15 minutes. The app drops anything over 20 minutes old.
- `incidents/gb-memory.json`: the last answers. Not for the app.

### Street Manager

It sends a message whenever roadworks start, stop or change, to `https://horizon-traffic.<account>.workers.dev/roadworks`. Each is checked to be
really from Street Manager (its signature) before anything is done with it, and the sign-up is confirmed by itself. Works going on now are kept in
the Worker's own small database until they end, or two days after they were due to. There is no list to start from, so it fills up over the first
week or two: works that began before the sign-up are missing until something about them changes.

To sign up: https://www.manage-roadworks.service.gov.uk/open-data-onboarding. Only the permit messages are used.
