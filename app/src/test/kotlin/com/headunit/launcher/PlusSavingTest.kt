package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class PlusSavingTest {
    private fun o(plan: String, price: Double, cur: String = "GBP") = Plus.Offer(plan, "", 0, "", Math.round(price * 1e6), cur)

    @Test fun theSavingComesFromTheRealPrices() {
        assertEquals(20, Plus.saving(listOf(o("monthly", 1.99), o("yearly", 18.99))))
        assertEquals(16, Plus.saving(listOf(o("monthly", 2.0), o("yearly", 20.0))))
        assertEquals(0, Plus.saving(listOf(o("monthly", 1.0), o("yearly", 12.0)))); assertEquals(0, Plus.saving(listOf(o("monthly", 1.0), o("yearly", 15.0))))
        assertEquals(0, Plus.saving(listOf(o("yearly", 18.99)))); assertEquals(0, Plus.saving(listOf(o("monthly", 1.99), o("yearly", 18.99, "EUR"))))
    }
    @Test fun itFitsTheWordsOfEveryLanguage() {
        val en = "a year · save 20%"
        assertEquals("a year · save 16%", Plus.yearWords(en, 16)); assertEquals("a year", Plus.yearWords(en, 0))
        for ((code, table) in L.auditSnapshot()) { val w = table[en] ?: continue
            assertEquals("$code: $w", 1, Regex("20").findAll(w).count()); assertEquals("$code: $w", 1, Regex(" · ").findAll(w).count())
            assertTrue("$code: $w", Plus.yearWords(w, 0).let { it.isNotBlank() && '%' !in it }) }
    }
}
