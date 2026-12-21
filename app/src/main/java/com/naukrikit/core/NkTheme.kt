package com.naukrikit.core

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** NaukriKit colours: strictly black and yellow #FFF800. Every screen takes its colours from here, never Color(0x…) in a screen. */
@Immutable
data class NkColors(
    val isLight: Boolean,
    val bg: Color, val card: Color, val inner: Color, val soft: Color,
    val text: Color, val muted: Color, val line: Color, val border: Color,
    /** icons, links, progress, selected outlines */
    val mark: Color, val onMark: Color,
    /** chosen answer, active chip */
    val selected: Color,
    /** dark block: score, profile, up next, previous papers (always white text) */
    val hero: Color,
    /** outline of a yellow button */
    val ctaEdge: Color,
    val success: Color, val danger: Color, val warning: Color, val warningFill: Color, val onStatus: Color,
) {
    val accent = Color(0xFFFFF800)
    val onAccent = Color(0xFF000000)
    val heroText = Color(0xFFFFFFFF)
    val heroSoft = Color(0xFFD6D6D6)
    val heroTrack = Color(0x40FFFFFF)
    val heroBorder = Color(0x59FFF800)
    /** pale yellow behind number tiles and pills */
    val tint = Color(0x38FFF800)
    val successTint = success.copy(alpha = 0.16f)
    val dangerTint = danger.copy(alpha = 0.14f)
    val warningTint = warning.copy(alpha = 0.18f)
}

val NkDark = NkColors(
    isLight = false,
    bg = Color(0xFF000000), card = Color(0xFF121212), inner = Color(0xFF1E1E1E), soft = Color(0xFF2C2C2C),
    text = Color(0xFFFFFFFF), muted = Color(0xFFB8B8B8), line = Color(0xFF707070), border = Color(0x66707070),
    mark = Color(0xFFFFF800), onMark = Color(0xFF000000), selected = Color(0xFF454300), hero = Color(0xFF1A1A1A), ctaEdge = Color(0x00000000),
    success = Color(0xFF4BDB62), danger = Color(0xFFFF7D7D), warning = Color(0xFFFFA03D), warningFill = Color(0xFFFFA03D), onStatus = Color(0xFF000000),
)

val NkLight = NkColors(
    isLight = true,
    bg = Color(0xFFF7F7F7), card = Color(0xFFFFFFFF), inner = Color(0xFFF7F7F7), soft = Color(0xFFE4E4E4),
    text = Color(0xFF000000), muted = Color(0xFF555555), line = Color(0xFF858585), border = Color(0x66858585),
    mark = Color(0xFF000000), onMark = Color(0xFFFFFFFF), selected = Color(0xFFFFF800), hero = Color(0xFF000000), ctaEdge = Color(0xFF000000),
    success = Color(0xFF08662A), danger = Color(0xFFBF0A1E), warning = Color(0xFF8A4300), warningFill = Color(0xFFF08A00), onStatus = Color(0xFFFFFFFF),
)

val LocalNk = staticCompositionLocalOf { NkDark }
