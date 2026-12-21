package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DISet
import com.example.ui.theme.*
import kotlin.math.ceil

@Composable
fun DIChartCard(
    diSet: DISet,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val nk = LocalNkColors.current
    val maxVal = diSet.data
        .flatMap { it.values.values }
        .maxOrNull()
        ?.let { ceil(it / 20f) * 20f }
        ?.coerceAtLeast(20f) ?: 100f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(nk.recessed)
            .border(1.dp, nk.border, RoundedCornerShape(14.dp))
            .padding(if (compact) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        Text(
            text = diSet.titleHindi,
            color = NkGold,
            fontFamily = DevanagariFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 13.sp else 14.sp
        )
        Text(
            text = diSet.passageHindi,
            color = nk.textSecondary,
            fontFamily = DevanagariFontFamily,
            fontSize = if (compact) 12.sp else 13.sp,
            lineHeight = if (compact) 19.sp else 21.sp
        )

        // Chart title + Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = diSet.chartTitle,
                color = nk.textMuted,
                fontFamily = DevanagariFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                diSet.series.forEach { s ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(s.colorHex))
                        )
                        Text(
                            text = s.name,
                            color = nk.textSecondary,
                            fontFamily = DevanagariFontFamily,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Native Canvas Multi-Series Grouped BarChart
        val gridColor = nk.border
        val labelArgb = nk.textMuted.toArgb()
        val valArgb = nk.textPrimary.toArgb()

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 140.dp else 175.dp)
        ) {
            val leftPad = 34.dp.toPx()
            val bottomPad = 24.dp.toPx()
            val topPad = 18.dp.toPx()
            val chartWidth = size.width - leftPad - 8.dp.toPx()
            val chartHeight = size.height - bottomPad - topPad

            val paintLabel = android.graphics.Paint().apply {
                color = labelArgb
                textSize = 10.sp.toPx()
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.RIGHT
            }
            val paintX = android.graphics.Paint().apply {
                color = labelArgb
                textSize = 10.sp.toPx()
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val paintVal = android.graphics.Paint().apply {
                color = valArgb
                textSize = 9.sp.toPx()
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
            }

            // Horizontal gridlines (4 steps)
            val steps = 4
            for (i in 0..steps) {
                val frac = i.toFloat() / steps
                val y = topPad + chartHeight * (1f - frac)
                drawLine(
                    color = gridColor.copy(alpha = 0.6f),
                    start = Offset(leftPad, y),
                    end = Offset(size.width - 4.dp.toPx(), y),
                    strokeWidth = 1.dp.toPx()
                )
                val yVal = (maxVal * frac).toInt().toString()
                drawContext.canvas.nativeCanvas.drawText(
                    yVal,
                    leftPad - 6.dp.toPx(),
                    y + 4.dp.toPx(),
                    paintLabel
                )
            }

            val groupCount = diSet.data.size.coerceAtLeast(1)
            val groupSlot = chartWidth / groupCount
            val seriesCount = diSet.series.size.coerceAtLeast(1)
            val barSpacing = 4.dp.toPx()
            val groupPadding = groupSlot * 0.16f
            val barWidth = ((groupSlot - groupPadding * 2 - barSpacing * (seriesCount - 1)) / seriesCount)
                .coerceAtLeast(6.dp.toPx())

            diSet.data.forEachIndexed { gIdx, dp ->
                val groupLeft = leftPad + gIdx * groupSlot + groupPadding
                diSet.series.forEachIndexed { sIdx, ser ->
                    val v = dp.values[ser.key] ?: 0f
                    val h = (v / maxVal) * chartHeight
                    val barLeft = groupLeft + sIdx * (barWidth + barSpacing)
                    val barTop = topPad + chartHeight - h
                    drawRoundRect(
                        color = Color(ser.colorHex),
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        v.toInt().toString(),
                        barLeft + barWidth / 2f,
                        barTop - 4.dp.toPx(),
                        paintVal
                    )
                }
                val centerX = leftPad + gIdx * groupSlot + groupSlot / 2f
                drawContext.canvas.nativeCanvas.drawText(
                    dp.year,
                    centerX,
                    topPad + chartHeight + 16.dp.toPx(),
                    paintX
                )
            }
        }
    }
}
