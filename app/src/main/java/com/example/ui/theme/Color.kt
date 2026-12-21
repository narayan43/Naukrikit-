package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Brand Accents (constant across dark & light modes)
val NkOrangeStart = Color(0xFFFF7A00)
val NkOrangeEnd = Color(0xFFEA580C)
val NkBlueStart = Color(0xFF2563EB)
val NkBlueEnd = Color(0xFF1D4ED8)
val NkGold = Color(0xFFFBBF24)

// Semantic Status Colors
val NkEmerald = Color(0xFF10B981)
val NkEmeraldDark = Color(0xFF059669)
val NkEmeraldText = Color(0xFF6EE7B7)
val NkEmeraldLightText = Color(0xFF047857)

val NkRose = Color(0xFFF43F5E)
val NkRoseDark = Color(0xFFE11D48)
val NkRoseText = Color(0xFFFDA4AF)
val NkRoseLightText = Color(0xFFBE123C)

val NkAmber = Color(0xFFF59E0B)
val NkAmberText = Color(0xFFFCD34D)

val NkPurple = Color(0xFF9333EA)
val NkPurpleBorder = Color(0xFFC084FC)
val NkPurpleTint = Color(0x40A855F7)

val NkInfoBlue = Color(0xFF60A5FA)
val NkInfoBlueSoft = Color(0xFF93C5FD)

val OrangeGradient = Brush.horizontalGradient(listOf(NkOrangeStart, NkOrangeEnd))
val BlueGradient = Brush.horizontalGradient(listOf(NkBlueStart, NkBlueEnd))

@Immutable
data class NaukriKitColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val recessed: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val orange: Color = NkOrangeStart,
    val orangeEnd: Color = NkOrangeEnd,
    val blue: Color = NkBlueStart,
    val blueEnd: Color = NkBlueEnd,
    val gold: Color = NkGold,
    val emerald: Color = NkEmerald,
    val emeraldText: Color,
    val rose: Color = NkRose,
    val roseText: Color,
    val amber: Color = NkAmber,
    val purple: Color = NkPurple,
    val navBarBg: Color
)

val DarkNaukriKitColors = NaukriKitColors(
    isDark = true,
    bg = Color(0xFF060B24),
    surface = Color(0xFF101A3B),
    surfaceElevated = Color(0xFF14224A),
    recessed = Color(0xFF09112E),
    border = Color(0xFF1E2D5A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    emeraldText = NkEmeraldText,
    roseText = NkRoseText,
    navBarBg = Color(0xF2060B24)
)

val LightNaukriKitColors = NaukriKitColors(
    isDark = false,
    bg = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE2E8F0),
    recessed = Color(0xFFF8FAFC),
    border = Color(0xFFCBD5E1),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    emeraldText = NkEmeraldLightText,
    roseText = NkRoseLightText,
    navBarBg = Color(0xF5FFFFFF)
)
