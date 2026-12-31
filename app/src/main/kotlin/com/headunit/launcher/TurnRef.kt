package com.headunit.launcher

/** The road number shown by the turn arrow on the map (#819). */
internal object TurnRef {
    // (E6, Rv 22, A 7, 169, A1(M): a road with only a number for a name)
    private val whole = Regex("(?:\\p{L}{1,3}\\.? ?)?[0-9]{1,4}(?:\\p{L}|\\s?\\(M\\))?")
    // (a UK number in with the name: "Andover Road (A303)")
    private val uk = Regex("(?<![A-Za-z0-9])(?:M ?|[AB])[0-9]{1,4}(?:\\(M\\))?(?![A-Za-z0-9])")

    /** The number of the road turned into: [ref] when it's known, else one in its name; "" when it has none. */
    fun of(ref: String, street: String, britain: Boolean): String {
        val r = ref.split(';', ',', '/').first().trim()
        if (r.isNotEmpty()) return r.takeIf { it.length <= 8 }.orEmpty()
        val s = street.trim()
        if (whole.matches(s)) return s
        return if (britain) uk.find(s)?.value.orEmpty() else ""
    }

    /** Where the number goes, going by how far round the turn is (degrees, right is positive): 0 under the arrow's head, 1 to its right, -1 to its left. */
    fun side(turn: Double): Int { val a = Math.abs(turn); return if (a in 45.0..150.0) 0 else if (turn >= 0) 1 else -1 }
}
