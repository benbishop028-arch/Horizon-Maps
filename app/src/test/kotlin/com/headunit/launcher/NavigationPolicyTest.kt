package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationPolicyTest {
    @Test fun demoDriveRestoresLatestRealGpsFix() {
        val before = Fix(LL(50.0, -1.0), 90.0, 0.0, 0.0, 5.0)
        val during = Fix(LL(50.001, -1.001), 95.0, 4.0, 0.0, 4.0)
        val state = DemoGpsFixState()

        state.begin(before)
        state.update(during)
        val restored = state.finish()
        assertEquals(during.pos.lat, restored?.pos?.lat ?: Double.NaN, 0.000001)
        assertEquals(during.pos.lon, restored?.pos?.lon ?: Double.NaN, 0.000001)
        assertEquals(95.0, restored?.heading ?: Double.NaN, 0.000001)
    }

    @Test fun demoDriveWithoutNewGpsRestoresPositionCapturedAtStart() {
        val before = Fix(LL(50.0, -1.0), 90.0, 0.0, 0.0, 5.0)
        val state = DemoGpsFixState()
        state.begin(before)

        val restored = state.finish()
        assertEquals(before.pos.lat, restored?.pos?.lat ?: Double.NaN, 0.000001)
        assertEquals(before.pos.lon, restored?.pos?.lon ?: Double.NaN, 0.000001)
    }

    @Test fun speedZoomIsCloserWhenSlowAndWiderAtSpeed() {
        assertEquals(18.4, NavigationPolicy.speedZoom(0.0), 0.0001)
        assertEquals(15.7, NavigationPolicy.speedZoom(40.0), 0.0001)
        assertTrue(NavigationPolicy.speedZoom(8.0) > NavigationPolicy.speedZoom(30.0))
        assertTrue(NavigationPolicy.speedZoom(0.0) > NavigationPolicy.speedZoom(10.0))
        assertTrue(NavigationPolicy.speedZoom(10.0) > NavigationPolicy.speedZoom(25.0))
        assertTrue(NavigationPolicy.speedZoom(25.0) > NavigationPolicy.speedZoom(40.0))
    }

    @Test fun speedZoomClampsAndHandlesInvalidSpeed() {
        assertEquals(18.4, NavigationPolicy.speedZoom(-4.0), 0.0001)
        assertEquals(15.7, NavigationPolicy.speedZoom(100.0), 0.0001)
        assertEquals(15.7, NavigationPolicy.speedZoom(Double.NaN), 0.0001)
    }

    @Test fun routeZoomAdjustsForRoadType() {
        val town = NavigationPolicy.routeSpeedZoom(15.0, "street")
        val motorway = NavigationPolicy.routeSpeedZoom(15.0, "motorway")
        assertTrue(town > motorway)
        assertEquals(18.7, NavigationPolicy.routeSpeedZoom(0.0, null), 0.0001)
        assertEquals(15.6, NavigationPolicy.routeSpeedZoom(36.0, null), 0.0001)
    }

    @Test fun initialRouteSnapWindowStaysUntilMovingAndCloseToOpeningSection() {
        assertFalse(NavigationPolicy.shouldReleaseInitialRouteSnap(0.0, 5.0))
        assertFalse(NavigationPolicy.shouldReleaseInitialRouteSnap(2.5, 5.0))
        assertFalse(NavigationPolicy.shouldReleaseInitialRouteSnap(3.0, 60.1))
        assertTrue(NavigationPolicy.shouldReleaseInitialRouteSnap(2.6, 60.0))
        assertFalse(NavigationPolicy.shouldReleaseInitialRouteSnap(Double.NaN, 10.0))
        assertFalse(NavigationPolicy.shouldReleaseInitialRouteSnap(5.0, Double.NaN))
    }

    @Test fun poorGpsAccuracyCannotTriggerReroute() {
        assertTrue(NavigationPolicy.gpsReliableForReroute(0.0)) // unknown accuracy from older providers
        assertTrue(NavigationPolicy.gpsReliableForReroute(45.0))
        assertFalse(NavigationPolicy.gpsReliableForReroute(45.1))
        assertFalse(NavigationPolicy.gpsReliableForReroute(100.0))
    }

    @Test fun poorOrMissingNetworkAccuracyIsRejectedWhileFollowingRoute() {
        assertFalse(NavigationPolicy.shouldRejectNetworkPositionOnRoute(30.0))
        assertFalse(NavigationPolicy.shouldRejectNetworkPositionOnRoute(5.0))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(30.01))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(null))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(0.0))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(-1.0))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(Double.NaN))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(Double.POSITIVE_INFINITY))
        // after a minute without GPS, rough positions up to 150 m are taken again
        assertFalse(NavigationPolicy.shouldRejectNetworkPositionOnRoute(120.0, 61_000L))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(120.0, 30_000L))
        assertTrue(NavigationPolicy.shouldRejectNetworkPositionOnRoute(400.0, 61_000L))
    }

    @Test fun offRouteLimitWidensWithGpsAccuracyAndHandlesUnknownAccuracy() {
        assertEquals(30.0, NavigationPolicy.offRouteLimit(0.0), 0.0001)
        assertEquals(30.0, NavigationPolicy.offRouteLimit(Double.NaN), 0.0001)
        assertEquals(30.0, NavigationPolicy.offRouteLimit(8.0), 0.0001)
        assertEquals(87.0, NavigationPolicy.offRouteLimit(50.0), 0.0001)
    }

    @Test fun largeOffRouteDeparturesCountAsTwoStrikes() {
        assertEquals(2, NavigationPolicy.offRouteStrikeCount(true, 10.0, 30.0))
        assertEquals(2, NavigationPolicy.offRouteStrikeCount(false, 61.0, 30.0))
        assertEquals(2, NavigationPolicy.offRouteStrikeCount(false, 90.0, 30.0))
        assertEquals(3, NavigationPolicy.offRouteStrikeCount(false, 91.0, 30.0))
        assertEquals(1, NavigationPolicy.offRouteStrikeCount(false, 60.0, 30.0))
        assertEquals(1, NavigationPolicy.offRouteStrikeCount(false, 31.0, 30.0))
    }

    @Test fun headingAwayRerouteRequiresDistanceSpeedAndClearHeadingDifference() {
        assertTrue(NavigationPolicy.shouldCountHeadingAwayStrike(15.1, 4.1, 70.1))
        assertTrue(NavigationPolicy.shouldCountHeadingAwayStrike(20.0, 8.0, -90.0))
        assertFalse(NavigationPolicy.shouldCountHeadingAwayStrike(15.0, 8.0, 90.0))
        assertFalse(NavigationPolicy.shouldCountHeadingAwayStrike(20.0, 4.0, 90.0))
        assertFalse(NavigationPolicy.shouldCountHeadingAwayStrike(20.0, 8.0, 70.0))
        assertFalse(NavigationPolicy.shouldCountHeadingAwayStrike(20.0, 8.0, Double.NaN))
    }

    @Test fun progressJumpRequiresAdvanceBeyondSpeedAndTimeAllowance() {
        assertFalse(NavigationPolicy.isProgressJump(500.0, 100.0, 0.0, 1.0)) // exactly the 400 m boundary
        assertTrue(NavigationPolicy.isProgressJump(500.1, 100.0, 0.0, 1.0))
        assertFalse(NavigationPolicy.isProgressJump(600.0, 100.0, 20.0, 10.0))
        assertTrue(NavigationPolicy.isProgressJump(671.0, 100.0, 20.0, 10.0))
    }

    @Test fun progressJumpPolicyRejectsNonFiniteInputsSafely() {
        assertFalse(NavigationPolicy.isProgressJump(Double.NaN, 100.0, 10.0, 1.0))
        assertFalse(NavigationPolicy.isProgressJump(500.0, Double.POSITIVE_INFINITY, 10.0, 1.0))
        assertFalse(NavigationPolicy.isProgressJump(500.0, 100.0, Double.NaN, 1.0))
        assertFalse(NavigationPolicy.isProgressJump(500.0, 100.0, 10.0, Double.NaN))
    }

    // (two tests of Geo.guidanceLabel were here: that function is no longer in the app, so they could not compile. Fix by Smile9799)

    @Test fun zoomChangesAreDamped() {
        assertEquals(15.1, NavigationPolicy.smoothZoom(15.0, 16.0), 0.0001)
        assertEquals(14.9, NavigationPolicy.smoothZoom(15.0, 14.0), 0.0001)
        assertEquals(16.0, NavigationPolicy.smoothZoom(0.0, 16.0), 0.0001)
    }
    @Test fun gpsReroutePolicyHandlesBoundaryAndNonFiniteValues() {
        assertTrue(NavigationPolicy.gpsReliableForReroute(45.0))
        assertFalse(NavigationPolicy.gpsReliableForReroute(45.01))
        assertTrue(NavigationPolicy.gpsReliableForReroute(Double.NaN))
        assertTrue(NavigationPolicy.gpsReliableForReroute(Double.POSITIVE_INFINITY))
    }

    @Test fun remainingSegmentTimeUsesActualRoadDurationsAndCurrentProgress() {
        val cumulative = doubleArrayOf(0.0, 100.0, 300.0, 400.0)
        val seconds = doubleArrayOf(60.0, 300.0, 30.0)
        assertEquals(390.0, NavigationPolicy.remainingSegmentTime(cumulative, seconds, 0.0)!!, 0.001)
        assertEquals(255.0, NavigationPolicy.remainingSegmentTime(cumulative, seconds, 150.0)!!, 0.001)
        assertEquals(15.0, NavigationPolicy.remainingSegmentTime(cumulative, seconds, 350.0)!!, 0.001)
        assertEquals(0.0, NavigationPolicy.remainingSegmentTime(cumulative, seconds, 450.0)!!, 0.001)
    }

    @Test fun remainingSegmentTimeRejectsMismatchedOrInvalidAnnotations() {
        assertTrue(NavigationPolicy.remainingSegmentTime(doubleArrayOf(0.0, 100.0), doubleArrayOf(), 0.0) == null)
        assertTrue(NavigationPolicy.remainingSegmentTime(doubleArrayOf(0.0, 100.0), doubleArrayOf(-1.0), 0.0) == null)
        assertTrue(NavigationPolicy.remainingSegmentTime(doubleArrayOf(0.0, Double.NaN), doubleArrayOf(10.0), 0.0) == null)
    }

    @Test fun roundaboutSweepFollowsLocalTrafficSide() {
        // First exit: left-hand traffic takes the clockwise arc; right-hand traffic takes the anticlockwise arc.
        assertEquals(90f, NavigationPolicy.roundaboutSweep(270.0, true), 0.001f)
        assertEquals(-90f, NavigationPolicy.roundaboutSweep(90.0, false), 0.001f)
        // Straight ahead is a half-turn in either direction; invalid bearings draw no misleading arc.
        assertEquals(180f, NavigationPolicy.roundaboutSweep(0.0, true), 0.001f)
        assertEquals(-180f, NavigationPolicy.roundaboutSweep(0.0, false), 0.001f)
        assertEquals(0f, NavigationPolicy.roundaboutSweep(Double.NaN, true), 0.001f)
    }

    @Test fun mapFrameLimitHonoursConfiguredRateAndClampsInvalidValues() {
        assertEquals(20, NavigationPolicy.mapFrameLimit(20))
        assertEquals(30, NavigationPolicy.mapFrameLimit(30))
        assertEquals(45, NavigationPolicy.mapFrameLimit(45))
        assertEquals(60, NavigationPolicy.mapFrameLimit(60))
        assertEquals(15, NavigationPolicy.mapFrameLimit(0))
        assertEquals(60, NavigationPolicy.mapFrameLimit(120))
    }

    @Test fun smoothZoomDoesNotOvershootTarget() {
        assertEquals(15.1, NavigationPolicy.smoothZoom(15.0, 100.0), 0.0001)
        assertEquals(14.9, NavigationPolicy.smoothZoom(15.0, -100.0), 0.0001)
        assertEquals(15.0, NavigationPolicy.smoothZoom(15.0, 100.0, -1.0), 0.0001)
    }


    @Test fun carViewportZoomOffsetHandlesInvalidAndTypicalDisplays() {
        assertEquals(0.0, NavigationPolicy.carViewportZoomOffset(0, 1200, 240), 0.0)
        val compact = NavigationPolicy.carViewportZoomOffset(800, 480, 160)
        val wide = NavigationPolicy.carViewportZoomOffset(2000, 1200, 240)
        assertTrue(compact in -0.90..-0.15)
        assertTrue(wide in -0.90..-0.15)
        assertTrue(compact < wide)
    }

    @Test fun phoneDoesNotDeclareArrivalWhileCarScreenIsConnected() {
        assertFalse(NavigationPolicy.mayDeclareArrival(isCar = false, carConnected = true, simulating = false, navStartMs = 1_000L, liveFixAtMs = 2_000L))
        assertTrue(NavigationPolicy.mayDeclareArrival(isCar = true, carConnected = true, simulating = false, navStartMs = 1_000L, liveFixAtMs = 2_000L))
        assertTrue(NavigationPolicy.mayDeclareArrival(isCar = false, carConnected = false, simulating = false, navStartMs = 1_000L, liveFixAtMs = 2_000L))
    }

    @Test fun arrivalNeedsARealFixSinceTheRouteStarted() {
        // the last fix came before the route was started (a stale position): not arrived yet
        assertFalse(NavigationPolicy.mayDeclareArrival(isCar = true, carConnected = true, simulating = false, navStartMs = 5_000L, liveFixAtMs = 4_000L))
        assertFalse(NavigationPolicy.mayDeclareArrival(isCar = false, carConnected = false, simulating = false, navStartMs = 5_000L, liveFixAtMs = 0L))
        // a demo drive arrives on its simulated position
        assertTrue(NavigationPolicy.mayDeclareArrival(isCar = false, carConnected = true, simulating = true, navStartMs = 5_000L, liveFixAtMs = 0L))
    }

    @Test fun derivedSpeedFromTwoFixes() {
        assertEquals(20.0, NavigationPolicy.derivedSpeedMps(20.0, 1.0)!!, 0.0001)
        assertEquals(10.0, NavigationPolicy.derivedSpeedMps(20.0, 2.0)!!, 0.0001)
        // GPS wander while parked counts as still
        assertEquals(0.0, NavigationPolicy.derivedSpeedMps(2.0, 1.0)!!, 0.0001)
        // too close together, too far apart, or an impossible jump: unknown
        assertEquals(null, NavigationPolicy.derivedSpeedMps(5.0, 0.1))
        assertEquals(null, NavigationPolicy.derivedSpeedMps(50.0, 10.0))
        assertEquals(null, NavigationPolicy.derivedSpeedMps(500.0, 1.0))
        assertEquals(null, NavigationPolicy.derivedSpeedMps(Double.NaN, 1.0))
    }

    @Test fun fixSpeedUsesFixTimesAndFallsBackToArrival() {
        val f = FixSpeed()
        assertEquals(null, f.speedTo(51.0, -1.0, 1_000_000_000L, 1_000L))
        f.note(51.0, -1.0, 1_000_000_000L, 1_000L)
        // 20 m north, fixes 1 s apart though they arrived 2 s apart: the fix times win
        val north = 51.0 + 20.0 / 111_195.0
        assertEquals(20.0, f.speedTo(north, -1.0, 2_000_000_000L, 3_000L)!!, 0.05)
        // no fix times: the arrival times are used
        assertEquals(10.0, f.speedTo(north, -1.0, 0L, 3_000L)!!, 0.05)
        // fix times that make no sense (gap under 0.3 s): the arrival times again
        assertEquals(10.0, f.speedTo(north, -1.0, 1_100_000_000L, 3_000L)!!, 0.05)
    }

    @Test
    fun roughPositionsInACarParkLeaveTheArrowAlone() {
        fun rough(acc: Double, gps: Boolean = false, speed: Double = 3.0, lost: Long = 20_000, dist: Double = 120.0) = NavigationPolicy.tooRough(acc, gps, speed, lost, dist)
        // driven in slowly: Wi-Fi good to 25 m is used, a phone mast's guess isn't, however long you're parked
        assertFalse(rough(25.0)); assertTrue(rough(140.0)); assertTrue(rough(800.0)); assertTrue(rough(800.0, lost = 3_600_000)); assertTrue(rough(0.0))
        // clearly somewhere else after a minute (a head unit whose GPS never came back): taken, so the arrow isn't left behind
        assertFalse(rough(140.0, lost = 90_000, dist = 900.0)); assertTrue(rough(140.0, lost = 20_000, dist = 900.0))
        // lost at speed: as before, up to 150 m
        assertFalse(rough(140.0, speed = 25.0))
        // the GPS's own: only the very rough ones, and one with no accuracy is trusted
        assertFalse(rough(80.0, gps = true)); assertTrue(rough(180.0, gps = true)); assertFalse(rough(0.0, gps = true))
        assertTrue(NavigationPolicy.clearsNoGps(0.0, true)); assertTrue(NavigationPolicy.clearsNoGps(20.0, false)); assertFalse(NavigationPolicy.clearsNoGps(60.0, false)); assertFalse(NavigationPolicy.clearsNoGps(0.0, false))
        for (code in "nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq".split(" ")) assertEquals(code, 1, I18nNoGps.rows(code).size)
    }

    @Test fun aRoadTheOnlineRoutesDontKnowUsesTheDownloadedMap() {
        // a real drive on a bypass: 95 to 113 km/h, the new routes beginning 309 m and 93 m from the car
        for (gap in listOf(309.0, 93.0)) {
            assertTrue(NavigationPolicy.startsElsewhere(gap, 26.0))
            assertTrue(NavigationPolicy.knowsTheRoad(gap, 6.0))
        }
        // the downloaded map doesn't have the road either, or has no route: the online one is kept
        assertFalse(NavigationPolicy.knowsTheRoad(93.0, 80.0))
        assertFalse(NavigationPolicy.knowsTheRoad(93.0, null))
    }

    @Test fun anOrdinaryRerouteStaysOnline() {
        // the other side of a dual carriageway, or pulling out of a car park
        assertFalse(NavigationPolicy.startsElsewhere(18.0, 26.0))
        assertFalse(NavigationPolicy.startsElsewhere(90.0, 3.0))
        assertFalse(NavigationPolicy.startsElsewhere(null, 26.0))
    }

    @Test fun theDistanceBehindTheCarKeepsJunctionsReadable() {
        assertEquals(16.0, NavigationPolicy.routeDistance(16.0, 0, 50.0), 0.0)
        // further out between turns, back to usual by 200 m from one
        assertEquals(15.1, NavigationPolicy.routeDistance(16.0, -1, null), 1e-9)
        assertEquals(17.0, NavigationPolicy.routeDistance(17.0, -1, 200.0), 1e-9)
        // closer, but not past the junction close-ups
        assertEquals(17.1, NavigationPolicy.routeDistance(16.0, 2, null), 1e-9)
        assertEquals(18.7, NavigationPolicy.routeDistance(18.2, 2, 50.0), 1e-9)
        assertTrue(NavigationPolicy.routeDistance(16.0, 1, null) < NavigationPolicy.routeDistance(16.0, 2, null))
    }
}
