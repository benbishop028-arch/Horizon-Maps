package com.mapbox.maps.extension.style

interface StyleContract {
    /** Something that can be added to a style as a source. */
    interface StyleSourceExtension { val sourceId: String }
}
