package com.headunit.launcher

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Update check for the shareable app: looks at the "app" release on GitHub (published by the build's "publish" option) and,
 * when it holds a newer build, downloads the APK and hands it to Android's installer. The personal build has no update repo,
 * so it never checks (its APK is never published).
 */
object Updater {
    class Update(val version: String, val build: Int, val url: String, val sha256: String, val releaseNotes: String = "")
    private const val MAX_RELEASE_JSON_BYTES = 1024 * 1024
    private const val MAX_CHECKSUM_BYTES = 1024
    private const val DOWNLOAD_POLL_INTERVAL_MS = 700L
    // DownloadManager can resume after connectivity drops, but should never leave this call waiting forever.
    private const val MAX_DOWNLOAD_WAIT_MS = 30L * 60L * 1000L
    private const val MAX_APK_BYTES = 500L * 1024L * 1024L

    // (the Google Play edition never updates itself: Play does that)
    val enabled: Boolean get() = BuildConfig.SELF_UPDATE && BuildConfig.UPDATE_REPO.isNotBlank()

    /** The build number of this app (each GitHub build counts up; versionCode is 100 + build). */
    val thisBuild: Int get() = BuildConfig.VERSION_CODE - 100

    /** Asks GitHub for the published app. Returns it when it's newer than this one, null when it isn't (or can't be checked). */
    fun check(): Update? {
        if (!enabled) return null
        val c = URL("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/tags/app").also { com.headunit.launcher.Net.check() }.openConnection() as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 20000
        c.setRequestProperty("User-Agent", "HorizonNav/${BuildConfig.VERSION_NAME}")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (c.responseCode !in 200..299) return null
            // GitHub release metadata should be small; cap it to avoid unbounded memory use on malformed responses.
            val bytes = c.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    total += n
                    if (total > MAX_RELEASE_JSON_BYTES) throw java.io.IOException("Release metadata is too large")
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            }
            val j = JSONObject(String(bytes, Charsets.UTF_8))
            val releaseNotes = j.optString("body").trim().take(1200)
            val assets = j.optJSONArray("assets") ?: return null
            var url = ""
            var checksumUrl = ""
            var metadataUrl = ""
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                when (a.optString("name")) {
                    BuildConfig.UPDATE_APK -> url = a.optString("browser_download_url")
                    BuildConfig.UPDATE_APK + ".sha256" -> checksumUrl = a.optString("browser_download_url")
                    "version.json" -> metadataUrl = a.optString("browser_download_url")
                }
            }
            if (url.isBlank() || checksumUrl.isBlank()) return null
            if (!UpdaterPolicy.isHttpsUrl(url) || !UpdaterPolicy.isHttpsUrl(checksumUrl)) return null

            // Prefer machine-readable metadata, but don't hide an update solely because version.json
            // is missing or malformed on the fixed release. The publish workflow also writes the
            // build into the release title (for example, "Horizon Nav (1.0.123)").
            var version = ""
            var build = -1
            if (metadataUrl.isNotBlank() && UpdaterPolicy.isHttpsUrl(metadataUrl)) {
                try {
                    val metadata = JSONObject(readSmallText(metadataUrl))
                    val candidateVersion = metadata.optString("version")
                    val candidateBuild = metadata.optInt("build", -1)
                    val candidateVersionCode = metadata.optInt("versionCode", -1)
                    if (UpdaterPolicy.isValidReleaseMetadata(candidateVersion, candidateBuild, candidateVersionCode)) {
                        version = candidateVersion
                        build = candidateBuild
                    }
                } catch (_: Exception) {
                    // Fall back to the version embedded in the release title below.
                }
            }
            if (build < 0) {
                val releaseText = j.optString("name") + "\n" + j.optString("body")
                val match = Regex("1\\.0\\.(\\d+)").find(releaseText)
                build = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
                if (build >= 0) version = "1.0.$build"
            }
            if (build < 0 || version != "1.0.$build" || build <= thisBuild) return null
            // Only offer updates that include the checksum generated by the release workflow.
            val checksum = UpdaterPolicy.parseSha256(readSmallText(checksumUrl)) ?: return null
            return Update(version, build, url, checksum, releaseNotes)
        } finally { c.disconnect() }
    }

    /** Fetches notes for published versions after the previously seen build, up to this installed build.
     * Always fetch the installed tag directly first so the card still has useful notes if the releases-list
     * endpoint is rate-limited, unavailable, or its first page does not include the target release.
     */
    /** A change's line tidied for comparing: lower case, letters and figures only. */
    private fun noteKey(line: String): String = line.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    /**
     * [notes] without the changes this unit has already been shown ([shown], from [WHATS_NEW_SHOWN]), and without any heading
     * left with nothing under it. A build's notes are everything since the last published version, so someone who installed a
     * build in between (or had one from the same day) saw the same changes again on the next card.
     */
    fun unseenNotes(notes: String, shown: String): String {
        val seen = shown.split('\n').filter { it.isNotBlank() }.toHashSet()
        val bullet = Regex("^\\s*[-*]\\s+(.*)")
        val kept = ArrayList<String>()
        var keep = true
        for (line in notes.lines()) {
            val m = bullet.find(line)
            when {
                m != null -> { keep = noteKey(m.groupValues[1]) !in seen; if (keep) kept += line }
                line.isNotEmpty() && line[0].isWhitespace() -> if (keep) kept += line
                else -> { keep = true; kept += line }
            }
        }
        // headings (### New, ### 1.0.806...) with no change left under them go
        val out = ArrayList<String>()
        for ((i, line) in kept.withIndex()) {
            if (line.startsWith("#")) {
                val next = kept.drop(i + 1).firstOrNull { it.isNotBlank() }
                if (next == null || next.startsWith("#")) continue
            }
            out += line
        }
        return if (out.none { bullet.containsMatchIn(it) }) "" else out.joinToString("\n").trim()
    }

    /** [shown] with the changes in [notes] added (the newest 800 kept). */
    fun markNotesShown(notes: String, shown: String): String {
        val bullet = Regex("^\\s*[-*]\\s+(.*)")
        val keys = shown.split('\n').filter { it.isNotBlank() }.toMutableList()
        for (line in notes.lines()) bullet.find(line)?.let { val k = noteKey(it.groupValues[1]); if (k.isNotEmpty() && k !in keys) keys += k }
        return keys.takeLast(800).joinToString("\n")
    }

    fun installedReleaseNotes(version: String = BuildConfig.VERSION_NAME, previouslySeenVersion: String = "", ctx: android.content.Context? = null): String {
        if (!enabled || !version.matches(Regex("1\\.0\\.\\d+"))) return ""
        val installedBuild = version.substringAfterLast('.').toIntOrNull() ?: return ""
        val previousBuild = previouslySeenVersion.takeIf { it.matches(Regex("1\\.0\\.\\d+")) }
            ?.substringAfterLast('.')?.toIntOrNull() ?: (installedBuild - 1)
        if (previousBuild >= installedBuild) return ""

        // This version's notes are built into the app (the build puts them in as whatsnew.md), so they show straight away, with no
        // connection, and without GitHub's API: that only allows 60 requests an hour per connection, and once update checks had
        // used them up the card came up with no notes at all. The API is only asked for the notes of versions in between.
        val bundled = try { ctx?.assets?.open("whatsnew.md")?.bufferedReader()?.use { it.readText() } } catch (_: Exception) { null }
            ?.takeIf { it.isNotBlank() }?.let { cleanReleaseNotes(it) }
        if (bundled != null && previousBuild == installedBuild - 1) return bundled

        // Direct tag endpoint is more reliable for the installed release than depending on list pagination.
        val installedFallback = bundled ?: fetchReleaseBody("v$version")?.let { cleanReleaseNotes(it) }
            ?.takeIf { it.isNotBlank() }

        // A normal one-version update only needs the installed release; avoid the list API entirely.
        if (previousBuild == installedBuild - 1) return installedFallback.orEmpty()

        // For multi-version upgrades, collect all available version-tag notes. If the list request fails,
        // fall back to the installed tag instead of showing the generic empty-notes message.
        val releases = try {
            val c = URL("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases?per_page=100").also { com.headunit.launcher.Net.check() }.openConnection() as HttpURLConnection
            c.connectTimeout = 7000; c.readTimeout = 12000
            c.setRequestProperty("User-Agent", "HorizonNav/$version")
            c.setRequestProperty("Accept", "application/vnd.github+json")
            try {
                if (c.responseCode !in 200..299) null else {
                    val bytes = c.inputStream.use { input ->
                        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(4096)
                        while (true) { val n = input.read(buf); if (n < 0) break; if (out.size() + n > 1024 * 1024) break; out.write(buf, 0, n) }
                        out.toByteArray()
                    }
                    org.json.JSONArray(String(bytes, Charsets.UTF_8))
                }
            } finally { c.disconnect() }
        } catch (_: Exception) { null }

        if (releases == null) return installedFallback.orEmpty()
        val notes = mutableListOf<Pair<Int, String>>()
        for (i in 0 until releases.length()) {
            val release = releases.optJSONObject(i) ?: continue
            val tag = release.optString("tag_name")
            val match = Regex("v?1\\.0\\.(\\d+)").matchEntire(tag) ?: continue
            val build = match.groupValues[1].toIntOrNull() ?: continue
            if (build <= previousBuild || build > installedBuild) continue
            val body = cleanReleaseNotes(release.optString("body"))
            if (body.isNotBlank()) notes += build to "### 1.0.$build\n$body"
        }
        if (notes.none { it.first == installedBuild } && !installedFallback.isNullOrBlank()) {
            notes += installedBuild to "### $version\n$installedFallback"
        }
        // (only each version's text: joining the pairs themselves put "(567, ### 1.0.567" on the card after skipping a version)
        return notes.sortedBy { it.first }.joinToString("\n\n") { it.second }.take(4000).ifBlank { installedFallback.orEmpty() }
    }

    /** Fetches a single immutable GitHub release tag; returns null for network/API failures. */
    private fun fetchReleaseBody(tag: String): String? {
        val c = URL("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/tags/$tag").also { com.headunit.launcher.Net.check() }.openConnection() as HttpURLConnection
        c.connectTimeout = 7000; c.readTimeout = 12000
        c.setRequestProperty("User-Agent", "HorizonNav/${BuildConfig.VERSION_NAME}")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (c.responseCode !in 200..299) return null
            val bytes = c.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(4096)
                while (true) { val n = input.read(buf); if (n < 0) break; if (out.size() + n > 1024 * 1024) return@use out.toByteArray(); out.write(buf, 0, n) }
                out.toByteArray()
            }
            return org.json.JSONObject(String(bytes, Charsets.UTF_8)).optString("body").take(8000)
        } catch (_: Exception) { return null }
        finally { c.disconnect() }
    }

    /** Removes release boilerplate and unfinished changelog templates before showing notes in the UI. */
    private fun cleanReleaseNotes(raw: String): String {
        val withoutComments = raw.replace(Regex("<!--[\\s\\S]*?-->"), "")
        val cleaned = withoutComments.lineSequence()
            .filterNot { line ->
                val value = line.trim()
                value.startsWith("Horizon Nav 1.0.") ||
                    value.startsWith("## Horizon Nav 1.0.") ||
                    value.startsWith("### Downloads", ignoreCase = true) ||
                    value.startsWith("**HorizonNav-public.apk", ignoreCase = true) ||
                    value.startsWith("HorizonNav-public.apk.sha256", ignoreCase = true) ||
                    value.startsWith("version.json", ignoreCase = true) ||
                    value.startsWith("Built on ", ignoreCase = true) ||
                    value.equals("Downloads", ignoreCase = true) ||
                    value.contains("Android app installer", ignoreCase = true) ||
                    value.contains("SHA-256 checksum", ignoreCase = true) ||
                    value.contains("version information used by the updater", ignoreCase = true) ||
                    value.contains("Describe a new app feature", ignoreCase = true) ||
                    value.contains("Describe an improvement", ignoreCase = true) ||
                    value.contains("Describe a bug fix", ignoreCase = true) ||
                    value.contains("Add entries here before the next publish", ignoreCase = true) ||
                    // (what the build writes when a release has no new notes: not a change to show on the What's new card)
                    value.equals("This release contains the latest Horizon Nav build.", ignoreCase = true) ||
                    value.equals("No release notes were found in CHANGELOG.md.", ignoreCase = true) ||
                    value.equals("Small fixes and improvements.", ignoreCase = true) ||
                    value == "DON CL" || value == "JON CLOS"
            }
            .joinToString("\n")
            // (### New / Improved / Fixed headings are kept: the What's new card sorts the changes by them)
            .replace(Regex("(?m)^[-•⁃]\\s*$"), "")
            .trim()
        return cleaned.takeIf { it.isNotBlank() }
            ?: "No feature notes were published for this version. Check the project's changelog for the changes included in this build."
    }

    private fun readSmallText(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.setRequestProperty("User-Agent", "HorizonNav/${BuildConfig.VERSION_NAME}")
        try {
            if (connection.responseCode !in 200..299) throw java.io.IOException("Checksum download failed")
            val bytes = connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(256)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (out.size() + n > MAX_CHECKSUM_BYTES) throw java.io.IOException("Checksum file is too large")
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            }
            return String(bytes, Charsets.UTF_8)
        } finally { connection.disconnect() }
    }

    /** True when Android will let this app open the installer (on Android 8 and later it's a per-app setting). */
    fun canInstall(ctx: Context): Boolean = Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    /** Opens the setting where you allow Horizon Nav to install updates. */
    fun openInstallSetting(ctx: Context) {
        try {
            ctx.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            ctx.startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Opens the download in the browser instead (for head units without Android's download service). */
    fun openInBrowser(ctx: Context, u: Update) {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /**
     * Downloads the new APK with Android's download service (it carries on in the background and copes with signal drops),
     * waiting here until it's done, then opens the installer. [progress] gets short status lines. Throws when it can't.
     */
    fun downloadAndInstall(ctx: Context, u: Update, toDownloads: Boolean = false, attempt: Int = 0, progress: (String) -> Unit) {
        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: throw IllegalStateException(L.t("No download service"))
        val dir = ctx.getExternalFilesDir(null) ?: throw IllegalStateException(L.t("No storage"))
        require(UpdaterPolicy.isHttpsUrl(u.url)) { L.t("Update URL must use HTTPS") }
        require(UpdaterPolicy.parseSha256(u.sha256) != null) { L.t("Update checksum is invalid") }
        val name = "HorizonNav-${u.version}.apk"
        // a file left from an earlier try (of this version or another) goes first: with one already there, Android saves the new
        // download as "HorizonNav-1.0.355-1.apk", and the tidy-up below then deleted that new file as "not the one we wanted",
        // so every later try failed with "open failed: ENOENT (No such file or directory)"
        try { dir.listFiles()?.filter { it.name.startsWith("HorizonNav-") && it.name.endsWith(".apk") }?.forEach { it.delete() } } catch (e: Exception) { }
        val req = DownloadManager.Request(Uri.parse(u.url))
            .setTitle(L.t("Horizon Nav {0}", u.version))
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setDestinationInExternalFilesDir(ctx, null, name)
        val id = dm.enqueue(req)
        val startedAt = android.os.SystemClock.elapsedRealtime()
        progress(L.t("Downloading…"))
        try {
          while (true) {
            if (Thread.currentThread().isInterrupted) throw InterruptedException("Update download interrupted")
            if (android.os.SystemClock.elapsedRealtime() - startedAt > MAX_DOWNLOAD_WAIT_MS) {
                dm.remove(id)
                throw IllegalStateException(L.t("Download timed out; please try again"))
            }
            Thread.sleep(DOWNLOAD_POLL_INTERVAL_MS)
            dm.query(DownloadManager.Query().setFilterById(id)).use { cur ->
                if (cur == null || !cur.moveToFirst()) throw IllegalStateException(L.t("Download was cancelled"))
                val status = cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val done = cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        val uri = dm.getUriForDownloadedFile(id) ?: throw IllegalStateException(L.t("Download missing"))
                        // the name Android actually saved it under (it can differ from the one asked for)
                        val savedAs = try { cur.getString(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))?.let { Uri.parse(it).lastPathSegment } } catch (e: Exception) { null }
                        progress(L.t("Verifying download…"))
                        val digest = java.security.MessageDigest.getInstance("SHA-256")
                        var bytesRead = 0L
                        ctx.contentResolver.openInputStream(uri)?.use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                bytesRead += n
                                if (bytesRead > MAX_APK_BYTES) throw IllegalStateException(L.t("Downloaded APK is unexpectedly large"))
                                digest.update(buffer, 0, n)
                            }
                        } ?: throw IllegalStateException(L.t("Could not read downloaded APK"))
                        val actualSha256 = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
                        if (!actualSha256.equals(u.sha256, ignoreCase = true)) {
                            // The release's files are replaced one by one when a version is published, so for a few seconds the
                            // checksum and the APK can be from different versions: asking now for the update again gets the pair that
                            // belong together. The file is kept if it matches that fresh checksum; otherwise the download is tried
                            // once more a little later, and only then does it fail
                            val fresh = try { check() } catch (e: Exception) { null }
                            if (fresh != null && fresh.sha256.equals(actualSha256, ignoreCase = true)) {
                                // (matches the checksum the release now carries: carry on with this file)
                            } else {
                                dm.remove(id)
                                if (attempt < 1) {
                                    progress(L.t("Verifying download…"))
                                    try { Thread.sleep(20_000L) } catch (e: InterruptedException) { Thread.currentThread().interrupt() }
                                    downloadAndInstall(ctx, fresh ?: u, toDownloads, attempt + 1, progress)
                                    return
                                }
                                throw IllegalStateException(L.t("APK checksum verification failed; download removed"))
                            }
                        }
                        // Keep the previous APK until this download has passed verification.
                        // (never the file just downloaded, whatever name it ended up with)
                        dir.listFiles()?.filter { it.name.startsWith("HorizonNav-") && it.name.endsWith(".apk") && it.name != name && it.name != savedAs }?.forEach { it.delete() }
                        // installed with AAEnabler: the checked file goes to Downloads for AAEnabler to install, so the app stays in
                        // Android Auto (installing it here would take it out)
                        if (toDownloads && android.os.Build.VERSION.SDK_INT >= 29) {
                            progress(L.t("Saving to Downloads…"))
                            saveToDownloads(ctx, uri, name)
                            return
                        }
                        progress(L.t("Opening the installer…"))
                        // Android Auto only lists an app outside Google Play when its install record says Play installed it (and the
                        // system installer did the installing). Opening the installer the ordinary way recorded the system installer
                        // instead, so updating from here took Horizon Nav out of Android Auto. Asking the installer to record Play as
                        // the installer keeps it there (found by marcocebrian, GitHub #96). The plain way stays as a fallback.
                        val install = Intent(INSTALL_ACTION).setDataAndType(uri, "application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            .putExtra(Intent.EXTRA_INSTALLER_PACKAGE_NAME, "com.android.vending")
                        install.clipData = android.content.ClipData.newRawUri("Horizon Nav update", uri)
                        try {
                            ctx.startActivity(install)
                            // (so the next update knows "installed by Play" came from here, not from AAEnabler)
                            try { ctx.getSharedPreferences("updater", Context.MODE_PRIVATE).edit().putBoolean("selfAsPlay", true).apply() } catch (e: Exception) { }
                        } catch (e: android.content.ActivityNotFoundException) {
                            val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            // Explicit ClipData helps the package installer receive the content-URI read grant
                            // consistently across Android versions and installer implementations.
                            i.clipData = android.content.ClipData.newRawUri("Horizon Nav update", uri)
                            ctx.startActivity(i)
                        }
                        return
                    }
                    DownloadManager.STATUS_FAILED -> { dm.remove(id); throw IllegalStateException(L.t("Download failed")) }
                    else -> if (total > 0) {
                        val percent = (done * 100 / total).coerceIn(0, 100)
                        val doneMb = done / (1024.0 * 1024.0)
                        val totalMb = total / (1024.0 * 1024.0)
                        progress(L.t("Downloading… {0}% ({1} / {2} MB)", percent, "%.1f".format(java.util.Locale.UK, doneMb), "%.1f".format(java.util.Locale.UK, totalMb)))
                    } else if (done > 0) {
                        progress(L.t("Downloading… {0} MB", "%.1f".format(java.util.Locale.UK, done / (1024.0 * 1024.0))))
                    }
                }
            }
          }
        } catch (e: InterruptedException) {
            dm.remove(id)
            Thread.currentThread().interrupt()
            throw IllegalStateException(L.t("Update download cancelled"), e)
        } catch (e: Exception) {
            // Avoid leaving partial/failed downloads behind when querying or verification fails.
            dm.remove(id)
            throw e
        }
    }

    /**
     * Horizon Nav isn't on Google Play, so "installed by Google Play" means a tool like AAEnabler installed it, to get it into
     * Android Auto. Android Auto drops an app that then updates itself.
     */
    // (Intent.ACTION_INSTALL_PACKAGE: marked old, but the only way to tell the installer which installer to record)
    @Suppress("DEPRECATION")
    private val INSTALL_ACTION: String = Intent.ACTION_INSTALL_PACKAGE

    fun installedViaAaTool(ctx: Context): Boolean = try {
        val inst = if (android.os.Build.VERSION.SDK_INT >= 30) ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
            else @Suppress("DEPRECATION") ctx.packageManager.getInstallerPackageName(ctx.packageName)
        // (the app's own updater now records Play as the installer too, which keeps it in Android Auto by itself: then there's no
        // need to go round by AAEnabler)
        inst == "com.android.vending" && !ctx.getSharedPreferences("updater", Context.MODE_PRIVATE).getBoolean("selfAsPlay", false)
    } catch (e: Exception) { false }

    /** The install record Android Auto checks, for the problem report: "installer=… · initiating=…". */
    fun installRecord(ctx: Context): String = try {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val s = ctx.packageManager.getInstallSourceInfo(ctx.packageName)
            "installer=${s.installingPackageName ?: "none"} · initiating=${s.initiatingPackageName ?: "none"}"
        } else {
            @Suppress("DEPRECATION") val inst = ctx.packageManager.getInstallerPackageName(ctx.packageName)
            "installer=${inst ?: "none"}"
        }
    } catch (e: Exception) { "unknown" }

    /** Copies the checked update into the phone's Downloads folder (Android 10 and newer: no permission needed). */
    @androidx.annotation.RequiresApi(29)
    private fun saveToDownloads(ctx: Context, src: Uri, name: String) {
        val res = ctx.contentResolver
        val cv = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
            put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val out = res.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv) ?: throw IllegalStateException(L.t("Couldn't save to Downloads"))
        try {
            val o = res.openOutputStream(out) ?: throw IllegalStateException(L.t("Couldn't save to Downloads"))
            o.use { os -> (res.openInputStream(src) ?: throw IllegalStateException(L.t("Could not read downloaded APK"))).use { it.copyTo(os) } }
            res.update(out, android.content.ContentValues().apply { put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            try { res.delete(out, null, null) } catch (x: Exception) { }
            throw e
        }
    }

    /** The file the last update was saved as (cleared once a newer app is running). */
    fun cleanUp(ctx: Context) {
        val dir = ctx.getExternalFilesDir(null) ?: return
        dir.listFiles()?.filter { it.name.startsWith("HorizonNav-") && it.name.endsWith(".apk") }?.forEach { f ->
            val b = Regex("1\\.0\\.(\\d+)").find(f.name)?.groupValues?.get(1)?.toIntOrNull() ?: return@forEach
            if (b <= thisBuild) f.delete()
        }
    }
}
