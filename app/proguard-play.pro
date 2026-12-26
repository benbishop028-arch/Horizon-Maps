# The Google Play version: shrunk, optimised and renamed. From February 2027 Google Play wants at least 25% of an app's code to be
# each of those (Play Console: "DEX code optimisation is below our threshold").
# The app's own classes keep their names, so problem reports still say which part of the app did something, and the checks that look
# for them (RouteEnds, CarCardLog, BgLog) still work. Everything inside them, and the libraries, may be renamed. The line numbers in
# a Play problem report need that build's mapping file (HorizonNav-play-mapping on its Actions run).
-keepnames class com.headunit.launcher.**
