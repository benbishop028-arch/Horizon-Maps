package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OfflineRouter
import com.headunit.launcher.PackRegions
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.headunit.launcher.Prefs
import java.io.File
import com.headunit.launcher.PreferenceKeys

private fun fmtSize(b: Long): String = if (b >= 1_000_000_000L) "%.1f GB".format(b / 1e9) else "%.0f MB".format(b / 1e6)

/** The downloaded areas: what's on the unit, which is in use, add another, update and delete. */
@Composable
internal fun OfflineMapsContent(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val rev = engine.packRev // re-read the files when a download, switch or delete finishes
    @Suppress("UNUSED_VARIABLE") val pick = prefs.s(PreferenceKeys.PACK_REGION, "")   // redraw when the area to add changes
    val region = engine.chosenPack()
    val have = engine.installedPacks()
    val activeId = engine.installedPackId()
    var confirmDelete by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf(false) }
    // has the area to add been built yet? (checked when it changes)
    var avail by remember(region.id) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(region.id, have.size) { if (region.id !in have) avail = withContext(Dispatchers.IO) { PackRegions.available(region) } }
    // sizes and free space are worked out in the background (a pack's font folder holds thousands of small files)
    val sizes by androidx.compose.runtime.produceState(emptyMap<String, Long>(), have, rev) {
        value = withContext(Dispatchers.IO) { have.associateWith { OfflineRouter.sizeOf(OfflineRouter.packDir(ctx, it)) } }
    }
    // areas downloaded before the speed limit and camera files existed: has the file been published for them since?
    val extrasReady by androidx.compose.runtime.produceState(emptySet<String>(), have, rev) {
        value = withContext(Dispatchers.IO) {
            have.filter { !File(OfflineRouter.packDir(ctx, it), "limits.bin").exists() && PackRegions.hasExtras(PackRegions.byId(it)) == true }.toSet()
        }
    }
    // which downloaded areas have newer data published (checked online in the background; no answer yet or no signal: Update stays)
    val stale by androidx.compose.runtime.produceState<Map<String, Boolean>>(emptyMap(), have, rev, engine.packBusy) {
        value = withContext(Dispatchers.IO) {
            have.mapNotNull { id -> PackRegions.newerOnline(PackRegions.byId(id), OfflineRouter.packDir(ctx, id))?.let { id to it } }.toMap()
        }
    }
    val free by androidx.compose.runtime.produceState(-1L, rev) {
        value = withContext(Dispatchers.IO) { try { android.os.StatFs(OfflineRouter.packsRoot(ctx).path).availableBytes } catch (e: Exception) { -1L } }
    }

    SGroup(L.t("Downloaded areas"), footer = L.t("Keep as many areas as you like: the one you're in is used automatically (routes work offline within one area). Each is a snapshot of the roads on the day it was built, so update now and then.") + if (free >= 0) " " + L.t("Free space: {0}", fmtSize(free)) else "") {
        if (have.isEmpty()) SNote(L.t("Nothing downloaded yet. Pick an area below and download it on Wi-Fi."))
        for (id in have) {
            val r = PackRegions.byId(id)
            val d = OfflineRouter.packDir(ctx, id)
            val tiles = File(d, "tiles.tar")
            val built = if (tiles.exists()) java.text.SimpleDateFormat("d MMM yyyy", L.locale).format(java.util.Date(tiles.lastModified())) else ""
            val inUse = id == activeId
            val hasLimits = File(d, "limits.bin").exists()
            SItem(r.name + if (inUse) L.t(" · in use") else "", (sizes[id]?.let { fmtSize(it) } ?: "…") + (if (built.isNotEmpty()) L.t(" · built {0}", built) else "") +
                (if (hasLimits) L.t(" · speed limits and cameras offline") else "")) {
                if (confirmDelete == id) {
                    SButton(L.t("Yes, delete"), danger = true) { confirmDelete = null; engine.deletePack(id) }
                    SButton(L.t("Keep")) { confirmDelete = null }
                } else {
                    if (!inUse && have.size > 1) SButton(L.t("Use")) { engine.useArea(id) }
                    if (stale[id] == false && engine.packDownloading != id) SNote(L.t("Up to date"))
                    else SButton(if (engine.packDownloading == id) L.t("Updating…") else L.t("Update")) { engine.downloadRegion(r) }
                    SButton(L.t("Delete"), danger = true) { confirmDelete = id }
                }
            }
        }
        for (id in extrasReady) if (engine.packDownloading != id)
            SNote(L.t("Offline speed limits and cameras are now ready for {0}: tap its Update (only the new files download, usually under 100 MB).", PackRegions.byId(id).name))
        val age = engine.packAgeDays()
        if (age != null && age >= 120 && !engine.packBusy) SNote(L.t("The area in use is about {0} months old. Update it on Wi-Fi to pick up new roads and junction changes.", age / 30))
        // (ricres77 #428: newer data and town names update by themselves, on Wi-Fi unless mobile data is allowed too)
        SChoice(L.t("Update automatically"), listOf("wifi" to L.t("On Wi-Fi only"), "always" to L.t("Always (uses mobile data)"), "off" to L.t("Off")),
            prefs.s(PreferenceKeys.DATA_AUTO, "wifi"), L.t("Newer map data, speed limits, cameras and town names download by themselves when you're not driving. Off asks first")) {
            prefs.put(PreferenceKeys.DATA_AUTO, it)
        }
    }
    SGroup(L.t("Add an area")) {
        SItem(L.t("Area"), region.name + " · " + region.group) { SButton(L.t("Change")) { picking = true } }
        if (region.id !in have && avail == false) SNote(L.t("The {0} pack hasn't been built yet, so it can't be downloaded at the moment.", region.name))
        SItem(if (region.id in have) L.t("{0} is already downloaded", region.name) else L.t("Download {0}", region.name), L.t("Best done on Wi-Fi: a country is usually 1 to 4 GB")) {
            SButton(if (engine.packBusy) L.t("Downloading…") else if (region.id in have) L.t("Update") else L.t("Download"), primary = true) { engine.downloadRegion(region) }
        }
        if (engine.packBusy) LinearProgressIndicator(color = c.accent, trackColor = c.tile, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
        if (engine.packStatus.isNotBlank()) SNote((engine.packDownloading?.let { PackRegions.byId(it).name + ": " } ?: "") + engine.packStatus + if (engine.packBusy) L.t(" · you can leave this page") else "")
    }
    // no key: the roads for each trip come by themselves where the app has them (Great Britain for now)
    if (engine.roadsHere()) SGroup(L.t("Roads for your trips"), footer = L.t("With nothing downloaded, the app gets just the roads each trip needs and keeps them for next time.")) {
        SToggle(prefs, L.t("Always download on mobile data"), PreferenceKeys.ROADS_MOBILE, false, L.t("Off asks first when a trip needs more than 10 MB"))
        var gone by remember { mutableStateOf(0) }
        val used by androidx.compose.runtime.produceState(0L, gone) { value = withContext(Dispatchers.IO) { com.headunit.launcher.RoadPieces.size(ctx) } }
        val sc = androidx.compose.runtime.rememberCoroutineScope()
        if (used > 1_000_000L) SItem(L.t("Kept on this device"), fmtSize(used)) {
            SButton(L.t("Delete"), danger = true) { sc.launch(Dispatchers.IO) { com.headunit.launcher.RoadPieces.clear(ctx); gone++ } }
        }
    }
    SGroup(L.t("Without signal")) {
        SToggle(prefs, L.t("Offline mode"), PreferenceKeys.OFFLINE_MODE, false,
            L.t("Nothing goes online: no traffic, weather or online search, and the app stops looking for a signal. Routes, search, limits and cameras come from your downloaded pack. Downloads you start still work"))
        val offlineOn = prefs.b(PreferenceKeys.OFFLINE_MODE, false)
        androidx.compose.runtime.LaunchedEffect(offlineOn) { engine.setOfflineMode(offlineOn) }
        SChoice(L.t("Which map to draw"), listOf("auto" to L.t("Auto"), "always" to L.t("Downloaded"), "never" to L.t("Online")), prefs.s(PreferenceKeys.OFF_MAP, "auto"),
            L.t("Auto: the online map while there's signal. With no signal, the map keeps what you've seen recently and the downloaded pack's map takes over; the online map comes back with signal")
) { prefs.put(PreferenceKeys.OFF_MAP, it); engine.restyle() }
    }
    if (picking) PackPickerDialog(region, { prefs.put(PreferenceKeys.PACK_REGION, it.id) }, engine.fix?.pos ?: engine.map.center()) { picking = false }
}
