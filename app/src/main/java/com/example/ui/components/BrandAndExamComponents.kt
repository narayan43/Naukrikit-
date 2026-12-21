package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CatalogExam
import com.example.model.LogoKey
import com.example.ui.theme.*

enum class ExamBadgeSize(val logoDp: Dp, val fontSizeSp: Float) {
    SM(36.dp, 13f),
    MD(44.dp, 15f),
    LG(56.dp, 18f)
}

@Composable
fun NaukriKitLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val nk = LocalNkColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 30.dp else 34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(NkOrangeStart, NkGold))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.School,
                contentDescription = "NaukriKit Emblem",
                tint = Color(0xFF060B24),
                modifier = Modifier.size(if (compact) 18.dp else 21.dp)
            )
            Icon(
                imageVector = Icons.Filled.TrendingUp,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(11.dp)
            )
        }
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = nk.textPrimary, fontWeight = FontWeight.ExtraBold)) {
                    append("NAUKRI")
                }
                withStyle(SpanStyle(color = NkOrangeStart, fontWeight = FontWeight.ExtraBold)) {
                    append("KIT")
                }
            },
            fontFamily = InterFontFamily,
            fontSize = if (compact) 17.sp else 19.sp,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun ExamLogo(
    logoKey: LogoKey,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val (icon, bgTint, borderCol, iconTint) = when (logoKey) {
        LogoKey.RAILWAY -> Quad(Icons.Filled.Train, Color(0x331D4ED8), Color(0x801D4ED8), Color(0xFF60A5FA))
        LogoKey.SSC -> Quad(Icons.Filled.EmojiEvents, Color(0x33FF7A00), Color(0x80FF7A00), Color(0xFFFF7A00))
        LogoKey.UP_POLICE -> Quad(Icons.Filled.Shield, Color(0x33F43F5E), Color(0x80F43F5E), Color(0xFFFDA4AF))
        LogoKey.RPF -> Quad(Icons.Filled.LocalPolice, Color(0x333B82F6), Color(0x803B82F6), Color(0xFF93C5FD))
        LogoKey.DELHI_POLICE -> Quad(Icons.Filled.Security, Color(0x330EA5E9), Color(0x800EA5E9), Color(0xFF7DD3FC))
        LogoKey.UPSSSC -> Quad(Icons.Filled.AccountBalance, Color(0x3310B981), Color(0x8010B981), Color(0xFF6EE7B7))
        LogoKey.DEFAULT -> Quad(Icons.Filled.WorkspacePremium, Color(0x33FF7A00), Color(0x66FF7A00), NkGold)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF09112E))
            .background(bgTint)
            .border(1.2.dp, borderCol, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "${logoKey.raw} exam emblem",
            tint = iconTint,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun ExamBadge(
    exam: CatalogExam,
    size: ExamBadgeSize = ExamBadgeSize.MD,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    textColor: Color? = null
) {
    val nk = LocalNkColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExamLogo(logoKey = exam.logoKey, size = size.logoDp)
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = exam.name,
                color = textColor ?: nk.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = size.fontSizeSp.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = nk.textMuted,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OrangeGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    val brush = if (enabled) OrangeGradient else Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(
                text = text,
                color = Color.White, // Preserved even in Light Mode
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BlueGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    val brush = if (enabled) BlueGradient else Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(
                text = text,
                color = Color.White, // Preserved even in Light Mode
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NkCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    borderColor: Color? = null,
    cornerRadius: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val nk = LocalNkColors.current
    val bg = if (elevated) nk.surfaceElevated else nk.surface
    val stroke = BorderStroke(1.dp, borderColor ?: nk.border)
    Surface(
        modifier = modifier
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(cornerRadius)).clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(cornerRadius),
        color = bg,
        border = stroke
    ) {
        Column(content = content)
    }
}
