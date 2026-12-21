package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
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
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NavRoute

@Composable
fun StudyPickerScreen(
    state: NaukriKitUiState,
    onNavigate: (NavRoute) -> Unit,
    onOpenNotes: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    var selectedExamId by remember(state.myExams) { mutableStateOf(state.myExams.first().id) }
    val activeExam = state.myExams.firstOrNull { it.id == selectedExamId } ?: state.myExams.first()
    val subjects = remember(activeExam.id) { ContentService.getSubjectsForExam(activeExam) }
    val quickChapters = remember(activeExam.id) {
        subjects.flatMap { ContentService.getChaptersForSubject(it.id) }.take(5)
    }
    val qCount = remember(activeExam.id) { ContentService.getQuestionsForExam(activeExam.id).size }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Banner
        item {
            NkCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = NkBlueStart.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Study — Select an Exam",
                        color = nk.textPrimary,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    )
                    Text(
                        text = "अध्याय-वार PDF नोट्स, सूत्र शीट और हल किए गए उदाहरण पढ़ने के लिए परीक्षा चुनें।",
                        color = nk.textSecondary,
                        fontFamily = DevanagariFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                    BlueGradientButton(
                        text = "+ Add More Exams",
                        onClick = { onNavigate(NavRoute.ExamSelect) },
                        testTag = "study_add_exams_btn"
                    )
                }
            }
        }

        // Horizontal Exam Carousel (minHeight 155dp)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.myExams, key = { it.id }) { exam ->
                    val active = exam.id == activeExam.id
                    NkCard(
                        modifier = Modifier
                            .width(260.dp)
                            .defaultMinSize(minHeight = 155.dp),
                        elevated = active,
                        borderColor = if (active) NkBlueStart else nk.border,
                        onClick = { selectedExamId = exam.id }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExamBadge(exam = exam, size = ExamBadgeSize.MD, subtitle = exam.category)
                            Text(
                                text = exam.subtitle,
                                color = nk.textMuted,
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NkBlueStart.copy(alpha = 0.18f))
                                    .border(1.dp, NkBlueStart.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        onNavigate(NavRoute.ExamHub(examId = exam.id, initialTab = "study"))
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Open Study →",
                                    color = NkInfoBlue,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Exam Overview Panel
        item {
            NkCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                borderColor = NkBlueStart.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ExamBadge(exam = activeExam, size = ExamBadgeSize.LG, subtitle = activeExam.subtitle)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactStatTile("Subjects Covered", "${subjects.size} Subjects", Modifier.weight(1f))
                        CompactStatTile("Chapter Notes", "${quickChapters.size}+ Guides", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactStatTile("Practice Bank", "$qCount Questions", Modifier.weight(1f))
                        CompactStatTile("Study Mode", "PDF + Doc View", Modifier.weight(1f))
                    }
                    BlueGradientButton(
                        text = "Go to ${activeExam.name} Study →",
                        onClick = { onNavigate(NavRoute.ExamHub(examId = activeExam.id, initialTab = "study")) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "study_go_to_exam_btn"
                    )
                }
            }
        }

        // Quick-Start Chapters
        item {
            Text(
                text = "QUICK-START CHAPTERS FOR ${activeExam.shortName.uppercase()}",
                color = nk.textMuted,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp
            )
        }
        items(quickChapters, key = { it.id }) { ch ->
            NkCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = ch.nameHindi,
                            color = nk.textPrimary,
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = ch.nameEnglish,
                            color = nk.textMuted,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(NkOrangeStart.copy(alpha = 0.16f))
                                .border(1.dp, NkOrangeStart.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable { onOpenNotes(ch.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("Notes", color = NkOrangeStart, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(NkBlueStart.copy(alpha = 0.16f))
                                .border(1.dp, NkBlueStart.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    onNavigate(
                                        NavRoute.FreePracticeRunner(
                                            examId = activeExam.id,
                                            subjectFilter = ch.subjectId,
                                            chapterFilter = ch.id,
                                            headerLabel = ch.nameEnglish
                                        )
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("Practice", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Supporting Footer Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NkCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Study Mode Highlights", color = NkGold, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("हिंदी सूत्र + हल किए उदाहरण + ऑफ़लाइन PDF व्यू।", color = nk.textSecondary, fontFamily = DevanagariFontFamily, fontSize = 12.sp)
                    }
                }
                NkCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Recent Activity", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(
                            text = if (state.totalAttempted > 0) "${state.totalAttempted} Qs solved • ${state.overallAccuracy}% accuracy" else "Start reading notes & practicing chapters!",
                            color = nk.textSecondary,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
