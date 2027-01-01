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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalGasStation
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.FuelBrandList
import com.headunit.launcher.FuelBrands
import com.headunit.launcher.L
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs

/** Settings › Fuel & charging › Fuel brands: the ones chosen, and Choose for the list (#880). */
@Composable
internal fun FuelBrandsItem(prefs: Prefs, country: String, found: Collection<String>) {
    var open by remember { mutableStateOf(false) }
    val mine = FuelBrands.names(prefs.s(PreferenceKeys.FUEL_BRANDS, ""))
    SItem(L.t("Fuel brands"), mine.joinToString(", ").ifBlank { L.t("Any") }, onClick = { open = true }) { SButton(L.t("Choose")) { open = true } }
    if (open) FuelBrandsDialog(mine, country, remember { synchronized(found) { found.toList() } }, { prefs.put(PreferenceKeys.FUEL_BRANDS, it.joinToString(", ")) }) { open = false }
}

@Composable
internal fun FuelBrandsDialog(mine: List<String>, country: String, found: List<String>, onChange: (List<String>) -> Unit, onClose: () -> Unit) {
    val c = LocalVw.current
    var typed by remember { mutableStateOf("") }
    // (the ones chosen when it opened stay at the top: a brand doesn't jump about as it's ticked)
    var top by remember { mutableStateOf(mine) }
    val list = remember(typed, top) { FuelBrandList.shown(top, country, found, typed) }
    val add = FuelBrandList.toAdd(typed, list)
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(L.t("Fuel brands"), Icons.Rounded.LocalGasStation)
            SField(typed, { typed = it.take(40) }, placeholder = L.t("Search or add a brand"), width = 436.dp, fill = true)
            LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 420.dp)) {
                if (add != null) item(key = "+") {
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).pressClick { top = top + add; onChange(FuelBrandList.flip(mine, add)); typed = "" },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(Icons.Rounded.Add, null, tint = c.accent, modifier = Modifier.size(26.dp))
                        Text(L.t("Add {0}", add), color = c.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                items(list, key = { it.lowercase() }) { b ->
                    val on = mine.any { it.equals(b, true) }
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).pressClick { onChange(FuelBrandList.flip(mine, b)) },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        val box = RoundedCornerShape(7.dp)
                        Box(Modifier.size(26.dp).clip(box).then(if (on) Modifier.background(c.accent) else Modifier.border(2.dp, c.sub, box)), contentAlignment = Alignment.Center) {
                            if (on) Icon(Icons.Rounded.Check, null, tint = onAccent(), modifier = Modifier.size(20.dp))
                        }
                        Text(b, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            LookDialogButtons(L.t("Done"), onClose)
        }
    }
}
