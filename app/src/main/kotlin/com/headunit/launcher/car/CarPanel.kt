package com.headunit.launcher.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.drawable.IconCompat
import com.headunit.launcher.R

/**
 * The Google Play edition's menus on the car screen (settings, reports, places...): Android Auto's own list, as a panel beside the map
 * with the map still in view. An Android Auto too old for that shows the same list over the whole screen, as does the GitHub edition.
 */
object CarPanel {
    /** One of Android Auto's screens is up in front of the map screen: the search bar makes way. */
    var open by mutableStateOf(false)

    /** The map's own row of buttons, kept up beside a panel while there's no route (set by the map screen). */
    var buttons: (() -> ActionStrip)? = null

    fun fits(api: Int, play: Boolean): Boolean = play && api >= 7

    private fun fits(ctx: CarContext): Boolean = try { fits(ctx.carAppApiLevel, playCar) } catch (e: Exception) { false }

    /** [content] beside the map where this Android Auto can do that, otherwise [content] itself. [strip]: buttons for the map's top row. */
    fun beside(screen: Screen, holder: CarHolder, content: Template, strip: ActionStrip? = null): Template {
        val ctx = screen.carContext
        if (!fits(ctx)) return content
        return try {
            fun button(res: Int, tap: () -> Unit) = Action.Builder()
                .setIcon(CarIcon.Builder(IconCompat.createWithResource(ctx, res)).build()).setOnClickListener { tap() }.build()
            val zoom = ActionStrip.Builder()
                .addAction(button(R.drawable.ic_car_plus) { holder.engine?.zoom(0.7) })
                .addAction(button(R.drawable.ic_car_minus) { holder.engine?.zoom(-0.7) }).build()
            val b = MapWithContentTemplate.Builder().setContentTemplate(content)
                .setMapController(MapController.Builder().setMapActionStrip(zoom).build())
            (strip ?: if (holder.engine?.route == null) buttons?.invoke() else null)?.let { b.setActionStrip(it) }
            b.build()
        } catch (e: Exception) {
            android.util.Log.w("CarNav", "the panel beside the map didn't work", e)
            content
        }
    }
}
