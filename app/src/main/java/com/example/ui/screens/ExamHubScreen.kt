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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.NavRoute

@Composable
fun ExamHubScreen(
    examId: String,
    initialTab: String = "tests",
    onNavigate: (NavRoute) -> Unit,
    onOpenNotes: (chapterId: String, mode: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    val exam = remember(examId) { ContentService.getExamById(examId) ?: ContentService.getCatalogExams().first() }
    val examSubjects = remember(exam.id) { ContentService.getSubjectsForExam(exam) }
    val examQuestions = remember(exam.id) { ContentService.getQuestionsForExam(exam.id) }
    val mockTestsList = remember(exam.id) { exam.tests.filter { it.type == "Mock" } }
    val pyqTestsList = remember(exam.id) { exam.tests.filter { it.type == "PYQ" } }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) } // "tests" | "practice" | "study"
    var testSubMode by remember { mutableStateOf("pyqs") } // Default Previous Year Papers
    var testChapterSubjectId by remember(exam.id) { mutableStateOf(examSubjects.firstOrNull()?.id ?: "sub_maths") }
    var practiceSubjectId by remember(exam.id) { mutableStateOf<String?>(null) }
    var studySubjectId by remember(exam.id) { mutableStateOf(examSubjects.firstOrNull()?.id ?: "sub_maths") }

    val markingStr = if (exam.negativeMarks > 0.0) "+${exam.positiveMarks} / -${exam.negativeMarks}" else "+${exam.positiveMarks} / No Negative"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Upgraded Exam Info Banner
        item {
            NkCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("exam_hub_back")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = nk.textPrimary)
                        }
                        ExamBadge(
                            exam = exam,
                            size = ExamBadgeSize.LG,
                            subtitle = exam.subtitle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // 4-tile Stats Strip
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactStatTile(
                            label = "Total Tests",
                            value = "${mockTestsList.size + pyqTestsList.size} (${mockTestsList.size}M • ${pyqTestsList.size}P)",
                            modifier = Modifier.weight(1f)
                        )
                        CompactStatTile(
                            label = "Exam Pattern",
                            value = "${exam.totalQuestions} Qs • ${exam.totalDurationMinutes}m",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactStatTile("Marking Scheme", markingStr, Modifier.weight(1f))
                        CompactStatTile("Subjects", "${examSubjects.size} Subjects", Modifier.weight(1f))
                    }
                }
            }
        }

        // 3-Tab Segmented Switcher: Tests (orange) | Practice (blue) | Study (orange)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(nk.surface)
                    .border(1.dp, nk.border, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    Triple("tests", "Tests", NkOrangeStart),
                    Triple("practice", "Practice", NkBlueStart),
                    Triple("study", "Study", NkOrangeStart)
                ).forEach { (id, label, activeCol) ->
                    val selected = activeTab == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) activeCol else Color.Transparent)
                            .clickable { activeTab = id }
                            .padding(vertical = 11.dp)
                            .testTag("exam_hub_tab_$id"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else nk.textSecondary,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        when (activeTab) {
            "tests" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "pyqs" to "Previous Year Papers",
                            "mock" to "Mock Tests",
                            "sectional" to "Sectional",
                            "chapter" to "Chapter-Wise"
                        ).forEach { (id, label) ->
                            val active = testSubMode == id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) NkOrangeStart else nk.surface)
                                    .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(10.dp))
                                    .clickable { testSubMode = id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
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

                when (testSubMode) {
                    "pyqs" -> items(pyqTestsList, key = { it.testId }) { p ->
                        TestLaunchCard("Previous Year Paper", NkBlueStart, p.title, "${p.questionCount} Qs • ${p.durationMinutes} Mins") {
                            onNavigate(NavRoute.MockTestRunner(exam.id, p.testId, p.title, p.durationMinutes))
                        }
                    }
                    "mock" -> items(mockTestsList, key = { it.testId }) { m ->
                        TestLaunchCard("Mock Test", NkOrangeStart, m.title, "${m.questionCount} Qs • ${m.durationMinutes} Mins") {
                            onNavigate(NavRoute.MockTestRunner(exam.id, m.testId, m.title, m.durationMinutes))
                        }
                    }
                    "sectional" -> items(examSubjects, key = { it.id }) { sub ->
                        val chIds = ContentService.getChaptersForSubject(sub.id).map { it.id }.toSet()
                        val cnt = examQuestions.count { it.chapterId in chIds }.coerceAtLeast(1)
                        val mins = ContentService.calculateSubjectTime(exam.totalDurationMinutes, exam.totalQuestions, cnt)
                        TestLaunchCard("Sectional", Color(sub.colorHex), sub.nameHindi, "$cnt Qs • $mins Mins") {
                            onNavigate(NavRoute.MockTestRunner(exam.id, "sec_${exam.id}_${sub.id}", "${exam.shortName} • ${sub.nameEnglish}", mins, subjectFilter = sub.id))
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
                                    val active = testChapterSubjectId == sub.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) NkBlueStart else nk.surface)
                                            .border(1.dp, if (active) NkBlueStart else nk.border, RoundedCornerShape(10.dp))
                                            .clickable { testChapterSubjectId = sub.id }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(sub.nameHindi, color = if (active) Color.White else nk.textSecondary, fontFamily = DevanagariFontFamily, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        val chs = ContentService.getChaptersForSubject(testChapterSubjectId)
                        items(chs, key = { it.id }) { ch ->
                            val cnt = examQuestions.count { it.chapterId == ch.id }.coerceAtLeast(1)
                            val mins = ContentService.calculateSubjectTime(exam.totalDurationMinutes, exam.totalQuestions, cnt)
                            TestLaunchCard("Chapter-Wise", NkEmerald, ch.nameHindi, "$cnt Qs • $mins Mins") {
                                onNavigate(NavRoute.MockTestRunner(exam.id, "ch_${exam.id}_${ch.id}", "${exam.shortName} • ${ch.nameEnglish}", mins, chapterFilter = ch.id))
                            }
                        }
                    }
                }
            }

            "practice" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allActive = practiceSubjectId == null
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (allActive) NkBlueStart else nk.surface)
                                .border(1.dp, if (allActive) NkBlueStart else nk.border, RoundedCornerShape(10.dp))
                                .clickable { practiceSubjectId = null }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("All", color = if (allActive) Color.White else nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        examSubjects.forEach { sub ->
                            val active = practiceSubjectId == sub.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) NkBlueStart else nk.surface)
                                    .border(1.dp, if (active) NkBlueStart else nk.border, RoundedCornerShape(10.dp))
                                    .clickable { practiceSubjectId = sub.id }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(sub.nameHindi, color = if (active) Color.White else nk.textSecondary, fontFamily = DevanagariFontFamily, fontSize = 12.sp)
                            }
                        }
                    }
                }

                if (practiceSubjectId == null) {
                    item {
                        NkCard(modifier = Modifier.fillMaxWidth(), elevated = true, borderColor = NkBlueStart.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("All Subjects & All Chapters", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("${examQuestions.size} Qs • Instant Hindi Solutions", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 12.sp)
                                }
                                BlueGradientButton("Practice", onClick = {
                                    onNavigate(NavRoute.FreePracticeRunner(exam.id, headerLabel = "${exam.shortName} • All"))
                                })
                            }
                        }
                    }
                } else {
                    val activeSub = examSubjects.firstOrNull { it.id == practiceSubjectId }
                    val chs = ContentService.getChaptersForSubject(practiceSubjectId!!)
                    item {
                        NkCard(modifier = Modifier.fillMaxWidth(), elevated = true, borderColor = NkBlueStart.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("All Chapters (सभी अध्याय)", color = nk.textPrimary, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(activeSub?.nameHindi ?: "", color = nk.textMuted, fontFamily = DevanagariFontFamily, fontSize = 12.sp)
                                }
                                BlueGradientButton("Practice", onClick = {
                                    onNavigate(NavRoute.FreePracticeRunner(exam.id, subjectFilter = practiceSubjectId, headerLabel = activeSub?.nameEnglish ?: "Subject"))
                                })
                            }
                        }
                    }
                    items(chs, key = { it.id }) { ch ->
                        val cnt = examQuestions.count { it.chapterId == ch.id }
                        NkCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(ch.nameHindi, color = nk.textPrimary, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("$cnt Qs • Instant Mode", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 12.sp)
                                }
                                OrangeGradientButton("Practice", onClick = {
                                    onNavigate(NavRoute.FreePracticeRunner(exam.id, subjectFilter = ch.subjectId, chapterFilter = ch.id, headerLabel = ch.nameEnglish))
                                })
                            }
                        }
                    }
                }
            }

            "study" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        examSubjects.forEach { sub ->
                            val active = studySubjectId == sub.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) NkOrangeStart else nk.surface)
                                    .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(10.dp))
                                    .clickable { studySubjectId = sub.id }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(sub.nameHindi, color = if (active) Color.White else nk.textSecondary, fontFamily = DevanagariFontFamily, fontSize = 12.sp)
                            }
                        }
                    }
                }
                val chs = ContentService.getChaptersForSubject(studySubjectId)
                items(chs, key = { it.id }) { ch ->
                    NkCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(ch.nameHindi, color = nk.textPrimary, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NkOrangeStart.copy(alpha = 0.16f))
                                        .border(1.dp, NkOrangeStart.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .clickable { onOpenNotes(ch.id, "PDF") }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("PDF", color = NkOrangeStart, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NkBlueStart.copy(alpha = 0.16f))
                                        .border(1.dp, NkBlueStart.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .clickable { onOpenNotes(ch.id, "Doc") }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Doc / HTML", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
