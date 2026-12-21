package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

private sealed class MathSegment {
    data class BlockMath(val latex: String) : MathSegment()
    data class TextLine(val text: String) : MathSegment()
}

/**
 * Native 60fps Hindi (Noto Sans Devanagari) + LaTeX math + Markdown renderer.
 * Renders $$...$$ inside recessed horizontally scrollable bordered boxes (#09112E / #F8FAFC),
 * and renders inline $...$, **bold**, and `code` with 1.65 line height so Hindi matras never clip.
 */
@Composable
fun MathText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    fontSizeSp: Float? = null,
    fontWeight: FontWeight = FontWeight.Normal
) {
    val nk = LocalNkColors.current
    val baseSp = fontSizeSp ?: LocalReadingBaseSp.current
    val textColor = color ?: nk.textPrimary

    val segments = remember(text) { parseSegments(text) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        segments.forEach { seg ->
            when (seg) {
                is MathSegment.BlockMath -> {
                    val formatted = remember(seg.latex) { formatLatexExpression(seg.latex) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(nk.recessed)
                            .border(1.dp, nk.border, RoundedCornerShape(10.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = formatted,
                            color = if (nk.isDark) NkGold else Color(0xFF1D4ED8),
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (baseSp + 0.5f).sp,
                            lineHeight = ((baseSp + 0.5f) * 1.55f).sp
                        )
                    }
                }
                is MathSegment.TextLine -> {
                    if (seg.text.isNotBlank()) {
                        val annotated = remember(seg.text, nk.isDark) {
                            buildInlineAnnotatedString(
                                line = seg.text,
                                mathColor = if (nk.isDark) NkGold else Color(0xFFB45309),
                                codeBg = nk.recessed,
                                codeColor = if (nk.isDark) NkInfoBlueSoft else Color(0xFF1D4ED8)
                            )
                        }
                        Text(
                            text = annotated,
                            color = textColor,
                            fontFamily = DevanagariFontFamily,
                            fontWeight = fontWeight,
                            fontSize = baseSp.sp,
                            lineHeight = (baseSp * 1.65f).sp
                        )
                    }
                }
            }
        }
    }
}

private fun parseSegments(raw: String): List<MathSegment> {
    val out = mutableListOf<MathSegment>()
    val blockRegex = Regex("""\$\$([\s\S]*?)\$\$""")
    var lastIndex = 0
    blockRegex.findAll(raw).forEach { match ->
        if (match.range.first > lastIndex) {
            val before = raw.substring(lastIndex, match.range.first)
            before.split("\n").forEach { line ->
                if (line.isNotBlank()) out.add(MathSegment.TextLine(line.trim()))
            }
        }
        out.add(MathSegment.BlockMath(match.groupValues[1].trim()))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        raw.substring(lastIndex).split("\n").forEach { line ->
            if (line.isNotBlank()) out.add(MathSegment.TextLine(line.trim()))
        }
    }
    return out
}

private fun buildInlineAnnotatedString(
    line: String,
    mathColor: Color,
    codeBg: Color,
    codeColor: Color
): AnnotatedString {
    val tokenRegex = Regex("""(\$([^$]+)\$|\*\*([^*]+)\*\*|`([^`]+)`)""")
    return buildAnnotatedString {
        var cursor = 0
        tokenRegex.findAll(line).forEach { m ->
            if (m.range.first > cursor) {
                append(line.substring(cursor, m.range.first))
            }
            val inlineMath = m.groupValues[2]
            val boldText = m.groupValues[3]
            val codeText = m.groupValues[4]
            when {
                inlineMath.isNotEmpty() -> {
                    withStyle(
                        SpanStyle(
                            color = mathColor,
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = FontStyle.Normal
                        )
                    ) {
                        append(formatLatexExpression(inlineMath))
                    }
                }
                boldText.isNotEmpty() -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(boldText)
                    }
                }
                codeText.isNotEmpty() -> {
                    withStyle(
                        SpanStyle(
                            background = codeBg,
                            color = codeColor,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append(" $codeText ")
                    }
                }
            }
            cursor = m.range.last + 1
        }
        if (cursor < line.length) {
            append(line.substring(cursor))
        }
    }
}

fun formatLatexExpression(latex: String): String {
    var s = latex.trim()
    // Strip \begin{array}...\end{array} gracefully into readable rows
    s = s.replace(Regex("""\\begin\{array\}\{[^}]*\}"""), "")
        .replace("\\end{array}", "")
        .replace("\\\\", "  |  ")
        .replace("&", " ")

    // Convert \text{...}
    s = s.replace(Regex("""\\text\{([^}]*)\}""")) { it.groupValues[1] }

    // Convert \frac{a}{b} iteratively for nested fractions
    val fracRegex = Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}""")
    repeat(3) {
        s = s.replace(fracRegex) { "(${it.groupValues[1]} / ${it.groupValues[2]})" }
    }

    // Convert \sqrt{x}
    s = s.replace(Regex("""\\sqrt\{([^{}]+)\}""")) { "√(${it.groupValues[1]})" }

    // Standard math symbols
    val replacements = listOf(
        "\\left(" to "(",
        "\\right)" to ")",
        "\\left[" to "[",
        "\\right]" to "]",
        "\\times" to "×",
        "\\cdot" to "·",
        "\\div" to "÷",
        "\\pm" to "±",
        "\\implies" to "⇒",
        "\\Rightarrow" to "⇒",
        "\\rightarrow" to "→",
        "\\leftrightarrow" to "↔",
        "\\Omega" to "Ω",
        "\\sum" to "∑",
        "\\le" to "≤",
        "\\ge" to "≥",
        "\\neq" to "≠",
        "\\approx" to "≈",
        "\\%" to "%",
        "\\;" to " ",
        "\\," to " ",
        "\\quad" to "  "
    )
    replacements.forEach { (k, v) -> s = s.replace(k, v) }

    // Superscripts & Subscripts
    s = s.replace("^2", "²")
        .replace("^3", "³")
        .replace("^1", "¹")
        .replace("^n", "ⁿ")
        .replace("_1", "₁")
        .replace("_2", "₂")
        .replace("_A", "ₐ")
        .replace("_B", "ᵦ")
        .replace("_i", "ᵢ")
        .replace("{", "")
        .replace("}", "")

    return s.replace(Regex("""\s+"""), " ").trim()
}
