package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveChargersTest {
    private fun net(name: String, known: String, vararg s: String) = """{"name":"$name","known":["$known"],"at":1000,"sites":[${s.joinToString(",")}]}"""
    private fun read(vararg n: String, wall: Long = 1_060_000L) = LiveChargers.parse("""{"format":1,"networks":[${n.joinToString(",")}]}""", wall)
    private val here = LL(51.5, -1.2)
    private fun north(m: Double) = LL(51.5 + m / 111320.0, -1.2)

    @Test fun `reads the file and how old each answer is`() {
        val n = read(net("A", "aaa", "[5150000,-120000,3,6]")).single()
        assertEquals(60_000L, n.age); assertEquals(51.5, n.lat[0], 1e-9); assertEquals(3, n.free[0]); assertEquals(6, n.total[0])
        assertTrue(runCatching { LiveChargers.parse("""{"format":2,"networks":[]}""", 0) }.isFailure)
    }
    @Test fun `a charger with no network in its name must be very close, one named after it can be further`() {
        val n = read(net("A", "aaa", "[5150000,-120000,3,6]"))
        assertEquals(mapOf(0 to (3 to 6)), LiveChargers.match(listOf(north(50.0) to "Charging station"), n))
        assertTrue(LiveChargers.match(listOf(north(80.0) to "Charging station"), n).isEmpty())
        assertEquals(mapOf(0 to (3 to 6)), LiveChargers.match(listOf(north(140.0) to "AAA Power"), n))
        assertTrue(LiveChargers.match(listOf(north(170.0) to "AAA Power"), n).isEmpty())
    }
    @Test fun `another network's charger is never given these figures`() {
        val n = read(net("A", "aaa", "[5150000,-120000,3,6]"), net("B", "bbb", "[5250000,-120000,1,1]"))
        for (t in listOf("GRIDSERVE", "InstaVolt", "Tesla Supercharger", "bp pulse", "BBB")) assertTrue(t, LiveChargers.match(listOf(here to t), n).isEmpty())
        // (a word that only looks like one)
        assertEquals(1, LiveChargers.match(listOf(here to "Merton car park"), n).size)
    }
    @Test fun `sites close together add up, and each counts for one charger only`() {
        val n = read(net("A", "aaa", "[5150000,-120000,1,2]", "[5150010,-120000,0,2]"))
        assertEquals(mapOf(0 to (1 to 4)), LiveChargers.match(listOf(here to "Station", north(55.0) to "Station"), n))
        assertEquals(mapOf(1 to (1 to 4)), LiveChargers.match(listOf(here to "Station", north(55.0) to "AAA"), n))
    }
    @Test fun `two networks at one charger are not mixed`() {
        val n = read(net("A", "aaa", "[5150000,-120000,1,2]"), net("B", "bbb", "[5150030,-120000,5,8]"))
        assertEquals(mapOf(0 to (1 to 2)), LiveChargers.match(listOf(here to "Station"), n))
        assertEquals(mapOf(0 to (5 to 8)), LiveChargers.match(listOf(here to "BBB"), n))
    }
    @Test fun `sites the map does not know are added, with what the network says about them`() {
        val n = read(net("A", "aaa", "[5150000,-120000,1,2,150,\"CCS\",\"Hub\",\"High Street, Town\"]", "[5151000,-120000,0,1,0,\"\",\"\",\"\"]"))
        val all = LiveChargers.missing(emptyList(), n) { true }
        assertEquals(listOf("Hub" to "150 kW · CCS · A", "A" to "A"), all.map { it.place.name to it.extra }); assertEquals("High Street, Town", all[0].place.sub)
        // on the map already, or not wanted
        assertEquals(listOf("A"), LiveChargers.missing(listOf(north(40.0) to "Station"), n) { true }.map { it.place.name })
        assertEquals(1, LiveChargers.missing(emptyList(), n) { it.lat < 51.505 }.size)
        // another network's charger there doesn't hide it, and an added one gets its own figures
        assertEquals(2, LiveChargers.missing(listOf(here to "GeniePoint"), n) { true }.size)
        assertEquals(mapOf(0 to (1 to 2)), LiveChargers.match(all.take(1).map { it.place.pos to "aaa " + it.place.name + " " + it.extra }, n))
    }
    @Test fun `the real networks are recognised by the names the app gives their sites`() {
        for ((name, known) in listOf("MFG EV Power" to "mfg", "Clenergy EV" to "clenergy")) {
            val n = read(net(name, known, "[5150000,-120000,1,2,150,\"CCS\",\"BP Shell Garage\",\"\"]"))
            val a = LiveChargers.missing(emptyList(), n) { true }.single()
            assertEquals(mapOf(0 to (1 to 2)), LiveChargers.match(listOf(a.place.pos to a.place.name + " " + a.extra), n))
        }
    }
    @Test fun `the words`() {
        assertEquals("3 of 6 free", LiveChargers.text(3 to 6)); assertEquals("3 of 6 free", LiveChargers.shown("3 of 6 free")); assertEquals("No live info", LiveChargers.shown(LiveChargers.text(null)))
        assertEquals(48, listOf("nl", "de", "fr", "es", "esar", "esmx", "it", "pt", "ptbr", "pl", "th", "ja", "id", "bg", "sl", "ro", "eu", "zh", "zhhk", "zhs", "el", "cs", "fi", "sk", "da", "hr", "bs", "sr", "ms", "hu", "tr", "ar", "he", "ur",
            "sv", "kn", "mr", "nb", "ru", "uk", "vi", "ml", "ta", "te", "ko", "ca", "mk", "sq").count { c -> I18nLiveChargers.rows(c).let { r -> r.size == 3 && r[0].second.contains("{0}") && r[0].second.contains("{1}") } })
    }
}
