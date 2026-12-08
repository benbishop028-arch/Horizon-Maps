package com.headunit.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.tomtom.sdk.common.configuration.buildSdkConfiguration
import com.tomtom.sdk.init.TomTomSdk
import com.tomtom.sdk.location.GeoPoint
import com.tomtom.sdk.map.display.MapLocationInfrastructure
import com.tomtom.sdk.map.display.camera.InitialCameraOptions
import com.tomtom.sdk.map.display.compose.TomTomMap
import com.tomtom.sdk.map.display.compose.model.MapDisplayInfrastructure
import com.tomtom.sdk.map.display.compose.state.rememberMapViewState
import com.tomtom.sdk.telemetry.UserConsent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * TomTom's Maps and Navigation SDK (2.7.2), GitHub edition only. This file is the only place that touches the SDK, so the rest of
 * the app never sees a TomTom class (the Google Play edition has an empty copy of this, see src/play). Nothing starts it until a
 * setting asks for it, and it never starts on a device that can't run it (see [TomTomSdkPolicy]).
 */
object TomTomSdkEngine {
    /** The SDK is part of this build. */
    const val COMPILED_IN = true

    private val lock = Mutex()

    /** Why the last start failed: the kind of error only, never the key (the problem report shows it). */
    @Volatile var lastError: String = ""
        internal set

    /** What stops the SDK running on this device, or null if nothing does. */
    fun problem(ctx: Context): TomTomSdkPolicy.Problem? {
        val app = ctx.applicationContext
        val memMb = try {
            val mi = ActivityManager.MemoryInfo()
            (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            mi.totalMem / (1024L * 1024L)
        } catch (e: Throwable) { 0L }
        // (version 0 of the feature means Vulkan 1.0 or newer)
        val vulkan = try { app.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL, 0) } catch (e: Throwable) { false }
        return TomTomSdkPolicy.problem(Process.is64Bit(), vulkan, memMb)
    }

    /**
     * Starts the SDK with the user's own TomTom key (once; later calls just say it's running). Works off the main thread, as TomTom
     * requires. No telemetry is sent to TomTom (consent off) until the app has a way to ask. True when it's running.
     */
    suspend fun start(ctx: Context, apiKey: String): Boolean = withContext(Dispatchers.Default) {
        lock.withLock {
            if (TomTomSdk.isInitialized) return@withLock true
            if (apiKey.isBlank()) { lastError = "no key"; return@withLock false }
            if (problem(ctx) != null) { lastError = "device can't run it"; return@withLock false }
            try {
                val app = ctx.applicationContext
                val config = buildSdkConfiguration(
                    context = app,
                    telemetryUserConsent = suspend { UserConsent.TelemetryOff },
                    apiKey = apiKey.trim(),
                )
                TomTomSdk.initialize(context = app, sdkConfiguration = config)
                lastError = ""
                true
            } catch (e: Throwable) {
                lastError = e.javaClass.simpleName
                android.util.Log.w("TomTomSdk", "start failed", e)
                false
            }
        }
    }

    /** Problems the SDK reports once it's running (a key it refuses, a map it can't read), as short names: nothing personal in them. */
    fun failures(): Flow<String> = TomTomSdk.failures.map { it.javaClass.simpleName }.distinctUntilChanged()

    /** TomTom's own map, with the car's position. Call [start] first and show this only once it returned true. */
    @Composable
    fun Map(modifier: Modifier = Modifier.fillMaxSize(), latitude: Double, longitude: Double, zoom: Double = 14.0, onReady: () -> Unit = {}) {
        val infrastructure = remember {
            MapDisplayInfrastructure(TomTomSdk.sdkContext) {
                locationInfrastructure = MapLocationInfrastructure { locationProvider = TomTomSdk.locationProvider }
            }
        }
        val state = rememberMapViewState(
            initialCameraOptions = InitialCameraOptions.LocationBased(position = GeoPoint(latitude, longitude), zoom = zoom),
        )
        TomTomMap(infrastructure = infrastructure, state = state, modifier = modifier, onMapReady = onReady)
    }
}
