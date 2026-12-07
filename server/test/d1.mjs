// A stand-in for Cloudflare D1 (env.DB) over Node's own SQLite, so the report store can be tested on a computer.
import { DatabaseSync } from "node:sqlite";

export function fakeD1() {
  const db = new DatabaseSync(":memory:");
  let reads = 0;
  const stmt = (sql, args = []) => ({
    sql, args,
    bind: (...a) => stmt(sql, a),
    async first() { const r = db.prepare(sql).get(...args); reads++; return r ?? null; },
    async all() { const rows = db.prepare(sql).all(...args); reads += rows.length; return { results: rows }; },
    async run() { db.prepare(sql).run(...args); return { success: true }; },
  });
  return {
    prepare: sql => stmt(sql),
    async batch(list) { db.exec("BEGIN"); try { for (const s of list) db.prepare(s.sql).run(...s.args); db.exec("COMMIT"); } catch (e) { db.exec("ROLLBACK"); throw e; } return []; },
    get rowsRead() { return reads; },
    raw: db,
  };
}
