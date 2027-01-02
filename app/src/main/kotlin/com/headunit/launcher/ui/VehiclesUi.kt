package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.CarBluetooth
import com.headunit.launcher.Garage
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import java.util.Locale

internal fun vehicleIcon(kind: String) = when (kind) { "lorry" -> Icons.Rounded.LocalShipping; "moto" -> Icons.Rounded.TwoWheeler; else -> Icons.Rounded.DirectionsCar }
/** What each kind is called, in the order they're offered. */
/** What a vehicle can run on, in the order they're offered. */
internal fun fuelKinds() = listOf("E10" to L.t("Unleaded"), "E5" to L.t("Super"), "B7" to L.t("Diesel"), "E85" to L.t("Bioethanol (E85)"), "LPG" to L.t("LPG (Autogas)"), "EV" to L.t("Electric"))
internal fun vehicleKinds() = listOf("car" to L.t("Car"), "moto" to L.t("Motorcycle"), "lorry" to L.t("Lorry"))

/** "4.0 m × 2.55 m × 16.5 m · 44 t", or just "Car". */
private fun vehicleLine(v: Garage.Saved): String {
    // (what it runs on, for one that has that saved)
    val fuel = if (v.full || v.set.containsKey(PreferenceKeys.FUEL_TYPE)) " · " + com.headunit.launcher.FuelFinder.fuelName(v.set[PreferenceKeys.FUEL_TYPE] ?: "E10") else ""
    if (!v.lorry) return L.t(if (v.kind == "moto") "Motorcycle" else "Car") + fuel
    fun m(k: String, d: Int) = String.format(Locale.US, "%.2f", v.num(k, d) / 100.0).removeSuffix("0")
    val t = v.num(PreferenceKeys.LORRY_WEIGHT, 440)
    return L.t("{0} m high · {1} t · {2} m long", m(PreferenceKeys.LORRY_HEIGHT, 400), if (t % 10 == 0) "${t / 10}" else String.format(Locale.US, "%.1f", t / 10.0), m(PreferenceKeys.LORRY_LENGTH, 1650)) + fuel
}

/** Settings › Routes & vehicle: your vehicles, the one in use outlined; a tap on another switches to it (#876). */
@Composable
internal fun VehiclesGroup(prefs: Prefs) {
    val c = LocalVw.current
    val saved = Garage.all(prefs)
    val now = Garage.inUse(prefs)
    // (only the one: shown as it is, without being saved)
    val list = saved.ifEmpty { listOf(Garage.Saved("", L.t("My vehicle"), (Garage.KEYS + PreferenceKeys.FUEL_TYPE).associateWith { prefs.s(it, "") }.filterValues { it.isNotBlank() })) }
    var edit by remember { mutableStateOf<Garage.Saved?>(null) }
    var adding by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf<Garage.Saved?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val bluetooth = remember { CarBluetooth.offered(ctx) }
    SGroup(L.t("Your vehicles"), footer = if (saved.size > 1) L.t("Each keeps its own size, fuel, efficiency, battery and arrow") else null) {
        Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (v in list) {
                val on = saved.isEmpty() || v.id == now
                val shape = RoundedCornerShape(16.dp)
                Column(Modifier.fillMaxWidth().clip(shape).background(if (on) c.accent.copy(alpha = 0.13f) else c.tile).then(if (on) Modifier.border(2.dp, c.accent, shape) else Modifier)
                    .pressClick { if (!on) Garage.use(prefs, v.id) }.padding(start = 14.dp, end = 6.dp)) {
                  Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(vehicleIcon(v.kind), null, tint = if (on) c.accent else c.text, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(v.name, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(vehicleLine(v), color = c.sub, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (on) Text(L.t("In use"), color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = if (saved.isEmpty()) 10.dp else 2.dp))
                    if (saved.isNotEmpty()) Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).pressClick { edit = v }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Edit, L.t("Edit"), tint = c.sub, modifier = Modifier.size(22.dp))
                    }
                  }
                  // (the car it's switched to by: a row of its own to tap, across the whole tile, SirColeslaw #909)
                  if (bluetooth && saved.isNotEmpty()) Row(Modifier.padding(start = 38.dp, end = 8.dp, bottom = 6.dp).clip(RoundedCornerShape(10.dp)).pressClick { link = v }.heightIn(min = 44.dp).padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Rounded.Bluetooth, null, tint = c.accent, modifier = Modifier.size(18.dp))
                      Text(v.btName.ifBlank { L.t("Link to a car's Bluetooth") }, color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
                  }
                }
            }
            if (saved.size < Garage.MOST) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.tile).pressClick { adding = true }.padding(horizontal = 14.dp).heightIn(min = 54.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Add, null, tint = c.accent, modifier = Modifier.size(26.dp))
                Text(L.t("Add a vehicle"), color = c.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (adding) VehicleDialog(L.t("Add a vehicle"), "", kind = true, fuel = prefs.s(PreferenceKeys.FUEL_TYPE, "E10"), onSave = { n, k, f ->
        Garage.add(prefs, n.ifBlank { vehicleKinds().first { it.first == k }.second }, k, L.t("My vehicle"), f); adding = false
    }, onRemove = null) { adding = false }
    link?.let { v -> BluetoothDialog(v.bt, onPick = { d -> Garage.link(prefs, v.id, d?.address.orEmpty(), d?.name.orEmpty()); CarBluetooth.refresh(); link = null }) { link = null } }
    edit?.let { v ->
        val had = v.set[PreferenceKeys.FUEL_TYPE] ?: if (v.full) "E10" else ""
        VehicleDialog(L.t("Edit"), v.name, kind = false, fuel = had, onSave = { n, _, f -> Garage.rename(prefs, v.id, n.ifBlank { v.name }); if (f != had) Garage.fuel(prefs, v.id, f); edit = null },
            onRemove = if (saved.size > 1) ({ Garage.remove(prefs, v.id); edit = null }) else null) { edit = null }
    }
}

/** The phone's paired devices, one to tap. Android's permission is asked for here, with why, and nowhere else. */
@Composable
private fun BluetoothDialog(now: String, onPick: (CarBluetooth.Device?) -> Unit, onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var ok by remember { mutableStateOf(CarBluetooth.allowed(ctx)) }
    var refused by remember { mutableStateOf(false) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok = it; refused = !it }
    val devices = remember(ok) { CarBluetooth.paired(ctx) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LookDialogTitle(L.t("Link to a car's Bluetooth"), Icons.Rounded.Bluetooth)
            Text(L.t(if (refused) "Not allowed. You can change it in Android's settings for this app" else if (!ok) "Needs Android's Nearby devices permission, only to see when your phone connects to the car"
                else if (devices.isEmpty()) "No paired devices found. Pair your phone with the car first" else "Your phone's paired devices. Pick the car's"), color = c.sub, fontSize = 15.sp)
            for (d in devices) {
                val on = d.address.equals(now, true)
                Text(d.name, color = if (on) onAccent() else c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) c.accent else c.tile).pressClick { onPick(d) }.padding(horizontal = 16.dp, vertical = 14.dp))
            }
            if (!ok && !refused) LookDialogButtons(L.t("Allow"), { try { ask.launch(CarBluetooth.permission) } catch (e: Exception) { refused = true } }, others = listOf(L.t("Not now") to onClose))
            else {
                if (now.isNotBlank()) LookTextButton(L.t("Don't link")) { onPick(null) }
                LookTextButton(L.t("Cancel"), onClose)
            }
        }
    }
}

@Composable
internal fun VehicleDialog(title: String, start: String, kind: Boolean, fuel: String, onSave: (String, String, String) -> Unit, onRemove: (() -> Unit)?, onClose: () -> Unit) {
    val c = LocalVw.current
    var name by remember { mutableStateOf(start) }
    var what by remember { mutableStateOf("car") }
    var runs by remember { mutableStateOf(fuel) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(title, vehicleIcon(what))
            SField(name, { name = it.take(40) }, placeholder = L.t("Name"), width = 436.dp, fill = true)
            if (kind) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { for ((k, n) in vehicleKinds()) Pill(n, what == k, { what = k }) }
            // (each vehicle's own fuel, here as well as in Settings › Fuel & charging, desko1973 #953)
            Text(L.t("Your fuel"), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { for ((k, n) in fuelKinds()) Pill(n, runs == k, { runs = k }) }
            LookDialogButtons(L.t("Save"), { onSave(name.trim(), what, runs) }, others = listOfNotNull(onRemove?.let { L.t("Remove") to it }, L.t("Cancel") to onClose))
        }
    }
}

/** The route choice's row of vehicles, once its button is tapped. */
@Composable
internal fun VehiclePills(engine: NavEngine, done: () -> Unit) {
    val now = Garage.inUse(engine.prefs)
    for (v in Garage.all(engine.prefs)) Pill(v.name, v.id == now, { done(); engine.useVehicle(v.id) })
}
