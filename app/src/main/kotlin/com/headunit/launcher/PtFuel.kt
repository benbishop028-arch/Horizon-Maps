package com.headunit.launcher

/**
 * Portugal's official fuel prices: DGEG's (Direção-Geral de Energia e Geologia) price service, the one behind
 * precoscombustiveis.dgeg.gov.pt. Free, no key; one request per fuel gives every station it has (mainland Portugal, about
 * 3,000, around 1 MB). The fetching is in [EuFuel]; the plain rules for reading DGEG's answers are here, so they can be tested.
 */
internal object PtFuel {
    const val API = "https://precoscombustiveis.dgeg.gov.pt/api/PrecoComb/PesquisarPostos"

    /**
     * DGEG's fuel ids for the app's fuel, most wanted first: Unleaded is Gasolina simples 95; Super is Gasolina 98, else 95 where
     * a station has no 98 (as for Spain); Diesel is Gasóleo simples; LPG is GPL Auto. Empty when DGEG has no such fuel.
     */
    fun ids(fuel: String): List<Int> = when (fuel) {
        "E10" -> listOf(3201)
        "E5" -> listOf(3400, 3201)
        "B7" -> listOf(2101)
        "LPG" -> listOf(1120)
        else -> emptyList()
    }

    private val price = Regex("""(\d+)[,.](\d+)""")

    /** "1,609 €" (or "1,609 €/litro") in cents a litre: 160.9. NaN when it can't be read or isn't a believable price. */
    fun cents(text: String?): Double {
        val m = price.find(text ?: return Double.NaN) ?: return Double.NaN
        val euros = "${m.groupValues[1]}.${m.groupValues[2]}".toDoubleOrNull() ?: return Double.NaN
        return if (euros in 0.3..4.0) euros * 100.0 else Double.NaN
    }

    /** Within mainland Portugal (all DGEG covers): a station with no position, or a wrong one, is left out. */
    fun inPortugal(lat: Double, lon: Double): Boolean = lat in 36.8..42.3 && lon in -9.6..-6.1

    /** [text] fit for one field of a line in the saved file: tabs and line breaks (\n or \r) become spaces. */
    fun clean(text: String): String = text.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    /** What the station is called on the list: its brand, or its own name when DGEG has it as unbranded ("Genérico"). */
    fun name(brand: String?, stationName: String?): String {
        val b = brand?.trim().orEmpty()
        val n = stationName?.trim().orEmpty()
        val shown = if (b.isNotEmpty() && !b.equals("Genérico", true) && !b.equals("Generico", true)) b else n.ifEmpty { b }
        return clean(shown.ifEmpty { "Posto de combustível" })
    }
}
