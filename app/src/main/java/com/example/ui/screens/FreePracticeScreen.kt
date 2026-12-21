package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ContentService
import com.example.model.Difficulty
import com.example.model.OptionKey
import com.example.model.Question
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.SoundHaptics
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NaukriKitViewModel
import com.example.viewmodel.NavRoute
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Strict Single-Card Vertical Snap Reels Practice Runner (No Feed View, No Visible Batch UI).
 * Implements silent 5-Q background prefetch, per-card stopwatch locking on tap,
 * conflict-free inner scroll, Filters sheet, and End-of-Set completion slide.
 */
@Composable
fun FreePracticeScreen(
    route: NavRoute.FreePracticeRunner,
    state: NaukriKitUiState,
    viewModel: NaukriKitViewModel,
    onNavigate: (NavRoute) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    val context = LocalContext.current
    val exam = remember(route.examId) { ContentService.getExamById(route.examId) ?: state.myExams.first() }
    val examSubjects = remember(exam.id) { ContentService.getSubjectsForExam(exam) }

    // Filter state
    var subjectFilter by remember(route.subjectFilter) { mutableStateOf(route.subjectFilter) }
    var chapterFilter by remember(route.chapterFilter) { mutableStateOf(route.chapterFilter) }
    var statusFilter by remember(route.initialScope) { mutableStateOf(route.initialScope) } // "all" | "wrong" | "saved"
    var difficultyFilter by remember { mutableStateOf("ALL") }
    var showFiltersSheet by remember { mutableStateOf(false) }

    // Silent 5-Q batch prefetch state
    var loadedQuestions by remember { mutableStateOf<List<Question>>(emptyList()) }
    var nextBatchNumber by remember { mutableIntStateOf(1) }
    var hasMoreBatches by remember { mutableStateOf(true) }

    // Session answer states: questionId -> Pair(selectedOption, lockedSeconds)
    val sessionAnswers = remember { mutableStateMapOf<String, Pair<OptionKey, Int>>() }

    // Reload initial 5-question batch whenever filters change
    LaunchedEffect(exam.id, subjectFilter, chapterFilter, route.retakeQuestionIds) {
        val (firstBatch, more) = ContentService.getPracticeBatch(
            examId = exam.id,
            batchNumber = 1,
            batchSize = 5,
            subjectFilter = subjectFilter,
            chapterFilter = chapterFilter,
            retakeQuestionIds = route.retakeQuestionIds
        )
        loadedQuestions = firstBatch
        nextBatchNumber = 2
        hasMoreBatches = more
        val chName = chapterFilter?.let { ContentService.getChapterById(it)?.nameEnglish }
        val subName = subjectFilter?.let { sId -> examSubjects.firstOrNull { it.id == sId }?.nameEnglish }
        viewModel.saveLastPractice(exam.id, subjectFilter, chapterFilter, chName ?: subName ?: route.headerLabel)
    }

    // Apply client-side scope & difficulty filter on prefetched questions
    val filteredQuestions = remember(loadedQuestions, statusFilter, difficultyFilter, state.bookmarks, state.attempts) {
        val latestAttempt = state.attempts.associateBy { it.questionId }
        loadedQuestions.filter { q ->
            val matchStatus = when (statusFilter) {
                "saved" -> q.id in state.bookmarks
                "wrong" -> {
                    val att = latestAttempt[q.id]
                    att == null || !att.isCorrect
                }
                else -> true
            }
            val matchDiff = difficultyFilter == "ALL" || q.difficulty.label == difficultyFilter
            matchStatus && matchDiff
        }
    }

    val activeFilterCount = listOfNotNull(
        subjectFilter,
        chapterFilter,
        statusFilter.takeIf { it != "all" },
        difficultyFilter.takeIf { it != "ALL" }
    ).size

    // Total slides = filteredQuestions + 1 End-of-Set Reel Card
    val pageCount = if (filteredQuestions.isEmpty()) 0 else filteredQuestions.size + 1
    val pagerState = rememberPagerState(pageCount = { pageCount })

    // Silent background prefetch when approaching end (index >= loaded - 2)
    LaunchedEffect(pagerState.currentPage, loadedQuestions.size, hasMoreBatches) {
        if (hasMoreBatches && pagerState.currentPage >= loadedQuestions.size - 2) {
            val (nextSlice, more) = ContentService.getPracticeBatch(
                examId = exam.id,
                batchNumber = nextBatchNumber,
                batchSize = 5,
                subjectFilter = subjectFilter,
                chapterFilter = chapterFilter,
                retakeQuestionIds = route.retakeQuestionIds
            )
            if (nextSlice.isNotEmpty()) {
                loadedQuestions = loadedQuestions + nextSlice
                nextBatchNumber += 1
            }
            hasMoreBatches = more
        }
    }

    val contextLabel = remember(subjectFilter, chapterFilter, route.headerLabel) {
        when {
            !route.retakeQuestionIds.isNullOrEmpty() -> "Retake Missed"
            chapterFilter != null -> ContentService.getChapterById(chapterFilter!!)?.nameEnglish ?: "Chapter"
            subjectFilter != null -> examSubjects.firstOrNull { it.id == subjectFilter }?.nameEnglish ?: "Subject"
            else -> "All Subjects"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg)
    ) {
        // Slim 1-Row Sticky Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(nk.surface)
                .border(1.dp, nk.border)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp).testTag("practice_reel_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = nk.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NkBlueStart.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = contextLabel,
                        color = NkInfoBlue,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val progressText = when {
                    filteredQuestions.isEmpty() -> "0 / 0"
                    pagerState.currentPage >= filteredQuestions.size -> "Done"
                    else -> "Q ${pagerState.currentPage + 1} / ${filteredQuestions.size}"
                }
                Text(
                    text = progressText,
                    color = nk.textPrimary,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeFilterCount > 0) NkOrangeStart.copy(alpha = 0.18f) else nk.recessed)
                        .border(1.dp, if (activeFilterCount > 0) NkOrangeStart else nk.border, RoundedCornerShape(10.dp))
                        .clickable { showFiltersSheet = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("practice_filters_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Tune, contentDescription = "Filters", tint = if (activeFilterCount > 0) NkOrangeStart else nk.textPrimary, modifier = Modifier.size(15.dp))
                        Text(
                            text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                            color = if (activeFilterCount > 0) NkOrangeStart else nk.textPrimary,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (filteredQuestions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No questions match current filter",
                    subtitle = "फ़िल्टर रीसेट करके सभी प्रश्न देखें।",
                    actionLabel = "Reset Filters",
                    onAction = {
                        subjectFilter = null
                        chapterFilter = null
                        statusFilter = "all"
                        difficultyFilter = "ALL"
                    }
                )
            }
        } else {
            // Vertical Snap Reel: Strictly 1 question card per screen
            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIdx ->
                if (pageIdx < filteredQuestions.size) {
                    val q = filteredQuestions[pageIdx]
                    val isActive = pagerState.currentPage == pageIdx
                    val answerPair = sessionAnswers[q.id]

                    ReelQuestionSlide(
                        index = pageIdx,
                        question = q,
                        isActiveSlide = isActive,
                        selectedAnswer = answerPair?.first,
                        lockedSeconds = answerPair?.second,
                        isBookmarked = q.id in state.bookmarks,
                        onSelectOption = { optKey, elapsed ->
                            if (sessionAnswers[q.id] == null) {
                                val correct = optKey == q.correctAnswer
                                sessionAnswers[q.id] = optKey to elapsed
                                viewModel.recordPracticeAttempt(q.id, optKey, correct, elapsed)
                                if (correct) {
                                    SoundHaptics.playCorrect(context, state.settings.soundFeedback)
                                } else {
                                    SoundHaptics.playWrong(context, state.settings.soundFeedback)
                                }
                            }
                        },
                        onToggleBookmark = { viewModel.toggleBookmark(q.id) },
                        onReport = { viewModel.openReportModal(q.id) },
                        onOpenConceptNote = { viewModel.openNotesModal(q.chapterId, q.notePageNumber) }
                    )
                } else {
                    // End-of-Set Reel Card
                    val answeredCount = sessionAnswers.size
                    val correctInSession = sessionAnswers.entries.count { (qId, pair) ->
                        filteredQuestions.firstOrNull { it.id == qId }?.correctAnswer == pair.first
                    }
                    val sessionAcc = if (answeredCount > 0) ((correctInSession.toDouble() / answeredCount) * 100.0).roundToInt() else 0
                    val sessionAvg = if (answeredCount > 0) sessionAnswers.values.map { it.second }.average().roundToInt() else 0

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NkCard(
                            modifier = Modifier.fillMaxWidth(),
                            elevated = true,
                            borderColor = NkEmerald.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = NkGold, modifier = Modifier.size(48.dp))
                                Text("Set Complete!", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                                Text(
                                    text = "$answeredCount Attempted • $sessionAcc% Accuracy • ${sessionAvg}s Avg",
                                    color = NkEmerald,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                OrangeGradientButton(
                                    text = "Continue to Next Chapter ↑",
                                    onClick = {
                                        val allCh = ContentService.getChapters()
                                        val curIdx = allCh.indexOfFirst { it.id == chapterFilter }
                                        val nextCh = allCh[(curIdx + 1) % allCh.size]
                                        sessionAnswers.clear()
                                        subjectFilter = nextCh.subjectId
                                        chapterFilter = nextCh.id
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                BlueGradientButton(
                                    text = "Practice All Chapters",
                                    onClick = {
                                        sessionAnswers.clear()
                                        subjectFilter = null
                                        chapterFilter = null
                                        statusFilter = "all"
                                        difficultyFilter = "ALL"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Collapsible Filters Modal
    if (showFiltersSheet) {
        Dialog(onDismissRequest = { showFiltersSheet = false }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = nk.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, nk.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Practice Filters", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        IconButton(onClick = { showFiltersSheet = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close filters", tint = nk.textPrimary)
                        }
                    }

                    Text("Subject", color = nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChipPill("All", subjectFilter == null) { subjectFilter = null; chapterFilter = null }
                        examSubjects.forEach { s ->
                            FilterChipPill(s.nameEnglish, subjectFilter == s.id) { subjectFilter = s.id; chapterFilter = null }
                        }
                    }

                    if (subjectFilter != null) {
                        Text("Chapter", color = nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        val chs = ContentService.getChaptersForSubject(subjectFilter!!)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChipPill("All Chapters", chapterFilter == null) { chapterFilter = null }
                            chs.forEach { c ->
                                FilterChipPill(c.nameEnglish, chapterFilter == c.id) { chapterFilter = c.id }
                            }
                        }
                    }

                    Text("Question Status", color = nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChipPill("All Qs", statusFilter == "all") { statusFilter = "all" }
                        FilterChipPill("Wrong / Unattempted", statusFilter == "wrong") { statusFilter = "wrong" }
                        FilterChipPill("Saved (${state.bookmarks.size})", statusFilter == "saved") { statusFilter = "saved" }
                    }

                    Text("Difficulty", color = nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", Difficulty.EXAMPLE.label, Difficulty.EXERCISE_EASY.label, Difficulty.MODERATE.label, Difficulty.TOUGH.label).forEach { d ->
                            FilterChipPill(d, difficultyFilter == d) { difficultyFilter = d }
                        }
                    }

                    OrangeGradientButton(
                        text = "Apply Filters",
                        onClick = { showFiltersSheet = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, active: Boolean, onClick: () -> Unit) {
    val nk = LocalNkColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) NkOrangeStart else nk.recessed)
            .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(label, color = if (active) Color.White else nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
    }
}

@Composable
private fun ReelQuestionSlide(
    index: Int,
    question: Question,
    isActiveSlide: Boolean,
    selectedAnswer: OptionKey?,
    lockedSeconds: Int?,
    isBookmarked: Boolean,
    onSelectOption: (OptionKey, Int) -> Unit,
    onToggleBookmark: () -> Unit,
    onReport: () -> Unit,
    onOpenConceptNote: () -> Unit
) {
    val nk = LocalNkColors.current
    var showEnglish by remember(question.id) { mutableStateOf(false) }
    var elapsedSeconds by remember(question.id) { mutableIntStateOf(lockedSeconds ?: 0) }
    val isAnswered = selectedAnswer != null
    val hasEnglish = !question.questionEn.isNullOrBlank()
    val diSet = remember(question.diSetId) { ContentService.getDISet(question.diSetId) }

    // Per-card stopwatch ticks ONLY when active and unanswered, locks immediately on option tap
    LaunchedEffect(isActiveSlide, isAnswered, question.id) {
        if (isActiveSlide && !isAnswered) {
            while (isActiveSlide && !isAnswered) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    val timerDisplay = lockedSeconds ?: elapsedSeconds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        NkCard(
            modifier = Modifier
                .fillMaxSize(),
            elevated = false
        ) {
            // Conflict-free inner verticalScroll so long DI + solutions scroll inside the card smoothly
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Meta Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Q.${index + 1}", color = NkOrangeStart, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(NkAmber.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(question.difficulty.label, color = NkAmber, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(nk.recessed)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("${timerDisplay}s", color = if (isAnswered) NkEmerald else NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (hasEnglish) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(nk.recessed)
                                    .border(1.dp, nk.border, RoundedCornerShape(7.dp))
                                    .clickable { showEnglish = !showEnglish }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(if (showEnglish) "EN" else "हिन्दी", color = NkGold, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = onToggleBookmark, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) NkGold else nk.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onReport, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report", tint = nk.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Text(
                    text = question.questionType,
                    color = NkInfoBlue,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                )

                if (diSet != null) {
                    DIChartCard(diSet = diSet, compact = true)
                }

                val qText = if (showEnglish && !question.questionEn.isNullOrBlank()) question.questionEn else question.questionHindi
                MathText(text = qText, fontWeight = FontWeight.Medium)

                // Options A, B, C, D
                val optionEntries = question.options.entries.toList()
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    optionEntries.forEach { (key, hindiVal) ->
                        val optText = if (showEnglish && question.optionsEn != null) question.optionsEn[key] ?: hindiVal else hindiVal
                        val isThisCorrect = key == question.correctAnswer
                        val isThisPicked = key == selectedAnswer
                        val bg = when {
                            isAnswered && isThisCorrect -> NkEmerald.copy(alpha = 0.16f)
                            isAnswered && isThisPicked && !isThisCorrect -> NkRose.copy(alpha = 0.16f)
                            else -> nk.recessed
                        }
                        val borderCol = when {
                            isAnswered && isThisCorrect -> NkEmerald
                            isAnswered && isThisPicked && !isThisCorrect -> NkRose
                            else -> nk.border
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .border(1.5.dp, borderCol, RoundedCornerShape(12.dp))
                                .clickable(enabled = !isAnswered) {
                                    onSelectOption(key, elapsedSeconds.coerceAtLeast(1))
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("reel_opt_${question.id}_${key.raw}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isAnswered && isThisCorrect -> NkEmerald
                                            isAnswered && isThisPicked -> NkRose
                                            else -> nk.surface
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key.raw.uppercase(),
                                    color = if (isAnswered && (isThisCorrect || isThisPicked)) Color.White else nk.textPrimary,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            MathText(text = optText, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Instant Solution Expansion
                if (isAnswered) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(nk.recessed)
                            .border(1.dp, NkEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "चरणबद्ध हिंदी हल (${question.solutionSource.label})",
                            color = nk.emeraldText,
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        val solText = if (showEnglish && !question.solutionEn.isNullOrBlank()) question.solutionEn else question.solutionHindi
                        MathText(text = solText, color = nk.textSecondary)
                    }
                }
            }

            // Card Bottom Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(nk.surfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(BlueGradient)
                        .clickable(onClick = onOpenConceptNote)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("View Concept Note", color = Color.White, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Text(
                    text = if (isAnswered) "↑ Swipe up for next question" else question.examPyqTag,
                    color = if (isAnswered) NkOrangeStart else nk.textMuted,
                    fontFamily = InterFontFamily,
                    fontWeight = if (isAnswered) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
