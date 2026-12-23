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
