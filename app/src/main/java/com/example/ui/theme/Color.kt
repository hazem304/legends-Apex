package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF070A12)
val CarbonSurface = Color(0xFF0E1422)
val GlassCardBg = Color(0xCC131B2E)
val GlassCardBorder = Color(0x3D00E5FF)
val SurfaceElevated = Color(0xFF1A243B)

val NeonCyan = Color(0xFF00E5FF)
val NeonCyanDim = Color(0xFF0097A7)
val NitroAmber = Color(0xFFFF7A00)
val NitroYellow = Color(0xFFFFEA00)
val ShockMagenta = Color(0xFFE040FB)
val RaceCrimson = Color(0xFFFF1744)
val VictoryGold = Color(0xFFFFD600)
val EmeraldGrip = Color(0xFF00E676)
val PoliceBlue = Color(0xFF2979FF)
val InfectedGreen = Color(0xFF76FF03)

val TextPrimary = Color(0xFFF5F8FF)
val TextSecondary = Color(0xFFB0BDD4)
val TextMuted = Color(0xFF6B7A96)

val ClassSColor = Color(0xFFFF1744)
val ClassAColor = Color(0xFFE040FB)
val ClassBColor = Color(0xFFFF9100)
val ClassCColor = Color(0xFF00E5FF)
val ClassDColor = Color(0xFF00E676)

fun parseHexColorSafe(hex: String, fallback: Color = NeonCyan): Color =
    try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
