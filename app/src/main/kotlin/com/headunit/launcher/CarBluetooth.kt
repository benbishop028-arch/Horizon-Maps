package com.headunit.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build

/**
 * Switches to the saved vehicle whose car the phone connects to by Bluetooth (Settings › Routes & vehicle › Your vehicles, SirColeslaw #909).
 * Only once a vehicle has been linked, which is also when Android's permission is asked for. It only ever looks at which paired device has
 * connected, never searches for others, and never changes vehicle in the middle of a route. Main thread only.
 */
internal object CarBluetooth {
    class Device(val address: String, val name: String)
    // (the phone's and the car screen's, which can both be going at once: a route on either holds the vehicle)
    private val engines = LinkedHashMap<NavEngine, (String) -> Unit>()
    private var ctx: Context? = null
    private var receiver: BroadcastReceiver? = null
    /** Undone: not switched to again until the phone connects anew. */
    private var undone = ""

    fun offered(c: Context): Boolean = try { c.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) } catch (e: Exception) { false }
    val permission: String get() = if (Build.VERSION.SDK_INT >= 31) Manifest.permission.BLUETOOTH_CONNECT else Manifest.permission.BLUETOOTH
    fun allowed(c: Context): Boolean = c.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    private fun adapter(c: Context) = (c.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    /** The paired devices, cars and speakers first; empty with Bluetooth off or the permission not given. */
    @SuppressLint("MissingPermission")
    fun paired(c: Context): List<Device> = try {
        if (!allowed(c)) emptyList() else adapter(c)?.bondedDevices.orEmpty()
            .sortedWith(compareBy<BluetoothDevice> { it.bluetoothClass?.majorDeviceClass != BluetoothClass.Device.Major.AUDIO_VIDEO }.thenBy { it.name.orEmpty().lowercase() })
            .map { Device(it.address, it.name?.takeIf { n -> n.isNotBlank() } ?: it.address) }
    } catch (e: Exception) { emptyList() }

    /** [e] is going: [say] shows a short message where it has one of its own (the car screen). */
    fun start(c: Context, e: NavEngine, say: (String) -> Unit = {}) { engines[e] = say; ctx = c.applicationContext; refresh(); look() }
    fun stop(e: NavEngine) { engines.remove(e); if (engines.isEmpty()) unlisten() }

    private fun links(): List<Garage.Saved> = engines.keys.firstOrNull()?.let { Garage.all(it.prefs).filter { v -> v.bt.isNotBlank() } }.orEmpty()

    /** After a vehicle was linked or unlinked: listens only while there's something to listen for. */
    fun refresh() {
        val c = ctx ?: return
        if (engines.isEmpty() || links().isEmpty() || !allowed(c)) { unlisten(); return }
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(x: Context, i: Intent) {
                if (i.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
                @Suppress("DEPRECATION") val d = try { i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) } catch (e: Exception) { null }
                undone = ""
                connected(d?.address ?: return)
            }
        }
        try {
            val f = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
            // (Android's Bluetooth isn't the system itself, so it only reaches an exported one. Nothing but the system can send this)
            if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(r, f, Context.RECEIVER_EXPORTED) else c.registerReceiver(r, f)
            receiver = r
        } catch (e: Exception) { }
    }
    private fun unlisten() { receiver?.let { try { ctx?.unregisterReceiver(it) } catch (e: Exception) { } }; receiver = null }

    /** The app opened with the phone already connected: the car is asked for from Android's own list of what calls and music go to. */
    @SuppressLint("MissingPermission")
    private fun look() {
        val c = ctx ?: return
        if (receiver == null) return
        val a = try { adapter(c)?.takeIf { it.isEnabled } } catch (e: Exception) { null } ?: return
        for (p in listOf(BluetoothProfile.HEADSET, BluetoothProfile.A2DP)) try {
            a.getProfileProxy(c, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    val on = try { proxy.connectedDevices.map { it.address } } catch (e: Exception) { emptyList() }
                    try { a.closeProfileProxy(profile, proxy) } catch (e: Exception) { }
                    on.forEach { connected(it) }
                }
                override fun onServiceDisconnected(profile: Int) { }
            }, p)
        } catch (e: Exception) { }
    }

    private fun connected(address: String) {
        val all = engines.keys.toList(); val e = all.firstOrNull() ?: return
        val v = pick(Garage.all(e.prefs), Garage.inUse(e.prefs), address, all.any { it.route != null && !it.previewing }, undone) ?: return
        val was = Garage.inUse(e.prefs)
        if (!Garage.use(e.prefs, v.id)) return
        val msg = L.t("Switched to {0}", v.name)
        for ((x, say) in engines.toMap()) {
            x.vehicleChanged()
            x.toastAction(msg, L.t("Undo"), 10_000) { undone = address; if (Garage.use(x.prefs, was)) engines.keys.toList().forEach { it.vehicleChanged() } }
            say(msg)
        }
    }

    /** The vehicle to switch to, or null: none is linked to it, it's in use already, a route is being driven ([driving]), or it was undone. */
    fun pick(l: List<Garage.Saved>, inUse: String, address: String, driving: Boolean, undone: String): Garage.Saved? =
        if (driving || address.isBlank() || address.equals(undone, true)) null else l.firstOrNull { it.bt.equals(address, true) }?.takeIf { it.id != inUse }
}
