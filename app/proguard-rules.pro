# Rules for R8, which shrinks the release APK by removing code and resources the app never uses.
# (The libraries bring their own rules: Mapbox, Android Auto, Compose, Play billing. These cover what they don't.)

# Shrink only: don't rename classes. The problem report, background log and Android Auto diagnostics name the classes and
# lines that did something, and they must stay readable without a mapping file. Most of the size saving comes from removing
# unused code (above all the big icon library), not from shorter names.
-dontobfuscate
# No optimising either: it merges small functions into their callers, which changes the class and line numbers those logs
# show (e.g. "RouteSync:84 < NavEngine:3191" in the problem report's "Last routes ended").
-dontoptimize
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*

# Offline routing (Valhalla): native code calls into these classes, and the engine turns its requests and answers into
# objects with Moshi by reflection, so nothing in them may be removed or changed.
-keep class com.valhalla.** { *; }
-keep class io.github.rallista.** { *; }
-dontwarn com.valhalla.**
-dontwarn io.github.rallista.**

# Moshi's Kotlin reflection (used by the engine above, and by the offline engine test in Settings, which finds it by name)
-keep class com.squareup.moshi.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn com.squareup.moshi.**
-dontwarn org.jetbrains.annotations.**

# Android Auto (Google's car app library): kept whole, as it was before shrinking was turned on. The car's host rebuilds the
# app's screens and buttons from these classes by reflection; after shrinking, Android Auto's own map buttons stopped coming
# back in full screen when the rotary knob was turned or the map was tapped (#521, #455).
-keep class androidx.car.app.** { *; }
-dontwarn androidx.car.app.**

-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**

# The MapLibre test map's landmark layer: called from native code (src/main/cpp/landmark_layer.cpp) by name
-keep class com.headunit.launcher.LandmarkLayer {
    public void nativeInit();
    public void nativeRender(double[]);
    public void nativeContextLost();
    public void nativeDeinit();
    native <methods>;
}
# (and its top layer, for your 3D car or arrow over the route's arrows: the same calls)
-keep class com.headunit.launcher.LandmarkLayer$CarOnTop {
    public void nativeInit();
    public void nativeRender(double[]);
    public void nativeContextLost();
    public void nativeDeinit();
}

# MapLibre test map: the tilt limit is set on MapLibre's native part directly (MapLibreEngine.liftTilt), found by name
-keepclassmembers class org.maplibre.android.maps.MapLibreMap { private final org.maplibre.android.maps.NativeMap nativeMapView; }
-keepclassmembers class org.maplibre.android.maps.NativeMapView { public void setMaxPitch(double); }
-keepclassmembers class org.maplibre.android.maps.NativeMapView { public void setPitch(double, long); }

# GeoJSON shapes (the GitHub edition's small open-source GeoJSON library, read and written with Gson by reflection)
-keep class com.mapbox.geojson.** { *; }
-dontwarn com.mapbox.geojson.**
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
-dontwarn com.google.auto.value.**
