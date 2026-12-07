-- The tables for shared road reports (the server makes them itself; this is for making them by hand). Made from SCHEMA in reports.js.
CREATE TABLE IF NOT EXISTS reports ( id TEXT PRIMARY KEY, type TEXT NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL, heading INTEGER, created INTEGER NOT NULL, confirmed INTEGER NOT NULL, expires INTEGER NOT NULL, still INTEGER NOT NULL DEFAULT 0, gone INTEGER NOT NULL DEFAULT 0, others INTEGER NOT NULL DEFAULT 0, source TEXT NOT NULL, source_ref TEXT, geohash TEXT NOT NULL, cell INTEGER NOT NULL, who TEXT, owner TEXT);
CREATE INDEX IF NOT EXISTS reports_cell ON reports(cell, expires);
CREATE INDEX IF NOT EXISTS reports_who ON reports(who);
CREATE INDEX IF NOT EXISTS reports_expires ON reports(expires);
CREATE UNIQUE INDEX IF NOT EXISTS reports_source_ref ON reports(source, source_ref);
CREATE TABLE IF NOT EXISTS votes (report TEXT NOT NULL, voter TEXT NOT NULL, vote TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY (report, voter));
CREATE TABLE IF NOT EXISTS quota (who TEXT PRIMARY KEY, day INTEGER NOT NULL, reports INTEGER NOT NULL DEFAULT 0, votes INTEGER NOT NULL DEFAULT 0, minute INTEGER NOT NULL DEFAULT 0, rmin INTEGER NOT NULL DEFAULT 0, vmin INTEGER NOT NULL DEFAULT 0);
