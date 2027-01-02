package com.headunit.launcher

import android.content.Context
import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLES30
import android.opengl.Matrix
import org.json.JSONArray
import org.maplibre.geojson.Feature
import org.maplibre.geojson.MultiPolygon
import org.maplibre.geojson.Polygon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The shadow look-up shared by the buildings', landmarks' and ground's shaders: how much of a point is in shadow (0 to 1), from the shadow
 * texture (depths of the buildings and landmarks as the sun or moon sees them). The four nearest texels, blended by how close each is, so
 * the edges are smooth rather than in steps; that four times over, 1.5 texels apart, so an edge is blended over about
 * four texels instead of one and doesn't show steps where a low sun stretches the shadow; fading out towards the edge of the texture's
 * area. [u_shtx]: one texel.
 */
private fun shadowGlsl(soft: Boolean = true) = """
uniform highp sampler2D u_shtex; uniform float u_shs; uniform float u_shtx; uniform float u_shb;
float shadowPcf(vec2 xy, float z) {
  vec2 t = xy / u_shtx - 0.5; vec2 f = fract(t); vec2 b = (floor(t) + 0.5) * u_shtx;
  float s00 = step(texture2D(u_shtex, b).r, z);
  float s10 = step(texture2D(u_shtex, b + vec2(u_shtx, 0.0)).r, z);
  float s01 = step(texture2D(u_shtex, b + vec2(0.0, u_shtx)).r, z);
  float s11 = step(texture2D(u_shtex, b + vec2(u_shtx, u_shtx)).r, z);
  return mix(mix(s00, s10, f.x), mix(s01, s11, f.x), f.y);
}
// [mpp], the metres a pixel covers: where a pixel covers more ground than the shadow picture's own detail, the extra softening can't be seen, so it isn't worked out
float shadowAt(vec4 sh, float mpp) {
  vec3 c = sh.xyz;
  float e = min(min(c.x, 1.0 - c.x), min(c.y, 1.0 - c.y));
  if (e <= 0.0 || c.z >= 1.0) return 0.0;
  float z = c.z - u_shb;
""" + (if (soft) """
  if (mpp > 0.45) return shadowPcf(c.xy, z) * smoothstep(0.0, 0.08, e);
  float h = 0.75 * u_shtx;
  float s = 0.25 * (shadowPcf(c.xy + vec2(-h, -h), z) + shadowPcf(c.xy + vec2(h, -h), z) + shadowPcf(c.xy + vec2(-h, h), z) + shadowPcf(c.xy + vec2(h, h), z));
""" else """
  float s = shadowPcf(c.xy, z);
""") + """
  return s * smoothstep(0.0, 0.08, e);
}
"""

/** The soft shading from the height picture: u_aox and u_aoy turn a metre east and south into the picture; u_aot: the eye's height and the far plane. */
private fun aoGlsl() = """
uniform highp sampler2D u_aotex; uniform float u_aos; uniform vec2 u_aox; uniform vec2 u_aoy; uniform vec2 u_aot;
float aoH(vec2 uv) {
  if (uv.x <= 0.0 || uv.y <= 0.0 || uv.x >= 1.0 || uv.y >= 1.0) return 0.0;
  return max(u_aot.x - texture2D(u_aotex, uv).r * u_aot.y, 0.0);
}
vec2 aoAt(vec2 uv, vec2 d, float r) { return uv + (u_aox * d.x + u_aoy * d.y) * r; }
// a wall at height z facing n: how much taller buildings in front, and to either side in front, close it in (0 to 0.35)
float aoWall(vec2 uv, vec2 n, float z) {
  vec2 t = vec2(-n.y, n.x); vec2 a = normalize(n + t); vec2 b = normalize(n - t);
  float o = clamp((aoH(aoAt(uv, n, 4.0)) - z) / 4.0, 0.0, 1.0) + clamp((aoH(aoAt(uv, n, 10.0)) - z) / 10.0, 0.0, 1.0)
          + clamp((aoH(aoAt(uv, a, 7.0)) - z) / 7.0, 0.0, 1.0) + clamp((aoH(aoAt(uv, b, 7.0)) - z) / 7.0, 0.0, 1.0);
  return 0.35 * min(1.0, o * 0.4);
}
// the ground: how closed in it is by buildings around (0 to 0.45)
float aoGround(vec2 uv) {
  float o = clamp(aoH(aoAt(uv, vec2(1.0, 0.0), 3.0)) / 6.0, 0.0, 1.0) + clamp(aoH(aoAt(uv, vec2(-1.0, 0.0), 3.0)) / 6.0, 0.0, 1.0)
          + clamp(aoH(aoAt(uv, vec2(0.0, 1.0), 3.0)) / 6.0, 0.0, 1.0) + clamp(aoH(aoAt(uv, vec2(0.0, -1.0), 3.0)) / 6.0, 0.0, 1.0)
          + clamp(aoH(aoAt(uv, vec2(0.7071, 0.7071), 7.0)) / 14.0, 0.0, 1.0) + clamp(aoH(aoAt(uv, vec2(-0.7071, 0.7071), 7.0)) / 14.0, 0.0, 1.0)
          + clamp(aoH(aoAt(uv, vec2(0.7071, -0.7071), 7.0)) / 14.0, 0.0, 1.0) + clamp(aoH(aoAt(uv, vec2(-0.7071, -0.7071), 7.0)) / 14.0, 0.0, 1.0);
  return 0.45 * min(1.0, o * 0.2);
}
"""

/**
 * Real 3D landmark models drawn inside the MapLibre map, as one of the map's own layers (a MapLibre "custom layer": MapLibre Native has no
 * model layer). MapLibre calls [nativeRender] on its drawing thread, in its own drawing order, through a tiny native bridge
 * (src/main/cpp/landmark_layer.cpp), so the landmarks move exactly with the map, are drawn under the map's labels, and share its frame.
 * The models are flat-shaded triangle meshes converted from Codriver's CC BY 4.0 models (assets/landmarks/CREDITS.txt) and from the
 * downloadable CC0 landmarks library ([LandmarkStore]), blended into the map's building colour. Simplified copies of the map's own buildings
 * around each landmark are drawn into the depth buffer only, so buildings in front hide it. They fade in with the map's buildings.
 */
class LandmarkLayer(ctx: Context, private val onLoaded: (Int) -> Unit) {
    private val context: Context = ctx.applicationContext
    /** The 3D lamp posts, traffic lights, speed cameras and beacons, and the full 3D car (copied from the Mapbox map while driving). */
    internal val street = StreetModels(context)
    /** How much the Mapbox map's zoom differs from this map's (its models' sizes are worked out from its zoom). */
    @Volatile var mapZoomShift = 0.0
    private val stLight = FloatArray(3); private val stSun = FloatArray(3); private val stShade = FloatArray(3); private val stFog = FloatArray(3)

    /** Set by the map: asks it to draw a new frame (after a model loaded). Called from any thread. */
    @Volatile var repaint: (() -> Unit)? = null
    private fun requestRender() { repaint?.invoke() }
    init {
        street.repaint = { requestRender() }
        street.onLamps = { gatherSoon() }
    }

    /** The map view's height in pixels (to tell whether MapLibre's sizes are in pixels or points). */
    @Volatile var viewHeightPx = 0
    @Volatile var viewWidthPx = 0
    @Volatile private var given = ""   // what MapLibre passes each frame (for the status box, refreshed now and then)
    /** How the landmarks are being placed (for the status line). */
    @Volatile var drawMode = "waiting for the map"
    /** Switches on the test screen (to see which part makes the map slow). */
    @Volatile var showTrees = true
    @Volatile var showLandmarks = true
    @Volatile var showBuildings = true
    /** False while the map first opens, until its ground has drawn: the 3D buildings, trees and models wait for it, so they don't appear first. */
    @Volatile var groundReady = true
    /** Windows on our own buildings: glass on the taller ones by day, lit ones at dusk and night. */
    @Volatile var showWindows = true
    /** Real shadows from the sun (or moon) on the buildings, landmarks and ground (the test screen's "Shadows" switch). */
    @Volatile var showShadows = true
        set(v) { if (v != field) shDirty = true; field = v }
    /**
     * The scale the map is drawn at (0: the screen's own density). The car screen draws its map larger than the screen's density, and
     * the sizes here (the arrow, line widths, the edge of the view) have to follow the map's scale, not the screen's.
     */
    @Volatile var pxRatio = 0f
    /** The same with Map sharpness at Full (0: the same as [pxRatio]): your car or arrow is measured in the view's own pixels, so it's sized by this one. */
    @Volatile var fullRatio = 0f
    private val fullDens: Float get() = if (fullRatio > 0f) fullRatio else pxDens
    private val pxDens: Float get() = if (pxRatio > 0f) pxRatio else context.resources.displayMetrics.density

    /** Our own 3D buildings (the map's are switched off where these are made): see [BuildingTiles]. [onBuildings] is told when the area changes. */
    @Volatile var onBuildings: (() -> Unit)? = null
    val buildings = BuildingTiles(ctx) { onBuildings?.invoke(); requestRender(); askDress(); askTrees() }
    /** The distant buildings (plain blocks from the larger tiles, out to about 4.5 km ahead when the map is tilted). */
    val farBuildings = BuildingTiles(ctx, 13, true) { onBuildings?.invoke(); requestRender() }
    private val cut = FloatArray(48)
    /** How see-through all the 3D buildings are (0 solid, up to 0.85), from Settings > Light & 3D. */
    @Volatile var buildingSee = 0f
    /** The route you're following (empty: none), and how far along it you are (the piece's number): what stands in front of the rest of it is drawn see-through. */
    @Volatile var seeRoute: List<LL> = emptyList()
        set(v) { if (v !== field) { field = v; seeAhead = 0 } }
    @Volatile var seeAhead = 0
    // (the buildings see-through now, furthest first; the points along the route they were picked by; and when they were last picked)
    private class Seen(val t: BuildingTiles.Tile, val part: Int, val b: BuildingMesh.Blocks, val block: Int, val i: Int) { var far = 0.0 }
    private val seen = ArrayList<Seen>(); private var seePts = DoubleArray(0); private var seeAt = FloatArray(0); private var seeSpans = FloatArray(0); private var seePicked = 0L; private var seeLast = 0L
    private var seePtsOf: List<LL>? = null; private var seePtsFrom = -1
    /** How wide the route is drawn, edge and all, zoom by zoom (as [MapLibreNav] draws it): no shadow falls on it. */
    @Volatile var routeWide: List<Pair<Double, Double>> = emptyList()
    private val strip = RouteStrip()
    private var rpProg = 0; private var rpPos = 0; private var rpDir = 0; private var rpMvp = 0; private var rpW = 0
    private fun mercY(lat: Double) = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)
    /** The map's 3D building colours by height (0, 20, 60, 150 m), as the style has them. */
    @Volatile private var bCols = floatArrayOf(0.95f, 0.93f, 0.91f, 0.94f, 0.92f, 0.90f, 0.93f, 0.91f, 0.89f, 0.91f, 0.89f, 0.86f)
    fun setBuildingColours(hex: Array<String>) {
        val a = FloatArray(12)
        for (k in 0 until 4) { val c = android.graphics.Color.parseColor(hex[k]); a[3 * k] = android.graphics.Color.red(c) / 255f; a[3 * k + 1] = android.graphics.Color.green(c) / 255f; a[3 * k + 2] = android.graphics.Color.blue(c) / 255f }
        bCols = a; requestRender()
    }
    /** True while our own buildings are drawn (then the map's work to find buildings in front of the landmarks and trees is not needed). */
    val ownBuildings: Boolean get() = showBuildings && bProg != 0 && buildings.tiles.values.any { it.built }
    // how long our drawing takes on the map's drawing thread (the graphics chip's own work comes on top), averaged
    @Volatile private var drawNs = 0L
    @Volatile private var worstNs = 0L
    /** Our layer's drawing time: average and worst over the last second or so, in ms. */
    private val chip = ChipTimer(); private var bTris = 0; private var bShadeTris = 0
    fun timing(): String = String.format(java.util.Locale.US, "%.1f ms (worst %.1f)", drawNs / 1e6, worstNs / 1e6)

    /** Set by the map: whether the layer was added (for the status line). */
    @Volatile var layerState = "not added"
    @Volatile private var initState = "not started"
    @Volatile private var frames = 0
    @Volatile private var drawnLast = 0
    @Volatile private var glErr = 0
    @Volatile private var initDetail = ""
    @Volatile private var initTries = 0
    private var lastTryFrame = -1000
    private var rFar = 0; private var rBehind = 0; private var rOff = 0; private var rSmall = 0; private var rOk = 0
    @Volatile private var why = ""
    @Volatile private var glState = ""
    @Volatile private var lastEx = ""      // the last problem thrown while drawing (class, message, where)
    @Volatile private var completed = 0    // frames in which the drawing ran to its end
    @Volatile private var nInit = 0; @Volatile private var nLost = 0; @Volatile private var nDeinit = 0
    @Volatile private var earlyExit = ""   // why the last frame stopped early, if it did
    /** True once the landmarks can be drawn (the map's work for them, such as finding the buildings in front, is skipped until then). */
    val drawing: Boolean get() = prog != 0
    @Volatile private var noOwnWhy = ""; @Volatile private var nMin = Int.MAX_VALUE; @Volatile private var nMax = 0; @Volatile private var fMin = Int.MAX_VALUE; @Volatile private var fMax = 0
    @Volatile private var cSkip = 0; @Volatile private var cNoOwn = 0; @Volatile private var cStand = 0; @Volatile private var cFramesAll = 0; @Volatile private var skipWhy = ""
    private var ckStart = 0L; private var ckGlobal = ""
    // (the check draws every landmark three more times a frame and keeps notes on each: only while the status box asks for it. It ran all
    // the time before, which made the map stutter in cities full of landmarks)
    @Volatile private var checkUntil = 0L
    private var checking = false
    /**
     * The landmark check, for the status box: for the landmarks nearest the map's middle, what happened to each over the last five
     * seconds (frames drawn, frames it went missing and why, frames the graphics chip found all of it hidden behind something in front).
     */
    fun check(): String {
        val now = android.os.SystemClock.uptimeMillis()
        checkUntil = now + 10_000L
        val c = cam ?: return "landmark check: no camera yet"
        if (ckStart == 0L) ckStart = now
        if (now - ckStart >= 5000L) {
            ckStart = now
            ckGlobal = "landmark check (last 5 s): $cFramesAll frames; landmarks skipped in $cSkip" + (if (cSkip > 0) " ($skipWhy)" else "") +
                "; own buildings missing in $cNoOwn" + (if (cNoOwn > 0) " ($noOwnWhy)" else "") + "; near building tiles drawn ${if (nMin == Int.MAX_VALUE) "-" else "$nMin to $nMax"}, distant ${if (fMin == Int.MAX_VALUE) "-" else "$fMin to $fMax"}; stand-ins used in $cStand"
            cSkip = 0; cNoOwn = 0; cStand = 0; cFramesAll = 0; nMin = Int.MAX_VALUE; nMax = 0; fMin = Int.MAX_VALUE; fMax = 0
            for (m in models) {
                if (m.cFrames > 0) m.last = "drawn ${m.cDrawn}/${m.cFrames}" + (if (m.cDrawn > 0 && m.cFull < m.cDrawn) " (distant copy ${m.cDrawn - m.cFull})" else "") +
                    ", all hidden ${m.cHid} of ${m.cQ} tests [already hidden: after clearing ${m.pHid[0]}/${m.pRuns[0]}, near buildings ${m.pHid[1]}/${m.pRuns[1]}, distant blocks ${m.pHid[2]}/${m.pRuns[2]}, trees ${m.pHid[3]}/${m.pRuns[3]}], went missing ${m.cGap}" + (if (m.cGap > 0) " (last: ${m.ckGapWhy})" else "") +
                    (if (m.cNone > 0) ", not loaded ${m.cNone}" else "") + (if (m.cOff > 0) ", off screen ${m.cOff}" else "") +
                    (if (m.cBeh > 0) ", behind ${m.cBeh}" else "") + (if (m.cSmall > 0) ", too small ${m.cSmall}" else "") + (if (m.cReach > 0) ", out of reach ${m.cReach}" else "")
                else m.last = ""
                m.cDrawn = 0; m.cFrames = 0; m.cHid = 0; m.cQ = 0; for (k in 0 until 4) { m.pHid[k] = 0; m.pRuns[k] = 0 }; m.cGap = 0; m.cNone = 0; m.cOff = 0; m.cBeh = 0; m.cSmall = 0; m.cReach = 0; m.cFull = 0
            }
        }
        val near = models.map { Pair(LandmarkIndex.metres(c.lat, c.lon, it.lat, it.lon), it) }.filter { it.first < 3000.0 }.sortedBy { it.first }.take(6)
        val sb = StringBuilder(if (ckGlobal.isEmpty()) "landmark check: counting (first results in five seconds)" else ckGlobal)
        for ((d, m) in near) {
            val stale = m.ckFrame < frames - 2
            val nowTxt = if (stale) "not looked at in the last frames" else if (m.ckDrawn) "drawn (${m.ckWhy}), " + (when (m.ckSeen) { 0 -> "ALL HIDDEN"; -1 -> "?"; else -> "visible" }) else "not drawn: ${m.ckWhy}"
            sb.append("\n").append(m.name.ifEmpty { m.id }.take(28)).append(String.format(java.util.Locale.US, " %.1f km: ", d / 1000.0)).append(nowTxt)
            if (m.last.isNotEmpty()) sb.append(" | ").append(m.last)
        }
        return sb.toString()
    }

    /** One line about the landmark layer, for the status box (so a problem on a phone can be seen in a screenshot). */
    fun diag(): String = "layer $layerState, $initState" + (if (initTries > 1) " (try $initTries)" else "") + ", frames $frames, drawn $drawnLast" +
        (if (glErr != 0) ", GL error 0x" + Integer.toHexString(glErr) else "") + ", $drawMode" + (if (initDetail.isNotEmpty()) "\n$initDetail" else "") +
        (if (given.isNotEmpty()) "\nmap gives: $given" else "") + (if (why.isNotEmpty()) "\n$why" else "") +
        "\nprogram ${if (prog != 0) "ok" else "none"} (made $nInit, map's first step ${try { firstCalls() } catch (e: Throwable) { -1L }}, removed $nDeinit), ran to the end $completed of $frames frames" + (if (earlyExit.isNotEmpty()) ", stopped early: $earlyExit" else "") +
        (if (glState.isNotEmpty()) "\n$glState" else "") + (if (lastEx.isNotEmpty()) "\nerror: $lastEx" else "")

    /** One landmark. Its triangles are only read from the app's files while the map is near it (see [ensureNear]). */
    private class Model(val id: String, val lat: Double, val lon: Double, val remote: Boolean) {
        @Volatile var data: ByteBuffer? = null
        @Volatile var count = 0
        @Volatile var q = 1f
        @Volatile var top = 1f
        @Volatile var loading = false
        @Volatile var evict = false        // let go of the full model (the map has moved away)
        var evictAt = 0L
        // a much lighter copy for when the model is far away (corners merged), so many more landmarks can show from further out
        @Volatile var far: ByteBuffer? = null
        @Volatile var farCount = 0
        @Volatile var evictFar = false
        var farVbo = 0
        // a tiny copy for when it is only a few millimetres tall on the screen (see [LandmarkMath.tiny])
        @Volatile var tiny: ByteBuffer? = null
        @Volatile var tinyCount = 0
        var tinyVbo = 0
        var px = 0.0; var w = 0.0   // (how big it is on the screen, and how far away, as last placed)
        val across: Float get() = Math.max(top, 2f * Math.max(rx, ry))
        @Volatile var farAsked = false; @Volatile var farFailed = false
        // the model's footprint on the ground (centre and half-size, metres), for its soft shadow
        @Volatile var bx = 0f; @Volatile var by = 0f; @Volatile var rx = 0f; @Volatile var ry = 0f
        var see = 0f; var hid = 0L   // how see-through it is now (it hides the route), and when it last hid it
        @Volatile var shownAt = 0L   // when it first appeared (it fades in over half a second rather than popping in)
        // simplified copies of the map's own buildings around this landmark, drawn into the depth buffer only, so buildings in front hide it
        @Volatile var occ: ByteBuffer? = null
        @Volatile var occN = 0
        @Volatile var occVer = 0
        var occVbo = 0; var occVboVer = -1
        @Volatile var asked = false   // (a library model whose download has been started)
        // the landmark check (the status box): what happened to it on each frame, counted over five seconds
        var name = ""
        var ckFrame = 0; var ckDrawn = false; var ckWhy = ""; var ckSeen = -1; var ckGapWhy = ""
        var cDrawn = 0; var cFrames = 0; var cHid = 0; var cGap = 0; var cNone = 0; var cOff = 0; var cBeh = 0; var cSmall = 0; var cReach = 0; var cFull = 0
        var qid = 0; var qPending = false; var cQ = 0
        // (the check's step tests: was it already all hidden right after the depth was cleared, after our near buildings, after all our buildings, after the trees?)
        val pq = IntArray(4); val pPend = BooleanArray(4); val pHid = IntArray(4); val pRuns = IntArray(4)
        var last = ""
        var vbo = 0
        // the model's creases (where two faces meet at a clear angle), drawn as faint darker lines close up so its shape reads crisply
        @Volatile var lines: ByteBuffer? = null
        @Volatile var lineCount = 0
        var lineVbo = 0
        val mx = (lon + 180.0) / 360.0
        val my = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)
    }

    /** The map's camera as of its last frame (written on the main thread, read on the drawing thread). */
    /** The map's camera; [padX] and [padY] are how far its padding moves the middle of the view, as parts of the view's width and height. */
    private class Cam(val lat: Double, val lon: Double, val zoom: Double, val bearing: Double, val tilt: Double, val padX: Double = 0.0, val padY: Double = 0.0)
    @Volatile private var cam: Cam? = null

    private val models = CopyOnWriteArrayList<Model>()
    companion object {
        /**
         * How far the camera's padding [pad] (left, top, right, bottom, in the view's pixels) moves the middle of a view of [w] by [h]
         * pixels, as a share of its size. Always the view's own size, never the smaller picture Map sharpness draws it into.
         */
        fun padShare(pad: DoubleArray?, w: Int, h: Int): DoubleArray? =
            if (pad == null || pad.size < 4 || w <= 0 || h <= 0) null else doubleArrayOf((pad[0] - pad[2]) / w, (pad[1] - pad[3]) / h)
        // the height picture's size, and its eye's height and far plane (metres)
        private const val AO_SIZE = 1024; private const val AO_EYE = 330f; private const val AO_FAR = 345f
        private const val MAX_NEAR = 30; private const val NEAR_M = 1500.0; private const val MAX_FAR = 150; private const val OCC_Q = 0.02f; private const val OCC_RANGE = 400.0; private const val OCC_MAX = 100; private const val OCC_KEEP = 10
        // trees: within a kilometre, at most 1500 (each is one small shape drawn many times over, light work for the graphics chip)
        // the haze with distance, like Mapbox's: from FOG_S times the distance to the map's middle, full by FOG_E times, stronger the more
        // the map is tilted (the same everywhere: the ground, our buildings, the landmarks and the trees)
        const val FOG_S = 2.4; const val FOG_E = 10.0
        fun fogMaxFor(tilt: Double): Float { val t = Math.min(1.0, Math.max(0.0, (tilt - 25.0) / 35.0)); return (0.92 * t * t * (3 - 2 * t)).toFloat() }
        // (metres in a degree of latitude as the map is drawn: the same as across. At 110,574, the real ground's, everything placed by it was
        // drawn 0.7% short north to south, so the snow and lights, placed round another point than their trees, stood metres beside them)
        private const val M_DEG = 111320.0
        private const val GRID_DEG = 110574.0   // (only how far apart the spots for trees are)
        /** How far out there are trees: as far as the distant buildings (less on the slowest devices). */
        private val TREE_FAR: Double get() = if (DeviceClass.strong()) 4000.0 else 2500.0
        /** The trees people have mapped one by one: how far out they are asked for, and how far they show at most. */
        private const val TREE_MAPPED = 1000.0; private const val TREE_MAPPED_FAR = 1500.0
        /** Out to here the trees keep off every road and come from the most exact tiles; beyond, from the larger tiles (metres). */
        private const val TREE_EXACT = 1300.0
        /** Every tree shows within this many metres, fewer and fewer further off (see [TreeSpots.reach]). */
        private val TREE_ALL: Double get() = if (DeviceClass.quick()) 500.0 else if (DeviceClass.strong()) 320.0 else 220.0
        /** The most trees at once: the light ones, and the full ones close by. */
        private val MAX_LIGHT: Int get() = if (DeviceClass.quick()) 8000 else if (DeviceClass.strong()) 3500 else 2000
        private val MAX_FULL: Int get() = if (DeviceClass.quick()) 700 else if (DeviceClass.strong()) 350 else 150
        /** How far off the full trees give way to the light ones, at most. */
        private const val TREE_SWAP = 340.0
        /** How far the map moves before the trees are gathered again, and how much further out they are gathered for it (metres). */
        private const val TREE_STEP = 120.0; private const val TREE_SPARE = 200.0
        /** The same for the pick of the full ones, a light job. */
        private const val FULL_STEP = 50.0; private const val FULL_SPARE = 90.0
        /**
         * How big a tree is drawn (across, up), the same in every program that draws trees or their shadows. [inst]: x, y, its size (below
         * nothing for one that has only just come in), and how far off it shows (in tens of metres) with its shade as the part after the
         * point. [me]: where you are. [lod]: which trees (0 the full ones, 1 the light ones, 2 either), how far off the one gives way to
         * the other, how far out every tree shows, and how far those just come in have grown. A tree grows up as you come within its reach
         * and is drawn wider while those round it are still missing, so none pops up and a wood never ends in a ring. Where full gives way
         * to light both are there for a while, one inside the other.
         */
        private const val TREE_GLSL = """
        vec2 treeSize(vec4 inst, vec2 me, vec4 lod) {
          float d = distance(inst.xy, me); float rc = floor(inst.w) * 10.0;
          float g = abs(inst.z);
          if (rc > 0.0) g *= 1.0 - smoothstep(rc * 0.8, rc, d);
          if (inst.z < 0.0) g *= lod.w;
          if (lod.x < 0.5) g *= 1.0 - smoothstep(lod.y, lod.y * 1.25, d);
          else if (lod.x < 1.5) g *= smoothstep(lod.y * 0.7, lod.y * 0.95, d);
          float wd = clamp(d / max(lod.z, 1.0), 1.0, 2.3);
          return vec2(g * wd, g * (0.5 + 0.5 * wd));
        }
"""
        private const val DRESS_FAR = 320f   // metres: the full seasonal decorations no further off (then the light ones, on every tree)
        // the buildings that hide trees and landmarks: within 1.25 km of where the map last stopped, at most 1500
        private const val AREA_Q = 0.04f; private const val AREA_RANGE = 1250.0; private const val AREA_MAX = 1500

        private const val TREE_KINDS = TreeShapes.KINDS

        /** False if the native bridge couldn't be loaded (then no landmarks are drawn; the status line says so). */
        val available: Boolean = try { System.loadLibrary("landmarklayer"); true } catch (e: Throwable) { false }

        /** A native layer host for [target] (handed to MapLibre's CustomLayer, which then owns it). */
        @JvmStatic external fun createHost(target: Any): Long
        @JvmStatic external fun firstCalls(): Long
    }

    /** The map's own building colour (day or night); the models are blended towards it so they sit in the map like Mapbox's do. */
    @Volatile private var tint = floatArrayOf(0.89f, 0.85f, 0.80f)
    // the light (day, dawn, dusk or night: see MapLight), read on the drawing thread from [lk], which moves from the old look to the new
    // one over two seconds (copied into fixed arrays: nothing is made new while drawing)
    private var night = 0f
    private val haze = floatArrayOf(0.85f, 0.87f, 0.90f)
    private val lk = MapLight.look(MapLight.DAY, false)
    private val lkFrom = lk.copyOf()
    @Volatile private var lkTo = lk.copyOf()
    @Volatile private var lkAt = 0L
    private var lkDone: FloatArray? = lkTo
    private var lkFor: FloatArray? = lkTo
    fun setLook(@Suppress("UNUSED_PARAMETER") dark: Boolean, hex: String) {
        val c = android.graphics.Color.parseColor(hex)
        tint = floatArrayOf(android.graphics.Color.red(c) / 255f, android.graphics.Color.green(c) / 255f, android.graphics.Color.blue(c) / 255f)
        requestRender()
    }
    /** A new light ([MapLight.look]); [fade]: moves to it over two seconds, else at once. */
    fun setLight(look: FloatArray, fade: Boolean) {
        if (look.size != MapLight.SIZE) return
        lkAt = if (fade) android.os.SystemClock.uptimeMillis() else 0L
        lkTo = look.copyOf()
        requestRender()
    }
    /** Drawing thread, once a frame: the light now (and another frame asked for while it is still moving). */
    private fun stepLook() {
        val to = lkTo
        if (to !== lkDone) {
            // (a new look: it starts from wherever the light is now, even part way through the last change)
            if (to !== lkFor) { System.arraycopy(lk, 0, lkFrom, 0, MapLight.SIZE); lkFor = to }
            val k = if (lkAt == 0L) 1f else Math.min(1f, (android.os.SystemClock.uptimeMillis() - lkAt) / 2000f)
            val s = k * k * (3f - 2f * k)
            for (i in 0 until MapLight.SIZE) lk[i] = lkFrom[i] + (to[i] - lkFrom[i]) * s
            // (the light's compass direction the short way round: 350 to 10 degrees through north, not back through south)
            val da = ((to[MapLight.AZIMUTH] - lkFrom[MapLight.AZIMUTH]) % 360f + 540f) % 360f - 180f
            lk[MapLight.AZIMUTH] = lkFrom[MapLight.AZIMUTH] + da * s
            if (k >= 1f) lkDone = to else requestRender()
        }
        night = lk[MapLight.NIGHTNESS]
        haze[0] = lk[MapLight.HAZE]; haze[1] = lk[MapLight.HAZE + 1]; haze[2] = lk[MapLight.HAZE + 2]
    }

    /** The map sets off for a place far away: its buildings are asked for already, so they're there, or nearly, when it arrives. */
    fun headingFor(lat: Double, lon: Double, zoom: Double) { if (showBuildings) buildings.update(lat, lon, zoom) }

    /** [pad]: how far the camera's padding moves the middle of the view (see [padShare]; the map on the main screen keeps your arrow low). */
    fun setCamera(lat: Double, lon: Double, zoom: Double, bearing: Double, tilt: Double, pad: DoubleArray? = null) {
        val px = pad?.getOrNull(0) ?: 0.0; val py = pad?.getOrNull(1) ?: 0.0
        cam = Cam(lat, lon, zoom, bearing, tilt, px, py)
        // (sweeping across the map to somewhere else: nothing is read or built for the places it only passes over)
        if (MapLibreEngine.sweeping()) return
        if (showBuildings) { buildings.update(lat, lon, zoom); farBuildings.update(lat, lon, zoom, bearing, tilt) }
        ensureNear(lat, lon, zoom)
        ensureTrees(lat, lon, zoom, bearing, tilt)
    }

    private val loader = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "landmark-loader").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private val lineWork = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "landmark-lines").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }
    // (the trees have their own: queued behind landmark downloads they took a long time to appear)
    private val treeWork = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "trees").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private var assets: AssetManager? = null
    private var lastEnsureLat = 999.0; private var lastEnsureLon = 999.0; private var lastAheadLat = 999.0; private var lastAheadLon = 999.0

    /** The landmarks in reach, nearest first (drawn in that order, so what they hide costs the graphics chip nothing). */
    @Volatile private var nearFirst = emptyArray<Model>()

    private val known = HashSet<String>()   // (only touched on the loader thread)

    /** Reads the landmark list (not the models themselves) in the background. */
    fun load(assets: AssetManager) {
        this.assets = assets
        // (an ordinary building makes way only for a landmark whose model is on the device, and only while landmarks are switched on)
        val stands = { e: LandmarkIndex.Entry -> MapLibreEngine.showLandmarks && (!e.remote || LandmarkStore.isCached(context, e.id) || LandmarkStore.isCached(context, e.id + ".far")) }
        buildings.stands = stands; farBuildings.stands = stands
        sync()
    }

    /** Picks up landmarks newly listed by the downloadable library (called after the library lists a new area). */
    fun sync() {
        loader.execute {
            try {
                var n = 0
                for (e in LandmarkIndex.get(context)) if (known.add(e.id)) { models += Model(e.id, e.lat, e.lon, e.remote).also { it.name = e.name }; n++ }
                if (n > 0) { onLoaded(models.size); buildings.landmarksChanged(); farBuildings.landmarksChanged() }
                cam?.let { ensureNear(it.lat, it.lon, it.zoom, true) }
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmarks: ${e.javaClass.simpleName} ${e.message?.take(60)}" }
        }
    }

    /**
     * Keeps the landmarks near the map in memory: the nearest (within 1.5 km, at most 30) as full models, and the rest in reach (up to
     * about 7 km when zoomed out, at most 220) as light distant copies. Ones the map has moved well away from are let go, so a big city
     * doesn't fill a slow head unit's memory. Called when the camera has moved a fair way; the reading happens in the background.
     */
    /** Models arrived, or landmarks were switched on or off: the ordinary buildings are made again where one now stands (or no longer does). */
    fun landmarksArrived() { buildings.landmarksChanged(); farBuildings.landmarksChanged() }
    private val soonWaiting = java.util.concurrent.atomic.AtomicBoolean(false)
    /** After downloads: looks again once for a whole burst of them (once for each file was a lot of work in a big city). */
    private fun ensureSoon() {
        if (!soonWaiting.compareAndSet(false, true)) return
        retry.postDelayed({ soonWaiting.set(false); cam?.let { c -> ensureNear(c.lat, c.lon, c.zoom, true) } }, 200L)
    }
    private val loadRun = java.util.concurrent.atomic.AtomicInteger()
    private fun ensureNear(lat: Double, lon: Double, zoom: Double, force: Boolean = false) {
        // (nothing is downloaded or read while landmarks are switched off)
        if (zoom < 12.0 || models.isEmpty() || !MapLibreEngine.showLandmarks) return
        // (tilted, the view reaches well ahead of the map's middle: landmarks are also gathered round a point up to 2.5 km ahead in the
        // direction the map faces, so far-off towers down the street don't drop out, and turning on the spot brings in what comes into view)
        val c = cam
        val tk = if (c == null) 0.0 else Math.min(1.0, Math.max(0.0, (c.tilt - 20.0) / 30.0))
        val ahead = 2500.0 * tk
        val br = Math.toRadians(c?.bearing ?: 0.0)
        val aLat = lat + Math.cos(br) * ahead / 111320.0
        val aLon = lon + Math.sin(br) * ahead / (111320.0 * Math.max(0.2, Math.cos(Math.toRadians(lat))))
        val reachM = 3000.0 + Math.max(0.0, Math.min(3.0, 15.0 - zoom)) * 1500.0
        if (!force && LandmarkIndex.metres(lat, lon, lastEnsureLat, lastEnsureLon) < 300.0 && LandmarkIndex.metres(aLat, aLon, lastAheadLat, lastAheadLon) < 300.0) return
        lastEnsureLat = lat; lastEnsureLon = lon; lastAheadLat = aLat; lastAheadLon = aLon
        LandmarkStore.nearTiles(context, lat, lon)   // (asks the library about this area; returns at once)
        val run = loadRun.incrementAndGet()
        loader.execute {
            val am = assets ?: return@execute
            // (the map has moved on since: the newer look does it all, for where it is now)
            fun stale() = run != loadRun.get()
            if (stale()) return@execute
            val batch = LandmarkStore.batch()
            val inReach = ArrayList<Pair<Double, Model>>()
            for (m in models) {
                val d0 = LandmarkIndex.metres(lat, lon, m.lat, m.lon)
                // (distance for the light copies: from the middle or from the point ahead, whichever is nearer; the full models still
                // go to the ones nearest the middle)
                val d = if (ahead > 0.0) Math.min(d0, LandmarkIndex.metres(aLat, aLon, m.lat, m.lon)) else d0
                if (d > reachM + 2500.0) { if (m.far != null && !m.evictFar) { m.evictFar = true; requestRender() } }
                if (d <= reachM + 2500.0) inReach.add(Pair(d, m))
            }
            inReach.sortBy { it.first }
            nearFirst = Array(inReach.size) { inReach[it].second }
            // the nearest ones get their full model (only they: a full model further out is let go, so the near ones always have room)
            val fullSet = HashSet<Model>()
            for ((d, m) in inReach.map { Pair(LandmarkIndex.metres(lat, lon, it.second.lat, it.second.lon), it.second) }.sortedBy { it.first }) { if (d > NEAR_M || fullSet.size >= MAX_NEAR) break; fullSet.add(m) }
            for (m in models) if (m.data != null && !m.evict && m !in fullSet) { m.evict = true; requestRender() }
            fun ready(m: Model): Boolean {
                if (!m.remote || LandmarkStore.isCached(context, m.id)) return true
                if (!m.asked) { m.asked = true; LandmarkStore.fetchModel(context, m.id, batch) { ok -> m.asked = false; if (ok) { MapLibreEngine.libraryChanged(); ensureSoon() } } }
                return false
            }
            for ((_, m) in inReach) { if (stale()) return@execute; if (m in fullSet && (m.data == null || m.evict) && ready(m)) readInto(m, am, true) }
            // then light copies of the rest in reach, nearest first
            var nFar = models.count { it.far != null && !it.evictFar }
            fun farReady(m: Model): Boolean {
                if (m.farFailed || LandmarkStore.isCached(context, m.id + ".far")) return true
                if (!m.farAsked) { m.farAsked = true; LandmarkStore.fetchModel(context, m.id + ".far", batch) { ok -> m.farAsked = false; if (!ok) m.farFailed = true else MapLibreEngine.libraryChanged()
                    ensureSoon() } }
                return false
            }
            for ((d, m) in inReach) {
                if (nFar >= MAX_FAR || d > reachM) break
                if (stale()) return@execute
                if (m in fullSet || m.far != null || (m.data != null && !m.evict)) continue
                if (!farReady(m)) continue
                if ((m.farFailed && !ready(m))) continue
                if (readInto(m, am, false)) nFar++
            }
        }
    }

    /** Reads one model (the full one, or its light distant copy) into memory, from the app's files or the library's downloads. Loader thread. */
    private fun readInto(m: Model, am: AssetManager, full: Boolean): Boolean {
        if (m.loading) return false
        m.loading = true
        try {
            // a distant copy made ahead with a proper simplifier (downloaded) if there is one; otherwise the model itself
            val ready = if (!full) LandmarkStore.readModel(context, m.id + ".far") else null
            val raw = ready ?: (if (m.remote) LandmarkStore.readModel(context, m.id) ?: return false else am.open("landmarks/${m.id}.lm").use { it.readBytes() })
            val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            val n = bb.getInt(0)
            m.q = bb.getFloat(4); m.top = bb.getFloat(8)
            if (m.rx == 0f) {
                var x0 = Int.MAX_VALUE; var x1 = Int.MIN_VALUE; var y0 = Int.MAX_VALUE; var y1 = Int.MIN_VALUE
                var i = 0
                while (i < n) { val o = 12 + i * 12; val x = bb.getShort(o).toInt(); val y = bb.getShort(o + 2).toInt(); if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y; i += 7 }
                m.bx = (x0 + x1) * 0.5f * m.q; m.by = (y0 + y1) * 0.5f * m.q; m.rx = (x1 - x0) * 0.5f * m.q; m.ry = (y1 - y0) * 0.5f * m.q
            }
            if (m.data == null && m.far == null) m.shownAt = android.os.SystemClock.uptimeMillis()
            if (m.tiny == null) try { val (tb, tc) = LandmarkMath.tiny(raw, n); if (tc > 0) { m.tinyCount = tc; m.tiny = tb } } catch (e: Throwable) { }
            if (full) {
                val buf = ByteBuffer.allocateDirect(n * 12).order(ByteOrder.nativeOrder())
                buf.put(raw, 12, n * 12); buf.position(0)
                m.lines = null; m.lineCount = 0
                m.count = n; m.evictAt = 0L; m.evict = false; m.data = buf
                requestRender()
                // (its crease lines after it shows: working them out takes a moment on a slow unit)
                // (and on a thread of their own: the next landmark waited for them)
                val mq = m.q
                lineWork.execute { if (m.data === buf && !m.evict) {
                    val (lb, lc) = try { creases(bb, n, mq) } catch (e: Throwable) { Pair(null, 0) }
                    if (m.data === buf && !m.evict) { m.lineCount = lc; m.lines = lb; requestRender() }
                } }
            } else if (ready != null) {
                val buf = ByteBuffer.allocateDirect(n * 12).order(ByteOrder.nativeOrder())
                buf.put(raw, 12, n * 12); buf.position(0)
                m.farCount = n; m.evictFar = false; m.far = buf
            } else {
                // (no prepared copy to hand, offline: made on the unit, rougher)
                val (buf, c) = simplify(raw, n)
                m.farCount = c; m.evictFar = false; m.far = buf
            }
            requestRender()
            return true
        } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmark ${m.id}: ${e.javaClass.simpleName}"; return false }
        finally { m.loading = false }
    }

    /**
     * The model's creases: edges shared by two faces that meet at more than about 35 degrees, at least 0.8 m long (so window frames and
     * small trim don't turn into a mesh of lines). Returned as line ends in the model's own 12-byte format. Loader thread.
     */
    private fun creases(bb: ByteBuffer, n: Int, q: Float): Pair<ByteBuffer?, Int> {
        val tris = n / 3
        if (tris == 0) return Pair(null, 0)
        val fn = FloatArray(tris * 3)
        val ids = HashMap<Long, Int>(n)
        val vid = IntArray(n)
        for (i in 0 until n) {
            val o = 12 + i * 12
            val k = (bb.getShort(o).toLong() and 0xFFFF) or ((bb.getShort(o + 2).toLong() and 0xFFFF) shl 16) or ((bb.getShort(o + 4).toLong() and 0xFFFF) shl 32)
            vid[i] = ids.getOrPut(k) { ids.size }
        }
        for (t in 0 until tris) {
            val o0 = 12 + t * 36; val o1 = o0 + 12; val o2 = o1 + 12
            val ax = bb.getShort(o0).toFloat(); val ay = bb.getShort(o0 + 2).toFloat(); val az = bb.getShort(o0 + 4).toFloat()
            val ux = bb.getShort(o1) - ax; val uy = bb.getShort(o1 + 2) - ay; val uz = bb.getShort(o1 + 4) - az
            val vx = bb.getShort(o2) - ax; val vy = bb.getShort(o2 + 2) - ay; val vz = bb.getShort(o2 + 4) - az
            val nx = uy * vz - uz * vy; val ny = uz * vx - ux * vz; val nz = ux * vy - uy * vx
            val l = Math.sqrt((nx * nx + ny * ny + nz * nz).toDouble()).toFloat()
            if (l > 1e-6f) { fn[t * 3] = nx / l; fn[t * 3 + 1] = ny / l; fn[t * 3 + 2] = nz / l }
        }
        val minLen = 0.8f / q
        val open = HashMap<Long, Int>(n)
        val out = java.io.ByteArrayOutputStream()
        val tmp = ByteBuffer.allocate(24).order(ByteOrder.nativeOrder())
        var count = 0
        for (t in 0 until tris) {
            if (fn[t * 3] == 0f && fn[t * 3 + 1] == 0f && fn[t * 3 + 2] == 0f) continue
            for (e in 0 until 3) {
                val i0 = t * 3 + e; val i1 = t * 3 + (e + 1) % 3
                val a = vid[i0]; val b = vid[i1]
                if (a == b) continue
                val key = (Math.min(a, b).toLong() shl 32) or Math.max(a, b).toLong()
                val other = open.remove(key)
                if (other == null) { open[key] = t; continue }
                val d = fn[t * 3] * fn[other * 3] + fn[t * 3 + 1] * fn[other * 3 + 1] + fn[t * 3 + 2] * fn[other * 3 + 2]
                if (d > 0.82f) continue
                val o0 = 12 + i0 * 12; val o1 = 12 + i1 * 12
                val dx = (bb.getShort(o0) - bb.getShort(o1)).toFloat(); val dy = (bb.getShort(o0 + 2) - bb.getShort(o1 + 2)).toFloat(); val dz = (bb.getShort(o0 + 4) - bb.getShort(o1 + 4)).toFloat()
                if (dx * dx + dy * dy + dz * dz < minLen * minLen) continue
                // (lit as the average of the two faces, in the colour of this one)
                var mx = fn[t * 3] + fn[other * 3]; var my = fn[t * 3 + 1] + fn[other * 3 + 1]; var mz = fn[t * 3 + 2] + fn[other * 3 + 2]
                val ml = Math.sqrt((mx * mx + my * my + mz * mz).toDouble()).toFloat()
                if (ml > 1e-4f) { mx /= ml; my /= ml; mz /= ml } else { mx = fn[t * 3]; my = fn[t * 3 + 1]; mz = fn[t * 3 + 2] }
                tmp.clear()
                for (o in intArrayOf(o0, o1)) {
                    tmp.putShort(bb.getShort(o)).putShort(bb.getShort(o + 2)).putShort(bb.getShort(o + 4))
                    tmp.put((mx * 127).toInt().toByte()).put((my * 127).toInt().toByte()).put((mz * 127).toInt().toByte())
                    tmp.put(bb.get(o0 + 9)).put(bb.get(o0 + 10)).put(bb.get(o0 + 11))
                }
                out.write(tmp.array(), 0, 24)
                count += 2
            }
        }
        if (count == 0) return Pair(null, 0)
        val bytes = out.toByteArray()
        val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()); buf.put(bytes); buf.position(0)
        return Pair(buf, count)
    }

    /**
     * A light copy of a model for seeing from far away: corners closer than about a fortieth of the model's size are merged into one
     * (so small details, windows and ledges fold away), and triangles that vanish or repeat are dropped. Fast enough to do on the unit.
     */
    private fun simplify(raw: ByteArray, n: Int): Pair<ByteBuffer, Int> {
        val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
        var x0 = Int.MAX_VALUE; var y0 = Int.MAX_VALUE; var z0 = Int.MAX_VALUE; var x1 = Int.MIN_VALUE; var y1 = Int.MIN_VALUE; var z1 = Int.MIN_VALUE
        for (i in 0 until n) {
            val o = 12 + i * 12
            val x = bb.getShort(o).toInt(); val y = bb.getShort(o + 2).toInt(); val z = bb.getShort(o + 4).toInt()
            if (x < x0) x0 = x; if (y < y0) y0 = y; if (z < z0) z0 = z; if (x > x1) x1 = x; if (y > y1) y1 = y; if (z > z1) z1 = z
        }
        val cell = Math.max(1, Math.max(x1 - x0, Math.max(y1 - y0, z1 - z0)) / 72)
        val cellOf = HashMap<Long, Int>(n / 2)
        val repX = ArrayList<Short>(); val repY = ArrayList<Short>(); val repZ = ArrayList<Short>()
        fun id(o: Int): Int {
            val x = bb.getShort(o); val y = bb.getShort(o + 2); val z = bb.getShort(o + 4)
            val k = ((x - x0) / cell).toLong() or (((y - y0) / cell).toLong() shl 21) or (((z - z0) / cell).toLong() shl 42)
            return cellOf.getOrPut(k) { repX.add(x); repY.add(y); repZ.add(z); repX.size - 1 }
        }
        val seen = HashSet<Long>()
        val out = ByteBuffer.allocate(n * 12).order(ByteOrder.nativeOrder())
        var tris = 0
        var t = 0
        while (t + 2 < n) {
            val o0 = 12 + t * 12; val o1 = o0 + 12; val o2 = o1 + 12
            t += 3
            val a = id(o0); val b = id(o1); val c = id(o2)
            if (a == b || b == c || a == c) continue
            val lo = minOf(a, b, c); val hi = maxOf(a, b, c); val mid = a + b + c - lo - hi
            if (!seen.add(lo.toLong() or (mid.toLong() shl 21) or (hi.toLong() shl 42))) continue
            // the face's own direction (for its light), from the merged corners
            val ax = repX[a].toDouble(); val ay = repY[a].toDouble(); val az = repZ[a].toDouble()
            val ux = repX[b] - ax; val uy = repY[b] - ay; val uz = repZ[b] - az
            val vx = repX[c] - ax; val vy = repY[c] - ay; val vz = repZ[c] - az
            var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
            val l = Math.sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-9) continue
            nx /= l; ny /= l; nz /= l
            for (v in intArrayOf(a, b, c)) {
                out.putShort(repX[v]).putShort(repY[v]).putShort(repZ[v])
                out.put((nx * 127).toInt().toByte()).put((ny * 127).toInt().toByte()).put((nz * 127).toInt().toByte())
                out.put(raw[o0 + 9]).put(raw[o0 + 10]).put(raw[o0 + 11])
            }
            tris++
        }
        val buf = ByteBuffer.allocateDirect(tris * 36).order(ByteOrder.nativeOrder())
        out.flip(); buf.put(out); buf.position(0)
        return Pair(buf, tris * 3)
    }

    // ---- trees: drawn as 3D trees with round crowns (like Mapbox's), from OpenStreetMap's mapped trees and its green areas ----

    /**
     * Trees ready to draw: [buf] has, for each, x east and y south (metres from [lat], [lon]), its size and its reach and shade (see
     * [TREE_GLSL]); [n] of them, [counts] of each kind, one kind after another. [all]: how far out every tree shows; [end]: for the light
     * ones how far out they wear lights in season (the first [near] of each kind), for the full ones how far off they give way to the
     * light ones; [born]: when they were gathered.
     */
    private class Trees(val lat: Double, val lon: Double, val buf: java.nio.FloatBuffer, val n: Int, val counts: IntArray, val near: IntArray, val all: Float, val end: Float, val born: Long)
    /** All the trees, for the light shapes, and the pick of those close by, for the full ones: each swapped whole. */
    @Volatile private var lightTrees: Trees? = null
    @Volatile private var fullTrees: Trees? = null
    @Volatile private var treeN = 0
    // (the set on the graphics chip, taken all together so a tree set and its anchor always match: drawing thread only.
    // Without it, shadows were drawn from the old trees placed round the new anchor, hundreds of metres off, in rivers and across roads)
    private var onLight: Trees? = null; private var onFull: Trees? = null
    /** The shapes' places in their buffers, full and light. */
    private var treeRanges = IntArray(0); private var lightRanges = IntArray(0)
    @Volatile private var treeNote = ""
    private var lastTreeLat = 999.0; private var lastTreeLon = 999.0
    @Volatile private var treeAsk = false
    private val retry = android.os.Handler(android.os.Looper.getMainLooper())
    @Volatile private var retryPending = false

    /** How many trees are ready to draw (the map then looks up the buildings in front of them when it stops). */
    fun treeCount(): Int = treeN

    /** A green area from the map's tiles: its outline and holes (lon, lat, lon, lat...), and how far apart its trees stand. */
    private class Green(val rings: List<DoubleArray>, val spacing: Double, val box: DoubleArray)
    @Volatile private var greens: List<Green> = emptyList()
    /** The roads the trees keep off, kept from earlier looks at the map (see [setGreens]). Used on the trees' thread only. */
    private var roadKeep: List<Feature> = emptyList()

    /**
     * The map's roads near the camera, so trees spread over a wood or park keep clear of them (the map's woods are often drawn right
     * across a motorway): each piece of road in the squares (30 m) it passes, with how far a tree's trunk must stay from its middle.
     */
    private class RoadGrid(val lat0: Double, val lon0: Double, val reach: Double = 1600.0) {
        val kx = 111320.0 * Math.cos(Math.toRadians(lat0)); val ky = M_DEG
        val cells = HashMap<Long, ArrayList<FloatArray>>()
        private fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) xor (cy.toLong() and 0xFFFFFFFFL)
        fun add(lon1: Double, lat1: Double, lon2: Double, lat2: Double, clear: Double) {
            val s = floatArrayOf(((lon1 - lon0) * kx).toFloat(), ((lat1 - lat0) * ky).toFloat(), ((lon2 - lon0) * kx).toFloat(), ((lat2 - lat0) * ky).toFloat(), clear.toFloat())
            // (only near the camera, where trees are drawn: a tilted map holds roads from many kilometres round)
            val mx = (s[0] + s[2]) / 2f; val my = (s[1] + s[3]) / 2f
            if (mx * mx + my * my > reach * reach) return
            val x0 = Math.floor((Math.min(s[0], s[2]) - clear) / CELL).toInt(); val x1 = Math.floor((Math.max(s[0], s[2]) + clear) / CELL).toInt()
            val y0 = Math.floor((Math.min(s[1], s[3]) - clear) / CELL).toInt(); val y1 = Math.floor((Math.max(s[1], s[3]) + clear) / CELL).toInt()
            if ((x1 - x0 + 1).toLong() * (y1 - y0 + 1) > 4000) return
            for (cx in x0..x1) for (cy in y0..y1) cells.getOrPut(key(cx, cy)) { ArrayList(4) }.add(s)
        }
        fun onRoad(lat: Double, lon: Double): Boolean {
            val x = ((lon - lon0) * kx).toFloat(); val y = ((lat - lat0) * ky).toFloat()
            val list = cells[key(Math.floor(x / CELL).toInt(), Math.floor(y / CELL).toInt())] ?: return false
            for (s in list) {
                val dx = s[2] - s[0]; val dy = s[3] - s[1]; val l2 = dx * dx + dy * dy
                val t = if (l2 > 0f) (((x - s[0]) * dx + (y - s[1]) * dy) / l2).coerceIn(0f, 1f) else 0f
                val ex = s[0] + t * dx - x; val ey = s[1] + t * dy - y
                if (ex * ex + ey * ey < s[4] * s[4]) return true
            }
            return false
        }
        /** How far a place is from the nearest road's edge (as [add] was told it), or a big number when none is near. */
        fun gap(lat: Double, lon: Double): Double {
            val x = ((lon - lon0) * kx).toFloat(); val y = ((lat - lat0) * ky).toFloat(); val cx = Math.floor(x / CELL).toInt(); val cy = Math.floor(y / CELL).toInt(); var g = 1e9
            for (a in cx - 1..cx + 1) for (b in cy - 1..cy + 1) for (s in cells[key(a, b)] ?: continue) {
                val dx = s[2] - s[0]; val dy = s[3] - s[1]; val l2 = dx * dx + dy * dy
                val t = if (l2 > 0f) (((x - s[0]) * dx + (y - s[1]) * dy) / l2).coerceIn(0f, 1f) else 0f
                g = Math.min(g, Math.hypot((s[0] + t * dx - x).toDouble(), (s[1] + t * dy - y).toDouble()) - s[4])
            }
            return g
        }
        companion object { const val CELL = 30.0 }
    }
    @Volatile private var roadGrid: RoadGrid? = null

    /** The map's woods and parks near the camera (from its own tiles, so no waiting on a server): the trees are spread over them, clear of [roads]. */
    fun setGreens(feats: List<Feature>, roads0: List<Feature> = emptyList()) {
        treeWork.execute {
            try {
                // (the roads seen before, within 2.5 km, kept with the new ones: the map only gives the parts it has loaded, so going back
                // somewhere it had dropped the trees and planted them again as it reloaded)
                val roads = ArrayList<Feature>(roads0)
                cam?.let { c ->
                    val seen = HashSet<String>()
                    fun sig(f: Feature): String? = (f.geometry() as? org.maplibre.geojson.LineString)?.coordinates()?.let { cs ->
                        if (cs.isEmpty()) null else "${cs[0].longitude()},${cs[0].latitude()},${cs[cs.size - 1].longitude()},${cs[cs.size - 1].latitude()},${cs.size}" }
                    for (f in roads) sig(f)?.let { seen += it }
                    for (f in roadKeep) {
                        val gl = f.geometry() as? org.maplibre.geojson.LineString ?: continue
                        val p0 = gl.coordinates().firstOrNull() ?: continue
                        if (LandmarkIndex.metres(c.lat, c.lon, p0.latitude(), p0.longitude()) > 2500.0) continue
                        val k = sig(f) ?: continue
                        if (seen.add(k)) roads += f
                    }
                    roadKeep = if (roads.size > 20000) roads.subList(0, 20000).toList() else roads
                }
                cam?.let { c ->
                    val g = RoadGrid(c.lat, c.lon)
                    for (f in roads) {
                        val clear = clearOf(f.getStringProperty("class"))
                        val lines: List<List<org.maplibre.geojson.Point>> = when (val gm = f.geometry()) {
                            is org.maplibre.geojson.LineString -> listOf(gm.coordinates())
                            is org.maplibre.geojson.MultiLineString -> gm.coordinates()
                            else -> emptyList()
                        }
                        for (ln in lines) for (i in 1 until ln.size) g.add(ln[i - 1].longitude(), ln[i - 1].latitude(), ln[i].longitude(), ln[i].latitude(), clear)
                    }
                    roadGrid = g
                }
                val out = ArrayList<Green>()
                fun add(poly: List<List<org.maplibre.geojson.Point>>, sp: Double) {
                    if (poly.isEmpty() || poly[0].size < 4) return
                    out.add(green(poly.map { r -> DoubleArray(r.size * 2) { if (it % 2 == 0) r[it / 2].longitude() else r[it / 2].latitude() } }, sp))
                }
                for (f in feats) {
                    val sp = spacing(f.getStringProperty("class"))
                    when (val g = f.geometry()) {
                        is Polygon -> add(g.coordinates(), sp)
                        is MultiPolygon -> for (poly in g.coordinates()) add(poly, sp)
                        else -> {}
                    }
                }
                // (and the green areas seen before, within 3 km, the same way)
                cam?.let { c ->
                    fun key(g: Green) = "${g.box[0]},${g.box[1]},${g.box[2]},${g.box[3]},${g.spacing}"
                    val have = HashSet<String>(); for (g in out) have += key(g)
                    val kx = 111320.0 * Math.cos(Math.toRadians(c.lat))
                    for (g in greens) {
                        val cx = (g.box[0] + g.box[2]) / 2; val cy = (g.box[1] + g.box[3]) / 2
                        if (Math.hypot((cx - c.lon) * kx, (cy - c.lat) * M_DEG) > 3000.0) continue
                        if (have.add(key(g))) out.add(g)
                        if (out.size > 4000) break
                    }
                }
                greens = out
                gatherSoon()
            } catch (e: Throwable) { treeNote = "trees: ${e.javaClass.simpleName}" }
        }
    }

    private fun inRingFlat(r: DoubleArray, x: Double, y: Double): Boolean {
        var c = false; val n = r.size / 2; var j = n - 1
        for (i in 0 until n) {
            val xi = r[2 * i]; val yi = r[2 * i + 1]; val xj = r[2 * j]; val yj = r[2 * j + 1]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) c = !c
            j = i
        }
        return c
    }

    /** Gathers the trees round the map in the background when it has moved a fair way, and picks the full ones close by more often. */
    private fun ensureTrees(lat: Double, lon: Double, zoom: Double, bearing: Double = 0.0, tilt: Double = 0.0) {
        if (zoom < 14.2) return
        // (the decorations follow more closely: there are fewer of them)
        if (seasonSeen != Season.version || ((look.dress != 0) && LandmarkIndex.metres(lat, lon, lastDressLat, lastDressLon) > 50.0)) {
            seasonSeen = Season.version; lastDressLat = lat; lastDressLon = lon; seasonChanged()
        }
        if (LandmarkIndex.metres(lat, lon, lastTreeLat, lastTreeLon) >= TREE_STEP) {
            lastTreeLat = lat; lastTreeLon = lon; gatherSoon()
        } else {
            val m = treeMiddle(Cam(lat, lon, zoom, bearing, tilt))
            if (LandmarkIndex.metres(m[0], m[1], lastPickLat, lastPickLon) < FULL_STEP) return
            lastPickLat = m[0]; lastPickLon = m[1]
            treeWork.execute { try { pickFull() } catch (e: Throwable) { treeNote = "trees: ${e.javaClass.simpleName}" } }
        }
    }
    @Volatile private var lastPickLat = 999.0; @Volatile private var lastPickLon = 999.0

    /** Gathers the trees again, once for however many ask before it starts. */
    private fun gatherSoon() {
        if (treeAsk) return
        treeAsk = true
        treeWork.execute { treeAsk = false; cam?.let { c -> if (c.zoom >= 14.2) PerfStats.timed("trees (background)") { gatherTrees(c.lat, c.lon) } } }
    }

    /** The point the trees' distances count from: a little behind the map's middle when it is tilted, as the nearest trees are the biggest. */
    private fun treeMiddle(c: Cam): DoubleArray {
        val ahead = -50.0 * Math.min(1.0, Math.max(0.0, (c.tilt - 20.0) / 30.0)); val b = Math.toRadians(c.bearing)
        return doubleArrayOf(c.lat + Math.cos(b) * ahead / M_DEG, c.lon + Math.sin(b) * ahead / (111320.0 * Math.cos(Math.toRadians(c.lat))))
    }

    /** The spots for trees in woods and parks far off: latitude, longitude, how soon left out, and the spot's own number, for each. */
    private class FarSpots(val lat: Double, val lon: Double, val at: DoubleArray, val own: LongArray)
    @Volatile private var farSpots: FarSpots? = null
    private var farWhole = false; private var farWhen = 0L

    /**
     * The woods and parks far off, from the larger tiles the distant buildings are made from. Background thread (not the trees' own). Looked
     * at again after 700 m, or while some tile was missing. Only the few trees that show from that far are placed at all.
     */
    fun farGreens(lat: Double, lon: Double) {
        try {
            val was = farSpots; val now = android.os.SystemClock.elapsedRealtime()
            if (was != null && LandmarkIndex.metres(lat, lon, was.lat, was.lon) < 700.0 && (farWhole || now - farWhen < 10_000L)) return
            farWhen = now
            val r = TREE_FAR + 700.0
            val (parts, whole) = TileRoads.wide(farBuildings, lat, lon, r)
            farWhole = whole
            val list = parts.flatMap { it.areas }.map { green(it.rings, spacing(it.cls)) }
            val g = RoadGrid(lat, lon, r)
            for (p in parts) for (l in p.lines) { val c = clearOf(l.cls); var k = 0; while (k + 3 < l.pts.size) { g.add(l.pts[k], l.pts[k + 1], l.pts[k + 2], l.pts[k + 3], c); k += 2 } }
            val at = ArrayList<Double>(); val own = ArrayList<Long>()
            // (none that can't show from beyond where the exact ones end, less what the map may move before this is looked at again)
            val least = TREE_EXACT - TREE_SPARE - 100.0; val thinMost = (65536.0 * (TREE_ALL / least) * (TREE_ALL / least)).toInt()
            spread(list, lat, lon, r, g, thinMost) { la, lo, thin, key -> at += la; at += lo; at += thin.toDouble(); own += key }
            farSpots = FarSpots(lat, lon, at.toDoubleArray(), own.toLongArray())
            gatherSoon()
        } catch (e: Throwable) { treeNote = "far trees: ${e.javaClass.simpleName}" }
    }

    /** Woods close together; scrub a little apart; parks, gardens and greens mostly open lawn with trees dotted about. */
    private fun spacing(cls: String?): Double = when (cls) { "wood", "forest" -> 21.0; "scrub" -> 30.0; "cemetery" -> 42.0; else -> 38.0 }
    private fun green(rings: List<DoubleArray>, sp: Double): Green {
        val o = rings[0]; var w = 999.0; var so = 999.0; var e = -999.0; var no = -999.0
        var k = 0; while (k + 1 < o.size) { w = Math.min(w, o[k]); e = Math.max(e, o[k]); so = Math.min(so, o[k + 1]); no = Math.max(no, o[k + 1]); k += 2 }
        return Green(rings, sp, doubleArrayOf(w, so, e, no))
    }
    /** How far a trunk stays from the road's middle: half the road, plus a crown's width. */
    private fun clearOf(cls: String?): Double = when (cls) { "motorway" -> 12.0; "trunk" -> 10.0; "primary" -> 8.0; "secondary" -> 7.0; "tertiary" -> 6.5; "minor" -> 5.5; "rail" -> 5.0; else -> 4.5 }

    /**
     * Trees spread evenly over the woods and parks in [list] within [r] metres: on a fixed world grid (with a little wobble), so the same
     * spot always gets the same tree, and a wood cut across two map tiles isn't planted twice. Only those left out no sooner than [thinMost].
     */
    private fun spread(list: List<Green>, lat: Double, lon: Double, r: Double, rg: RoadGrid?, thinMost: Int, tree: (Double, Double, Int, Long) -> Unit) {
        val kx = 111320.0 * Math.cos(Math.toRadians(lat)); val dLat = r / M_DEG; val dLon = r / kx
        val kx0 = 111320.0 * Math.cos(Math.toRadians(Math.rint(lat)))
        val seen = HashSet<Long>()
        val w0 = lon - dLon; val e0 = lon + dLon; val s0 = lat - dLat; val n0 = lat + dLat
        for (g in list) {
            val bx = g.box
            val w = Math.max(bx[0], w0); val e = Math.min(bx[2], e0); val so = Math.max(bx[1], s0); val no = Math.min(bx[3], n0)
            if (w >= e || so >= no) continue
            val sLat = g.spacing / GRID_DEG; val sLon = g.spacing / kx0
            val i0 = Math.floor(so / sLat).toLong(); val i1 = Math.floor(no / sLat).toLong()
            val j0 = Math.floor(w / sLon).toLong(); val j1 = Math.floor(e / sLon).toLong()
            if ((i1 - i0 + 1) * (j1 - j0 + 1) > 400_000) continue
            val sk = Math.round(g.spacing).toLong()
            for (i in i0..i1) for (j in j0..j1) {
                var h = (i * 73856093L) xor (j * 19349663L) xor (sk * 83492791L)
                h *= -7046029254386353131L; h = h xor (h ushr 31)
                val thin = ((h ushr 40) and 0xFFFF).toInt()
                if (thin > thinMost) continue
                val jx = ((h and 0xFFFF).toDouble() / 0xFFFF - 0.5) * 0.7; val jy = (((h ushr 16) and 0xFFFF).toDouble() / 0xFFFF - 0.5) * 0.7
                val plat = (i + 0.5 + jy) * sLat; val plon = (j + 0.5 + jx) * sLon
                val x = (plon - lon) * kx; val y = (plat - lat) * M_DEG
                if (x * x + y * y > r * r || !inRingFlat(g.rings[0], plon, plat)) continue
                var hole = false
                for (k in 1 until g.rings.size) if (inRingFlat(g.rings[k], plon, plat)) { hole = true; break }
                if (hole) continue
                // (not on a road: the map's woods often run right across one)
                if (rg != null && rg.onRoad(plat, plon)) continue
                if (!seen.add((i shl 32) xor (j and 0xFFFFFFFFL) xor (sk shl 58))) continue
                tree(plat, plon, thin, h)
            }
        }
    }

    /** The trees drawn before, by their own numbers in order: any other has only just come in, and grows up. */
    private var knownTrees = LongArray(0)

    private fun gatherTrees(lat: Double, lon: Double) {
        try {
            val kx = 111320.0 * Math.cos(Math.toRadians(lat)); val ky = M_DEG
            fun dist(la: Double, lo: Double) = Math.hypot((lo - lon) * kx, (la - lat) * ky)
            val strictly = TREE_ALL; val most = TREE_FAR
            // each: distance, latitude, longitude, how soon left out, 1 for one people have mapped
            val cand = ArrayList<DoubleArray>()
            fun offer(la: Double, lo: Double, thin: Int, mapped: Boolean) {
                val d = dist(la, lo)
                // (a tree is kept as long as the map could come within its reach before the trees are gathered again)
                if (d - TREE_SPARE < TreeSpots.reach(thin, strictly, if (mapped) TREE_MAPPED_FAR else most) && !buildings.builtOn(la, lo)) cand += doubleArrayOf(d, la, lo, thin.toDouble(), if (mapped) 1.0 else 0.0)
            }
            // trees people have mapped one by one, or in rows. (A square still being fetched calls back when it arrives.)
            val areas = OsmScenery.around(context, lat - TREE_MAPPED / ky, lon - TREE_MAPPED / kx, lat + TREE_MAPPED / ky, lon + TREE_MAPPED / kx) { gatherSoon() }
            // (and those further off that are here already)
            val more = OsmScenery.stored(lat - TREE_MAPPED_FAR / ky, lon - TREE_MAPPED_FAR / kx, lat + TREE_MAPPED_FAR / ky, lon + TREE_MAPPED_FAR / kx).filter { m -> areas.none { it === m } }
            for (a in areas + more) {
                val t = a.spaced; var i = 0
                while (i + 1 < t.size) { offer(t[i], t[i + 1], TreeSpots.thinOf(t[i], t[i + 1]), true); i += 2 }
            }
            // (none of our own beside a mapped one: some parks have every tree mapped, and had ours among them as well)
            val by = (areas + more).filter { it.mapped > 0 }
            fun beside(la: Double, lo: Double) = by.any { it.near.any(la, lo, TreeSpots.ROOM) }
            // those in woods and parks: near by from the exact tiles, clear of every road, and beyond from the larger ones
            spread(greens, lat, lon, TREE_EXACT, roadGrid, 65535) { la, lo, thin, _ -> if (!beside(la, lo)) offer(la, lo, thin, false) }
            farSpots?.let { f -> for (i in f.own.indices) { val la = f.at[3 * i]; val lo = f.at[3 * i + 1]; if (dist(la, lo) > TREE_EXACT && !beside(la, lo)) offer(la, lo, f.at[3 * i + 2].toInt(), false) } }
            // never more than MAX_LIGHT: fewer and fewer further off, not all of the nearest and then none
            val places = DoubleArray(cand.size) { TreeSpots.place(cand[it][3].toInt(), cand[it][0], TREE_SPARE) }
            val all = TreeSpots.fit(places, strictly, MAX_LIGHT)
            val near = ArrayList<DoubleArray>(Math.min(cand.size, MAX_LIGHT))
            for (i in cand.indices) if (places[i] < all) near += cand[i]
            var n = near.size
            // each tree's shape, the same for the same spot every time: in woods and parks mostly round clumps and forked trees, with some
            // conifers and young trees; trees people have mapped (mostly along streets) mostly the tall street tree. Then grouped by
            // shape, so each shape is drawn in one go
            val kinds = IntArray(n); val sizes = DoubleArray(n); val shades = FloatArray(n); val rank = LongArray(n); val own = LongArray(n); val reach = DoubleArray(n)
            for (k in 0 until n) {
                val e = near[k]
                var h = java.lang.Double.doubleToLongBits(e[2] * 1000.0 + e[1]) * -4658895280553007687L
                h = h xor (h ushr 31)
                val u = ((h ushr 20) and 0xFFFF).toDouble() / 0xFFFF
                kinds[k] = if (e[4] > 0.5) (if (u < 0.6) 2 else if (u < 0.85) 1 else 0)
                    else if (u < 0.45) 0 else if (u < 0.72) 1 else if (u < 0.86) 3 else if (u < 0.94) 4 else 2
                // the same tree always gets the same size and shade
                var g = java.lang.Double.doubleToLongBits(e[1] * 1000.0 + e[2]) * -7046029254386353131L
                g = g xor (g ushr 29)
                sizes[k] = 0.78 + 0.5 * (((g ushr 11) and 0xFFFFF).toDouble() / 0xFFFFF); shades[k] = (((g ushr 33) and 0xFF).toFloat() + 0.5f) / 256f
                rank[k] = TreeSpots.rank(e[3].toInt(), g); own[k] = g
                reach[k] = Math.max(20.0, TreeSpots.reach(e[3].toInt(), all, if (e[4] > 0.5) TREE_MAPPED_FAR else most))
            }
            val xs = DoubleArray(n) { (near[it][2] - lon) * kx }; val ys = DoubleArray(n) { -(near[it][1] - lat) * ky }
            // no tree in a lamp post or in another tree
            val ls = street.lamps
            val lamps = DoubleArray(ls.size) { i -> when (i % 3) { 0 -> (ls[i + 1] - lon) * kx; 1 -> -(ls[i - 1] - lat) * ky; else -> ls[i] } }
            TreeSpots.settle(xs, ys, kinds, sizes, rank, lamps)
            val order = (0 until n).filter { kinds[it] >= 0 }.sortedWith(compareBy({ kinds[it] }, { near[it][0] }))
            n = order.size
            // (in season they wear lights out to a kilometre, or to as many trees as a slower device can light)
            val lit = if (DeviceClass.quick()) 1800 else if (DeviceClass.strong()) 900 else 400
            val byDist = order.map { near[it][0] }.sorted(); val litTo = if (n > lit) Math.min(1000.0, byDist[lit]) else 1000.0
            val counts = IntArray(TREE_KINDS); val litN = IntArray(TREE_KINDS)
            val known = knownTrees; val t = FloatArray(6 * n)
            val buf = ByteBuffer.allocateDirect(Math.max(16, n * 16)).order(ByteOrder.nativeOrder()).asFloatBuffer()
            for ((o, k) in order.withIndex()) {
                counts[kinds[k]]++; if (near[k][0] < litTo) litN[kinds[k]]++
                val fresh = java.util.Arrays.binarySearch(known, own[k]) < 0
                val size = (if (fresh) -sizes[k] else sizes[k]).toFloat(); val pack = Math.floor(reach[k] / 10.0).toFloat() + shades[k]
                buf.put(xs[k].toFloat()).put(ys[k].toFloat()).put(size).put(pack)
                t[6 * o] = xs[k].toFloat(); t[6 * o + 1] = ys[k].toFloat(); t[6 * o + 2] = size; t[6 * o + 3] = pack; t[6 * o + 4] = kinds[k].toFloat(); t[6 * o + 5] = reach[k].toFloat()
            }
            buf.position(0)
            knownTrees = LongArray(n) { own[order[it]] }.also { it.sort() }
            val set = Trees(lat, lon, buf, n, counts, litN, all.toFloat(), Math.max(60.0, litTo - TREE_STEP).toFloat(), android.os.SystemClock.uptimeMillis())
            treeSet = TreeSet(lat, lon, t, set)
            pickFull()
            val squares = (Math.floor((lat + TREE_MAPPED / ky) / 0.02) - Math.floor((lat - TREE_MAPPED / ky) / 0.02) + 1) * (Math.floor((lon + TREE_MAPPED / kx) / 0.02) - Math.floor((lon - TREE_MAPPED / kx) / 0.02) + 1)
            treeNote = "trees: $n of ${cand.size} (all within ${all.toInt()} m), ${fullTrees?.n ?: 0} full ones to ${fullTrees?.end?.toInt() ?: 0} m, from ${greens.size} green areas, ${farSpots?.own?.size ?: 0} far spots" +
                (if (areas.size < squares) " (mapped trees: ${areas.size} of ${squares.toInt()} areas so far)" else "")
            // (a square that failed to arrive is asked for again in a while, even if the map doesn't move)
            if (areas.size < squares && !retryPending) { retryPending = true; retry.postDelayed({ retryPending = false; gatherSoon() }, 70_000L) }
            gatherDress()
        } catch (e: Throwable) { treeNote = "trees: ${e.javaClass.simpleName}" }
    }

    /** Picks the trees close by, for the full shapes, from those gathered. Trees' thread only. */
    private fun pickFull() {
        val s = treeSet ?: return; val c = cam ?: return
        val m = treeMiddle(c); lastPickLat = m[0]; lastPickLon = m[1]
        val x = ((m[1] - s.lon) * 111320.0 * Math.cos(Math.toRadians(s.lat))).toFloat(); val y = (-(m[0] - s.lat) * M_DEG).toFloat()
        val t = s.t; val r = (TREE_SWAP * 1.25 + FULL_SPARE).toFloat()
        val got = ArrayList<Pair<Float, Int>>()
        for (i in 0 until t.size / 6) { val dx = t[6 * i] - x; val dy = t[6 * i + 1] - y; val d2 = dx * dx + dy * dy; if (d2 < r * r) got += Pair(d2, i) }
        got.sortBy { it.first }
        // (too many: the light ones take over nearer, so there is no edge where they run out)
        val out = if (got.size > MAX_FULL) Math.sqrt(got[MAX_FULL].first.toDouble()) else r.toDouble()
        val swap = ((out - FULL_SPARE) / 1.25).coerceIn(30.0, TREE_SWAP)
        val pick = got.take(MAX_FULL).map { it.second }.sorted()   // (they are in order of kind)
        val counts = IntArray(TREE_KINDS); val buf = ByteBuffer.allocateDirect(Math.max(16, pick.size * 16)).order(ByteOrder.nativeOrder()).asFloatBuffer()
        for (i in pick) { counts[t[6 * i + 4].toInt()]++; buf.put(t, 6 * i, 4) }
        buf.position(0)
        fullTrees = Trees(s.lat, s.lon, buf, pick.size, counts, counts, s.set.all, swap.toFloat(), s.set.born)
        lightTrees = s.set; treeN = s.set.n
        requestRender()
    }

    // ---- seasonal decorations (see [Season], [TreeDress]): on the trees nearest you, and outside a few houses ----
    /** The trees last gathered: for each, x, y (metres from there), size, reach and shade (see [TREE_GLSL]), kind, and reach in metres. Trees' thread only. */
    private class TreeSet(val lat: Double, val lon: Double, val t: FloatArray, val set: Trees)
    private var treeSet: TreeSet? = null
    @Volatile private var look = Season.Look()
    @Volatile private var seasonSeen = -1
    private var lastDressLat = 999.0; private var lastDressLon = 999.0
    /** What to draw: the shapes, where (x, y, size, shade or turn for each, by shape), how many of each shape, round where and how far out. */
    private class Dress(val shapes: Triple<FloatArray, ShortArray, IntArray>, val season: Int, val at: java.nio.FloatBuffer, val n: Int, val counts: IntArray, val lat: Double, val lon: Double, val reach: Float, val far: Triple<FloatArray, ShortArray, IntArray>)
    @Volatile private var dress: Dress? = null
    private var dressShapes: Triple<Int, Triple<FloatArray, ShortArray, IntArray>, Triple<FloatArray, ShortArray, IntArray>>? = null

    /** Looks again at what the season is. */
    fun seasonChanged() { treeWork.execute { try { seasonSeen = Season.version; gatherDress() } catch (e: Throwable) { treeNote = "season: ${e.javaClass.simpleName}" } } }
    @Volatile private var dressAsk = false
    /** (More houses have come: soon, once for all of them.) */
    private fun askDress() {
        if (dressAsk || (look.dress != Season.HALLOWEEN && look.dress != Season.EASTER)) return
        dressAsk = true; retry.postDelayed({ dressAsk = false; seasonChanged() }, 1500L)
    }

    @Volatile private var treesAskedFor = false
    /** (The same for the trees, which keep out of the buildings.) */
    private fun askTrees() {
        if (treesAskedFor) return
        treesAskedFor = true; retry.postDelayed({ treesAskedFor = false; gatherSoon() }, 1500L)
    }

    private fun gatherDress() {
        val c = cam ?: return
        val l = Season.now(c.lat); val was = look; look = l
        if (l.dress == Season.NONE) { dress = null; if (was != l) requestRender(); return }
        val both = dressShapes?.takeIf { it.first == l.dress } ?: Triple(l.dress, TreeDress.shapes(l.dress), TreeDress.far(l.dress)).also { dressShapes = it }; val shapes = both.second
        // round a point a little ahead when the map is tilted
        val f = 100.0 * Math.min(1.0, Math.max(0.0, (c.tilt - 20.0) / 30.0)); val b = Math.toRadians(c.bearing); val kx = 111320.0 * Math.cos(Math.toRadians(c.lat)); val ky = M_DEG
        val lat = c.lat + Math.cos(b) * f / ky; val lon = c.lon + Math.sin(b) * f / kx
        val strong = DeviceClass.strong(); val got = ArrayList<FloatArray>()   // x, y, size, shade, kind, distance
        treeSet?.let { s ->
            val ox = ((s.lon - lon) * kx).toFloat(); val oy = (-(s.lat - lat) * ky).toFloat(); val t = s.t
            for (i in 0 until t.size / 6) { val x = t[6 * i] + ox; val y = t[6 * i + 1] + oy; val d = Math.hypot(x.toDouble(), y.toDouble()).toFloat(); if (d < DRESS_FAR && d < t[6 * i + 5] * 0.8f) got += floatArrayOf(x, y, Math.abs(t[6 * i + 2]), t[6 * i + 3] - Math.floor(t[6 * i + 3].toDouble()).toFloat(), t[6 * i + 4], d) }
        }
        got.sortBy { it[5] }
        // (as many as come to so many triangles, so a slower unit has less to draw)
        var left = if (strong) 45_000 else 12_000; var k = 0
        while (k < got.size && k < 120 && left > 0) { left -= shapes.third[2 * got[k][4].toInt() + 1] / 3; k++ }
        val reach = if (k < got.size) got[k - 1][5] else DRESS_FAR
        val out = ArrayList(got.subList(0, k))
        if (shapes.third[2 * TreeDress.ITEM + 1] > 0) {
            val items = ArrayList<FloatArray>(); val roads = roadGrid
            fun add(la: Double, lo: Double, turn: Float) { val x = (lo - lon) * kx; val y = -(la - lat) * ky; val d = Math.hypot(x, y); if (d < DRESS_FAR) items += floatArrayOf(x.toFloat(), y.toFloat(), 1f, turn, TreeDress.ITEM.toFloat(), d.toFloat()) }
            // outside some houses, by the wall nearest the road
            if (roads != null) for (t in buildings.tiles.values) {
                val h = t.homes; val tkx = 111320.0 * Math.cos(Math.toRadians(t.lat))
                for (i in 0 until h.size / Homes.SIZE) {
                    // (eggs at fewer of them than pumpkins)
                    if (l.dress == Season.EASTER && i % 3 != 0) continue
                    val p = Homes.front(h, i) { x, y -> roads.gap(t.lat - y / ky, t.lon + x / tkx) } ?: continue
                    add(t.lat - p[1] / ky, t.lon + p[0] / tkx, p[2].toFloat())
                }
            }
            // and a few eggs in the grass of the parks
            if (l.dress == Season.EASTER) {
                val sLat = 85.0 / ky; val sLon = 85.0 / (111320.0 * Math.cos(Math.toRadians(Math.rint(lat)))); val seen = HashSet<Long>()
                for (g in greens) {
                    if (g.spacing < 35.0) continue
                    val i0 = Math.floor(Math.max(g.box[1], lat - DRESS_FAR / ky) / sLat).toLong(); val i1 = Math.floor(Math.min(g.box[3], lat + DRESS_FAR / ky) / sLat).toLong()
                    val j0 = Math.floor(Math.max(g.box[0], lon - DRESS_FAR / kx) / sLon).toLong(); val j1 = Math.floor(Math.min(g.box[2], lon + DRESS_FAR / kx) / sLon).toLong()
                    for (i in i0..i1) for (j in j0..j1) {
                        var h = ((i * 73856093L) xor (j * 19349663L)) * -7046029254386353131L; h = h xor (h ushr 31)
                        if (h and 1L == 0L) continue
                        val la = (i + 0.2 + 0.6 * ((h ushr 8) and 255) / 255.0) * sLat; val lo = (j + 0.2 + 0.6 * ((h ushr 16) and 255) / 255.0) * sLon
                        if (!inRingFlat(g.rings[0], lo, la) || (1 until g.rings.size).any { inRingFlat(g.rings[it], lo, la) } || roads?.onRoad(la, lo) == true || !seen.add((i shl 32) xor (j and 0xFFFFFFFFL))) continue
                        add(la, lo, ((h ushr 24) and 255) / 40f)
                    }
                }
            }
            items.sortBy { it[5] }; out += items.take(if (strong) 30 else 15)
        }
        out.sortBy { it[4] }
        val counts = IntArray(TreeDress.SHAPES); val buf = ByteBuffer.allocateDirect(Math.max(16, out.size * 16)).order(ByteOrder.nativeOrder()).asFloatBuffer()
        for (t in out) { counts[t[4].toInt()]++; buf.put(t, 0, 4) }
        buf.position(0); dress = Dress(shapes, l.dress, buf, out.size, counts, lat, lon, reach, both.third); requestRender()
    }

    // the map's buildings in view, as hiding shapes for the trees (looked up by the map when it stops, see [setAreaOccluders])
    @Volatile private var areaOcc: ByteBuffer? = null
    @Volatile private var areaOccN = 0
    @Volatile private var areaOccVer = 0
    @Volatile private var areaLat = 0.0; @Volatile private var areaLon = 0.0
    private var areaVbo = 0; private var areaVboVer = -1

    /** The map's building blocks in view (from the map, when it stops), as walls and roofs for the depth buffer, so buildings in front hide trees. */
    fun setAreaOccluders(lat: Double, lon: Double, zoom: Double, feats: List<Feature>) {
        loader.execute {
            try {
                // the landmarks in range, with their outlines: a building block that is a landmark's own must not hide it
                val own = ArrayList<Pair<Model, DoubleArray>>()   // model, outline box (west, south, east, north)
                val idx = LandmarkIndex.get(context).associateBy { it.id }
                val outlines = HashMap<String, JSONArray?>()
                for (m in models) {
                    if (LandmarkIndex.metres(lat, lon, m.lat, m.lon) > AREA_RANGE + 400.0) continue
                    val fp = idx[m.id]?.footprint
                    outlines[m.id] = fp
                    var w = m.lon - 0.0003; var so = m.lat - 0.0002; var e = m.lon + 0.0003; var no = m.lat + 0.0002
                    if (fp != null) for (k in 0 until fp.length()) { val r = fp.optJSONArray(k) ?: continue
                        for (i in 0 until r.length()) { val q = r.optJSONArray(i) ?: continue; w = Math.min(w, q.optDouble(0)); e = Math.max(e, q.optDouble(0)); so = Math.min(so, q.optDouble(1)); no = Math.max(no, q.optDouble(1)) } }
                    own.add(Pair(m, doubleArrayOf(w, so, e, no)))
                }
                fun inRing(r: JSONArray, lon0: Double, lat0: Double): Boolean {
                    var c = false; var j = r.length() - 1
                    for (i in 0 until r.length()) {
                        val a = r.getJSONArray(i); val b = r.getJSONArray(j)
                        if ((a.getDouble(1) > lat0) != (b.getDouble(1) > lat0) &&
                            lon0 < (b.getDouble(0) - a.getDouble(0)) * (lat0 - a.getDouble(1)) / (b.getDouble(1) - a.getDouble(1)) + a.getDouble(0)) c = !c
                        j = i
                    }
                    return c
                }
                val (buf, n) = occBuffer(lat, lon, 20.0, feats, AREA_Q, AREA_RANGE, AREA_MAX) { ring ->
                    var mine = false
                    for ((m, box) in own) {
                        if (ring.none { it.longitude() >= box[0] && it.longitude() <= box[2] && it.latitude() >= box[1] && it.latitude() <= box[3] } &&
                            !ringHas(ring, m.lon, m.lat)) continue
                        if (ringHas(ring, m.lon, m.lat)) { mine = true; break }
                        // the block's middle on the landmark (its outline, or the model's own ground box when it has one)
                        var cx = 0.0; var cy = 0.0
                        for (p in ring) { cx += p.longitude(); cy += p.latitude() }
                        cx /= ring.size; cy /= ring.size
                        val fp0 = outlines[m.id]
                        if (fp0 != null && (0 until fp0.length()).any { k -> fp0.optJSONArray(k)?.let { inRing(it, cx, cy) } == true }) { mine = true; break }
                        if (m.rx > 0f) {
                            val kx = 111320.0 * Math.cos(Math.toRadians(m.lat))
                            val ex = (cx - m.lon) * kx - m.bx; val ny = -(cy - m.lat) * M_DEG - m.by
                            if (Math.abs(ex) < m.rx + 3f && Math.abs(ny) < m.ry + 3f) { mine = true; break }
                        }
                        val fp = outlines[m.id]
                        if (fp != null && ring.any { p -> (0 until fp.length()).any { k -> fp.optJSONArray(k)?.let { inRing(it, p.longitude(), p.latitude()) } == true } }) { mine = true; break }
                    }
                    mine
                }
                areaLat = lat; areaLon = lon; areaOcc = buf; areaOccN = n; areaOccVer++
                requestRender()
            } catch (e: Throwable) { treeNote = "tree hiding: ${e.javaClass.simpleName}" }
        }
    }

    private fun ringHas(ring: List<org.maplibre.geojson.Point>, lon: Double, lat: Double): Boolean {
        var c = false; var j = ring.size - 1
        for (i in ring.indices) {
            val a = ring[i]; val b = ring[j]
            if ((a.latitude() > lat) != (b.latitude() > lat) &&
                lon < (b.longitude() - a.longitude()) * (lat - a.latitude()) / (b.latitude() - a.latitude()) + a.longitude()) c = !c
            j = i
        }
        return c
    }

    // ---- the map's own buildings as hiding shapes ----

    class OccTarget(val id: String, val lat: Double, val lon: Double)

    /** Landmarks that are drawn now and near the map's centre (nearest first), for the map to look up the buildings around ([onlyMissing]: only those without any yet). */
    fun occlusionTargets(lat: Double, lon: Double, max: Int, onlyMissing: Boolean): List<OccTarget> {
        val l = ArrayList<Pair<Double, Model>>()
        for (m in models) {
            if (m.data == null || (onlyMissing && m.occ != null)) continue
            val d = LandmarkIndex.metres(lat, lon, m.lat, m.lon)
            if (d < 2500.0) l.add(Pair(d, m))
        }
        l.sortBy { it.first }
        return l.take(max).map { OccTarget(it.second.id, it.second.lat, it.second.lon) }
    }

    private val occOrder = ArrayList<Model>()   // (loader thread only) oldest first

    /**
     * The map's building blocks around landmark [id] (the rendered features of its building layer, from the map), as simple walls and roofs for the
     * depth buffer. Heights follow the map's own rule at [zoom] (rising out of the ground between zoom 14.1 and 15.1). Built in the background.
     */
    fun setOccluders(id: String, zoom: Double, feats: List<Feature>) {
        loader.execute {
            try {
                val m = models.firstOrNull { it.id == id } ?: return@execute
                val t = Math.min(1.0, Math.max(0.0, zoom - 14.1))
                // the landmark's own outline: a building block that overlaps it is the landmark's own building (hidden in the map, or about to be),
                // so it must not become a hiding shape (it would cut the landmark itself)
                val own = LandmarkIndex.get(context).firstOrNull { it.id == id }?.footprint
                fun insideOwn(lon: Double, lat: Double): Boolean {
                    if (own == null) return false
                    for (k in 0 until own.length()) {
                        val r = own.optJSONArray(k) ?: continue
                        var c = false; var j = r.length() - 1
                        for (i in 0 until r.length()) {
                            val a = r.getJSONArray(i); val b = r.getJSONArray(j)
                            if ((a.getDouble(1) > lat) != (b.getDouble(1) > lat) &&
                                lon < (b.getDouble(0) - a.getDouble(0)) * (lat - a.getDouble(1)) / (b.getDouble(1) - a.getDouble(1)) + a.getDouble(0)) c = !c
                            j = i
                        }
                        if (c) return true
                    }
                    return false
                }
                fun ringInside(ring: List<org.maplibre.geojson.Point>, lon: Double, lat: Double): Boolean {
                    var c = false; var j = ring.size - 1
                    for (i in ring.indices) {
                        val a = ring[i]; val b = ring[j]
                        if ((a.latitude() > lat) != (b.latitude() > lat) &&
                            lon < (b.longitude() - a.longitude()) * (lat - a.latitude()) / (b.latitude() - a.latitude()) + a.longitude()) c = !c
                        j = i
                    }
                    return c
                }
                val (buf, verts) = occBuffer(m.lat, m.lon, zoom, feats, OCC_Q, OCC_RANGE, OCC_MAX) { r -> ringInside(r, m.lon, m.lat) || r.any { insideOwn(it.longitude(), it.latitude()) } }
                m.occ = if (verts > 0) buf else null; m.occN = verts; m.occVer++
                occOrder.remove(m); occOrder.add(m)
                while (occOrder.size > OCC_KEEP) { val old = occOrder.removeAt(0); old.occ = null; old.occN = 0; old.occVer++ }
                requestRender()
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "occluders: ${e.javaClass.simpleName}" }
        }
    }

    /** Simple walls and roofs (for the depth buffer only) of the map's building blocks [feats] around [alat], [alon], within [range] metres, nearest first, at most [max]. */
    private fun occBuffer(alat: Double, alon: Double, zoom: Double, feats: List<Feature>, q: Float, range: Double, max: Int, skip: (List<org.maplibre.geojson.Point>) -> Boolean): Pair<ByteBuffer?, Int> {
        val t = Math.min(1.0, Math.max(0.0, zoom - 14.1))
        val kx = 111320.0 * Math.cos(Math.toRadians(alat)); val ky = M_DEG
        val out = java.io.ByteArrayOutputStream()
        val rec = ByteBuffer.allocate(12).order(ByteOrder.nativeOrder())
        var verts = 0; var buildings = 0
        fun v(x: Double, y: Double, z: Double) {
            rec.clear()
            rec.putShort(Math.round(x / q).coerceIn(-32767L, 32767L).toInt().toShort())
            rec.putShort(Math.round(y / q).coerceIn(-32767L, 32767L).toInt().toShort())
            rec.putShort(Math.round(z / q).coerceIn(-32767L, 32767L).toInt().toShort())
            rec.put(0.toByte()).put(0.toByte()).put(127.toByte()).put(200.toByte()).put(200.toByte()).put(200.toByte())
            out.write(rec.array(), 0, 12); verts++
        }
        fun building(ring: List<org.maplibre.geojson.Point>, base: Double, top: Double) {
            val n0 = ring.size - (if (ring.size > 1 && ring.first().longitude() == ring.last().longitude() && ring.first().latitude() == ring.last().latitude()) 1 else 0)
            if (n0 < 3 || n0 > 150) return
            val px = DoubleArray(n0) { (ring[it].longitude() - alon) * kx }
            val py = DoubleArray(n0) { -(ring[it].latitude() - alat) * ky }
            if (px.any { Math.abs(it) > range } || py.any { Math.abs(it) > range }) return
            for (i in 0 until n0) {
                val j = (i + 1) % n0
                v(px[i], py[i], base); v(px[j], py[j], base); v(px[j], py[j], top)
                v(px[i], py[i], base); v(px[j], py[j], top); v(px[i], py[i], top)
            }
            val tri = triangulate(px, py)
            var k = 0
            while (k + 2 < tri.size) { v(px[tri[k]], py[tri[k]], top); v(px[tri[k + 1]], py[tri[k + 1]], top); v(px[tri[k + 2]], py[tri[k + 2]], top); k += 3 }
            buildings++
        }
        // nearest first, so the cap keeps the ones that matter
        val items = ArrayList<Triple<Double, List<org.maplibre.geojson.Point>, Pair<Double, Double>>>()
        val dup = HashSet<Long>()
        for (f in feats) {
            val h0 = f.getNumberProperty("render_height")?.toDouble() ?: 5.0
            val base = f.getNumberProperty("render_min_height")?.toDouble() ?: 0.0
            val hh = if (h0 >= 4.5 && h0 <= 6.5 && base == 0.0) 9.0 else h0
            val top = Math.max(base, hh * t)
            if (top <= 0.5) continue
            val rings = ArrayList<List<org.maplibre.geojson.Point>>()
            when (val g = f.geometry()) {
                is Polygon -> g.coordinates().firstOrNull()?.let { rings.add(it) }
                is MultiPolygon -> for (poly in g.coordinates()) poly.firstOrNull()?.let { rings.add(it) }
                else -> {}
            }
            for (r in rings) {
                if (r.isEmpty()) continue
                // (the same building comes from more than one map tile: once is enough)
                if (!dup.add(Math.round(r[0].latitude() * 2e5) * 31 + Math.round(r[0].longitude() * 2e5) * 1000003 + r.size)) continue
                if (skip(r)) continue
                val d = LandmarkIndex.metres(alat, alon, r[0].latitude(), r[0].longitude())
                items.add(Triple(d, r, Pair(base, top)))
            }
        }
        items.sortBy { it.first }
        for (e in items) { if (buildings >= max) break; building(e.second, e.third.first, e.third.second) }
        val bytes = out.toByteArray()
        val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()); buf.put(bytes); buf.position(0)
        return Pair(if (verts > 0) buf else null, verts)
    }

    /** Ear-clipping: the triangles (as index triples) that fill a simple outline. Roofs of big or odd outlines may be rough; they only hide things. */
    private fun triangulate(px: DoubleArray, py: DoubleArray): IntArray {
        val n = px.size
        if (n < 3) return IntArray(0)
        var area = 0.0
        for (i in 0 until n) { val j = (i + 1) % n; area += px[i] * py[j] - px[j] * py[i] }
        val idx = ArrayList<Int>(n)
        if (area > 0) for (i in 0 until n) idx.add(i) else for (i in n - 1 downTo 0) idx.add(i)
        val res = ArrayList<Int>((n - 2) * 3)
        fun inTri(x: Double, y: Double, a: Int, b: Int, c: Int): Boolean {
            val d1 = (x - px[b]) * (py[a] - py[b]) - (px[a] - px[b]) * (y - py[b])
            val d2 = (x - px[c]) * (py[b] - py[c]) - (px[b] - px[c]) * (y - py[c])
            val d3 = (x - px[a]) * (py[c] - py[a]) - (px[c] - px[a]) * (y - py[a])
            return !((d1 < 0 || d2 < 0 || d3 < 0) && (d1 > 0 || d2 > 0 || d3 > 0))
        }
        var guard = 0
        while (idx.size > 3 && guard++ < n * n) {
            var clipped = false
            for (k in 0 until idx.size) {
                val a = idx[(k + idx.size - 1) % idx.size]; val b = idx[k]; val c = idx[(k + 1) % idx.size]
                val cross = (px[b] - px[a]) * (py[c] - py[a]) - (py[b] - py[a]) * (px[c] - px[a])
                // (the list was put in counter-clockwise order above, so a corner that can be cut off turns the same way)
                if (cross <= 1e-9) continue
                var inside = false
                for (q in idx) { if (q == a || q == b || q == c) continue; if (inTri(px[q], py[q], a, b, c)) { inside = true; break } }
                if (inside) continue
                res.add(a); res.add(b); res.add(c); idx.removeAt(k); clipped = true; break
            }
            if (!clipped) break
        }
        if (idx.size >= 3) { for (k in 1 until idx.size - 1) { res.add(idx[0]); res.add(idx[k]); res.add(idx[k + 1]) } }   // (what's left: a fan)
        return res.toIntArray()
    }

    /** How many landmarks are in memory right now (for the status line). */
    fun loadedCount(): Int = models.count { it.data != null || it.far != null }

    // ---- drawing: called by MapLibre on its own drawing thread, inside its frame (through the native bridge) ----

    private var prog = 0; private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var uMvp = 0; private var uQ = 0; private var uTop = 0; private var uTint = 0; private var uNight = 0; private var uLight = 0; private var uAlpha = 0
    private val vp = FloatArray(16); private val mv = FloatArray(16); private val tmp = FloatArray(16); private val tv = FloatArray(4); private val tc = FloatArray(4)
    private val P = DoubleArray(16); private val M = DoubleArray(16)
    // (MapLibre's own projection is used once it has been checked against ours; until then, and if it never checks out, ours is used)
    private var useMap = false; private var zMetres = true; private var agreed = 0

    private var tProg = 0; private var tPos = 0; private var tNrm = 0; private var tCol = 0; private var tInst = 0
    private var tMvp = 0; private var tLight = 0; private var tNight = 0; private var tAlpha = 0
    // (the shapes' corners and triangles and the trees' places: the full ones', then the light ones')
    private val treeGl = IntArray(6)
    // soft shadows on the ground under each landmark and tree (a dark, blurred patch, as Mapbox has: it makes them sit on the ground)
    private var sProg = 0; private var sCorner = 0; private var sInst = 0; private var sMvp = 0; private var sMode = 0; private var sBox = 0; private var sStrength = 0
    private var shadowVbo = 0
    private val svs = """
        precision highp float;
        uniform mat4 u_mvp; uniform float u_mode; uniform vec4 u_box; uniform vec2 u_me; uniform vec4 u_lod;
        $TREE_GLSL
        attribute vec2 a_corner; attribute vec4 a_inst;
        varying vec2 v_c;
        void main() {
          // (a tree's own patch: gone by the time the tree is far off)
          vec4 b = u_mode > 0.5 ? vec4(a_inst.xy, vec2(3.8 * treeSize(a_inst, u_me, u_lod).x * (1.0 - smoothstep(600.0, 900.0, distance(a_inst.xy, u_me))))) : u_box;
          v_c = a_corner;
          gl_Position = u_mvp * vec4(b.xy + a_corner * b.zw, 0.0, 1.0);
        }""".trimIndent()
    private val sfs = """
        precision mediump float;
        uniform float u_strength;
        varying vec2 v_c;
        void main() {
          float a = (1.0 - smoothstep(0.15, 1.0, length(v_c))) * u_strength;
          gl_FragColor = vec4(0.0, 0.0, 0.0, a);
        }""".trimIndent()
    private var uEdge = 0; private var lineW = 0f
    private var uGk = 0; private var uHaze = 0; private var uFog = 0; private var tHaze = 0; private var tFog = 0
    private var uSun = 0; private var uShade = 0; private var tSun = 0; private var tShade = 0; private var bSun = 0; private var bShade = 0
    private var uWarm = 0; private var uShm = 0; private var uShTex = 0; private var uShs = 0; private var uShTx = 0; private var uShB = 0
    private var bShm = 0; private var bShTex = 0; private var bShs = 0; private var bShTx = 0; private var bShB = 0
    private var bPal = 0; private var bWin = 0; private var bWinK = 0; private var bWinD = 0; private var bGk = 0; private var bWarm = 0; private var bEdge = -1
    /** The building colours ([BuildingMesh.PALETTE]) as the shader takes them. */
    private val palRgb = FloatArray(48).also { a -> for (i in 0 until 16) { val c = BuildingMesh.PALETTE[i]; a[3 * i] = (c shr 16 and 255) / 255f; a[3 * i + 1] = (c shr 8 and 255) / 255f; a[3 * i + 2] = (c and 255) / 255f } }

    private val tvs = """
        precision highp float;
        uniform mat4 u_mvp; uniform vec3 u_light;
        // the season: 0 the trees themselves, 1 what they wear, 2 what stands on its own, 3 what those further off wear (u_px: how big, in
        // metres for each unit away, a light must be to show); the leaves (1 autumn, 2 blossom), the snow; and
        // where you are, how far out there are decorations
        uniform float u_part; uniform float u_leaves; uniform float u_snow; uniform vec3 u_near; uniform float u_px; uniform vec4 u_lod;
        $TREE_GLSL
        attribute vec3 a_pos; attribute vec3 a_nrm; attribute vec3 a_col; attribute vec4 a_inst;
        varying vec3 v_c; varying float v_l; varying float v_w; varying float v_g;
        void main() {
          v_g = 0.0;
          if (u_part > 0.5) {
            // (they shrink into the tree towards the edge, so none pops up)
            vec3 q = a_pos; vec3 n = a_nrm;
            if (u_part > 1.5 && u_part < 2.5) { float cs = cos(a_inst.w); float sn = sin(a_inst.w); q.xy = vec2(q.x * cs - q.y * sn, q.x * sn + q.y * cs); n.xy = vec2(n.x * cs - n.y * sn, n.x * sn + n.y * cs); }
            float off = smoothstep(u_near.z * 0.72, u_near.z * 0.9, length(a_inst.xy - u_near.xy));
            // (the light ones are all there before the full ones start to go; light on the ground is always just one of
            // the two, which look alike: both at once would fight over the same spot)
            float lit = step(3.9, a_col.r); float far = step(2.5, u_part);
            float big = a_inst.z * mix(mix(1.0 - off, smoothstep(u_near.z * 0.58, u_near.z * 0.74, length(a_inst.xy - u_near.xy)), far), abs(step(0.5, off) - 1.0 + far), (u_part > 1.5 && u_part < 2.5) ? 0.0 : lit);
            // (those on the trees further off grow, widen and end with their tree)
            vec2 ts = vec2(1.0);
            if (u_part > 2.5) { ts = treeSize(a_inst, u_near.xy, u_lod) / abs(a_inst.z); big = abs(big) * (1.0 - smoothstep(u_lod.y * 0.75, u_lod.y, length(a_inst.xy - u_near.xy))); }
            q *= big; q *= vec3(ts.x, ts.x, ts.y);
            if (u_part < 1.5 || u_part > 2.5) q.z *= 0.88 + 0.3 * fract(a_inst.w * 7.0);
            // (a far light's corners are at its middle: out from there, wider the further off it is)
            if (u_part > 2.5 && a_col.r > 1.9 && a_col.r < 3.9) {
              float w = (u_mvp * vec4(a_inst.xy, 0.0, 1.0)).w;
              q += n * big * min(ts.y, 1.0) * clamp(u_px * w / (length(n) * abs(a_inst.z)), 1.0, u_lod.x > 2.5 ? 7.0 : 3.0); n = vec3(0.0, 0.0, 1.0);
            }
            gl_Position = u_mvp * vec4(q + vec3(a_inst.xy, 0.0), 1.0);
            v_w = gl_Position.w;
            v_g = step(1.9, a_col.r) + step(3.9, a_col.r);
            v_c = a_col - 2.0 * v_g;
            v_l = 0.66 + 0.42 * max(dot(normalize(n + vec3(0.0, 0.0, 0.0001)), u_light), 0.0);
            return;
          }
          // each tree a little different: taller or rounder, and a yellower or bluer green
          vec2 ts = treeSize(a_inst, u_near.xy, u_lod); float sh = fract(a_inst.w);
          vec3 p = a_pos * vec3(ts.x, ts.x, ts.y);
          p.z *= 0.88 + 0.3 * fract(sh * 7.0);
          // (a widened one stands for a clump: its crown comes down to the ground)
          p.z = max(p.z - 6.0 * clamp(ts.x / max(ts.y, 0.0001) - 1.0, 0.0, 0.45) * ts.y, 0.0);
          gl_Position = u_mvp * vec4(p + vec3(a_inst.xy, 0.0), 1.0);
          v_w = gl_Position.w;
          float d = max(dot(normalize(a_nrm + vec3(0.0, 0.0, 0.0001)), u_light), 0.0);
          v_l = 0.66 + 0.42 * d;
          v_c = a_col * mix(vec3(1.07, 1.03, 0.82), vec3(0.88, 0.98, 1.06), sh);
          float leaf = step(a_col.r * 1.05, a_col.g); float br = a_col.g / 0.8;
          if (u_leaves > 1.5) { if (sh < 0.8) v_c = mix(v_c, (sh < 0.5 ? vec3(0.97, 0.70, 0.79) : vec3(0.98, 0.90, 0.92)) * (br * 0.55 + 0.5), leaf * 0.92); }
          else if (u_leaves > 0.5) v_c = mix(v_c, (sh < 0.33 ? vec3(0.98, 0.65, 0.21) : sh < 0.66 ? vec3(0.90, 0.44, 0.17) : vec3(0.76, 0.28, 0.18)) * br, leaf * 0.92);
          v_c = mix(v_c, vec3(0.93, 0.96, 1.0), leaf * smoothstep(0.25, 0.75, normalize(a_nrm + vec3(0.0, 0.0, 0.0001)).z) * u_snow);
        }""".trimIndent()
    private val tfs = """
        precision mediump float;
        uniform float u_night; uniform float u_alpha; uniform vec3 u_haze; uniform vec3 u_fog; uniform vec3 u_sun; uniform vec3 u_shade;
        varying vec3 v_c; varying float v_l; varying float v_w; varying float v_g;
        void main() {
          // (light on the ground: added to what is there)
          if (v_g > 1.5) { gl_FragColor = vec4(v_c * u_night * u_alpha * (1.0 - smoothstep(u_fog.x, u_fog.y, v_w) * u_fog.z), 0.0); return; }
          vec3 col = v_c * v_l;
          // by day a lighter, softer green, as Mapbox's trees are
          col = mix(col * 1.1 + vec3(0.08, 0.08, 0.03), col, u_night);
          // at night: dark, a little blue, like the map's night colours
          // (darker than they were: Mapbox's night trees are deep blue-green shapes, ours glowed bright green against them)
          col = mix(col, col * vec3(0.30, 0.36, 0.46), u_night);
          col *= mix(u_shade, u_sun, clamp((v_l - 0.66) / 0.42, 0.0, 1.0));
          if (v_g > 0.5) col = min(v_c * (1.0 + 0.35 * u_night), 1.0);
          col = mix(col, u_haze, smoothstep(u_fog.x, u_fog.y, v_w) * u_fog.z);
          gl_FragColor = vec4(clamp(col, 0.0, 1.0) * u_alpha, u_alpha);
        }""".trimIndent()
    private var tPart = 0; private var tLeaves = 0; private var tSnow = 0; private var tNear = 0; private var tLod = 0; private var sMe = 0; private var sLod = 0; private var dtMe = 0; private var dtLod = 0
    // (the decorations on the graphics chip: corners, triangles, places, and the light ones' corners and triangles; which season's shapes they are, and which set of places)
    private val dressGl = IntArray(5); private var dressGlSeason = 0; private var farRanges = IntArray(0); private var tPx = 0; private var dressOn: Dress? = null

    // our own 3D buildings: lit exactly as MapLibre lights its own (the same sun and strength, the same colours by height and the same
    // darkening towards the foot of tall walls), with a soft shade along the foot of every wall, as Mapbox's buildings have
    @Volatile private var bNote = ""
    @Volatile private var bDrawnLast = 0
    private fun freeTiny(m: Model) {
        if (m.tinyVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.tinyVbo), 0); m.tinyVbo = 0 }
        m.tiny = null; m.tinyCount = 0
    }
    private fun freeTile(t: BuildingTiles.Tile) {
        shNewTiles = true
        for (g in t.gl) GLES20.glDeleteBuffers(2, intArrayOf(g[0], g[1]), 0)
        t.gl.clear(); t.blocks.clear(); t.bytes = 0
    }
    private var rCorners = 0   // (the landmarks' corners drawn in the last frame, for the status box)
    private var bSee = -1; private var bEye = -1; private var bPast = -1
    private var bProg = 0; private var bPos = 0; private var bNrm = 0; private var bExt = 0; private var bMvp = 0; private var bQ = 0; private var bLight = 0; private var bNight = 0; private var bCol = 0; private var bPass = 0; private var bHaze = 0; private var bFog = 0
    private val bvs = """
        precision highp float;
        uniform mat4 u_mvp; uniform float u_q; uniform vec3 u_light; uniform float u_night; uniform vec3 u_cols[4]; uniform float u_pass; uniform vec3 u_sun; uniform vec3 u_shade;
        uniform mat4 u_shm; uniform vec3 u_pal[16]; uniform float u_warm; uniform mat4 u_aom;
        // how see-through: every building (Settings), or the one being drawn; [u_past] 1 for that one, seen from [u_eye]
        uniform float u_see; uniform float u_past; uniform vec3 u_eye;
        attribute vec3 a_pos; attribute vec3 a_nrm; attribute vec3 a_ext;
        varying vec2 v_ao; varying float v_see;
        varying vec3 v_col; varying float v_z; varying float v_wall; varying float v_out; varying vec2 v_xy; varying float v_w;
        varying vec3 v_cs; varying vec4 v_sh; varying vec4 v_win;
        // a wall's or roof's colour for how much of the light reaches it (l: 0 turned away, 1 facing it)
        vec3 litFor(vec3 c, float l, float I, float lum, float wall, float ey) {
          float dir = mix(1.0 - I, max(1.0 - lum + I, 1.0), l);
          if (wall > 0.5) dir = min(dir, mix(mix(0.89, 0.72, u_night), mix(0.97, 0.9, u_night), l));
          if (wall > 0.5) dir *= clamp(ey, mix(0.7, 0.98, 1.0 - I), 1.0);
          // (roofs a touch brighter, and walls turned from the sun a little cooler and bluer, as Mapbox's buildings are by day)
          vec3 col = clamp(c * dir, 0.0, 1.0);
          col = mix(col, col * vec3(0.96, 0.97, 1.02), (1.0 - l) * wall * (1.0 - u_night));
          // the light's colour (dawn, dusk, moonlight): warm on the lit sides, cooler and darker on the sides turned away
          // (at dusk the buildings, and only they, a little lighter and rosier, as Mapbox's are; the shade lifted less than the lit
          // sides, so shadows stay clear)
          // (as Mapbox's at dusk: roofs a cool grey-mauve, walls lit by the low sun a warm rose-tan, those turned away a soft lavender)
          vec3 dusk = mix(vec3(1.0), mix(vec3(1.28, 1.28, 1.30), mix(vec3(1.06, 1.04, 1.08), vec3(1.24, 1.11, 1.00), l), wall), u_warm);
          // at dusk, as Mapbox's: walls clearly lighter than the roofs (most of all those facing the light), roofs a little darker, so a
          // building's top and sides stand apart; at night only a touch (Mapbox's night walls are barely lighter than its roofs)
          float dz = u_warm * u_night; float nt = (1.0 - u_warm) * u_night;
          // (at night, as Mapbox's, measured: moonlit roofs lighter than the walls, which are darker the more they're turned from the
          // moon; half as bright again was too much)
          float face = wall > 0.5 ? 1.0 + dz * (0.18 + 0.22 * l) + nt * (0.10 + 0.10 * l) : 1.0 - dz * 0.09 + nt * 0.32;
          return clamp(col * mix(u_shade, u_sun, l) * dusk * face, 0.0, 1.0);
        }
        void main() {
          vec3 p = a_pos * u_q;
          gl_Position = u_mvp * vec4(p, 1.0);
          v_w = gl_Position.w;
          // (the roof-edge lines a hair nearer than the roof, so they aren't lost in it)
          if (u_pass < -0.5) gl_Position.z -= 0.0006 * gl_Position.w;
          v_xy = p.xy;
          // (the far sides of a see-through building left out, so its insides don't show)
          v_see = u_past > 0.5 && dot(a_nrm, u_eye - p) < 0.0 ? 1.0 : u_see;
          float h = a_ext.x * 150.0;
          vec3 c = h < 20.0 ? mix(u_cols[0], u_cols[1], h / 20.0) : (h < 60.0 ? mix(u_cols[1], u_cols[2], (h - 20.0) / 40.0) : mix(u_cols[2], u_cols[3], (h - 60.0) / 90.0));
          // the building's own colour (from the map data, or guessed from its size; 0: none): its hue, at a brightness between its own
          // and the map's, so the look of each time of day is kept (and a little less of it at night)
          float tv = floor(a_ext.z * 255.0 + 0.5);
          float idx = floor(tv / 16.0 + 0.01);
          if (idx > 0.5) {
            vec3 pc = u_pal[int(idx)];
            float lb = dot(c, vec3(0.2126, 0.7152, 0.0722)); float lp = max(dot(pc, vec3(0.2126, 0.7152, 0.0722)), 0.01);
            c = mix(c, clamp(pc * (mix(lp, lb, 0.6) / lp), 0.0, 1.0), mix(0.8, 0.6, u_night));
          }
          // (each building a shade lighter or darker, so a street isn't one flat colour)
          // (by day from a slightly deeper sand to a slightly lighter cream, never towards grey)
          float own = (tv - idx * 16.0) / 15.0;
          c *= mix(mix(vec3(0.935, 0.920, 0.895), vec3(1.02), own), vec3(1.0 + (own - 0.5) * 0.12), u_night);
          // (for its windows: the wall's direction, the building's height, and how many of its windows are lit, its own share)
          v_win = vec4(a_nrm.xy, h, pow(fract(sin(tv * 12.9898 + floor(h) * 0.731) * 43758.5453), 1.3));
          // (15: a tank or silo, no windows)
          if (tv - idx * 16.0 > 14.5) v_win.z = 0.0;
          float I = mix(0.1, 0.4, u_night);
          float l = clamp(dot(a_nrm, u_light), 0.0, 1.0);
          // (a sloped roof facing the moon no brighter than a flat one: lit full on they glared)
          if (a_nrm.z > 0.5) l = mix(l, min(l, max(u_light.z, 0.0)), u_night);
          float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
          v_wall = abs(a_nrm.z) < 0.5 ? 1.0 : 0.0;
          v_col = litFor(c, l, I, lum, v_wall, a_ext.y);
          // (and as it would be in another building's shadow: as a side turned away from the light)
          v_cs = litFor(c, 0.0, I, lum, v_wall, a_ext.y);
          // (a sloped roof looked up a little off its surface, or it drew stripes of its own shadow on itself)
          v_sh = u_shm * vec4(p + a_nrm * (a_nrm.z > 0.5 && a_nrm.z < 0.98 ? 0.4 : 0.0), 1.0);
          v_ao = (u_aom * vec4(p, 1.0)).xy;
          v_z = p.z;
          // (the ground shade: 0 along the foot of the wall, 1 at its outer edge)
          v_out = a_nrm.z < -0.5 ? 1.0 : 0.0;
        }""".trimIndent()
    private val bfs = """
        precision highp float;
        uniform float u_pass; uniform vec3 u_haze; uniform vec3 u_fog; uniform float u_edge;
        varying vec3 v_col; varying float v_z; varying float v_wall; varying float v_out; varying vec2 v_xy; varying float v_w;
        varying vec3 v_cs; varying vec4 v_sh; varying vec4 v_win; varying float v_see;
        uniform float u_win; uniform float u_winK; uniform float u_gk; uniform float u_winD;
        varying vec2 v_ao;
        ${shadowGlsl()}
        ${aoGlsl()}
        void main() {
          // (nothing is ever left out pixel by pixel here: with that the graphics chip can't skip what is hidden behind other buildings)
          if (u_pass < -0.5) { gl_FragColor = vec4(v_col * 0.86, 1.0 - v_see); return; }
          if (u_pass > 0.0) {
            // the shade on the ground: darkest along the wall, fading out (u_pass is its strength)
            float a = (1.0 - v_out); a = a * a * u_pass * (1.0 - v_see);
            gl_FragColor = vec4(0.0, 0.0, 0.0, a);
            return;
          }
          // soft shade at the foot of the walls (the bottom five metres, darkest at the ground), so buildings look planted on it
          float ao = mix(1.0, mix(0.8, 1.0, smoothstep(0.0, 5.0, v_z)), v_wall);
          vec3 col = v_col;
          // in the shadow of another building or a landmark: coloured as a side turned away from the light
          if (u_shs > 0.001) col = mix(col, v_cs, shadowAt(v_sh, u_gk * v_w) * min(1.0, u_shs * 2.5));
          // darker low down on walls that face another building close by, and in inside corners
          if (u_aos > 0.001 && v_wall > 0.9 && dot(v_win.xy, v_win.xy) > 0.01) col *= 1.0 - u_aos * aoWall(v_ao, normalize(v_win.xy), v_z);
          // at dusk and night, rows of windows on the walls (about 2 m by 1.7 m, every 4.5 m along and 3.4 m up), some lit warm: each
          // building has its own share lit. Far off, where they would shimmer, the wall just takes on their average glow.
          // By day (u_winD) the same rows as pale blue-grey glass, only on buildings of about four floors and up.
          if (v_wall > 0.9 && (u_win > 0.01 || (u_winD > 0.01 && v_win.z > 10.0))) {
            float sw = abs(v_win.x) > abs(v_win.y) ? v_xy.y : v_xy.x;
            float fl = floor((v_z - 0.9) / 3.4); float zf = v_z - 0.9 - fl * 3.4;
            float cx = floor(sw / 4.5); float xf = sw - cx * 4.5;
            float inW = step(1.25, xf) * step(xf, 3.25) * step(0.5, zf) * step(zf, 2.2) * step(0.0, fl) * step(v_z + 1.0, v_win.z);
            float rnd = fract(sin(dot(vec3(cx, fl, floor(v_win.w * 200.0 + 0.5) * 0.485), vec3(12.9898, 78.233, 37.719))) * 43758.5453);
            // (houses and other low buildings: only the odd lit window and no grid of dark panes, so a street of houses isn't busy;
            // the full rows only on flats, offices and towers, 12 m and up)
            float tall = smoothstep(10.0, 14.0, v_win.z);
            float share = clamp(v_win.w * u_winK * mix(0.12, 1.0, tall), 0.0, 1.0);
            vec3 warm = vec3(0.90, 0.71, 0.42);
            vec3 glass = mix(col, col * 0.74 + vec3(0.0, 0.006, 0.02), tall);
            vec3 pane = mix(glass, warm, step(rnd, share));
            float near = 1.0 - smoothstep(0.25, 0.5, u_gk * v_w);
            vec3 avg = mix(col, mix(glass, warm, share), 0.22 * tall);
            vec3 dayGlass = mix(col * 0.8, vec3(0.55, 0.65, 0.76), 0.5) * (0.94 + 0.12 * rnd);
            vec3 byDay = mix(col, dayGlass, mix(0.22, inW, near) * 0.75 * tall);
            col = mix(mix(col, byDay, u_winD), mix(avg, mix(col, pane, inW), near), u_win);
          }
          // at night, the rounded edge where a wall meets the roof catches the moon: a soft light line round each roof
          col += col * u_edge * 4.0 * v_wall * (1.0 - v_wall);
          gl_FragColor = vec4(mix(col * ao, u_haze, smoothstep(u_fog.x, u_fog.y, v_w) * u_fog.z), 1.0 - v_see);
        }""".trimIndent()

    private val vs = """
        precision highp float;
        uniform mat4 u_mvp; uniform float u_q; uniform vec3 u_light; uniform float u_edge; uniform mat4 u_shm;
        attribute vec4 a_pos; attribute vec4 a_nrm; attribute vec4 a_col;
        varying float v_l; varying float v_h; varying vec3 v_c; varying float v_nz; varying float v_w; varying vec3 v_p; varying vec2 v_n; varying vec4 v_sh;
        void main() {
          vec3 p = a_pos.xyz * u_q;
          v_sh = u_shm * vec4(p, 1.0);
          v_p = p; v_n = a_nrm.xy;
          gl_Position = u_mvp * vec4(p, 1.0);
          // (windows and trim sit a few centimetres off the walls; from a few hundred metres the depth can't tell them apart and they
          // flickered: the darker detail is nudged nearer, by an amount that grows with distance, so nothing close up changes)
          gl_Position.z -= 0.00002 * gl_Position.w * (1.0 - dot(a_col.rgb, vec3(0.299, 0.587, 0.114)));
          // (crease lines a hair nearer than the faces they sit on, so they aren't lost in them; the faces themselves stay put, so
          // nothing around a landmark can win over it)
          gl_Position.z -= 0.00003 * gl_Position.w * u_edge;
          v_w = gl_Position.w;
          v_c = a_col.rgb;
          vec3 n = normalize(a_nrm.xyz + vec3(0.0, 0.0, 0.0001));
          v_l = clamp(dot(n, u_light), 0.0, 1.0); v_h = p.z; v_nz = n.z;
        }""".trimIndent()
    private val fs = """
        precision highp float;
        uniform float u_top; uniform vec3 u_tint; uniform float u_night; uniform float u_alpha; uniform vec3 u_haze; uniform vec3 u_fog; uniform float u_gk; uniform float u_edge; uniform vec3 u_sun; uniform vec3 u_shade;
        uniform float u_warm;
        varying float v_l; varying float v_h; varying vec3 v_c; varying float v_nz; varying float v_w; varying vec3 v_p; varying vec2 v_n; varying vec4 v_sh;
        ${shadowGlsl()}
        void main() {
          // how much of the sun (or moon) reaches this part: less where a building or another part of the landmark stands in its way
          float lv = v_l;
          if (u_shs > 0.001) lv *= 1.0 - shadowAt(v_sh, u_gk * v_w) * min(1.0, u_shs * 2.5);
          // like Mapbox's landmarks: not the real colours but blended into the map's building colour, keeping some of the model's colour and shade
          float lum = dot(v_c, vec3(0.299, 0.587, 0.114));
          vec3 soft = mix(vec3(lum), v_c, 0.6);
          float up = clamp(v_h / u_top, 0.0, 1.0);
          // (Mapbox's are a cool near-white, standing out from the warmer buildings; roofs and darker parts a little darker)
          vec3 day = mix(vec3(0.97, 0.972, 0.98), soft, 0.08) + (lum - 0.6) * 0.08;
          if (v_nz > 0.7) day *= 0.95;
          // at night Mapbox's landmarks are a cool neutral grey, clearly lighter than the city's buildings and with none of the stone's own
          // colour, floodlit warm along their foot (the light fading out over the first fifteen metres or so of the walls)
          float uprightW = 1.0 - smoothstep(0.3, 0.6, abs(v_nz));
          // (Mapbox floodlights the whole landmark: a pale warm grey, brightest at the foot and fading over the lower half, roofs darker)
          float flood = (1.0 - smoothstep(0.0, clamp(u_top * 0.55, 10.0, 40.0), v_h)) * uprightW;
          // (at night a cool grey with pale floodlights; at dusk (u_warm) a warm stone grey with golden floodlights)
          vec3 litCool = vec3(0.37, 0.355, 0.39) + (lum - 0.55) * 0.08 + vec3(0.25, 0.22, 0.19) * pow(flood, 1.4);
          vec3 litWarm = vec3(0.36, 0.34, 0.33) + (lum - 0.55) * 0.08 + vec3(0.30, 0.22, 0.12) * pow(flood, 1.6);
          vec3 lit = mix(litCool, litWarm, u_warm);
          if (v_nz > 0.7) lit = mix(vec3(0.27, 0.265, 0.30), vec3(0.26, 0.25, 0.26), u_warm);
          vec3 col = mix(day, lit, u_night);
          // windows (dark, grey, on upright walls) are blue by day and lit warm at night, as in Mapbox's landmarks
          float sat = max(v_c.r, max(v_c.g, v_c.b)) - min(v_c.r, min(v_c.g, v_c.b));
          float upright = 1.0 - smoothstep(0.12, 0.22, abs(v_nz));
          float glass = (1.0 - smoothstep(0.42, 0.56, lum)) * (1.0 - smoothstep(0.14, 0.26, sat)) * upright;
          // (the downloadable library marks its window parts with pure blue)
          // (and bluish walls: many models colour their glass blue, which came out as solid blue towers; those get the window grid)
          float wall = max(step(0.95, v_c.b) * step(v_c.r, 0.05) * step(v_c.g, 0.05), smoothstep(0.06, 0.16, v_c.b - v_c.r)) * upright;
          glass = max(glass, wall);
          // (at night only a little warm light from the windows, not whole walls glowing)
          // glass drawn as Mapbox draws it: rows of clear blue panes in white frames (a grid on the wall, about 1.8 m by 3.4 m), fading
          // to an even pale blue where the panes get too small to see
          // (along the wall: measured on the model's nearer axis, so a curved tower's grid doesn't break up where its facets turn)
          float s = abs(v_n.x) > abs(v_n.y) ? v_p.y : v_p.x;
          vec2 g = fract(vec2(s / 2.2, v_p.z / 3.6));
          float pane = step(0.1, g.x) * step(g.x, 0.9) * step(0.14, g.y) * step(g.y, 0.92);
          float near = (1.0 - smoothstep(0.2, 0.45, u_gk * v_w)) * wall;
          vec3 paneC = vec3(0.58, 0.75, 0.93); vec3 frameC = vec3(0.94, 0.95, 0.97);
          vec3 glassDay = mix(mix(frameC, paneC, 0.72), mix(frameC, paneC, pane), near);
          // at night: dark glass in grey frames, with one pane in five or so lit warm (as Mapbox's), evened out where too small to see
          // at night, as Mapbox: glass towers a silvery grey that brightens towards the top (the sky in the glass), the frames lighter
          // than the panes; and stone landmarks' windows dark recesses in the floodlit walls, not lights
          vec3 silver = mix(vec3(0.22, 0.225, 0.26), vec3(0.58, 0.58, 0.62), smoothstep(0.0, 1.0, up));
          vec3 glassNight = mix(silver * 1.12, mix(silver * 1.35 + 0.04, silver * 0.92, pane), near);
          vec3 stoneNight = col * vec3(0.42, 0.42, 0.46);
          vec3 glassN = mix(stoneNight, glassNight, step(0.5, wall));
          col = mix(col, mix(glassDay, glassN, u_night), glass);
          // lit exactly as the map lights its own 3D buildings (MapLibre's building light: the same sun, the same strength, and the same
          // slight darkening towards the foot of the walls), so a landmark doesn't look pasted on
          float I = mix(0.1, 0.4, u_night);
          float lumc = dot(col, vec3(0.299, 0.587, 0.114));
          float dir = mix(1.0 - I, max(1.0 - lumc + I, 1.0), lv);
          if (abs(v_nz) < 0.7) dir *= clamp(up * pow(max(u_top, 1.0) / 150.0, 0.5), mix(0.7, 0.98, 1.0 - I), 1.0);
          // (at night the floodlights light every side, so the sun's shading is mostly gone)
          col *= mix(dir, 0.92 + 0.12 * lv, u_night * 0.75);
          // the light's colour, as on the buildings
          col *= mix(u_shade, u_sun, lv);
          // at night, small bright lamps along the foot of the walls (every seven metres or so), each throwing a fan of warm light up
          // the wall above it, as on Mapbox's landmarks
          if (u_night > 0.5 && uprightW > 0.5) {
            float ls = s / 7.0 + 0.5; float dl = (fract(ls) - 0.5) * 7.0;
            float glow = exp(-dl * dl / (2.0 * (0.6 + 0.12 * v_h) * (0.6 + 0.12 * v_h))) * (1.0 - smoothstep(0.0, 9.0, v_h));
            col += vec3(0.30, 0.25, 0.19) * glow * (1.0 - glass * 0.5);
            float lampNear = 1.0 - smoothstep(0.25, 0.6, u_gk * v_w);
            float bulb = (1.0 - smoothstep(0.18, 0.32, abs(dl))) * (1.0 - smoothstep(0.15, 0.3, abs(v_h - 0.5)));
            col = mix(col, vec3(1.0, 0.95, 0.84), bulb * lampNear);
          }
          // a crease: a faint darker line, close up only (it fades out where lines would crowd together)
          float ea = 1.0;
          if (u_edge > 0.5) { col *= mix(0.7, 0.62, u_night); ea = (1.0 - smoothstep(0.08, 0.3, u_gk * v_w)) * 0.55; if (ea < 0.01) discard; }
          // far away, a little of the sky's haze (as over the map's horizon)
          col = mix(col, u_haze, smoothstep(u_fog.x, u_fog.y, v_w) * u_fog.z);
          float a = u_alpha * ea;
          gl_FragColor = vec4(clamp(col, 0.0, 1.0) * a, a);   // (premultiplied)
        }""".trimIndent()

    private fun shader(type: Int, src: String): Int {
        val kind = if (type == GLES20.GL_VERTEX_SHADER) "vertex" else "fragment"
        val s = GLES20.glCreateShader(type)
        if (s == 0) {
            // (no shader at all: usually no drawing context on this thread at this moment; it's tried again from a drawing call)
            val ctxNow = try { if (android.opengl.EGL14.eglGetCurrentContext() == android.opengl.EGL14.EGL_NO_CONTEXT) "none" else "yes" } catch (e: Throwable) { "?" }
            initDetail = "$kind shader not created: GL error 0x" + Integer.toHexString(GLES20.glGetError()) + ", drawing context $ctxNow"
            return 0
        }
        GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
        val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            val log = (GLES20.glGetShaderInfoLog(s) ?: "").trim()
            initDetail = "$kind shader: " + (if (log.isEmpty()) "no message" else log.take(140)) + "; GL " + (GLES20.glGetString(GLES20.GL_VERSION) ?: "?").take(40)
            GLES20.glDeleteShader(s); return 0
        }
        return s
    }

    /** MapLibre: the layer was added (its drawing context is current). */
    // ---- the sky above the horizon, drawn first in this layer: our buildings and landmarks then stand in front of it (drawn over the
    // map, it cut the tops off tall towers when the map was tilted right back) ----
    private var skyProg = 0; private var skyTried = false
    private var sF = 0; private var sPitch = 0; private var sFog = 0; private var sA = 0; private var sHy = 0; private var sH = 0; private var sTop = 0; private var sLow = 0; private var sStars = 0; private var sCell = 0; private var sTint = 0; private var sLine = -1; private var sCy = -1
    @Volatile private var skyNote = ""
    private val skyQuad: java.nio.FloatBuffer = ByteBuffer.allocateDirect(8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0) }
    private val skyVs = """
        attribute vec2 a_pos;
        void main() { gl_Position = vec4(a_pos, 0.0, 1.0); }
    """
    private val skyFs = """
        precision highp float;
        uniform float u_hy; uniform float u_h; uniform vec3 u_top; uniform vec3 u_low; uniform float u_stars; uniform float u_cell; uniform vec4 u_tint; uniform vec4 u_line;
        uniform float u_f; uniform float u_pitch; uniform vec3 u_fog; uniform float u_cy;
        uniform sampler2D u_noise; uniform vec4 u_cl; uniform vec3 u_lit; uniform vec3 u_shd; uniform float u_cx; uniform vec2 u_drift;
        void main() {
          float y = gl_FragCoord.y;
          if (y < u_hy) {
            // the map's ground fading into the haze with distance (worked out from where this pixel's line of sight meets the ground, in
            // the same units as the buildings' haze; our buildings are drawn after, with their own haze)
            float a0 = atan((y - u_cy) / u_f);
            float dep = 1.5707963 - u_pitch - a0;
            float r = dep > 0.0005 ? cos(u_pitch) * cos(a0) / sin(dep) : 1000.0;
            float a = smoothstep(u_fog.x, u_fog.y, r) * u_fog.z;
            // (at dawn and dusk the ground is also washed with the light's tint, under the haze; premultiplied)
            float o = 1.0 - (1.0 - a) * (1.0 - u_tint.a);
            if (o < 0.004) discard;
            gl_FragColor = vec4(u_low * a + (1.0 - a) * u_tint.rgb * u_tint.a, o);
            return;
          }
          float t = clamp((u_h - y) / max(u_h - u_hy, 1.0), 0.0, 1.0);   // 0 at the top, 1 at the horizon
          vec3 c = mix(u_top, u_low, t * t);
          // (a thin band of colour right along the horizon: the first light at dawn)
          c = mix(c, u_line.rgb, u_line.a * smoothstep(0.78, 1.0, t) * smoothstep(0.78, 1.0, t));
          if (u_stars > 0.01) {
            vec2 g = gl_FragCoord.xy / u_cell; vec2 cell = floor(g); vec2 f = fract(g);
            float h = fract(sin(dot(cell, vec2(12.9898, 78.233))) * 43758.5453);
            if (fract(h * 91.7) > 0.84) {
              vec2 pc = vec2(fract(h * 13.1), fract(h * 7.3)) * 0.8 + 0.1;
              float d = length(f - pc) * u_cell;
              // (fewer, bigger and brighter stars than before, as on Mapbox's night sky)
              float s = smoothstep(2.6, 0.5, d) * (0.5 + 0.5 * fract(h * 3.7)) * (1.0 - t) * u_stars;
              c = mix(c, vec3(1.0), s);
            }
          }
          if (u_cl.y > 0.01) {
            // (the clouds lie flat, high above the ground: where this pixel's line of sight meets them, turned with the map)
            float el = atan((y - u_cy) / u_f) + u_pitch - 1.5707963;
            float d = 1.0 / tan(max(el, 0.0) + 0.05);
            vec2 v = vec2((gl_FragCoord.x - u_cx) / u_f, 1.0) * d;
            vec2 q = vec2(v.x * u_cl.z + v.y * u_cl.w, v.y * u_cl.z - v.x * u_cl.w) * 0.1 + u_drift;
            float n = texture2D(u_noise, q).r;
            float m = texture2D(u_noise, q + vec2(0.012, -0.02)).r;
            float a = smoothstep(0.98 - u_cl.x, 1.16 - u_cl.x, n) * smoothstep(0.0, 0.045, el) * u_cl.y;
            vec3 k = mix(u_shd, u_lit, clamp(0.62 + (n - m) * 3.2, 0.0, 1.0));
            c = mix(c, mix(k, u_low, 0.35 * t * t * t), a);
          }
          gl_FragColor = vec4(c, 1.0);
        }
    """
    // (the clouds' pattern: made on a thread of its own the first time the sky is seen, about a quarter of a megabyte)
    @Volatile private var cloudBytes: ByteArray? = null
    private var cloudAsked = false; private var cloudTex = 0
    private var kNoise = 0; private var kCl = 0; private var kLit = 0; private var kShd = 0; private var kCx = 0; private var kDrift = 0
    private fun cloudTexture(): Int {
        if (cloudTex != 0) return cloudTex
        val b = cloudBytes
        if (b == null) {
            if (!cloudAsked) { cloudAsked = true; Thread { try { cloudBytes = CloudNoise.make() } catch (e: Throwable) { }; retry.post { requestRender() } }.apply { priority = Thread.MIN_PRIORITY }.start() }
            return 0
        }
        val id = IntArray(1); GLES20.glGenTextures(1, id, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0])
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, CloudNoise.N, CloudNoise.N, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, ByteBuffer.wrap(b))
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        cloudTex = id[0]
        return cloudTex
    }

    // ---- rain or snow falling over the map (as Mapbox draws them; rain: see [RainLook]): soft flakes across the screen, moved by the time each
    // frame (the map is asked to redraw about 25 times a second while it falls); one small fixed set of points, no work per frame ----
    @Volatile private var wxKind = 0          // 0 none, 1 rain, 2 snow
    @Volatile private var wxHeavy = false
    val weatherOn: Boolean get() = wxKind != 0
    /** The weather to show (Open-Meteo's code; null: none): rain or snow, light or heavy, as on the Mapbox map. */
    fun setWeather(code: Int?) {
        val c = code ?: -1
        wxKind = if (c in 71..77 || c == 85 || c == 86) 2 else if (c in 51..67 || c in 80..82 || c in 95..99) 1 else 0
        wxHeavy = c == 63 || c == 65 || c == 81 || c == 82 || c >= 95 || c == 75 || c == 86
    }
    private val rainLook = RainLook()
    private var wxProg = 0; private var wxTried = false
    private var wA = 0; private var wT = 0; private var wLen = 0; private var wCol = 0; private var wSnow = 0; private var wPs = 0; private var wSpeed = 0
    private val WX_N = 500
    /** Each streak's two ends (where across, its start in the fall, which end), the flakes using every other point. */
    private val wxPts: java.nio.FloatBuffer by lazy {
        val r = java.util.Random(7)
        val a = FloatArray(WX_N * 6)
        for (i in 0 until WX_N) { val x = r.nextFloat(); val y = r.nextFloat(); a[i * 6] = x; a[i * 6 + 1] = y; a[i * 6 + 2] = 0f; a[i * 6 + 3] = x; a[i * 6 + 4] = y; a[i * 6 + 5] = 1f }
        ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(a); position(0) }
    }
    private val wxVs = """
        attribute vec3 a_p;
        uniform float u_t; uniform vec2 u_len; uniform float u_snow; uniform float u_ps; uniform float u_speed;
        void main() {
          float r = fract(a_p.x * 53.17 + a_p.y * 7.31);
          float y = 1.15 - fract(a_p.y + u_t * u_speed * (0.75 + 0.5 * r)) * 2.3;
          float x = a_p.x * 2.2 - 1.1;
          // (snow drifts a little from side to side as it falls)
          x += u_snow * 0.03 * sin(u_t * 1.3 + a_p.x * 40.0);
          gl_Position = vec4(vec2(x, y) + a_p.z * u_len * (0.7 + 0.6 * r), 0.0, 1.0);
          gl_PointSize = u_ps * (0.6 + 0.8 * r);
        }
    """
    private val wxFs = """
        precision mediump float;
        uniform vec4 u_col; uniform float u_snow;
        void main() {
          float a = 1.0;
          if (u_snow > 0.5) { vec2 d = gl_PointCoord - 0.5; a = smoothstep(0.5, 0.15, length(d)); }
          gl_FragColor = u_col * a;
        }
    """

    private fun drawWeather() {
        val kind = wxKind; if (kind == 0) return
        val H = viewHeightPx; val W = viewWidthPx
        if (H <= 0 || W <= 0) return
        // (drops that bend the map need a copy of it in every frame: elsewhere the copy was up to a tenth of a second old, so while driving they
        // showed torn, left-behind bits of the route line, shoman94 #807; there they're the plain drops, which also cost far less)
        if (kind == 1) { rainLook.draw(W, H, cam?.tilt ?: 50.0, wxHeavy, lk[MapLight.NIGHTNESS], DeviceClass.strong(), DeviceClass.quick()); if (rainLook.note.isNotEmpty()) skyNote = rainLook.note; return }
        if (wxProg == 0) {
            if (wxTried) return
            wxTried = true
            val v = shader(GLES20.GL_VERTEX_SHADER, wxVs); val fr = shader(GLES20.GL_FRAGMENT_SHADER, wxFs)
            if (v != 0 && fr != 0) {
                val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, fr); GLES20.glLinkProgram(p)
                val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
                if (ok[0] != 0) {
                    wA = GLES20.glGetAttribLocation(p, "a_p"); wT = GLES20.glGetUniformLocation(p, "u_t"); wLen = GLES20.glGetUniformLocation(p, "u_len")
                    wCol = GLES20.glGetUniformLocation(p, "u_col"); wSnow = GLES20.glGetUniformLocation(p, "u_snow"); wPs = GLES20.glGetUniformLocation(p, "u_ps")
                    wSpeed = GLES20.glGetUniformLocation(p, "u_speed")
                    wxProg = p
                } else { skyNote = "weather: link failed"; GLES20.glDeleteProgram(p) }
            } else skyNote = "weather: shader failed"
            if (v != 0) GLES20.glDeleteShader(v); if (fr != 0) GLES20.glDeleteShader(fr)
            if (wxProg == 0) return
        }
        val heavy = wxHeavy
        val dens = pxDens
        // (fewer on a slower device)
        val n = ((if (heavy) WX_N else WX_N * 11 / 20) * (if (DeviceClass.strong()) 1.0 else 0.6)).toInt()
        GLES20.glViewport(0, 0, W, H)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(wxProg)
        GLES20.glUniform1f(wT, ((android.os.SystemClock.uptimeMillis() % 600_000L) / 1000.0).toFloat())
        GLES20.glUniform1f(wSnow, 1f)
        GLES20.glUniform1f(wSpeed, 0.09f)
        GLES20.glUniform2f(wLen, 0f, 0f)
        GLES20.glUniform1f(wPs, (if (heavy) 4.5f else 3.5f) * dens)
        // (premultiplied: a pale grey-blue, more see-through when light; a little dimmer at night)
        val a = if (heavy) 0.75f else 0.6f
        val k = a * (1f - 0.25f * lk[MapLight.NIGHTNESS])
        GLES20.glUniform4f(wCol, 0.97f * k, 0.98f * k, 1f * k, k)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glEnableVertexAttribArray(wA)
        // (one flake per pair: every other point)
        GLES20.glVertexAttribPointer(wA, 3, GLES20.GL_FLOAT, false, 24, wxPts)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, n)
        GLES20.glDisableVertexAttribArray(wA)
        GLES20.glDepthMask(true)
    }

    private fun drawSky(tilt: Double) {
        val H = viewHeightPx; val W = viewWidthPx
        if (H <= 0 || W <= 0) return
        // where the horizon falls: above the middle by the angle between the view and the level (the map's field of view is fixed)
        val f = (H / 2.0) / Math.tan(0.6435011087932844 / 2)
        // (the view's middle is moved down by the camera's padding, which keeps your arrow low on the main screen: the horizon moves down
        // with it. It used to be worked out from the screen's middle, which put the dawn's horizon line a good way up in the sky)
        val cyTop = H / 2.0 + (cam?.padY ?: 0.0) * H / 2.0
        val yTop = cyTop - f * Math.tan(Math.toRadians(90.0 - tilt))
        val fm = fogMaxFor(tilt)
        // (nothing to draw: no sky in view, no haze and no tint on the ground)
        if (yTop <= 0.0 && fm < 0.01f && lk[MapLight.TINT + 3] < 0.004f) return
        if (skyProg == 0) {
            if (skyTried) return
            skyTried = true
            val v = shader(GLES20.GL_VERTEX_SHADER, skyVs); val fr = shader(GLES20.GL_FRAGMENT_SHADER, skyFs)
            if (v != 0 && fr != 0) {
                val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, fr); GLES20.glLinkProgram(p)
                val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
                if (ok[0] != 0) {
                    sA = GLES20.glGetAttribLocation(p, "a_pos"); sHy = GLES20.glGetUniformLocation(p, "u_hy"); sH = GLES20.glGetUniformLocation(p, "u_h")
                    sTop = GLES20.glGetUniformLocation(p, "u_top"); sLow = GLES20.glGetUniformLocation(p, "u_low"); sStars = GLES20.glGetUniformLocation(p, "u_stars"); sLine = GLES20.glGetUniformLocation(p, "u_line"); sCy = GLES20.glGetUniformLocation(p, "u_cy")
                    sCell = GLES20.glGetUniformLocation(p, "u_cell"); sF = GLES20.glGetUniformLocation(p, "u_f"); sPitch = GLES20.glGetUniformLocation(p, "u_pitch"); sFog = GLES20.glGetUniformLocation(p, "u_fog")
                    sTint = GLES20.glGetUniformLocation(p, "u_tint")
                    kNoise = GLES20.glGetUniformLocation(p, "u_noise"); kCl = GLES20.glGetUniformLocation(p, "u_cl"); kLit = GLES20.glGetUniformLocation(p, "u_lit"); kShd = GLES20.glGetUniformLocation(p, "u_shd")
                    kCx = GLES20.glGetUniformLocation(p, "u_cx"); kDrift = GLES20.glGetUniformLocation(p, "u_drift")
                    skyProg = p
                } else { skyNote = "sky: link failed"; GLES20.glDeleteProgram(p) }
            } else skyNote = "sky: shader failed"
            if (v != 0) GLES20.glDeleteShader(v); if (fr != 0) GLES20.glDeleteShader(fr)
            if (skyProg == 0) return
        }
        GLES20.glViewport(0, 0, W, H)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(skyProg)
        GLES20.glUniform1f(sF, f.toFloat()); GLES20.glUniform1f(sPitch, Math.toRadians(tilt).toFloat()); GLES20.glUniform3f(sFog, FOG_S.toFloat(), FOG_E.toFloat(), fm)
        GLES20.glUniform1f(sHy, if (yTop > 0.0) (H - yTop).toFloat() else (H + 10).toFloat()); GLES20.glUniform1f(sH, H.toFloat()); GLES20.glUniform1f(sCy, (H - cyTop).toFloat())
        // (Mapbox's sky by day: a pale grey-blue, palest at the horizon, where it meets the haze)
        val hz = haze
        // (the top of the sky, the stars and the ground's tint come from the light: day, dawn, dusk or night)
        GLES20.glUniform3f(sTop, lk[MapLight.SKY], lk[MapLight.SKY + 1], lk[MapLight.SKY + 2])
        GLES20.glUniform3f(sLow, hz[0], hz[1], hz[2])
        GLES20.glUniform4f(sTint, lk[MapLight.TINT], lk[MapLight.TINT + 1], lk[MapLight.TINT + 2], lk[MapLight.TINT + 3])
        GLES20.glUniform1f(sStars, lk[MapLight.STARS]); GLES20.glUniform1f(sCell, (9f * pxDens))
        // (no sky in view: no clouds, whatever the weather)
        val ca = if (yTop > 0.0) lk[MapLight.CLOUD_A] else 0f
        val ct = if (ca > 0.01f) cloudTexture() else 0
        if (ct != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ct); GLES20.glUniform1i(kNoise, 0)
            val b = Math.toRadians(cam?.bearing ?: 0.0)
            GLES20.glUniform4f(kCl, lk[MapLight.COVER], ca, Math.cos(b).toFloat(), Math.sin(b).toFloat())
            GLES20.glUniform3f(kLit, lk[MapLight.CLOUD], lk[MapLight.CLOUD + 1], lk[MapLight.CLOUD + 2]); GLES20.glUniform3f(kShd, lk[MapLight.CLOUD_SHADE], lk[MapLight.CLOUD_SHADE + 1], lk[MapLight.CLOUD_SHADE + 2])
            GLES20.glUniform1f(kCx, (W / 2.0 + (cam?.padX ?: 0.0) * W / 2.0).toFloat())
            // (drifting very slowly, as far as it's got whenever the map is drawn: no frames are asked for)
            val dr = (android.os.SystemClock.uptimeMillis() % 1_600_000L) / 1_600_000f
            GLES20.glUniform2f(kDrift, dr, dr)
        } else GLES20.glUniform4f(kCl, 0f, 0f, 1f, 0f)
        GLES20.glUniform4f(sLine, lk[MapLight.LINE], lk[MapLight.LINE + 1], lk[MapLight.LINE + 2], lk[MapLight.LINE + 3])
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glEnableVertexAttribArray(sA)
        GLES20.glVertexAttribPointer(sA, 2, GLES20.GL_FLOAT, false, 8, skyQuad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(sA)
        // Santa flies over now and then, on December nights with the stars out
        if (look.sleigh && showTrees && sleighOk) sleigh.draw(W, H, yTop, W / 2.0 + (cam?.padX ?: 0.0) * W / 2.0, cyTop, f, tilt, cam?.bearing ?: 0.0, pxDens, lk[MapLight.STARS]) { ms -> retry.postDelayed({ requestRender() }, ms) }
        GLES20.glDepthMask(true)
    }
    private val sleigh = Sleigh()
    /** (Not on Google Play's Android Auto screen, where nothing that isn't for driving may move.) */
    @Volatile var sleighOk = true

    // ---- no labels in the sky: tilted far back, the map draws the names of streets far beyond the horizon upside down in the sky. The
    // map's labels are hidden behind anything nearer in the depth buffer (that is why it is cleared after our drawing), so after every
    // frame the part of the screen above the horizon is marked as nearest of all, in the depth only. Nothing on the ground can be up
    // there, so no real label is lost (a few pixels above the horizon are left free, for names right on it). ----
    private var capProg = 0; private var capTried = false; private var cA = 0; private var cHy = 0
    private val capVs = """
        attribute vec2 a_pos;
        void main() { gl_Position = vec4(a_pos, -1.0, 1.0); }
    """
    private val capFs = """
        precision mediump float;
        uniform float u_hy;
        void main() { if (gl_FragCoord.y < u_hy) discard; gl_FragColor = vec4(0.0); }
    """
    private fun drawCap(tilt: Double) {
        val H = viewHeightPx; val W = viewWidthPx
        if (H <= 0 || W <= 0) return
        // where the horizon falls (as for the sky); nothing to do while it is off the top of the screen
        val f = (H / 2.0) / Math.tan(0.6435011087932844 / 2)
        // (with the camera's padding, as for the sky: without it, road signs far beyond the horizon hung in the sky)
        val yTop = H / 2.0 + (cam?.padY ?: 0.0) * H / 2.0 - f * Math.tan(Math.toRadians(90.0 - tilt))
        val margin = 6.0 * pxDens
        if (yTop - margin <= 1.0) return
        if (capProg == 0) {
            if (capTried) return
            capTried = true
            val v = shader(GLES20.GL_VERTEX_SHADER, capVs); val fr = shader(GLES20.GL_FRAGMENT_SHADER, capFs)
            if (v != 0 && fr != 0) {
                val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, fr); GLES20.glLinkProgram(p)
                val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
                if (ok[0] != 0) { cA = GLES20.glGetAttribLocation(p, "a_pos"); cHy = GLES20.glGetUniformLocation(p, "u_hy"); capProg = p }
                else GLES20.glDeleteProgram(p)
            }
            if (v != 0) GLES20.glDeleteShader(v); if (fr != 0) GLES20.glDeleteShader(fr)
            if (capProg == 0) return
        }
        GLES20.glViewport(0, 0, W, H)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_ALWAYS); GLES20.glDepthMask(true); GLES20.glDepthRangef(0f, 1f)
        GLES20.glColorMask(false, false, false, false)
        GLES20.glUseProgram(capProg)
        GLES20.glUniform1f(cHy, (H - yTop + margin).toFloat())
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glEnableVertexAttribArray(cA)
        GLES20.glVertexAttribPointer(cA, 2, GLES20.GL_FLOAT, false, 8, skyQuad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(cA)
        GLES20.glColorMask(true, true, true, true); GLES20.glDepthFunc(GLES20.GL_LESS)
        GLES20.glUseProgram(0)
    }

    // ---- real shadows: the buildings and landmarks around the middle of the map are drawn, depth only, as the sun (or moon) sees them,
    // into a texture; each building, landmark and the ground then looks up whether the light reaches it. The texture is only drawn again
    // when something changed (the light moved, the map moved a fair way, the zoom changed a lot, buildings or landmarks arrived), not
    // every frame, so it costs little on a slow head unit. ----
    private var dProg = 0; private var dPos = 0; private var dMvp = 0; private var dQ = 0
    // (the trees into the shadow texture: the tree shape at each tree's place and size, as the trees' own program places it)
    private var dtProg = 0; private var dtPos = 0; private var dtInst = 0; private var dtMvp = 0; private var shTreeVer = -1
    // the height picture (the buildings seen from straight above), for the soft shading in narrow gaps and corners
    private var aoTex = 0; private var aoFbo = 0
    private var aoMx = 0.0; private var aoMy = 0.0; private var aoR = 0.0; private var aoK = 1.0; private var aoDirty = true
    private val aoL = FloatArray(16); private val aoBL = FloatArray(16); private val aoM = FloatArray(16)
    private var bAom = 0; private var bAoTex = 0; private var bAos = 0; private var bAox = 0; private var bAoy = 0; private var bAot = 0
    private var gAom = 0; private var gAoTex = 0; private var gAos = 0; private var gAox = 0; private var gAoy = 0; private var gAot = 0
    private var gProg = 0; private var gDay = 0; private var gPos = 0; private var gMvp = 0; private var gShm = 0; private var gR = 0; private var gTex = 0; private var gShs = 0; private var gTx = 0; private var gB = 0
    private var shTex = 0; private var shFbo = 0; private var shSize = 0; private var shTried = false
    @Volatile private var shNote = ""
    @Volatile private var shDirty = true; private var shRedraws = 0; private var shLm = true; private var shTz = -1f
    private var shMx = 0.0; private var shMy = 0.0; private var shR = 0.0; private var shK = 1.0
    private val shL = FloatArray(16)    // metres around the shadow area's middle -> as the light sees them
    private val shBL = FloatArray(16)   // the same, into the texture (0 to 1)
    private val shM = FloatArray(16); private val shT1 = FloatArray(16); private val shT2 = FloatArray(16)
    private val shLast = FloatArray(3); private val shPrevFb = IntArray(1); private val shIds = IntArray(1)
    private var shBias = 0f
    private val dvs = """
        uniform mat4 u_mvp; uniform float u_q;
        attribute vec3 a_pos;
        void main() { gl_Position = u_mvp * vec4(a_pos * u_q, 1.0); }
    """
    private val dfs = """
        precision mediump float;
        void main() { gl_FragColor = vec4(1.0); }
    """
    private val dtvs = """
        uniform mat4 u_mvp; uniform vec2 u_me; uniform vec4 u_lod;
        attribute vec3 a_pos; attribute vec4 a_inst;
        $TREE_GLSL
        void main() {
          vec2 ts = treeSize(a_inst, u_me, u_lod);
          vec3 p = a_pos * vec3(ts.x, ts.x, ts.y);
          p.z *= 0.88 + 0.3 * fract(fract(a_inst.w) * 7.0);
          gl_Position = u_mvp * vec4(p + vec3(a_inst.xy, 0.0), 1.0);
        }
    """
    // the shadows on the ground: a square over the shadow area, dark where the light doesn't reach (hidden by buildings in front)
    private val gvs = """
        uniform mat4 u_mvp; uniform mat4 u_shm; uniform float u_r; uniform mat4 u_aom;
        attribute vec2 a_pos;
        varying vec4 v_sh; varying vec2 v_ao;
        void main() { vec4 p = vec4(a_pos * u_r, 0.0, 1.0); v_sh = u_shm * p; v_ao = (u_aom * p).xy; gl_Position = u_mvp * p; }
    """
    private val gfs = """
        precision highp float;
        varying vec4 v_sh; varying vec2 v_ao; uniform float u_day;
        """ + shadowGlsl() + aoGlsl() + """
        // (at dusk and night nearly black with a hint of blue: a lighter blue barely showed on the dark map. By day (u_day) a soft
        // blue-grey, as shadows lit by the sky are, a little stronger to be as clear as the black was; premultiplied)
        // and the soft shading in narrow gaps between buildings and along their feet
        void main() {
          float s = shadowAt(v_sh, 0.0) * u_shs;
          if (u_aos > 0.001) s = 1.0 - (1.0 - s) * (1.0 - aoGround(v_ao) * u_aos);
          if (s < 0.004) discard;
          s = min(s * (1.0 + 0.3 * u_day), 0.95);
          gl_FragColor = vec4(mix(vec3(0.0, 0.012, 0.04), vec3(0.15, 0.19, 0.29), u_day) * s, s);
        }
    """

    // the route's strip (into the depth only, see [RouteStrip]): each corner is moved out from the middle of the line by half its width
    private val rpvs = """
        uniform mat4 u_mvp; uniform float u_w;
        attribute vec2 a_pos; attribute vec2 a_dir;
        void main() { gl_Position = u_mvp * vec4(a_pos + a_dir * u_w, 0.0, 1.0); }
    """
    /** Keeps the ground's shadows off the route line, [halfM] metres either side of it: call with the matrix in [mv] and the depth not hidden by it. */
    private fun drawStrip(halfM: Float) {
        val n = strip.points(seeRoute, shMx, shMy, shR.toDouble())
        if (n == 0 || rpProg == 0) return
        GLES20.glUseProgram(rpProg)
        GLES20.glColorMask(false, false, false, false); GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
        GLES20.glUniformMatrix4fv(rpMvp, 1, false, mv, 0); GLES20.glUniform1f(rpW, halfM)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glEnableVertexAttribArray(rpPos); GLES20.glEnableVertexAttribArray(rpDir)
        strip.buf.position(0); GLES20.glVertexAttribPointer(rpPos, 2, GLES20.GL_FLOAT, false, 16, strip.buf)
        strip.buf.position(2); GLES20.glVertexAttribPointer(rpDir, 2, GLES20.GL_FLOAT, false, 16, strip.buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, n)
        GLES20.glDisableVertexAttribArray(rpPos); GLES20.glDisableVertexAttribArray(rpDir)
        GLES20.glColorMask(true, true, true, true); GLES20.glDepthMask(false); GLES20.glDepthFunc(GLES20.GL_LEQUAL)
    }

    private fun program(vsrc: String, fsrc: String): Int {
        val v = shader(GLES20.GL_VERTEX_SHADER, vsrc); val f = shader(GLES20.GL_FRAGMENT_SHADER, fsrc)
        var p = 0
        if (v != 0 && f != 0) {
            p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
            if (ok[0] == 0) { GLES20.glDeleteProgram(p); p = 0 }
        }
        if (v != 0) GLES20.glDeleteShader(v); if (f != 0) GLES20.glDeleteShader(f)
        return p
    }

    /** Makes the shadow texture and its programs (once); false if this graphics chip can't (then there are just no shadows). */
    private fun makeShadows(): Boolean {
        try {
            val dp = program(dvs, dfs); val gp = program(gvs, gfs)
            if (dp == 0 || gp == 0) { if (dp != 0) GLES20.glDeleteProgram(dp); if (gp != 0) GLES20.glDeleteProgram(gp); shNote = "shadows: shader failed"; return false }
            dProg = dp; dPos = GLES20.glGetAttribLocation(dp, "a_pos"); dMvp = GLES20.glGetUniformLocation(dp, "u_mvp"); dQ = GLES20.glGetUniformLocation(dp, "u_q")
            gProg = gp; gPos = GLES20.glGetAttribLocation(gp, "a_pos"); gMvp = GLES20.glGetUniformLocation(gp, "u_mvp"); gShm = GLES20.glGetUniformLocation(gp, "u_shm")
            gR = GLES20.glGetUniformLocation(gp, "u_r"); gTex = GLES20.glGetUniformLocation(gp, "u_shtex"); gShs = GLES20.glGetUniformLocation(gp, "u_shs"); gDay = GLES20.glGetUniformLocation(gp, "u_day")
            gTx = GLES20.glGetUniformLocation(gp, "u_shtx"); gB = GLES20.glGetUniformLocation(gp, "u_shb")
            gAom = GLES20.glGetUniformLocation(gp, "u_aom"); gAoTex = GLES20.glGetUniformLocation(gp, "u_aotex"); gAos = GLES20.glGetUniformLocation(gp, "u_aos")
            gAox = GLES20.glGetUniformLocation(gp, "u_aox"); gAoy = GLES20.glGetUniformLocation(gp, "u_aoy"); gAot = GLES20.glGetUniformLocation(gp, "u_aot")
            // (the route's strip: if this one can't be made, shadows fall on the route as before)
            val rp = program(rpvs, dfs)
            rpProg = rp
            if (rp != 0) { rpPos = GLES20.glGetAttribLocation(rp, "a_pos"); rpDir = GLES20.glGetAttribLocation(rp, "a_dir"); rpMvp = GLES20.glGetUniformLocation(rp, "u_mvp"); rpW = GLES20.glGetUniformLocation(rp, "u_w") }
            // (the trees' shadows: if this one can't be made, the buildings still cast theirs)
            val dtp = program(dtvs, dfs)
            if (dtp != 0) { dtProg = dtp; dtPos = GLES20.glGetAttribLocation(dtp, "a_pos"); dtInst = GLES20.glGetAttribLocation(dtp, "a_inst"); dtMvp = GLES20.glGetUniformLocation(dtp, "u_mvp"); dtMe = GLES20.glGetUniformLocation(dtp, "u_me"); dtLod = GLES20.glGetUniformLocation(dtp, "u_lod") }
            // (2048 texels a side wherever the graphics chip allows it, about 16 MB: at 1024 the shadows' edges showed steps. It is only drawn
            // when the map has moved a fair way, so its size costs little)
            val mx = IntArray(1); GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, mx, 0)
            shSize = Math.min(2048, Math.max(mx[0], 1024))
            GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, shPrevFb, 0)
            GLES20.glGenTextures(1, shIds, 0); shTex = shIds[0]
            GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shTex)
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24, shSize, shSize, 0, GLES20.GL_DEPTH_COMPONENT, GLES20.GL_UNSIGNED_INT, null)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES30.GL_TEXTURE_COMPARE_MODE, GLES20.GL_NONE)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glGenFramebuffers(1, shIds, 0); shFbo = shIds[0]
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shFbo)
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_TEXTURE_2D, shTex, 0)
            shIds[0] = GLES20.GL_NONE; GLES30.glDrawBuffers(1, shIds, 0); GLES30.glReadBuffer(GLES20.GL_NONE)
            val st = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shPrevFb[0])
            if (st != GLES20.GL_FRAMEBUFFER_COMPLETE) { shNote = "shadows: not supported here (0x" + Integer.toHexString(st) + ")"; freeShadows(); return false }
            makeAo()
            shDirty = true; shR = 0.0; aoR = 0.0; aoDirty = true
            shNote = "shadows: ${shSize}px" + (if (aoFbo == 0) ", no shading" else "")
            return true
        } catch (e: Throwable) { shNote = "shadows: ${e.javaClass.simpleName}"; try { freeShadows() } catch (e2: Throwable) { }; return false }
    }
    /** The height picture (1024 a side, about 4 MB); if it can't be made there is just no shading in gaps. */
    private fun makeAo() {
        try {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0); aoTex = ids[0]
            GLES20.glActiveTexture(GLES20.GL_TEXTURE4)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, aoTex)
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24, AO_SIZE, AO_SIZE, 0, GLES20.GL_DEPTH_COMPONENT, GLES20.GL_UNSIGNED_INT, null)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES30.GL_TEXTURE_COMPARE_MODE, GLES20.GL_NONE)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glGenFramebuffers(1, ids, 0); aoFbo = ids[0]
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, aoFbo)
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_TEXTURE_2D, aoTex, 0)
            ids[0] = GLES20.GL_NONE; GLES30.glDrawBuffers(1, ids, 0); GLES30.glReadBuffer(GLES20.GL_NONE)
            val st = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shPrevFb[0])
            if (st != GLES20.GL_FRAMEBUFFER_COMPLETE) freeAo()
        } catch (e: Throwable) { try { GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shPrevFb[0]); freeAo() } catch (e2: Throwable) { } }
    }
    private fun freeAo() {
        val ids = IntArray(1)
        if (aoFbo != 0) { ids[0] = aoFbo; GLES20.glDeleteFramebuffers(1, ids, 0) }
        if (aoTex != 0) { ids[0] = aoTex; GLES20.glDeleteTextures(1, ids, 0) }
        aoFbo = 0; aoTex = 0
    }
    private fun freeShadows() {
        freeAo()
        if (shFbo != 0) { shIds[0] = shFbo; GLES20.glDeleteFramebuffers(1, shIds, 0) }
        if (shTex != 0) { shIds[0] = shTex; GLES20.glDeleteTextures(1, shIds, 0) }
        if (dProg != 0) GLES20.glDeleteProgram(dProg)
        if (gProg != 0) GLES20.glDeleteProgram(gProg)
        if (dtProg != 0) GLES20.glDeleteProgram(dtProg)
        shFbo = 0; shTex = 0; dProg = 0; gProg = 0; dtProg = 0
    }

    /**
     * Before the frame's drawing: draws the shadow texture again if something changed, and binds it. Returns how strong the shadows are
     * this frame (0: none). [lx], [ly], [lz]: towards the light, in metres east, south and up.
     */
    private var shPrevZoom = 0.0; private var shPrevCx = 0.0; private var shPrevCy = 0.0; private var shFastUntil = 0L
    @Volatile private var shNewTiles = false; private var shTilesAt = 0L
    private fun shadowPass(cx: Double, cy: Double, clat: Double, zoom: Double, tilt: Double, bearing: Double, lx0: Float, ly0: Float, lz0: Float): Float {
        // (fading in between zoom 14.4 and 14.9; below 15.1 the buildings aren't yet full height, and their shadows shrink with them)
        val zt = ((zoom - 14.4) / 0.5).coerceIn(0.0, 1.0).toFloat()
        val tzS = Math.min(1.0, Math.max(0.0, zoom - 14.1)).toFloat()
        val want = if (showShadows && showBuildings && bProg != 0) lk[MapLight.SHADOW] * zt * zt * (3f - 2f * zt) else 0f
        if (want < 0.01f) return 0f
        if (shFbo == 0) { if (shTried) return 0f; shTried = true; if (!makeShadows()) return 0f }
        // (never lower than 6 degrees, or the shadows would reach out of the area)
        var lx = lx0.toDouble(); var ly = ly0.toDouble(); var lz = lz0.toDouble()
        val minZ = Math.sin(Math.toRadians(6.0))
        if (lz < minZ) { val h = Math.hypot(lx, ly); if (h < 1e-6) return 0f; lx = lx / h * Math.cos(Math.toRadians(6.0)); ly = ly / h * Math.cos(Math.toRadians(6.0)); lz = minZ }
        // the area: about the screen's width around a point a little ahead of the map's middle when it is tilted
        // (a larger area on faster devices, whose shadow picture is twice as sharp)
        val R = (320.0 * Math.pow(2.0, 17.0 - zoom)).coerceIn(150.0, if (shSize >= 2048) 1600.0 else 1100.0)
        val K = 40075016.686 * Math.cos(Math.toRadians(clat))
        val ahead = R * 0.35 * Math.sin(Math.toRadians(tilt))
        val b = Math.toRadians(bearing)
        val wmx = cx + Math.sin(b) * ahead / K; val wmy = cy - Math.cos(b) * ahead / K
        val moved = Math.hypot((wmx - shMx) * K, (wmy - shMy) * K)
        val dl = Math.abs(lx - shLast[0]) + Math.abs(ly - shLast[1]) + Math.abs(lz - shLast[2])
        if (shLm != showLandmarks) { shLm = showLandmarks; shDirty = true; aoDirty = true }
        // (trees switched on or off: shadows drawn again. New trees come with the next redraw, as the map moves, so they don't add redraws)
        val tv = if (showTrees && dtProg != 0) 1 else -2
        if (tv != shTreeVer) { shTreeVer = tv; shDirty = true }
        // (moving fast, like the zoom out to the route overview: the shadow picture would be drawn again nearly every frame, which made
        // the map choppy on a slow head unit. The shadows rest until the map slows, then come back)
        val fdz = Math.abs(zoom - shPrevZoom); val fmv = Math.hypot((cx - shPrevCx) * K, (cy - shPrevCy) * K)
        shPrevZoom = zoom; shPrevCx = cx; shPrevCy = cy
        if (fdz > 0.03 || fmv > R * 0.04) shFastUntil = android.os.SystemClock.uptimeMillis() + 300L
        if (android.os.SystemClock.uptimeMillis() < shFastUntil) return 0f
        if (shNewTiles && android.os.SystemClock.uptimeMillis() - shTilesAt > 500L) { shNewTiles = false; shTilesAt = android.os.SystemClock.uptimeMillis(); shDirty = true }
        else if (shNewTiles) requestRender()
        if (shDirty || shR == 0.0 || moved > shR / 4 || R > shR * 1.25 || R < shR * 0.8 || dl > 0.004 || Math.abs(tzS - shTz) > 0.05f) {
            shTz = tzS; shMx = wmx; shMy = wmy; shR = R; shK = K; shLast[0] = lx.toFloat(); shLast[1] = ly.toFloat(); shLast[2] = lz.toFloat(); shDirty = false
            // as the light sees it: from far off along its direction, looking at the area's middle, with no perspective
            val e = Math.asin(lz.coerceIn(-1.0, 1.0))
            val hTop = 320.0
            val V = R * Math.sin(e) + hTop * Math.cos(e)
            val D = 1.5 * R + 400.0
            val near = 50.0; val far = D + 1.5 * R + 50.0
            val upX: Float; val upY: Float; val upZ: Float
            if (lz > 0.95) { upX = 0f; upY = -1f; upZ = 0f } else { upX = 0f; upY = 0f; upZ = 1f }
            Matrix.setLookAtM(shT1, 0, (lx * D).toFloat(), (ly * D).toFloat(), (lz * D).toFloat(), 0f, 0f, 0f, upX, upY, upZ)
            Matrix.orthoM(shT2, 0, -R.toFloat(), R.toFloat(), -V.toFloat(), V.toFloat(), near.toFloat(), far.toFloat())
            Matrix.multiplyMM(shL, 0, shT2, 0, shT1, 0)
            Matrix.setIdentityM(shM, 0); Matrix.translateM(shM, 0, 0.5f, 0.5f, 0.5f); Matrix.scaleM(shM, 0, 0.5f, 0.5f, 0.5f)
            Matrix.multiplyMM(shBL, 0, shM, 0, shL, 0)
            // (half a metre's leeway, so a surface doesn't shadow itself)
            shBias = (0.5 / (far - near)).toFloat()
            GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, shPrevFb, 0)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shFbo)
            GLES20.glViewport(0, 0, shSize, shSize)
            GLES30.glBindVertexArray(0)
            GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE); GLES20.glDisable(GLES20.GL_BLEND)
            GLES20.glColorMask(false, false, false, false); GLES20.glDepthMask(true)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glDepthRangef(0f, 1f)
            GLES20.glClearDepthf(1f); GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL); GLES20.glPolygonOffset(2f, 4f)
            PerfStats.timed("shadows") { drawCasters(shL, shMx, shMy, R, K, tzS, true) }
            // and the height picture for the soft shading in gaps and corners: the same buildings and landmarks seen from straight above
            // (full height, no trees), over the same area
            // (over a wider area than the shadows, and drawn again only when the map has moved a fair way, not when the light moves:
            // about half as often, so it adds little to each redraw on a slow head unit)
            val aoMoved = Math.hypot((shMx - aoMx) * K, (shMy - aoMy) * K)
            if (aoFbo != 0 && (aoR == 0.0 || aoDirty || aoMoved > aoR * 0.28 || R * 1.4 > aoR * 1.25 || R * 1.4 < aoR * 0.8)) {
                aoDirty = false; aoMx = shMx; aoMy = shMy; aoR = R * 1.4; aoK = K
                val Ra = aoR.toFloat()
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, aoFbo)
                GLES20.glViewport(0, 0, AO_SIZE, AO_SIZE)
                GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
                GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
                Matrix.setLookAtM(shT1, 0, 0f, 0f, AO_EYE, 0f, 0f, 0f, 0f, -1f, 0f)
                Matrix.orthoM(shT2, 0, -Ra, Ra, -Ra, Ra, 0f, AO_FAR)
                Matrix.multiplyMM(aoL, 0, shT2, 0, shT1, 0)
                Matrix.setIdentityM(shM, 0); Matrix.translateM(shM, 0, 0.5f, 0.5f, 0.5f); Matrix.scaleM(shM, 0, 0.5f, 0.5f, 0.5f)
                Matrix.multiplyMM(aoBL, 0, shM, 0, aoL, 0)
                drawCasters(aoL, aoMx, aoMy, aoR, K, 1f, false)
            }
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL)
            GLES20.glColorMask(true, true, true, true)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, shPrevFb[0])
            if (viewWidthPx > 0 && viewHeightPx > 0) GLES20.glViewport(0, 0, viewWidthPx, viewHeightPx)
            shRedraws++
            if (shRedraws % 10 == 1) shNote = "shadows: ${shSize}px, drawn $shRedraws times"
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE3); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shTex)
        if (aoTex != 0) { GLES20.glActiveTexture(GLES20.GL_TEXTURE4); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, aoTex) }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        return want
    }
    /** Puts the shapes and the newest trees on the graphics chip where they aren't yet; true if there are any to draw. */
    private fun treesReady(): Boolean {
        val l = lightTrees; val f = fullTrees
        if (l == null || f == null || l.n == 0) { onLight = null; onFull = null; return false }
        if (treeGl[0] == 0) {
            GLES20.glGenBuffers(6, treeGl, 0)
            for (o in 0..1) {
                val (verts, idx, rg) = if (o == 0) TreeShapes.shapes else TreeShapes.light(DeviceClass.quick())
                if (o == 0) treeRanges = rg else lightRanges = rg
                val vb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); vb.put(verts); vb.position(0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, treeGl[3 * o]); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, verts.size * 4, vb, GLES20.GL_STATIC_DRAW)
                val ib = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); ib.put(idx); ib.position(0)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, treeGl[3 * o + 1]); GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, idx.size * 2, ib, GLES20.GL_STATIC_DRAW)
            }
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        }
        // (the two together: the full ones were picked from these light ones)
        for ((o, t) in arrayOf(f, l).withIndex()) if ((if (o == 0) onFull else onLight) !== t) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, treeGl[3 * o + 2]); t.buf.position(0)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, t.n * 16, t.buf, GLES20.GL_DYNAMIC_DRAW)
            if (o == 0) onFull = t else onLight = t
        }
        return true
    }
    /** Where the trees' distances count from (see [treeMiddle]), in metres from a place, into [treeMe]. */
    private val treeMe = FloatArray(2)
    private fun meFrom(lat: Double, lon: Double) {
        val c = cam; if (c == null) { treeMe[0] = 0f; treeMe[1] = 0f; return }
        val f = -50.0 * Math.min(1.0, Math.max(0.0, (c.tilt - 20.0) / 30.0)); val b = Math.toRadians(c.bearing)
        treeMe[0] = ((c.lon - lon) * 111320.0 * Math.cos(Math.toRadians(lat)) + Math.sin(b) * f).toFloat(); treeMe[1] = (-(c.lat - lat) * M_DEG - Math.cos(b) * f).toFloat()
    }
    /** How far the trees that only just came in have grown (0 to 1). */
    private fun grown(t: Trees): Float { val k = ((android.os.SystemClock.uptimeMillis() - t.born) / 900f).coerceIn(0f, 1f); return k * k * (3f - 2f * k) }
    /**
     * The trees on the graphics chip, the full ones and then the light ones, one shape at a time: [pos], [nrm] and [col] the attributes the
     * shapes' corners go in (-1: not wanted), [inst] the one for their places, [lod] the uniform for [TREE_GLSL]; [whole]: also those that only just came in at their full size. Unbinds the triangles.
     */
    private fun drawTreeKinds(pos: Int, nrm: Int, col: Int, inst: Int, lod: Int, whole: Boolean = false, each: ((Int) -> Unit)? = null) {
        val f = onFull ?: return; val l = onLight ?: return
        for ((o, t) in arrayOf(f, l).withIndex()) {
            val rg = if (o == 0) treeRanges else lightRanges
            if (t.n == 0 || rg.size < 2 * TREE_KINDS) continue
            GLES20.glUniform4f(lod, o.toFloat(), f.end, t.all, if (whole) 1f else grown(t))
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, treeGl[3 * o])
            GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 36, 0)
            if (nrm >= 0) GLES20.glVertexAttribPointer(nrm, 3, GLES20.GL_FLOAT, false, 36, 12)
            if (col >= 0) GLES20.glVertexAttribPointer(col, 3, GLES20.GL_FLOAT, false, 36, 24)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, treeGl[3 * o + 1])
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, treeGl[3 * o + 2])
            var from = 0
            for (k in 0 until TREE_KINDS) {
                val c = t.counts[k]
                if (c > 0 && from + c <= t.n) {
                    each?.invoke(k)
                    GLES20.glVertexAttribPointer(inst, 4, GLES20.GL_FLOAT, false, 16, from * 16)
                    GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, rg[2 * k + 1], GLES20.GL_UNSIGNED_SHORT, rg[2 * k] * 2, c)
                }
                from += c
            }
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    /** Draws the buildings, landmarks and (with [trees]) trees around the shadow area's middle into the bound depth picture, from [base]. */
    private fun drawCasters(base: FloatArray, cmx: Double, cmy: Double, R: Double, K: Double, tz: Float, trees: Boolean) {
        GLES20.glUseProgram(dProg)
        GLES20.glEnableVertexAttribArray(dPos)
        // our own buildings near the middle (the distant blocks are outside the area anyway)
        GLES20.glUniform1f(dQ, BuildingMesh.Q.toFloat())
        val tileW = K / (1 shl buildings.Z)
        for (t in buildings.tiles.values) {
            if (t.dead || t.gl.isEmpty()) continue
            val dx = ((t.lon + 180.0) / 360.0 - cmx) * K; val dy = (mercY(t.lat) - cmy) * K
            if (Math.abs(dx) > R + tileW || Math.abs(dy) > R + tileW) continue
            System.arraycopy(base, 0, shM, 0, 16); Matrix.translateM(shM, 0, dx.toFloat(), dy.toFloat(), 0f)
            if (tz < 1f) Matrix.scaleM(shM, 0, 1f, 1f, Math.max(tz, 0.01f))
            GLES20.glUniformMatrix4fv(dMvp, 1, false, shM, 0)
            for (i in t.gl.indices) {
                val g = t.gl[i]; val b = t.blocks.getOrNull(i) ?: continue
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, g[0])
                GLES20.glVertexAttribPointer(dPos, 3, GLES20.GL_SHORT, false, BuildingMesh.STRIDE, 0)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, g[1])
                // (only the blocks inside the picture, or near enough for a long shadow to reach into it)
                var from = 0; var many = 0
                for (k in 0..b.n) {
                    if (k < b.n) {
                        val o = 5 * k; val m = R + 250.0 + b.box[o + 4]
                        if (dx + b.box[o + 2] > -m && dx + b.box[o] < m && dy + b.box[o + 3] > -m && dy + b.box[o + 1] < m) { if (many == 0) from = b.at[4 * k]; many = b.at[4 * k] + b.at[4 * k + 1] - from; continue }
                    }
                    if (many > 0) GLES20.glDrawElements(GLES20.GL_TRIANGLES, many, GLES20.GL_UNSIGNED_SHORT, from * 2)
                    many = 0
                }
            }
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        // and the landmarks
        if (showLandmarks) for (m in models) {
            val full = m.data != null && m.vbo != 0
            val vbo = if (full) m.vbo else if (m.far != null) m.farVbo else 0
            if (vbo == 0) continue
            val dx = (m.mx - cmx) * K; val dy = (m.my - cmy) * K
            if (Math.abs(dx) > R + m.top + 200 || Math.abs(dy) > R + m.top + 200) continue
            System.arraycopy(base, 0, shM, 0, 16); Matrix.translateM(shM, 0, dx.toFloat(), dy.toFloat(), 0f)
            GLES20.glUniformMatrix4fv(dMvp, 1, false, shM, 0); GLES20.glUniform1f(dQ, m.q)
            // (the tiny copy where the shadow picture is too coarse to show the difference)
            val tiny = m.tinyVbo != 0 && m.across / LandmarkMath.STEPS < 2.0 * 2.0 * R / Math.max(1, shSize)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, if (tiny) m.tinyVbo else vbo)
            GLES20.glVertexAttribPointer(dPos, 3, GLES20.GL_SHORT, false, 12, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, if (tiny) m.tinyCount else if (full) m.count else m.farCount)
        }
        GLES20.glDisableVertexAttribArray(dPos)
        // and the trees (once their shapes are on the graphics chip, which drawing them does the first time)
        val lt = onLight
        if (trees && showTrees && dtProg != 0 && treeGl[0] != 0 && lt != null) {
            GLES20.glUseProgram(dtProg)
            val tdx = ((lt.lon + 180.0) / 360.0 - cmx) * K; val tdy = (mercY(lt.lat) - cmy) * K
            System.arraycopy(base, 0, shM, 0, 16); Matrix.translateM(shM, 0, tdx.toFloat(), tdy.toFloat(), 0f)
            GLES20.glUniformMatrix4fv(dtMvp, 1, false, shM, 0)
            meFrom(lt.lat, lt.lon); GLES20.glUniform2f(dtMe, treeMe[0], treeMe[1])
            GLES20.glEnableVertexAttribArray(dtInst)
            GLES30.glVertexAttribDivisor(dtInst, 1)
            GLES20.glEnableVertexAttribArray(dtPos)
            // (at their full size: the shadows are not drawn again as new trees grow)
            drawTreeKinds(dtPos, -1, -1, dtInst, dtLod, true)
            GLES30.glVertexAttribDivisor(dtInst, 0); GLES20.glDisableVertexAttribArray(dtInst); GLES20.glDisableVertexAttribArray(dtPos)
        }
    }

    /** The matrix (into [shM]) from metres around a point to the shadow texture. */
    /** The matrix (into [aoM]) from metres around a point to the height picture. */
    private fun aoMatrix(mx: Double, my: Double) {
        System.arraycopy(aoBL, 0, aoM, 0, 16)
        Matrix.translateM(aoM, 0, ((mx - aoMx) * aoK).toFloat(), ((my - aoMy) * aoK).toFloat(), 0f)
    }
    private fun shadowMatrix(mx: Double, my: Double) {
        System.arraycopy(shBL, 0, shM, 0, 16)
        Matrix.translateM(shM, 0, ((mx - shMx) * shK).toFloat(), ((my - shMy) * shK).toFloat(), 0f)
    }

    fun nativeInit() {
        initTries++; nInit++; lastTryFrame = frames
        try {
            chip.forget()
            prog = 0; skyProg = 0; skyTried = false; cloudTex = 0; capProg = 0; capTried = false; wxProg = 0; wxTried = false; rainLook.forget(); sleigh.forget(); street.forget()
            dProg = 0; gProg = 0; dtProg = 0; aoTex = 0; aoFbo = 0; shTex = 0; shFbo = 0; shTried = false; shDirty = true; shR = 0.0
            for (m in models) { m.qid = 0; m.qPending = false; for (k in 0 until 4) { m.pq[k] = 0; m.pPend[k] = false }; m.vbo = 0; m.lineVbo = 0; m.farVbo = 0; m.tinyVbo = 0; m.occVbo = 0; m.occVboVer = -1 }
            val v = shader(GLES20.GL_VERTEX_SHADER, vs); val f = shader(GLES20.GL_FRAGMENT_SHADER, fs)
            if (v == 0 || f == 0) { if (v != 0) GLES20.glDeleteShader(v); if (f != 0) GLES20.glDeleteShader(f); initState = "shader failed"; return }
            val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
            GLES20.glDeleteShader(v); GLES20.glDeleteShader(f)
            aPos = GLES20.glGetAttribLocation(p, "a_pos"); aNrm = GLES20.glGetAttribLocation(p, "a_nrm"); aCol = GLES20.glGetAttribLocation(p, "a_col")
            uMvp = GLES20.glGetUniformLocation(p, "u_mvp"); uQ = GLES20.glGetUniformLocation(p, "u_q"); uTop = GLES20.glGetUniformLocation(p, "u_top")
            uTint = GLES20.glGetUniformLocation(p, "u_tint"); uNight = GLES20.glGetUniformLocation(p, "u_night"); uLight = GLES20.glGetUniformLocation(p, "u_light"); uAlpha = GLES20.glGetUniformLocation(p, "u_alpha")
            uHaze = GLES20.glGetUniformLocation(p, "u_haze"); uFog = GLES20.glGetUniformLocation(p, "u_fog"); uGk = GLES20.glGetUniformLocation(p, "u_gk"); uEdge = GLES20.glGetUniformLocation(p, "u_edge")
            uSun = GLES20.glGetUniformLocation(p, "u_sun"); uShade = GLES20.glGetUniformLocation(p, "u_shade")
            uWarm = GLES20.glGetUniformLocation(p, "u_warm"); uShm = GLES20.glGetUniformLocation(p, "u_shm"); uShTex = GLES20.glGetUniformLocation(p, "u_shtex")
            uShs = GLES20.glGetUniformLocation(p, "u_shs"); uShTx = GLES20.glGetUniformLocation(p, "u_shtx"); uShB = GLES20.glGetUniformLocation(p, "u_shb")
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
            if (ok[0] == 0) { initDetail = "link: " + (GLES20.glGetProgramInfoLog(p) ?: "").trim().take(140); GLES20.glDeleteProgram(p); initState = "link failed"; return }
            prog = p
            initState = "ready"; initDetail = ""
            // the trees' own program (if it fails, the landmarks still draw; the status line says so)
            treeGl.fill(0); onLight = null; onFull = null; areaVbo = 0; areaVboVer = -1; tProg = 0; dressGl.fill(0); dressGlSeason = 0; dressOn = null
            val tv0 = shader(GLES20.GL_VERTEX_SHADER, tvs); val tf0 = shader(GLES20.GL_FRAGMENT_SHADER, tfs)
            if (tv0 != 0 && tf0 != 0) {
                val tp = GLES20.glCreateProgram(); GLES20.glAttachShader(tp, tv0); GLES20.glAttachShader(tp, tf0); GLES20.glLinkProgram(tp)
                val tok = IntArray(1); GLES20.glGetProgramiv(tp, GLES20.GL_LINK_STATUS, tok, 0)
                if (tok[0] != 0) {
                    tPos = GLES20.glGetAttribLocation(tp, "a_pos"); tNrm = GLES20.glGetAttribLocation(tp, "a_nrm"); tCol = GLES20.glGetAttribLocation(tp, "a_col"); tInst = GLES20.glGetAttribLocation(tp, "a_inst")
                    tMvp = GLES20.glGetUniformLocation(tp, "u_mvp"); tLight = GLES20.glGetUniformLocation(tp, "u_light"); tNight = GLES20.glGetUniformLocation(tp, "u_night"); tAlpha = GLES20.glGetUniformLocation(tp, "u_alpha")
                    tHaze = GLES20.glGetUniformLocation(tp, "u_haze"); tFog = GLES20.glGetUniformLocation(tp, "u_fog")
                    tPart = GLES20.glGetUniformLocation(tp, "u_part"); tLeaves = GLES20.glGetUniformLocation(tp, "u_leaves"); tSnow = GLES20.glGetUniformLocation(tp, "u_snow"); tNear = GLES20.glGetUniformLocation(tp, "u_near"); tLod = GLES20.glGetUniformLocation(tp, "u_lod"); tPx = GLES20.glGetUniformLocation(tp, "u_px")
                    tSun = GLES20.glGetUniformLocation(tp, "u_sun"); tShade = GLES20.glGetUniformLocation(tp, "u_shade")
                    tProg = tp
                } else { treeNote = "trees: link failed"; GLES20.glDeleteProgram(tp) }
            } else treeNote = "trees: shader failed"
            if (tv0 != 0) GLES20.glDeleteShader(tv0); if (tf0 != 0) GLES20.glDeleteShader(tf0)
            // our own buildings' program (without it the map draws its own, as before)
            bProg = 0
            val bv0 = shader(GLES20.GL_VERTEX_SHADER, bvs); val bf0 = shader(GLES20.GL_FRAGMENT_SHADER, bfs)
            if (bv0 != 0 && bf0 != 0) {
                val bp = GLES20.glCreateProgram(); GLES20.glAttachShader(bp, bv0); GLES20.glAttachShader(bp, bf0); GLES20.glLinkProgram(bp)
                val bok = IntArray(1); GLES20.glGetProgramiv(bp, GLES20.GL_LINK_STATUS, bok, 0)
                if (bok[0] != 0) {
                    bPos = GLES20.glGetAttribLocation(bp, "a_pos"); bNrm = GLES20.glGetAttribLocation(bp, "a_nrm"); bExt = GLES20.glGetAttribLocation(bp, "a_ext")
                    bMvp = GLES20.glGetUniformLocation(bp, "u_mvp"); bQ = GLES20.glGetUniformLocation(bp, "u_q"); bLight = GLES20.glGetUniformLocation(bp, "u_light")
                    bNight = GLES20.glGetUniformLocation(bp, "u_night"); bCol = GLES20.glGetUniformLocation(bp, "u_cols"); bPass = GLES20.glGetUniformLocation(bp, "u_pass")
                    bHaze = GLES20.glGetUniformLocation(bp, "u_haze"); bFog = GLES20.glGetUniformLocation(bp, "u_fog")
                    bSun = GLES20.glGetUniformLocation(bp, "u_sun"); bShade = GLES20.glGetUniformLocation(bp, "u_shade"); bWarm = GLES20.glGetUniformLocation(bp, "u_warm")
                    bShm = GLES20.glGetUniformLocation(bp, "u_shm"); bShTex = GLES20.glGetUniformLocation(bp, "u_shtex"); bShs = GLES20.glGetUniformLocation(bp, "u_shs")
                    bShTx = GLES20.glGetUniformLocation(bp, "u_shtx"); bShB = GLES20.glGetUniformLocation(bp, "u_shb")
                    bAom = GLES20.glGetUniformLocation(bp, "u_aom"); bAoTex = GLES20.glGetUniformLocation(bp, "u_aotex"); bAos = GLES20.glGetUniformLocation(bp, "u_aos")
                    bAox = GLES20.glGetUniformLocation(bp, "u_aox"); bAoy = GLES20.glGetUniformLocation(bp, "u_aoy"); bAot = GLES20.glGetUniformLocation(bp, "u_aot")
                    bPal = GLES20.glGetUniformLocation(bp, "u_pal"); bWin = GLES20.glGetUniformLocation(bp, "u_win"); bWinK = GLES20.glGetUniformLocation(bp, "u_winK"); bEdge = GLES20.glGetUniformLocation(bp, "u_edge"); bWinD = GLES20.glGetUniformLocation(bp, "u_winD"); bGk = GLES20.glGetUniformLocation(bp, "u_gk")
                    bSee = GLES20.glGetUniformLocation(bp, "u_see"); bPast = GLES20.glGetUniformLocation(bp, "u_past"); bEye = GLES20.glGetUniformLocation(bp, "u_eye")
                    bProg = bp
                } else { bNote = "buildings: link failed " + (GLES20.glGetProgramInfoLog(bp) ?: "").trim().take(80); GLES20.glDeleteProgram(bp) }
            } else bNote = "buildings: shader failed $initDetail"
            if (bv0 != 0) GLES20.glDeleteShader(bv0); if (bf0 != 0) GLES20.glDeleteShader(bf0)
            buildings.contextReset(); farBuildings.contextReset()
            // the soft ground shadows' own program (without it there are just no shadows)
            sProg = 0; shadowVbo = 0
            val sv0 = shader(GLES20.GL_VERTEX_SHADER, svs); val sf0 = shader(GLES20.GL_FRAGMENT_SHADER, sfs)
            if (sv0 != 0 && sf0 != 0) {
                val sp = GLES20.glCreateProgram(); GLES20.glAttachShader(sp, sv0); GLES20.glAttachShader(sp, sf0); GLES20.glLinkProgram(sp)
                val sok = IntArray(1); GLES20.glGetProgramiv(sp, GLES20.GL_LINK_STATUS, sok, 0)
                if (sok[0] != 0) {
                    sCorner = GLES20.glGetAttribLocation(sp, "a_corner"); sInst = GLES20.glGetAttribLocation(sp, "a_inst")
                    sMvp = GLES20.glGetUniformLocation(sp, "u_mvp"); sMode = GLES20.glGetUniformLocation(sp, "u_mode"); sBox = GLES20.glGetUniformLocation(sp, "u_box"); sStrength = GLES20.glGetUniformLocation(sp, "u_strength"); sMe = GLES20.glGetUniformLocation(sp, "u_me"); sLod = GLES20.glGetUniformLocation(sp, "u_lod")
                    sProg = sp
                } else GLES20.glDeleteProgram(sp)
            }
            if (sv0 != 0) GLES20.glDeleteShader(sv0); if (sf0 != 0) GLES20.glDeleteShader(sf0)
            initDetail = ""
        } catch (e: Throwable) { initState = "init ${e.javaClass.simpleName}" }
    }

    /** MapLibre: its drawing context was lost (the buffers went with it; the models in memory are uploaded again). */
    // your car or arrow, as this frame left it for [CarOnTop]
    private var carAnchor: ((Double, Double) -> FloatArray)? = null
    private var carZoom = 0.0; private var carPpm = 1.0; private var carHaze: FloatArray? = null; private var carFrame = -1
    /** Set once the top layer is in the map (the car is then drawn there, not with the buildings). */
    @Volatile var carOnTopAdded = false

    /** Your car or arrow, with a depth of its own (the map's drawing state set as it needs). */
    private fun drawCar() {
        val a = carAnchor ?: return; val hz = carHaze ?: return
        if (viewWidthPx > 0 && viewHeightPx > 0) GLES20.glViewport(0, 0, viewWidthPx, viewHeightPx)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthRangef(0f, 1f); GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glColorMask(true, true, true, true)
        GLES20.glClearDepthf(1f); GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        try { street.draw(a, carZoom, carPpm, fullDens.toDouble(), false, true, stLight, stSun, stShade, night, hz, stFog) } catch (e: Throwable) { }
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(0)
    }

    /**
     * The map's top layer: your 3D car or arrow over the route line, its turn arrows and the labels. It draws with what the building
     * layer worked out earlier in the same frame (nothing if that layer drew nothing this frame).
     */
    class CarOnTop(private val owner: LandmarkLayer) {
        fun nativeInit() {}
        fun nativeRender(@Suppress("UNUSED_PARAMETER") p: DoubleArray) {
            if (owner.carFrame != owner.frames || owner.street.car == null) return
            try { owner.drawCar() } catch (e: Throwable) { }
        }
        fun nativeContextLost() {}
        fun nativeDeinit() {}
    }

    fun nativeContextLost() {
        // (only counted: after a real loss MapLibre calls initialize again, which re-makes the program and every buffer)
        nLost++
    }

    /** MapLibre: the layer is being removed (its drawing context is current). */
    fun nativeDeinit() {
        nDeinit++
        try {
            for (m in models) {
                if (m.vbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.vbo), 0); m.vbo = 0 }
                if (m.lineVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.lineVbo), 0); m.lineVbo = 0 }
                if (m.tinyVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.tinyVbo), 0); m.tinyVbo = 0 }
                if (m.farVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.farVbo), 0); m.farVbo = 0 }
                if (m.occVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.occVbo), 0); m.occVbo = 0; m.occVboVer = -1 }
            }
            if (prog != 0) GLES20.glDeleteProgram(prog)
            street.free()
            for (b in treeGl + intArrayOf(areaVbo, shadowVbo)) if (b != 0) GLES20.glDeleteBuffers(1, intArrayOf(b), 0)
            if (tProg != 0) GLES20.glDeleteProgram(tProg)
            if (sProg != 0) GLES20.glDeleteProgram(sProg)
            if (bProg != 0) GLES20.glDeleteProgram(bProg)
            // (the sky's too: the layer is removed and added again each time the map switches between its day and night colours)
            if (skyProg != 0) GLES20.glDeleteProgram(skyProg)
            if (cloudTex != 0) GLES20.glDeleteTextures(1, intArrayOf(cloudTex), 0)
            if (capProg != 0) GLES20.glDeleteProgram(capProg)
            if (wxProg != 0) GLES20.glDeleteProgram(wxProg)
            rainLook.free()
            freeShadows()
            for (mgr in arrayOf(buildings, farBuildings)) {
                for (t in mgr.tiles.values) freeTile(t)
                while (true) { val t = mgr.gone.poll() ?: break; freeTile(t) }
            }
        } catch (e: Throwable) { }
        prog = 0; tProg = 0; sProg = 0; bProg = 0; skyProg = 0; skyTried = false; cloudTex = 0; capProg = 0; capTried = false; wxProg = 0; wxTried = false; dProg = 0; gProg = 0; dtProg = 0; aoTex = 0; aoFbo = 0; shTex = 0; shFbo = 0; shTried = false; shadowVbo = 0; treeGl.fill(0); onLight = null; onFull = null; areaVbo = 0; areaVboVer = -1
    }

    /**
     * MapLibre: draw now. [p]: width, height, latitude, longitude, zoom, bearing, pitch, field of view, then the map's 4x4 projection
     * (column by column, for world positions in the map's pixels at this zoom).
     */
    fun nativeRender(p: DoubleArray) {
        frames++
        // set up (again) from inside a drawing call, where the map's drawing context is surely current: MapLibre may announce the layer
        // before that, and a failed set-up is retried a few times, a second apart, rather than every frame (which would slow the map)
        // (straight away if the last set-up worked and the program was dropped since: the map may only be re-making its drawing state)
        if (prog == 0 && frames - lastTryFrame >= (if (initState == "ready") 3 else 60)) nativeInit()
        val t0 = System.nanoTime()
        checking = android.os.SystemClock.uptimeMillis() < checkUntil
        if (checking && prog != 0) for (m in models) if (m.qPending && m.qid != 0) try {
            val r = IntArray(1)
            GLES30.glGetQueryObjectuiv(m.qid, GLES30.GL_QUERY_RESULT_AVAILABLE, r, 0)
            if (r[0] != 0) { GLES30.glGetQueryObjectuiv(m.qid, GLES30.GL_QUERY_RESULT, r, 0); m.qPending = false; m.ckSeen = r[0]; m.cQ++; if (r[0] == 0) m.cHid++ }
        } catch (e: Throwable) { m.qPending = false }
        if (checking && prog != 0) for (m in models) for (k in 0 until 4) if (m.pPend[k] && m.pq[k] != 0) try {
            val r = IntArray(1)
            GLES30.glGetQueryObjectuiv(m.pq[k], GLES30.GL_QUERY_RESULT_AVAILABLE, r, 0)
            if (r[0] != 0) { GLES30.glGetQueryObjectuiv(m.pq[k], GLES30.GL_QUERY_RESULT, r, 0); m.pPend[k] = false; m.pRuns[k]++; if (r[0] == 0) m.pHid[k]++ }
        } catch (e: Throwable) { m.pPend[k] = false }
        try { chip.frame(frames) } catch (e: Throwable) { }
        try { draw(p) } catch (e: Throwable) {
            drawMode = "draw ${e.javaClass.simpleName}"
            val at = e.stackTrace.firstOrNull { it.className.contains("headunit") }
            lastEx = e.javaClass.simpleName + ": " + (e.message ?: "").take(60) + (if (at != null) " at ${at.fileName}:${at.lineNumber}" else "")
        }
        // (after every frame, even one with nothing of ours to draw: no labels above the horizon)
        if (prog != 0) try { drawCap(cam?.tilt ?: p[6]) } catch (e: Throwable) { skyNote = "cap: ${e.javaClass.simpleName}" }
        if (prog != 0) try { drawWeather() } catch (e: Throwable) { skyNote = "weather: ${e.javaClass.simpleName}" }
        val dt = System.nanoTime() - t0
        drawNs = (drawNs * 7 + dt) / 8
        if (frames % 60 == 0) worstNs = dt else if (dt > worstNs) worstNs = dt
    }

    /** Our own camera maths (the map's, as in mapbox-gl-js), camera-centred, in points; used until MapLibre's projection checks out, and to check it. */
    private fun ownMatrix(wp: Double, hp: Double, fov: Double, tilt: Double, bearing: Double, padX: Double = 0.0, padY: Double = 0.0) {
        val camDist = 0.5 * hp / Math.tan(fov / 2)
        Matrix.perspectiveM(vp, 0, Math.toDegrees(fov).toFloat(), (wp / hp).toFloat(), (hp / 50).toFloat(), (camDist * 12).toFloat())
        // the middle of the view moved by the camera's padding, as MapLibre does it (without this, with your arrow kept low on the
        // main screen, the buildings slid against the roads as the map moved)
        vp[8] = (-padX).toFloat(); vp[9] = padY.toFloat()
        Matrix.scaleM(vp, 0, 1f, -1f, 1f)
        Matrix.translateM(vp, 0, 0f, 0f, -camDist.toFloat())
        Matrix.rotateM(vp, 0, tilt.toFloat(), 1f, 0f, 0f)
        Matrix.rotateM(vp, 0, (-bearing).toFloat(), 0f, 0f, 1f)
    }

    /** Screen position (x, y in -1..1) of a point through MapLibre's projection [P]: world pixels x, y and height z. */
    private fun ndcMap(x: Double, y: Double, z: Double, out: DoubleArray) {
        val cx = P[0] * x + P[4] * y + P[8] * z + P[12]
        val cy = P[1] * x + P[5] * y + P[9] * z + P[13]
        val cw = P[3] * x + P[7] * y + P[11] * z + P[15]
        out[0] = cx / cw; out[1] = cy / cw; out[2] = cw
    }
    private fun ndcOwn(x: Float, y: Float, z: Float, out: DoubleArray) {
        tv[0] = x; tv[1] = y; tv[2] = z; tv[3] = 1f
        Matrix.multiplyMV(tc, 0, vp, 0, tv, 0)
        out[0] = (tc[0] / tc[3]).toDouble(); out[1] = (tc[1] / tc[3]).toDouble(); out[2] = tc[3].toDouble()
    }
    private val a1 = DoubleArray(3); private val a2 = DoubleArray(3)
    private var drawn = 0

    private fun draw(p: DoubleArray) {
        stepLook()
        val c = cam
        if (frames % 120 == 1) given = String.format(java.util.Locale.US, "%.0f x %.0f, %.3f %.3f, zoom %.2f, bearing %.0f, tilt %.0f, fov %.2f", p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7]) +
            (if (c != null) String.format(java.util.Locale.US, "; camera zoom %.2f", c.zoom) else "")
        // the zoom, centre and tilt come from the map's camera as last copied (the numbers MapLibre passes here didn't match it on a phone);
        // MapLibre's own numbers are used only if there is no camera yet
        // (MapLibre's numbers, when they match the map view's size and the camera's zoom, are used as they are exactly this frame's)
        val fromMap = viewHeightPx > 0 && p[1] > 1 && Math.abs(p[2]) <= 85 && p[4] > 1 && p[4] < 23 &&
            (Math.abs(p[1] - viewHeightPx) < 2 || Math.abs(p[1] - viewHeightPx / pxDens) < 2) &&
            (c == null || Math.abs(p[4] - c.zoom) < 1.0)
        val zoom = if (fromMap) p[4] else c?.zoom ?: p[4]
        // like Mapbox's landmarks, the models fade in (not grow) as you zoom in, fully solid by zoom 13.5 (before the ordinary 3D buildings)
        val t = Math.min(1.0, Math.max(0.0, (zoom - 12.8) / 0.7))
        val alpha = (t * t * (3 - 2 * t)).toFloat()
        val nowE = android.os.SystemClock.uptimeMillis()
        for (m in models) if (m.evict) {   // models the map has moved away from: let go of their buffers
            // (but not before its distant copy is ready, for up to eight seconds, so it doesn't vanish in between)
            if ((m.far == null || m.farVbo == 0) && !(m.farFailed && m.far == null)) { if (m.evictAt == 0L) m.evictAt = nowE; if (nowE - m.evictAt < 8000L) continue }
            m.evictAt = 0L
            if (m.vbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.vbo), 0); m.vbo = 0 }
            if (m.lineVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.lineVbo), 0); m.lineVbo = 0 }
            if (m.occVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.occVbo), 0); m.occVbo = 0 }
            m.occ = null; m.occN = 0
            m.data = null; m.count = 0; m.lines = null; m.lineCount = 0; m.evict = false; shNewTiles = true
            if (m.far == null) freeTiny(m)
        }
        for (m in models) if (m.evictFar) {
            if (m.farVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.farVbo), 0); m.farVbo = 0 }
            m.far = null; m.farCount = 0; m.evictFar = false
            if (m.data == null) freeTiny(m)
        }
        // our own buildings let go (the map moved away from them): free their buffers
        for (mgr in arrayOf(buildings, farBuildings)) while (true) { val t = mgr.gone.poll() ?: break; freeTile(t) }
        // trees fade in close up, with the map's 3D buildings
        val tt = Math.min(1.0, Math.max(0.0, (zoom - 14.6) / 0.6))
        val treeAlpha = if (tProg != 0 && (treeN > 0 || (dress?.n ?: 0) > 0)) (tt * tt * (3 - 2 * tt)).toFloat() else 0f
        run {
            // (the horizon's own colour takes the haze's place as it comes into view, never at the usual tilt)
            val k = (((c?.tilt ?: p[6]) - 63.0) / 9.0).coerceIn(0.0, 1.0).toFloat()
            for (i in 0..2) haze[i] = lk[MapLight.HAZE + i] + (lk[MapLight.LOW + i] - lk[MapLight.HAZE + i]) * k
        }
        if (prog != 0) try { drawSky(c?.tilt ?: p[6]) } catch (e: Throwable) { skyNote = "sky: ${e.javaClass.simpleName}" }
        val bOn = showBuildings && bProg != 0 && zoom >= 14.1 && (buildings.tiles.isNotEmpty() || farBuildings.tiles.isNotEmpty())
        if (prog == 0 || !groundReady || ((!showLandmarks || models.isEmpty() || alpha <= 0.01f) && (!showTrees || treeAlpha <= 0.01f) && !bOn && !street.anything)) {
            cSkip++; cFramesAll++; skipWhy = "nothing to draw at this zoom"
            drawnLast = 0; earlyExit = if (prog == 0) "no program" else if (models.isEmpty()) "no models" else "zoom ${"%.2f".format(java.util.Locale.US, zoom)} too far out"
            if (prog != 0) drawMode = if (alpha <= 0.01f) "zoom in to see them" else drawMode; return
        }
        earlyExit = ""

        // sizes in points (MapLibre may give pixels)
        val density = pxDens.toDouble()
        var wp = p[0]; var hp = p[1]
        val vh = viewHeightPx.toDouble(); val vw = viewWidthPx.toDouble()
        val plausible = vh > 0 && (Math.abs(hp - vh) < 2 || Math.abs(hp - vh / density) < 2)
        if (vh > 0 && !plausible) { wp = vw; hp = vh }
        if (vh > 0 && density > 1.01 && Math.abs(hp - vh) < Math.abs(hp - vh / density)) { wp /= density; hp /= density }
        if (wp < 1 || hp < 1) { earlyExit = "no screen size"; return }
        val fov = if (plausible && p[7] > 3.2 && p[7] < 120) Math.toRadians(p[7]) else if (plausible && p[7] > 0.05 && p[7] < 2.5) p[7] else 0.6435011087932844
        val clat = if (fromMap) p[2] else c?.lat ?: p[2]; val clon = if (fromMap) p[3] else c?.lon ?: p[3]
        val worldSize = 512.0 * Math.pow(2.0, zoom)
        val cx = (clon + 180.0) / 360.0
        val cy = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(clat) / 2)) / (2 * Math.PI)
        val tilt = c?.tilt ?: p[6]; val bearing = c?.bearing ?: 0.0
        ownMatrix(wp, hp, fov, tilt, bearing, c?.padX ?: 0.0, c?.padY ?: 0.0)
        for (i in 0 until 16) P[i] = p[8 + i]

        // check MapLibre's projection against ours (both from this frame's centre; ours uses the camera's tilt and bearing as last seen, so only
        // while those agree): a point 100 m east, and 100 m up (in metres or in pixels)
        val ppm0 = worldSize / (40075016.686 * Math.cos(Math.toRadians(clat)))
        if (!useMap) {
            val X = cx * worldSize; val Y = cy * worldSize; val d = 100 * ppm0
            ndcMap(X + d, Y, 0.0, a1); ndcOwn(d.toFloat(), 0f, 0f, a2)
            val okXY = a1[2] > 0 && Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
            ndcMap(X, Y + d, 0.0, a1); ndcOwn(0f, d.toFloat(), 0f, a2)
            val okXY2 = okXY && Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
            if (okXY2) {
                ndcOwn(0f, 0f, d.toFloat(), a2)
                ndcMap(X, Y, 100.0, a1); val mOk = Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
                ndcMap(X, Y, d, a1); val pOk = Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
                if (mOk || pOk) { zMetres = mOk; if (++agreed >= 3) useMap = true } else agreed = 0
            } else agreed = 0
            drawMode = if (useMap) "in the map" else "in the map (own camera)"
        } else drawMode = "in the map"

        // (heights are in metres at the map's middle: read from the map itself when zoomed far out, where the middle can be past the pole)
        val zPpm = if (useMap && zMetres && zoom < 8.0) LandmarkMath.heightScale(P, 1.0 / Math.tan(fov / 2) / (wp / hp), ppm0) else ppm0

        // the state MapLibre leaves can be anything: set everything we rely on
        if (frames % 120 == 2) {
            val vp4 = IntArray(4); GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, vp4, 0)
            val fb = IntArray(1); GLES20.glGetIntegerv(GLES30.GL_FRAMEBUFFER_BINDING, fb, 0)
            val db = IntArray(1); GLES20.glGetIntegerv(GLES20.GL_DEPTH_BITS, db, 0)
            glState = "viewport ${vp4[0]},${vp4[1]} ${vp4[2]}x${vp4[3]} (view ${viewWidthPx}x${viewHeightPx}), framebuffer ${fb[0]}, depth bits ${db[0]}"
        }
        // the light: from where the sun (or moon) really is in the sky, fixed to the ground, so it stays put as the map turns (the
        // buildings are in metres east, south and up)
        val az = Math.toRadians(lk[MapLight.AZIMUTH].toDouble()); val po = Math.toRadians(lk[MapLight.POLAR].toDouble())
        val lx = Math.sin(az) * Math.sin(po); val ly = -Math.cos(az) * Math.sin(po); val lz0 = Math.cos(po)
        val ll = Math.sqrt(lx * lx + ly * ly + lz0 * lz0)
        val lgx = (lx / ll).toFloat(); val lgy = (ly / ll).toFloat(); val lgz = (lz0 / ll).toFloat()
        // the shadows (their texture drawn again only when something changed)
        val shs = try { shadowPass(cx, cy, clat, zoom, tilt, bearing, lgx, lgy, lgz) } catch (e: Throwable) { shNote = "shadows: ${e.javaClass.simpleName}"; 0f }
        // draw over the whole map view, whatever viewport the map last left (its numbers for this layer arrive as zeros)
        if (viewWidthPx > 0 && viewHeightPx > 0) GLES20.glViewport(0, 0, viewWidthPx, viewHeightPx)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthRangef(0f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LESS)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        val reach = hp * 10   // (the view at 60 degrees tilt reaches about this far, in map points)
        GLES20.glUseProgram(prog)
        val tn = tint; GLES20.glUniform3f(uTint, tn[0], tn[1], tn[2]); GLES20.glUniform1f(uNight, night)
        GLES20.glUniform3f(uLight, lgx, lgy, lgz)
        // (dusk's warm stone landmarks; night's cool grey)
        GLES20.glUniform1f(uWarm, lk[MapLight.WARM])
        // (no shadows looked up until the landmarks' own colour pass)
        GLES20.glUniform1f(uShs, 0f); GLES20.glUniform1i(uShTex, 3); GLES20.glUniform1f(uShTx, if (shSize > 0) 1f / shSize else 0f); GLES20.glUniform1f(uShB, shBias)
        GLES20.glUniform3f(uSun, lk[MapLight.SUN], lk[MapLight.SUN + 1], lk[MapLight.SUN + 2]); GLES20.glUniform3f(uShade, lk[MapLight.SHADE], lk[MapLight.SHADE + 1], lk[MapLight.SHADE + 2])
        GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
        val fy = (1.0 / Math.tan(fov / 2)).toFloat(); val fmax = Math.max(fy, fy / (wp / hp).toFloat())
        val now = android.os.SystemClock.uptimeMillis()
        var fading = false
        val alphaNow = alpha
        // haze with distance: from about two and a half times the distance to the map's centre, up to 40% when the map is tilted well over
        val wc = if (useMap) { ndcMap(cx * worldSize, cy * worldSize, 0.0, a1); a1[2] } else { ndcOwn(0f, 0f, 0f, a2); a2[2] }
        val fogMax = fogMaxFor(tilt)
        val hz = haze
        // (metres a screen pixel covers, per unit of depth: the window panes fade out where they would shimmer)
        GLES20.glUniform1f(uGk, (1.0 / (ppm0 * pxDens) / Math.max(wc, 1e-6)).toFloat())
        GLES20.glUniform3f(uHaze, hz[0], hz[1], hz[2]); GLES20.glUniform3f(uFog, (wc * FOG_S).toFloat(), (wc * FOG_E).toFloat(), fogMax)
        GLES20.glUniform1f(uEdge, 0f)
        if (lineW == 0f) {
            // (lines a little over a pixel on sharp screens, where the graphics chip allows it)
            val r = FloatArray(2); GLES20.glGetFloatv(GLES20.GL_ALIASED_LINE_WIDTH_RANGE, r, 0)
            lineW = Math.max(1f, Math.min(Math.max(r[1], 1f), pxDens * 0.6f))
        }

        // where a model stands: its matrix (into [mv]), or false if it is off the screen, behind the camera or too small to see
        fun place(m: Model): Boolean {
            val dx = ((m.mx - cx) * worldSize); val dy = ((m.my - cy) * worldSize)
            if (Math.abs(dx) > reach || Math.abs(dy) > reach) { rFar++; m.ckWhy = "out of reach"; return false }
            // metres to map points at the model's latitude, the same for width, depth and height
            val ppm = worldSize / (40075016.686 * Math.cos(Math.toRadians(m.lat)))
            val cw: Double; val ccx: Double; val ccy: Double
            if (useMap) {
                val X = m.mx * worldSize; val Y = m.my * worldSize; val zs = if (zMetres) 1.0 else ppm
                for (r in 0 until 4) {
                    M[r] = P[r] * ppm; M[4 + r] = P[4 + r] * ppm; M[8 + r] = P[8 + r] * zs
                    M[12 + r] = P[r] * X + P[4 + r] * Y + P[12 + r]
                }
                ccx = M[12]; ccy = M[13]; cw = M[15]
                for (i in 0 until 16) mv[i] = M[i].toFloat()
            } else {
                System.arraycopy(vp, 0, tmp, 0, 16)
                Matrix.translateM(tmp, 0, dx.toFloat(), dy.toFloat(), 0f)
                Matrix.scaleM(tmp, 0, ppm.toFloat(), ppm.toFloat(), ppm.toFloat())
                System.arraycopy(tmp, 0, mv, 0, 16)
                ccx = mv[12].toDouble(); ccy = mv[13].toDouble(); cw = mv[15].toDouble()
            }
            if (cw <= 0.0) { rBehind++; m.ckWhy = "behind the camera"; return false }
            val r = Math.max(150f, m.top) * ppm * fmax / cw
            if (Math.abs(ccx / cw) > 1.0 + r || Math.abs(ccy / cw) > 1.0 + r) { rOff++; m.ckWhy = "off screen"; return false }
            if (m.top < 150f && m.top * ppm * fy / cw < 0.004) { rSmall++; m.ckWhy = "too small"; return false }
            rOk++
            m.w = cw; m.px = m.across * ppm * fy / cw * 0.5 * (if (viewHeightPx > 0) viewHeightPx.toDouble() else hp * pxDens)
            return true
        }
        fun point() {
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_SHORT, false, 12, 0)
            GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_BYTE, true, 12, 6)
            GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_UNSIGNED_BYTE, true, 12, 9)
        }
        // the map's own buildings near each landmark, into the depth buffer only (nothing visible), so a building in front hides the landmark
        fun drawOccluders() {
            // (they rise with the map's buildings, between zoom 14.1 and 15.1: zoomed out, where the map has no 3D buildings, they hide nothing)
            val tz = Math.min(1.0, Math.max(0.0, zoom - 14.1)).toFloat()
            if (tz <= 0.01f) return
            // (pushed a hair back in depth, so one that stands right against a landmark's wall can't win over the landmark itself)
            GLES20.glUniform1f(uEdge, -2f)
            for (m in models) {
                val oc = m.occ
                if (oc == null || m.occN == 0) { if (m.occVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.occVbo), 0); m.occVbo = 0 }; continue }
                if (m.data == null || !place(m)) continue
                for (i in 8..11) mv[i] *= tz
                GLES20.glUniformMatrix4fv(uMvp, 1, false, mv, 0)
                if (m.occVbo == 0) { val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); m.occVbo = ids[0]; m.occVboVer = -1 }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.occVbo)
                if (m.occVboVer != m.occVer) { oc.position(0); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, oc.capacity(), oc, GLES20.GL_STATIC_DRAW); m.occVboVer = m.occVer }
                GLES20.glUniform1f(uQ, OCC_Q); GLES20.glUniform1f(uTop, 1f)
                point()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, m.occN)
            }
            GLES20.glUniform1f(uEdge, 0f)
        }
        // the landmark check: one record per landmark per frame (on the colour pass only)
        fun record(m: Model, drawn: Boolean, why: String) {
            if (m.ckFrame == frames) return
            val prevDrawn = m.ckDrawn && m.ckFrame == frames - 1
            m.ckFrame = frames; m.ckDrawn = drawn; m.cFrames++
            if (drawn) { m.cDrawn++; if (why == "full") m.cFull++ } else {
                when (why) { "off screen" -> m.cOff++; "behind the camera" -> m.cBeh++; "too small" -> m.cSmall++; "out of reach" -> m.cReach++; else -> m.cNone++ }
                if (prevDrawn) { m.cGap++; m.ckGapWhy = why }
                m.ckWhy = why
            }
            if (drawn) m.ckWhy = why
        }
        val near = nearFirst
        // models just read go to the graphics chip a couple a frame, nearest first (all at once, a city full of them held the map up)
        fun sendModels() {
            var left = 2
            fun send(data: ByteBuffer): Int {
                val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.capacity(), data, GLES20.GL_STATIC_DRAW)
                left--; shNewTiles = true
                return ids[0]
            }
            for (m in near) {
                val d = m.data; val f = m.far; val t = m.tiny
                val first = m.vbo == 0 && m.farVbo == 0
                if (d != null && m.vbo == 0) m.vbo = send(d)
                if (f != null && m.farVbo == 0 && (d == null || m.evict)) m.farVbo = send(f)
                if (t != null && m.tinyVbo == 0 && (m.vbo != 0 || m.farVbo != 0)) { m.tinyVbo = send(t); left++ }
                if (first && (m.vbo != 0 || m.farVbo != 0)) m.shownAt = now
                if (left <= 0) { requestRender(); return }
            }
        }
        val gk = 1.0 / (ppm0 * pxDens) / Math.max(wc, 1e-6)
        // [which]: 0 all of them, 1 only those fully in, 2 only those still fading in
        fun drawAll(colour: Boolean, overDepth: Boolean = false, which: Int = 0) {
            val list: List<Model> = if (checking) models else near.asList()
            for (k in list.indices) {
                val m = list[k]
                if (which != 0 && (now - m.shownAt < 500L || m.see > 0f) != (which == 2)) continue
                val full = if (m.vbo != 0) m.data else null
                val data = full ?: if (m.farVbo != 0) m.far else null
                if (data == null) {
                    if (colour && checking) record(m, false, "nothing loaded" + (if (m.loading) " (reading)" else "") + (if (m.asked || m.farAsked) " (downloading)" else ""))
                    continue
                }
                if (!place(m)) { if (colour && checking) record(m, false, m.ckWhy); continue }
                GLES20.glUniformMatrix4fv(uMvp, 1, false, mv, 0)
                if (colour && shs > 0f) { shadowMatrix(m.mx, m.my); GLES20.glUniformMatrix4fv(uShm, 1, false, shM, 0) }
                // (each fades in over half a second when it first appears)
                val fade = Math.min(1f, (now - m.shownAt) / 500f)
                if (fade < 1f) fading = true
                GLES20.glUniform1f(uAlpha, alphaNow * fade * (1f - SeePast.SEE * m.see))
                val small = m.px < LandmarkMath.TINY_PX && m.tinyVbo != 0 && m.tiny != null
                val count = if (small) m.tinyCount else if (full != null) m.count else m.farCount
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, if (small) m.tinyVbo else if (full != null) m.vbo else m.farVbo)
                rCorners += count
                GLES20.glUniform1f(uQ, m.q); GLES20.glUniform1f(uTop, m.top)
                point()
                // (its crease lines have faded out altogether by then: not worth drawing)
                val lines = if (full != null && !small && gk * (m.w - m.across * ppm0) < 0.3) m.lines else null
                // (the check: ask the graphics chip whether any of it reached the screen, or all of it was hidden by something in front)
                var asking = false
                if (colour && checking && !m.qPending) try {
                    if (m.qid == 0) { val ids = IntArray(1); GLES30.glGenQueries(1, ids, 0); m.qid = ids[0] }
                    GLES30.glBeginQuery(GLES30.GL_ANY_SAMPLES_PASSED_CONSERVATIVE, m.qid); asking = true
                } catch (e: Throwable) { }
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
                if (asking) { GLES30.glEndQuery(GLES30.GL_ANY_SAMPLES_PASSED_CONSERVATIVE); m.qPending = true }
                if (colour && checking) record(m, true, if (full != null) "full" else "distant")
                if (lines != null) {
                    if (m.lineVbo == 0) {
                        val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); m.lineVbo = ids[0]
                        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.lineVbo)
                        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, lines.capacity(), lines, GLES20.GL_STATIC_DRAW)
                    }
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.lineVbo)
                    point()
                    GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false)
                    GLES20.glLineWidth(lineW)
                    GLES20.glUniform1f(uEdge, 1f)
                    GLES20.glDrawArrays(GLES20.GL_LINES, 0, m.lineCount)
                    GLES20.glUniform1f(uEdge, 0f)
                    // (back to this pass's own depth test: after a depth-only first pass the colour pass must keep "equal or nearer" and
                    // not write; going back to "nearer only" here hid every landmark drawn after this one, on any frame something was fading)
                    if (overDepth) { GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false) } else { GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glDepthMask(true) }
                }
                drawn++
            }
        }
        // the check's step test: is each landmark already wholly hidden by what has been drawn so far? (depth only, nothing visible)
        fun probe(k: Int) {
            if (!checking || !showLandmarks || alpha <= 0.01f) return
            GLES20.glUseProgram(prog)
            GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
            GLES20.glColorMask(false, false, false, false); GLES20.glDepthMask(false); GLES20.glDepthFunc(GLES20.GL_LESS)
            GLES20.glUniform1f(uAlpha, 1f); GLES20.glUniform1f(uEdge, 0f)
            for (m in models) {
                if (m.pPend[k]) continue
                val vbo = if (m.data != null) m.vbo else if (m.far != null) m.farVbo else 0
                if (vbo == 0) continue
                val keepWhy = m.ckWhy
                val ok = place(m); m.ckWhy = keepWhy
                if (!ok) continue
                try {
                    if (m.pq[k] == 0) { val ids = IntArray(1); GLES30.glGenQueries(1, ids, 0); m.pq[k] = ids[0] }
                    GLES20.glUniformMatrix4fv(uMvp, 1, false, mv, 0)
                    GLES20.glUniform1f(uQ, m.q); GLES20.glUniform1f(uTop, m.top)
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo); point()
                    GLES30.glBeginQuery(GLES30.GL_ANY_SAMPLES_PASSED_CONSERVATIVE, m.pq[k])
                    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, if (m.data != null) m.count else m.farCount)
                    GLES30.glEndQuery(GLES30.GL_ANY_SAMPLES_PASSED_CONSERVATIVE); m.pPend[k] = true
                } catch (e: Throwable) { }
            }
            GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
        }
        // the matrix (into [mv]) for metres around a point (the trees' and the hiding buildings' anchor), with no check of whether it's in view
        fun anchor(alat: Double, alon: Double) {
            val amx = (alon + 180.0) / 360.0
            val amy = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(alat) / 2)) / (2 * Math.PI)
            val ppm = worldSize / (40075016.686 * Math.cos(Math.toRadians(alat)))
            if (useMap) {
                val X = amx * worldSize; val Y = amy * worldSize
                val zs = if (zMetres) ppm / zPpm else ppm
                for (r in 0 until 4) {
                    M[r] = P[r] * ppm; M[4 + r] = P[4 + r] * ppm; M[8 + r] = P[8 + r] * zs
                    M[12 + r] = P[r] * X + P[4 + r] * Y + P[12 + r]
                }
                for (i in 0 until 16) mv[i] = M[i].toFloat()
            } else {
                System.arraycopy(vp, 0, tmp, 0, 16)
                Matrix.translateM(tmp, 0, ((amx - cx) * worldSize).toFloat(), ((amy - cy) * worldSize).toFloat(), 0f)
                Matrix.scaleM(tmp, 0, ppm.toFloat(), ppm.toFloat(), ppm.toFloat())
                System.arraycopy(tmp, 0, mv, 0, 16)
            }
        }
        // the map's buildings in view, into the depth buffer only, so buildings in front hide the trees
        fun drawArea() {
            val oc = areaOcc
            if (oc == null || areaOccN == 0) return
            if (areaVbo == 0) { val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); areaVbo = ids[0]; areaVboVer = -1 }
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, areaVbo)
            if (areaVboVer != areaOccVer) { oc.position(0); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, oc.capacity(), oc, GLES20.GL_STATIC_DRAW); areaVboVer = areaOccVer }
            anchor(areaLat, areaLon)
            // (the shapes are kept at full height; the map's buildings rise out of the ground between zoom 14.1 and 15.1, so these do too)
            val tz = Math.min(1.0, Math.max(0.0, zoom - 14.1)).toFloat()
            if (tz <= 0.01f) return
            for (i in 8..11) mv[i] *= tz
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mv, 0)
            GLES20.glUniform1f(uQ, AREA_Q); GLES20.glUniform1f(uTop, 1f)
            point()
            GLES20.glUniform1f(uEdge, -2f)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, areaOccN)
            GLES20.glUniform1f(uEdge, 0f)
        }
        // all the trees in one go: one small tree shape, drawn once per tree at its place and size
        fun drawTrees(a: Float) {
            if (!treesReady()) return
            val l = onLight ?: return
            GLES20.glUseProgram(tProg)
            GLES20.glEnableVertexAttribArray(tInst)
            GLES30.glVertexAttribDivisor(tInst, 1)
            GLES20.glEnableVertexAttribArray(tPos); GLES20.glEnableVertexAttribArray(tNrm); GLES20.glEnableVertexAttribArray(tCol)
            anchor(l.lat, l.lon)
            GLES20.glUniformMatrix4fv(tMvp, 1, false, mv, 0)
            meFrom(l.lat, l.lon); GLES20.glUniform3f(tNear, treeMe[0], treeMe[1], 0f)
            GLES20.glUniform3f(tLight, lgx, lgy, lgz); GLES20.glUniform1f(tNight, night); GLES20.glUniform1f(tAlpha, a)
            GLES20.glUniform3f(tSun, lk[MapLight.SUN], lk[MapLight.SUN + 1], lk[MapLight.SUN + 2]); GLES20.glUniform3f(tShade, lk[MapLight.SHADE], lk[MapLight.SHADE + 1], lk[MapLight.SHADE + 2])
            GLES20.glUniform3f(tHaze, hz[0], hz[1], hz[2]); GLES20.glUniform3f(tFog, (wc * FOG_S).toFloat(), (wc * FOG_E).toFloat(), fogMax)
            val lo = look; val leaves = if (lo.leaves == Season.AUTUMN) 1f else if (lo.leaves == Season.BLOSSOM) 2f else 0f
            GLES20.glUniform1f(tPart, 0f)
            // (firs keep their needles, and carry less snow between their branches)
            drawTreeKinds(tPos, tNrm, tCol, tInst, tLod) { k -> GLES20.glUniform1f(tLeaves, if (k == 3) 0f else leaves); GLES20.glUniform1f(tSnow, if (!lo.snow) 0f else if (k == 3) 0.45f else 0.92f) }
            if (grown(l) < 1f) requestRender()
            // (put things back as the landmarks and the map expect them)
            GLES30.glVertexAttribDivisor(tInst, 0); GLES20.glDisableVertexAttribArray(tInst)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
            GLES20.glUseProgram(prog)
            GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
        }
        // what they wear in season, and what stands outside a few houses: the same way
        fun drawDress(a: Float) {
            val d = dress ?: return
            if (dressGl[0] == 0) GLES20.glGenBuffers(5, dressGl, 0)
            if (dressGlSeason != d.season) {
                for (o in 0..1) {
                val (v, ix, _) = if (o == 0) d.shapes else d.far
                val vb = ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); vb.put(v); vb.position(0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dressGl[3 * o]); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, v.size * 4, vb, GLES20.GL_STATIC_DRAW)
                val ib = ByteBuffer.allocateDirect(ix.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); ib.put(ix); ib.position(0)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, dressGl[1 + 3 * o]); GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, ix.size * 2, ib, GLES20.GL_STATIC_DRAW)
                }
                farRanges = d.far.third; dressGlSeason = d.season
            }
            if (dressOn !== d) { GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dressGl[2]); d.at.position(0); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, d.n * 16, d.at, GLES20.GL_DYNAMIC_DRAW); dressOn = d }
            GLES20.glUseProgram(tProg)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dressGl[0])
            GLES20.glEnableVertexAttribArray(tPos); GLES20.glEnableVertexAttribArray(tNrm); GLES20.glEnableVertexAttribArray(tCol)
            GLES20.glVertexAttribPointer(tPos, 3, GLES20.GL_FLOAT, false, 36, 0); GLES20.glVertexAttribPointer(tNrm, 3, GLES20.GL_FLOAT, false, 36, 12); GLES20.glVertexAttribPointer(tCol, 3, GLES20.GL_FLOAT, false, 36, 24)
            anchor(d.lat, d.lon)
            GLES20.glUniformMatrix4fv(tMvp, 1, false, mv, 0)
            GLES20.glUniform3f(tLight, lgx, lgy, lgz); GLES20.glUniform1f(tNight, night); GLES20.glUniform1f(tAlpha, a)
            GLES20.glUniform3f(tSun, lk[MapLight.SUN], lk[MapLight.SUN + 1], lk[MapLight.SUN + 2]); GLES20.glUniform3f(tShade, lk[MapLight.SHADE], lk[MapLight.SHADE + 1], lk[MapLight.SHADE + 2])
            GLES20.glUniform3f(tHaze, hz[0], hz[1], hz[2]); GLES20.glUniform3f(tFog, (wc * FOG_S).toFloat(), (wc * FOG_E).toFloat(), fogMax)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, dressGl[1])
            GLES20.glEnableVertexAttribArray(tInst); GLES30.glVertexAttribDivisor(tInst, 1); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dressGl[2])
            // (measured from where the map is now, so they come and go smoothly between one gathering and the next)
            val cs = cam; val fw = if (cs == null) 0.0 else 100.0 * Math.min(1.0, Math.max(0.0, (cs.tilt - 20.0) / 30.0)); val br = Math.toRadians(cs?.bearing ?: 0.0)
            val meX = if (cs == null) 0f else ((cs.lon - d.lon) * 111320.0 * Math.cos(Math.toRadians(d.lat)) + Math.sin(br) * fw).toFloat(); val meY = if (cs == null) 0f else (-(cs.lat - d.lat) * M_DEG - Math.cos(br) * fw).toFloat()
            var from = 0; val rg = d.shapes.third
            for (k in 0 until TreeDress.SHAPES) {
                val n = d.counts[k]
                if (n > 0) {
                    GLES20.glUniform1f(tPart, if (k == TreeDress.ITEM) 2f else 1f)
                    GLES20.glUniform3f(tNear, meX, meY, if (k == TreeDress.ITEM) DRESS_FAR else Math.max(70f, d.reach) - 30f)
                    GLES20.glVertexAttribPointer(tInst, 4, GLES20.GL_FLOAT, false, 16, from * 16)
                    GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, rg[2 * k + 1], GLES20.GL_UNSIGNED_SHORT, rg[2 * k] * 2, n)
                }
                from += n
            }
            // every tree further off, straight from the trees' own places: the light ones, coming in where the full ones go
            val l = onLight
            if (l != null && farRanges.size == 3 * TREE_KINDS) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dressGl[3])
                GLES20.glVertexAttribPointer(tPos, 3, GLES20.GL_FLOAT, false, 36, 0); GLES20.glVertexAttribPointer(tNrm, 3, GLES20.GL_FLOAT, false, 36, 12); GLES20.glVertexAttribPointer(tCol, 3, GLES20.GL_FLOAT, false, 36, 24)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, dressGl[4])
                anchor(l.lat, l.lon)
                GLES20.glUniformMatrix4fv(tMvp, 1, false, mv, 0)
                val pxm = Math.sqrt((mv[1] * mv[1] + mv[5] * mv[5] + mv[9] * mv[9]).toDouble()) * viewHeightPx / 2
                GLES20.glUniform1f(tPart, 3f); GLES20.glUniform1f(tPx, if (pxm > 0) (0.95 / pxm).toFloat() else 0f)
                meFrom(l.lat, l.lon); GLES20.glUniform3f(tNear, treeMe[0], treeMe[1], Math.max(70f, d.reach) - 30f)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, treeGl[5])
                // (a few lights on every tree as far as they go, then the rest of them and the presents nearer by, growing in one by one)
                for (o in 0..1) { from = 0
                if (o == 0) GLES20.glUniform4f(tLod, 3f, 1e6f, l.all, grown(l)) else GLES20.glUniform4f(tLod, 2f, l.end, l.all, grown(l))
                for (k in 0 until TREE_KINDS) {
                    val n = if (o == 0) l.counts[k] else l.near[k]; val core = farRanges[3 * k + 2]
                    val first = farRanges[3 * k] + (if (o == 0) 0 else core); val m = if (o == 0) core else farRanges[3 * k + 1] - core
                    if (n > 0 && m > 0 && from + n <= l.n) { GLES20.glVertexAttribPointer(tInst, 4, GLES20.GL_FLOAT, false, 16, from * 16); GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, m, GLES20.GL_UNSIGNED_SHORT, first * 2, n) }
                    from += l.counts[k]
                } }
            }
            GLES30.glVertexAttribDivisor(tInst, 0); GLES20.glDisableVertexAttribArray(tInst)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
            GLES20.glUseProgram(prog)
            GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
        }
        // soft shadows under the landmarks and trees, on the ground (hidden by buildings in front; not written to the depth)
        fun drawShadows(lm: Boolean, tr: Boolean, tAlpha: Float) {
            if (sProg == 0) return
            GLES20.glUseProgram(sProg)
            if (shadowVbo == 0) {
                val c = floatArrayOf(-1f, -1f, 1f, -1f, 1f, 1f, -1f, -1f, 1f, 1f, -1f, 1f)
                val fb = ByteBuffer.allocateDirect(c.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); fb.put(c); fb.position(0)
                val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); shadowVbo = ids[0]
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, shadowVbo); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, c.size * 4, fb, GLES20.GL_STATIC_DRAW)
            }
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, shadowVbo)
            GLES20.glEnableVertexAttribArray(sCorner); GLES20.glVertexAttribPointer(sCorner, 2, GLES20.GL_FLOAT, false, 8, 0)
            val k = if (night > 0.5f) 0.75f else 1f
            if (lm) {
                GLES20.glDisableVertexAttribArray(sInst); GLES20.glVertexAttrib4f(sInst, 0f, 0f, 0f, 0f)
                GLES20.glUniform1f(sMode, 0f)
                for (m in models) {
                    if ((m.data == null && m.far == null) || m.rx == 0f) continue
                    if (!place(m)) continue
                    val fade = Math.min(1f, (now - m.shownAt) / 500f)
                    GLES20.glUniformMatrix4fv(sMvp, 1, false, mv, 0)
                    GLES20.glUniform4f(sBox, m.bx, m.by, m.rx * 1.2f + 5f, m.ry * 1.2f + 5f)
                    GLES20.glUniform1f(sStrength, 0.3f * k * alphaNow * fade)
                    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
                }
            }
            val l = if (tr && treesReady()) onLight else null
            if (l != null) {
                GLES20.glUniform1f(sMode, 1f)
                anchor(l.lat, l.lon)
                GLES20.glUniformMatrix4fv(sMvp, 1, false, mv, 0)
                GLES20.glUniform1f(sStrength, 0.22f * k * tAlpha)
                meFrom(l.lat, l.lon); GLES20.glUniform2f(sMe, treeMe[0], treeMe[1]); GLES20.glUniform4f(sLod, 2f, 0f, l.all, grown(l))
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, treeGl[5])
                GLES20.glEnableVertexAttribArray(sInst); GLES20.glVertexAttribPointer(sInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                GLES30.glVertexAttribDivisor(sInst, 1)
                GLES30.glDrawArraysInstanced(GLES20.GL_TRIANGLES, 0, 6, l.n)
                GLES30.glVertexAttribDivisor(sInst, 0); GLES20.glDisableVertexAttribArray(sInst)
            }
            GLES20.glDisableVertexAttribArray(sCorner)
            GLES20.glUseProgram(prog)
            GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
        }
        // our own buildings, tile by tile, into the colour and the depth (so they hide the landmarks and trees, and each other, properly);
        // true if any was drawn (then the hiding shapes are not needed)
        // the near tiles [shown], as pieces of the distant tile [t] to leave out; how many
        fun cuts(t: BuildingTiles.Tile, shown: List<BuildingTiles.Tile>): Int {
            val kx = 40075016.686 * Math.cos(Math.toRadians(t.lat))
            val cxw = (t.lon + 180.0) / 360.0; val cyw = mercY(t.lat)
            var k = 0
            for (nt in shown) {
                if (k >= 12) break
                cut[4 * k] = ((nt.w + 180.0) / 360.0 - cxw).times(kx).toFloat(); cut[4 * k + 1] = ((mercY(nt.n) - cyw) * kx).toFloat()
                cut[4 * k + 2] = ((nt.e + 180.0) / 360.0 - cxw).times(kx).toFloat(); cut[4 * k + 3] = ((mercY(nt.s) - cyw) * kx).toFloat()
                k++
            }
            return k
        }
        // the route ahead in metres round a place on the map, only the points within [r] metres of it, into [seeAt]; how many
        fun routeNear(x: Double, y: Double, lat: Double, r: Double): Int {
            if (seeAt.size < seePts.size) seeAt = FloatArray(seePts.size)
            val kx = 40075016.686 * Math.cos(Math.toRadians(lat)); var n = 0
            for (i in 0 until seePts.size / 2) {
                val px = (seePts[2 * i] - x) * kx; val py = (seePts[2 * i + 1] - y) * kx
                if (Math.abs(px) < r && Math.abs(py) < r) { seeAt[2 * n] = px.toFloat(); seeAt[2 * n + 1] = py.toFloat(); n++ }
            }
            seeSpans = SeePast.spans(seeAt, n, seeSpans)
            return n
        }
        // finds what stands in front of the route: five times a second is plenty, with what it finds turning see-through smoothly in between
        val pickNow = now - seePicked >= 200L || now < seePicked
        val seeStep = ((now - seeLast).coerceIn(0L, 100L)) / SeePast.TURN; seeLast = now
        val seeOn = seeRoute.size >= 2
        if (pickNow) {
            seePicked = now
            if (!seeOn) { seePts = DoubleArray(0); seePtsOf = null }
            else if (seePtsOf !== seeRoute || seePtsFrom != seeAhead) { seePtsOf = seeRoute; seePtsFrom = seeAhead; seePts = SeePast.points(seeRoute, seeAhead) }
        }
        fun pick(list: List<BuildingTiles.Tile>, near: List<BuildingTiles.Tile>?) {
            for (t in list) {
                t.near = near == null
                val half = 40075016.686 * Math.cos(Math.toRadians(t.lat)) / (1 shl (if (near == null) buildings else farBuildings).Z) / 2
                // (a building hides what is behind it, as far as its height reaches: a kilometre is a very tall one far off)
                val n = routeNear((t.lon + 180.0) / 360.0, mercY(t.lat), t.lat, half + 1000.0)
                if (n == 0) continue
                anchor(t.lat, t.lon); val e = SeePast.eye(mv) ?: continue
                val cn = if (near == null) 0 else cuts(t, near)
                for (part in t.gl.indices) {
                    val b = t.blocks.getOrNull(part) ?: continue; val o = b.one
                    for (k in 0 until b.n) {
                        val x = 5 * k
                        if (!SeePast.hides(b.box[x], b.box[x + 1], b.box[x + 2], b.box[x + 3], b.box[x + 4], seeAt, n, seeSpans, e[0], e[1], e[2])) continue
                        val mx = (b.box[x] + b.box[x + 2]) / 2; val my = (b.box[x + 1] + b.box[x + 3]) / 2; var under = false
                        for (q in 0 until cn) if (mx > cut[4 * q] && mx < cut[4 * q + 2] && my > cut[4 * q + 1] && my < cut[4 * q + 3]) { under = true; break }
                        if (under) continue
                        for (j in o.from[k] until o.from[k + 1]) if (SeePast.hides(o.shape, j * SeePast.STEP, seeAt, n, seeSpans, e[0], e[1], e[2])) {
                            o.hid[j] = now
                            if (o.see[j] == 0f && seen.size < 400) { o.see[j] = 0.001f; o.busy[k]++; seen.add(Seen(t, part, b, k, j)) }
                        }
                    }
                }
            }
        }
        fun drawBuildings(past: Boolean = false): Boolean {
            if (!bOn) { bDrawnLast = 0; noOwnWhy = "switched off or no tiles"; return false }
            // (rising out of the ground between zoom 14.1 and 15.1, as the map's own do; each tile also grows up when it first appears)
            val tz = Math.min(1.0, Math.max(0.0, zoom - 14.1)).toFloat()
            if (tz <= 0.01f) { bDrawnLast = 0; noOwnWhy = "zoomed out"; return false }
            GLES20.glUseProgram(bProg)
            GLES20.glUniform3f(bLight, lgx, lgy, lgz); GLES20.glUniform1f(bNight, night); GLES20.glUniform1f(bQ, BuildingMesh.Q.toFloat())
            GLES20.glUniform3f(bSun, lk[MapLight.SUN], lk[MapLight.SUN + 1], lk[MapLight.SUN + 2]); GLES20.glUniform3f(bShade, lk[MapLight.SHADE], lk[MapLight.SHADE + 1], lk[MapLight.SHADE + 2]); GLES20.glUniform1f(bWarm, lk[MapLight.WARM])
            GLES20.glUniform3fv(bCol, 4, bCols, 0)
            GLES20.glUniform3fv(bPal, 16, palRgb, 0)
            // (windows from dusk on: fading in as the light goes, more of them lit at night)
            val wn = ((night - 0.3f) / 0.4f).coerceIn(0f, 1f)
            val lit = wn * wn * (3f - 2f * wn)
            GLES20.glUniform1f(bWinD, if (showWindows) 1f - lit else 0f)   // (and plain glass by day)
            GLES20.glUniform1f(bWin, if (showWindows && MapExtras.litWindows) lit else 0f); GLES20.glUniform1f(bWinK, 0.75f * night * night); GLES20.glUniform1f(bEdge, 0.34f * night)
            GLES20.glUniform1f(bGk, (1.0 / (ppm0 * pxDens) / Math.max(wc, 1e-6)).toFloat())
            GLES20.glUniform1f(bShs, shs); GLES20.glUniform1i(bShTex, 3); GLES20.glUniform1f(bShTx, if (shSize > 0) 1f / shSize else 0f); GLES20.glUniform1f(bShB, shBias)
            val aos = if (shs > 0f && aoFbo != 0) Math.min(1f, shs * 2.5f) else 0f
            GLES20.glUniform1f(bAos, aos); GLES20.glUniform1i(bAoTex, 4)
            if (aos > 0f) { GLES20.glUniform2f(bAox, aoBL[0], aoBL[1]); GLES20.glUniform2f(bAoy, aoBL[4], aoBL[5]); GLES20.glUniform2f(bAot, AO_EYE, AO_FAR) }
            GLES20.glUniform3f(bHaze, hz[0], hz[1], hz[2]); GLES20.glUniform3f(bFog, (wc * FOG_S).toFloat(), (wc * FOG_E).toFloat(), fogMax)
            GLES20.glEnableVertexAttribArray(bPos); GLES20.glEnableVertexAttribArray(bNrm); GLES20.glEnableVertexAttribArray(bExt)
            var n = 0; var uploads = 0
            val shown = ArrayList<BuildingTiles.Tile>(); val shownFar = ArrayList<BuildingTiles.Tile>()
            fun prep(mgr: BuildingTiles, out: ArrayList<BuildingTiles.Tile>) {
                for (t in mgr.tiles.values) {
                    if (t.dead) continue
                    val mesh = t.mesh
                    // onto the graphics chip (at most two a frame, so a burst of tiles doesn't stall the map)
                    if (mesh != null && uploads < 2) PerfStats.timed("buildings to the chip") {
                        freeTile(t)
                        for (c in mesh.chunks) {
                            val ids = IntArray(2); GLES20.glGenBuffers(2, ids, 0)
                            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
                            val vb = ByteBuffer.allocateDirect(c.nVerts * BuildingMesh.STRIDE).order(ByteOrder.nativeOrder()); vb.put(c.verts, 0, c.nVerts * BuildingMesh.STRIDE); vb.position(0)
                            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, c.nVerts * BuildingMesh.STRIDE, vb, GLES20.GL_STATIC_DRAW)
                            // (solid triangles first, then the ground shade's, then the roof-edge lines, in one buffer)
                            val total = c.nSolid + c.nShade + c.nLines
                            val ib = ByteBuffer.allocateDirect(total * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
                            ib.put(c.solid, 0, c.nSolid); ib.put(c.shade, 0, c.nShade); ib.put(c.lines, 0, c.nLines); ib.position(0)
                            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[1])
                            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, total * 2, ib, GLES20.GL_STATIC_DRAW)
                            t.gl.add(intArrayOf(ids[0], ids[1], c.nSolid, c.nShade, c.nLines)); t.blocks.add(c.blocks)
                            t.bytes += c.nVerts * BuildingMesh.STRIDE.toLong() + total * 2L
                        }
                        t.buildings = mesh.buildings
                        if (t.mesh === mesh) t.mesh = null
                        if (t.shownAt == 0L) t.shownAt = now
                        // (the shadows are drawn again for the new buildings, but at most about twice a second: as a burst of tiles arrived,
                        // after zooming in from far out, they were drawn again nearly every frame and the map dragged on a slow head unit)
                        uploads++; shNewTiles = true
                        if (mgr.tiles.values.any { it.mesh != null }) requestRender()
                    }
                    if (t.gl.isEmpty()) continue
                    anchor(t.lat, t.lon)
                    // (not drawn if the whole tile is well off the screen)
                    val w = mv[15]
                    val half = 40075016.686 * Math.cos(Math.toRadians(t.lat)) / (1 shl mgr.Z) * 0.86
                    if (w > 0f) {
                        val ppmT = worldSize / (40075016.686 * Math.cos(Math.toRadians(t.lat)))
                        val r = (half * ppmT * fmax / w).toFloat()
                        if (w > half * ppmT && (Math.abs(mv[12] / w) > 1f + r || Math.abs(mv[13] / w) > 1f + r)) continue
                    }
                    out.add(t)
                }
            }
            if (!past) { prep(buildings, shown); prep(farBuildings, shownFar) }
            // (the nearest first, so what they hide needn't be coloured in)
            fun away(t: BuildingTiles.Tile) = Math.hypot((t.lon + 180.0) / 360.0 - cx, mercY(t.lat) - cy)
            if (shown.size > 1) shown.sortBy { away(it) }
            if (!past) {
                if (pickNow && seeOn) PerfStats.timed("buildings hiding the route") { pick(shown, null); pick(shownFar, shown) }
                var i = 0
                while (i < seen.size) {
                    val q = seen[i]; val o = q.b.one
                    val gone = q.t.dead || q.t.blocks.getOrNull(q.part) !== q.b
                    val to = if (seeOn && now - o.hid[q.i] <= SeePast.HOLD) 1f else 0f
                    if (o.see[q.i] != to) { fading = true; o.see[q.i] = if (to > 0f) Math.min(1f, o.see[q.i] + seeStep) else Math.max(0f, o.see[q.i] - seeStep) }
                    if (gone || o.see[q.i] <= 0f) { o.see[q.i] = 0f; o.busy[q.block]--; seen.removeAt(i); continue }
                    i++
                }
                if (pickNow && seen.size > 1) {
                    for (q in seen) {
                        val kx = Math.cos(Math.toRadians(q.t.lat)) * 40075016.686; val s = q.i * SeePast.STEP; val sh = q.b.one.shape
                        // (furthest from the eye first: how far on, the way the map is looking)
                        val dx = ((q.t.lon + 180.0) / 360.0 - cx) * kx + sh[s]; val dy = (mercY(q.t.lat) - cy) * kx + sh[s + 1]; val br = Math.toRadians(bearing)
                        q.far = Math.sin(br) * dx - Math.cos(br) * dy
                    }
                    seen.sortByDescending { it.far }
                }
            }
            anchor(clat, clon)
            val shadeFar = (4.0 * Math.sqrt((mv[1] * mv[1] + mv[5] * mv[5] + mv[9] * mv[9]).toDouble()) * viewHeightPx / 2 / 2.5).toFloat()
            fun tileMatrix(t: BuildingTiles.Tile) {
                anchor(t.lat, t.lon)
                val grow = Math.min(1f, (now - t.shownAt) / 700f)
                if (grow < 1f) fading = true
                val g = (1f - (1f - grow) * (1f - grow) * (1f - grow)) * tz
                for (i in 8..11) mv[i] *= g
                GLES20.glUniformMatrix4fv(bMvp, 1, false, mv, 0)
            }
            fun bind(g: IntArray) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, g[0])
                GLES20.glVertexAttribPointer(bPos, 3, GLES20.GL_SHORT, false, BuildingMesh.STRIDE, 0)
                GLES20.glVertexAttribPointer(bNrm, 3, GLES20.GL_BYTE, true, BuildingMesh.STRIDE, 6)
                GLES20.glVertexAttribPointer(bExt, 3, GLES20.GL_UNSIGNED_BYTE, true, BuildingMesh.STRIDE, 9)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, g[1])
            }
            // a tile's blocks that are on the screen: the buildings ([part] 0) or their shade on the ground (2: only where it is wide enough
            // to see). [cuts]: how many near tiles are listed in [cut]; a distant tile's blocks under those are left out
            fun blocksOf(t: BuildingTiles.Tile, part: Int, cuts: Int) {
                for (i in t.gl.indices) {
                    val g = t.gl[i]; val b = t.blocks.getOrNull(i) ?: continue; val base = if (part == 0) 0 else g[2]
                    if (part == 2 && g[3] == 0) continue
                    var from = 0; var many = 0; var bound = false
                    fun flush() {
                        if (many == 0) return
                        if (!bound) { bind(g); bound = true }
                        GLES20.glDrawElements(GLES20.GL_TRIANGLES, many, GLES20.GL_UNSIGNED_SHORT, (base + from) * 2); if (part == 0) bTris += many / 3 else bShadeTris += many / 3; many = 0
                    }
                    for (k in 0 until b.n) {
                        val o = 5 * k; val at = b.at[4 * k + part]; val c = b.at[4 * k + part + 1]
                        if (c == 0) continue
                        var see = BuildingMesh.inView(mv, b.box, o)
                        val mx = (b.box[o] + b.box[o + 2]) / 2; val my = (b.box[o + 1] + b.box[o + 3]) / 2
                        if (see && cuts > 0) for (q in 0 until cuts) if (mx > cut[4 * q] && mx < cut[4 * q + 2] && my > cut[4 * q + 1] && my < cut[4 * q + 3]) { see = false; break }
                        // (four metres of shade less than two and a half pixels wide)
                        if (see && part == 2 && mv[3] * mx + mv[7] * my + mv[15] - (Math.abs(mv[3]) * (b.box[o + 2] - mx) + Math.abs(mv[7]) * (b.box[o + 3] - my)) > shadeFar) see = false
                        if (!see) { flush(); continue }
                        // (a block with buildings hiding the route: those are left for last, see below)
                        if (part == 0 && b.one.busy[k] > 0) {
                            val o1 = b.one
                            for (j in o1.from[k] until o1.from[k + 1]) if (o1.see[j] > 0f) flush() else { if (many == 0) from = o1.first[j]; many = o1.first[j + 1] - from }
                            continue
                        }
                        if (many == 0) from = at
                        many = at + c - from
                    }
                    flush()
                }
            }
            // blended over what is there, not written into the depth
            fun mix(pass: () -> Unit) {
                // (the blending as it was, put back afterwards; only asked when see-through is in use)
                val blendWas = GLES20.glIsEnabled(GLES20.GL_BLEND)
                val bf = IntArray(4)
                GLES20.glGetIntegerv(GLES20.GL_BLEND_SRC_RGB, bf, 0); GLES20.glGetIntegerv(GLES20.GL_BLEND_DST_RGB, bf, 1)
                GLES20.glGetIntegerv(GLES20.GL_BLEND_SRC_ALPHA, bf, 2); GLES20.glGetIntegerv(GLES20.GL_BLEND_DST_ALPHA, bf, 3)
                GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false)
                GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFuncSeparate(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA, GLES20.GL_ZERO, GLES20.GL_ONE)
                pass()
                GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
                if (!blendWas) GLES20.glDisable(GLES20.GL_BLEND)
                GLES20.glBlendFuncSeparate(bf[0], bf[1], bf[2], bf[3])
            }
            fun done() {
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
                GLES20.glDisableVertexAttribArray(bPos); GLES20.glDisableVertexAttribArray(bNrm); GLES20.glDisableVertexAttribArray(bExt)
                GLES20.glUseProgram(prog)
                GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
            }
            // see-through (Settings > Light & 3D): drawn twice, first only into the depth so
            // only each building's nearest side is seen, then in colour, blended over what's under it (the route among it)
            val seeAll = buildingSee.coerceIn(0f, 0.85f)
            GLES20.glUniform1f(bSee, seeAll); GLES20.glUniform1f(bPast, 0f)
            // those hiding the route, each on its own, furthest first, over all that is drawn already
            if (past) {
                GLES20.glUniform1f(bPass, 0f); GLES20.glUniform1f(bPast, 1f)
                mix { var on: BuildingMesh.Blocks? = null
                    for (q in seen) {
                        val g = q.t.gl.getOrNull(q.part) ?: continue
                        if (q.t.blocks.getOrNull(q.part) !== q.b) continue
                        if (on !== q.b) {
                            on = q.b; tileMatrix(q.t); bind(g)
                            val e = SeePast.eye(mv) ?: continue
                            GLES20.glUniform3f(bEye, e[0].toFloat(), e[1].toFloat(), e[2].toFloat())
                            val near = q.t.near
                            GLES20.glUniform1f(bShs, if (near) shs else 0f); GLES20.glUniform1f(bAos, 0f)
                            if (near && shs > 0f) { shadowMatrix((q.t.lon + 180.0) / 360.0, mercY(q.t.lat)); GLES20.glUniformMatrix4fv(bShm, 1, false, shM, 0) }
                        }
                        val o = q.b.one; val c = o.first[q.i + 1] - o.first[q.i]
                        GLES20.glUniform1f(bSee, Math.max(seeAll, SeePast.SEE * o.see[q.i]))
                        GLES20.glDrawElements(GLES20.GL_TRIANGLES, c, GLES20.GL_UNSIGNED_SHORT, o.first[q.i] * 2); bTris += c / 3
                    }
                }
                GLES20.glUniform1f(bPast, 0f); done(); return true
            }
            val seeNear = seeAll > 0.01f
            fun twice(see: Boolean, pass: () -> Unit) {
                if (!see) { pass(); return }
                GLES20.glColorMask(false, false, false, false); pass(); GLES20.glColorMask(true, true, true, true)
                mix(pass)
            }
            // the buildings near (colour and depth)...
            GLES20.glUniform1f(bPass, 0f)
            twice(seeNear) { for (t in shown) {
                tileMatrix(t)
                if (shs > 0f) { shadowMatrix((t.lon + 180.0) / 360.0, mercY(t.lat)); GLES20.glUniformMatrix4fv(bShm, 1, false, shM, 0) }
                if (aos > 0f) { aoMatrix((t.lon + 180.0) / 360.0, mercY(t.lat)); GLES20.glUniformMatrix4fv(bAom, 1, false, aoM, 0) }
                blocksOf(t, 0, 0)
                n++
            } }
            nMin = Math.min(nMin, shown.size); nMax = Math.max(nMax, shown.size); fMin = Math.min(fMin, shownFar.size); fMax = Math.max(fMax, shownFar.size)
            probe(1)
            GLES20.glUseProgram(bProg)
            GLES20.glEnableVertexAttribArray(bPos); GLES20.glEnableVertexAttribArray(bNrm); GLES20.glEnableVertexAttribArray(bExt)
            GLES20.glColorMask(true, true, true, true); GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
            GLES20.glUniform1f(bPass, 0f)
            // ...the distant ones (plain blocks), left out where a near tile is drawn (so each building is drawn once)
            if (shownFar.isNotEmpty()) twice(seeAll > 0.01f) {
                GLES20.glUniform1f(bShs, 0f); GLES20.glUniform1f(bAos, 0f)
                for (t in shownFar) {
                    val k = cuts(t, shown)
                    tileMatrix(t)
                    blocksOf(t, 0, k)
                    n++
                }
            }
            // ...then the soft shade on the ground around them (blended, not written to the depth, hidden by buildings in front)
            if (shown.isNotEmpty()) {
                GLES20.glUniform1f(bPass, if (night > 0.5f) 0.30f else 0.32f)
                GLES20.glDepthMask(false); GLES20.glDepthFunc(GLES20.GL_LEQUAL)
                for (t in shown) {
                    tileMatrix(t)
                    blocksOf(t, 2, 0)
                }
            }
            GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
            done()
            bDrawnLast = n
            if (n == 0) noOwnWhy = "no tile ready on screen (${buildings.tiles.size} near listed, ${buildings.tiles.values.count { it.gl.isNotEmpty() }} on the chip)"
            return n > 0
        }
        // a clean depth buffer (the map's flat layers have filled it with their own values, which our shapes would fail against);
        // the map's buildings are stood in for by the hiding shapes
        GLES20.glColorMask(false, false, false, false); GLES20.glDepthMask(true)
        GLES20.glClearDepthf(1f); GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        drawn = 0
        probe(0)
        // our own buildings (seen), or else stand-ins for the map's, into the depth only, so buildings in front hide trees and landmarks alike
        GLES20.glColorMask(true, true, true, true)
        bTris = 0; bShadeTris = 0
        chip.start(ChipTimer.BUILDINGS)
        val own = drawBuildings()
        chip.end(ChipTimer.BUILDINGS)
        probe(2)
        GLES20.glUseProgram(prog)
        GLES20.glColorMask(false, false, false, false)
        // (with our own buildings switched on, the stand-ins are never used, even on a frame where ours have nothing drawn yet while
        // tiles load: switching between the two as you moved made landmarks flicker)
        val standIns = !own && !(showBuildings && bProg != 0)
        if (standIns) drawArea()
        rFar = 0; rBehind = 0; rOff = 0; rSmall = 0; rOk = 0
        val lmOn = showLandmarks && models.isNotEmpty() && alpha > 0.01f
        val trOn = showTrees && treeAlpha > 0.01f
        if (lmOn && standIns) drawOccluders()
        GLES20.glColorMask(true, true, true, true)
        GLES20.glDepthMask(false); GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        // the real shadows on the ground (hidden by buildings in front, not written to the depth)
        chip.start(ChipTimer.GROUND)
        if (shs > 0f && gProg != 0) {
            anchor(Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1.0 - 2.0 * shMy)))), shMx * 360.0 - 180.0)
            val onRoute = seeRoute.size >= 2 && routeWide.isNotEmpty()
            if (onRoute) drawStrip((RouteStrip.width(routeWide, zoom) / 2.0 / ppm0).toFloat())
            GLES20.glUseProgram(gProg)
            GLES20.glUniformMatrix4fv(gMvp, 1, false, mv, 0)
            GLES20.glUniformMatrix4fv(gShm, 1, false, shBL, 0)
            GLES20.glUniform1f(gR, shR.toFloat()); GLES20.glUniform1f(gShs, shs); GLES20.glUniform1f(gDay, (1f - 2f * night).coerceIn(0f, 1f)); GLES20.glUniform1i(gTex, 3)
            GLES20.glUniform1f(gTx, 1f / shSize); GLES20.glUniform1f(gB, shBias)
            val gaos = if (aoFbo != 0) Math.min(1f, shs * 2.5f) else 0f
            GLES20.glUniform1f(gAos, gaos); GLES20.glUniform1i(gAoTex, 4)
            aoMatrix(shMx, shMy); GLES20.glUniformMatrix4fv(gAom, 1, false, aoM, 0); GLES20.glUniform2f(gAox, aoBL[0], aoBL[1]); GLES20.glUniform2f(gAoy, aoBL[4], aoBL[5]); GLES20.glUniform2f(gAot, AO_EYE, AO_FAR)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glEnableVertexAttribArray(gPos)
            GLES20.glVertexAttribPointer(gPos, 2, GLES20.GL_FLOAT, false, 8, skyQuad)
            // (a hair behind the route's strip, which lies at the same height)
            if (onRoute) { GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL); GLES20.glPolygonOffset(2f, 16f) }
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            if (onRoute) { GLES20.glPolygonOffset(0f, 0f); GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL) }
            GLES20.glDisableVertexAttribArray(gPos)
            GLES20.glUseProgram(prog)
            GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
        }
        // (the soft patches under the landmarks and trees are left out while their real shadows show)
        drawShadows(lmOn && shs <= 0f, trOn && (shs <= 0f || dtProg == 0), treeAlpha)
        GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
        chip.end(ChipTimer.GROUND); chip.start(ChipTimer.TREES)
        if (trOn) drawTrees(treeAlpha)
        chip.end(ChipTimer.TREES); chip.start(ChipTimer.DRESS)
        if (trOn) try { drawDress(treeAlpha) } catch (e: Throwable) { treeNote = "season: ${e.javaClass.simpleName}" }
        // the 3D street furniture (lamp posts, traffic lights, cameras, beacons): behind buildings in front, like the trees
        stLight[0] = lgx; stLight[1] = lgy; stLight[2] = lgz
        for (i in 0 until 3) { stSun[i] = lk[MapLight.SUN + i]; stShade[i] = lk[MapLight.SHADE + i] }
        stFog[0] = (wc * FOG_S).toFloat(); stFog[1] = (wc * FOG_E).toFloat(); stFog[2] = fogMax
        // (only made when there are models: no work each frame without them)
        val stAnchor: ((Double, Double) -> FloatArray)? = if (street.anything) ({ la: Double, lo: Double -> anchor(la, lo); mv }) else null
        street.viewH = viewHeightPx
        if (stAnchor != null) try { street.draw(stAnchor, zoom - mapZoomShift, ppm0, density, true, false, stLight, stSun, stShade, night, hz, stFog) } catch (e: Throwable) { }
        chip.end(ChipTimer.DRESS)
        probe(3)
        chip.start(ChipTimer.LANDMARKS)
        GLES20.glUseProgram(prog)
        GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
        GLES20.glColorMask(false, false, false, false)
        if (lmOn) {
            // (a landmark hiding the route turns see-through like the buildings do)
            for (m in near) {
                if (pickNow && seeOn && m.top > 1f && place(m)) {
                    val n = routeNear(m.mx, m.my, m.lat, Math.max(m.rx, m.ry) + 1000.0); val e = if (n > 0) SeePast.eye(mv) else null
                    if (e != null && SeePast.hides(m.bx - m.rx, m.by - m.ry, m.bx + m.rx, m.by + m.ry, m.top, seeAt, n, seeSpans, e[0], e[1], e[2])) m.hid = now
                }
                val to = if (seeOn && m.hid > 0L && now - m.hid <= SeePast.HOLD) 1f else 0f
                if (m.see != to) { fading = true; m.see = if (to > 0f) Math.min(1f, m.see + seeStep) else Math.max(0f, m.see - seeStep) }
            }
            val anyFade = models.any { (it.data != null || it.far != null) && (now - it.shownAt < 500L || it.see > 0f) }
            PerfStats.timed("landmarks to the chip") { sendModels() }
            val pre = alpha < 0.98f
            GLES20.glUniform1f(uShs, 0f)
            if (pre) {
                // while fading, first fill in the depth alone, so only each model's nearest surface is blended (not the insides showing through)
                drawAll(false)
                GLES20.glColorMask(true, true, true, true); GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false)
            } else GLES20.glColorMask(true, true, true, true)
            rFar = 0; rBehind = 0; rOff = 0; rSmall = 0; rOk = 0; rCorners = 0
            GLES20.glUniform1f(uShs, shs)
            drawAll(true, pre, if (pre || !anyFade) 0 else 1)
            if (!pre && anyFade) {
                // (the few still fading in, the same way as above; the rest aren't drawn twice for them)
                GLES20.glColorMask(false, false, false, false)
                drawAll(false, false, 2)
                GLES20.glColorMask(true, true, true, true); GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false)
                drawAll(true, true, 2)
            }
            GLES20.glUniform1f(uShs, 0f)
            GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glDepthMask(true)
        } else { cSkip++; skipWhy = if (!showLandmarks) "switched off" else if (alpha <= 0.01f) "zoomed out" else "none listed" }
        chip.end(ChipTimer.LANDMARKS)
        // last, over the road, the trees and all the rest: the buildings that hide the route
        if (own && seen.isNotEmpty()) drawBuildings(true)
        if (!own) cNoOwn++
        if (standIns) cStand++
        cFramesAll++
        if (frames % 60 == 0) PerfStats.scene = "${bTris / 1000}k building triangles, ${bShadeTris / 1000}k shade, ${rCorners / 3000}k landmark, ${if (trOn) onLight?.n ?: 0 else 0} trees; asked for in ${"%.1f".format(java.util.Locale.UK, drawNs / 1e6)} ms"
        // (keep drawing frames while something is fading in)
        if (fading) requestRender()
        if (frames % 30 == 0) why = buildings.status() + ", $bDrawnLast drawn; far: " + farBuildings.status() + (if (bNote.isNotEmpty()) "; $bNote" else "") + (if (skyNote.isNotEmpty()) "; $skyNote" else "") + (if (shNote.isNotEmpty()) "; $shNote" else "") + (if (street.note.isNotEmpty()) "; ${street.note}" else "") + "\n" + (if (treeNote.isNotEmpty()) "$treeNote" + (if (areaOccN > 0) ", buildings in front hide them" else ", nothing hides them yet") +
            (if (OsmScenery.lastError.isNotEmpty()) "; tree data failed: ${OsmScenery.lastError}" else "") + "\n" else "") +
            "landmarks: ${rCorners / 1000}k corners drawn, ${models.count { it.data != null }} full, ${models.count { it.data == null && it.far != null }} distant; " + "models: ${models.count { it.data != null }} loaded of ${models.size}; this frame: far $rFar, behind $rBehind, off-screen $rOff, tiny $rSmall, drawn $rOk, alpha ${"%.2f".format(java.util.Locale.US, alpha)}"
        drawnLast = if (alpha < 0.98f) drawn / 2 else drawn
        // your full 3D car or arrow: drawn later in this frame by the map's top layer ([CarOnTop]), so it is over everything, the route
        // and its turn arrows too (as Mapbox's own location marker is); drawn here only if that layer isn't in the map
        if (stAnchor != null && street.car != null) {
            carAnchor = stAnchor; street.midW = wc.toFloat(); street.shortPx = Math.min(wp, hp) * fullDens; carZoom = zoom - mapZoomShift; carPpm = worldSize / (40075016.686 * Math.cos(Math.toRadians(street.atLat))); carHaze = hz; carFrame = frames
            if (!carOnTopAdded) drawCar()
        }
        // leave things tidy for the map's next layers (and a clean depth buffer again, so the labels after us aren't hidden by ours)
        GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glColorMask(true, true, true, true)
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        val err = GLES20.glGetError(); if (err != 0) glErr = err
        GLES20.glDisableVertexAttribArray(aPos); GLES20.glDisableVertexAttribArray(aNrm); GLES20.glDisableVertexAttribArray(aCol)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glUseProgram(0)
        if (shs > 0f) { GLES20.glActiveTexture(GLES20.GL_TEXTURE3); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0); GLES20.glActiveTexture(GLES20.GL_TEXTURE0) }
        completed++
    }
}
