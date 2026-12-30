package com.headunit.launcher

/**
 * A report tapped on the map, for its card. [own]: one of yours (Remove, Keep). [ids]: other drivers', the one it stands for first and then any
 * grouped with it (Still there, Gone; empty once you have answered). [hide]: the official traffic service's (Hide from my map).
 */
class ReportInfo(val kind: String, val icon: Int, val name: String, val from: String, val pos: LL, val road: String = "",
    val own: NavEngine.Report? = null, val ids: List<String> = emptyList(), val hide: String = "")

/**
 * What you no longer want to see on this device: official reports you hid, and other drivers' reports you said are gone. Kept a day, as
 * most are over by then and it must not grow. The phone and Android Auto use the same list.
 */
internal object HiddenReports {
    private const val DAY = 24 * 3600_000L
    private const val MOST = 100
    @Volatile private var ids: Map<String, Long>? = null
    /** Goes up with each one hidden. */
    @Volatile var version = 0
        private set

    fun parse(text: String, now: Long): Map<String, Long> = text.split('\n').mapNotNull { l ->
        val t = l.substringBefore(' ').toLongOrNull() ?: return@mapNotNull null
        val id = l.substringAfter(' ', ""); if (id.isEmpty() || now - t !in -DAY..DAY) null else id to t
    }.toMap()
    fun text(m: Map<String, Long>): String = m.entries.sortedBy { it.value }.takeLast(MOST).joinToString("\n") { "${it.value} ${it.key}" }

    @Synchronized private fun all(prefs: Prefs): Map<String, Long> = ids ?: parse(prefs.s(PreferenceKeys.HIDDEN_REPORTS, ""), System.currentTimeMillis()).also { ids = it }
    fun has(prefs: Prefs, id: String): Boolean = (ids ?: all(prefs)).containsKey(id)
    @Synchronized fun add(prefs: Prefs, more: List<String>) {
        val now = System.currentTimeMillis()
        val m = parse(text(all(prefs) + more.associateWith { now }), now)
        ids = m; version++
        prefs.put(PreferenceKeys.HIDDEN_REPORTS, text(m))
    }
}
