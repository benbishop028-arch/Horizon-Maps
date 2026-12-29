package com.headunit.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/** Deep teal of the turn card (and a darker shade for its lane and "then" rows). */
val GmGreen = Color(0xFF127A6C)
val GmGreenDeep = Color(0xFF0C5C52)

/** True while the Modern map colours are selected. */
val NavEngine.immersive: Boolean get() = prefs.s(PreferenceKeys.MAP_THEME, "immersive") == "immersive"

/** Surface of floating pills and chips: near-black at night, white by day. */
@Composable
fun immSurface(): Color = LocalVw.current.let { if (it.you != null) it.you.surface else if (it.dark) (if (it.dock) Color(0xFF14161D) else if (it.rich) Color(0xFF1D1E23) else Color(0xFF1C2030)) else Color(0xFFFFFFFF) }

/**
 * The palette shared by the map screen and the settings: soft charcoal-blue at night, clean white by day,
 * with a Google-like blue accent.
 */
fun navVw(c: Vw): Vw =
    if (c.you != null) c.you.let { y -> c.copy(bg = y.bg, panel = y.surface, surface = y.surface, surface2 = y.surface2, tile = y.surface2, text = y.text, sub = y.sub,
        accent = y.accent, line = y.line, onBg = y.text, onBgSub = y.sub) }
    else if (c.rich) richVw(c)
    else if (c.dock) dockVw(c)
    else if (c.dark) c.copy(
        bg = Color(0xFF10131C), panel = Color(0xFF181C29),
        surface = Color(0xFF1C2030), surface2 = Color(0xFF262B3F), tile = Color(0xFF272C42),
        text = Color(0xFFF1F3FA), sub = Color(0xFF9CA4BF), accent = Color(0xFF8AB4F8), line = Color(0x1FFFFFFF),
        onBg = Color(0xFFF1F3FA), onBgSub = Color(0xFF9CA4BF),
    ) else c.copy(
        bg = Color(0xFFEEF1F7), panel = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF), surface2 = Color(0xFFF2F4FA), tile = Color(0xFFEDF0F7),
        text = Color(0xFF1C2130), sub = Color(0xFF5E667A), accent = Color(0xFF1A73E8), line = Color(0x14000000),
        onBg = Color(0xFF1C2130), onBgSub = Color(0xFF5E667A),
    )

/**
 * Glass panels: the cards turn see-through and pick up the colours of the map under them, with a slightly brighter edge.
 * Real blur is too slow for a head unit, so this is a tinted see-through look; text keeps full contrast.
 */
fun glassVw(c: Vw): Vw =
    if (c.you != null) c.copy(surface = c.you.surface.copy(alpha = if (c.dark) 0.76f else 0.85f), tile = c.you.surface2.copy(alpha = if (c.dark) 0.6f else 0.7f),
        line = if (c.dark) Color(0x33FFFFFF) else Color(0x26000000))
    else if (c.rich) {
        if (c.dark) c.copy(surface = Color(0xC71D1E23), tile = Color(0x992A2C33), line = Color(0x33FFFFFF))
        else c.copy(surface = Color(0xD9FFFFFF), tile = Color(0xB3F0F1F4), line = Color(0x1F141A26))
    }
    else if (c.dock) {
        if (c.dark) c.copy(surface = Color(0xC714161D), tile = Color(0x99252933), line = Color(0x33FFFFFF))
        else c.copy(surface = Color(0xD9FFFFFF), tile = Color(0xB3EEF1F6), line = Color(0x26000000))
    }
    else if (c.dark) c.copy(surface = Color(0xB8161B2B), tile = Color(0x99262C44), line = Color(0x33FFFFFF))
    else c.copy(surface = Color(0xC7FFFFFF), tile = Color(0xB3EEF1F8), line = Color(0x26000000))

/**
 * A floating card: clipped to its shape and filled. Solid cards get a soft drop shadow; see-through (glass) cards don't,
 * because the shadow would show through the fill as a faint ring and corner lines.
 */
fun Modifier.panel(elev: Dp, shape: Shape, fill: Color): Modifier =
    (if (fill.alpha >= 0.99f) this.shadow(elev, shape) else this).clip(shape).background(fill)

/**
 * The Horizon theme's palette, after Mapbox's navigation demo: flat near-black cards by night and white ones by day, with a bright
 * blue for buttons and highlights.
 */
fun richVw(c: Vw): Vw =
    if (c.dark) c.copy(
        bg = Color(0xFF121317), panel = Color(0xFF1D1E23),
        surface = Color(0xFF1D1E23), surface2 = Color(0xFF2A2C33), tile = Color(0xFF2A2C33),
        text = Color(0xFFFFFFFF), sub = Color(0xFFB4B7C0), accent = Color(0xFF2F6BF6), line = Color(0x14FFFFFF),
        onBg = Color(0xFFFFFFFF), onBgSub = Color(0xFFB4B7C0),
    ) else c.copy(
        bg = Color(0xFFF2F3F6), panel = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF), surface2 = Color(0xFFF0F1F4), tile = Color(0xFFF0F1F4),
        text = Color(0xFF14171F), sub = Color(0xFF5D6371), accent = Color(0xFF2F6BF6), line = Color(0x14141A26),
        onBg = Color(0xFF14171F), onBgSub = Color(0xFF5D6371),
    )

/** The Horizon theme's palette: near-black (or white) capsules with a clear blue, and buttons a shade lighter than the card they sit on. */
fun dockVw(c: Vw): Vw =
    if (c.dark) c.copy(
        bg = Color(0xFF0D0F14), panel = Color(0xFF14161D),
        surface = Color(0xFF14161D), surface2 = Color(0xFF252933), tile = Color(0xFF252933),
        text = Color(0xFFFFFFFF), sub = Color(0xFFBCC3D1), accent = Color(0xFF3D77F8), line = Color(0x1CFFFFFF),
        onBg = Color(0xFFFFFFFF), onBgSub = Color(0xFFBCC3D1),
    ) else c.copy(
        bg = Color(0xFFF3F5F9), panel = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF), surface2 = Color(0xFFEEF1F6), tile = Color(0xFFEEF1F6),
        text = Color(0xFF12151C), sub = Color(0xFF4C5464), accent = Color(0xFF2F6BF6), line = Color(0x1A000000),
        onBg = Color(0xFF12151C), onBgSub = Color(0xFF4C5464),
    )

/**
 * A button's shape: round in Classic; in the Horizon theme a rounded square, as the demo's buttons are ([size]: the button's
 * height, so small and big buttons keep the same look).
 */
fun btnShape(rich: Boolean, size: Dp): Shape = if (rich) RoundedCornerShape(size * 0.28f) else CircleShape

/** A pill-shaped button or field in Classic; in the Horizon theme a rounded rectangle. */
fun pillShape(rich: Boolean, height: Dp): Shape = if (rich) RoundedCornerShape(minOf(16.dp, height * 0.3f)) else RoundedCornerShape(50)

/**
 * A place's or action's icon. Classic: the icon in its colour on a faint round patch of it. Horizon: a white icon on a rounded
 * square filled with the colour (Home blue, Work orange, starred places teal...).
 */
@Composable
internal fun PlaceBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, size: Dp, iconSize: Dp, faint: Float = 0.18f) {
    if (LocalVw.current.rich) Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(tint), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(iconSize))
    } else Box(Modifier.size(size).clip(CircleShape).background(tint.copy(alpha = faint)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}
