@file:Suppress("unused")
package com.mapbox.maps.extension.style.layers.generated

import com.mapbox.maps.extension.style.layers.TypedLayer

class LineLayer(layerId: String, sourceId: String) : TypedLayer<LineLayer>(layerId, "line", sourceId)
class SymbolLayer(layerId: String, sourceId: String) : TypedLayer<SymbolLayer>(layerId, "symbol", sourceId)
class FillLayer(layerId: String, sourceId: String) : TypedLayer<FillLayer>(layerId, "fill", sourceId)
class CircleLayer(layerId: String, sourceId: String) : TypedLayer<CircleLayer>(layerId, "circle", sourceId)
class FillExtrusionLayer(layerId: String, sourceId: String) : TypedLayer<FillExtrusionLayer>(layerId, "fill-extrusion", sourceId)
class RasterLayer(layerId: String, sourceId: String) : TypedLayer<RasterLayer>(layerId, "raster", sourceId)
class HillshadeLayer(layerId: String, sourceId: String) : TypedLayer<HillshadeLayer>(layerId, "hillshade", sourceId)
class ModelLayer(layerId: String, sourceId: String) : TypedLayer<ModelLayer>(layerId, "model", sourceId)
class ClipLayer(layerId: String, sourceId: String) : TypedLayer<ClipLayer>(layerId, "clip", sourceId)
class BackgroundLayer(layerId: String) : TypedLayer<BackgroundLayer>(layerId, "background", null)
