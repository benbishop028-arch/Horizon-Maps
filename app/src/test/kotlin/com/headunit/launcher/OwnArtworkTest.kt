package com.headunit.launcher

import org.json.JSONObject
import android.opengl.GLES20 as G
import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test

/** JVM-only guard tests: all bad inputs must be rejected before attempting to decode a bitmap. */
class OwnArtworkTest {
    private fun read(json: String, uv: FloatArray = floatArrayOf(0f,0f,0f,1f,1f,0f)): OwnArtwork? {
        val r = OwnArtwork.Reader(JSONObject(json), ByteArray(32), 20)
        r.add(0,0,3,0,3,uv,floatArrayOf(1f,1f,1f)); return r.finish(3)
    }
    @Test fun noTextureOrBadIndex() { assertNull(read("{}")); assertNull(read("""{"textures":[{"source":80}]}""")) }
    @Test fun externalImageIsNeverFetched() { assertNull(read("""{"textures":[{"source":0}],"images":[{"uri":"example.png"}]}""")) }
    @Test fun overflowViewOrUnsupportedPicture() {
        for (off in listOf(-1L,999999999L,Long.MAX_VALUE)) assertNull(read("""{"textures":[{"source":0}],"images":[{"mimeType":"image/png","bufferView":0}],"bufferViews":[{"byteLength":8,"byteOffset":$off}]}"""))
        assertNull(read("""{"textures":[{"source":0}],"images":[{"mimeType":"image/gif","bufferView":0}]}"""))
    }
    @Test fun malformedUVsKeepExistingPath() {
        // A decoder that would succeed makes it impossible to pass only because an image is missing.
        var decoded = 0
        val picture = OwnArtwork.Pic(ByteBuffer.allocateDirect(4), 1, 1, G.GL_REPEAT, G.GL_REPEAT, G.GL_LINEAR, G.GL_LINEAR)
        val json = JSONObject("""{"textures":[{"source":0}],"images":[{"mimeType":"image/png","bufferView":0}],"bufferViews":[{"byteLength":8}]}""")
        fun readUv(uv: FloatArray): OwnArtwork? {
            val r = OwnArtwork.Reader(json, ByteArray(32), 20) { tex ->
                assertEquals(0, tex); decoded++; picture
            }
            r.add(0, 0, 3, 0, 3, uv, floatArrayOf(1f, 1f, 1f))
            return r.finish(3)
        }
        val valid = floatArrayOf(0f, 0f, 0f, 1f, 1f, 0f)
        val result = readUv(valid)!!
        assertArrayEquals(valid, result.uv, 0f)
        assertEquals(1, result.spans.size); assertSame(picture, result.pics.single()); assertEquals(1, decoded)
        decoded = 0
        assertNull(readUv(floatArrayOf(0f, 1f)))
        for (invalid in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertNull(readUv(valid.copyOf().apply { this[1] = invalid }))
        }
        assertEquals(0, decoded)
    }

    @Test fun previousGlErrorsAreDrainedButPersistentErrorsAreBounded() {
        var calls = 0
        assertTrue(clearPendingOwnArtErrors { calls++; G.GL_NO_ERROR }); assertEquals(1, calls)
        calls = 0
        assertTrue(clearPendingOwnArtErrors { if (++calls <= 2) G.GL_INVALID_ENUM else G.GL_NO_ERROR })
        assertEquals(3, calls)
        calls = 0
        assertTrue(clearPendingOwnArtErrors { if (++calls <= 8) G.GL_INVALID_OPERATION else G.GL_NO_ERROR })
        assertEquals(9, calls)
        calls = 0
        assertFalse(clearPendingOwnArtErrors { calls++; G.GL_INVALID_OPERATION }); assertEquals(9, calls)
    }

    @Test fun completedModelSurvivesGpuRecreationButNotDeselection() {
        val slot = OwnReadSlot<Any>(); val model = Any()
        val ticket = slot.begin("van")!!
        assertTrue(slot.complete(ticket, model) { assertEquals(1, it) }); assertEquals(1, slot.status)
        slot.invalidate(keepReady = true) // free/forget: keep the complete CPU data, not its GPU handles
        assertSame(model, slot.ready("van")); assertNull(slot.begin("van"))
        slot.invalidate(keepReady = false)
        assertNull(slot.ready("van")); assertFalse(slot.hasSelection); assertEquals(0, slot.status)
        assertNotNull(slot.begin("van"))
    }

    @Test fun staleReadsCannotFinishAfterRecreationOrSameFileReselection() {
        val slot = OwnReadSlot<Any>(); val stale = slot.begin("van")!!
        slot.invalidate(keepReady = true) // an incomplete CPU read does not survive recreation
        val restored = slot.begin("van")!!
        assertFalse(slot.complete(stale, Any()) { fail("stale completion") })
        assertEquals(0, slot.status); assertNull(slot.ready("van"))
        slot.invalidate(keepReady = false)
        val reselected = slot.begin("van")!!
        assertFalse(slot.complete(restored, Any()) { fail("stale completion after deselection") })
        val model = Any(); assertTrue(slot.complete(reselected, model) { assertEquals(1, it) })
        assertSame(model, slot.ready("van"))
        val another = slot.begin("sleigh")!!; assertNull(slot.ready("van"))
        assertFalse(slot.complete(reselected, model) { fail("old model completion") })
        assertTrue(slot.complete(another, null) { assertEquals(2, it) })
        assertEquals(2, slot.status); assertNull(slot.begin("sleigh"))
        slot.invalidate(keepReady = true); assertNotNull(slot.begin("sleigh"))
    }
}
