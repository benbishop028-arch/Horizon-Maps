# Driver speeds: design and wording to approve

Part 3 of [TRAFFIC_PLAN.md](TRAFFIC_PLAN.md). **Draft of 26 December 2026. Nothing here is built or switched on.** The owner has agreed the question, the switch, the cap and the 3 drivers.

## How it works

1. You say yes, once, to a question of its own. It is off until then, in the Google Play version only, and the app works the same without it.
2. While you drive with the app open, the phone works out which stretch of main road you are on and how fast you went along it.
3. It waits until you have gone at least 1 km and 3 minutes further before a stretch can be sent. So the end of a trip is never sent, and nor is the first 1 km and 3 minutes.
4. Every few minutes it sends a small, mixed-up batch. For each stretch: its number, the direction, the speed, the time to the nearest 5 minutes and a one-time code.
5. The server splits the batch up at once, adds the speeds together and deletes the single ones within a day.
6. A speed is shown to others only once enough different drivers have been along that stretch.

## Decisions built in

- **Speeds are capped at 10 mph (15 km/h) over the limit, on the phone** (the owner's choice, 26 December). Someone doing 95 in a 70 is sent as 80. Where the limit isn't known, nothing over 80 mph (130 km/h) is sent. The server can still tell that a car was up to 10 mph over, but not whose, and single speeds are gone within a day.
- **The one-time code** is made from a secret on the phone, the stretch and the date. The same car on the same stretch that day counts once. Codes from different stretches or days can't be matched up.
- **How "3 different drivers" is counted.** The code changes every day, so one person driving to work on 3 days would look like 3 drivers. That was a hole in the plan. So:
  - Live: 3 different codes in the last 15 minutes.
  - Usual: at least 3 different codes **on the same day**, on at least 3 different days. It takes longer to fill in, but one person can never be shown alone.
- **Rounded** to 5 mph or 10 km/h when shown. Below the minimum nothing is shown, not even that somebody was there.
- **No lasting record of who said yes.** The date and the version of the wording are kept on the phone. If the wording changes in a way that matters, everyone is asked again.

## What could still go wrong

- **3 is a low number.** On a quiet road, three neighbours could be the three. Main roads only, rounding and leaving out trip ends make this small, not zero. And in a group of 3, two people who know each other could work out the third one's speed; 5 makes that much harder. The owner chose 3.
- **The server sees an internet address with each batch**, as any server does. It is not stored with speeds. It is used for a moment to stop floods.
- **Made-up speeds.** With no accounts, someone could send false ones. Impossible speeds are refused, each address can only send so much, and one that disagrees with buses and signs counts for less.

## The question in the app

Asked once, when parked, never during setup or on the screen that sells Plus. Both buttons look the same.

> **Help show traffic to other drivers?**
>
> If you say yes, the app shares how fast traffic is moving on the main roads you drive.
>
> **What is sent:** The stretch of road, which way you were going, the speed (capped at 10 mph over the limit), and the time to the nearest 5 minutes.
> **What is never sent:** Your name, an ID, your route, or where a trip starts and ends.
> **Who sees it:** Nobody sees yours alone. A speed only shows once at least 3 drivers have passed.
> **When:** Only while you drive with the app open.
>
> Everything in the app works the same either way. You can change this any time in Settings › Traffic. [Privacy policy]
>
> [No thanks] [Yes, share]

In Settings › Traffic: **Share traffic speeds**: "Speeds on main roads, with no name, ID or route". Off by default. Turning it off stops it at once and deletes anything waiting to be sent.

## For the privacy policy (add only when it is switched on)

Under "Optional features":

> - **Sharing traffic speeds (Google Play edition):** off unless you turn it on. If you do, then while you drive with the app open, it sends the developer's server, hosted on Cloudflare, how fast you went along stretches of main road: the stretch, your direction, the speed (capped at 10 mph, or 15 km/h, over the limit) and the time to the nearest 5 minutes. The first and last part of every trip, at least 1 km and 3 minutes each, is never sent. No name, account, route, exact position or lasting ID goes with it. A one-time code, different for every stretch and every day, stops one car being counted twice. The server doesn't keep which stretches were sent together, or your IP address with them. Single speeds are deleted within a day, once added to an average. An average is only shown to others when at least three different drivers have been along that stretch. We rely on your consent for this. You can take it back at any time in Settings > Traffic, which stops it at once and deletes anything waiting to be sent. Speeds already sent can't be picked out as yours, so they can't be deleted one by one, but they are gone within a day.

"The short version" and "How long information is kept" need a line each too: the first says today that the server stores no trips, which stays true, and the second lists everything the server keeps.

## For Google Play's Data safety form

| Question | Answer |
|---|---|
| Data type | Location > **Precise location** (a stretch of road is smaller than Google's 3 square km) |
| Collected? | Yes |
| Shared with others? | No (only averages of several drivers are shown) |
| Handled only for a moment? | No (single speeds are kept up to a day) |
| Required or optional? | Optional: people choose |
| Why | App functionality |
| Encrypted on the way? | Yes |

Precise location may already be on the form for other features. If so, check that these answers still fit all of them together.

## The owner's list

- [x] The question and Settings switch: yes (26 December)
- [x] Speeds: capped at 10 mph over the limit, not at the limit
- [x] 3 drivers
- [ ] Check the wording against the ICO's guidance on consent: https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/lawful-basis/consent/what-is-valid-consent
- [ ] Ask the ICO, or use the checks on its site, about two things I can't decide: whether a "data protection impact assessment" is needed (likely, as it is about where people are; it can be drafted from this page), and whether the yearly data protection fee applies

This is not legal advice.
