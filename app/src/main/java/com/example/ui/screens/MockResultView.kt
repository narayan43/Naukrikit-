package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ContentService
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class SubjectBreakdownRow(
    val subject: Subject,
    val attempted: Int,
    val correct: Int,
    val wrong: Int,
    val skipped: Int,
    val marks: Double,
    val timeSec: Int,
    val accuracy: Int
)

@Composable
fun MockResultView(
    exam: CatalogExam,
    payload: TestAttemptPayload,
    orderedQuestions: List<StrippedQuestion>,
    solutions: Map<String, QuestionSolution>,
    priorExamAttempts: List<TestAttemptPayload>,
    onNewMockTest: () -> Unit,
    onRetakeMissed: (List<String>) -> Unit,
    onOpenNotes: (String, Int) -> Unit,
    onReport: (String) -> Unit
) {
    val nk = LocalNkColors.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf("summary") } // "summary" | "analysis" | "solutions"
    var solutionFilter by remember { mutableStateOf("all") } // "all" | "wrong" | "skipped" | "marked"
    val solListState = rememberLazyListState()

    val correctCount = payload.answersJson.values.count { it.isCorrect }
    val wrongCount = payload.answersJson.values.count { it.selectedOption != null && !it.isCorrect }
    val skippedCount = payload.answersJson.values.count { it.selectedOption == null }
    val markedCount = payload.answersJson.values.count { it.markedForReview }
    val pctScore = if (payload.maxScore > 0) ((payload.score / payload.maxScore) * 100.0).roundToInt() else 0
    val avgTimePerQ = if (orderedQuestions.isNotEmpty()) (payload.totalTimeSeconds.toDouble() / orderedQuestions.size).roundToInt() else 0

    // Delta vs previous test
    val prevTest = priorExamAttempts.firstOrNull { it.id != payload.id }
    val prevAvg = prevTest?.let {
        if (it.answersJson.isNotEmpty()) (it.totalTimeSeconds.toDouble() / it.answersJson.size).roundToInt() else null
    }
    val deltaAvg = if (prevAvg != null) avgTimePerQ - prevAvg else null

    val subjectRows = remember(orderedQuestions, payload) {
        val grouped = orderedQuestions.groupBy { ContentService.getSubjectByChapterId(it.chapterId)?.id ?: "sub_maths" }
        grouped.mapNotNull { (subId, qs) ->
            val sub = ContentService.getSubjects().firstOrNull { it.id == subId } ?: return@mapNotNull null
            var att = 0; var cor = 0; var wrg = 0; var skp = 0; var tSec = 0
            qs.forEach { q ->
                val rec = payload.answersJson[q.id]
                tSec += rec?.timeTakenSeconds ?: 0
                if (rec?.selectedOption == null) skp++ else {
                    att++
                    if (rec.isCorrect) cor++ else wrg++
                }
            }
            val marks = ((cor * exam.positiveMarks - wrg * exam.negativeMarks) * 100.0).roundToInt() / 100.0
            val acc = if (att > 0) ((cor.toDouble() / att) * 100.0).roundToInt() else 0
            SubjectBreakdownRow(sub, att, cor, wrg, skp, marks, tSec, acc)
        }
    }
    val weakestSubId = subjectRows.minByOrNull { it.accuracy }?.subject?.id

    val topTimeSinks = remember(orderedQuestions, payload) {
        orderedQuestions.mapIndexed { idx, q ->
            Triple(idx, q, payload.answersJson[q.id]?.timeTakenSeconds ?: 0)
        }.sortedByDescending { it.third }.take(5)
    }

    val missedIds = remember(orderedQuestions, payload) {
        orderedQuestions.filter { q ->
            val rec = payload.answersJson[q.id]
            rec == null || rec.selectedOption == null || !rec.isCorrect
        }.map { it.id }
    }

    val filteredSolutions = remember(orderedQuestions, payload, solutionFilter) {
        orderedQuestions.mapIndexed { idx, q -> idx to q }.filter { (_, q) ->
            val rec = payload.answersJson[q.id]
            when (solutionFilter) {
                "wrong" -> rec?.selectedOption != null && !rec.isCorrect
                "skipped" -> rec?.selectedOption == null
                "marked" -> rec?.markedForReview == true
                else -> true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg)
    ) {
        // Result Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(nk.surface)
                .border(1.dp, nk.border)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ExamBadge(exam = exam, size = ExamBadgeSize.SM, subtitle = payload.title, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(OrangeGradient)
                        .clickable(onClick = onNewMockTest)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text("नया मॉक टेस्ट दें", color = Color.White, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }

            // 3-Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(nk.recessed)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("summary" to "Summary", "analysis" to "Analysis", "solutions" to "Solutions").forEach { (id, label) ->
                    val active = activeTab == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) NkOrangeStart else Color.Transparent)
                            .clickable { activeTab = id }
                            .padding(vertical = 9.dp)
                            .testTag("result_tab_$id"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (active) Color.White else nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        when (activeTab) {
            "summary" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        val mm = payload.totalTimeSeconds / 60
                        val ss = payload.totalTimeSeconds % 60
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ResultKpiCard("Final Score", "${payload.score} / ${payload.maxScore.toInt()}", "$pctScore%", NkOrangeStart, Modifier.weight(1f))
                                ResultKpiCard("Accuracy", "${payload.accuracy}%", "C:$correctCount • W:$wrongCount • S:$skippedCount", NkEmerald, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ResultKpiCard("Total Time", String.format("%02d:%02d", mm, ss), "${orderedQuestions.size} Questions", NkInfoBlue, Modifier.weight(1f))
                                val deltaText = if (deltaAvg != null) "${if (deltaAvg >= 0) "+" else ""}${deltaAvg}s vs last" else "Baseline speed"
                                ResultKpiCard("Avg Time / Q", "${avgTimePerQ}s", deltaText, NkGold, Modifier.weight(1f))
                            }
                        }
                    }

                    if (priorExamAttempts.size > 1) {
                        item {
                            NkCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Score History Trend", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    val points = priorExamAttempts.reversed().takeLast(6).map { it.score.toFloat() }
                                    ScoreLineChart(values = points)
                                }
                            }
                        }
                    }
                }
            }

            "analysis" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Subject-Wise Breakdown Table
                    item {
                        NkCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Subject-Wise Breakdown", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(nk.recessed)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            TableCell("Subject", 110.dp, nk.textMuted, true)
                                            TableCell("Att", 34.dp, nk.textMuted, true)
                                            TableCell("Corr", 36.dp, nk.textMuted, true)
                                            TableCell("Wrg", 36.dp, nk.textMuted, true)
                                            TableCell("Skip", 36.dp, nk.textMuted, true)
                                            TableCell("Marks", 46.dp, nk.textMuted, true)
                                            TableCell("Time", 44.dp, nk.textMuted, true)
                                        }
                                        subjectRows.forEach { r ->
                                            val isWeakest = r.subject.id == weakestSubId
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isWeakest) NkRose.copy(alpha = 0.12f) else Color.Transparent)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.width(110.dp)) {
                                                    Text(r.subject.nameEnglish, color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                                                    if (isWeakest) {
                                                        Text("Weakest", color = NkRose, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                                    }
                                                }
                                                TableCell("${r.attempted}", 34.dp, nk.textSecondary)
                                                TableCell("${r.correct}", 36.dp, NkEmerald)
                                                TableCell("${r.wrong}", 36.dp, NkRose)
                                                TableCell("${r.skipped}", 36.dp, nk.textMuted)
                                                TableCell("${r.marks}", 46.dp, NkGold, true)
                                                TableCell("${r.timeSec}s", 44.dp, NkInfoBlue)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Subject Accuracy BarChart
                    item {
                        NkCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Subject Accuracy (%)", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                AccuracyBarChart(
                                    bars = subjectRows.map { Triple(it.subject.nameEnglish.take(8), it.accuracy.toFloat(), Color(it.subject.colorHex)) }
                                )
                            }
                        }
                    }

                    // Top 5 Time Sink Questions
                    item {
                        NkCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Top 5 \"Time Sink\" Questions", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                topTimeSinks.forEach { (origIdx, q, secs) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(nk.recessed)
                                            .border(1.dp, nk.border, RoundedCornerShape(10.dp))
                                            .clickable {
                                                solutionFilter = "all"
                                                activeTab = "solutions"
                                                scope.launch { solListState.animateScrollToItem(origIdx + 1) }
                                            }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text("Q.${origIdx + 1} • ${q.questionType}", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(q.questionHindi.take(65) + "...", color = nk.textMuted, fontFamily = DevanagariFontFamily, fontSize = 11.sp, maxLines = 1)
                                        }
                                        Text("${secs}s", color = NkRose, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "solutions" -> {
                LazyColumn(
                    state = solListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "all" to "All (${orderedQuestions.size})",
                                    "wrong" to "Wrong ($wrongCount)",
                                    "skipped" to "Skipped ($skippedCount)",
                                    "marked" to "Marked ($markedCount)"
                                ).forEach { (id, label) ->
                                    val active = solutionFilter == id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (active) NkOrangeStart else nk.surface)
                                            .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(9.dp))
                                            .clickable { solutionFilter = id }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(label, color = if (active) Color.White else nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }

                            if (missedIds.isNotEmpty()) {
                                OrangeGradientButton(
                                    text = "Retake Wrong & Skipped Questions (${missedIds.size})",
                                    onClick = { onRetakeMissed(missedIds) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "retake_missed_btn"
                                )
                            }
                        }
                    }

                    itemsIndexed(filteredSolutions, key = { _, pair -> pair.second.id }) { _, (origIdx, q) ->
                        val rec = payload.answersJson[q.id]
                        val sol = solutions[q.id]
                        val statusLabel = when {
                            rec?.selectedOption == null -> "Skipped"
                            rec.isCorrect -> "Correct"
                            else -> "Marked: ${rec.selectedOption.raw.uppercase()}"
                        }
                        val statusColor = when {
                            rec?.selectedOption == null -> NkAmber
                            rec.isCorrect -> NkEmerald
                            else -> NkRose
                        }

                        NkCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Q.${origIdx + 1} • ${rec?.timeTakenSeconds ?: 0}s", color = nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(statusColor.copy(alpha = 0.18f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(statusLabel, color = statusColor, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }

                                MathText(text = q.questionHindi, fontWeight = FontWeight.Medium)

                                if (sol != null) {
                                    val correctVal = q.options[sol.correctAnswer].orEmpty()
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(NkEmerald.copy(alpha = 0.14f))
                                            .border(1.dp, NkEmerald.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                            .padding(10.dp)
                                    ) {
                                        MathText(text = "**सही उत्तर (${sol.correctAnswer.raw.uppercase()}):** $correctVal", color = nk.emeraldText)
                                    }
                                    MathText(text = sol.solutionHindi, color = nk.textSecondary)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(NkBlueStart.copy(alpha = 0.16f))
                                            .clickable { onOpenNotes(q.chapterId, q.notePageNumber) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Filled.MenuBook, contentDescription = null, tint = NkInfoBlue, modifier = Modifier.size(14.dp))
                                            Text("View Study Note", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(NkRose.copy(alpha = 0.14f))
                                            .clickable { onReport(q.id) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Filled.Flag, contentDescription = null, tint = NkRose, modifier = Modifier.size(14.dp))
                                            Text("Report", color = NkRose, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultKpiCard(title: String, value: String, sub: String, accent: Color, modifier: Modifier = Modifier) {
    val nk = LocalNkColors.current
    NkCard(modifier = modifier, borderColor = accent.copy(alpha = 0.45f)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = accent, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(sub, color = nk.textSecondary, fontFamily = InterFontFamily, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TableCell(text: String, width: androidx.compose.ui.unit.Dp, color: Color, bold: Boolean = false) {
    Text(
        text = text,
        color = color,
        fontFamily = InterFontFamily,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontSize = 12.sp,
        modifier = Modifier.width(width),
        maxLines = 1
    )
}

@Composable
fun AccuracyBarChart(
    bars: List<Triple<String, Float, Color>>,
    modifier: Modifier = Modifier
) {
    val nk = LocalNkColors.current
    val gridColor = nk.border
    val labelArgb = nk.textMuted.toArgb()
    val valArgb = nk.textPrimary.toArgb()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(155.dp)
    ) {
        if (bars.isEmpty()) return@Canvas
        val topPad = 20.dp.toPx()
        val bottomPad = 24.dp.toPx()
        val chartH = size.height - topPad - bottomPad
        val slot = size.width / bars.size
        val barW = (slot * 0.48f).coerceAtMost(44.dp.toPx())

        val paintLbl = android.graphics.Paint().apply {
            color = labelArgb; textSize = 10.sp.toPx(); isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER
        }
        val paintVal = android.graphics.Paint().apply {
            color = valArgb; textSize = 10.sp.toPx(); isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER
        }

        drawLine(gridColor, Offset(0f, topPad + chartH), Offset(size.width, topPad + chartH), 1.dp.toPx())

        bars.forEachIndexed { idx, (label, pct, col) ->
            val clamped = pct.coerceIn(0f, 100f)
            val h = (clamped / 100f) * chartH
            val cx = idx * slot + slot / 2f
            drawRoundRect(
                color = col,
                topLeft = Offset(cx - barW / 2f, topPad + chartH - h),
                size = Size(barW, h.coerceAtLeast(3.dp.toPx())),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawContext.canvas.nativeCanvas.drawText("${clamped.roundToInt()}%", cx, topPad + chartH - h - 5.dp.toPx(), paintVal)
            drawContext.canvas.nativeCanvas.drawText(label, cx, topPad + chartH + 16.dp.toPx(), paintLbl)
        }
    }
}

@Composable
private fun ScoreLineChart(values: List<Float>) {
    val nk = LocalNkColors.current
    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
        if (values.size < 2) return@Canvas
        val maxV = (values.maxOrNull() ?: 10f).coerceAtLeast(1f)
        val minV = (values.minOrNull() ?: 0f).coerceAtMost(0f)
        val range = (maxV - minV).coerceAtLeast(1f)
        val pad = 16.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2

        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = pad + (idx.toFloat() / (values.lastIndex)) * w
            val y = pad + h * (1f - (v - minV) / range)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(NkOrangeStart, radius = 4.5.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path, color = NkOrangeStart, style = Stroke(width = 2.5.dp.toPx()))
        drawLine(nk.border, Offset(pad, pad + h), Offset(pad + w, pad + h), 1.dp.toPx())
    }
}
