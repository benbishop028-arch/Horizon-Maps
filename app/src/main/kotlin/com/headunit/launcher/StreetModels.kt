package com.headunit.launcher

import android.opengl.GLES20
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicReferenceArray

/**
 * The 3D street furniture on the MapLibre map (lamp posts, traffic lights, speed cameras, Belisha beacons) and the full 3D car or arrow
 * at your position: the same model files and sizes as the Mapbox map's model layers, drawn by [LandmarkLayer] in its own pass. The
 * points come from the main thread ([set], [setCar], [me]); everything with GL runs on the map's drawing thread.
 */
internal class StreetModels(private val ctx: android.content.Context) {
    companion object {
        const val LAMP = 0; const val SIGNAL = 1; const val SIGNAL_NEAR = 2; const val CAMERA = 3; const val CAMERA_AVG = 4; const val BEACON = 5
        const val KINDS = 6
        /** Each kind's model files (the second, if any, is the part that glows) and the Mapbox zoom it shows from. */
        private val FILES = arrayOf(arrayOf("lamp", "lamp_lens"), arrayOf("signal", "signal_lens"), arrayOf("signal", "signal_lens"),
            arrayOf("camera"), arrayOf("camera"), arrayOf("beacon"))
        private val MIN_ZOOM = doubleArrayOf(15.0, 15.0, 15.0, 14.0, 13.0, 14.0)
        private const val STRIDE = 48   // position 3, normal 3, colour 4, glow part and tinted part
        private val BEACON_SIZE = arrayOf(14.0 to 18.0, 16.0 to 13.0, 17.0 to 10.0, 18.0 to 7.0, 19.0 to 5.2)

        /** A model file's shape: interleaved vertices and the triangles, solid ones first, then the see-through ones. */
        class Mesh(val v: FloatArray, val idx: ShortArray, val solidN: Int)

        /**
         * Reads a model file (glTF binary, as the app's are: plain colours, no textures), joining its parts. [glowPart] marks it all as
         * the glowing part (as are parts with an emissive colour); [tinted] marks it as the part your colour replaces.
         */
        fun load(bytes: ByteArray, glowPart: Boolean, tinted: Boolean): Mesh? {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (bytes.size < 20 || bb.getInt(0) != 0x46546C67) return null
            val jLen = bb.getInt(12)
            val j = org.json.JSONObject(String(bytes, 20, jLen, Charsets.UTF_8))
            val binAt = 20 + jLen + 8
            val accs = j.getJSONArray("accessors"); val views = j.getJSONArray("bufferViews"); val mats = j.optJSONArray("materials")
            val verts = ArrayList<Float>(); val solid = ArrayList<Short>(); val clear = ArrayList<Short>()
            fun floats(ai: Int, n: Int): FloatArray {
                val a = accs.getJSONObject(ai); val bv = views.getJSONObject(a.getInt("bufferView"))
                val at = binAt + bv.optInt("byteOffset", 0) + a.optInt("byteOffset", 0)
                val stride = bv.optInt("byteStride", n * 4).let { if (it == 0) n * 4 else it }
                val c = a.getInt("count"); val out = FloatArray(c * n)
                for (i in 0 until c) for (k in 0 until n) out[i * n + k] = bb.getFloat(at + i * stride + k * 4)
                return out
            }
            val meshes = j.getJSONArray("meshes")
            for (mi in 0 until meshes.length()) {
                val prims = meshes.getJSONObject(mi).getJSONArray("primitives")
                for (pi in 0 until prims.length()) {
                    val p = prims.getJSONObject(pi)
                    if (p.optInt("mode", 4) != 4) continue
                    val attrs = p.getJSONObject("attributes")
                    if (!attrs.has("POSITION") || !attrs.has("NORMAL")) continue
                    val pos = floats(attrs.getInt("POSITION"), 3); val nrm = floats(attrs.getInt("NORMAL"), 3)
                    val n = pos.size / 3
                    var col = floatArrayOf(1f, 1f, 1f, 1f); var emissive = false
                    if (p.has("material") && mats != null) {
                        val m = mats.getJSONObject(p.getInt("material"))
                        m.optJSONObject("pbrMetallicRoughness")?.optJSONArray("baseColorFactor")?.let { f -> col = FloatArray(4) { f.optDouble(it, 1.0).toFloat() } }
                        m.optJSONArray("emissiveFactor")?.let { e -> emissive = e.optDouble(0) + e.optDouble(1) + e.optDouble(2) > 0.05 }
                    }
                    // (the files' colours are linear: brought to screen colours, as the map engine shows them)
                    val r = Math.pow(col[0].toDouble(), 1 / 2.2).toFloat(); val g = Math.pow(col[1].toDouble(), 1 / 2.2).toFloat(); val b = Math.pow(col[2].toDouble(), 1 / 2.2).toFloat()
                    val base = verts.size / 12
                    if (base + n > 65000) return null
                    for (i in 0 until n) {
                        verts += pos[i * 3]; verts += pos[i * 3 + 1]; verts += pos[i * 3 + 2]
                        verts += nrm[i * 3]; verts += nrm[i * 3 + 1]; verts += nrm[i * 3 + 2]
                        verts += r; verts += g; verts += b; verts += col[3]
                        verts += if (glowPart || emissive) 1f else 0f; verts += if (tinted) 1f else 0f
                    }
                    val to = if (col[3] < 0.99f) clear else solid
                    if (p.has("indices")) {
                        val a = accs.getJSONObject(p.getInt("indices")); val bv = views.getJSONObject(a.getInt("bufferView"))
                        val at = binAt + bv.optInt("byteOffset", 0) + a.optInt("byteOffset", 0); val c = a.getInt("count")
                        for (i in 0 until c) {
                            val ix = when (a.getInt("componentType")) { 5121 -> bb.get(at + i).toInt() and 0xFF; 5123 -> bb.getShort(at + i * 2).toInt() and 0xFFFF; else -> bb.getInt(at + i * 4) }
                            to += (base + ix).toShort()
                        }
                    } else for (i in 0 until n) to += (base + i).toShort()
                }
            }
            if (solid.isEmpty() && clear.isEmpty()) return null
            return Mesh(verts.toFloatArray(), (solid + clear).toShortArray(), solid.size)
        }

        /** Your own model as read: interleaved vertices (as [Mesh]), the triangles (solid first), as whole numbers (it can be big). */
        class BigMesh(val v: FloatArray, val idx: IntArray, val solidN: Int, val artwork: OwnArtwork? = null)

        /**
         * Reads your own model (a glTF binary from anywhere): unlike the app's own files it may have its parts placed, turned and scaled
         * by its node tree, more than 65,000 corners, no normals, and pictures on its faces (eligible opaque art keeps its UVs;
         * [ModelPaint] corner colours remain the fallback). Null when it can't be read (compressed files, other kinds of shape). Off the
         * drawing thread: a big file takes a moment.
         */
        fun loadOwn(bytes: ByteArray): BigMesh? {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (bytes.size < 20 || bb.getInt(0) != 0x46546C67) return null
            val jLen = bb.getInt(12)
            val j = org.json.JSONObject(String(bytes, 20, jLen, Charsets.UTF_8))
            val binAt = 20 + jLen + 8
            val accs = j.getJSONArray("accessors"); val views = j.getJSONArray("bufferViews"); val mats = j.optJSONArray("materials")
            val meshes = j.optJSONArray("meshes") ?: return null
            // (compressed shapes can't be read here)
            j.optJSONArray("extensionsRequired")?.let { r -> for (i in 0 until r.length()) if (r.optString(i).contains("draco") || r.optString(i).contains("meshopt") || r.optString(i).contains("quantization")) return null }
            var vCap = 1 shl 16; var v = FloatArray(vCap * 12); var vN = 0
            val solid = IntBuf(); val clear = IntBuf()
            val artwork = OwnArtwork.Reader(j, bytes, binAt)
            fun floats(ai: Int, n: Int): FloatArray? {
                val a = accs.getJSONObject(ai)
                if (a.optInt("componentType", 5126) != 5126 || !a.has("bufferView")) return null
                val bv = views.getJSONObject(a.getInt("bufferView"))
                val at = binAt + bv.optInt("byteOffset", 0) + a.optInt("byteOffset", 0)
                val stride = bv.optInt("byteStride", n * 4).let { if (it == 0) n * 4 else it }
                val c = a.getInt("count"); val out = FloatArray(c * n)
                for (i in 0 until c) for (k in 0 until n) out[i * n + k] = bb.getFloat(at + i * stride + k * 4)
                return out
            }
            // the pictures, made small, worked out once each
            val pics = HashMap<Int, ModelPaint.Pic?>()
            fun picture(ti: Int): ModelPaint.Pic? = pics.getOrPut(ti) {
                try {
                    val src = j.optJSONArray("textures")?.optJSONObject(ti)?.let { t -> t.optInt("source", t.optJSONObject("extensions")?.optJSONObject("EXT_texture_webp")?.optInt("source", -1) ?: -1) } ?: -1
                    val img = j.optJSONArray("images")?.optJSONObject(src) ?: return@getOrPut null
                    val bv = views.getJSONObject(img.getInt("bufferView"))
                    val off = binAt + bv.optInt("byteOffset", 0); val len = bv.getInt("byteLength")
                    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, off, len, o)
                    var smp = 1; while (o.outWidth / smp > 512 || o.outHeight / smp > 512) smp *= 2
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, off, len, android.graphics.BitmapFactory.Options().apply { inSampleSize = smp }) ?: return@getOrPut null
                    val px = IntArray(bmp.width * bmp.height); bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                    val w = bmp.width; val h = bmp.height; bmp.recycle()
                    ModelPaint.Pic(w, h, px)
                } catch (e: Throwable) { null }
            }
            // numbers that may be stored as whole ones standing for 0 to 1 (where on the picture each corner is, and corner colours): [n] a corner
            fun fractions(ai: Int, n: Int): FloatArray? {
                val a = accs.optJSONObject(ai) ?: return null
                val ct = a.optInt("componentType", 5126)
                if (ct == 5126) return floats(ai, n)
                val size = when (ct) { 5121 -> 1; 5123 -> 2; else -> return null }
                if (!a.has("bufferView")) return null
                val bv = views.getJSONObject(a.getInt("bufferView"))
                val at = binAt + bv.optInt("byteOffset", 0) + a.optInt("byteOffset", 0)
                val stride = bv.optInt("byteStride", 0).let { if (it == 0) n * size else it }
                return FloatArray(a.getInt("count") * n) { q ->
                    val o = at + (q / n) * stride + (q % n) * size
                    if (size == 1) (bb.get(o).toInt() and 0xFF) / 255f else (bb.getShort(o).toInt() and 0xFFFF) / 65535f
                }
            }
            fun addMesh(mi: Int, m: DoubleArray): Boolean {
                val prims = meshes.optJSONObject(mi)?.optJSONArray("primitives") ?: return true
                for (pi in 0 until prims.length()) {
                    val p = prims.getJSONObject(pi)
                    if (p.optInt("mode", 4) != 4) continue
                    val attrs = p.getJSONObject("attributes")
                    if (!attrs.has("POSITION")) continue
                    val pos = floats(attrs.getInt("POSITION"), 3) ?: continue
                    val n = pos.size / 3
                    var col = floatArrayOf(1f, 1f, 1f, 1f); var emissive = false
                    var pic: ModelPaint.Pic? = null; var uv: FloatArray? = null
                    var artworkTexture = -1
                    if (p.has("material") && mats != null) {
                        val mt = mats.optJSONObject(p.getInt("material"))
                        val pbr = mt?.optJSONObject("pbrMetallicRoughness")
                        pbr?.optJSONArray("baseColorFactor")?.let { f -> col = FloatArray(4) { f.optDouble(it, 1.0).toFloat() } }
                        pbr?.optJSONObject("baseColorTexture")?.let { bt ->
                            // MVP: opaque diffuse textures only; other glTF features keep the exact pre-existing fallback.
                            if (mt?.optString("alphaMode", "OPAQUE") == "OPAQUE" && !attrs.has("COLOR_0") && !bt.has("extensions")) artworkTexture = bt.optInt("index", -1)
                            pic = bt.optInt("index", -1).takeIf { it >= 0 }?.let { picture(it) }
                            if (pic != null) {
                                uv = attrs.optInt("TEXCOORD_" + bt.optInt("texCoord", 0), -1).takeIf { it >= 0 }?.let { fractions(it, 2) }?.takeIf { it.size >= n * 2 }
                                // (a picture moved or shrunk onto the part)
                                bt.optJSONObject("extensions")?.optJSONObject("KHR_texture_transform")?.let { x ->
                                    val of = x.optJSONArray("offset"); val sc = x.optJSONArray("scale")
                                    uv?.let { ModelPaint.move(it, of?.optDouble(0) ?: 0.0, of?.optDouble(1) ?: 0.0, sc?.optDouble(0) ?: 1.0, sc?.optDouble(1) ?: 1.0, x.optDouble("rotation", 0.0)) }
                                }
                            }
                        }
                        mt?.optJSONArray("emissiveFactor")?.let { e -> emissive = e.optDouble(0) + e.optDouble(1) + e.optDouble(2) > 0.05 }
                        if (mt?.optString("alphaMode") != "BLEND") col[3] = 1f
                    }
                    // the triangles' corners (by number)
                    val tri: IntArray = if (p.has("indices")) {
                        val a = accs.getJSONObject(p.getInt("indices")); val bv = views.getJSONObject(a.getInt("bufferView"))
                        val at = binAt + bv.optInt("byteOffset", 0) + a.optInt("byteOffset", 0); val c = a.getInt("count")
                        val ct = a.getInt("componentType")
                        IntArray(c) { i -> when (ct) { 5121 -> bb.get(at + i).toInt() and 0xFF; 5123 -> bb.getShort(at + i * 2).toInt() and 0xFFFF; else -> bb.getInt(at + i * 4) } }
                    } else IntArray(n) { it }
                    // each corner's own colour, where it has one: from the picture (or the picture's average, when it can't be told where on it
                    // the corner is), and painted on the corner itself
                    var paint: FloatArray? = null
                    pic?.let { q -> val u = uv; if (u != null) paint = ModelPaint.corners(q, u, tri, n) else { val av = q.average(); for (k in 0 until 3) col[k] *= av[k] } }
                    attrs.optInt("COLOR_0", -1).takeIf { it >= 0 }?.let { ci ->
                        val each = if (accs.optJSONObject(ci)?.optString("type") == "VEC4") 4 else 3
                        fractions(ci, each)?.takeIf { it.size >= n * each }?.let { c ->
                            val out = paint ?: FloatArray(n * 3) { 1f }
                            for (i in 0 until n) for (k in 0 until 3) out[i * 3 + k] *= c[i * each + k]
                            paint = out
                        }
                    }
                    val pt = paint
                    // normals: the file's, or worked out from the triangles when it has none
                    val nrm = (if (attrs.has("NORMAL")) floats(attrs.getInt("NORMAL"), 3) else null) ?: FloatArray(n * 3).also { out ->
                        var t = 0
                        while (t + 2 < tri.size) {
                            val a = tri[t]; val b = tri[t + 1]; val c = tri[t + 2]; t += 3
                            if (a >= n || b >= n || c >= n) continue
                            val ux = pos[b * 3] - pos[a * 3]; val uy = pos[b * 3 + 1] - pos[a * 3 + 1]; val uz = pos[b * 3 + 2] - pos[a * 3 + 2]
                            val vx = pos[c * 3] - pos[a * 3]; val vy = pos[c * 3 + 1] - pos[a * 3 + 1]; val vz = pos[c * 3 + 2] - pos[a * 3 + 2]
                            val nx = uy * vz - uz * vy; val ny = uz * vx - ux * vz; val nz = ux * vy - uy * vx
                            for (q in intArrayOf(a, b, c)) { out[q * 3] += nx; out[q * 3 + 1] += ny; out[q * 3 + 2] += nz }
                        }
                    }
                    if (vN + n > 400_000) return false
                    while ((vN + n) * 12 > v.size) { vCap *= 2; v = v.copyOf(vCap * 12) }
                    val r = Math.pow(col[0].toDouble(), 1 / 2.2).toFloat(); val g = Math.pow(col[1].toDouble(), 1 / 2.2).toFloat(); val bl = Math.pow(col[2].toDouble(), 1 / 2.2).toFloat()
                    val base = vN
                    for (i in 0 until n) {
                        val x = pos[i * 3].toDouble(); val y = pos[i * 3 + 1].toDouble(); val z = pos[i * 3 + 2].toDouble()
                        val nx0 = nrm[i * 3].toDouble(); val ny0 = nrm[i * 3 + 1].toDouble(); val nz0 = nrm[i * 3 + 2].toDouble()
                        var nx = m[0] * nx0 + m[4] * ny0 + m[8] * nz0; var ny = m[1] * nx0 + m[5] * ny0 + m[9] * nz0; var nz = m[2] * nx0 + m[6] * ny0 + m[10] * nz0
                        val nl = Math.sqrt(nx * nx + ny * ny + nz * nz); if (nl > 1e-12) { nx /= nl; ny /= nl; nz /= nl } else { nx = 0.0; ny = 1.0; nz = 0.0 }
                        val o = (vN + i) * 12
                        v[o] = (m[0] * x + m[4] * y + m[8] * z + m[12]).toFloat(); v[o + 1] = (m[1] * x + m[5] * y + m[9] * z + m[13]).toFloat(); v[o + 2] = (m[2] * x + m[6] * y + m[10] * z + m[14]).toFloat()
                        v[o + 3] = nx.toFloat(); v[o + 4] = ny.toFloat(); v[o + 5] = nz.toFloat()
                        if (pt == null) { v[o + 6] = r; v[o + 7] = g; v[o + 8] = bl }
                        else for (k in 0 until 3) v[o + 6 + k] = Math.pow((col[k] * pt[i * 3 + k]).toDouble().coerceIn(0.0, 1.0), 1 / 2.2).toFloat()
                        v[o + 9] = col[3]
                        v[o + 10] = if (emissive) 1f else 0f; v[o + 11] = 0f
                    }
                    vN += n
                    val to = if (col[3] < 0.99f) clear else solid
                    val first = to.n
                    for (ix in tri) if (ix in 0 until n) to.add(base + ix)
                    val coords = uv
                    if (artworkTexture >= 0 && coords != null && to === solid && to.n - first == tri.size && tri.size % 3 == 0) {
                        artwork.add(artworkTexture, first, tri.size, base, n, coords, floatArrayOf(r, g, bl))
                    }
                }
                return true
            }
            val id = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0)
            val nodes = j.optJSONArray("nodes")
            var any = false
            if (nodes != null && nodes.length() > 0) {
                fun walk(ni: Int, parent: DoubleArray, depth: Int): Boolean {
                    if (depth > 64) return true
                    val nd = nodes.optJSONObject(ni) ?: return true
                    val m = OwnModel.mul(parent, OwnModel.local(nd))
                    if (nd.has("mesh")) { any = true; if (!addMesh(nd.optInt("mesh"), m)) return false }
                    nd.optJSONArray("children")?.let { ch -> for (i in 0 until ch.length()) if (!walk(ch.optInt(i), m, depth + 1)) return false }
                    return true
                }
                val roots = j.optJSONArray("scenes")?.optJSONObject(j.optInt("scene", 0))?.optJSONArray("nodes")
                if (roots != null) { for (i in 0 until roots.length()) if (!walk(roots.optInt(i), id, 0)) return null }
                else {
                    val child = HashSet<Int>()
                    for (i in 0 until nodes.length()) nodes.optJSONObject(i)?.optJSONArray("children")?.let { c -> for (k in 0 until c.length()) child += c.optInt(k) }
                    for (i in 0 until nodes.length()) if (i !in child) if (!walk(i, id, 0)) return null
                }
            }
            if (!any) for (mi in 0 until meshes.length()) if (!addMesh(mi, id)) return null
            if (solid.n == 0 && clear.n == 0) return null
            val idx = IntArray(solid.n + clear.n); System.arraycopy(solid.a, 0, idx, 0, solid.n); System.arraycopy(clear.a, 0, idx, solid.n, clear.n)
            return BigMesh(v.copyOf(vN * 12), idx, solid.n, artwork.finish(vN))
        }
        private class IntBuf { var a = IntArray(1 shl 16); var n = 0; fun add(x: Int) { if (n == a.size) a = a.copyOf(a.size * 2); a[n++] = x } }

        /**
         * The traffic lights at [a] (x, y and two more numbers each) in the order to draw them: first ones [FAR_M] apart (about one to a
         * junction), then those that keep [MID_M] apart, then the rest; and how many the first and the first two groups have. Zoomed out
         * only the first group is drawn, a little closer in the first two, so a junction's lights don't stand in a heap.
         */
        fun spread(a: FloatArray): Triple<List<Int>, Int, Int> {
            val out = ArrayList<Int>(); val left = (0 until a.size / 4).toMutableList(); val ends = IntArray(2)
            for ((g, m) in floatArrayOf(FAR_M, MID_M).withIndex()) {
                val it = left.iterator()
                while (it.hasNext()) {
                    val i = it.next()
                    if (out.none { o -> Math.hypot((a[4 * o] - a[4 * i]).toDouble(), (a[4 * o + 1] - a[4 * i + 1]).toDouble()) < m }) { out += i; it.remove() }
                }
                ends[g] = out.size
            }
            return Triple(out + left, ends[0], ends[1])
        }
        private const val FAR_M = 70f; private const val MID_M = 22f

        /** A (zoom, size) table blended smoothly, as the Mapbox map sizes its models. */
        fun sizeAt(table: Array<Pair<Double, Double>>, zoom: Double): Double {
            if (zoom <= table.first().first) return table.first().second
            if (zoom >= table.last().first) return table.last().second
            for (i in 1 until table.size) {
                val (z1, s1) = table[i]
                if (zoom <= z1) { val (z0, s0) = table[i - 1]; val t = (zoom - z0) / (z1 - z0); return Math.exp(Math.log(s0) + (Math.log(s1) - Math.log(s0)) * t) }
            }
            return table.last().second
        }
        /** The beacons grow evenly (straight-line steps, as on the Mapbox map). */
        private fun beaconAt(zoom: Double): Double {
            val t = BEACON_SIZE
            if (zoom <= t.first().first) return t.first().second
            if (zoom >= t.last().first) return t.last().second
            for (i in 1 until t.size) if (zoom <= t[i].first) { val (z0, s0) = t[i - 1]; val (z1, s1) = t[i]; return s0 + (s1 - s0) * (zoom - z0) / (z1 - z0) }
            return t.last().second
        }
    }

    /** One kind's points: where they're measured from, then per model x east and y south (metres) and its turn (radians), and a size factor. */
    private class Pts(val lat: Double, val lon: Double, val inst: java.nio.FloatBuffer, val n: Int, val k: Double, val far: Int, val mid: Int)
    private val pts = AtomicReferenceArray<Pts?>(KINDS)
    private val ver = IntArray(KINDS)
    @Volatile private var verNow = IntArray(KINDS)

    /** The lamp posts now shown, as lat, lon, the way the arm points; and who to tell when they change (the trees keep clear of them). */
    @Volatile var lamps = DoubleArray(0); private set
    @Volatile var onLamps: (() -> Unit)? = null

    /** New points for a kind, as lat, lon, bearing (degrees) triples, [k] an extra size factor (Settings' traffic light size). Main thread. */
    fun set(kind: Int, p: DoubleArray, k: Double) {
        val n = p.size / 3
        if (kind == LAMP && !p.contentEquals(lamps)) { lamps = p; onLamps?.invoke() }
        if (n == 0) { pts.set(kind, null); bump(kind); return }
        val lat0 = p[0]; val lon0 = p[1]
        val mx = 111320.0 * Math.cos(Math.toRadians(lat0))
        val a = FloatArray(n * 4)
        for (i in 0 until n) {
            a[i * 4] = ((p[i * 3 + 1] - lon0) * mx).toFloat(); a[i * 4 + 1] = (-(p[i * 3] - lat0) * 111320.0).toFloat()
            a[i * 4 + 2] = Math.toRadians(p[i * 3 + 2]).toFloat(); a[i * 4 + 3] = 0f
        }
        var far = n; var mid = n
        if (kind == SIGNAL || kind == SIGNAL_NEAR) {
            val s = spread(a); far = s.second; mid = s.third
            val b = FloatArray(a.size); for ((to, i) in s.first.withIndex()) System.arraycopy(a, i * 4, b, to * 4, 4); b.copyInto(a)
        }
        val fb = ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); fb.put(a); fb.position(0)
        pts.set(kind, Pts(lat0, lon0, fb, n, k, far, mid)); bump(kind)
    }
    private fun bump(kind: Int) { val v = verNow.copyOf(); v[kind]++; verNow = v }

    /** The full 3D car or arrow: [body] and [parts] are the app's model files, or [body] your own model's file (a full path, no [parts]); [turn] in degrees; [carPx]: screen pixels for each metre of a car (0: the arrow), see [CarGrow]. */
    class Car(val body: String, val parts: String, val colour: Int, val tint: Boolean, val pxPerUnit: Double, val glowBody: Double, val glowParts: Double, val turn: Double = 0.0, val carPx: Double = 0.0)
    /** Your own model: 0 being read, 1 ready, 2 couldn't be read. Told to [onOwn] (any thread). */
    val ownState: Int get() = ownRead.status
    @Volatile var onOwn: ((Int) -> Unit)? = null
    /** Asks for the map to be drawn again (your own model is ready). */
    @Volatile var repaint: (() -> Unit)? = null
    // your own model as read (kept, so it can be sent to the graphics again after the map's drawing restarts), and which file it is
    private val ownRead = OwnReadSlot<BigMesh>()
    private var gpuOwnKey: String? = null
    private var artProg: OwnArtShader? = null
    private var triedArt = false
    val locatorVisibility = LocatorVisibility()
    @Volatile var onLocatorVisibility: (() -> Unit)? = null
    @Volatile var car: Car? = null
    /** The latitude your car or arrow is at (0 before the first position). */
    val atLat: Double get() = meLat.let { if (it.isNaN()) 0.0 else it }
    @Volatile private var meLat = Double.NaN; @Volatile private var meLon = 0.0; @Volatile private var meH = 0.0
    fun me(p: LL?, heading: Double) { if (p == null) meLat = Double.NaN else { meLon = p.lon; meH = heading; meLat = p.lat } }

    /** Whether there is anything to draw (so the layer doesn't skip its frame). */
    val anything: Boolean get() { if (car != null && !meLat.isNaN()) return true; for (i in 0 until KINDS) if (pts.get(i) != null) return true; return false }
    @Volatile var note = ""; private set

    // ---- GL (drawing thread) ----
    private var prog = 0; private var tried = false
    private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var aE = 0; private var aInst = 0
    private var uMvp = 0; private var uLight = 0; private var uScale = 0; private var uThin = 0; private var uSun = 0; private var uShade = 0; private var uNight = 0
    private var uGlow = 0; private var uTint = 0; private var uHaze = 0; private var uFog = 0
    private class GlMesh(val vbo: Int, val ibo: Int, val solidN: Int, val allN: Int, val int32: Boolean = false, val artwork: OwnGpuArt? = null)
    private val meshes = HashMap<String, GlMesh?>()
    private val instVbo = IntArray(KINDS); private val instVer = IntArray(KINDS) { -1 }; private val instN = IntArray(KINDS); private val instFar = IntArray(KINDS); private val instMid = IntArray(KINDS)
    private val instLat = DoubleArray(KINDS); private val instLon = DoubleArray(KINDS)
    private var carVbo = 0
    private val carInst: java.nio.FloatBuffer = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private val vs = """
        precision highp float;
        uniform mat4 u_mvp; uniform vec3 u_light; uniform vec3 u_scale; uniform vec2 u_thin;
        attribute vec3 a_pos; attribute vec3 a_nrm; attribute vec4 a_col; attribute vec2 a_e; attribute vec4 a_inst;
        #ifdef HORIZON_ART
        attribute vec2 a_art; varying highp vec2 v_art;
        #endif
        varying vec4 v_c; varying float v_d; varying float v_w; varying vec2 v_e;
        void main() {
          #ifdef HORIZON_ART
          v_art = a_art;
          #endif
          // the files: x east, y up, -z north; turned clockwise by the bearing; here: x east, y south, z up (metres)
          float c = cos(a_inst.z); float s = sin(a_inst.z);
          float e = a_pos.x * u_scale.x; float n = -a_pos.z * u_scale.y;
          vec3 p = vec3(e * c + n * s, -(-e * s + n * c), a_pos.y * u_scale.z);
          float ne = a_nrm.x; float nn = -a_nrm.z;
          vec3 nr = vec3(ne * c + nn * s, -(-ne * s + nn * c), a_nrm.y);
          gl_Position = u_mvp * vec4(p + vec3(a_inst.xy, 0.0), 1.0);
          // (street lamps: the post never thinner on screen than a line you can see, however far out you are, and the lamp itself wider
          // than the arm that holds it. u_thin: half that width in metres at one metre away, and half the post's own width)
          if (u_thin.x > 0.0) gl_Position = u_mvp * vec4(p + nr * max(u_thin.x * (1.0 + 1.1 * a_e.x) * gl_Position.w - u_thin.y, 0.0) + vec3(a_inst.xy, 0.0), 1.0);
          v_w = gl_Position.w;
          v_d = max(dot(normalize(nr + vec3(0.0, 0.0, 0.0001)), u_light), 0.0);
          v_c = a_col; v_e = a_e;
        }""".trimIndent()
    private val fs = """
        precision mediump float;
        uniform vec3 u_sun; uniform vec3 u_shade; uniform float u_night; uniform vec2 u_glow; uniform vec4 u_tint; uniform vec3 u_haze; uniform vec3 u_fog;
        #ifdef HORIZON_ART
        varying highp vec2 v_art; uniform sampler2D u_art; uniform vec3 u_factor;
        #endif
        varying vec4 v_c; varying float v_d; varying float v_w; varying vec2 v_e;
        void main() {
          vec3 col = v_c.rgb;
          #ifdef HORIZON_ART
          col = texture2D(u_art, v_art).rgb * u_factor;
          #endif
          // your colour in place of the car's paint (keeping its lighter and darker panels)
          col = mix(col, u_tint.rgb * clamp(col.g / 0.96, 0.0, 1.0), u_tint.a * v_e.y);
          // (shaded by the light's direction as well: by day the light's colour is plain white, and without this every face came out
          // the same, so a model's shape and depth couldn't be seen)
          vec3 lit = col * mix(u_shade, u_sun, 0.35 + 0.65 * v_d) * (0.6 + 0.5 * v_d);
          lit = mix(lit, lit * vec3(0.62, 0.66, 0.78), u_night);
          // the lit parts (lamp heads, traffic light lenses, the beacon's globe) keep their own colour, the more so at night
          float g = clamp(mix(u_glow.x, u_glow.y, v_e.x), 0.0, 1.0);
          vec3 o = mix(lit, col, g);
          o = mix(o, u_haze, smoothstep(u_fog.x, u_fog.y, v_w) * u_fog.z);
          gl_FragColor = vec4(clamp(o, 0.0, 1.0) * v_c.a, v_c.a);
        }""".trimIndent()

    private fun shader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
        val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) { note = "3D street models: shader failed"; GLES20.glDeleteShader(s); return 0 }
        return s
    }
    private fun ready(): Boolean {
        if (prog != 0) return true
        if (tried) return false
        tried = true
        val v = shader(GLES20.GL_VERTEX_SHADER, vs); val f = shader(GLES20.GL_FRAGMENT_SHADER, fs)
        if (v != 0 && f != 0) {
            val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
            if (ok[0] != 0) {
                aPos = GLES20.glGetAttribLocation(p, "a_pos"); aNrm = GLES20.glGetAttribLocation(p, "a_nrm"); aCol = GLES20.glGetAttribLocation(p, "a_col")
                aE = GLES20.glGetAttribLocation(p, "a_e"); aInst = GLES20.glGetAttribLocation(p, "a_inst")
                uMvp = GLES20.glGetUniformLocation(p, "u_mvp"); uLight = GLES20.glGetUniformLocation(p, "u_light"); uScale = GLES20.glGetUniformLocation(p, "u_scale"); uThin = GLES20.glGetUniformLocation(p, "u_thin")
                uSun = GLES20.glGetUniformLocation(p, "u_sun"); uShade = GLES20.glGetUniformLocation(p, "u_shade"); uNight = GLES20.glGetUniformLocation(p, "u_night")
                uGlow = GLES20.glGetUniformLocation(p, "u_glow"); uTint = GLES20.glGetUniformLocation(p, "u_tint")
                uHaze = GLES20.glGetUniformLocation(p, "u_haze"); uFog = GLES20.glGetUniformLocation(p, "u_fog")
                prog = p
            } else { note = "3D street models: link failed"; GLES20.glDeleteProgram(p) }
        }
        if (v != 0) GLES20.glDeleteShader(v); if (f != 0) GLES20.glDeleteShader(f)
        return prog != 0
    }

    /** A model (its files joined: the first plain, the rest glowing; or one tinted file), uploaded once. */
    private fun mesh(key: String, files: Array<String>, tinted: Boolean): GlMesh? {
        if (files.size == 1 && PlusModels.singleFile(files[0])) return ownGl(files[0])
        if (meshes.containsKey(key)) return meshes[key]
        var out: GlMesh? = null
        try {
            val parts = files.mapIndexedNotNull { i, f -> ctx.assets.open("models/$f.glb").use { load(it.readBytes(), i > 0, tinted) } }
            if (parts.size == files.size) {
                // (joined: the solid triangles of all first, then the see-through ones)
                val v = FloatArray(parts.sumOf { it.v.size }); val solid = ArrayList<Short>(); val clear = ArrayList<Short>()
                var vAt = 0
                for (m in parts) {
                    val base = vAt / 12
                    System.arraycopy(m.v, 0, v, vAt, m.v.size); vAt += m.v.size
                    for (i in m.idx.indices) (if (i < m.solidN) solid else clear) += (base + (m.idx[i].toInt() and 0xFFFF)).toShort()
                }
                out = upload(v, (solid + clear).toShortArray(), solid.size)
            } else note = "3D street models: ${files.joinToString()} not read"
        } catch (e: Throwable) { note = "3D street models: ${e.javaClass.simpleName}" }
        meshes[key] = out
        return out
    }

    /**
     * The glow round the arrow's disc (radius 0.89 in the model's units): a flat ring on the ground, a bright pale blue at the disc's
     * rim fading to nothing further out, made once. All see-through, so it never hides the disc or the arrow.
     */
    private fun halo(): GlMesh? {
        if (meshes.containsKey("#halo")) return meshes["#halo"]
        var out: GlMesh? = null
        try {
            val seg = 64
            // (radius, how strong) from the inside out
            // (a faint glow: the first two were too bright)
            val rings = floatArrayOf(0.84f, 0f, 0.89f, 0.16f, 0.95f, 0.08f, 1.04f, 0.025f, 1.14f, 0f)
            val nr = rings.size / 2
            val v = FloatArray(seg * nr * 12)
            var at = 0
            for (i in 0 until seg) {
                val a = 2.0 * Math.PI * i / seg; val cx = Math.cos(a).toFloat(); val cz = Math.sin(a).toFloat()
                for (k in 0 until nr) {
                    val rr = rings[2 * k]; val al = rings[2 * k + 1]
                    // (position, normal up, colour as drawn: pale blue, already multiplied by how strong; lit flag on, not tinted)
                    v[at++] = cx * rr; v[at++] = 0.003f; v[at++] = cz * rr
                    v[at++] = 0f; v[at++] = 1f; v[at++] = 0f
                    v[at++] = 0.36f; v[at++] = 0.62f; v[at++] = 0.9f; v[at++] = al
                    v[at++] = 1f; v[at++] = 0f
                }
            }
            val idx = ShortArray(seg * (nr - 1) * 6)
            var j = 0
            for (i in 0 until seg) {
                val i2 = (i + 1) % seg
                for (k in 0 until nr - 1) {
                    val a0 = (i * nr + k).toShort(); val a1 = (i * nr + k + 1).toShort(); val b0 = (i2 * nr + k).toShort(); val b1 = (i2 * nr + k + 1).toShort()
                    idx[j++] = a0; idx[j++] = a1; idx[j++] = b1; idx[j++] = a0; idx[j++] = b1; idx[j++] = b0
                }
            }
            out = upload(v, idx, 0)
        } catch (e: Throwable) { note = "3D street models: glow ${e.javaClass.simpleName}" }
        meshes["#halo"] = out
        return out
    }

    /** Your own model on the graphics: read in the background the first time (null until it's ready, or if it can't be read). */
    private fun ownGl(path: String): GlMesh? {
        val asset = PlusModels.assetPath(path)
        val f = if (asset == null) java.io.File(path) else null
        val key = if (f != null) path + "@" + f.lastModified() else path
        if (gpuOwnKey != key) {
            gpuOwnKey?.let { old -> meshes.remove(old)?.let(::releaseMesh) }
            gpuOwnKey = key
        }
        if (meshes.containsKey(key)) return meshes[key]
        val m = ownRead.ready(key)
        if (m != null) {
            val out = try {
                val ids = IntArray(2); GLES20.glGenBuffers(2, ids, 0)
                val vb = ByteBuffer.allocateDirect(m.v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); vb.put(m.v); vb.position(0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0]); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, m.v.size * 4, vb, GLES20.GL_STATIC_DRAW)
                val ib = ByteBuffer.allocateDirect(m.idx.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer(); ib.put(m.idx); ib.position(0)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[1]); GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, m.idx.size * 4, ib, GLES20.GL_STATIC_DRAW)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
                GlMesh(ids[0], ids[1], m.solidN, m.idx.size, int32 = true, artwork = m.artwork?.let { OwnGpuArt.upload(it) })
            } catch (e: Throwable) { note = "your model: ${e.javaClass.simpleName}"; null }
            meshes[key] = out
            return out
        }
        // (read once per file, off the drawing thread; the flat arrow shows meanwhile)
        ownRead.begin(key)?.let { ticket ->
            onOwn?.invoke(0)
            Thread({
                val r = try { loadOwn(if (asset != null) ctx.assets.open(asset).use { it.readBytes() } else f!!.readBytes()) } catch (e: Throwable) { null }
                val accepted = ownRead.complete(ticket, r) { state ->
                    if (state == 2) note = "your 3D model couldn't be read here"
                    onOwn?.invoke(state)
                }
                if (accepted) repaint?.invoke()
            }, "own-model").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }.start()
        }
        return null
    }

    private fun upload(v: FloatArray, idx: ShortArray, solidN: Int): GlMesh {
        val ids = IntArray(2); GLES20.glGenBuffers(2, ids, 0)
        val vb = ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); vb.put(v); vb.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0]); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, v.size * 4, vb, GLES20.GL_STATIC_DRAW)
        val ib = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); ib.put(idx); ib.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[1]); GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, idx.size * 2, ib, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        return GlMesh(ids[0], ids[1], solidN, idx.size)
    }

    /** Draws [mesh] [n] times, from the instance buffer [inst] (bound by the caller), see-through parts last. */
    private fun drawMesh(m: GlMesh, n: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.vbo)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE, 0)
        GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_FLOAT, false, STRIDE, 12)
        GLES20.glVertexAttribPointer(aCol, 4, GLES20.GL_FLOAT, false, STRIDE, 24)
        GLES20.glVertexAttribPointer(aE, 2, GLES20.GL_FLOAT, false, STRIDE, 40)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, m.ibo)
        val type = if (m.int32) GLES20.GL_UNSIGNED_INT else GLES20.GL_UNSIGNED_SHORT; val sz = if (m.int32) 4 else 2
        val artwork = m.artwork
        val art = artProg
        if (artwork != null && art != null) {
            artwork.drawOpaque(art, prog, m.solidN, m.vbo, m.ibo, carVbo)
        } else if (m.solidN > 0) GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, m.solidN, type, 0, n)
        if (m.allN > m.solidN) {
            GLES20.glDepthMask(false)
            GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, m.allN - m.solidN, type, m.solidN * sz, n)
            GLES20.glDepthMask(true)
        }
    }

    /**
     * Draws the street models and (with [withCar]) the car. [anchor] gives the matrix for metres east, south and up from a place;
     * [mapZoom] is the Mapbox map's zoom (the sizes are worked out from it, as there); [ppm] map points per metre; [density] the screen's.
     */
    /** How far from the camera the middle of the map is (set by the 3D layer with each frame; 0: not known). */
    var midW = 0f
    /** The map's short side, in the pixels it is drawn with (set with [midW]). */
    var shortPx = 0.0

    /** How tall the map is, in pixels (set by the 3D layer). */
    var viewH = 0

    /** Half the least width a lamp post is drawn (1.6 dp in all), in metres, one metre from the eye: it grows with the distance. */
    private fun thin(m: FloatArray, h: Int, density: Double): Float {
        val px = Math.sqrt((m[1] * m[1] + m[5] * m[5] + m[9] * m[9]).toDouble()) * h / 2
        return if (px > 0) (0.8 * density / px).toFloat() else 0f
    }

    fun draw(anchor: (Double, Double) -> FloatArray, mapZoom: Double, ppm: Double, density: Double, withFurniture: Boolean, withCar: Boolean,
             light: FloatArray, sun: FloatArray, shade: FloatArray, night: Float, haze: FloatArray, fog: FloatArray) {
        val c = car; val hasMe = !meLat.isNaN()
        // On the GL thread only. Leaving the custom model frees its GPU buffers and textures.
        if (c == null || !PlusModels.singleFile(c.body)) {
            if (ownRead.hasSelection) ownRead.invalidate(keepReady = false)
            gpuOwnKey?.let { key -> meshes.remove(key)?.let(::releaseMesh); gpuOwnKey = null }
        }
        if (!withFurniture && !(withCar && c != null && hasMe)) return
        if (!ready()) return
        GLES20.glUseProgram(prog)
        GLES20.glUniform3f(uLight, light[0], light[1], light[2])
        GLES20.glUniform3f(uSun, sun[0], sun[1], sun[2]); GLES20.glUniform3f(uShade, shade[0], shade[1], shade[2]); GLES20.glUniform1f(uNight, night)
        GLES20.glUniform3f(uHaze, haze[0], haze[1], haze[2]); GLES20.glUniform3f(uFog, fog[0], fog[1], fog[2])
        GLES20.glUniform4f(uTint, 0f, 0f, 0f, 0f); GLES20.glUniform2f(uThin, 0f, 0f)
        GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol); GLES20.glEnableVertexAttribArray(aE)
        GLES20.glEnableVertexAttribArray(aInst); GLES30.glVertexAttribDivisor(aInst, 1)
        val nightLit = night > 0.5f
        if (withFurniture) {
            val vn = verNow
            for (k in 0 until KINDS) {
                if (mapZoom < MIN_ZOOM[k]) continue
                if (instVer[k] != vn[k]) {
                    val p = pts.get(k)
                    instVer[k] = vn[k]; instN[k] = 0
                    if (p != null) {
                        if (instVbo[k] == 0) { val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); instVbo[k] = ids[0] }
                        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, instVbo[k])
                        p.inst.position(0); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, p.n * 16, p.inst, GLES20.GL_DYNAMIC_DRAW)
                        instN[k] = p.n; instFar[k] = p.far; instMid[k] = p.mid; instLat[k] = p.lat; instLon[k] = p.lon; kSize[k] = p.k
                    }
                }
                if (instN[k] == 0) continue
                val files = FILES[k]
                val m = mesh(files.joinToString("+"), files, false) ?: continue
                val s = when (k) {
                    LAMP -> sizeAt(Furniture.LAMP_SIZE, mapZoom)
                    BEACON -> beaconAt(mapZoom)
                    else -> sizeAt(Furniture.SIGNAL_SIZE, mapZoom) * kSize[k]
                }.toFloat()
                GLES20.glUniform3f(uScale, s, s, if (k == BEACON) s * 0.55f else s)
                // (as the Mapbox layers: the lamp heads light up at night, the traffic light lenses always glow)
                when (k) {
                    LAMP -> GLES20.glUniform2f(uGlow, if (nightLit) 0.75f else 0f, if (nightLit) 1f else 0.15f)
                    SIGNAL, SIGNAL_NEAR -> GLES20.glUniform2f(uGlow, 0.35f, 1f)
                    CAMERA, CAMERA_AVG -> GLES20.glUniform2f(uGlow, 0.5f, 0.5f)
                    else -> GLES20.glUniform2f(uGlow, 0.5f, 1f)
                }
                val m4 = anchor(instLat[k], instLon[k])
                GLES20.glUniformMatrix4fv(uMvp, 1, false, m4, 0)
                if (k == LAMP) GLES20.glUniform2f(uThin, thin(m4, viewH, density), 0.085f * s) else GLES20.glUniform2f(uThin, 0f, 0f)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, instVbo[k])
                GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                drawMesh(m, if (mapZoom < 16.3) instFar[k] else if (mapZoom < 17.2) instMid[k] else instN[k])
            }
        }
        if (withCar && c != null && hasMe) {
            val lat = meLat; val lon = meLon
            // (the same size on screen at every zoom, as Mapbox's "viewport" models)
            // (and wherever it is on the screen: farther up a tilted map everything is drawn smaller, which is made up for, CroniX-Business #780)
            val at = anchor(lat, lon)
            val even = evenSize(at[15], midW)
            // (and a car is never smaller than a real one on that road, zoomed in close: see [CarGrow])
            val mpu = (c.pxPerUnit / density / Math.max(ppm, 1e-9) * CarGrow.of(c.carPx, ppm * density / even, shortPx)).toFloat() * even
            GLES20.glUniform3f(uScale, mpu, mpu, mpu)
            if (carVbo == 0) { val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); carVbo = ids[0] }
            carInst.position(0); carInst.put(0f); carInst.put(0f); carInst.put(Math.toRadians(meH + c.turn).toFloat()); carInst.put(0f); carInst.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, carVbo); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, 16, carInst, GLES20.GL_DYNAMIC_DRAW)
            GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, at, 0)
            // (no haze on your own car)
            GLES20.glUniform3f(uFog, 1e9f, 2e9f, 0f)
            // the untinted part first (the disc under the arrow, or the car's glass, lights and tyres), then the part in your colour
            // (round the arrow's disc: a soft glow fading out from its rim, brighter at night)
            if (c.body.startsWith("arrow")) halo()?.let { m ->
                GLES20.glUniform2f(uGlow, 1f, 1f)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, carVbo); GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                drawMesh(m, 1)
            }
            if (c.parts.isNotEmpty()) mesh(c.parts, arrayOf(c.parts), false)?.let { m ->
                // (a little more self-lit at night, so it doesn't sink into the dark map)
                val gp = Math.min(1f, c.glowParts.toFloat() + 0.35f * night)
                GLES20.glUniform2f(uGlow, gp, gp)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, carVbo); GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                drawMesh(m, 1)
            }
            val locator = locatorVisibility.ticket(c.body)
            val bodyMesh = if (PlusModels.singleFile(c.body)) ownGl(c.body) else mesh(c.body + "#t", arrayOf(c.body), true)
            if (locatorVisibility.report(locator, bodyMesh != null)) onLocatorVisibility?.invoke()
            bodyMesh?.let { m ->
                val col = c.colour
                GLES20.glUniform4f(uTint, ((col shr 16) and 255) / 255f, ((col shr 8) and 255) / 255f, (col and 255) / 255f, if (c.tint) 1f else 0f)
                val gb = Math.min(1f, c.glowBody.toFloat() + 0.35f * night)
                GLES20.glUniform2f(uGlow, gb, gb)
                if (m.artwork != null) {
                    if (!triedArt) {
                        triedArt = true
                        artProg = OwnArtShader.link(vs, fs, intArrayOf(aPos, aNrm, aCol, aE, aInst))
                    }
                    artProg?.setFrame(at, mpu, light, sun, shade, night, gb, prog)
                }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, carVbo); GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                drawMesh(m, 1)
            }
        }
        // (put things back as the rest of the layer expects them)
        GLES30.glVertexAttribDivisor(aInst, 0); GLES20.glDisableVertexAttribArray(aInst)
        GLES20.glDisableVertexAttribArray(aPos); GLES20.glDisableVertexAttribArray(aNrm); GLES20.glDisableVertexAttribArray(aCol); GLES20.glDisableVertexAttribArray(aE)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDepthMask(true)
    }
    private val kSize = DoubleArray(KINDS) { 1.0 }

    /** The GL things were lost with the map's drawing context: forget them (without deleting), so they're made again. */
    fun forget() {
        if (locatorVisibility.contextLost()) onLocatorVisibility?.invoke()
        // GPU names belong to the old context. A completed CPU model can be uploaded again without decoding.
        // A pending read is cancelled, including when the same file is requested again after recreation.
        ownRead.invalidate(keepReady = true)
        prog = 0; tried = false; meshes.clear(); carVbo = 0; artProg = null; triedArt = false; gpuOwnKey = null
        for (k in 0 until KINDS) { instVbo[k] = 0; instVer[k] = -1; instN[k] = 0 }
    }
    /** Lets go of the GL things (on the drawing thread, while the context is still there). */
    private fun releaseMesh(m: GlMesh) {
        m.artwork?.free()
        GLES20.glDeleteBuffers(2, intArrayOf(m.vbo, m.ibo), 0)
    }
    fun free() {
        try {
            if (prog != 0) GLES20.glDeleteProgram(prog)
            artProg?.free()
            for (m in meshes.values) if (m != null) releaseMesh(m)
            for (k in 0 until KINDS) if (instVbo[k] != 0) GLES20.glDeleteBuffers(1, intArrayOf(instVbo[k]), 0)
            if (carVbo != 0) GLES20.glDeleteBuffers(1, intArrayOf(carVbo), 0)
        } catch (e: Throwable) { }
        forget()
    }
}

/** One decoded custom model, separate from its GPU resources. Tickets also distinguish two readings of the same file. */
internal class OwnReadSlot<T : Any> {
    data class Ticket(val key: String, val generation: Long)
    private data class Entry<T>(val ticket: Ticket? = null, val model: T? = null, val status: Int = 0)
    @Volatile private var entry = Entry<T>()
    private var generation = 0L // guarded by this slot's monitor
    val status: Int get() = entry.status
    val hasSelection: Boolean get() = entry.ticket != null
    fun ready(key: String): T? = entry.let { if (it.ticket?.key == key) it.model else null }

    @Synchronized fun begin(key: String): Ticket? {
        if (entry.ticket?.key == key) return null // already reading, ready, or failed for this file
        val ticket = Ticket(key, ++generation)
        entry = Entry(ticket = ticket)
        return ticket
    }

    @Synchronized fun complete(ticket: Ticket, model: T?, onResult: (Int) -> Unit): Boolean {
        if (entry.ticket != ticket || entry.status != 0) return false
        val status = if (model == null) 2 else 1
        entry = Entry(ticket, model, status)
        onResult(status) // keep notifications ordered with invalidate/begin, even when reselecting the same file
        return true
    }

    @Synchronized fun invalidate(keepReady: Boolean) {
        if (!keepReady || entry.model == null) entry = Entry()
    }
}

/** How much bigger your car is made for being [w] from the camera, when what the map is centred on is [mid] from it: three times at most, so it isn't huge near the horizon. */
internal fun evenSize(w: Float, mid: Float): Float = if (w > 0f && mid > 0f) (w / mid).coerceIn(0.5f, 3f) else 1f
