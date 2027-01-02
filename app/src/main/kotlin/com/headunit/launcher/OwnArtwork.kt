package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20 as G
import android.opengl.GLES30 as G3
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Optional artwork alongside the legacy, complete coloured mesh. No change to its vertices or indices. */
internal class OwnArtwork(val uv: FloatArray, val pics: List<Pic>, val spans: List<Span>) {
    class Pic(val rgba: ByteBuffer, val w: Int, val h: Int, val wrapS: Int, val wrapT: Int, val min: Int, val mag: Int)
    class Span(val first: Int, val count: Int, val image: Int, val tint: FloatArray)
    private class Chunk(val base: Int, val count: Int, val uv: FloatArray)
    class Reader(private val j: JSONObject, private val bytes: ByteArray, private val bin: Int,
                 private val textureDecoder: ((Int) -> Pic?)? = null) {
        private val spans = mutableListOf<Span>(); private val chunks = mutableListOf<Chunk>()
        private val pics = mutableListOf<Pic>(); private val byTex = HashMap<Int, Int>()
        // 6 MiB of RGBA pixels, no more than 8 MiB GPU incl. mipmaps for the supported power-of-two bus images.
        private var remaining = 1_572_864L
        fun add(t: Int, first: Int, ni: Int, base: Int, n: Int, uv: FloatArray, tint: FloatArray) {
            if (ni <= 0 || first < 0 || n <= 0 || spans.size >= 32 || uv.size < n * 2 || !uv.all { it.isFinite() } || !tint.all { it.isFinite() }) return
            val i = byTex.getOrPut(t) { if (pics.size >= 8) -1 else try { (if (textureDecoder == null) decode(t) else textureDecoder.invoke(t))?.let { pics.add(it); pics.lastIndex } ?: -1 } catch (_: RuntimeException) { -1 } catch (_: OutOfMemoryError) { -1 } }
            if (i < 0) return
            spans.add(Span(first, ni, i, tint)); chunks.add(Chunk(base, n, uv))
        }
        private fun decode(t: Int): Pic? {
            val tx = j.optJSONArray("textures")?.optJSONObject(t) ?: return null
            val im = j.optJSONArray("images")?.optJSONObject(tx.optInt("source", -1)) ?: return null
            if (im.has("uri") || im.optString("mimeType") !in setOf("image/png", "image/jpeg")) return null
            val v = j.optJSONArray("bufferViews")?.optJSONObject(im.optInt("bufferView", -1)) ?: return null
            if (v.optInt("buffer", 0) != 0) return null
            val start = bin.toLong() + v.optLong("byteOffset", 0L); val len = v.optLong("byteLength", -1L)
            if (start < bin || start > bytes.size || len !in 1..(bytes.size.toLong() - start)) return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }; val off = start.toInt()
            BitmapFactory.decodeByteArray(bytes, off, len.toInt(), opts)
            val w = opts.outWidth; val h = opts.outHeight
            // Unsupported and oversized art keeps legacy colours instead of overrunning memory or modifying the asset.
            if (w !in 1..2048 || h !in 1..2048 || w.toLong() * h > remaining) return null
            val sm = j.optJSONArray("samplers")?.optJSONObject(tx.optInt("sampler", -1))
            val ws = sm?.optInt("wrapS", G.GL_REPEAT) ?: G.GL_REPEAT; val wt = sm?.optInt("wrapT", G.GL_REPEAT) ?: G.GL_REPEAT
            val min = sm?.optInt("minFilter", G.GL_LINEAR_MIPMAP_LINEAR) ?: G.GL_LINEAR_MIPMAP_LINEAR
            val mag = sm?.optInt("magFilter", G.GL_LINEAR) ?: G.GL_LINEAR
            if (ws !in WRAPS || wt !in WRAPS || min !in MINS || mag !in MAGS) return null
            val bm = BitmapFactory.decodeByteArray(bytes, off, len.toInt(), BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888; inScaled = false; inPremultiplied = false }) ?: return null
            try {
                if (bm.width != w || bm.height != h) return null
                // RGBA byte order is explicit. No texture Y flip: glTF and the decoder use the top scanline for v=0.
                val rgba = ByteBuffer.allocateDirect(w * h * 4); val row = IntArray(w)
                for (y in 0 until h) {
                    bm.getPixels(row, 0, w, 0, y, w, 1)
                    for (c in row) { rgba.put((c ushr 16).toByte()); rgba.put((c ushr 8).toByte()); rgba.put(c.toByte()); rgba.put(0xff.toByte()) }
                }
                rgba.position(0); remaining -= w.toLong() * h; return Pic(rgba, w, h, ws, wt, min, mag)
            } finally { bm.recycle() }
        }
        fun finish(vertexCount: Int): OwnArtwork? {
            if (spans.isEmpty()) return null
            val uv = FloatArray(vertexCount * 2)
            for (p in chunks) System.arraycopy(p.uv, 0, uv, p.base * 2, p.count * 2)
            return OwnArtwork(uv, pics, spans)
        }
    }
    companion object {
        private val WRAPS = setOf(G.GL_CLAMP_TO_EDGE, G.GL_REPEAT, G.GL_MIRRORED_REPEAT)
        private val MAGS = setOf(G.GL_LINEAR, G.GL_NEAREST)
        private val MINS = MAGS + setOf(G.GL_LINEAR_MIPMAP_LINEAR,G.GL_NEAREST_MIPMAP_NEAREST,G.GL_LINEAR_MIPMAP_NEAREST,G.GL_NEAREST_MIPMAP_LINEAR)
    }
}

/** Separate linked program, compiled only for eligible imported textures; the original stock shader has no sampler/texture lookup. */
internal class OwnArtShader(private val prog: Int, private val at: IntArray) {
    val art = G.glGetAttribLocation(prog,"a_art"); private val factor=G.glGetUniformLocation(prog,"u_factor")
    private val tex=ul("u_art"); private val mvp=ul("u_mvp"); private val light=ul("u_light"); private val scale=ul("u_scale")
    private val thin=ul("u_thin"); private val sun=ul("u_sun"); private val shade=ul("u_shade"); private val night=ul("u_night")
    private val glow=ul("u_glow"); private val tint=ul("u_tint"); private val fog=ul("u_fog"); private val haze=ul("u_haze")
    private fun ul(name:String)=G.glGetUniformLocation(prog,name)
    fun setFrame(m:FloatArray,k:Float,l:FloatArray,s:FloatArray,sh:FloatArray,n:Float,g:Float,restore:Int) {
        G.glUseProgram(prog); G.glUniformMatrix4fv(mvp,1,false,m,0);G.glUniform3f(scale,k,k,k);G.glUniform3fv(light,1,l,0);G.glUniform3fv(sun,1,s,0);G.glUniform3fv(shade,1,sh,0)
        G.glUniform2f(thin,0f,0f); G.glUniform1f(night,n); G.glUniform2f(glow,g,g); G.glUniform4f(tint,0f,0f,0f,0f);G.glUniform3f(fog,1e9f,2e9f,0f);G.glUniform3f(haze,0f,0f,0f);G.glUniform1i(tex,0);G.glUseProgram(restore)
    }
    fun setup(vbo:Int,ibo:Int,uv:Int,inst:Int) {
        G.glBindBuffer(G.GL_ARRAY_BUFFER,vbo)
        for (i in 0..3) { G.glEnableVertexAttribArray(at[i]);G.glVertexAttribPointer(at[i],intArrayOf(3,3,4,2)[i],G.GL_FLOAT,false,48,intArrayOf(0,12,24,40)[i]) }
        G.glBindBuffer(G.GL_ARRAY_BUFFER,inst);G.glEnableVertexAttribArray(at[4]);G.glVertexAttribPointer(at[4],4,G.GL_FLOAT,false,16,0);G3.glVertexAttribDivisor(at[4],1)
        G.glBindBuffer(G.GL_ARRAY_BUFFER,uv);G.glEnableVertexAttribArray(art);G.glVertexAttribPointer(art,2,G.GL_FLOAT,false,8,0);G.glBindBuffer(G.GL_ELEMENT_ARRAY_BUFFER,ibo)
    }
    fun bind(t:FloatArray,id:Int) { G.glUseProgram(prog);G.glUniform3fv(factor,1,t,0);G.glBindTexture(G.GL_TEXTURE_2D,id) }
    fun free() = G.glDeleteProgram(prog)
    companion object {
        fun link(vs:String,fs:String,attr:IntArray):OwnArtShader? {
            val ok=IntArray(1);val shaders=IntArray(2);var p=0;var kept=false
            try {
                for ((i,src) in arrayOf(vs,fs).withIndex()) {
                    val h=G.glCreateShader(if(i==0)G.GL_VERTEX_SHADER else G.GL_FRAGMENT_SHADER);if(h==0)return null;shaders[i]=h
                    G.glShaderSource(h,"#define HORIZON_ART\n"+src);G.glCompileShader(h);G.glGetShaderiv(h,G.GL_COMPILE_STATUS,ok,0);if(ok[0]==0)return null
                }
                p=G.glCreateProgram();if(p==0)return null;for(h in shaders) G.glAttachShader(p,h)
                for ((i,a) in arrayOf("a_pos","a_nrm","a_col","a_e","a_inst").withIndex()) G.glBindAttribLocation(p,attr[i],a)
                G.glLinkProgram(p);G.glGetProgramiv(p,G.GL_LINK_STATUS,ok,0);if(ok[0]==0)return null
                val out=OwnArtShader(p,attr);if(out.art<0)return null;kept=true;return out
            } finally { for(h in shaders)if(h!=0)G.glDeleteShader(h);if(!kept && p!=0)G.glDeleteProgram(p) }
        }
    }
}

/** Texture handles and VAO belong only to the current StreetModels / GL context. Forget (not delete) after loss. */
internal class OwnGpuArt private constructor(private val uv:IntArray,private val ids:IntArray,private val spans:List<OwnArtwork.Span>) {
    private val vao = IntArray(1);private val state=IntArray(5)
    fun drawOpaque(a:OwnArtShader,base:Int,count:Int,vbo:Int,ibo:Int,inst:Int) {
        G.glGetIntegerv(G.GL_ACTIVE_TEXTURE,state,0);G.glActiveTexture(G.GL_TEXTURE0);G.glGetIntegerv(G.GL_TEXTURE_BINDING_2D,state,1)
        G.glGetIntegerv(G3.GL_SAMPLER_BINDING,state,2);G.glGetIntegerv(G3.GL_VERTEX_ARRAY_BINDING,state,3);G.glGetIntegerv(G.GL_ARRAY_BUFFER_BINDING,state,4)
        try {
            if(vao[0]==0){G3.glGenVertexArrays(1,vao,0);if(vao[0]==0){draw(0,count);return};G3.glBindVertexArray(vao[0]);a.setup(vbo,ibo,uv[0],inst);G3.glBindVertexArray(state[3])}
            G3.glBindSampler(0,0);var end=0
            for(i in spans.indices){val s=spans[i];if(s.first>end){G.glUseProgram(base);G3.glBindVertexArray(state[3]);draw(end,s.first-end)}
                G3.glBindVertexArray(vao[0]);a.bind(s.tint,ids[s.image]);draw(s.first,s.count);end=s.first+s.count}
            G.glUseProgram(base);G3.glBindVertexArray(state[3]);if(end<count)draw(end,count-end)
        } finally {G.glUseProgram(base);G3.glBindVertexArray(state[3]);G.glBindBuffer(G.GL_ARRAY_BUFFER,state[4]);G.glBindTexture(G.GL_TEXTURE_2D,state[1]);G3.glBindSampler(0,state[2]);G.glActiveTexture(state[0])}
    }
    private fun draw(start:Int,count:Int)=G3.glDrawElementsInstanced(G.GL_TRIANGLES,count,G.GL_UNSIGNED_INT,start*4,1)
    fun free(){if(vao[0]!=0)G3.glDeleteVertexArrays(1,vao,0);G.glDeleteBuffers(1,uv,0);G.glDeleteTextures(ids.size,ids,0)}
    companion object {
        fun upload(cpu:OwnArtwork):OwnGpuArt? {
            // Errors already left by another layer must not make a successful artwork upload fall back to corner colours.
            // Bound the drain: if this context keeps reporting errors, do not attempt an upload.
            if (!clearPendingOwnArtErrors { G.glGetError() }) return null
            val state=IntArray(9);val out=OwnGpuArt(IntArray(1),IntArray(cpu.pics.size),cpu.spans);var keep=false
            G.glGetIntegerv(G.GL_ACTIVE_TEXTURE,state,0);G.glActiveTexture(G.GL_TEXTURE0);G.glGetIntegerv(G.GL_TEXTURE_BINDING_2D,state,1)
            G.glGetIntegerv(G.GL_ARRAY_BUFFER_BINDING,state,2);G.glGetIntegerv(G3.GL_PIXEL_UNPACK_BUFFER_BINDING,state,3)
            val unpack=intArrayOf(G.GL_UNPACK_ALIGNMENT,G3.GL_UNPACK_ROW_LENGTH,G3.GL_UNPACK_SKIP_ROWS,G3.GL_UNPACK_SKIP_PIXELS)
            for(i in unpack.indices)G.glGetIntegerv(unpack[i],state,i+4)
            try {
                G.glGetIntegerv(G.GL_MAX_TEXTURE_SIZE,state,8);if(cpu.pics.any{it.w>state[8]||it.h>state[8]})return null
                G3.glBindBuffer(G3.GL_PIXEL_UNPACK_BUFFER,0);for(i in unpack.indices)G.glPixelStorei(unpack[i],if(i==0)4 else 0)
                G.glGenBuffers(1,out.uv,0);G.glGenTextures(out.ids.size,out.ids,0);if(out.uv[0]==0||out.ids.any{it==0})return null
                val uvb=ByteBuffer.allocateDirect(cpu.uv.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();uvb.put(cpu.uv);uvb.position(0)
                G.glBindBuffer(G.GL_ARRAY_BUFFER,out.uv[0]);G.glBufferData(G.GL_ARRAY_BUFFER,cpu.uv.size*4,uvb,G.GL_STATIC_DRAW)
                for((i,pic) in cpu.pics.withIndex()){
                    G.glBindTexture(G.GL_TEXTURE_2D,out.ids[i]);G.glTexParameteri(G.GL_TEXTURE_2D,G.GL_TEXTURE_WRAP_S,pic.wrapS);G.glTexParameteri(G.GL_TEXTURE_2D,G.GL_TEXTURE_WRAP_T,pic.wrapT)
                    G.glTexParameteri(G.GL_TEXTURE_2D,G.GL_TEXTURE_MIN_FILTER,pic.min);G.glTexParameteri(G.GL_TEXTURE_2D,G.GL_TEXTURE_MAG_FILTER,pic.mag)
                    G.glTexImage2D(G.GL_TEXTURE_2D,0,G.GL_RGBA,pic.w,pic.h,0,G.GL_RGBA,G.GL_UNSIGNED_BYTE,pic.rgba.duplicate())
                    if(pic.min!=G.GL_NEAREST && pic.min!=G.GL_LINEAR)G.glGenerateMipmap(G.GL_TEXTURE_2D)
                    if(G.glGetError()!=G.GL_NO_ERROR)return null
                };keep=true;return out
            } catch(e:RuntimeException){return null} catch(e:OutOfMemoryError){return null} finally {
                if(!keep)out.free();G.glBindBuffer(G.GL_ARRAY_BUFFER,state[2]);G.glBindTexture(G.GL_TEXTURE_2D,state[1]);G.glActiveTexture(state[0]);G3.glBindBuffer(G3.GL_PIXEL_UNPACK_BUFFER,state[3]);for(i in unpack.indices)G.glPixelStorei(unpack[i],state[i+4])
            }
        }
    }
}

/** At most nine polls before touching GL state, allowing eight stale errors and one clean check. */
internal fun clearPendingOwnArtErrors(readError: () -> Int): Boolean {
    repeat(9) { if (readError() == G.GL_NO_ERROR) return true }
    return false
}
