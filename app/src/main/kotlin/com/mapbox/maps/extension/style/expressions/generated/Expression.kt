@file:Suppress("unused")
package com.mapbox.maps.extension.style.expressions.generated

import com.mapbox.bindgen.Value

/** A style expression, kept as its JSON (a list whose first item is the operator), or a bare literal. */
class Expression internal constructor(raw: Any?) : Value(raw, Unit) {
    companion object {
        private fun op(name: String, vararg args: Any?): Expression = Expression(ArrayList<Value>().also { l -> l += Value(name); for (a in args) l += Value.of(a) })

        @JvmStatic fun literal(v: Double) = Expression(v)
        @JvmStatic fun literal(v: Long) = Expression(v)
        @JvmStatic fun literal(v: Boolean) = Expression(v)
        @JvmStatic fun literal(v: String) = Expression(v)
        @JvmStatic fun literal(v: List<Any>) = op("literal", Value.of(v))
        @JvmStatic fun literal(v: HashMap<String, Any>) = op("literal", Value.of(v))
        @JvmStatic fun color(c: Int) = rgba(((c shr 16) and 255).toDouble(), ((c shr 8) and 255).toDouble(), (c and 255).toDouble(), ((c ushr 24) and 255) / 255.0)
        @JvmStatic fun rgba(r: Double, g: Double, b: Double, a: Double) = op("rgba", r, g, b, a)
        @JvmStatic fun rgba(vararg e: Expression) = op("rgba", *e)
        @JvmStatic fun rgb(r: Double, g: Double, b: Double) = op("rgb", r, g, b)
        @JvmStatic fun get(key: String) = op("get", key)
        @JvmStatic fun get(key: Expression) = op("get", key)
        @JvmStatic fun get(key: String, obj: Expression) = op("get", key, obj)
        @JvmStatic fun has(key: String) = op("has", key)
        @JvmStatic fun has(key: Expression) = op("has", key)
        @JvmStatic fun eq(vararg e: Expression) = op("==", *e)
        @JvmStatic fun neq(vararg e: Expression) = op("!=", *e)
        @JvmStatic fun gt(vararg e: Expression) = op(">", *e)
        @JvmStatic fun gte(vararg e: Expression) = op(">=", *e)
        @JvmStatic fun lt(vararg e: Expression) = op("<", *e)
        @JvmStatic fun lte(vararg e: Expression) = op("<=", *e)
        @JvmStatic fun all(vararg e: Expression) = op("all", *e)
        @JvmStatic fun any(vararg e: Expression) = op("any", *e)
        @JvmStatic fun not(e: Expression) = op("!", e)
        @JvmStatic fun coalesce(vararg e: Expression) = op("coalesce", *e)
        @JvmStatic fun switchCase(vararg e: Expression) = op("case", *e)
        @JvmStatic fun match(vararg e: Expression) = op("match", *e)
        @JvmStatic fun step(vararg e: Expression) = op("step", *e)
        @JvmStatic fun toNumber(vararg e: Expression) = op("to-number", *e)
        @JvmStatic fun product(vararg e: Expression) = op("*", *e)
        @JvmStatic fun sum(vararg e: Expression) = op("+", *e)
        @JvmStatic fun subtract(vararg e: Expression) = op("-", *e)
        @JvmStatic fun division(vararg e: Expression) = op("/", *e)
        @JvmStatic fun concat(vararg e: Expression) = op("concat", *e)
        @JvmStatic fun interpolate(vararg e: Expression) = op("interpolate", *e)
        @JvmStatic fun linear() = op("linear")
        @JvmStatic fun exponential(base: Double) = op("exponential", base)
        @JvmStatic fun exponential(base: Expression) = op("exponential", base)
        @JvmStatic fun zoom() = op("zoom")
        @JvmStatic fun geometryType() = op("geometry-type")
        @JvmStatic fun lineProgress() = op("line-progress")
        @JvmStatic fun heatmapDensity() = op("heatmap-density")
        @JvmStatic fun id() = op("id")
        /** An expression written as JSON text. */
        @JvmStatic fun fromRaw(json: String): Expression {
            val v = Value.fromJson(json).value ?: throw IllegalArgumentException("bad expression")
            return Expression(v.contents)
        }
    }
}
