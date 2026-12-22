package com.headunit.launcher

/**
 * The changes in each version, for the What's new card. The build puts them inside the app (assets/whatsnew.md, from CHANGELOG.md: this
 * build's changes, then those of the last published versions), so the card needs no connection and nothing goes missing after a
 * jump of several versions. It used to ask GitHub for the versions in between, which often failed or left some out.
 */
internal object ReleaseNotes {
    /** One version: its number (1202 for 1.0.1202), its date as written ("" for a build that hasn't been published) and its changes. */
    class Version(val build: Int, val date: String, val body: String)

    private val bullet = Regex("^\\s*[-*]\\s+(.*)")
    private val heading = Regex("^##\\s+1\\.0\\.(\\d+)(?:\\s+[—–-]\\s+(.*))?\\s*$")

    fun buildOf(version: String): Int = Regex("1\\.0\\.(\\d+)").matchEntire(version)?.groupValues?.get(1)?.toIntOrNull() ?: -1

    /** The versions in [text], newest first. [stopAt]: leaves out that build and anything older. */
    fun parse(text: String, stopAt: Int = -1): List<Version> = parse(text.lineSequence(), stopAt)

    fun parse(lines: Sequence<String>, stopAt: Int = -1): List<Version> {
        val out = ArrayList<Version>()
        var build = -1; var date = ""; val body = StringBuilder()
        fun done() { if (build >= 0 && bulletsIn(body.toString())) out += Version(build, date, body.toString().trim()); body.setLength(0) }
        for (line in lines) {
            if (line.startsWith("## ")) {
                done()
                val m = heading.find(line)
                build = m?.groupValues?.get(1)?.toIntOrNull() ?: -1
                date = m?.groupValues?.get(2).orEmpty().trim()
                // (they're newest first, so the rest is older still)
                if (build in 0..stopAt) { build = -1; break }
            } else if (build >= 0) body.append(line).append('\n')
        }
        done()
        return out
    }

    private fun bulletsIn(s: String) = s.lineSequence().any { bullet.containsMatchIn(it) }

    /**
     * Leaves out what's only about the other edition of the app ("Lighter app (GitHub version): …" on Google Play, "Google Play
     * version: …" on GitHub), and calls the app by its name there.
     */
    fun forEdition(body: String, play: Boolean): String {
        val other = if (play) "github version" else "google play"
        val kept = filter(body) { text -> other !in text.substringBefore(": ").lowercase() }
        return if (play) kept.replace("Horizon Nav", "Horizon Maps") else kept
    }

    /** The changes from after [previous] up to and including [installed], newest version first. */
    fun since(all: List<Version>, previous: Int, installed: Int): String =
        all.filter { it.build in (previous + 1)..installed }.sortedByDescending { it.build }.joinToString("\n\n") { it.body }

    /** [notes] with only the changes [keep] says yes to, and without any heading left with nothing under it. */
    private fun filter(notes: String, keep: (String) -> Boolean): String {
        val kept = ArrayList<String>()
        var on = true
        for (line in notes.lines()) {
            val m = bullet.find(line)
            if (m != null) on = keep(m.groupValues[1])
            else if (line.isBlank() || !line[0].isWhitespace()) on = true
            if (on) kept += line
        }
        val out = ArrayList<String>()
        for ((i, line) in kept.withIndex()) {
            if (line.startsWith("#")) {
                var j = i + 1
                while (j < kept.size && kept[j].isBlank()) j++
                if (j >= kept.size || kept[j].startsWith("#")) continue
            }
            out += line
        }
        return if (out.none { bullet.containsMatchIn(it) }) "" else out.joinToString("\n").trim()
    }

    /** A change's line tidied for comparing: lower case, letters and figures only. */
    private fun key(line: String): String = line.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    /**
     * Everything already shown on this unit. A change counts as shown when its words are the same, or when it's a reworded version of
     * one that was: the same headline and most of the same words. (Matched word for word only, a line that was tidied up in the
     * changelog came up again as if it were new. The headline alone isn't enough: "Electric cars" heads several different changes.)
     */
    private class Shown(raw: String) {
        private val keys = raw.split('\n').filter { it.isNotBlank() }
        private val exact = keys.toHashSet()
        private val words = arrayOfNulls<Set<String>>(keys.size)
        fun has(text: String): Boolean {
            val k = key(text)
            if (k in exact) return true
            val head = key(text.substringBefore(": ", ""))
            if (head.isEmpty()) return false
            val mine = k.removePrefix(head).trim().split(' ').toSet()
            for (i in keys.indices) if (keys[i].startsWith("$head ")) {
                val other = words[i] ?: keys[i].removePrefix(head).trim().split(' ').toSet().also { words[i] = it }
                val same = mine.count { it in other }
                if (same * 10 >= minOf(mine.size, other.size) * 6) return true
            }
            return false
        }
    }

    /** [notes] without the changes this unit has already been shown ([shown], from [PreferenceKeys.WHATS_NEW_SHOWN]), each once. */
    fun unseen(notes: String, shown: String): String {
        val seen = Shown(shown); val here = HashSet<String>()
        return filter(notes) { here.add(key(it)) && !seen.has(it) }
    }

    /** [shown] with the changes in [notes] added (the newest 800 kept). */
    fun markShown(notes: String, shown: String): String {
        val keys = LinkedHashSet(shown.split('\n').filter { it.isNotBlank() })
        for (line in notes.lines()) bullet.find(line)?.let { val k = key(it.groupValues[1]); if (k.isNotEmpty()) keys += k }
        return keys.toList().takeLast(800).joinToString("\n")
    }

    /** Every version's changes the build put in the app, newest first; empty in a build without them. (Reads a file: not on the main thread.) */
    fun bundled(ctx: android.content.Context): List<Version> = try {
        val play = BuildConfig.STORE == "play"
        ctx.assets.open("whatsnew.md").bufferedReader().useLines { parse(it) }
            .mapNotNull { v -> forEdition(v.body, play).takeIf { it.isNotBlank() }?.let { Version(v.build, v.date, it) } }
    } catch (_: Exception) { emptyList() }

    /**
     * What to show after an update, or "" for nothing. A fresh install gets no card: everything is new there. (Every change up to
     * now is marked as shown instead, so the next update only brings what came after.)
     */
    fun afterUpdate(ctx: android.content.Context, prefs: Prefs): String {
        val installed = buildOf(BuildConfig.VERSION_NAME)
        val before = prefs.s(PreferenceKeys.WHATS_NEW_SEEN_VERSION, "")
        val all = bundled(ctx)
        if (installed < 0 || all.isEmpty()) return ""
        if (before.isBlank() && fresh(ctx)) {
            prefs.put(PreferenceKeys.WHATS_NEW_SHOWN, markShown(all.joinToString("\n") { it.body }, ""))
            return ""
        }
        val prev = buildOf(before).let { if (it < 0) installed - 1 else it }
        return unseen(since(all, prev, installed), prefs.s(PreferenceKeys.WHATS_NEW_SHOWN, ""))
    }

    private fun fresh(ctx: android.content.Context): Boolean = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).let { it.firstInstallTime == it.lastUpdateTime }
    } catch (_: Exception) { false }
}
