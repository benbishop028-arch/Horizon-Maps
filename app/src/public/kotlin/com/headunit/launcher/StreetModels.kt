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
        private val MIN_ZOOM = doubleArrayOf(15.0, 14.0, 14.0, 14.0, 13.0, 14.0)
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
    private class Pts(val lat: Double, val lon: Double, val inst: java.nio.FloatBuffer, val n: Int, val k: Double)
    private val pts = AtomicReferenceArray<Pts?>(KINDS)
    private val ver = IntArray(KINDS)
    @Volatile private var verNow = IntArray(KINDS)

    /** New points for a kind, as lat, lon, bearing (degrees) triples, [k] an extra size factor (Settings' traffic light size). Main thread. */
    fun set(kind: Int, p: DoubleArray, k: Double) {
        val n = p.size / 3
        if (n == 0) { pts.set(kind, null); bump(kind); return }
        val lat0 = p[0]; val lon0 = p[1]
        val mx = 111320.0 * Math.cos(Math.toRadians(lat0))
        val a = FloatArray(n * 4)
        for (i in 0 until n) {
            a[i * 4] = ((p[i * 3 + 1] - lon0) * mx).toFloat(); a[i * 4 + 1] = (-(p[i * 3] - lat0) * 111320.0).toFloat()
            a[i * 4 + 2] = Math.toRadians(p[i * 3 + 2]).toFloat(); a[i * 4 + 3] = 0f
        }
        val fb = ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); fb.put(a); fb.position(0)
        pts.set(kind, Pts(lat0, lon0, fb, n, k)); bump(kind)
    }
    private fun bump(kind: Int) { val v = verNow.copyOf(); v[kind]++; verNow = v }

    /** The full 3D car or arrow under your position. */
    class Car(val body: String, val parts: String, val colour: Int, val tint: Boolean, val pxPerUnit: Double, val glowBody: Double, val glowParts: Double)
    @Volatile var car: Car? = null
    @Volatile private var meLat = Double.NaN; @Volatile private var meLon = 0.0; @Volatile private var meH = 0.0
    fun me(p: LL?, heading: Double) { if (p == null) meLat = Double.NaN else { meLon = p.lon; meH = heading; meLat = p.lat } }

    /** Whether there is anything to draw (so the layer doesn't skip its frame). */
    val anything: Boolean get() { if (car != null && !meLat.isNaN()) return true; for (i in 0 until KINDS) if (pts.get(i) != null) return true; return false }
    @Volatile var note = ""; private set

    // ---- GL (drawing thread) ----
    private var prog = 0; private var tried = false
    private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var aE = 0; private var aInst = 0
    private var uMvp = 0; private var uLight = 0; private var uScale = 0; private var uSun = 0; private var uShade = 0; private var uNight = 0
    private var uGlow = 0; private var uTint = 0; private var uHaze = 0; private var uFog = 0
    private class GlMesh(val vbo: Int, val ibo: Int, val solidN: Int, val allN: Int)
    private val meshes = HashMap<String, GlMesh?>()
    private val instVbo = IntArray(KINDS); private val instVer = IntArray(KINDS) { -1 }; private val instN = IntArray(KINDS)
    private val instLat = DoubleArray(KINDS); private val instLon = DoubleArray(KINDS)
    private var carVbo = 0
    private val carInst: java.nio.FloatBuffer = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private val vs = """
        precision highp float;
        uniform mat4 u_mvp; uniform vec3 u_light; uniform vec3 u_scale;
        attribute vec3 a_pos; attribute vec3 a_nrm; attribute vec4 a_col; attribute vec2 a_e; attribute vec4 a_inst;
        varying vec4 v_c; varying float v_d; varying float v_w; varying vec2 v_e;
        void main() {
          // the files: x east, y up, -z north; turned clockwise by the bearing; here: x east, y south, z up (metres)
          float c = cos(a_inst.z); float s = sin(a_inst.z);
          float e = a_pos.x * u_scale.x; float n = -a_pos.z * u_scale.y;
          vec3 p = vec3(e * c + n * s, -(-e * s + n * c), a_pos.y * u_scale.z);
          gl_Position = u_mvp * vec4(p + vec3(a_inst.xy, 0.0), 1.0);
          v_w = gl_Position.w;
          float ne = a_nrm.x; float nn = -a_nrm.z;
          vec3 nr = vec3(ne * c + nn * s, -(-ne * s + nn * c), a_nrm.y);
          v_d = max(dot(normalize(nr + vec3(0.0, 0.0, 0.0001)), u_light), 0.0);
          v_c = a_col; v_e = a_e;
        }""".trimIndent()
    private val fs = """
        precision mediump float;
        uniform vec3 u_sun; uniform vec3 u_shade; uniform float u_night; uniform vec2 u_glow; uniform vec4 u_tint; uniform vec3 u_haze; uniform vec3 u_fog;
        varying vec4 v_c; varying float v_d; varying float v_w; varying vec2 v_e;
        void main() {
          vec3 col = v_c.rgb;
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
                uMvp = GLES20.glGetUniformLocation(p, "u_mvp"); uLight = GLES20.glGetUniformLocation(p, "u_light"); uScale = GLES20.glGetUniformLocation(p, "u_scale")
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
            // (a soft glow: less of it than at first, which was too much)
            val rings = floatArrayOf(0.80f, 0f, 0.88f, 0.38f, 0.95f, 0.2f, 1.05f, 0.06f, 1.17f, 0f)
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
                    v[at++] = 0.45f; v[at++] = 0.78f; v[at++] = 1f; v[at++] = al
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
        if (m.solidN > 0) GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, m.solidN, GLES20.GL_UNSIGNED_SHORT, 0, n)
        if (m.allN > m.solidN) {
            GLES20.glDepthMask(false)
            GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, m.allN - m.solidN, GLES20.GL_UNSIGNED_SHORT, m.solidN * 2, n)
            GLES20.glDepthMask(true)
        }
    }

    /**
     * Draws the street models and (with [withCar]) the car. [anchor] gives the matrix for metres east, south and up from a place;
     * [mapZoom] is the Mapbox map's zoom (the sizes are worked out from it, as there); [ppm] map points per metre; [density] the screen's.
     */
    fun draw(anchor: (Double, Double) -> FloatArray, mapZoom: Double, ppm: Double, density: Double, withFurniture: Boolean, withCar: Boolean,
             light: FloatArray, sun: FloatArray, shade: FloatArray, night: Float, haze: FloatArray, fog: FloatArray) {
        val c = car; val hasMe = !meLat.isNaN()
        if (!withFurniture && !(withCar && c != null && hasMe)) return
        if (!ready()) return
        GLES20.glUseProgram(prog)
        GLES20.glUniform3f(uLight, light[0], light[1], light[2])
        GLES20.glUniform3f(uSun, sun[0], sun[1], sun[2]); GLES20.glUniform3f(uShade, shade[0], shade[1], shade[2]); GLES20.glUniform1f(uNight, night)
        GLES20.glUniform3f(uHaze, haze[0], haze[1], haze[2]); GLES20.glUniform3f(uFog, fog[0], fog[1], fog[2])
        GLES20.glUniform4f(uTint, 0f, 0f, 0f, 0f)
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
                        instN[k] = p.n; instLat[k] = p.lat; instLon[k] = p.lon; kSize[k] = p.k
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
                    LAMP -> GLES20.glUniform2f(uGlow, if (nightLit) 0.3f else 0f, if (nightLit) 1f else 0.15f)
                    SIGNAL, SIGNAL_NEAR -> GLES20.glUniform2f(uGlow, 0.35f, 1f)
                    CAMERA, CAMERA_AVG -> GLES20.glUniform2f(uGlow, 0.5f, 0.5f)
                    else -> GLES20.glUniform2f(uGlow, 0.5f, 1f)
                }
                GLES20.glUniformMatrix4fv(uMvp, 1, false, anchor(instLat[k], instLon[k]), 0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, instVbo[k])
                GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                drawMesh(m, instN[k])
            }
        }
        if (withCar && c != null && hasMe) {
            val lat = meLat; val lon = meLon
            // (the same size on screen at every zoom, as Mapbox's "viewport" models)
            val mpu = (c.pxPerUnit / density / Math.max(ppm, 1e-9)).toFloat()
            GLES20.glUniform3f(uScale, mpu, mpu, mpu)
            if (carVbo == 0) { val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); carVbo = ids[0] }
            carInst.position(0); carInst.put(0f); carInst.put(0f); carInst.put(Math.toRadians(meH).toFloat()); carInst.put(0f); carInst.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, carVbo); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, 16, carInst, GLES20.GL_DYNAMIC_DRAW)
            GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, anchor(lat, lon), 0)
            // (no haze on your own car)
            GLES20.glUniform3f(uFog, 1e9f, 2e9f, 0f)
            // the untinted part first (the disc under the arrow, or the car's glass, lights and tyres), then the part in your colour
            // (round the arrow's disc: a soft glow fading out from its rim, brighter at night)
            if (c.body == "arrow") halo()?.let { m ->
                GLES20.glUniform2f(uGlow, 1f, 1f)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, carVbo); GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                drawMesh(m, 1)
            }
            mesh(c.parts, arrayOf(c.parts), false)?.let { m ->
                // (a little more self-lit at night, so it doesn't sink into the dark map)
                val gp = Math.min(1f, c.glowParts.toFloat() + 0.35f * night)
                GLES20.glUniform2f(uGlow, gp, gp)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, carVbo); GLES20.glVertexAttribPointer(aInst, 4, GLES20.GL_FLOAT, false, 16, 0)
                drawMesh(m, 1)
            }
            mesh(c.body + "#t", arrayOf(c.body), true)?.let { m ->
                val col = c.colour
                GLES20.glUniform4f(uTint, ((col shr 16) and 255) / 255f, ((col shr 8) and 255) / 255f, (col and 255) / 255f, if (c.tint) 1f else 0f)
                val gb = Math.min(1f, c.glowBody.toFloat() + 0.35f * night)
                GLES20.glUniform2f(uGlow, gb, gb)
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
        prog = 0; tried = false; meshes.clear(); carVbo = 0
        for (k in 0 until KINDS) { instVbo[k] = 0; instVer[k] = -1; instN[k] = 0 }
    }
    /** Lets go of the GL things (on the drawing thread, while the context is still there). */
    fun free() {
        try {
            if (prog != 0) GLES20.glDeleteProgram(prog)
            for (m in meshes.values) if (m != null) GLES20.glDeleteBuffers(2, intArrayOf(m.vbo, m.ibo), 0)
            for (k in 0 until KINDS) if (instVbo[k] != 0) GLES20.glDeleteBuffers(1, intArrayOf(instVbo[k]), 0)
            if (carVbo != 0) GLES20.glDeleteBuffers(1, intArrayOf(carVbo), 0)
        } catch (e: Throwable) { }
        forget()
    }
}
