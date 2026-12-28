package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RouteWidthTest {
    /** A residential street's width on the map (its own fill, without its edge), as MapLibreEngine draws it. */
    private fun street(z: Double): Double {
        val st = listOf(14.0 to 4.232, 16.0 to 11.875, 18.0 to 23.75, 20.0 to 56.25)
        for (i in 1 until st.size) if (z <= st[i].first) {
            val (a, w) = st[i - 1]; val (b, v) = st[i]
            return w + (v - w) * (Math.pow(1.5, z - a) - 1) / (Math.pow(1.5, b - a) - 1)
        }
        return st.last().second
    }

    @Test fun neverWiderThanTheStreetCloseIn() {
        for (own in listOf(0.6, 1.0, 1.5, 2.0)) for (edge in listOf(1.25, 1.5)) {
            // (a line set thicker fills the street: from a little closer in)
            var z = if (own <= 1.0) 16.0 else 17.0
            while (z <= 21.0) { assertTrue("$z", RouteWidth.width(z, own, edge, own) * edge <= street(z) * 1.015); z += 0.1 }
        }
    }
    @Test fun neverShrinksAsYouZoomIn() {
        // (the map takes the widths at these zooms and blends between them)
        for (k in listOf(0.8, 1.0)) for (edge in listOf(1.25, 1.5)) {
            val w = RouteWidth.ZOOMS.map { RouteWidth.width(it.toDouble(), k, edge) }
            for (i in 1 until w.size) assertTrue("$k $edge $w", w[i] >= w[i - 1] - 0.01)
        }
    }
    @Test fun farOutIsAsBefore() {
        assertEquals(3.0, RouteWidth.width(9.0, 1.0, 1.5), 0.001)
        assertEquals(6.5, RouteWidth.width(13.0, 1.0, 1.5), 0.001)
    }
    @Test fun sameOnScreenAtAnotherScale() {
        val r = 0.8; val sh = Math.log(r) / Math.log(2.0)
        for (z in listOf(17.0, 18.0, 19.0)) assertEquals(RouteWidth.width(z, 5.0, 1.5), RouteWidth.width(z - sh, 5.0, 1.5, 1.0, r, sh) * r, 0.01)
    }
}
