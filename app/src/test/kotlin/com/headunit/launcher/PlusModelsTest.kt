package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PlusModelsTest {
    @Test fun `four choices use the existing Plus entitlement with an ordinary car fallback`() {
        assertEquals(4, PlusModels.models.size)
        assertEquals(4, PlusModels.models.map { it.id }.toSet().size)
        assertTrue(PlusModels.offered(false).isEmpty())
        assertEquals(PlusModels.models, PlusModels.offered(true))
        if (BuildConfig.STORE != "play") assertTrue(PlusModels.offered().isEmpty())
        for (m in PlusModels.models) {
            assertEquals("car", PlusModels.effectiveShape(m.id, false))
            assertEquals(m.id, PlusModels.effectiveShape(m.id, true))
            assertEquals("models/plus/${m.file}.glb", PlusModels.assetPath(m.uri))
            assertTrue(PlusModels.singleFile(m.uri))
        }
        for (ordinary in listOf("arrow", "car", "own")) {
            assertEquals(ordinary, PlusModels.effectiveShape(ordinary, false))
            assertEquals(ordinary, PlusModels.effectiveShape(ordinary, true))
        }
        assertTrue(PlusModels.singleFile("/data/user/own.glb"))
        assertFalse(PlusModels.singleFile("car_body"))
        assertFalse(PlusModels.singleFile("https://example.invalid/model.glb"))
        assertNull(PlusModels.assetPath("asset://models/plus/unlisted.glb"))
        assertNull(PlusModels.assetPath("asset://models/plus/../car_body.glb"))
    }

    @Test fun `premium 100 percent baselines are display specific and each multiplier is applied once`() {
        val normal = arrowScaleOf(100)
        for (m in PlusModels.models) {
            val sleigh = m.id == "plus_santas_sleigh"
            val phone = if (sleigh) 1.65f else 1.25f
            val car = if (sleigh) 1.60f else 1.25f
            assertEquals(phone, PlusModels.scale(m.id, onCar = false, looks = true), 0f)
            assertEquals(car, PlusModels.scale(m.id, onCar = true, looks = true), 0f)
            assertEquals(1f, PlusModels.scale(m.id, onCar = false, looks = false), 0f)
            assertEquals(1f, PlusModels.scale(m.id, onCar = true, looks = false), 0f)
            val carNormal = carArrowScaleOf(100, 100, 1f)
            assertEquals(normal * phone, arrowScaleOf(100, phone), 0.00001f)
            assertEquals(carNormal * car, carArrowScaleOf(100, 100, 1f, car), 0.00001f)
            // Phone's model factor is not folded into the car factor. Both existing size controls and screen fitting still apply.
            assertEquals(carArrowScaleOf(140, 120, 0.8f) * car, carArrowScaleOf(140, 120, 0.8f, car), 0.00001f)
            assertEquals(arrowScaleOf(140) * phone, arrowScaleOf(140, phone), 0.00001f)
        }
        for (ordinary in listOf("arrow", "car", "own", "other")) {
            assertEquals(1f, PlusModels.scale(ordinary, onCar = false, looks = true), 0f)
            assertEquals(1f, PlusModels.scale(ordinary, onCar = true, looks = true), 0f)
        }
    }

    @Test fun `Play assets keep their reference sizes and approved node orientation`() {
        val src = File("src/play/assets").takeIf { it.isDirectory } ?: File("app/src/play/assets")
        for (m in PlusModels.models) {
            val path = PlusModels.assetPath(m.uri)!!
            val bytes = File(src, path).readBytes()
            assertFalse(File("src/main/assets", path).exists())
            assertFalse(File("app/src/main/assets", path).exists())
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(0x46546C67, bb.int); assertEquals(2, bb.int); assertEquals(bytes.size, bb.int)
            val n = bb.int; assertEquals(0x4E4F534A, bb.int)
            val json = ByteArray(n); bb.get(json)
            val j = JSONObject(String(json, Charsets.UTF_8)); val a = j.getJSONArray("accessors")
            val meshes = j.getJSONArray("meshes"); val nodes = j.getJSONArray("nodes")
            // The original geometry sets each stable size reference. Dolphin alone has an approved local heading rotation.
            assertEquals(1, nodes.length()); val node = nodes.getJSONObject(0)
            for (key in listOf("matrix", "scale", "translation")) assertFalse(node.has(key))
            if (m.id == "plus_dolphin") {
                val rotation = node.getJSONArray("rotation")
                val expected = doubleArrayOf(0.0, -0.034751336412319145, 0.0, 0.9993959898946753)
                assertEquals(expected.size, rotation.length())
                for (i in expected.indices) assertEquals(expected[i], rotation.getDouble(i), 1e-12)
                // Apply the same node transform as the renderer: the measured eye-to-snout axis now faces -Z.
                val heading = OwnModel.local(node)
                val dx = -0.07436363087661485
                val dz = -1.068
                assertEquals(0.0, heading[0] * dx + heading[8] * dz, 1e-10)
                assertTrue(heading[2] * dx + heading[10] * dz < 0.0)
            } else {
                assertFalse(node.has("rotation"))
            }
            val lo = DoubleArray(3) { Double.POSITIVE_INFINITY }; val hi = DoubleArray(3) { Double.NEGATIVE_INFINITY }
            for (k in 0 until meshes.length()) {
                val prim = meshes.getJSONObject(k).getJSONArray("primitives")
                for (i in 0 until prim.length()) {
                    val pos = a.getJSONObject(prim.getJSONObject(i).getJSONObject("attributes").getInt("POSITION"))
                    for (d in 0..2) {
                        lo[d] = minOf(lo[d], pos.getJSONArray("min").getDouble(d))
                        hi[d] = maxOf(hi[d], pos.getJSONArray("max").getDouble(d))
                    }
                }
            }
            assertEquals(m.name, m.side, (0..2).maxOf { hi[it] - lo[it] }, 1e-8)
        }
    }

    @Test fun `the approved English and Dutch labels are available`() {
        val nl = I18nPlusModels.rows("nl").toMap()
        assertEquals(listOf("Hippie Van", "Dolphin", "Saint Nicholas", "Santa’s Sleigh"), PlusModels.models.map { it.name })
        assertEquals(listOf("Hippiebus", "Dolfijn", "Sinterklaas", "Kerstslee"), PlusModels.models.map { nl[it.name] })
        assertEquals("4 exclusieve 3D-modellen", nl["4 exclusive 3D models"])
        for (code in listOf("nl", "de", "fr", "es", "esar", "esmx", "it", "pt", "ptbr", "pl", "sv", "da", "nb", "fi")) {
            val rows = I18nPlusModels.rows(code).toMap()
            assertEquals(5, rows.size)
            assertTrue(rows.values.all { it.isNotBlank() })
            assertNotEquals(rows["Saint Nicholas"], rows["Santa’s Sleigh"])
        }
        assertTrue(I18nPlusModels.rows("en").isEmpty()) // L.t uses the English keys directly

    }
}
