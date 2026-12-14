@file:Suppress("unused")
package com.mapbox.maps.extension.style.sources

import com.mapbox.maps.Style
import com.mapbox.maps.extension.style.StyleContract

/** A source of map data (the GitHub version keeps none of its data: the MapLibre map is given it directly). */
abstract class Source(override val sourceId: String, internal val type: String) : StyleContract.StyleSourceExtension

fun Style.addSource(source: StyleContract.StyleSourceExtension) = addSourceObj(source.sourceId, source)
inline fun <reified T : Source> Style.getSourceAs(sourceId: String): T? = getSourceAny(sourceId) as? T
fun Style.getSource(sourceId: String): Source? = getSourceAny(sourceId) as? Source
fun Style.getSourceAny(sourceId: String): Any? = sourceObjPublic(sourceId)
