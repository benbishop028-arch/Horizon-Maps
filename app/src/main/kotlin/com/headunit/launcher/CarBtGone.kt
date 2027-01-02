package com.headunit.launcher

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.car.app.connection.CarConnection
import androidx.lifecycle.Observer
import com.headunit.launcher.car.CarLinkLog

/**
 * Settings › Turn & trip cards › "Close the app when the car disconnects", for phones where Android Auto never says the car has gone
 * (SonicBjork: GrapheneOS with wireless Android Auto, where the car screen was never ended and the connection always read "not
 * connected"). While the car screen is up, the car's Bluetooth is watched: the car being the device linked to a saved vehicle, or one
 * that says it's a car kit (headphones and speakers aren't). When it drops and hasn't come back after [WAIT] ms, and Android Auto
 * isn't saying it's still connected, [gone] is called. Needs the Nearby devices permission; without it nothing is watched.
 * Main thread only.
 */
internal object CarBtGone {
    const val WAIT = 10_000L
    private val main = Handler(Looper.getMainLooper())

    /** The car's kinds of Bluetooth device (a car stereo or a hands-free kit), as the car itself says. */
    fun carKind(deviceClass: Int?): Boolean =
        deviceClass == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO || deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE

    private val screens = LinkedHashSet<() -> Unit>()
    /** [look] is called whenever the setting or the permission changes, until the answer is called: the screen starts or stops watching then. */
    fun onSetting(look: () -> Unit): () -> Unit { screens += look; return { screens -= look } }
    /** The setting was switched, or the permission given: it counts from now on, not only from the next start. */
    fun settingChanged() { for (l in screens.toList()) try { l() } catch (e: Exception) { } }

    /** Starts watching; the answer stops it (null: nothing to watch, the setting's off or the permission isn't given). */
    @SuppressLint("MissingPermission")
    fun watch(ctx: Context, who: String, gone: () -> Unit): (() -> Unit)? {
        val app = ctx.applicationContext
        val prefs = Prefs(app)
        if (!prefs.b(PreferenceKeys.CAR_CLOSE_ON_UNPLUG, false)) return null
        if (!CarBluetooth.allowed(app)) { CarLinkLog.note(app, "$who: car's Bluetooth not watched: Nearby devices not allowed"); return null }
        CarLinkLog.note(app, "$who: watching the car's Bluetooth")
        val linked = try { Garage.all(prefs).map { it.bt }.filter { it.isNotBlank() } } catch (e: Exception) { emptyList() }
        fun isCar(d: BluetoothDevice?): Boolean = d != null && (linked.any { it.equals(d.address, true) } || carKind(try { d.bluetoothClass?.deviceClass } catch (e: Exception) { null }))
        // (its kind only, never its name: names are often a person's ("Anna's AirPods"), and problem reports are posted in public)
        fun kind(d: BluetoothDevice): String = "kind " + (try { d.bluetoothClass?.deviceClass?.let { "0x" + Integer.toHexString(it) } } catch (e: Exception) { null } ?: "unknown")
        // every device taken for the car, and the ones of them connected now (a car can have more than one, such as a stereo and a
        // hands-free kit: the car has only gone once none of them is left)
        val cars = HashSet<String>()
        val on = HashSet<String>()
        // (the ones that dropped since this started: Android's list below can be a moment old and still have them)
        val dropped = HashSet<String>()
        var stopped = false
        var projection = false
        var pending: Runnable? = null

        val type = try { CarConnection(app).type } catch (e: Exception) { null }
        val typeWatch = Observer<Int> { t -> projection = t == CarConnection.CONNECTION_TYPE_PROJECTION }
        try { type?.observeForever(typeWatch) } catch (e: Exception) { }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(x: Context, i: Intent) {
                if (stopped) return
                @Suppress("DEPRECATION") val d = try { i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) } catch (e: Exception) { null } ?: return
                // (a device that isn't taken for the car goes in the log with the kind it says it is, to see why if the car is missed)
                if (!isCar(d) && d.address !in cars) {
                    CarLinkLog.note(app, "$who: other Bluetooth device ${if (i.action == BluetoothDevice.ACTION_ACL_CONNECTED) "connected" else "dropped"} (${kind(d)})")
                    return
                }
                when (i.action) {
                    BluetoothDevice.ACTION_ACL_CONNECTED -> if (isCar(d)) {
                        if (cars.add(d.address) || pending != null) CarLinkLog.note(app, "$who: car's Bluetooth connected (${kind(d)})")
                        on.add(d.address); dropped.remove(d.address)
                        pending?.let { main.removeCallbacks(it) }; pending = null
                    }
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> if (d.address in cars) {
                        on.remove(d.address); dropped.add(d.address)
                        if (on.isNotEmpty()) { CarLinkLog.note(app, "$who: car's Bluetooth dropped (${kind(d)}), another of the car's is still connected"); return }
                        CarLinkLog.note(app, "$who: car's Bluetooth dropped (${kind(d)})")
                        pending?.let { main.removeCallbacks(it) }
                        val r = Runnable {
                            pending = null
                            if (stopped || on.isNotEmpty()) return@Runnable
                            // (switched off in those seconds)
                            if (!prefs.b(PreferenceKeys.CAR_CLOSE_ON_UNPLUG, false)) return@Runnable
                            // (wired Android Auto carries on without Bluetooth: the car hasn't gone while Android Auto says it's there)
                            if (projection) { CarLinkLog.note(app, "$who: Android Auto still connected: staying open"); return@Runnable }
                            CarLinkLog.note(app, "$who: car's Bluetooth gone ${WAIT / 1000} s: closing")
                            gone()
                        }
                        pending = r; main.postDelayed(r, WAIT)
                    }
                }
            }
        }
        try {
            val f = IntentFilter().apply { addAction(BluetoothDevice.ACTION_ACL_CONNECTED); addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED) }
            // (Android's Bluetooth isn't the system itself, so it only reaches an exported one. Nothing but the system can send these)
            if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(receiver, f, Context.RECEIVER_EXPORTED) else app.registerReceiver(receiver, f)
        } catch (e: Exception) {
            try { type?.removeObserver(typeWatch) } catch (x: Exception) { }
            CarLinkLog.note(app, "$who: car's Bluetooth can't be watched: ${e.javaClass.simpleName}")
            return null
        }
        // the car already connected when the car screen came up: asked for from Android's own list of what calls and music go to
        val adapter = try { (app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.takeIf { it.isEnabled } } catch (e: Exception) { null }
        if (adapter != null) for (p in listOf(BluetoothProfile.HEADSET, BluetoothProfile.A2DP)) try {
            adapter.getProfileProxy(app, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    val now = try { proxy.connectedDevices } catch (e: Exception) { emptyList() }
                    try { adapter.closeProfileProxy(profile, proxy) } catch (e: Exception) { }
                    main.post { if (!stopped) for (d in now) if (isCar(d) && d.address !in dropped) { on.add(d.address); if (cars.add(d.address)) CarLinkLog.note(app, "$who: car's Bluetooth is ${kind(d)}") } }
                }
                override fun onServiceDisconnected(profile: Int) { }
            }, p)
        } catch (e: Exception) { }
        return {
            stopped = true
            pending?.let { main.removeCallbacks(it) }; pending = null
            try { app.unregisterReceiver(receiver) } catch (e: Exception) { }
            try { type?.removeObserver(typeWatch) } catch (e: Exception) { }
        }
    }
}
