package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A whole trip in the search bar (#897). */
class TripWordsTest {
    @After fun back() { L.set("en") }
    private fun trip(q: String, lang: String = "en"): String? {
        L.set(lang)
        return TripWords.parse(q, lang) { TripWords.slot(it, lang) != null }.firstOrNull()?.let { (TripWords.slot(it.start, lang) ?: it.start) + " > " + (TripWords.slot(it.end, lang) ?: it.end) }
    }

    @Test fun english() {
        assertEquals("home > supermarket", trip("home to supermarket"))
        assertEquals("home > supermarket", trip("Home to supermarket"))
        assertEquals("work > home", trip("from work to home"))
        assertEquals("home > work", trip("directions from home to work"))
        assertEquals("London > Brighton", trip("London to Brighton"))
        assertEquals("12 High Street, Romsey > SO17 1BJ", trip("from 12 High Street, Romsey to SO17 1BJ"))
        assertEquals("London > Paris", trip("London → Paris"))
        assertEquals("here > Leeds", trip("my location to Leeds"))
    }

    @Test fun ordinarySearchesStayAsTheyAre() {
        for (q in listOf("supermarket", "go to London", "take me to Leeds", "navigate to work", "Stockton", "to London", "London to", "home", "places to eat", "Home Depot", "Tottenham Court Road", "directions to Leeds"))
            assertEquals(q, null, trip(q))
    }

    @Test fun otherLanguages() {
        for ((l, q) in listOf("de" to "von zuhause zum Supermarkt", "fr" to "de la maison à Lyon", "es" to "de casa a Madrid", "it" to "da casa a Roma", "pt" to "de casa para Lisboa",
            "nl" to "van huis naar Utrecht", "pl" to "z domu do Krakowa", "cs" to "z domova do Brna", "ru" to "из дома в Москву", "sv" to "hem till Lund", "ro" to "de acasă la Cluj", "el" to "από το σπίτι στην Πάτρα",
            "gl" to "da casa a Vigo", "lt" to "iš namų į Kauną", "fil" to "mula sa bahay papunta sa Makati", "id" to "dari rumah ke Bandung", "vi" to "từ nhà đến Huế", "ar" to "من المنزل إلى جدة",
            "zhs" to "从家到机场", "ja" to "家から東京駅まで", "ko" to "집에서 부산역까지", "th" to "จากบ้านไปเชียงใหม่", "tr" to "home to Ankara")) {
            val t = trip(q, l)
            assertTrue("$l: $t", t != null && t.startsWith("home > ") && t.length > 8)
        }
        // (a street that only looks like it: "a" and "de" are in lots of names)
        assertEquals(null, trip("Avenida a la playa", "es"))
        assertEquals(null, trip("Via Roma a Milano", "it"))
    }
}
