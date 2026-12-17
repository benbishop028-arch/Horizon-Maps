# Setting up Horizon Maps Plus: a checklist

Do these in order. Menu names on these sites change now and then, so if a button has a slightly different name, look for the nearest match.
Nothing here changes the app until the very last step. `README.md` in this folder has the same steps for developers.

## Before you start
- A computer (not the head unit), with Node.js installed (nodejs.org, the "LTS" download).
- The Google Play developer account the app is published under.

## 1. The subscription in Google Play
1. Play Console › your app › **Monetize with Play** › **Subscriptions** › **Create subscription**.
2. Product ID: `horizon_plus` (exactly, lower case). Name: Horizon Maps Plus.
3. Add a base plan with ID `monthly`: renews monthly, £1.99. Activate it.
4. Add a second base plan with ID `yearly`: renews yearly, £18.99. Activate it.
5. On each base plan, add an **offer**: eligibility "new customer acquisition", phase "free trial", 7 days. Activate it.
6. Activate the subscription itself.
7. Play Console › **Setup** › **License testing**: add your own Google account as a tester, so you can "buy" it without being charged.

## 2. Let the server ask Google "is this person paid up?"
1. Go to console.cloud.google.com and make a project (any name).
2. In that project, search for **Google Play Android Developer API** and click **Enable**.
3. **IAM and admin** › **Service accounts** › **Create service account** (any name). Skip the optional steps.
4. Open the new service account › **Keys** › **Add key** › **Create new key** › **JSON**. A file downloads. Keep it private. Never put it in the repo.
5. Copy the service account's email address (it ends `iam.gserviceaccount.com`).
6. Play Console › **Users and permissions** › **Invite new users**. Paste that email. Give it permission **View financial data, orders and cancellation survey responses**. Send the invite.
7. Google can take up to a day or two before this starts working. If the next steps fail with a Google error, wait and try again.

## 3. Your Mapbox key (only for old Mapbox versions of the app)
The MapLibre version of the app doesn't need this. Skip it on a new server; on an existing one, see "Retiring Mapbox" in README.md.
1. account.mapbox.com › **Tokens** › **Create a token**.
2. Tick the secret scope **TOKENS:WRITE**. Also tick the public scopes: **STYLES:READ**, **STYLES:TILES**, **FONTS:READ**, **DATASETS:READ**, **VISION:READ**.
3. Create it, then copy the token straight away (it starts `sk.`). It is only shown once.
4. Note your Mapbox **username** (shown on the account page).

## 4. Your TomTom key
developer.tomtom.com › Dashboard › Keys. Copy your API key.

## 5. Put the server online (Cloudflare)
1. Make a free account at dash.cloudflare.com.
2. On your computer, open a terminal in the `server` folder of this repo and run:
   ```
   npm i -g wrangler
   wrangler login
   ```
3. Add the five secrets. Each command asks you to paste the value:
   ```
   wrangler secret put MAPBOX_USER            (your Mapbox username)
   wrangler secret put MAPBOX_SECRET          (the sk. token from step 3)
   wrangler secret put TOMTOM_KEY             (from step 4)
   wrangler secret put SESSION_SECRET         (any long random text, 40 or more characters)
   wrangler secret put GOOGLE_SERVICE_ACCOUNT (the whole contents of the JSON file from step 2)
   ```
4. Run `wrangler deploy`. It prints the server's address, like `https://horizon-maps-keys.yourname.workers.dev`.
5. Check it: open that address in a browser. It should say "Horizon Maps key server".

## 6. Switch it on in the app
Give that address to Claude (or Copilot). It goes in `app/build.gradle.kts`, in the `play` section, on the `KEY_SERVER` line, then one push and a normal build.
Nothing changes for the GitHub version. Only the Play version gets the Plus screen.

## 7. Test it before telling anyone
1. Wait until Google has approved the closed test, then install the Play version from the test link on a phone signed in as your licence-tester account.
2. Open the Plus screen. You should see both prices and "7-day free trial".
3. Buy it. Play shows "test card, always approves". The map should switch to the full 3D map with traffic and search within a minute.
4. In the Play Store app, cancel the subscription. Plus should **stay on** until the end of the paid period (a test subscription lasts a few minutes).
5. Do a normal short drive with Plus on, then another with airplane mode turned on mid-trip.

## Costs to check
- **Cloudflare:** the free plan allows 100,000 requests a day. Every search, route and traffic update from every Plus user goes through it. If you outgrow it, the paid plan is about $5 a month.
- **TomTom:** every Plus user now uses your account. Look at TomTom's free allowance and prices, and compare with £1.99 a month. Check your usage page weekly for the first month.
- Nothing stops one person using a lot. If that becomes a problem, a per-person limit can be added later.

## Deploying
The key server deploys itself from this folder: Cloudflare builds it whenever something under `server/` changes on `main`.
