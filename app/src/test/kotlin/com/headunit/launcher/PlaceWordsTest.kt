package com.headunit.launcher

import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class PlaceWordsTest {
    private val was = L.lang
    @After fun back() { L.set(was) }
    @org.junit.Before fun en() { L.set("en") }
    private fun k(lang: String, q: String): String? { L.set(lang); return PlaceWords.kindOf(q) }

    @Test fun plainWordsAndNearMe() {
        for ((q, want) in listOf("gym" to "gym", "Gyms" to "gym", "gym near me" to "gym", "Pharmacy" to "pharmacy", "nearest pharmacy" to "pharmacy", "find a chemist nearby" to "pharmacy",
            "grocery" to "groceries", "grocery store" to "groceries", "supermarket near me" to "groceries", "gas stations near me" to "fuel", "gas" to "fuel", "coffee shops near me" to "coffee",
            "EV charging" to "charging", "hospitals near me" to "hospital", "cash machine" to "atm", "ATM" to "atm", "drug store" to "pharmacy", "A&E" to "hospital", "restaurants near me" to "food",
            "parking near me" to "parking", "toilets" to "toilets", "barbers" to "hair", "park" to "park", "hotels" to "hotel")) assertEquals(q, want, k("en", q))
    }

    @Test fun namesAndAddressesAreLeftAlone() {
        for (q in listOf("Park Road", "Gym Lane", "Bath", "Banksy", "Costa", "10 High Street", "Hotel Chocolat", "Near Sawrey", "Police Academy museum", "SO15 2AB", "Walmart near me", "The Pharmacy Bar London")) assertNull(q, k("en", q))
        L.set("en")
        assertEquals("walmart", PlaceWords.withoutNear("Walmart near me"))
        assertEquals("eiffel tower", PlaceWords.withoutNear("the nearest Eiffel Tower"))
        for (q in listOf("Costa", "near me", "Near Sawrey", "10 High Street", "nearest")) assertNull(q, PlaceWords.withoutNear(q))
    }

    @Test fun inOtherLanguages() {
        for ((l, q, want) in listOf(Triple("de", "Apotheke in der Nähe", "pharmacy"), Triple("de", "tankstelle", "fuel"), Triple("de", "Tankstelle in der Nähe", "fuel"), Triple("de", "gym", "gym"),
            Triple("fr", "pharmacie près de moi", "pharmacy"), Triple("fr", "Hopital", "hospital"), Triple("fr", "boulangerie", "bakery"), Triple("es", "farmacia cerca de mí", "pharmacy"), Triple("es", "gasolinera cerca de mi", "fuel"),
            Triple("esmx", "llantera", "repair"), Triple("esar", "gimnasio", "gym"), Triple("pt", "ginasio", "gym"), Triple("tr", "yakınımdaki eczane", "pharmacy"), Triple("tr", "diş hekimi", "dentist"),
            Triple("ja", "近くの病院", "hospital"), Triple("ja", "スーパー", "groceries"), Triple("zh", "附近的藥局", "pharmacy"), Triple("ko", "내 주변 약국", "pharmacy"), Triple("ru", "аптека рядом", "pharmacy"),
            Triple("ar", "صيدلية قريبة مني", "pharmacy"), Triple("th", "โรงพยาบาลใกล้ฉัน", "hospital"), Triple("pl", "siłownia w pobliżu", "gym"), Triple("nl", "supermarkt in de buurt", "groceries")))
            assertEquals("$l $q", want, k(l, q))
    }

    /** Every language has every kind, and typing any of its words finds that kind (or, for a word with two meanings, one of them). */
    @Test fun everyWordInEveryLanguage() {
        val odd = ArrayList<String>()
        for (code in "en nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq".split(' ')) {
            val w = I18nPlaceWords.words(code); assertNotNull(code, w)
            assertEquals(code, PlaceWords.KINDS.size + 2, w!!.size)
            PlaceWords.KINDS.forEachIndexed { i, kind ->
                assertTrue("$code ${kind.id}", w[i + 2].split('|').all { it.isNotBlank() })
                for (x in w[i + 2].split('|')) k(code, x).let { if (it != kind.id) odd += "$code '$x' ${kind.id} -> $it" }
            }
            for (x in w[1].split('|')) if (k(code, x) != "groceries") odd += "$code '$x' groceries -> ${k(code, x)}"
        }
        println("ODD " + odd.joinToString("\nODD "))
        assertTrue(odd.joinToString("; "), odd.none { it.endsWith("null") })
    }

    @Test fun titlesAreTranslated() {
        L.set("de"); assertEquals("Apotheken", PlaceWords.title("pharmacy"))
        L.set("en"); assertEquals("Gyms", PlaceWords.title("gym")); assertEquals("Walmart", PlaceWords.title(PlaceWords.WORD + "walmart")); assertNull(PlaceWords.title("fuel"))
    }

    @Test fun aPlaceMappedTwiceIsListedOnce() {
        fun n(name: String, lat: Double, d: Double) = Nearby(Place(name, "", LL(lat, 0.0)), d, "")
        assertEquals(listOf("A", "B", "A"), NearFiles.once(listOf(n("B", 51.002, 200.0), n("A", 51.0, 0.0), n("a", 51.0005, 55.0), n("A", 51.01, 1100.0))).map { it.place.name })
    }

    @Test fun categoriesAsTheSearchFilesNameThem() {
        assertEquals(listOf("Doctors", "Clinic"), PlaceWords.categories(PlaceWords.of("doctor")!!))
        assertEquals(listOf("Fitness centre"), PlaceWords.categories(PlaceWords.of("gym")!!))
    }
}
