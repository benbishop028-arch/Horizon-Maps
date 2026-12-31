package com.headunit.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal

/**
 * The people in your contacts who have an address, for typing a name in the search. GitHub edition only and off until switched on; the
 * Play edition picks one contact at a time instead (Add a place). The names never leave the device: only an address is looked up.
 */
internal object ContactPlaces {
    /** At the front of a place's [Place.web] when it's a contact; after it, the address as the search found it, for the street it's on. */
    const val MARK = "contact:"
    private const val KEEP_MS = 5 * 60_000L

    class Entry(val name: String, val address: String, val kind: String)

    val offered: Boolean get() = BuildConfig.STORE != "play"
    fun allowed(ctx: Context) = try { ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED } catch (e: Exception) { false }
    fun on(ctx: Context, prefs: Prefs) = offered && prefs.b(PreferenceKeys.FIND_CONTACTS, false) && allowed(ctx)

    fun isContact(p: Place) = p.web.startsWith(MARK)

    @Volatile private var list: List<Entry>? = null
    @Volatile private var at = 0L

    fun forget() { list = null }

    /** Everyone with an address (read again every five minutes). Not on the main thread. */
    fun all(ctx: Context): List<Entry> {
        val now = android.os.SystemClock.elapsedRealtime()
        list?.let { if (now - at < KEEP_MS) return it }
        val out = ArrayList<Entry>(); val seen = HashSet<String>()
        try {
            ctx.contentResolver.query(StructuredPostal.CONTENT_URI, arrayOf(StructuredPostal.DISPLAY_NAME, StructuredPostal.FORMATTED_ADDRESS, StructuredPostal.TYPE, StructuredPostal.LABEL), null, null, null)?.use { c ->
                while (c.moveToNext() && out.size < 5000) {
                    val name = c.getString(0)?.trim().orEmpty(); val address = oneLine(c.getString(1))
                    if (name.isEmpty() || address.length < 4) continue
                    val kind = when (c.getInt(2)) { StructuredPostal.TYPE_WORK -> "Work"; StructuredPostal.TYPE_CUSTOM -> c.getString(3)?.trim().orEmpty(); else -> "" }
                    // (the same person from two accounts)
                    if (seen.add(AddressSpots.words("$name|$address").joinToString(" "))) out += Entry(name, address, kind)
                }
            }
        } catch (e: Exception) { }
        list = out; at = now
        return out
    }

    /** An address on one line: "12 Elm Road\nSampletown" -> "12 Elm Road, Sampletown". */
    fun oneLine(s: String?): String = s.orEmpty().split('\n', '\r').map { it.trim().trim(',').trim() }.filter { it.isNotEmpty() }.joinToString(", ")

    /** The people [q] is the name of, or the start of it ("andy", "smith an"), whose name starts with it first. */
    fun match(all: List<Entry>, q: String, most: Int = 4): List<Entry> {
        val w = AddressSpots.words(q)
        if (w.sumOf { it.length } < 2) return emptyList()
        return all.mapNotNull { e ->
            val n = ArrayList(AddressSpots.words(e.name))
            val first = n.firstOrNull()?.startsWith(w[0]) == true
            for (x in w) { val i = n.indexOfFirst { it.startsWith(x) }; if (i < 0) return@mapNotNull null; n.removeAt(i) }
            e to (if (first) 0 else 1)
        }.sortedWith(compareBy({ it.second }, { it.first.name.lowercase() })).take(most).map { it.first }
    }

    /** The search result for [e], whose address was found at [spot]. */
    fun place(e: Entry, spot: Place): Place =
        Place(e.name, listOf(L.t("Contact"), if (e.kind == "Work") L.t("Work") else e.kind, e.address).filter { it.isNotBlank() }.joinToString(" · "), spot.pos, MARK + spot.name, spot.onStreet, spot.pinPos)
}
