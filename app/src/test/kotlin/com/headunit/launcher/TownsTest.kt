package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

class TownsTest {
    // (the same file towns_test.py makes: .github/scripts/towns/sample.txt)
    private val raw = GZIPInputStream(ByteArrayInputStream(java.util.Base64.getDecoder().decode("H4sIAAAAAAAC/+3EsQ1AQAAAwH+JvNJKOpVKYgE1BQOwhT10WvldjGEG0V5yubYfuhiKUDbLOk8h5f0+x3w9KR5VYdu2bdu2bdu2/7zVAQAA4JMXgWPCMs8jAAA="))).use { it.readBytes() }

    @Test fun readsWhichTownEachSpotIsIn() {
        val s = Towns.parse(raw)
        assertEquals(listOf("Aston", "Aston", "Łódź", "Łódź", ""), listOf(s.at(0, 0), s.at(999, 999), s.at(1000, 999), s.at(2047, 0), s.at(500, 1000)))
        assertEquals("", s.at(2047, 2047))
    }

    @Test fun findsTheSquareAPlaceIsIn() { val t = Towns.place(LL(50.9045, -1.4043)); assertEquals(127, t[0].toInt()); assertEquals(85, t[1].toInt()) }

    @Test fun aDamagedFileIsRefused() { for (b in listOf(ByteArray(9), raw.copyOf(raw.size - 1))) try { Towns.parse(b); fail() } catch (e: Exception) { } }
}
