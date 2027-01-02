package com.headunit.launcher

import org.json.JSONArray

/**
 * Malaysia's fuel prices: the government sets one for every station, each week, with diesel apart for Sabah and Sarawak (data.gov.my, no key;
 * ZarulOfficial, #926). The petrol prices are the ones without the subsidy for citizens, which has to be claimed at the pump.
 */
internal object MyFuel {
    class Prices(val ron95: Double, val ron97: Double, val diesel: Double, val dieselEast: Double)

    const val URL = "https://api.data.gov.my/data-catalogue/?id=fuelprice&limit=6&sort=-date"
    const val KEEP_MS = 6 * 3600_000L

    /** The newest week of prices in [text]; null when there are none to believe. (The same list also has each week's changes.) */
    fun read(text: String): Prices? {
        val a = JSONArray(text)
        val o = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.optString("series_type") == "level" }.maxByOrNull { it.optString("date") } ?: return null
        fun p(k: String) = o.optDouble(k, 0.0).let { if (it in 0.5..20.0) it else 0.0 }
        return Prices(p("ron95"), p("ron97"), p("diesel"), p("diesel_eastmsia")).takeIf { it.ron95 > 0.0 || it.diesel > 0.0 }
    }

    /** Is [p] in Sabah or Sarawak (or Labuan)? They're across the South China Sea from the rest. */
    fun east(p: LL) = p.lon > 108.0

    /** What's sold at [p], by its name at the pump, in ringgit. */
    fun at(v: Prices, p: LL): List<Pair<String, String>> =
        listOf("RON95" to v.ron95, "RON97" to v.ron97, L.t("Diesel") to (if (east(p)) v.dieselEast else v.diesel)).filter { it.second > 0.0 }
            .map { it.first to String.format(java.util.Locale.UK, "RM%.2f", it.second) }
}
