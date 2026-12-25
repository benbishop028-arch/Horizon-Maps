// The US states read by world.js. (On its own, as both roads.js and abroad.js need it.)
/** From the US Department of Transportation's list of open feeds (data.transportation.gov/d/69qe-yiui), those that need no key and have something in them.
 * [feed]: its address is looked up in that list each time, as it has the state's own public access code in it.
 * (Not Wisconsin: 511wi.gov turns away requests from Cloudflare, where this runs. Ask 511wi@dot.wi.gov.) */
export const STATES = [
  { id: "usaz", name: "Arizona", box: [-114.9, 31.3, -109.0, 37.1], url: "https://wzdxapi.aztech.org/construction" },
  { id: "usfl", name: "Florida", box: [-87.7, 24.4, -79.9, 31.1], url: "https://api.depot.fdot.gov/wzdx-latest" },
  { id: "usga", name: "Georgia", box: [-85.7, 30.3, -80.7, 35.1], feed: "gdot" },
  { id: "usia", name: "Iowa", box: [-96.7, 40.3, -90.1, 43.6], url: "https://iowa-atms.cloud-q-free.com/api/rest/dataprism/wzdx/wzdxfeed" },
  { id: "usid", name: "Idaho", box: [-117.3, 41.9, -111.0, 49.1], url: "https://511.idaho.gov/api/wzdx" },
  { id: "usin", name: "Indiana", box: [-88.2, 37.7, -84.7, 41.9], url: "https://in.carsprogram.org/carsapi_v1/api/wzdx" },
  { id: "usks", name: "Kansas", box: [-102.1, 36.9, -94.5, 40.1], url: "https://ks.carsprogram.org/carsapi_v1/api/wzdx" },
  { id: "usky", name: "Kentucky", box: [-89.7, 36.4, -81.9, 39.2], url: "https://storage.googleapis.com/kytc-its-2020-openrecords/public/feeds/WZDx/kytc_wzdx_v4.1.geojson" },
  { id: "usmd", name: "Maryland", box: [-79.6, 37.8, -75.0, 39.8], url: "https://filter.ritis.org/wzdx_v4.1/mdot.geojson" },
  { id: "usmn", name: "Minnesota", box: [-97.3, 43.4, -89.4, 49.5], url: "https://mn.carsprogram.org/carsapi_v1/api/wzdx" },
  { id: "usmo", name: "Missouri", box: [-95.9, 35.9, -89.0, 40.7], url: "https://traveler.modot.org/timconfig/feed/desktop/mo_wzdx.json" },
  { id: "usms", name: "Mississippi", box: [-91.7, 30.1, -88.0, 35.1], url: "https://api.mdottraffic.com/prod/v3/data/wzdx" },
  { id: "usnd", name: "North Dakota", box: [-104.1, 45.9, -96.5, 49.1], url: "https://travelfiles.dot.nd.gov/geojson_nc/wzdx_geojson.json" },
  { id: "usne", name: "New Hampshire, Vermont and Maine", box: [-73.5, 42.6, -66.9, 47.6], url: "https://api.dx.ne-compass.com/wzdx-latest/" },
  { id: "usok", name: "Oklahoma", box: [-103.1, 33.6, -94.4, 37.1], feed: "odot" },
  { id: "ussd", name: "South Dakota", box: [-104.1, 42.4, -96.4, 46.0], url: "https://sd.cdn.iteris-atis.com/wzdx/sd_wzdx_v1.geojson" },
  { id: "uswa", name: "Washington", box: [-124.9, 45.5, -116.9, 49.1], url: "https://wzdx.wsdot.wa.gov/api/v4/WorkZoneFeed" },
];
