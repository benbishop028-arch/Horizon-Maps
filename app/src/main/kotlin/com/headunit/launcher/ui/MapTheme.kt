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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.border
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
fun immSurface(): Color = LocalVw.current.let { if (it.dark) (if (it.rich) Color(0xFF1C2334) else Color(0xFF1C2030)) else Color(0xFFFFFFFF) }

/**
 * The palette shared by the map screen and the settings: soft charcoal-blue at night, clean white by day,
 * with a Google-like blue accent.
 */
fun navVw(c: Vw): Vw =
    if (c.rich) richVw(c)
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
    if (c.rich) {
        if (c.dark) c.copy(surface = Color(0xBF1A2132), tile = Color(0x99263049), line = Color(0x33FFFFFF))
        else c.copy(surface = Color(0xCCFFFFFF), tile = Color(0xB3EDF0F6), line = Color(0x1F141A26))
    }
    else if (c.dark) c.copy(surface = Color(0xB8161B2B), tile = Color(0x99262C44), line = Color(0x33FFFFFF))
    else c.copy(surface = Color(0xC7FFFFFF), tile = Color(0xB3EEF1F8), line = Color(0x26000000))

/**
 * A floating card: clipped to its shape and filled. Solid cards get a soft drop shadow; see-through (glass) cards don't,
 * because the shadow would show through the fill as a faint ring and corner lines.
 */
fun Modifier.panel(elev: Dp, shape: Shape, fill: Color): Modifier {
    // the Horizon theme: a deeper, softer shadow, the card shaded from a little lighter at the top to a little darker at the bottom,
    // and a hairline edge lit along the top (all fixed brushes: nothing new is made while drawing)
    if (com.headunit.launcher.AppLook.rich) {
        val solid = fill.alpha >= 0.99f
        return (if (solid) this.shadow(elev * 1.6f, shape) else this).clip(shape).background(fill).richSheen(shape, fill, shade = solid)
    }
    return (if (fill.alpha >= 0.99f) this.shadow(elev, shape) else this).clip(shape).background(fill)
}

/**
 * The Horizon theme's palette: a deep blue-black by night and a clean, cool white by day, with a brighter blue for buttons and
 * highlights (in the spirit of Mapbox's navigation demo).
 */
fun richVw(c: Vw): Vw =
    if (c.dark) c.copy(
        bg = Color(0xFF0E1320), panel = Color(0xFF171D2C),
        surface = Color(0xFF1C2334), surface2 = Color(0xFF262E44), tile = Color(0xFF242C40),
        text = Color(0xFFF2F5FC), sub = Color(0xFF9AA6BF), accent = Color(0xFF5B8CFF), line = Color(0x17FFFFFF),
        onBg = Color(0xFFF2F5FC), onBgSub = Color(0xFF9AA6BF),
    ) else c.copy(
        bg = Color(0xFFEEF1F6), panel = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF), surface2 = Color(0xFFF3F5FA), tile = Color(0xFFEDF0F6),
        text = Color(0xFF141A26), sub = Color(0xFF5B6478), accent = Color(0xFF3159E0), line = Color(0x14141A26),
        onBg = Color(0xFF141A26), onBgSub = Color(0xFF5B6478),
    )

// (made once: the Horizon theme's shading and lit edges)
private val SheenDark = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.07f), 0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.18f))
private val SheenLight = Brush.verticalGradient(0f to Color.Transparent, 1f to Color(0x0D141A26))
private val EdgeDark = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.17f), 0.4f to Color.White.copy(alpha = 0.06f), 1f to Color.White.copy(alpha = 0.03f))
private val EdgeLight = Brush.verticalGradient(0f to Color.White, 1f to Color(0x1A141A26))
/** For coloured cards and buttons (the turn card, End, the mic): a stronger light along the top. */
internal val GlossShade = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.20f))
internal val GlossEdge = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.32f), 0.5f to Color.White.copy(alpha = 0.08f), 1f to Color.White.copy(alpha = 0.04f))

/**
 * The Horizon theme's finish for a card already clipped to [shape] and filled with [fill]: shaded top to bottom ([shade]) and a lit
 * hairline edge. Does nothing in the Classic theme, so it can go on any card.
 */
fun Modifier.richSheen(shape: Shape, fill: Color, shade: Boolean = true): Modifier {
    if (!com.headunit.launcher.AppLook.rich) return this
    val light = fill.alpha > 0.5f && fill.luminance() > 0.5f
    return (if (shade) this.background(if (light) SheenLight else SheenDark) else this).border(1.dp, if (light) EdgeLight else EdgeDark, shape)
}

/** The Horizon theme's finish for a coloured button or card (already clipped and filled): glossier, with a bright top edge. */
fun Modifier.richGloss(shape: Shape): Modifier =
    if (!com.headunit.launcher.AppLook.rich) this else this.background(GlossShade).border(1.dp, GlossEdge, shape)

/**
 * A place's or action's icon. Classic: the icon in its colour on a faint round patch of it. Horizon: a white icon on a rounded square
 * filled with the colour, shaded and lit along the top (Home blue, Work purple, starred places amber...).
 */
@Composable
internal fun PlaceBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, size: Dp, iconSize: Dp, faint: Float = 0.18f) {
    if (LocalVw.current.rich) {
        val shape = androidx.compose.runtime.remember(size) { RoundedCornerShape(size * 0.32f) }
        val fill = androidx.compose.runtime.remember(tint) {
            Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(tint, Color.White, 0.16f), androidx.compose.ui.graphics.lerp(tint, Color.Black, 0.14f)))
        }
        Box(Modifier.size(size).shadow(3.dp, shape).clip(shape).background(fill).border(1.dp, GlossEdge, shape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(iconSize))
        }
    } else Box(Modifier.size(size).clip(CircleShape).background(tint.copy(alpha = faint)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}
