package com.headunit.launcher

import org.json.JSONObject
import java.util.Locale

/**
 * The vehicle routes are planned for (Settings > Routes > Vehicle): a car, or a lorry with its size and weight, so routes
 * keep off low bridges, weight limits and lorry bans. Read from the settings before every route ([load]).
 *
 * TomTom takes every measurement (lorry mode), the offline router (Valhalla's truck mode) takes every measurement too,
 * Mapbox only height, width and weight. A lorry never falls back to a car route: no lorry route means "No route found".
 */
object Vehicle {
    @Volatile var lorry = false
    @Volatile var heightCm = 400
    @Volatile var widthCm = 255
    @Volatile var lengthCm = 1650
    /** Weights in tonnes x 10 (440 = 44 t). */
    @Volatile var weightT10 = 440
    @Volatile var axleT10 = 115
    @Volatile var hazmat = false
    /** The hazardous load's ADR tunnel code, "B" to "E"; "" when not set (#677). */
    @Volatile var adr = ""
    val ADR_CODES = listOf("B", "C", "D", "E")
    /** Your top speed for arrival times in metres a second, 0 when off (GitHub #134): vans, lorries, towing. */
    @Volatile var topSpeedMs = 0.0
    /** Valhalla's soft preference for higher-class roads; online providers do not currently support this setting. */
    @Volatile var preferMainRoads = false
    /** Keeping off motorways on this trip (set with the route's other choices): offline routes keep off them too (#413). */
    @Volatile var avoidMotorways = false
    fun topMs(): Double = topSpeedMs
    /** The steps offered for it, in mph and in km/h (0 = off). */
    val TOP_MPH = listOf(0, 40, 45, 50, 52, 55, 56, 60, 62, 65, 70)
    val TOP_KMH = listOf(0, 60, 70, 80, 90, 100, 110, 120)

    /** "car", "moto" or "lorry", as it's set now. */
    fun kind(prefs: Prefs): String = prefs.s(PreferenceKeys.VEHICLE, "car").let { if (it == "moto" || it == "lorry") it else "car" }

    private val LOOK = listOf(PreferenceKeys.LOCATOR, PreferenceKeys.MODEL_SHAPE, PreferenceKeys.CAR_MODEL)
    /** Changes the kind of vehicle. A motorcycle (asked for from Peru) also becomes your arrow on the map; anything else brings back the one from before. */
    fun choose(prefs: Prefs, kind: String) {
        val was = kind(prefs)
        prefs.put(PreferenceKeys.VEHICLE, kind)
        if (kind == was) return
        if (kind == "moto") {
            prefs.put(PreferenceKeys.VEHICLE_LOOK, LOOK.joinToString("|") { prefs.s(it, "") })
            if (prefs.locatorStyle() == "model") prefs.put(PreferenceKeys.MODEL_SHAPE, "car") else prefs.put(PreferenceKeys.LOCATOR, "car")
            prefs.put(PreferenceKeys.CAR_MODEL, "moto")
        } else if (was == "moto" && prefs.s(PreferenceKeys.CAR_MODEL, "") == "moto") {
            val old = prefs.s(PreferenceKeys.VEHICLE_LOOK, "").split('|')
            for ((i, k) in LOOK.withIndex()) { val v = old.getOrElse(i) { "" }; if (v.isBlank()) prefs.remove(k) else prefs.put(k, v) }
            prefs.remove(PreferenceKeys.VEHICLE_LOOK)
        }
    }

    fun load(prefs: Prefs) {
        lorry = prefs.s(PreferenceKeys.VEHICLE, "car") == "lorry"
        heightCm = prefs.i(PreferenceKeys.LORRY_HEIGHT, 400).coerceIn(150, 600)
        widthCm = prefs.i(PreferenceKeys.LORRY_WIDTH, 255).coerceIn(150, 400)
        lengthCm = prefs.i(PreferenceKeys.LORRY_LENGTH, 1650).coerceIn(400, 3000)
        weightT10 = prefs.i(PreferenceKeys.LORRY_WEIGHT, 440).coerceIn(35, 1000)
        axleT10 = prefs.i(PreferenceKeys.LORRY_AXLE, 115).coerceIn(10, 300)
        hazmat = prefs.b(PreferenceKeys.LORRY_HAZMAT, false)
        adr = prefs.s(PreferenceKeys.LORRY_ADR, "any").takeIf { it in ADR_CODES }.orEmpty()
        preferMainRoads = prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false)
        val top = prefs.i(PreferenceKeys.TOP_SPEED, 0)
        topSpeedMs = if (top <= 0) 0.0 else if (prefs.s(PreferenceKeys.TOP_SPEED_UNIT, "mph") == "mph") top * 0.44704 else top / 3.6
    }

    /** The top speed as TomTom takes it (km/h), or "" when off. */
    private fun tomtomTop(): String = if (topSpeedMs > 0.0) "&vehicleMaxSpeed=" + Math.round(topSpeedMs * 3.6) else ""

    private fun f(v: Double) = String.format(Locale.US, "%.2f", v)

    /** TomTom's lorry mode (empty for a car). Weights in kilograms, sizes in metres. */
    fun tomtom(): String {
        if (!lorry) return tomtomTop()
        val sb = StringBuilder("&travelMode=truck&vehicleCommercial=true")
        sb.append("&vehicleHeight=").append(f(heightCm / 100.0))
        sb.append("&vehicleWidth=").append(f(widthCm / 100.0))
        sb.append("&vehicleLength=").append(f(lengthCm / 100.0))
        sb.append("&vehicleWeight=").append(weightT10 * 100)
        sb.append("&vehicleAxleWeight=").append(axleT10 * 100)
        if (hazmat) sb.append("&vehicleLoadType=otherHazmatGeneral")
        if (hazmat && adr in ADR_CODES) sb.append("&vehicleAdrTunnelRestrictionCode=").append(adr)
        return sb.toString() + tomtomTop()
    }

    /** The offline router's way of travelling: "truck" with the lorry's measurements, or "auto" for a car. */
    fun valhalla(req: JSONObject) {
        val topKmh = if (topSpeedMs > 0.0) Math.round(topSpeedMs * 3.6).toInt().coerceIn(10, 252) else 0
        if (!lorry) {
            req.put("costing", "auto")
            val options = JSONObject()
            if (topKmh > 0) options.put("top_speed", topKmh)
            // (avoiding motorways: Valhalla's strongest "keep off highways"; it still takes one where there's no other way)
            if (avoidMotorways) options.put("use_highways", 0.0)
            else OfflineRoadPreference.useHighways(preferMainRoads)?.let { options.put("use_highways", it) }
            avoiding(options)
            if (options.length() > 0) req.put("costing_options", JSONObject().put("auto", options))
            return
        }
        req.put("costing", "truck")
        req.put("costing_options", JSONObject().put("truck", JSONObject()
            .put("height", heightCm / 100.0)
            .put("width", widthCm / 100.0)
            .put("length", lengthCm / 100.0)
            .put("weight", weightT10 / 10.0)
            .put("axle_load", axleT10 / 10.0)
            .put("hazmat", hazmat).also { if (topKmh > 0) it.put("top_speed", topKmh); avoiding(it) }))
    }

    /** What to keep off (Settings › Routes › Avoid), in TomTom's words: tollRoads, ferries, carTrains, unpavedRoads. */
    @Volatile var avoid: List<String> = emptyList()
    /** The ones that rule a road out completely: Valhalla's milder "use_…" still takes a toll bridge when it's shorter. */
    private val STRICT = listOf("exclude_tolls", "exclude_ferries", "exclude_unpaved")

    private fun avoiding(o: JSONObject) {
        val a = avoid
        if ("tollRoads" in a) o.put("use_tolls", 0.0).put("exclude_tolls", true)
        if ("ferries" in a) o.put("use_ferry", 0.0).put("exclude_ferries", true)
        if ("carTrains" in a) o.put("use_rail_ferry", 0.0)
        // (a trip may still start and end on one)
        if ("unpavedRoads" in a) o.put("exclude_unpaved", true)
    }

    /** Whether keeping to paved roads ([paved] seconds) costs so much over the way with some gravel in it ([other]) that nobody would. */
    fun worthGravel(paved: Double, other: Double) = other > 0 && paved > other * 1.25 + 240

    /** Takes the strict ones ([which]) back out of [req], for a place there's no other way to (an island, say). False when there were none. */
    fun loosen(req: JSONObject, which: List<String> = STRICT): Boolean {
        val all = req.optJSONObject("costing_options") ?: return false
        var any = false
        for (k in all.keys()) { val o = all.optJSONObject(k) ?: continue; for (s in which) if (o.remove(s) != null) any = true }
        return any
    }

    /** A height in metres, with feet and inches too when [imperial] ("4.20 m · 13′ 9″"). */
    fun heightText(cm: Int, imperial: Boolean): String {
        val m = String.format(Locale.US, "%.2f m", cm / 100.0)
        if (!imperial) return m
        val inches = Math.round(cm / 2.54).toInt()
        return "$m · ${inches / 12}′ ${inches % 12}″"
    }
}
