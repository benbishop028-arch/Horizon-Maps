@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps.extension.style.precipitations.generated

import com.mapbox.maps.Style

/** Rain and snow (the MapLibre map draws its own weather in the GitHub version). */
open class Precipitation {
    fun density(v: Any) {}; fun intensity(v: Any) {}; fun opacity(v: Any) {}; fun vignette(v: Any) {}; fun centerThinning(v: Any) {}
    fun color(v: Any) {}; fun direction(v: Any) {}; fun dropSize(v: Any) {}; fun flakeSize(v: Any) {}; fun distortionStrength(v: Any) {}
    fun vignetteColor(v: Any) {}
}
class Rain : Precipitation()
class Snow : Precipitation()
fun rain(block: Rain.() -> Unit): Rain = Rain().apply(block)
fun snow(block: Snow.() -> Unit): Snow = Snow().apply(block)
fun Style.setRain(rain: Rain) {}
fun Style.removeRain() {}
fun Style.setSnow(snow: Snow) {}
fun Style.removeSnow() {}
