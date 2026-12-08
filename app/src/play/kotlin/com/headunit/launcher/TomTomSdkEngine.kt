package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** The Google Play edition doesn't include TomTom's Maps and Navigation SDK yet (see src/public for the real one): nothing to do here. */
object TomTomSdkEngine {
    const val COMPILED_IN = false
    @Volatile var lastError: String = ""
        internal set
    fun problem(ctx: Context): TomTomSdkPolicy.Problem? = null
    suspend fun start(ctx: Context, apiKey: String): Boolean = false
    @Composable
    fun Map(modifier: Modifier = Modifier, latitude: Double, longitude: Double, zoom: Double = 14.0, onReady: () -> Unit = {}) {}
    fun failures(): Flow<String> = emptyFlow()
}
