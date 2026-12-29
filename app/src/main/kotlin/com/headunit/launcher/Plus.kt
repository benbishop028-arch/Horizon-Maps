package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/**
 * Horizon Maps Plus (the Google Play edition only). What is free and what Plus adds is in PLUS_PLAN.md: Plus has routes with nothing
 * downloaded, live chargers, live trip sharing, the extra cars and themes, and HERE's live traffic on phones and Android Auto
 * ([HereTraffic]). None of it is in the GitHub edition, where people use their own API key.
 *
 * Switched on only once the key server's address is in the build (BuildConfig.KEY_SERVER): until then the Play edition works
 * exactly as before, so the subscription can be set up without anything changing for testers.
 */
object Plus {
    /** Plus is part of this build: the Play edition, with the key server set up. */
    val offered: Boolean get() = BuildConfig.STORE == "play" && BuildConfig.KEY_SERVER.isNotBlank()

    /** A subscription is active (from Google Play; remembered, so a start with no signal keeps it). */
    var active by mutableStateOf(false)
    /** What Play offers, in the shop's own currency: monthly and yearly, each with its free trial when this person can have one. */
    var offers by mutableStateOf<List<Offer>>(emptyList())
    /** Play couldn't be reached, or has nothing on sale yet (shown on the subscribe screen). */
    var problem by mutableStateOf("")

    /** The subscription's receipt from Play (the key server checks it with Google). */
    @Volatile var purchaseToken = ""
    @Volatile var productId = ""

    /** [micros], [currency]: the price as a figure, to compare the plans by. */
    class Offer(val plan: String, val price: String, val trialDays: Int, val handle: Any, val micros: Long = 0L, val currency: String = "")

    /** How many per cent a year costs less than twelve months, rounded down; 0 when it isn't known or isn't less. */
    fun saving(all: List<Offer>): Int {
        val m = all.firstOrNull { it.plan == "monthly" } ?: return 0; val y = all.firstOrNull { it.plan == "yearly" } ?: return 0
        if (m.micros <= 0L || y.micros <= 0L || m.currency != y.currency) return 0
        return ((m.micros * 12 - y.micros) * 100 / (m.micros * 12)).toInt().coerceAtLeast(0)
    }
    /** "a year · save 20%" in any language, with the real [percent], or only "a year" when there's nothing to save. */
    fun yearWords(words: String, percent: Int): String = if (percent <= 0) words.substringBefore(" · ") else words.replace("20", percent.toString())

    /** True on the Play edition without Plus: the OpenStreetMap version. */
    val free: Boolean get() = offered && !active

    /** The extra cars and map themes: only on Google Play, with Plus. (Without Plus they show there with a Plus tag; nowhere else at all.) */
    val looks: Boolean get() = offered && active

    /**
     * Routes with nothing downloaded, live chargers and trip sharing: only on Google Play, with Plus. (Also in the owner's test builds,
     * [BuildConfig.TRYOUT], which are never published.)
     */
    val extras: Boolean get() = extras(BuildConfig.STORE, active, BuildConfig.TRYOUT)
    internal fun extras(store: String, active: Boolean, tryout: Boolean): Boolean = if (store == "play") active else tryout

    private const val PREF_ACTIVE = "plusactive"
    private const val PREF_TOKEN = "plustoken"
    private const val PREF_PRODUCT = "plusproduct"

    fun load(prefs: Prefs) {
        active = prefs.b(PREF_ACTIVE, false)
        purchaseToken = prefs.s(PREF_TOKEN, "")
        productId = prefs.s(PREF_PRODUCT, "")
    }

    /** Called by the billing code whenever Play says what this person has. */
    fun set(prefs: Prefs, isActive: Boolean, token: String, product: String) {
        val changed = isActive != active || token != purchaseToken
        active = isActive; purchaseToken = token; productId = product
        prefs.put(PREF_ACTIVE, isActive); prefs.put(PREF_TOKEN, token); prefs.put(PREF_PRODUCT, product)
        if (changed) KeyServer.refreshSoon()
    }
}

/**
 * The key server (see server/README.md): checks a Plus subscription with Google Play and gives this phone an hour-long pass for HERE's
 * live traffic, whose key never leaves the server. Without a Plus purchase the app doesn't ask the server at all.
 */
object KeyServer {
    /** The server said yes: this is a Plus subscriber. */
    @Volatile private var plus = false
    @Volatile private var session = ""
    @Volatile private var until = 0L
    @Volatile private var failAt = 0L
    @Volatile private var appCtx: Context? = null
    @Volatile private var prefs: Prefs? = null
    private val lock = Any()
    private val handler by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }

    /** Starts it (once, from the app and the car screen); fetches a token now and keeps one fresh. */
    fun start(ctx: Context, p: Prefs) {
        if (!Plus.offered) return
        appCtx = ctx.applicationContext; prefs = p
        Plus.load(p)
        refreshSoon()
    }

    /** The pass to send with a request ("": none, or it has run out). */
    val pass: String get() = if (Plus.active && plus && System.currentTimeMillis() < until) session else ""
    /** The server turned the pass down: get another. */
    fun renew() { until = 0L; refreshSoon() }

    fun refreshSoon() {
        val c = appCtx ?: return; val p = prefs ?: return
        Thread { try { refresh(c, p) } catch (e: Throwable) { } }.apply { isDaemon = true; name = "key-server" }.start()
    }

    private fun refresh(ctx: Context, p: Prefs) = synchronized(lock) {
        val now = System.currentTimeMillis()
        // nothing to check without a Plus purchase: the free version doesn't ask the server at all
        if (Plus.purchaseToken.isBlank()) { session = ""; plus = false; until = 0L; handler.removeCallbacks(again); return }
        // (a fresh session is kept for 50 of its 60 minutes; after a failure, tried again in a minute)
        if (now < until - 10 * 60_000L && plus == Plus.active) return
        if (now - failAt < 60_000L) { later(60_000L); return }
        try {
            val body = JSONObject()
                .put("install", installId(p))
                .put("purchaseToken", Plus.purchaseToken)
                .put("product", Plus.productId)
                .put("package", ctx.packageName)
                .put("version", BuildConfig.VERSION_NAME)
                .put("map", "maplibre")
            val text = Http.text(BuildConfig.KEY_SERVER.trimEnd('/') + "/session", "POST", body.toString(), "application/json",
                connectMs = 10_000, readMs = 15_000, what = "key server")
            val o = JSONObject(text)
            if (o.has("error")) throw java.io.IOException("key server: " + o.optString("error"))
            session = o.optString("session")
            plus = o.optBoolean("plus", false) && session.isNotBlank()
            // the server's word on the subscription wins (a cancelled one stops here, even before Play tells the app)
            if (Plus.active && !o.optBoolean("plus", false) && o.optBoolean("checked", false)) handler.post { Plus.set(p, false, Plus.purchaseToken, Plus.productId) }
            val secs = o.optLong("expiresIn", 3600L).coerceIn(300L, 3600L)
            until = now + secs * 1000L
            later((secs - 600L).coerceAtLeast(240L) * 1000L)
        } catch (e: Exception) {
            failAt = now
            later(60_000L)
        }
    }

    private val again = Runnable { refreshSoon() }
    private fun later(ms: Long) { handler.removeCallbacks(again); handler.postDelayed(again, ms) }

    private fun installId(p: Prefs): String {
        val id = p.s("plusinstall", "")
        if (id.isNotBlank()) return id
        val n = java.util.UUID.randomUUID().toString()
        p.put("plusinstall", n)
        return n
    }
}
