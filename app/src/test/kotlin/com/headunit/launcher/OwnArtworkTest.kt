package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.assertNull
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
    @Test fun malformedUVsKeepExistingPath() { assertNull(read("{}", floatArrayOf(0f,1f)));assertNull(read("{}",FloatArray(6){Float.NaN})) }
}
