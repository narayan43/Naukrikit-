package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogData
import com.example.data.ContentService
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NavRoute
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    state: NaukriKitUiState,
    onNavigate: (NavRoute) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    var selectedExamId by remember { mutableStateOf<String?>(null) } // null = All Exams

    val scopedExamQuestionIds = remember(selectedExamId) {
        if (selectedExamId == null) null
        else ContentService.getQuestionsForExam(selectedExamId!!).map { it.id }.toSet()
    }

    val scopedAttempts = remember(state.attempts, scopedExamQuestionIds) {
        if (scopedExamQuestionIds == null) state.attempts
        else state.attempts.filter { it.questionId in scopedExamQuestionIds }
    }

    val scopedTestAttempts = remember(state.testAttempts, selectedExamId) {
        if (selectedExamId == null) state.testAttempts
        else state.testAttempts.filter { it.examId == selectedExamId }
    }

    val totalAtt = scopedAttempts.size
    val overallAcc = if (totalAtt > 0) ((scopedAttempts.count { it.isCorrect }.toDouble() / totalAtt) * 100.0).roundToInt() else 0
    val avgTime = if (totalAtt > 0) scopedAttempts.map { it.timeTakenSeconds }.average().roundToInt() else 0

    // Subject accuracy bars
    val qToChapter = remember { CatalogData.masterQuestions.associate { it.id to it.chapterId } }
    val subjectBars = remember(scopedAttempts) {
        ContentService.getSubjects().map { sub ->
            val chIds = ContentService.getChaptersForSubject(sub.id).map { it.id }.toSet()
            val subAtt = scopedAttempts.filter { qToChapter[it.questionId] in chIds }
            val acc = if (subAtt.isNotEmpty()) ((subAtt.count { it.isCorrect }.toDouble() / subAtt.size) * 100.0).toFloat() else 0f
            Triple(sub.nameEnglish.take(8), acc, Color(sub.colorHex))
        }
    }

    // Chapter breakdown
    val chapterBreakdown = remember(scopedAttempts) {
        scopedAttempts.groupBy { qToChapter[it.questionId] ?: "" }
            .filterKeys { it.isNotEmpty() }
            .mapNotNull { (chId, list) ->
                val ch = ContentService.getChapterById(chId) ?: return@mapNotNull null
                val acc = ((list.count { it.isCorrect }.toDouble() / list.size) * 100.0).roundToInt()
                Triple(ch, list.size, acc)
            }
            .sortedBy { it.third }
    }

    // Speed vs Accuracy trend (chunked into up to 6 buckets)
    val trendBuckets = remember(scopedAttempts) {
        if (scopedAttempts.isEmpty()) emptyList()
        else {
            val chunkSize = (scopedAttempts.size / 6).coerceAtLeast(1)
            scopedAttempts.chunked(chunkSize).takeLast(6).map { chunk ->
                val acc = ((chunk.count { it.isCorrect }.toDouble() / chunk.size) * 100.0).toFloat()
                val avgT = chunk.map { it.timeTakenSeconds }.average().toFloat()
                acc to avgT
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Performance Analysis", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text("सटीकता, प्रतिक्रिया समय और अध्याय-वार प्रदर्शन विश्लेषण", color = nk.textMuted, fontFamily = DevanagariFontFamily, fontSize = 13.sp)
            }
        }

        // Top Filter Bar: All Exams + myExams
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allActive = selectedExamId == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (allActive) NkOrangeStart else nk.surface)
                        .border(1.dp, if (allActive) NkOrangeStart else nk.border, RoundedCornerShape(12.dp))
                        .clickable { selectedExamId = null }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text("All Exams", color = if (allActive) Color.White else nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                state.myExams.forEach { exam ->
                    val active = selectedExamId == exam.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) nk.surfaceElevated else nk.surface)
                            .border(1.5.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(12.dp))
                            .clickable { selectedExamId = exam.id }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        ExamBadge(exam = exam, size = ExamBadgeSize.SM)
                    }
                }
            }
        }

        // 4 KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsKpiTile("Total Attempted", "$totalAtt", NkInfoBlue, Modifier.weight(1f))
                    AnalyticsKpiTile("Overall Accuracy", "$overallAcc%", NkEmerald, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsKpiTile("Avg Reaction Time", "${avgTime}s", NkGold, Modifier.weight(1f))
                    AnalyticsKpiTile("Tests Completed", "${scopedTestAttempts.size}", NkOrangeStart, Modifier.weight(1f))
                }
            }
        }

        if (totalAtt == 0 && scopedTestAttempts.isEmpty()) {
            item {
                EmptyState(
                    title = "No analysis data yet",
                    subtitle = "अपना पहला मॉक टेस्ट या प्रैक्टिस सेट हल करें — यहाँ तुरंत ग्राफ़ और सटीकता रिपोर्ट दिखेगी।",
                    actionLabel = "Start Practice Now",
                    onAction = { onNavigate(NavRoute.PracticeHub()) }
                )
            }
        } else {
            // Chart 1: Subject-Wise Accuracy (%)
            item {
                NkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Subject-Wise Accuracy (%)", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        AccuracyBarChart(bars = subjectBars)
                    }
                }
            }

            // Chart 2: Speed vs Accuracy Trend
            if (trendBuckets.size >= 2) {
                item {
                    NkCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Speed vs. Accuracy Trend", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TrendLegendDot("Accuracy %", NkOrangeStart)
                                    TrendLegendDot("Avg Time (s)", NkBlueStart)
                                }
                            }
                            DualTrendAreaChart(buckets = trendBuckets)
                        }
                    }
                }
            }

            // Chapter-Wise Performance Breakdown
            if (chapterBreakdown.isNotEmpty()) {
                item {
                    NkCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Chapter-Wise Performance Breakdown", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            chapterBreakdown.forEach { (ch, count, acc) ->
                                val barColor = when {
                                    acc >= 70 -> NkEmerald
                                    acc >= 45 -> NkGold
                                    else -> NkRose
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(ch.nameHindi, color = nk.textPrimary, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                        Text("$acc% ($count Qs)", color = barColor, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(nk.recessed)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((acc / 100f).coerceIn(0.05f, 1f))
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(barColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Test Attempts Log
            if (scopedTestAttempts.isNotEmpty()) {
                item {
                    Text(
                        text = "RECENT TEST ATTEMPTS LOG",
                        color = nk.textMuted,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 0.8.sp
                    )
                }
                items(scopedTestAttempts, key = { it.id }) { attempt ->
                    val exam = ContentService.getExamById(attempt.examId) ?: state.myExams.first()
                    val qCnt = attempt.answersJson.size.coerceAtLeast(1)
                    val secPerQ = (attempt.totalTimeSeconds.toDouble() / qCnt).roundToInt()
                    NkCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ExamBadge(exam = exam, size = ExamBadgeSize.SM, subtitle = attempt.title)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PillBadge("Score: ${attempt.score}/${attempt.maxScore.toInt()}", NkOrangeStart)
                                PillBadge("${attempt.accuracy}% Acc", NkEmerald)
                                PillBadge("${secPerQ}s/Q", NkInfoBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val nk = LocalNkColors.current
    NkCard(modifier = modifier, borderColor = accent.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = accent, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        }
    }
}

@Composable
private fun TrendLegendDot(label: String, color: Color) {
    val nk = LocalNkColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 10.sp)
    }
}

@Composable
private fun PillBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}

@Composable
private fun DualTrendAreaChart(buckets: List<Pair<Float, Float>>) {
    val nk = LocalNkColors.current
    Canvas(modifier = Modifier.fillMaxWidth().height(135.dp)) {
        if (buckets.size < 2) return@Canvas
        val pad = 14.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        val maxTime = (buckets.maxOfOrNull { it.second } ?: 60f).coerceAtLeast(30f)

        val accPath = Path()
        val accFill = Path()
        val timePath = Path()

        buckets.forEachIndexed { idx, (acc, sec) ->
            val x = pad + (idx.toFloat() / buckets.lastIndex) * w
            val yAcc = pad + h * (1f - (acc.coerceIn(0f, 100f) / 100f))
            val yTime = pad + h * (1f - (sec / maxTime).coerceIn(0f, 1f))
            if (idx == 0) {
                accPath.moveTo(x, yAcc)
                accFill.moveTo(x, pad + h)
                accFill.lineTo(x, yAcc)
                timePath.moveTo(x, yTime)
            } else {
                accPath.lineTo(x, yAcc)
                accFill.lineTo(x, yAcc)
                timePath.lineTo(x, yTime)
            }
            drawCircle(NkOrangeStart, 4.dp.toPx(), Offset(x, yAcc))
            drawCircle(NkBlueStart, 4.dp.toPx(), Offset(x, yTime))
        }
        accFill.lineTo(pad + w, pad + h)
        accFill.close()

        drawPath(
            path = accFill,
            brush = Brush.verticalGradient(listOf(NkOrangeStart.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(accPath, color = NkOrangeStart, style = Stroke(width = 2.5.dp.toPx()))
        drawPath(timePath, color = NkBlueStart, style = Stroke(width = 2.5.dp.toPx()))
        drawLine(nk.border, Offset(pad, pad + h), Offset(pad + w, pad + h), 1.dp.toPx())
    }
}
