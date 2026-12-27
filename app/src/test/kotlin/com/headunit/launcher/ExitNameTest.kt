package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class ExitNameTest {
    private fun exit(street: String, sign: String, ref: String = "", man: String = "MOTORWAY_EXIT_RIGHT", no: String = "") = Geo.exitNamed(Step(0.0, man, street, "", 0, no, sign, ref = ref))

    @Test fun theSignNotTheRoadFurtherOn() {
        // (desko1973, #760: the roundabout half a kilometre after the slip road)
        assertEquals("Jasło", exit("Rondo Jana Głuszaka Dagaramy", "Jasło").street)
        assertEquals("", exit("Rondo Jana Głuszaka Dagaramy", "").street)
        assertEquals("", exit("Rondo", "", ref = "28").ref)
    }

    @Test fun roadsWithNumbersOrOnTheSignKeepTheirNames() {
        assertEquals("A64 Tadcaster Road", exit("A64 Tadcaster Road", "A64 York, Leeds").street)
        assertEquals("Ringway", exit("Ringway", "York", ref = "A1237").street)
        assertEquals("Station Road", exit("Station Road", "Station Road, Town centre").street)
    }

    @Test fun otherTurnsAreLeftAlone() {
        assertEquals("Rondo", exit("Rondo", "Jasło", man = "KEEP_RIGHT").street)
        assertEquals("Rondo", exit("Rondo", "Jasło", man = "ROUNDABOUT_RIGHT").street)
    }

    @Test fun anExitSaysSo() {
        assertEquals("Exit", Geo.stepTag(Step(0.0, "MOTORWAY_EXIT_LEFT", "", "")))
        assertEquals("Exit 24", Geo.stepTag(Step(0.0, "MOTORWAY_EXIT_LEFT", "", "", 0, "24")))
        assertEquals("", Geo.stepTag(Step(0.0, "TURN_LEFT", "", "")))
    }
}
