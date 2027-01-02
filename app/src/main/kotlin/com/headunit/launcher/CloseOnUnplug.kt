package com.headunit.launcher

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.car.app.connection.CarConnection
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer

/**
 * Settings › Turn & trip cards › "Close the app when the car disconnects" (SonicBjork, #705). The car screen also goes when another app is
 * opened on it, so Android is asked whether the car itself has gone, and wireless Android Auto gets [WAIT] ms to come back after a dropout.
 * All of it on the main thread.
 */
object CloseOnUnplug {
    const val WAIT = 10_000L
    /** Closing later than this (the phone had put the app to sleep) could shut an app that's just been opened: then only the trip ends. */
    private const val LATE = 60_000L
    private val main = Handler(Looper.getMainLooper())
    private var type: LiveData<Int>? = null
    private var watch: Observer<Int>? = null
    private var go: Runnable? = null

    /** What to do [ago] ms after the car went (null: it hasn't): "wait", "close" the app, or only "end" the trip. */
    internal fun step(ago: Long?): String = when { ago == null || ago < WAIT -> "wait"; ago > LATE -> "end"; else -> "close" }

    /** The app has left the car's screen. */
    fun carScreenGone(ctx: Context) {
        val app = ctx.applicationContext; val prefs = Prefs(app)
        stop()
        if (!prefs.b(PreferenceKeys.CAR_CLOSE_ON_UNPLUG, false)) return
        val r = Runnable { finish(app, prefs) }
        val o = Observer<Int> { t ->
            main.removeCallbacks(r)
            if (t == CarConnection.CONNECTION_TYPE_NOT_CONNECTED) {
                prefs.put(PreferenceKeys.CAR_UNPLUGGED_AT, System.currentTimeMillis()); main.postDelayed(r, WAIT)
            } else prefs.put(PreferenceKeys.CAR_UNPLUGGED_AT, 0L)
        }
        go = r; watch = o
        type = CarConnection(app).type.also { it.observeForever(o) }
    }

    /** It's on the car's screen again: nothing closes. */
    fun carBack(prefs: Prefs) { main.post { stop() }; if (at(prefs) != 0L) prefs.put(PreferenceKeys.CAR_UNPLUGGED_AT, 0L) }

    /** The app is opened on the phone: a trip the car left behind isn't picked up again. */
    fun phoneOpens(prefs: Prefs) {
        val t = at(prefs); if (t == 0L) return
        if (step(System.currentTimeMillis() - t) != "wait") endTrip(prefs)
        // (opened by hand, so it stays open)
        stop(); prefs.put(PreferenceKeys.CAR_UNPLUGGED_AT, 0L)
    }

    private fun at(prefs: Prefs) = prefs.s(PreferenceKeys.CAR_UNPLUGGED_AT, "0").toLongOrNull() ?: 0L

    private fun finish(app: Context, prefs: Prefs) {
        val t = at(prefs)
        stop(); prefs.put(PreferenceKeys.CAR_UNPLUGGED_AT, 0L)
        if (RouteSync.carConnected() || !prefs.b(PreferenceKeys.CAR_CLOSE_ON_UNPLUG, false)) return
        val close = RouteSync.closePhoneApp
        if (close != null && step(System.currentTimeMillis() - t) == "close") close()
        else if (close == null) { endTrip(prefs); try { NavService.stop(app) } catch (e: Exception) { } }
    }

    /** No app open on the phone to end the trip: what would bring it back is cleared here. */
    private fun endTrip(prefs: Prefs) {
        RouteSync.forget()
        prefs.put(PreferenceKeys.RESUME, "{}")
        try { TripShare.stop(prefs, false) } catch (e: Exception) { }
    }

    private fun stop() {
        go?.let { main.removeCallbacks(it) }; go = null
        watch?.let { type?.removeObserver(it) }; watch = null; type = null
    }
}
