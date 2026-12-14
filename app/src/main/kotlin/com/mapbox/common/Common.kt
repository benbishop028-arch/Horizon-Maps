@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.common

/** Something that can be stopped (a subscription, a query). */
fun interface Cancelable { fun cancel() }

/** The access token (kept, unused: the GitHub version has no Mapbox map). */
object MapboxOptions { @JvmStatic var accessToken: String = "" }

class OfflineSwitch private constructor() {
    fun setMapboxStackConnected(connected: Boolean) {}
    companion object { private val I = OfflineSwitch(); @JvmStatic fun getInstance(): OfflineSwitch = I }
}

enum class SettingsServiceStorageType { PERSISTENT, NON_PERSISTENT }
object MapboxCommonSettings { const val LANGUAGE = "com.mapbox.common.language" }
class SettingsService internal constructor() { fun set(key: String, value: com.mapbox.bindgen.Value): com.mapbox.bindgen.Expected<String, com.mapbox.bindgen.None> = com.mapbox.bindgen.Expected(null, com.mapbox.bindgen.None.getInstance()) }
object SettingsServiceFactory { private val S = SettingsService(); @JvmStatic fun getInstance(type: SettingsServiceStorageType): SettingsService = S }
