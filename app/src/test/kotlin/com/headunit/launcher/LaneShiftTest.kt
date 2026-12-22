package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** The route line moved into the lane for a turn. */
class LaneShiftTest {
    private val k = 111_320.0 * Math.cos(Math.toRadians(50.92))
    private fun at(e: Double, n: Double) = LL(50.92 + n / 110_574.0, -1.45 + e / k)
    private fun east(p: LL) = (p.lon + 1.45) * k

    /** 3 m to the left over the last 100 m before a left turn at 600 m north, easing in and out. */
    private val shift = (0..20).map { i -> at(-3.0 * minOf(1.0, i / 8.0), 500.0 + i * 5.0) } + (1..5).map { at(-it * 5.0, 600.0 - 0.6 * (5 - it)) }
    private val north = listOf(at(0.0, 0.0), at(0.0, 300.0), at(0.0, 600.0), at(-300.0, 600.0))

    private fun movedOver(line: List<LL>) = line.any { Math.abs(east(it) + 3.0) < 0.2 && it.lat > at(0.0, 545.0).lat && it.lat < at(0.0, 595.0).lat }

    @Test fun straightUpToTheTurn() = assertTrue(movedOver(MapRouteGeometry.spliceShift(north, shift).first))

    @Test fun theDriveBeganTheOtherWay() {
        // off to the south first, round a roundabout, then back up the other carriageway to the turn
        val round = listOf(at(15.0, 200.0), at(15.0, -100.0), at(8.0, -110.0), at(0.0, -100.0)) + north
        assertTrue(movedOver(MapRouteGeometry.spliceShift(round, shift).first))
        // and the grey stretch already driven, with the car 20 m short of the turn
        val done = listOf(at(15.0, 200.0), at(15.0, -100.0), at(8.0, -110.0), at(0.0, -100.0), at(0.0, 0.0), at(0.0, 580.0))
        assertTrue(movedOver(MapRouteGeometry.doneOnShift(done, shift)))
    }

    @Test fun theLineStartingInsideTheLaneDoesNotGoBack() {
        val out = MapRouteGeometry.spliceShift(listOf(at(0.0, 560.0), at(0.0, 600.0), at(-300.0, 600.0)), shift).first
        assertTrue(movedOver(out))
        assertTrue(out.all { it.lat > at(0.0, 559.0).lat })
    }
}
