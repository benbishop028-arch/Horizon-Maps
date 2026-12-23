# The search check

287 real searches (house numbers, houses that aren't mapped, streets, businesses, postcodes, everyday typing with slips) with where the
right answer is, for checking a change to the search before it goes out. The app's own code runs them on the real search files.

1. In a copy of the project, add `testImplementation("org.robolectric:robolectric:4.15.1")` and put `SearchCheck.kt` with the other tests.
2. `SEARCH_CHECK=<this folder> gradle :app:testPublicReleaseUnitTest --tests '*SearchCheck'`
3. `python3 -I score.py <this folder>`

`SEARCH_FILES` can point it at a local copy of the files instead (then the 220 MB is only fetched once).

On 24 December 2026, with the files of 23 December, first in the list: mapped houses 62 of 66, houses between mapped ones 32 of 34,
streets with no numbers 39 of 40, businesses 83 of 85, postcodes 44 of 44, everyday typing 9 of 18 (most of the rest are well known places
far away, which the files built after that date have in the country's list).
