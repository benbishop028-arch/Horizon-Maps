# The GitHub version: shrink only.
# Don't rename classes. The problem report, background log and Android Auto diagnostics name the classes and lines that did
# something, and they must stay readable without a mapping file. Most of the size saving comes from removing unused code (above all
# the big icon library), not from shorter names.
-dontobfuscate
# No optimising either: it merges small functions into their callers, which changes the class and line numbers those logs show
# (e.g. "RouteSync:84 < NavEngine:3191" in the problem report's "Last routes ended").
-dontoptimize
