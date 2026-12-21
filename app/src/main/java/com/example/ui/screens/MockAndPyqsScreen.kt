package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ContentService
import com.example.model.CatalogExam
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.NavRoute

@Composable
fun MockAndPyqsScreen(
    myExams: List<CatalogExam>,
    activeMode: String,
    initialExamId: String?,
    onModeChange: (String) -> Unit,
    onNavigate: (NavRoute) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    var selectedExamId by remember(initialExamId, myExams) {
        mutableStateOf(initialExamId ?: myExams.first().id)
    }
    val activeExam = myExams.firstOrNull { it.id == selectedExamId } ?: myExams.first()
    val examSubjects = remember(activeExam.id) { ContentService.getSubjectsForExam(activeExam) }
    var chapterSubjectId by remember(activeExam.id) { mutableStateOf(examSubjects.firstOrNull()?.id ?: "sub_maths") }

    val mockTestsList = remember(activeExam.id) { activeExam.tests.filter { it.type == "Mock" } }
    val pypList = remember(activeExam.id) { activeExam.tests.filter { it.type == "PYQ" } }
    val examQuestions = remember(activeExam.id) { ContentService.getQuestionsForExam(activeExam.id) }

    val modes = listOf(
        "mock" to "Mock Tests",
        "pyqs" to "Previous Year Papers",
        "sectional" to "Sectional",
        "chapter" to "Chapter-Wise"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Row 1 — Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Mock Test & Previous Year Papers",
                    color = nk.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    text = "परीक्षा चुनें और Mock Tests, Previous Year Papers, Sectional या Chapter-Wise टेस्ट शुरू करें",
                    color = nk.textMuted,
                    fontFamily = DevanagariFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // Row 2 — Upper Exam Switcher Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                myExams.forEach { exam ->
                    val selected = exam.id == activeExam.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) nk.surfaceElevated else nk.surface)
                            .border(1.5.dp, if (selected) NkOrangeStart else nk.border, RoundedCornerShape(14.dp))
                            .clickable { selectedExamId = exam.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("mock_exam_pill_${exam.id}")
                    ) {
                        ExamBadge(exam = exam, size = ExamBadgeSize.SM)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(nk.surface)
                        .border(1.dp, NkOrangeStart.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .clickable { onNavigate(NavRoute.ExamSelect) }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("mock_add_exam_pill")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = NkOrangeStart, modifier = Modifier.size(16.dp))
                        Text("Add", color = NkOrangeStart, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Row 3 — 4 Mode Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { (id, label) ->
                    val active = activeMode == id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) NkOrangeStart else nk.surface)
                            .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(10.dp))
                            .clickable { onModeChange(id) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("mock_mode_$id")
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else nk.textSecondary,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Row 4 — Compact 3-Column Stats Bar
        item {
            val markingStr = if (activeExam.negativeMarks > 0.0) {
                "+${activeExam.positiveMarks} / -${activeExam.negativeMarks}"
            } else {
                "+${activeExam.positiveMarks} / No Neg"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactStatTile(
                    label = "Available",
                    value = "${mockTestsList.size} Mock • ${pypList.size} PYPs",
                    modifier = Modifier.weight(1f)
                )
                CompactStatTile(
                    label = "Pattern",
                    value = "${activeExam.totalQuestions} Qs • ${activeExam.totalDurationMinutes}m",
                    modifier = Modifier.weight(1f)
                )
                CompactStatTile(
                    label = "Marking",
                    value = markingStr,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Mode-Specific Launch Cards
        when (activeMode) {
            "mock" -> {
                items(mockTestsList, key = { it.testId }) { test ->
                    TestLaunchCard(
                        badge = "Mock Test",
                        badgeColor = NkOrangeStart,
                        title = test.title,
                        meta = "${test.questionCount} Qs • ${test.durationMinutes} Mins",
                        onStart = {
                            onNavigate(
                                NavRoute.MockTestRunner(
                                    examId = activeExam.id,
                                    testId = test.testId,
                                    title = test.title,
                                    durationMinutes = test.durationMinutes
                                )
                            )
                        }
                    )
                }
            }
            "pyqs" -> {
                items(pypList, key = { it.testId }) { paper ->
                    TestLaunchCard(
                        badge = "Previous Year Paper",
                        badgeColor = NkBlueStart,
                        title = paper.title,
                        meta = "${paper.questionCount} Qs • ${paper.durationMinutes} Mins",
                        onStart = {
                            onNavigate(
                                NavRoute.MockTestRunner(
                                    examId = activeExam.id,
                                    testId = paper.testId,
                                    title = paper.title,
                                    durationMinutes = paper.durationMinutes
                                )
                            )
                        }
                    )
                }
            }
            "sectional" -> {
                items(examSubjects, key = { it.id }) { sub ->
                    val chIds = ContentService.getChaptersForSubject(sub.id).map { it.id }.toSet()
                    val qCount = examQuestions.count { it.chapterId in chIds }.coerceAtLeast(1)
                    val propMins = ContentService.calculateSubjectTime(
                        activeExam.totalDurationMinutes,
                        activeExam.totalQuestions,
                        qCount
                    )
                    TestLaunchCard(
                        badge = "Sectional Test",
                        badgeColor = Color(sub.colorHex),
                        title = sub.nameHindi,
                        meta = "$qCount Qs • $propMins Mins (Proportional Timer)",
                        onStart = {
                            onNavigate(
                                NavRoute.MockTestRunner(
                                    examId = activeExam.id,
                                    testId = "sec_${activeExam.id}_${sub.id}",
                                    title = "${activeExam.shortName} • ${sub.nameEnglish}",
                                    durationMinutes = propMins,
                                    subjectFilter = sub.id
                                )
                            )
                        }
                    )
                }
            }
            "chapter" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        examSubjects.forEach { sub ->
                            val active = chapterSubjectId == sub.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) NkBlueStart else nk.surface)
                                    .border(1.dp, if (active) NkBlueStart else nk.border, RoundedCornerShape(10.dp))
                                    .clickable { chapterSubjectId = sub.id }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = sub.nameHindi,
                                    color = if (active) Color.White else nk.textSecondary,
                                    fontFamily = DevanagariFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                val chapters = ContentService.getChaptersForSubject(chapterSubjectId)
                items(chapters, key = { it.id }) { ch ->
                    val qCount = examQuestions.count { it.chapterId == ch.id }.coerceAtLeast(1)
                    val propMins = ContentService.calculateSubjectTime(
                        activeExam.totalDurationMinutes,
                        activeExam.totalQuestions,
                        qCount
                    )
                    TestLaunchCard(
                        badge = "Chapter-Wise Test",
                        badgeColor = NkEmerald,
                        title = ch.nameHindi,
                        meta = "$qCount Qs • $propMins Mins",
                        onStart = {
                            onNavigate(
                                NavRoute.MockTestRunner(
                                    examId = activeExam.id,
                                    testId = "ch_${activeExam.id}_${ch.id}",
                                    title = "${activeExam.shortName} • ${ch.nameEnglish}",
                                    durationMinutes = propMins,
                                    chapterFilter = ch.id
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CompactStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val nk = LocalNkColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(nk.surface)
            .border(1.dp, nk.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = nk.textMuted,
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            color = nk.textPrimary,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
fun TestLaunchCard(
    badge: String,
    badgeColor: Color,
    title: String,
    meta: String,
    onStart: () -> Unit
) {
    val nk = LocalNkColors.current
    NkCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge,
                        color = badgeColor,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = title,
                    color = nk.textPrimary,
                    fontFamily = DevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = meta,
                    color = nk.textMuted,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp
                )
            }
            OrangeGradientButton(
                text = "Start",
                onClick = onStart,
                testTag = "start_test_btn"
            )
        }
    }
}
