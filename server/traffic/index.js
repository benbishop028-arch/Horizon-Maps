// What Cloudflare runs: worker.js, and the store of roadworks (works.js), which needs Cloudflare's own database and so can't be tested here.
import { DurableObject } from "cloudflare:workers";
import worker from "./worker.js";
import { Kept } from "./works.js";

export class Works extends DurableObject {
  constructor(ctx, env) { super(ctx, env); this.kept = new Kept(ctx.storage.sql); }
  take(what) { this.kept.take(what); }
  list(now) { return this.kept.list(now); }
}
export default worker;
