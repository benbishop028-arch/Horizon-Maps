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
        val lorry: Boolean get() = set[PreferenceKeys.VEHICLE] == "lorry"
        fun num(key: String, def: Int): Int = set[key]?.toIntOrNull() ?: def
    }
    /** What belongs to a vehicle. */
    val KEYS = listOf(PreferenceKeys.VEHICLE, PreferenceKeys.LORRY_HEIGHT, PreferenceKeys.LORRY_WIDTH, PreferenceKeys.LORRY_LENGTH, PreferenceKeys.LORRY_WEIGHT,
        PreferenceKeys.LORRY_AXLE, PreferenceKeys.LORRY_HAZMAT, PreferenceKeys.LORRY_ADR, PreferenceKeys.TOP_SPEED, PreferenceKeys.TOP_SPEED_UNIT)
    const val MOST = 12

    fun read(text: String): List<Saved> = try {
        val a = JSONArray(text)
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val s = o.optJSONObject("set") ?: JSONObject()
            Saved(o.optString("id").ifBlank { return@mapNotNull null }, o.optString("name"), KEYS.filter { s.has(it) }.associateWith { s.optString(it) })
        }
    } catch (e: Exception) { emptyList() }

    fun write(l: List<Saved>): String = JSONArray().also { a -> for (v in l) a.put(JSONObject().put("id", v.id).put("name", v.name).put("set", JSONObject(v.set))) }.toString()

    /** The vehicles, the one in use as it's set now; empty with only the one you've always had. */
    fun all(prefs: Prefs): List<Saved> {
        val t = prefs.s(PreferenceKeys.VEHICLES, "")
        if (t.isBlank()) return emptyList()
        val now = inUse(prefs)
        return read(t).map { if (it.id == now) Saved(it.id, it.name, live(prefs)) else it }
    }
    fun inUse(prefs: Prefs): String = prefs.s(PreferenceKeys.VEHICLE_IN_USE, "")
    private fun live(prefs: Prefs): Map<String, String> = KEYS.mapNotNull { k -> prefs.s(k, "").takeIf { it.isNotBlank() }?.let { k to it } }.toMap()

    private fun bringOut(prefs: Prefs, v: Saved) {
        for (k in KEYS) { val x = v.set[k]; if (x == null) prefs.remove(k) else prefs.put(k, x) }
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
    fun add(prefs: Prefs, name: String, lorry: Boolean, first: String) {
        var l = all(prefs)
        if (l.size >= MOST) return
        if (l.isEmpty()) { l = listOf(Saved("1", first, live(prefs))); prefs.put(PreferenceKeys.VEHICLE_IN_USE, "1") }
        val v = Saved(((l.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0) + 1).toString(), name, live(prefs) + (PreferenceKeys.VEHICLE to if (lorry) "lorry" else "car"))
        prefs.put(PreferenceKeys.VEHICLES, write(l + v))
        bringOut(prefs, v)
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
