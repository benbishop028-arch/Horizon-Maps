package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * Your saved vehicles, each with its own kind, size, weight and top speed (Settings › Routes & vehicle, mronion212 #876). The settings
 * [Vehicle] reads are always the one in use: switching puts them away under its name and brings out the other's, so nothing else
 * in the app has to know. Nothing is saved until a second vehicle is added.
 */
internal object Garage {
    class Saved(val id: String, val name: String, val set: Map<String, String>) {
        val lorry: Boolean get() = kind == "lorry"
        val kind: String get() = set[PreferenceKeys.VEHICLE] ?: "car"
        val full: Boolean get() = FULL in set
        val bt: String get() = set[BT].orEmpty()
        val btName: String get() = set[BT_NAME].orEmpty()
        fun num(key: String, def: Int): Int = set[key]?.toIntOrNull() ?: def
    }
    /** What belongs to a vehicle. */
    val KEYS = listOf(PreferenceKeys.VEHICLE, PreferenceKeys.LORRY_HEIGHT, PreferenceKeys.LORRY_WIDTH, PreferenceKeys.LORRY_LENGTH, PreferenceKeys.LORRY_WEIGHT,
        PreferenceKeys.LORRY_AXLE, PreferenceKeys.LORRY_HAZMAT, PreferenceKeys.LORRY_ADR, PreferenceKeys.TOP_SPEED, PreferenceKeys.TOP_SPEED_UNIT)
    /**
     * And since 2027 what it runs on, what it uses, what the app has learnt of its battery, and its arrow or 3D model (SirColeslaw #909, desko1973 #901).
     * A vehicle saved before then has none of these: switching to it leaves them as they are, and they're its own from then on.
     */
    val MORE = listOf(PreferenceKeys.FUEL_TYPE, PreferenceKeys.FUELMPG, PreferenceKeys.EVMPK, PreferenceKeys.EV_BATTERY_KWH, PreferenceKeys.EV_CHARGE_PCT, PreferenceKeys.EV_MIN_ARRIVE,
        PreferenceKeys.EV_MIN_KW, PreferenceKeys.EV_SAMPLES, PreferenceKeys.EV_SHOW_FUEL, PreferenceKeys.POI_FUEL, PreferenceKeys.POI_EV,
        PreferenceKeys.LOCATOR, PreferenceKeys.MODEL_SHAPE, PreferenceKeys.CAR_MODEL, PreferenceKeys.CAR_COLOUR, PreferenceKeys.ARROW_COLOUR, PreferenceKeys.OWN_MODEL, PreferenceKeys.OWN_MODEL_SIZE, PreferenceKeys.MODEL_TURN, PreferenceKeys.VEHICLE_LOOK)
    /** In a saved vehicle: it has [MORE] too, so one that's missing was never set. */
    private const val FULL = "full"
    /** And the car's Bluetooth it's linked to ([CarBluetooth]): its address, and the name it's shown by. Not one of the settings. */
    private const val BT = "bt"
    private const val BT_NAME = "btname"
    const val MOST = 12

    fun read(text: String): List<Saved> = try {
        val a = JSONArray(text)
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val s = o.optJSONObject("set") ?: JSONObject()
            Saved(o.optString("id").ifBlank { return@mapNotNull null }, o.optString("name"), (KEYS + MORE + FULL + BT + BT_NAME).filter { s.has(it) }.associateWith { s.optString(it) })
        }
    } catch (e: Exception) { emptyList() }

    fun write(l: List<Saved>): String = JSONArray().also { a -> for (v in l) a.put(JSONObject().put("id", v.id).put("name", v.name).put("set", JSONObject(v.set))) }.toString()

    /** The vehicles, the one in use as it's set now; empty with only the one you've always had. */
    fun all(prefs: Prefs): List<Saved> {
        val t = prefs.s(PreferenceKeys.VEHICLES, "")
        if (t.isBlank()) return emptyList()
        val now = inUse(prefs)
        return read(t).map { if (it.id == now) Saved(it.id, it.name, live(prefs) + it.set.filterKeys { k -> k == BT || k == BT_NAME }) else it }
    }
    /** The 3D model files still wanted by one of them ([OwnModel.stamp]). */
    fun models(prefs: Prefs): Set<String> = read(prefs.s(PreferenceKeys.VEHICLES, "")).mapNotNull { it.set[PreferenceKeys.OWN_MODEL]?.substringBefore('|') }.toSet()
    fun inUse(prefs: Prefs): String = prefs.s(PreferenceKeys.VEHICLE_IN_USE, "")
    private fun live(prefs: Prefs): Map<String, String> = (KEYS + MORE).mapNotNull { k -> prefs.s(k, "").takeIf { it.isNotBlank() }?.let { k to it } }.toMap() + (FULL to "1")

    private fun bringOut(prefs: Prefs, v: Saved) {
        // (one saved before 2027 brings out only what it has of the rest: its fuel, chosen since)
        for (k in if (v.full) KEYS + MORE else KEYS + MORE.filter { it in v.set }) { val x = v.set[k]; if (x == null) prefs.remove(k) else prefs.put(k, x) }
        prefs.put(PreferenceKeys.VEHICLE_IN_USE, v.id)
        Vehicle.load(prefs)
    }

    /** Switches to the vehicle [id]. True when it changed. */
    fun use(prefs: Prefs, id: String): Boolean {
        val l = all(prefs); val v = l.firstOrNull { it.id == id } ?: return false
        if (id == inUse(prefs)) return false
        prefs.put(PreferenceKeys.VEHICLES, write(l))
        bringOut(prefs, v)
        return true
    }

    /** Adds one and switches to it; it starts with the sizes of the one in use. [first]: what the vehicle you already had is called. */
    fun add(prefs: Prefs, name: String, kind: String, first: String, fuel: String = "") {
        var l = all(prefs)
        if (l.size >= MOST) return
        if (l.isEmpty()) { l = listOf(Saved("1", first, live(prefs))); prefs.put(PreferenceKeys.VEHICLE_IN_USE, "1") }
        val v = Saved(((l.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0) + 1).toString(), name, live(prefs))
        prefs.put(PreferenceKeys.VEHICLES, write(l + v))
        bringOut(prefs, v)
        if (fuel.isNotBlank()) prefs.put(PreferenceKeys.FUEL_TYPE, fuel)
        Vehicle.choose(prefs, kind); Vehicle.load(prefs)
    }

    /** What vehicle [id] runs on, whether or not it's the one in use (desko1973 #953). */
    fun fuel(prefs: Prefs, id: String, fuel: String) {
        if (id == inUse(prefs)) prefs.put(PreferenceKeys.FUEL_TYPE, fuel)
        else prefs.put(PreferenceKeys.VEHICLES, write(fuelled(all(prefs), id, fuel)))
    }
    fun fuelled(l: List<Saved>, id: String, fuel: String): List<Saved> = l.map { if (it.id == id) Saved(it.id, it.name, it.set + (PreferenceKeys.FUEL_TYPE to fuel)) else it }

    /** Vehicle [id] linked to the Bluetooth device [address], and no other with it; blank takes the link away. */
    fun link(prefs: Prefs, id: String, address: String, name: String) = prefs.put(PreferenceKeys.VEHICLES, write(linked(all(prefs), id, address, name)))
    fun linked(l: List<Saved>, id: String, address: String, name: String): List<Saved> = l.map { v ->
        if (v.id == id) Saved(v.id, v.name, v.set - BT - BT_NAME + (if (address.isBlank()) emptyMap() else mapOf(BT to address, BT_NAME to name.take(60))))
        else if (address.isNotBlank() && v.bt.equals(address, true)) Saved(v.id, v.name, v.set - BT - BT_NAME) else v
    }

    fun rename(prefs: Prefs, id: String, name: String) = prefs.put(PreferenceKeys.VEHICLES, write(all(prefs).map { if (it.id == id) Saved(id, name, it.set) else it }))

    /** Takes one off the list (never the last); the first of the others is used if it was the one in use. */
    fun remove(prefs: Prefs, id: String) {
        val l = all(prefs); val rest = l.filter { it.id != id }
        if (rest.isEmpty() || rest.size == l.size) return
        val was = inUse(prefs) == id
        prefs.put(PreferenceKeys.VEHICLES, write(rest))
        if (was) bringOut(prefs, rest.first())
    }
}
