package com.headunit.launcher

import android.content.Context
import android.content.res.AssetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.oscim.android.MapView
import org.oscim.backend.GL
import org.oscim.backend.GLAdapter.gl
import org.oscim.core.MapPosition
import org.oscim.core.MercatorProjection
import org.oscim.core.Tile
import org.oscim.layers.Layer
import org.oscim.layers.tile.buildings.BuildingLayer
import org.oscim.layers.tile.vector.labeling.LabelLayer
import org.oscim.map.Map
import org.oscim.renderer.BufferObject
import org.oscim.renderer.GLShader
import org.oscim.renderer.GLState
import org.oscim.renderer.GLViewport
import org.oscim.renderer.LayerRenderer
import org.oscim.theme.internal.VtmThemes
import org.oscim.tiling.source.OkHttpEngine
import org.oscim.tiling.source.mvt.OpenMapTilesMvtTileSource
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList

/**
 * VTM (OpenScienceMap's free, open-source OpenGL map library) drawing the OpenStreetMap map, for the test screen in Settings
 * (GitHub edition). A test of whether it can draw 3D buildings and real 3D landmark models (see [VtmLandmarkLayer]).
 */
object VtmEngine {
    const val COMPILED_IN = true

    /** For the problem report: what the last run said. */
    @Volatile var lastStatus = ""

    /** The address of the current OpenFreeMap tiles (they live under a dated folder, which the TileJSON names). */
    suspend fun tileBase(): String? = withContext(Dispatchers.IO) {
        try {
            val c = URL("https://${OsmStyle.HOST}/planet").openConnection() as HttpURLConnection
            c.connectTimeout = 10000; c.readTimeout = 15000
            val json = c.inputStream.bufferedReader().use { it.readText() }
            val t = JSONObject(json).getJSONArray("tiles").getString(0)
            t.substringBefore("/{z}")
        } catch (e: Throwable) { lastStatus = "tile address: ${e.javaClass.simpleName}"; null }
    }

    @Composable
    fun Map(modifier: Modifier, lat: Double, lon: Double, tileBase: String?, dark: Boolean, onStatus: (String) -> Unit) {
        val ctx = LocalContext.current
        val view = remember { MapView(ctx) }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        DisposableEffect(lifecycle, view) {
            var stage = 0
            fun upTo(s: Int) {
                while (stage < s) { if (stage == 2) view.onResume(); stage++ }
                while (stage > s) { stage--; when (stage) { 2 -> view.onPause(); 0 -> view.onDestroy() } }
            }
            val obs = LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_CREATE -> upTo(1)
                    Lifecycle.Event.ON_START -> upTo(2)
                    Lifecycle.Event.ON_RESUME -> upTo(3)
                    Lifecycle.Event.ON_PAUSE -> upTo(2)
                    Lifecycle.Event.ON_STOP -> upTo(1)
                    Lifecycle.Event.ON_DESTROY -> upTo(0)
                    else -> {}
                }
            }
            lifecycle.addObserver(obs)
            onDispose { lifecycle.removeObserver(obs); upTo(0) }
        }
        AndroidView(factory = { view }, modifier = modifier)
        // (set up once the tile address is known: the map layers, the buildings, the landmarks and the labels)
        LaunchedEffect(tileBase) {
            val base = tileBase ?: return@LaunchedEffect
            try {
                val map = view.map()
                val src = OpenMapTilesMvtTileSource.builder().url(base).httpFactory(OkHttpEngine.OkHttpFactory()).build()
                val tiles = map.setBaseMap(src)
                // 3D buildings from zoom 15 (VTM's own default is only 17)
                map.layers().add(BuildingLayer(map, tiles, 15, 17, false, false))
                val colour = try { android.graphics.Color.parseColor(OsmStyle.landmarkColour(dark)) } catch (e: Throwable) { 0xFFCFC9BE.toInt() }
                // (their own colours for now; true would tint them all in the colour of the map's 3D buildings)
                val lms = VtmLandmarkLayer(map, ctx.applicationContext.assets, colour, false) { n -> lastStatus = "landmarks: $n loaded"; onStatus(lastStatus) }
                map.layers().add(lms)
                map.layers().add(LabelLayer(map, tiles))
                map.setTheme(VtmThemes.OPENMAPTILES)
                val p = MapPosition()
                p.setPosition(lat, lon); p.setZoomLevel(16); p.setTilt(55f)
                map.setMapPosition(p)
                lastStatus = "map set up"
            } catch (e: Throwable) { lastStatus = "VTM failed: ${e.javaClass.simpleName} ${e.message?.take(80)}" }
            onStatus(lastStatus)
        }
    }
}

/**
 * Real 3D landmark models on the VTM map: each is a flat-shaded triangle mesh (made from Codriver's CC BY 4.0 models, see
 * assets/vtm/CREDITS.txt) placed at its real position and drawn with its own small OpenGL shader, in the single colour of the map's
 * 3D buildings. VTM's own model layer needs libGDX, which has no Android support in this version, so this draws them itself.
 */
class VtmLandmarkLayer(map: Map, assets: AssetManager, colour: Int, tint: Boolean, onLoaded: (Int) -> Unit) : Layer(map) {
    private class Model(val name: String, val lat: Double, val lon: Double, val count: Int, val q: Float, val top: Float, val data: ByteBuffer) {
        var vbo: BufferObject? = null
        val x = MercatorProjection.longitudeToX(lon)
        val y = MercatorProjection.latitudeToY(lat)
    }

    private val models = CopyOnWriteArrayList<Model>()

    init {
        mRenderer = Renderer(colour, tint)
        Thread {
            try {
                val idx = JSONArray(assets.open("vtm/index.json").bufferedReader().use { it.readText() })
                for (i in 0 until idx.length()) {
                    val o = idx.getJSONObject(i)
                    val raw = assets.open("vtm/${o.getString("id")}.lm").use { it.readBytes() }
                    val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
                    val n = bb.getInt(0); val q = bb.getFloat(4); val top = bb.getFloat(8)
                    val data = ByteBuffer.allocateDirect(n * 12).order(ByteOrder.nativeOrder())
                    data.put(raw, 12, n * 12); data.position(0)
                    models += Model(o.getString("name"), o.getDouble("lat"), o.getDouble("lon"), n, q, top, data)
                }
                onLoaded(models.size)
                mMap.updateMap(true)
            } catch (e: Throwable) { VtmEngine.lastStatus = "landmarks failed: ${e.javaClass.simpleName} ${e.message?.take(60)}" }
        }.start()
    }

    private inner class Renderer(val colour: Int, val tint: Boolean) : LayerRenderer() {
        private var prog = 0; private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var uMix = 0; private var uMvp = 0; private var uQ = 0; private var uColor = 0; private var uTop = 0
        private val vs = """
            precision highp float;
            uniform mat4 u_mvp; uniform float u_q;
            attribute vec4 a_pos; attribute vec4 a_nrm; attribute vec4 a_col;
            varying float v_l; varying float v_h; varying vec3 v_c;
            void main() {
              v_c = a_col.rgb;
              vec3 p = a_pos.xyz * u_q;
              gl_Position = u_mvp * vec4(p, 1.0);
              vec3 n = normalize(a_nrm.xyz);
              float d = max(dot(n, normalize(vec3(-0.35, -0.5, 0.8))), 0.0);
              v_l = 0.62 + 0.38 * d; v_h = p.z;
            }""".trimIndent()
        private val fs = """
            precision mediump float;
            uniform vec4 u_color; uniform float u_top; uniform float u_mix;
            varying float v_l; varying float v_h; varying vec3 v_c;
            void main() { gl_FragColor = vec4(mix(v_c, u_color.rgb, u_mix) * v_l * (0.9 + 0.1 * clamp(v_h / u_top, 0.0, 1.0)), 1.0); }""".trimIndent()

        private val shader = object : GLShader() {
            fun init(): Boolean {
                if (!create(vs, fs)) return false
                aPos = getAttrib("a_pos"); aNrm = getAttrib("a_nrm"); aCol = getAttrib("a_col"); uMix = getUniform("u_mix")
                uMvp = getUniform("u_mvp"); uQ = getUniform("u_q"); uColor = getUniform("u_color"); uTop = getUniform("u_top")
                prog = program
                return true
            }
        }

        override fun setup(): Boolean = try { shader.init() } catch (e: Throwable) { VtmEngine.lastStatus = "landmark shader: ${e.javaClass.simpleName}"; false }

        override fun update(v: GLViewport) { if (!isReady) setReady(true) }

        override fun render(v: GLViewport) {
            if (models.isEmpty() || v.pos.zoomLevel < 13) return
            try {
                gl.depthMask(true)
                GLState.test(true, false)
                gl.depthFunc(GL.LESS)
                gl.disable(GL.CULL_FACE)
                GLState.blend(false)
                shader.useProgram()
                GLState.enableVertexArrays(aPos, aNrm)
                gl.enableVertexAttribArray(aCol)
                val curScale = Tile.SIZE * v.pos.scale
                val r = ((colour shr 16) and 255) / 255f; val g = ((colour shr 8) and 255) / 255f; val b = (colour and 255) / 255f
                gl.uniform4f(uColor, r, g, b, 1f); gl.uniform1f(uMix, if (tint) 1f else 0f)
                for (m in models) {
                    val dx = ((m.x - v.pos.x) * curScale).toFloat(); val dy = ((m.y - v.pos.y) * curScale).toFloat()
                    // (skip the ones far outside the screen)
                    if (Math.abs(dx) > 20000f || Math.abs(dy) > 20000f) continue
                    var bo = m.vbo
                    if (bo == null) {
                        bo = BufferObject.get(GL.ARRAY_BUFFER, m.data.capacity())
                        bo.loadBufferData(m.data, m.data.capacity()); m.vbo = bo
                    }
                    bo.bind()
                    // metres to screen pixels at this zoom, the same for width, depth and height
                    val s = (1.0 / MercatorProjection.groundResolutionWithScale(m.lat, v.pos.scale)).toFloat()
                    v.mvp.setTransScale(dx, dy, s)
                    v.mvp.setValue(10, s)
                    v.mvp.multiplyLhs(v.viewproj)
                    v.mvp.setAsUniform(uMvp)
                    gl.uniform1f(uQ, m.q); gl.uniform1f(uTop, m.top)
                    gl.vertexAttribPointer(aPos, 3, GL.SHORT, false, 12, 0)
                    gl.vertexAttribPointer(aNrm, 3, GL.BYTE, true, 12, 6)
                    gl.vertexAttribPointer(aCol, 3, GL.UNSIGNED_BYTE, true, 12, 9)
                    gl.drawArrays(GL.TRIANGLES, 0, m.count)
                }
                gl.disableVertexAttribArray(aCol)
                gl.depthMask(false)
                GLState.test(false, false)
                GLState.bindBuffer(GL.ARRAY_BUFFER, GLState.UNBIND)
            } catch (e: Throwable) { VtmEngine.lastStatus = "landmark draw: ${e.javaClass.simpleName}" }
        }
    }
}
