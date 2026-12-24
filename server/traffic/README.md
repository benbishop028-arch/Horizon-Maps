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
