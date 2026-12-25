package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonesTest {
    private val z = Zones.read("""[{"n":"Berlin","r":[[52.4,13.2,52.6,13.2,52.6,13.5,52.4,13.5,52.4,13.2]]},{"n":"","r":[[51.4,-0.2,51.6,-0.2,51.6,0.1,51.4,-0.2]]},{"n":"bad","r":[[1,2,3,4]]}]""")

    @Test fun `the world's list`() {
        assertEquals(2, z.size); assertEquals("Berlin", z[0].name); assertTrue(z[1].name.isNotBlank())
        assertTrue(Zones.inside(z[0], LL(52.5, 13.4))); assertFalse(Zones.inside(z[0], LL(52.5, 13.6)))
    }

    @Test fun `only the zones a trip could come near`() {
        assertEquals(listOf("Berlin"), Zones.near(z, listOf(LL(52.1, 11.6), LL(52.4, 14.5))).map { it.name })
        assertEquals(0, Zones.near(z, listOf(LL(48.1, 11.6), LL(48.4, 11.0))).size); assertEquals(0, Zones.near(z, emptyList()).size)
    }
}
