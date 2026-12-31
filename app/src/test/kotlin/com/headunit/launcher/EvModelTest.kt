package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvModelTest {
    private val k = 0.18
    private val start = EvModel.start(k)
    private val batt = 60.0

    /** A straight route of [len] metres in 100 m segments, driven at [kmh]. */
    private fun cum(len: Double) = DoubleArray((len / 100).toInt() + 1) { it * 100.0 }
    private fun plan(len: Double, kmh: Double, heights: DoubleArray? = null, temp: Double? = null, p: EvModel.Params = start) =
        EvModel.plan(cum(len), DoubleArray(0), len, len / (kmh / 3.6), heights, temp, p)

    @Test fun speedBandsShareBetweenTheTwoNearest() {
        val w = DoubleArray(3)
        EvModel.weights(70.0, w); assertEquals(0.5, w[0], 1e-9); assertEquals(0.5, w[1], 1e-9); assertEquals(0.0, w[2], 1e-9)
        EvModel.weights(20.0, w); assertEquals(1.0, w[0], 1e-9)
        EvModel.weights(160.0, w); assertEquals(1.0, w[2], 1e-9)
    }

    @Test fun flatMildNinetyIsTheEfficiencyFigure() {
        // 90 km/h, flat, mild: exactly the Efficiency figure (its base heating is in the figure, not added twice)
        val e = plan(90_000.0, 90.0)
        assertEquals(90.0 * k, e.last(), 0.05)
    }

    @Test fun motorwayCostsMoreThanTownAndColdCostsMore() {
        val town = plan(50_000.0, 50.0).last()
        val mw = plan(50_000.0, 130.0).last()
        assertTrue(mw > town * 1.5)
        assertTrue(plan(50_000.0, 90.0, temp = -5.0).last() > plan(50_000.0, 90.0, temp = 20.0).last())
    }

    @Test fun heatingGrowsWithTimeNotDistance() {
        // the same 20 km, but crawling at 10 km/h takes far longer in the cold
        assertTrue(plan(20_000.0, 10.0, temp = 0.0).last() - plan(20_000.0, 10.0, temp = 20.0).last() >
            plan(20_000.0, 90.0, temp = 0.0).last() - plan(20_000.0, 90.0, temp = 20.0).last())
    }

    @Test fun climbCostsMoreThanTheDescentGivesBack() {
        val n = EvModel.STEPS
        val up = DoubleArray(n + 1) { it * 10.0 }
        val down = DoubleArray(n + 1) { (n - it) * 10.0 }
        val flat = plan(50_000.0, 90.0).last()
        val climb = plan(50_000.0, 90.0, up).last()
        val descent = plan(50_000.0, 90.0, down).last()
        assertTrue(climb > flat)
        assertTrue(descent < flat)
        assertTrue(climb - flat > flat - descent)
    }

    @Test fun planNeverGoesDown() {
        val n = EvModel.STEPS
        val steep = DoubleArray(n + 1) { (n - it) * 500.0 }
        val e = plan(50_000.0, 90.0, steep)
        for (i in 1 until e.size) assertTrue(e[i] >= e[i - 1])
    }

    @Test fun lookupsAlongThePlan() {
        // 99 km: every stretch is 1 km, ten segments, so the energy is spread evenly
        val len = 99_000.0
        val e = plan(len, 90.0)
        assertEquals(e.last() / 2, EvModel.at(e, len, 49_500.0), 1e-6)
        assertEquals(e.last() / 2, EvModel.between(e, len, 24_750.0, 74_250.0), 1e-6)
        assertEquals(49_500.0, EvModel.reach(e, len, 0.0, e.last() / 2), 1.0)
        assertEquals(len, EvModel.reach(e, len, 0.0, e.last() * 2), 1e-9)
    }

    @Test fun nothingLearnedKeepsTheStartFigures() {
        val p = EvModel.params("", k, batt)
        assertEquals(start.c90, p.c90, 1e-12)
        assertEquals(start.coldKw, p.coldKw, 1e-12)
    }

    @Test fun fitFindsACarThatUsesMoreAndStaysNearTheStartWhereNothingWasDriven() {
        // a car 30 % thirstier at 90 km/h (pieces of 15 km at 90, mild weather, flat)
        var text = ""
        repeat(50) {
            val kwh = 15.0 * k * 1.3 + 0.3 * (15.0 / 90.0)
            text = EvModel.add(text, EvModel.Piece(0.0, 15.0, 0.0, 15.0 / 90.0, 0.0, 0.0, kwh / batt))
        }
        val p = EvModel.params(text, k, batt)
        assertEquals(k * 1.3, p.c90, 0.01)
        assertEquals(start.c50, p.c50, 0.01)
        assertEquals(start.c130, p.c130, 0.01)
        assertEquals(start.coldKw, p.coldKw, 0.01)
    }

    @Test fun fitLearnsTheColdFromColdPieces() {
        var text = ""
        // 5 °C: 13 °C below 18, so 13 × 0.3 kW of extra heating per hour, over 50 pieces of 15 km at 90 km/h
        // half the pieces warm, half cold, so the fit can tell "cold" apart from "thirsty at 90"
        repeat(50) { i ->
            val h = 15.0 / 90.0
            val cold = if (i % 2 == 0) 13.0 * h else 0.0
            text = EvModel.add(text, EvModel.Piece(0.0, 15.0, 0.0, h, cold, 0.0, (15.0 * k + 0.3 * h + cold * 0.3) / batt))
        }
        // pulled toward the start value on purpose, so 50 pieces get most of the way, not all of it
        val cold = EvModel.params(text, k, batt).coldKw
        assertTrue("cold learned: $cold", cold > 0.2 && cold <= 0.3)
    }

    @Test fun savedPiecesKeepTheLast50AndSurviveBadText() {
        var text = ""
        repeat(60) { text = EvModel.add(text, EvModel.Piece(1.0, 2.0, 3.0, 0.1, 0.0, 0.0, 1.0 + it)) }
        assertEquals(50, EvModel.parse(text).size)
        assertEquals(11.0, EvModel.parse(text).first().frac, 1e-3)
        assertEquals(0, EvModel.parse("rubbish;1,2;a,b,c,d,e,f,g").size)
    }

    @Test fun tomTomStringHasTheModelAndKeepsPairsValid() {
        val s = EvModel.tomTom(start, -5.0, 40.0, 60.0)
        assertTrue(s.contains("constantSpeedConsumptionInkWhPerHundredkm=50,12.0:90,17.7:130,25.9"))
        assertTrue(s.contains("auxiliaryPowerInkW=3.06"))
        assertTrue(s.contains("uphillEfficiency=0.85&downhillEfficiency=0.60"))
        assertTrue(s.contains("currentChargeInkWh=40.0&maxChargeInkWh=60.0"))
        assertTrue(0.85 * 0.6 <= 1.0)
    }

    @Test fun samplePointsSpanTheRoute() {
        val pts = listOf(LL(50.0, 8.0), LL(50.0, 8.1), LL(50.0, 8.2))
        val c = doubleArrayOf(0.0, 1000.0, 2000.0)
        val s = EvModel.samplePoints(pts, c, 2000.0)
        assertEquals(EvModel.STEPS + 1, s.size)
        assertEquals(8.0, s.first().lon, 1e-9)
        assertEquals(8.2, s.last().lon, 1e-9)
    }

    @Test fun aLongSegmentIsSharedOverTheStretchesItCrosses() {
        val len = 99_000.0
        val heights = DoubleArray(EvModel.STEPS + 1) { 300.0 - it * 297.0 / EvModel.STEPS }       // a steady descent of 297 m
        val sparse = EvModel.plan(doubleArrayOf(0.0, len), DoubleArray(0), len, 99_000.0 / 25.0, heights, null, start)
        val dense = EvModel.plan(DoubleArray(100) { it * 1000.0 }, DoubleArray(0), len, 99_000.0 / 25.0, heights, null, start)
        assertEquals(dense.last(), sparse.last(), 1e-6)
    }

    @Test fun reachNeverGoesBehindWhereYouAreOnAnEmptyStretch() {
        // energy stands still from 33 to 66 km (a long descent): with nothing left to use you can cover it, and not end up behind
        val e = DoubleArray(101) { if (it < 33) it.toDouble() else if (it < 66) 33.0 else 33.0 + (it - 66) }
        assertEquals(66_000.0, EvModel.reach(e, 100_000.0, 49_500.0, 0.0), 1.0)
    }

    @Test fun learnedCountsPiecesAndKilometres() {
        assertEquals(null, EvModel.learned(""))
        assertEquals(null, EvModel.learned("nonsense;1,2"))
        val l = EvModel.learned("20,10,0,0.5,0,0,0.05;bad;0,40,5,0.6,0,0,0.08")!!
        assertEquals(2, l.pieces)
        assertEquals(20.0, l.km50, 1e-9); assertEquals(50.0, l.km90, 1e-9); assertEquals(5.0, l.km130, 1e-9)
        assertEquals(75.0, l.km, 1e-9)
    }

    @Test fun settleKeepsRealClimbsAndDropsSmallWobbles() {
        // a 1 m wobble on the flat is dropped; a steady 30 m climb in 0.3 m steps stays (about 30 m, the last <3 m may be lost)
        val flat = EvModel.settle(doubleArrayOf(100.0, 100.8, 99.5, 100.4, 100.0))
        assertEquals(0.0, flat.max() - flat.min(), 1e-9)
        val climb = EvModel.settle(DoubleArray(101) { 100.0 + it * 0.3 })
        assertEquals(30.0, climb.last() - climb.first(), 3.0)
        assertEquals(climb.size, 101)
    }

    @Test fun tomTomIsNeverToldLessAt130ThanAt90() {
        val p = EvModel.Params(0.12, 0.20, 0.17, 0.05)
        assertTrue(EvModel.tomTom(p, null, 40.0, 60.0).contains("=50,12.0:90,20.0:130,20.0&"))
    }
}
