@file:Suppress("unused")
package com.mapbox.bindgen

/*
 * The GitHub version has no Mapbox library: these few stand-ins keep the shapes the app's code was written against, but nothing is
 * drawn. The map's extras (route, warnings, pins...) are kept here as plain style data and copied to the MapLibre map, which draws them.
 */

/** A style value: null, a Boolean, a number (Long or Double), a String, a list of values, or a map of them. */
open class Value internal constructor(internal val raw: Any?, @Suppress("UNUSED_PARAMETER") tag: Unit) {
    constructor(v: String) : this(v, Unit)
    constructor(v: Double) : this(v, Unit)
    constructor(v: Long) : this(v, Unit)
    constructor(v: Boolean) : this(v, Unit)
    constructor(v: List<Value>) : this(v, Unit)
    constructor(v: HashMap<String, Value>) : this(v, Unit)

    /** As Mapbox gives it: the String, Boolean, Double or Long, a List of values, or a HashMap of them. */
    val contents: Any? get() = raw

    fun toJson(): String = StringBuilder().also { write(it, this) }.toString()
    override fun toString(): String = toJson()
    override fun equals(other: Any?): Boolean = other is Value && other.toJson() == toJson()
    override fun hashCode(): Int = toJson().hashCode()

    companion object {
        @JvmStatic fun valueOf(v: String) = Value(v)
        @JvmStatic fun valueOf(v: Double) = Value(v)
        @JvmStatic fun valueOf(v: Long) = Value(v)
        @JvmStatic fun valueOf(v: Boolean) = Value(v)
        @JvmStatic fun valueOf(v: List<Value>) = Value(v)
        @JvmStatic fun valueOf(v: HashMap<String, Value>) = Value(v)
        @JvmStatic fun nullValue() = Value(null, Unit)

        /** Reads JSON into values. */
        @JvmStatic fun fromJson(json: String): Expected<String, Value> = try {
            val t = org.json.JSONTokener(json).nextValue()
            Expected(null, of(t))
        } catch (e: Throwable) { Expected(e.message ?: "bad JSON", null) }

        /** A value from anything: JSON objects and arrays, Kotlin lists and maps, numbers, text, values themselves. */
        @JvmStatic fun of(x: Any?): Value = when (x) {
            null, org.json.JSONObject.NULL -> Value(null, Unit)
            is Value -> x
            is String -> Value(x)
            is Boolean -> Value(x)
            is Int -> Value(x.toLong())
            is Long -> Value(x)
            is Float -> Value(x.toDouble())
            is Double -> Value(x)
            is Number -> Value(x.toDouble())
            is Enum<*> -> Value(x.toString())
            is org.json.JSONArray -> Value(ArrayList<Value>().also { l -> for (i in 0 until x.length()) l += of(x.opt(i)) })
            is org.json.JSONObject -> Value(HashMap<String, Value>().also { m -> for (k in x.keys()) m[k] = of(x.opt(k)) })
            is Array<*> -> Value(x.map { of(it) })
            is DoubleArray -> Value(x.map { Value(it) })
            is Iterable<*> -> Value(x.map { of(it) })
            is Map<*, *> -> Value(HashMap<String, Value>().also { m -> for ((k, v) in x) m[k.toString()] = of(v) })
            else -> Value(x.toString())
        }

        private fun write(sb: StringBuilder, v: Value) {
            when (val r = v.raw) {
                null -> sb.append("null")
                is String -> sb.append(org.json.JSONObject.quote(r))
                is Boolean -> sb.append(r)
                is Long -> sb.append(r)
                is Double -> if (r.isNaN() || r.isInfinite()) sb.append("null") else if (r == Math.rint(r) && Math.abs(r) < 1e15) sb.append(r.toLong()).append(".0") else sb.append(r)
                is List<*> -> { sb.append('['); r.forEachIndexed { i, x -> if (i > 0) sb.append(','); write(sb, x as Value) }; sb.append(']') }
                is Map<*, *> -> { sb.append('{'); var first = true; for ((k, x) in r) { if (!first) sb.append(','); first = false; sb.append(org.json.JSONObject.quote(k.toString())).append(':'); write(sb, x as Value) }; sb.append('}') }
                else -> sb.append(org.json.JSONObject.quote(r.toString()))
            }
        }
    }
}

/** A result: a value, or an error. */
class Expected<E, V>(private val err: E?, private val v: V?) {
    val value: V? get() = v
    val error: E? get() = err
    val isValue: Boolean get() = err == null
    val isError: Boolean get() = err != null
}

/** Nothing (a call that only says whether it worked). */
class None private constructor() { companion object { @JvmStatic fun getInstance(): None = I; private val I = None() } }
