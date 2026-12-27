package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class AltCardPlaceTest {
    private fun line(vararg p: Pair<Int, Int>): List<AltCard.Px> = p.toList().zipWithNext().flatMap { (a, b) ->
        val n = (Math.hypot((b.first - a.first).toDouble(), (b.second - a.second).toDouble()) / 12).toInt().coerceAtLeast(1)
        (0 until n).map { AltCard.Px(a.first + (b.first - a.first) * it / n.toFloat(), a.second + (b.second - a.second) * it / n.toFloat()) }
    }
    // a phone: 411 x 890, the buttons down the right from 42% of the way down
    private val phone = AltCard.Area(411f, 890f, 1f) { x, y, half, tall -> y - tall > 160 && y < 748 && (y < 374 || x + half < 339) }
    private val route = line(205 to 690, 247 to 430, 0 to 400)

    private fun box(p: AltCard.Px) = floatArrayOf(p.x - 54, p.y - 52, p.x + 54, p.y)
    private fun over(a: FloatArray, b: FloatArray) = a[0] < b[2] && a[2] > b[0] && a[1] < b[3] && a[3] > b[1]

    @Test fun itStandsAlongItsLineNotAtTheJunction() {
        val alt = line(247 to 430, 411 to 437)
        val i = AltCard.places(listOf(alt), route, listOf(54f), 52f, phone).single()
        assertTrue(i > 0); assertTrue(alt[i].x - 247 >= 35); assertTrue(alt[i].x + 54 < 411)
    }

    @Test fun twoRoutesThatShareTheRoadGetOneCardNotAStack() {
        val a = line(247 to 430, 411 to 437); val b = line(247 to 430, 400 to 436, 700 to 300)
        assertEquals(-1, AltCard.places(listOf(a, b), route, listOf(54f, 54f), 52f, phone)[1])
    }

    @Test fun theSecondCardGoesWhereItsLineLeavesTheFirst() {
        val a = line(247 to 430, 411 to 437); val b = line(247 to 430, 290 to 432, 250 to 250, 120 to 220)
        val l = AltCard.places(listOf(a, b), route, listOf(54f, 54f), 52f, phone)
        assertTrue(l[0] > 0 && l[1] > 0); assertFalse(over(box(a[l[0]]), box(b[l[1]]))); assertTrue(b[l[1]].y < 414)
    }

    @Test fun offTheRouteAndTheButtonsWhenThereIsRoom() {
        val up = line(150 to 500, 330 to 200)
        val r = line(150 to 800, 150 to 100)
        val p = up[AltCard.places(listOf(up), r, listOf(54f), 52f, phone).single()]
        assertTrue(p.x - 54 > 150); assertTrue(p.y < 374 || p.x + 54 < 339)
    }

    @Test fun itStaysPutWhileItsPlaceIsAsGood() {
        val alt = line(100 to 600, 100 to 200); val r = line(100 to 800, 100 to 600, 400 to 600)
        val i = AltCard.places(listOf(alt), r, listOf(54f), 52f, phone).single()
        assertEquals(i + 4, AltCard.places(listOf(alt), r, listOf(54f), 52f, phone, listOf(i + 4)).single())
    }

    @Test fun noneWhenTheJunctionIsOffTheScreen() {
        assertEquals(-1, AltCard.places(listOf(line(247 to 1000, 247 to 500)), route, listOf(54f), 52f, phone).single())
    }

    @Test fun neverOverTheTurnCardOrYourArrow() {
        val alt = line(100 to 600, 100 to 200); val r = line(100 to 800, 100 to 600, 400 to 600)
        val free = AltCard.places(listOf(alt), r, listOf(54f), 52f, phone).single()
        val b = box(alt[free])
        val area = AltCard.Area(411f, 890f, 1f, listOf(b)) { _, _, _, _ -> true }
        val i = AltCard.places(listOf(alt), r, listOf(54f), 52f, area).single()
        assertTrue(i > 0); assertFalse(over(b, box(alt[i])))
        // (no place left at all: no card, rather than one on top of them)
        assertEquals(-1, AltCard.places(listOf(alt), r, listOf(54f), 52f, AltCard.Area(411f, 890f, 1f, listOf(floatArrayOf(0f, 0f, 411f, 890f))) { _, _, _, _ -> true }).single())
    }
}
