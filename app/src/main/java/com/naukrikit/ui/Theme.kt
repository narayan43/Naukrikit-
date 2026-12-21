package com.naukrikit.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.naukrikit.core.LocalNk
import com.naukrikit.core.NkColors
import com.naukrikit.core.NkDark
import com.naukrikit.core.NkLight
import com.naukrikit.core.Settings
import com.naukrikit.data.StudentRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The app language: "en" or "hi". */
val LocalLang = staticCompositionLocalOf { "en" }
/** Text size setting: 1 = medium. */
val LocalScale = staticCompositionLocalOf { 1f }
val LocalStudent = staticCompositionLocalOf<StudentRepository> { error("No student data yet") }

@Composable
@ReadOnlyComposable
fun tr(en: String, hi: String): String = if (LocalLang.current == "hi") hi else en

val nk: NkColors
    @Composable @ReadOnlyComposable get() = LocalNk.current

val lang: String
    @Composable @ReadOnlyComposable get() = LocalLang.current

/** The Hindi or the English name; English when the Hindi one is empty. */
fun nameIn(lang: String, en: String, hi: String): String = if (lang == "hi") hi.ifEmpty { en } else en.ifEmpty { hi }

fun isLight(theme: String, systemDark: Boolean): Boolean = theme == "light" || (theme == "system" && !systemDark)

@Composable
fun NkTheme(settings: Settings, content: @Composable () -> Unit) {
    val light = isLight(settings.theme, isSystemInDarkTheme())
    val c = if (light) NkLight else NkDark
    val scheme = darkColorScheme(
        primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.selected, onPrimaryContainer = c.text,
        secondary = c.mark, onSecondary = c.onMark, secondaryContainer = c.selected, onSecondaryContainer = c.text,
        tertiary = c.mark, onTertiary = c.onMark, tertiaryContainer = c.selected, onTertiaryContainer = c.text,
        background = c.bg, onBackground = c.text, surface = c.card, onSurface = c.text, surfaceVariant = c.inner, onSurfaceVariant = c.muted,
        surfaceTint = Color.Transparent, inverseSurface = c.text, inverseOnSurface = c.bg, inversePrimary = c.mark,
        error = c.danger, onError = c.onStatus, outline = c.line, outlineVariant = c.border,
        surfaceBright = c.card, surfaceDim = c.card, surfaceContainer = c.card, surfaceContainerHigh = c.card,
        surfaceContainerHighest = c.card, surfaceContainerLow = c.card, surfaceContainerLowest = c.card,
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val bars = WindowCompat.getInsetsController(window, view)
                bars.isAppearanceLightStatusBars = light
                bars.isAppearanceLightNavigationBars = light
            }
        }
    }
    val scale = when (settings.font) { "small" -> 14f / 16f; "large" -> 18f / 16f; else -> 1f }
    CompositionLocalProvider(LocalNk provides c, LocalLang provides settings.lang, LocalScale provides scale) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** All plain text of the app. size is for the medium text setting. */
@Composable
fun Txt(
    text: String, modifier: Modifier = Modifier, size: Int = 16, weight: FontWeight = FontWeight.Normal, color: Color = nk.text,
    align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE,
) {
    val sp = size * LocalScale.current
    Text(
        text, modifier, color = color, fontSize = sp.sp, lineHeight = (sp * 1.5f).sp, fontWeight = weight, textAlign = align,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

private fun locale(lang: String): Locale = if (lang == "hi") Locale("hi", "IN") else Locale.ENGLISH

/** pattern as in DateTimeFormatter: "d MMM yyyy" → 1 Feb 2023 */
fun fmtDay(day: LocalDate, pattern: String, lang: String): String = day.format(DateTimeFormatter.ofPattern(pattern, locale(lang)))
fun fmtMoment(at: LocalDateTime, pattern: String, lang: String): String = at.format(DateTimeFormatter.ofPattern(pattern, locale(lang)))

/** "2023-02-01" → "1 Feb 2023". Text that is not a date stays as it is. */
fun fmtIsoDay(iso: String, lang: String): String = try { fmtDay(LocalDate.parse(iso), "d MMM yyyy", lang) } catch (e: java.time.DateTimeException) { iso }
