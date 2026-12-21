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
import androidx.compose.material.icons.filled.MenuBook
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
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NavRoute

@Composable
fun PracticeHubScreen(
    state: NaukriKitUiState,
    initialExamId: String?,
    onNavigate: (NavRoute) -> Unit,
    onOpenNotes: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    var selectedExamId by remember(initialExamId, state.myExams) {
        mutableStateOf(initialExamId ?: state.myExams.first().id)
    }
    val activeExam = state.myExams.firstOrNull { it.id == selectedExamId } ?: state.myExams.first()
    val examSubjects = remember(activeExam.id) { ContentService.getSubjectsForExam(activeExam) }
    val examQuestions = remember(activeExam.id) { ContentService.getQuestionsForExam(activeExam.id) }

    var activeSubjectId by remember(activeExam.id) { mutableStateOf<String?>(null) } // null = All
    var scopeFilter by remember { mutableStateOf("all") } // "all" | "wrong" | "saved"

    val savedInExamCount = remember(examQuestions, state.bookmarks) {
        examQuestions.count { it.id in state.bookmarks }
    }
    val wrongCount = remember(examQuestions, state.attempts) {
        val latestByQ = state.attempts.associateBy { it.questionId }
        examQuestions.count { q -> latestByQ[q.id]?.isCorrect == false }
    }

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
                    text = "Practice — Unlimited Question Bank",
                    color = nk.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    text = "परीक्षा चुनें और विषय या अध्याय के अनुसार तुरंत उत्तर व हल के साथ अभ्यास करें",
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
                state.myExams.forEach { exam ->
                    val selected = exam.id == activeExam.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) nk.surfaceElevated else nk.surface)
                            .border(1.5.dp, if (selected) NkBlueStart else nk.border, RoundedCornerShape(14.dp))
                            .clickable { selectedExamId = exam.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        ExamBadge(exam = exam, size = ExamBadgeSize.SM)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(nk.surface)
                        .border(1.dp, NkBlueStart.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .clickable { onNavigate(NavRoute.ExamSelect) }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = NkBlueStart, modifier = Modifier.size(16.dp))
                        Text("Add", color = NkBlueStart, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Row 3 — Subject Pills + Question Scope Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allActive = activeSubjectId == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (allActive) NkBlueStart else nk.surface)
                            .border(1.dp, if (allActive) NkBlueStart else nk.border, RoundedCornerShape(10.dp))
                            .clickable { activeSubjectId = null }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("practice_sub_all")
                    ) {
                        Text(
                            text = "All",
                            color = if (allActive) Color.White else nk.textSecondary,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    examSubjects.forEach { sub ->
                        val active = activeSubjectId == sub.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NkBlueStart else nk.surface)
                                .border(1.dp, if (active) NkBlueStart else nk.border, RoundedCornerShape(10.dp))
                                .clickable { activeSubjectId = sub.id }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("practice_sub_${sub.id}")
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

                // Scope Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "all" to "All Qs",
                        "wrong" to "Wrong / Unattempted",
                        "saved" to "Saved"
                    ).forEach { (id, label) ->
                        val active = scopeFilter == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) NkOrangeStart.copy(alpha = 0.2f) else nk.recessed)
                                .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(9.dp))
                                .clickable { scopeFilter = id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("practice_scope_$id")
                        ) {
                            Text(
                                text = label,
                                color = if (active) NkOrangeStart else nk.textMuted,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Row 4 — Compact 3-Column Stats Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactStatTile("Available", "${examQuestions.size} Questions", Modifier.weight(1f))
                CompactStatTile("Subjects", "${examSubjects.size} Subjects", Modifier.weight(1f))
                CompactStatTile("Saved • Wrong", "$savedInExamCount • $wrongCount", Modifier.weight(1f))
            }
        }

        // Direct Launch Cards Grid
        if (activeSubjectId == null) {
            item {
                NkCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    borderColor = NkBlueStart.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Mixed Practice", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("All Subjects & All Chapters", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${examQuestions.size} Qs • Instant Solutions", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 12.sp)
                        }
                        BlueGradientButton(
                            text = "Practice",
                            onClick = {
                                onNavigate(
                                    NavRoute.FreePracticeRunner(
                                        examId = activeExam.id,
                                        initialScope = scopeFilter,
                                        headerLabel = "${activeExam.shortName} • All Subjects"
                                    )
                                )
                            },
                            testTag = "practice_all_subjects_btn"
                        )
                    }
                }
            }
            items(examSubjects, key = { it.id }) { sub ->
                val chIds = ContentService.getChaptersForSubject(sub.id).map { it.id }.toSet()
                val subCount = examQuestions.count { it.chapterId in chIds }
                NkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${sub.nameHindi} — All Chapters",
                                color = nk.textPrimary,
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "$subCount Qs • Instant Mode",
                                color = nk.textMuted,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp
                            )
                        }
                        OrangeGradientButton(
                            text = "Practice",
                            onClick = {
                                onNavigate(
                                    NavRoute.FreePracticeRunner(
                                        examId = activeExam.id,
                                        subjectFilter = sub.id,
                                        initialScope = scopeFilter,
                                        headerLabel = sub.nameEnglish
                                    )
                                )
                            }
                        )
                    }
                }
            }
        } else {
            val activeSub = examSubjects.firstOrNull { it.id == activeSubjectId }
            val chapters = ContentService.getChaptersForSubject(activeSubjectId!!)
            val chIds = chapters.map { it.id }.toSet()
            val subQCount = examQuestions.count { it.chapterId in chIds }

            item {
                NkCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    borderColor = NkBlueStart.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("All Chapters", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(
                                text = "All ${activeSub?.nameHindi ?: ""} Chapters (सभी अध्याय)",
                                color = nk.textPrimary,
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text("$subQCount Qs • Mixed Chapters", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 12.sp)
                        }
                        BlueGradientButton(
                            text = "Practice",
                            onClick = {
                                onNavigate(
                                    NavRoute.FreePracticeRunner(
                                        examId = activeExam.id,
                                        subjectFilter = activeSubjectId,
                                        initialScope = scopeFilter,
                                        headerLabel = activeSub?.nameEnglish ?: "All Chapters"
                                    )
                                )
                            }
                        )
                    }
                }
            }

            items(chapters, key = { it.id }) { ch ->
                val chCount = examQuestions.count { it.chapterId == ch.id }
                NkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = ch.nameHindi,
                                color = nk.textPrimary,
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "$chCount Qs • Instant Mode",
                                color = nk.textMuted,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { onOpenNotes(ch.id) },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(nk.recessed)
                                    .border(1.dp, nk.border, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Filled.MenuBook, contentDescription = "View Chapter Notes", tint = NkGold, modifier = Modifier.size(18.dp))
                            }
                            OrangeGradientButton(
                                text = "Practice",
                                onClick = {
                                    onNavigate(
                                        NavRoute.FreePracticeRunner(
                                            examId = activeExam.id,
                                            subjectFilter = ch.subjectId,
                                            chapterFilter = ch.id,
                                            initialScope = scopeFilter,
                                            headerLabel = ch.nameEnglish
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
