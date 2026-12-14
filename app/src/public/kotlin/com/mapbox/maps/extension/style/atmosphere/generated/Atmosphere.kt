@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps.extension.style.atmosphere.generated

import com.mapbox.maps.Style

/** The sky's haze (drawn by the MapLibre map's own layer in the GitHub version). */
class Atmosphere {
    fun color(v: Any) {}; fun highColor(v: Any) {}; fun horizonBlend(v: Any) {}; fun range(v: Any) {}
    fun spaceColor(v: Any) {}; fun starIntensity(v: Any) {}; fun verticalRange(v: Any) {}
}
fun atmosphere(block: Atmosphere.() -> Unit): Atmosphere = Atmosphere().apply(block)
fun Style.setAtmosphere(atmosphere: Atmosphere) {}
fun Style.removeAtmosphere() {}
