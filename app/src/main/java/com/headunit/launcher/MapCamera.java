package com.headunit.launcher;

import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;

/**
 * A MapLibre camera with the tilt it is given. MapLibre's own builder cuts any tilt down to 60 degrees, though the map itself goes
 * further, and its constructor is hidden from Kotlin but not from Java, which is the only reason this is a Java file (#759).
 */
final class MapCamera {
    private MapCamera() {}

    static CameraPosition at(LatLng target, double zoom, double tilt, double bearing, double[] padding) {
        return new CameraPosition(target, zoom, tilt, bearing, padding);
    }
}
