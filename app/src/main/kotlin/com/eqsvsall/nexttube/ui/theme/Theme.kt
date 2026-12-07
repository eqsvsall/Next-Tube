package com.eqsvsall.nexttube.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colours of one theme. Screens read them through the NextTube* getters below. */
@Immutable
class Palette(
    val dark: Boolean,
    val bg: Color,
    val ink: Color,
    val muted: Color,
    val soft: Color,
    val danger: Color,
) {
    /** Faint layer used for fills, dividers and tracks: white on dark, black on light. */
    fun overlay(alpha: Float): Color = (if (dark) Color.White else Color.Black).copy(alpha = alpha)
}

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF050505),
    ink = Color(0xFFF4F4F2),
    muted = Color(0xFF8A8A86),
    soft = Color(0xFFB9B9B4),
    danger = Color(0xFFFF6B6B),
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFEDEDF1),
    ink = Color(0xFF111114),
    muted = Color(0xFF6C6C72),
    soft = Color(0xFF3A3A40),
    danger = Color(0xFFD93636),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

val NextTubeBg: Color @Composable get() = LocalPalette.current.bg
val NextTubeInk: Color @Composable get() = LocalPalette.current.ink
val NextTubeMuted: Color @Composable get() = LocalPalette.current.muted
val NextTubeSoft: Color @Composable get() = LocalPalette.current.soft
val NextTubeDanger: Color @Composable get() = LocalPalette.current.danger

@Composable
fun overlay(alpha: Float): Color = LocalPalette.current.overlay(alpha)

// The glass package copied from Vyora expects these (always the dark values: glass tint is set in AppRoot).
val VyoraAccent = Color.White
val VyoraSurfaceElevated = Color(0xFF1A1A1A)

@Immutable
data class VyoraColors(
    val isDark: Boolean = true,
    val glassRimTop: Color = Color.White.copy(alpha = 0.28f),
    val glassRimBottom: Color = Color.White.copy(alpha = 0.04f),
    val text: Color = Color(0xFFF4F4F2),
    val textMuted: Color = Color(0xFF8A8A86),
    val background: Color = Color(0xFF050505),
)

val LocalVyoraColors = staticCompositionLocalOf { VyoraColors() }
