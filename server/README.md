# Horizon Maps Plus key server

A small Cloudflare Worker that lets Plus subscribers on the Google Play edition use the developer's TomTom account without
putting any key inside the app.

- `POST /session`: the app asks for access. Plus subscribers (checked with Google Play) get a session for TomTom that lasts
  one hour. The MapLibre app sends `"map": "maplibre"` and gets no Mapbox token; the free MapLibre app doesn't ask at all.
  Older Mapbox versions of the app still get an hour-long Mapbox token while `MAPBOX_USER` and `MAPBOX_SECRET` are set (see
  **Retiring Mapbox** below).
- `/tomtom/...`: TomTom requests from Plus subscribers, passed on with the real TomTom key added here.
  Traffic incident requests (`maps/orbis/traffic/incidents/details`) are shared: the box is moved to a 0.1 degree grid
  (and made a little larger, so every phone in the square gets what it asked for) and the answer is kept for 90 seconds
  in Cloudflare's cache, so most phones never reach TomTom. Nothing is logged. To change the time or grid, see
  `INCIDENT_TTL`, `GRID` and `MARGIN` at the top of that part of `worker.js`. Check TomTom's terms before raising the time.

- **Fair use:** each install may make 1,500 requests a day that really reach TomTom (and 120 a minute), counted in the server's
  memory (a soft limit: a restart clears it). Past that the server answers 429 until midnight UTC. Change `DAILY_LIMIT` and
  `BURST_LIMIT` in `worker.js`. After changing the server, run `wrangler deploy` again.

The keys never leave the server. The app only ever holds tokens that stop working within an hour.

## Weather

`GET /weather?lat=..&lon=..` (`weather.js`): the forecast for the Google Play version, from MET Norway (CC BY 4.0, paid apps included). Everyone in the
same 0.1 degree square shares an answer for half an hour. Nothing about who asked is kept.

## HERE live traffic (Plus)

`GET /here/tile/<z>/<x>/<y>` (`here.js`): one square of the map with the traffic on its roads, from HERE's Traffic Vector Tile API v2. For Plus
subscribers on Google Play only, on phones and Android Auto: **never on a head unit fitted in a car** (HERE's Platform Terms, 3.c.i). The server
can't tell what it is talking to, so that check is the app's job. **It is off until it is set up.**

`POST /here/flow` is HERE's Traffic API v7: the roads round the car or along a route as a list, with their normal speeds too. It costs about 25 times as
much for each request, the app doesn't use it, and it has a switch and limits of its own (`HERE_ROUTES...`). It is kept for arrival times later.

**Setting it up:** in the Cloudflare dashboard, Workers > `horizon-maps-keys` > Settings > Variables and secrets:
1. Add, type **Secret**, name `HERE_KEY`, value: the API key of the HERE app "horizon-traffic". Never put it in a file here.
2. Set `HERE_TRAFFIC` to `on` (and in `wrangler.toml`, or the next deploy switches it off again).
3. Open `/health`: `here` should say `on, 0% of the monthly cap used`. (That page never asks HERE anything, so it uses nothing up. A wrong key
   only shows when the app asks for traffic.)

**The settings** (in the same place, and in `wrangler.toml`; a change works at once):
- `HERE_TRAFFIC`: `on` or `off`. Off stops the traffic on the map straight away.
- `HERE_MONTH_CAP`: the most squares in a calendar month (UTC), everyone together. Then traffic stops until the 1st.
- `HERE_DAY_LIMIT`: the most squares for one subscriber in a day (UTC). One look at the map is about 3 to 5.
- `HERE_ROUTES`, `HERE_ROUTES_MONTH_CAP`, `HERE_ROUTES_DAY_LIMIT`: the same for the route lists. Leave them off.
- Missing, 0 or mistyped (even `500,000`, with a comma) means no requests at all, never "no limit".

Both counts are kept in D1, so a restart doesn't clear them, and each request is counted before it is sent. If the database doesn't answer,
nothing is sent. A request HERE fails to answer still counts.

**What may be asked for:** squares from zoom 7 to 12 (6 km across or more in Britain; closer in, the app stretches the last one). For the lists, a circle of 100 m to 10 km, or a route of up to 300 points and 400 km, 10 to 200 m each side. (HERE's own limits are 50 km,
300 points, 500 km and 5 km.) They are at the top of `here.js`. Only HERE's standard coverage is asked for: "deep coverage" (more small streets) is charged differently.

**Price** (HERE's own table, 28 December 2026, before tax; check here.com/get-started/pricing). Every request is one transaction:
- squares: 30,000 a month free, then EUR 0.095 ($0.12) per 1,000 up to 5 million. So a cap of 500,000 is at most about EUR 45 a month.
- route lists: 5,000 a month free, then EUR 2.33 ($2.92) per 1,000 up to 200,000, then EUR 1.87 ($2.33) up to a million.

**HERE's terms, and what must stay true** (Platform Terms of 14 November 2026):
- One request from a phone is one request to HERE, and its answer goes to that phone only (3.c.xi). Never share or keep answers as the TomTom incidents are.
- Never use HERE's answers to build, check, compare or improve our own traffic (`server/traffic`) or anyone else's, or in anything with AI (3.c.vi to x), nor
  send them to Pusula Maps or anyone else (3.c.ix).
- Credit HERE wherever it is shown (2.a, 8.a), and let people read HERE's End User Terms (3.b).
- Keep the monthly totals for three years (6.a): the table `here_month` has them.

**What is stored (privacy):** the month's total, and today's count for each subscriber under a code that changes every day and is deleted the next day. The
place asked about is passed to HERE without anything about the phone, and is never kept or logged.

## Live trip sharing

`trips.js` (the requests), `trip-page.js` (the web page a link opens) and `trip-text.js` (its words, in the app's languages). The app
starts a trip, sends its latest state every 10 to 30 seconds, and stops it; anyone with the link sees the page at `/t/<id>`.

**Set up once:** in Cloudflare, Workers > `horizon-maps-keys` > Settings > Domains & Routes > Add > Custom domain >
`trip.hrznmaps.com`. That is the address in `TRIP_SITE` (`wrangler.toml`) that links are made with. It uses the same database.

**What is stored (privacy):** the latest position (about 1 m), the way still ahead without its last kilometre, arrival time, distance
left, and the name of the town. Never the destination, never where the car has been (each update replaces the one before), and no
position at all within a kilometre of the end. Stopping or arriving deletes the position at once and the rest an hour later. A phone
that goes quiet for an hour, or 8 hours in all, ends it. The link has 120 random bits and is the only way in; only the phone that
started a trip has the second key that can change it. The random install ID is kept as a one-way code, for the limits (5 at once, 40 a day).

## Shared road reports

Drivers report police, crashes, hazards and so on, and see what other Horizon drivers reported nearby. Both editions (GitHub
and Play, free or Plus) use it. The code is in `reports.js`; the endpoints are in `worker.js`.

- `POST /session` with `{"install": "<random id>", "want": "reports"}`: a 6-hour reports session, for anyone. No Mapbox token,
  no Play check. It can't be used for TomTom, and a Plus session can't be used for reports.
- `GET /reports?bbox=west,south,east,north` (header `X-Report-Session`): the reports in a box. Like the incidents, the box is
  moved to the 0.1 degree grid and the answer is kept 20 seconds, so many phones in one area cost one database lookup.
- `POST /reports` with `{"type", "lat", "lon", "heading"?, "accuracy"?}`: a new report.
- `POST /reports/<id>/vote` with `{"vote": "still_there"}` or `{"vote": "no_longer_there"}`.

**Types and how long they last** (`TYPES` in `reports.js`): police 1.5 h, accident 2 h, hazard 3 h, broken_down 45 min,
mobile_camera 2 h, traffic_jam 45 min, construction 1 day, road_closure 6 h. "Still there" pushes the end out (by half to a
whole life) up to a maximum per type (police 4 h, hazard 8 h...). Each "gone" halves the time left; two "gone" votes with
more gone than still there hide it; the reporter's own "gone" removes it at once.

**Confidence:** a report from one phone is sent as `"confidence": "low"` until a second phone says it's still there (or
reports the same thing within 150 m, which counts as a confirmation rather than a second marker): then `"confirmed"`.

**Limits** (`LIMITS`): 3 reports a minute and 30 a day per install; 10 votes a minute and 200 a day; a second report of the
same type within 100 m from the same install is ignored; reports at impossible positions (0,0, off the map, a rough fix) are
refused; at most 20 new report sessions an hour from one internet address (kept in memory only).

**Country rules:** `REPORT_RULES` in `wrangler.toml` lists the types switched off by country, for example
`{"CH": ["police", "mobile_camera"]}`. The phone's country comes from Cloudflare. Those reports are neither accepted from
nor sent to phones there, and the app also hides them using the country it detects. To change it quickly, edit the variable
in the Cloudflare dashboard (Workers › horizon-maps-keys › Settings › Variables); then copy the same text into `wrangler.toml`,
or the next deploy puts the old value back. Check the law before changing it; the defaults (Switzerland, Germany; mobile
cameras in France) match the app's existing "Off where they're banned" camera switch.

**Other sources later:** every report has a `source` ("user" for drivers). A road authority's feed or Roadbeacon's relays can be
added as one entry in `SOURCES` (reports.js) and one in `FEEDS` (worker.js), a function that returns items shaped
`{ref, type, lat, lon, heading?, created?, expires?}`. They're read every 15 minutes into the same store, and the app needs
no change. Field and type names follow Roadbeacon's road events (Nostr kinds 1315 and 1316): `rb.t` on each report is
Roadbeacon's category, positions have six decimals, and each report carries a 6-character geohash. Nothing talks to Nostr yet.

### Reports swapped with another app (Pusula Maps)

The code is in `partners.js`. The two servers talk to each other; neither app contacts the other one's server. **Both halves are
off until set up**, and each can be switched off alone.

- **Receiving:** once a minute the other server's list of live reports is read and kept with ours, with `source` "pusula". The
  app needs no change to show them. Set the secrets `PUSULA_FEED_URL` (https) and `PUSULA_FEED_KEY` (sent as
  `Authorization: Bearer <key>`) in Workers › horizon-maps-keys › Settings › Variables and Secrets. Delete either and their
  reports are gone within 15 minutes.
- **Sending:** `GET /partner/reports` lists our own drivers' live reports, only those sent with `"partners": true` (the driver
  agreed), never another app's. Needs the secret `PUSULA_SEND_KEY` (24 characters or more) and `PARTNER_SEND` set to "on". Don't
  switch it on before the app asks drivers for it and the privacy policy says so.
- The app is told which halves are on (`partner` in every `GET /reports` answer, and `GET /partner`), and only then shows its
  wording about the other app: "Share with Pusula Maps too" once sending is on. Drivers already sharing are asked once.
- `/health` shows whether each half is on and how the last read went.

Both lists have the same shape. Times are UTC seconds; a report missing from the list is gone:

    {"version": 1, "at": 1800000000, "reports": [
      {"id": "abc123", "type": "hazard", "lat": 50.9, "lon": -1.4, "heading": 90,
       "created": 1799999000, "expires": 1800009000, "still": 1, "gone": 0}]}

Their types are turned into ours by `PARTNERS` in `partners.js`; a type not listed there is left out. A report never lasts longer
than one of our own of that type. The same thing from both apps is sent to phones once, as confirmed. One that Horizon drivers
vote away stays away. The country rules apply to what phones here are sent; the other app must follow the law in its own.

### What is stored (privacy)

- Per report: type, position (6 decimals), heading if known, made / last confirmed / expiry times, vote counts, source,
  geohash. No name, email, account, route or speed.
- Instead of the install ID: a code that changes every day (for the limits and the 100 m rule), and per vote a code made from
  the install and that one report, so votes on different reports can't be linked. Both are keyed with `SESSION_SECRET`.
- Today's counts per install for the limits; deleted the next day.
- Every 15 minutes (the cron in `wrangler.toml`) expired reports and their votes are deleted. Votes older than 15 days go too.
- Nothing is logged. Internet addresses are never stored, only counted in memory for an hour as a short hash.

### Why D1 (and not a Durable Object)

D1 is Cloudflare's small SQL database. It fits this better than a Durable Object because the main question is "which
reports are in this box", which is one indexed SQL query; with a Durable Object we'd have to write that search ourselves,
or split the world into many objects. D1 needs one command to create and works on the free plan.

**Free-plan limits** (Cloudflare's, as of late 2026; check dash.cloudflare.com › D1 for current figures):
- 5 million rows read a day. Thanks to the 20-second shared answers, each grid square costs at most one lookup every 20
  seconds however many phones are there.
- 100,000 rows written a day. A report or a vote is about 3 writes, so roughly 30,000 reports and votes a day.
- 5 GB stored. A report is a few hundred bytes and they're deleted when they run out, so this won't be reached.
- The Worker itself: 100,000 requests a day (shared with the Plus key server). A phone asks for reports about every
  minute while driving: the one or two squares nearest it, and the rest of the route ahead (up to 6 squares) every third time.

**If a limit is passed:** the report calls fail until midnight UTC (the app keeps using the reports already on the phone and
carries on; the map and guidance are never affected). Nothing is lost or charged. If it happens often, the Workers paid plan
(about $5 a month) raises all of these a long way.

### Setting it up (once)

From this folder:
1. `wrangler d1 create horizon-reports`. It prints a `database_id`.
2. In `wrangler.toml`, remove the `#` from the four `[[d1_databases]]` lines and paste that id in place of
   `PASTE-THE-ID-FROM-wrangler-d1-create-HERE`. (They're left switched off so a push before this step can't break the deploy.)
3. `wrangler deploy` (or push: Cloudflare deploys `server/` by itself). The tables are made by the server the first time.
   `schema.sql` has the same tables, if you'd rather make them by hand (`wrangler d1 execute horizon-reports --remote --file schema.sql`).
4. Open `<server address>/health`: `reports` should say `ok`.
5. Put the server's address in `app/build.gradle.kts`, `REPORT_SERVER`, in both the `public` and `play` sections.

**From a phone** (no computer needed), in the Cloudflare dashboard in the phone's browser:
1. Storage & databases › D1 SQL database › Create › name it `horizon-reports`. Its page shows the database ID; that goes in
   `wrangler.toml` as above (it isn't secret), and the next push deploys it.
2. If `/health` says `SESSION_SECRET: missing`: Workers & Pages › horizon-maps-keys › Settings › Variables and secrets › Add,
   type Secret, name `SESSION_SECRET`, value a long random password (a password manager's generator is fine). Save and deploy.

`SESSION_SECRET` must already be set (it is, if the Plus key server is set up). If only reports are wanted, the other secrets
can be left out: reports still work.

### Tests

`node --test server/test/*.test.mjs` (Node 22 or later; it uses Node's own SQLite in place of D1).

## Retiring Mapbox

Once nearly everyone has the MapLibre version (Play Console › Statistics, by app version), remove the Mapbox secrets:
```
wrangler secret delete MAPBOX_USER
wrangler secret delete MAPBOX_SECRET
```
then delete the `sk.` token at account.mapbox.com › Tokens. From then on, an old Mapbox version that asks is told to update,
and the server never contacts Mapbox. `/health` shows `mapbox: not set`, which is expected.

## Setting it up (once)

1. **Cloudflare**: make a free account at dash.cloudflare.com. Install Wrangler (`npm i -g wrangler`), then `wrangler login`.
2. **Mapbox** (only while old Mapbox versions of the app are still in use): at account.mapbox.com › Tokens, create a new token with the secret scope `tokens:write` and the public
   scopes `styles:read`, `styles:tiles`, `fonts:read`, `datasets:read`, `vision:read`. Copy it (it starts `sk.`).
3. **TomTom**: your TomTom API key from developer.tomtom.com.
4. **Google Play**: in Google Cloud, create a service account, download its JSON key, and in Play Console › Users and
   permissions invite its email with "View financial data, orders and cancellation survey responses".
5. **Secrets**: from this folder run each of these and paste the value when asked:
   ```
   wrangler secret put MAPBOX_USER            # your Mapbox username
   wrangler secret put MAPBOX_SECRET          # the sk. token from step 2
   wrangler secret put TOMTOM_KEY             # step 3
   wrangler secret put SESSION_SECRET         # any long random text
   wrangler secret put GOOGLE_SERVICE_ACCOUNT # the whole JSON file from step 4
   ```
6. **Deploy**: `wrangler deploy`. It prints the server's address (like `https://horizon-maps-keys.<you>.workers.dev`).
7. **Switch it on in the app**: put that address in `app/build.gradle.kts`, in the `play` flavour's `KEY_SERVER`.

## Play Console

One subscription, product ID `horizon_plus`, with two base plans:
- `monthly`: £1.99, renews monthly
- `yearly`: £18.99, renews yearly (20% less than twelve months)

Each with an offer giving new subscribers a 7-day free trial.
