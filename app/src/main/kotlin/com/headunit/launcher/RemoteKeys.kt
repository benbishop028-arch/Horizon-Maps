package com.headunit.launcher

import android.view.KeyEvent

/**
 * Buttons on a Bluetooth remote, a handlebar controller or a keyboard (JoCarBin #828), each doing what you picked for it in Settings › Layout &
 * buttons › Remote buttons. Only while the app is on the screen; a button nothing was picked for does what it always did.
 */
internal object RemoteKeys {
    val ACTIONS = listOf("centre", "zoomin", "zoomout", "report", "mute", "repeat", "home")
    /** Settings is waiting for a button to be pressed; it gets the next one. */
    @Volatile var catching: ((Int) -> Unit)? = null
    /** The map is what's showing (not the settings), so the buttons do their jobs. */
    @Volatile var onMap = false
    // (a button's press was used up here, so its letting go is too)
    private var held = 0

    fun read(text: String): List<Pair<Int, String>> = text.split(',').mapNotNull { p ->
        val k = p.substringBefore(':').trim().toIntOrNull() ?: return@mapNotNull null
        val a = p.substringAfter(':', "").trim()
        if (a in ACTIONS && usable(k)) k to a else null
    }.distinctBy { it.first }
    fun write(l: List<Pair<Int, String>>): String = l.joinToString(",") { "${it.first}:${it.second}" }
    fun with(l: List<Pair<Int, String>>, key: Int, action: String): List<Pair<Int, String>> =
        if (l.any { it.first == key }) l.map { if (it.first == key) key to action else it } else l + (key to action)

    /** Not the ones the phone itself needs (Back, volume, power), nor Shift and the like, which come with another. */
    fun usable(k: Int): Boolean = k > 0 && k !in setOf(KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_APP_SWITCH, KeyEvent.KEYCODE_SLEEP, KeyEvent.KEYCODE_WAKEUP, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT,
        KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT, KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT, KeyEvent.KEYCODE_META_LEFT, KeyEvent.KEYCODE_META_RIGHT,
        KeyEvent.KEYCODE_CAPS_LOCK, KeyEvent.KEYCODE_FUNCTION, KeyEvent.KEYCODE_NUM_LOCK)

    /** What's on the button: "F5", "Enter", "Media next". */
    fun name(raw: String): String = raw.removePrefix("KEYCODE_").let { n ->
        if (n.length <= 3) n else n.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
    fun name(k: Int): String = name(KeyEvent.keyCodeToString(k))

    fun title(action: String): String = when (action) {
        "zoomin" -> L.t("Zoom in"); "zoomout" -> L.t("Zoom out"); "report" -> L.t("Report"); "mute" -> L.t("Mute")
        "repeat" -> L.t("Repeat the last instruction"); "home" -> L.t("Go home"); else -> L.t("Centre the map")
    }

    /** A press or a letting go. True when it was one of ours. [typing]: someone is writing in a box, so the keys are letters. */
    fun press(e: KeyEvent, engine: NavEngine, typing: () -> Boolean): Boolean {
        val k = e.keyCode
        if (e.action == KeyEvent.ACTION_UP) return if (held != 0 && k == held) { held = 0; true } else false
        if (e.action != KeyEvent.ACTION_DOWN || !usable(k)) return false
        catching?.let { got -> if (e.repeatCount == 0) { held = k; catching = null; got(k) }; return true }
        if (!onMap) return false
        val text = engine.prefs.s(PreferenceKeys.REMOTE_KEYS, "")
        if (text.isBlank()) return false
        val a = read(text).firstOrNull { it.first == k }?.second ?: return false
        if (typing()) return false
        held = k
        // (held down, only zooming goes on)
        if (e.repeatCount == 0 || a == "zoomin" || a == "zoomout") engine.remoteAction(a)
        return true
    }
}
