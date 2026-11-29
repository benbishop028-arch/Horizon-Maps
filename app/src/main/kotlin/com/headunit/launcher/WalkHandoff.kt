package com.headunit.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.util.Locale

/**
 * Walking directions in another maps app (Horizon Nav plans driving routes). Used by "Walk to <destination>" on the arrival card and
 * "Walk back" to where you parked. Horizon Nav itself answers links such as geo: and google.navigation:, so a plain request could
 * come straight back to it and start a drive: this looks up the other apps that can take each request, leaves out every Horizon
 * Nav (all editions), and opens the walking directions in the first one found, Google Maps first.
 */
object WalkHandoff {
    private const val GOOGLE_MAPS = "com.google.android.apps.maps"
    private const val OWN = "com.headunit.nav"

    /** The requests to try, best first: Google's turn-by-turn walking, its walking directions page, then just the spot. */
    private fun requests(pos: LL, name: String): List<Intent> {
        val la = String.format(Locale.US, "%.6f", pos.lat); val lo = String.format(Locale.US, "%.6f", pos.lon)
        return listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$la,$lo&mode=w")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$la,$lo&travelmode=walking")),
            Intent(Intent.ACTION_VIEW, Uri.parse("geo:$la,$lo?q=$la,$lo(${Uri.encode(name)})")),
        )
    }

    /** Which app and screen would take [i], leaving out Horizon Nav itself: Google Maps if it can, else the first. */
    private fun target(pm: PackageManager, i: Intent): ComponentName? {
        val found = try { pm.queryIntentActivities(i, 0) } catch (e: Exception) { emptyList() }
            .filter { !it.activityInfo.packageName.startsWith(OWN) && it.activityInfo.exported }
        val pick = found.firstOrNull { it.activityInfo.packageName == GOOGLE_MAPS } ?: found.firstOrNull() ?: return null
        return ComponentName(pick.activityInfo.packageName, pick.activityInfo.name)
    }

    /** Opens walking directions to [pos] in another maps app; false if this phone has none. */
    fun open(ctx: Context, pos: LL, name: String): Boolean {
        val pm = ctx.packageManager
        for (r in requests(pos, name)) {
            val to = target(pm, r) ?: continue
            try {
                ctx.startActivity(Intent(r).setComponent(to).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (e: Exception) { }
        }
        return false
    }
}
