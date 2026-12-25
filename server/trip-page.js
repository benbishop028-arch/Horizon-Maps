// The web page a trip link opens (GET /t/<id>). The same page for every link: it asks for the trip itself.
import { TEXT } from "./trip-text.js";

const LIB = "https://cdn.jsdelivr.net/npm/maplibre-gl@5.24.2/dist/maplibre-gl";
const JS_SUM = "sha384-X6kbdejl82fAIaiA17OIV7LfhWyT6rQvwuUjE6h1+vcrMM+DMjVkzy6lgHDrNksF", CSS_SUM = "sha384-uTttxo/aOKbdE5RlD/SPzSDoDmNvGlUYPjONi2MN/b7c9HPSvW07OIuyP7uL6jxK";
const MAP = "https://tiles.openfreemap.org";

const CSS = `
:root{--b:#fbfcfd;--t:#e7eaf1;--x:#14161b;--s:#5c6472;--late:#b26a00;color-scheme:light dark}
@media(prefers-color-scheme:dark){:root{--b:#14161c;--t:#2b2f39;--x:#f4f5f7;--s:#a9afba;--late:#ffb020}}
*{box-sizing:border-box}html,body{height:100%;margin:0}
body{background:var(--b);color:var(--x);font:500 16px/1.3 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;overflow:hidden}
#map{position:absolute;inset:0;background:var(--t)}
#card{position:absolute;left:12px;right:12px;bottom:calc(14px + env(safe-area-inset-bottom));max-width:440px;margin:0 auto;background:var(--b);border-radius:26px;padding:20px;box-shadow:0 6px 24px #0004}
#to{color:var(--s);overflow-wrap:anywhere}
.row{display:flex;align-items:flex-end;justify-content:space-between;gap:14px;margin:8px 0 18px}
#time{font-size:46px;font-weight:800;line-height:1;font-variant-numeric:tabular-nums}
#left{text-align:end}#mins{font-size:20px;font-weight:700}#dist{font-size:14px;color:var(--s)}
#bar{height:7px;border-radius:9px;background:var(--t);position:relative}
#done{height:7px;border-radius:9px;background:#3f7bff;width:0;transition:width 1s}
#live{display:flex;align-items:center;gap:10px;margin-top:16px;font-size:14px;color:var(--s)}
#dot{width:9px;height:9px;border-radius:9px;background:#34c759;box-shadow:0 0 0 4px #34c75938;flex:none}
.old #dot{background:var(--late);box-shadow:none}.old #live{color:var(--late)}
#end{position:absolute;inset:0;display:none;flex-direction:column;align-items:center;justify-content:center;gap:14px;padding:26px;text-align:center;background:var(--b)}
#end svg{width:84px;height:84px}#end h1{font-size:34px;font-weight:800;margin:0}#end p{margin:0;color:var(--s);max-width:30em}
.over #end{display:flex}.over #map,.over #card,.over #follow{display:none}
.bare #map,.bare #follow{display:none!important}.bare #card{bottom:auto;top:50%;transform:translateY(-50%)}
#follow{position:absolute;top:14px;right:14px;width:48px;height:48px;border:0;border-radius:50%;background:var(--b);display:none;align-items:center;justify-content:center;box-shadow:0 2px 10px #0004;cursor:pointer}
#follow svg{width:24px;fill:#3f7bff}
.car{width:44px;height:44px}
[hidden]{display:none!important}
@media(prefers-reduced-motion:reduce){#done{transition:none}}
`;

// (runs in the visitor's browser. Whatever the server says is only ever put in as text)
// It is kept as text, not as a function: Cloudflare's build adds calls to a helper of its own to functions, which browsers do not have.
const CLIENT = String.raw`function client(TEXT, MAP) {
  const $ = id => document.getElementById(id);
  // the language: exactly the browser's, or its first part
  let lang = "en";
  for (const l of navigator.languages || [navigator.language]) {
    let k = String(l).toLowerCase();
    if (/^zh/.test(k)) k = /hk|mo/.test(k) ? "zh-hk" : /tw|hant/.test(k) ? "zh" : "zh-cn";
    if (/^(no|nn)\b/.test(k)) k = "nb";
    const hit = TEXT[k] ? k : TEXT[k.split("-")[0]] ? k.split("-")[0] : "";
    if (hit) { lang = hit; break; }
  }
  const T = TEXT[lang], say = (i, x) => T[i].replace("{0}", x);
  const loc = lang === "zh" ? "zh-TW" : (navigator.languages || []).find(l => l.toLowerCase().startsWith(lang)) || lang;
  document.documentElement.lang = lang;
  document.documentElement.dir = /^(ar|he|ur)$/.test(lang) ? "rtl" : "ltr";
  const unit = (n, u, digits = 0) => { try { return new Intl.NumberFormat(loc, { style: "unit", unit: u, maximumFractionDigits: digits }).format(n); } catch (e) { return n.toFixed(digits) + " " + u; } };
  const span = s => { const m = Math.max(1, Math.round(s / 60)); return m < 60 ? unit(m, "minute") : unit(Math.floor(m / 60), "hour") + (m % 60 ? " " + unit(m % 60, "minute") : ""); };
  const far = (m, mi) => { const d = m / (mi ? 1609.344 : 1000); return unit(d, mi ? "mile" : "kilometer", d < 10 ? 1 : 0); };
  const clock = s => new Intl.DateTimeFormat(loc, { hour: "numeric", minute: "2-digit" }).format(new Date(s * 1000));

  let map = null, car = null, line = [], v = 0, last = null, skew = 0, follow = true, timer = 0, over = false, ready = false;
  const dark = matchMedia("(prefers-color-scheme: dark)");
  const shape = () => ({ type: "Feature", properties: {}, geometry: { type: "LineString", coordinates: ahead() } });
  const ahead = () => last && last.lat != null && line.length ? [[last.lon, last.lat], ...line.slice(nearest([last.lon, last.lat]) + 1)] : line;
  function draw() {
    if (!map || !ready) return;
    if (map.getSource("way")) { map.getSource("way").setData(shape()); return; }
    map.addSource("way", { type: "geojson", data: shape() });
    map.addLayer({ id: "way-edge", type: "line", source: "way", layout: { "line-cap": "round", "line-join": "round" }, paint: { "line-color": "#1f4fc4", "line-width": 9 } });
    map.addLayer({ id: "way", type: "line", source: "way", layout: { "line-cap": "round", "line-join": "round" }, paint: { "line-color": "#3f7bff", "line-width": 6 } });
  }
  function start(at) {
    if (map || !window.maplibregl) return;
    try {
      map = new maplibregl.Map({ container: "map", style: MAP + "/styles/" + (dark.matches ? "fiord" : "liberty"), center: at, zoom: 13, attributionControl: false, dragRotate: false, pitchWithRotate: false });
    } catch (e) { return; }   // (no WebGL: the card still says it all)
    map.touchZoomRotate.disableRotation();
    map.addControl(new maplibregl.AttributionControl({ compact: true }), "top-left");
    map.on("style.load", () => { ready = true; draw(); });
    map.on("dragstart", () => { follow = false; $("follow").style.display = "flex"; });
    const el = document.createElement("div"); el.className = "car"; el.innerHTML = $("arrow").innerHTML;
    car = new maplibregl.Marker({ element: el, rotationAlignment: "map" }).setLngLat(at).addTo(map);
    dark.addEventListener("change", () => { if (!map) return; ready = false; map.setStyle(MAP + "/styles/" + (dark.matches ? "fiord" : "liberty"), { diff: false }); });
    aim(at, true);
  }
  // the car, with the next few miles of the way ahead
  function aim(at, first) {
    if (!map || !follow) return;
    const b = new maplibregl.LngLatBounds(at, at);
    let d = 0;
    for (let i = 1; i < line.length && d < 0.12; i++) { d += Math.hypot(line[i][0] - line[i - 1][0], line[i][1] - line[i - 1][1]); if (i > nearest(at)) b.extend(line[i]); }
    map.fitBounds(b, { padding: { top: 70, left: 50, right: 50, bottom: $("card").offsetHeight + 50 }, maxZoom: 14.5, duration: first ? 0 : 900 });
  }
  function nearest(at) {
    let k = 0, best = 1e9;
    for (let i = 0; i < line.length; i++) { const d = Math.hypot((line[i][0] - at[0]) * Math.cos(at[1] * Math.PI / 180), line[i][1] - at[1]); if (d < best) { best = d; k = i; } }
    return k;
  }
  function finish(o) {
    over = true; clearTimeout(timer);
    document.body.className = "over";
    $("tick").toggleAttribute("hidden", o.state !== "arrived");
    $("etitle").textContent = o.state === "arrived" ? T[6] : T[8];
    $("ewhere").textContent = o.state === "arrived" ? (o.town ? o.town + " · " : "") + clock(o.arrive || o.at) : "";
    $("enote").textContent = T[7];
    document.title = $("etitle").textContent;
    if (map) { map.remove(); map = null; }
  }
  function show() {
    const o = last; if (!o || over) return;
    const now = Date.now() / 1000 + skew, old = now - o.at > 90;
    document.body.className = (old ? "old" : "") + (o.lat == null ? " bare" : "");
    $("to").textContent = o.state === "near" ? T[5] + (o.town ? " · " + o.town : "") : o.town ? say(0, o.town) : T[1];
    document.title = $("to").textContent;
    $("time").textContent = o.arrive ? clock(o.arrive) : "";
    $("mins").textContent = o.arrive ? span(o.arrive - now) : "";
    $("dist").textContent = o.left != null && o.state === "live" ? say(2, far(o.left, o.mi)) : "";
    if (o.total && o.left != null) $("done").style.width = Math.max(2, Math.min(100, 100 * (1 - o.left / o.total))) + "%";
    $("note").textContent = old ? say(4, span(now - o.at)) : T[3];
  }
  async function ask() {
    clearTimeout(timer);
    let wait = 10;
    try {
      const r = await fetch(location.pathname.replace(/\/$/, "") + "/now?v=" + v, { cache: "no-store" });
      if (!r.ok) throw 0;
      const o = await r.json();
      skew = o.now - Date.now() / 1000;
      if (o.state !== "live" && o.state !== "near") return finish(o);
      last = o;
      if (o.line) { line = []; for (let i = 0; i < o.line.length; i += 2) line.push([o.line[i + 1] / 1e5, o.line[i] / 1e5]); v = o.v; }
      if (o.lat != null) {
        const at = [o.lon, o.lat];
        show(); draw();   // (the card first: the map is fitted into the room it leaves)
        if (!map) start(at); else { car.setLngLat(at); aim(at); }
        if (car) { const g = car.getElement().querySelector("path"); g.style.display = o.h == null ? "none" : ""; car.setRotation(o.h || 0); }
      } else if (o.state === "near") { line = []; if (map) { map.remove(); map = car = null; ready = false; } }
    } catch (e) { wait = 20; }
    show();
    if (!over && !document.hidden) timer = setTimeout(ask, wait * 1000);
  }
  $("follow").onclick = () => { follow = true; $("follow").style.display = "none"; if (last && last.lat != null) aim([last.lon, last.lat]); };
  document.addEventListener("visibilitychange", () => { if (!document.hidden && !over) ask(); });
  setInterval(show, 5000);
  ask();
}`;

const BODY = `<div id="map"></div>
<button id="follow" aria-label="Follow"><svg viewBox="0 0 24 24"><path d="M12 2 20 21 12 17 4 21Z"/></svg></button>
<main id="card"><div id="to"></div><div class="row"><div id="time"></div><div id="left"><div id="mins"></div><div id="dist"></div></div></div><div id="bar"><div id="done"></div></div><div id="live"><span id="dot"></span><span id="note"></span></div></main>
<div id="end"><svg id="tick" viewBox="0 0 84 84" fill="none"><circle cx="42" cy="42" r="42" fill="#1f9d4a"/><path d="M26 43l11 11 21-23" stroke="#fff" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/></svg><h1 id="etitle"></h1><p id="ewhere"></p><p id="enote"></p></div>
<template id="arrow"><svg viewBox="0 0 44 44" width="44" height="44"><circle cx="22" cy="22" r="21" fill="#2f6c9c" stroke="#9ad4f5" stroke-width="1.5"/><circle cx="22" cy="22" r="7" fill="#fff"/><path d="M22 7 34 34 22 28.5 10 34Z" fill="#fff" stroke="#1c2b4a" stroke-width="1.5"/></svg></template>`;

export function page() {
  const n = btoa(String.fromCharCode(...crypto.getRandomValues(new Uint8Array(16))));
  const html = `<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><meta name="robots" content="noindex"><title>Horizon Maps</title>
<link rel="stylesheet" href="${LIB}.css" integrity="${CSS_SUM}" crossorigin="anonymous"><style>${CSS}</style></head><body>${BODY}
<script src="${LIB}.js" integrity="${JS_SUM}" crossorigin="anonymous"></script><script nonce="${n}">(${CLIENT})(${JSON.stringify(TEXT)},${JSON.stringify(MAP)})</script></body></html>`;
  return new Response(html, { headers: {
    // (no-transform: Cloudflare may not add its visitor statistics, which would be told the link)
    "content-type": "text/html; charset=utf-8", "cache-control": "no-store, no-transform", "x-robots-tag": "noindex", "x-content-type-options": "nosniff",
    // (the link is the only key to the trip, so it's never passed on to the map's servers)
    "referrer-policy": "no-referrer",
    "content-security-policy": `default-src 'none'; script-src 'nonce-${n}' https://cdn.jsdelivr.net/npm/maplibre-gl@5.24.2/; style-src 'unsafe-inline' https://cdn.jsdelivr.net/npm/maplibre-gl@5.24.2/; connect-src 'self' ${MAP}; img-src data: blob: ${MAP}; worker-src blob:; base-uri 'none'; form-action 'none'; frame-ancestors 'none'`,
  } });
}
