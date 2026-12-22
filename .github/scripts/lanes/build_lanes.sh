#!/usr/bin/env bash
# Makes one area's lane files from its OpenStreetMap extract: build_lanes.sh <extract.osm.pbf> <area tag> <out folder> <work folder>
set -euo pipefail
PBF="$1"; TAG="$2"; OUT="$3"; W="$4"; HERE="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$OUT" "$W"
# the roads that can have lanes (whether they do is checked in build_lanes.py), and roundabouts
osmium tags-filter "$PBF" w/highway=motorway,motorway_link,trunk,trunk_link,primary,primary_link,secondary,secondary_link,tertiary,tertiary_link \
  w/junction=roundabout,circular -o "$W/roads.osm.pbf" --overwrite --no-progress
# painted crossings, give-way and stop lines, and the roads they are on (for the road's direction there)
osmium tags-filter -R "$PBF" n/highway=give_way,stop n/crossing=zebra,uncontrolled,marked n/crossing_ref=zebra -o "$W/points.osm.pbf" --overwrite --no-progress
if osmium getparents --no-progress -I "$W/points.osm.pbf" "$PBF" -o "$W/on.osm.pbf" --overwrite; then
  osmium tags-filter -R "$W/on.osm.pbf" w/highway=trunk,primary,secondary,tertiary,unclassified,residential,living_street,service -o "$W/on2.osm.pbf" --overwrite --no-progress
  osmium getid --no-progress -r -I "$W/on2.osm.pbf" "$PBF" -o "$W/on3.osm.pbf" --overwrite || true
fi
rm -f "$W/on.osm.pbf" "$W/on2.osm.pbf"
[ -s "$W/on3.osm.pbf" ] && P="$W/on3.osm.pbf" || P=""
osmium merge --no-progress "$W/roads.osm.pbf" "$W/points.osm.pbf" $P -o "$W/all.osm.pbf" --overwrite
osmium export "$W/all.osm.pbf" --no-progress -f geojsonseq --geometry-types=point,linestring --attributes=type,id -o "$W/all.geojsonseq" --overwrite
rm -f "$W"/roads.osm.pbf "$W"/points.osm.pbf "$W"/on3.osm.pbf "$W/all.osm.pbf"
python3 -I "$HERE/build_lanes.py" --in "$W/all.geojsonseq" --tag "$TAG" --out "$OUT"
rm -f "$W/all.geojsonseq"
