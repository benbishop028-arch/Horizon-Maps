package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class LocatorVisibilityTest {
    private val dolphin = "asset://models/plus/dolphin.glb"
    private val van = "asset://models/plus/hippie_van.glb"

    @Test fun cachedDolphinAfterFailedImportHidesFallbackOnlyOnceDrawable() {
        val v = LocatorVisibility()
        v.select(dolphin); assertTrue(v.report(v.ticket(dolphin), true))
        v.select("/invalid.glb"); assertFalse(v.ready("/invalid.glb"))
        assertFalse(v.report(v.ticket("/invalid.glb"), false))
        v.select(dolphin); assertFalse(v.ready(dolphin))
        assertTrue(v.report(v.ticket(dolphin), true)); assertTrue(v.ready(dolphin))
        v.select(dolphin); assertTrue(v.ready(dolphin))
        assertFalse(v.report(v.ticket(dolphin), true))
    }

    @Test fun lateOldFrameAndQueuedNotificationCannotHideCurrentFallback() {
        val v = LocatorVisibility()
        v.select(dolphin); val old = v.ticket(dolphin)
        v.select(van); assertNull(v.ticket(dolphin))
        assertFalse(v.report(old, true)); assertFalse(v.ready(van))
        val selected = v.ticket(van); assertTrue(v.report(selected, true))
        assertFalse(v.report(old, false)); assertTrue(v.ready(van))
        v.select(dolphin)
        assertFalse(v.report(old, true)); assertFalse(v.ready(dolphin))
        assertFalse(v.ready(van)) // queued UI work rereads the selection rather than trusting its old result
        v.select(null); assertFalse(v.report(selected, true)); assertFalse(v.ready(null))
    }

    @Test fun contextLossOrMissingGpuMeshRestoresFallbackUntilRedraw() {
        val v = LocatorVisibility()
        v.select(van); val t = v.ticket(van)
        assertTrue(v.report(t, true)); assertTrue(v.contextLost())
        assertFalse(v.ready(van)); assertFalse(v.contextLost())
        assertTrue(v.report(t, true)); assertTrue(v.report(t, false))
        assertFalse(v.ready(van))
    }
}
