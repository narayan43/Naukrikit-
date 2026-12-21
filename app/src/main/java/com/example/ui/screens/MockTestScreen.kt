package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ContentService
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.SoundHaptics
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NaukriKitViewModel
import com.example.viewmodel.NavRoute
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun MockTestScreen(
    route: NavRoute.MockTestRunner,
    state: NaukriKitUiState,
    viewModel: NaukriKitViewModel,
    onNavigate: (NavRoute) -> Unit,
    onBack: () -> Unit
) {
    val nk = LocalNkColors.current
    val context = LocalContext.current
    val exam = remember(route.examId) { ContentService.getExamById(route.examId) ?: state.myExams.first() }
    val rawStripped = remember(route.testId, route.examId, route.subjectFilter, route.chapterFilter) {
        ContentService.getTestForMock(route.testId, exam, route.subjectFilter, route.chapterFilter)
    }

    var stage by remember { mutableStateOf("setup") } // "setup" | "running" | "result"
    var shuffleEnabled by remember { mutableStateOf(true) }

    // Runtime CBT state
    var orderedQuestions by remember { mutableStateOf<List<StrippedQuestion>>(rawStripped) }
    var optionOrderMap by remember { mutableStateOf<Map<String, List<OptionKey>>>(emptyMap()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var endTimeTimestamp by remember { mutableLongStateOf(0L) }
    var remainingSeconds by remember { mutableIntStateOf(route.durationMinutes * 60) }
    var qStates by remember { mutableStateOf<Map<String, QuestionRuntimeState>>(emptyMap()) }
    var showEnglish by remember { mutableStateOf(false) }

    var showPaletteModal by remember { mutableStateOf(false) }
    var showSubmitModal by remember { mutableStateOf(false) }

    // Post-submission data
    var submittedPayload by remember { mutableStateOf<TestAttemptPayload?>(null) }
    var submittedSolutions by remember { mutableStateOf<Map<String, QuestionSolution>>(emptyMap()) }

    val existingCache = remember(route.testId) { viewModel.repo.getActiveTestCache(route.testId) }

    fun initializeFromCache(cache: ActiveTestCacheState) {
        val byId = rawStripped.associateBy { it.id }
        val restored = cache.questionOrder.mapNotNull { byId[it] }.ifEmpty { rawStripped }
        orderedQuestions = restored
        optionOrderMap = cache.optionOrderMap.ifEmpty {
            restored.associate { q -> q.id to q.options.keys.toList() }
        }
        currentIndex = cache.currentIndex.coerceIn(0, max(0, restored.lastIndex))
        endTimeTimestamp = cache.endTimeTimestamp
        remainingSeconds = max(0, ((cache.endTimeTimestamp - System.currentTimeMillis()) / 1000L).toInt())
        qStates = cache.qStates.toMutableMap().apply {
            restored.firstOrNull()?.let { q0 ->
                if (!containsKey(q0.id)) put(q0.id, QuestionRuntimeState(visited = true))
            }
        }
        stage = "running"
    }

    fun startFreshTest() {
        val list = if (shuffleEnabled) rawStripped.shuffled() else rawStripped
        orderedQuestions = list
        optionOrderMap = list.associate { q ->
            val keys = q.options.keys.toList()
            q.id to (if (shuffleEnabled) keys.shuffled() else keys)
        }
        currentIndex = 0
        val totalSecs = max(60, route.durationMinutes * 60)
        endTimeTimestamp = System.currentTimeMillis() + totalSecs * 1000L
        remainingSeconds = totalSecs
        qStates = list.mapIndexed { idx, q ->
            q.id to QuestionRuntimeState(visited = idx == 0)
        }.toMap()
        stage = "running"
    }

    fun submitTest() {
        showSubmitModal = false
        val solutions = ContentService.getTestSolutions(orderedQuestions.map { it.id })
        submittedSolutions = solutions

        var correct = 0
        var wrong = 0
        val answersMap = mutableMapOf<String, TestAnswerRecord>()
        val perQAttempts = mutableListOf<UserAttempt>()
        val nowIso = viewModel.repo.nowIso()

        orderedQuestions.forEach { q ->
            val st = qStates[q.id] ?: QuestionRuntimeState()
            val sol = solutions[q.id]
            // Always graded by underlying OptionKey, NEVER array index!
            val isCorrect = st.selectedOption != null && st.selectedOption == sol?.correctAnswer
            if (st.selectedOption != null) {
                if (isCorrect) correct++ else wrong++
            }
            answersMap[q.id] = TestAnswerRecord(
                selectedOption = st.selectedOption,
                isCorrect = isCorrect,
                timeTakenSeconds = st.timeSpentSeconds,
                markedForReview = st.markedForReview
            )
            if (st.selectedOption != null) {
                perQAttempts.add(
                    UserAttempt(
                        id = viewModel.repo.generateUuid(),
                        questionId = q.id,
                        mode = if (route.testId.contains("pyq")) "pyq" else "mock",
                        selectedOption = st.selectedOption,
                        isCorrect = isCorrect,
                        timeTakenSeconds = st.timeSpentSeconds.coerceAtLeast(1),
                        attemptedAt = nowIso
                    )
                )
            }
        }

        val attempted = correct + wrong
        val rawScore = correct * exam.positiveMarks - wrong * exam.negativeMarks
        val roundedScore = (rawScore * 100.0).roundToInt() / 100.0
        val maxScore = orderedQuestions.size * exam.positiveMarks
        val accuracy = if (attempted > 0) ((correct.toDouble() / attempted) * 100.0).roundToInt() else 0
        val totalSpent = qStates.values.sumOf { it.timeSpentSeconds }.coerceAtLeast(1)

        val payload = TestAttemptPayload(
            id = viewModel.repo.generateUuid(),
            testId = route.testId,
            examId = exam.id,
            title = route.title,
            score = roundedScore,
            maxScore = maxScore,
            accuracy = accuracy,
            totalTimeSeconds = totalSpent,
            submittedAt = nowIso,
            answersJson = answersMap
        )
        submittedPayload = payload
        viewModel.recordMockTestSubmission(payload, perQAttempts)
        SoundHaptics.playCorrect(context, state.settings.soundFeedback)
        stage = "result"
    }

    // Auto-start if resumed from Home
    LaunchedEffect(route.autoStart) {
        if (route.autoStart) {
            if (existingCache != null && existingCache.endTimeTimestamp > System.currentTimeMillis()) {
                initializeFromCache(existingCache)
            } else {
                startFreshTest()
            }
        }
    }

    // Intercept hardware back during running CBT stage
    BackHandler {
        if (stage == "running") {
            showSubmitModal = true
        } else {
            onBack()
        }
    }

    // Crash-safe 1-second timer computing remainingSeconds from endTimeTimestamp
    LaunchedEffect(stage, endTimeTimestamp) {
        if (stage == "running" && endTimeTimestamp > 0L) {
            while (stage == "running") {
                delay(1000L)
                val rem = max(0, ((endTimeTimestamp - System.currentTimeMillis()) / 1000L).toInt())
                remainingSeconds = rem
                val activeQ = orderedQuestions.getOrNull(currentIndex)
                if (activeQ != null) {
                    val cur = qStates[activeQ.id] ?: QuestionRuntimeState(visited = true)
                    val updated = qStates.toMutableMap().apply {
                        put(activeQ.id, cur.copy(visited = true, timeSpentSeconds = cur.timeSpentSeconds + 1))
                    }
                    qStates = updated
                    viewModel.saveActiveTestCache(
                        ActiveTestCacheState(
                            testId = route.testId,
                            examId = exam.id,
                            title = route.title,
                            currentIndex = currentIndex,
                            endTimeTimestamp = endTimeTimestamp,
                            remainingSeconds = rem,
                            questionOrder = orderedQuestions.map { it.id },
                            optionOrderMap = optionOrderMap,
                            qStates = updated,
                            updatedAt = viewModel.repo.nowIso()
                        )
                    )
                }
                if (rem <= 0) {
                    submitTest()
                    break
                }
            }
        }
    }

    when (stage) {
        "setup" -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(nk.bg)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = nk.textPrimary)
                    }
                    Text("CBT Mock Test Setup", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                NkCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ExamBadge(exam = exam, size = ExamBadgeSize.LG, subtitle = route.title)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompactStatTile("Questions", "${rawStripped.size} Qs", Modifier.weight(1f))
                            CompactStatTile("Duration", "${route.durationMinutes} Mins", Modifier.weight(1f))
                            CompactStatTile(
                                "Marking",
                                if (exam.negativeMarks > 0) "+${exam.positiveMarks}/-${exam.negativeMarks}" else "+${exam.positiveMarks}/0",
                                Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Shuffle Toggle
                NkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Shuffle Qs & Options", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Randomize question sequence and A/B/C/D options while preserving exact answer key grading.", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 12.sp)
                        }
                        Switch(
                            checked = shuffleEnabled,
                            onCheckedChange = { shuffleEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = NkOrangeStart),
                            modifier = Modifier.testTag("shuffle_toggle")
                        )
                    }
                }

                if (existingCache != null && existingCache.endTimeTimestamp > System.currentTimeMillis()) {
                    val minsLeft = max(1, ((existingCache.endTimeTimestamp - System.currentTimeMillis()) / 60000L).toInt())
                    NkCard(modifier = Modifier.fillMaxWidth(), borderColor = NkBlueStart.copy(alpha = 0.6f)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Crash-Safe Active Session Found", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("$minsLeft mins remaining • Question ${existingCache.currentIndex + 1}/${existingCache.questionOrder.size}", color = nk.textSecondary, fontFamily = InterFontFamily, fontSize = 12.sp)
                            BlueGradientButton(
                                text = "Resume Saved CBT Session →",
                                onClick = { initializeFromCache(existingCache) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "resume_cached_cbt_btn"
                            )
                        }
                    }
                }

                OrangeGradientButton(
                    text = "Start Timed CBT Test →",
                    onClick = { startFreshTest() },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_cbt_test_btn"
                )
            }
        }

        "running" -> {
            val activeQ = orderedQuestions.getOrNull(currentIndex)
            if (activeQ == null) {
                EmptyState("No questions available", "कृपया कोई अन्य टेस्ट चुनें।", "Go Back", onBack)
                return
            }
            val qState = qStates[activeQ.id] ?: QuestionRuntimeState(visited = true)
            val optionKeys = optionOrderMap[activeQ.id] ?: activeQ.options.keys.toList()
            val diSet = remember(activeQ.diSetId) { ContentService.getDISet(activeQ.diSetId) }
            val hasEnglish = !activeQ.questionEn.isNullOrBlank()
            val mm = remainingSeconds / 60
            val ss = remainingSeconds % 60
            val timerText = String.format("%02d:%02d", mm, ss)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(nk.bg)
            ) {
                // Top CBT Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(nk.surface)
                        .border(1.dp, nk.border)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExamBadge(
                            exam = exam,
                            size = ExamBadgeSize.SM,
                            subtitle = "${route.title} • Q ${currentIndex + 1}/${orderedQuestions.size}",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (remainingSeconds < 60) NkRose.copy(alpha = 0.2f) else nk.recessed)
                                .border(1.dp, if (remainingSeconds < 60) NkRose else NkGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = timerText,
                                color = if (remainingSeconds < 60) NkRose else NkGold,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(nk.recessed)
                                    .border(1.dp, nk.border, RoundedCornerShape(8.dp))
                                    .clickable { showPaletteModal = true }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("cbt_palette_btn")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.GridView, contentDescription = "Palette", tint = NkInfoBlue, modifier = Modifier.size(15.dp))
                                    Text("Palette", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            if (hasEnglish) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(nk.recessed)
                                        .border(1.dp, nk.border, RoundedCornerShape(8.dp))
                                        .clickable { showEnglish = !showEnglish }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = if (showEnglish) "EN" else "हिन्दी",
                                        color = NkGold,
                                        fontFamily = DevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(OrangeGradient)
                                .clickable { showSubmitModal = true }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                .testTag("cbt_submit_btn")
                        ) {
                            Text("Submit", color = Color.White, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                // Question Body Scroll Area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (diSet != null) {
                        DIChartCard(diSet = diSet, compact = true)
                    }

                    NkCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Question No. ${currentIndex + 1}",
                                    color = NkOrangeStart,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(nk.recessed)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Reaction Timer: ${qState.timeSpentSeconds}s",
                                        color = NkInfoBlue,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            val qText = if (showEnglish && !activeQ.questionEn.isNullOrBlank()) activeQ.questionEn else activeQ.questionHindi
                            MathText(text = qText, fontWeight = FontWeight.Medium)

                            val labels = listOf("A", "B", "C", "D", "E")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                optionKeys.forEachIndexed { displayIdx, optKey ->
                                    val optText = if (showEnglish && activeQ.optionsEn != null) {
                                        activeQ.optionsEn[optKey] ?: activeQ.options[optKey].orEmpty()
                                    } else {
                                        activeQ.options[optKey].orEmpty()
                                    }
                                    val selected = qState.selectedOption == optKey
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) NkOrangeStart.copy(alpha = 0.16f) else nk.recessed)
                                            .border(1.5.dp, if (selected) NkOrangeStart else nk.border, RoundedCornerShape(12.dp))
                                            .clickable {
                                                SoundHaptics.playTick(context, state.settings.soundFeedback)
                                                qStates = qStates.toMutableMap().apply {
                                                    put(activeQ.id, qState.copy(selectedOption = optKey, visited = true))
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("cbt_opt_$displayIdx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) NkOrangeStart else nk.surface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = labels.getOrElse(displayIdx) { "?" },
                                                color = if (selected) Color.White else nk.textPrimary,
                                                fontFamily = InterFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        MathText(text = optText, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom CBT Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(nk.surface)
                        .border(1.dp, nk.border)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mark Review
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (qState.markedForReview) NkPurple else NkPurpleTint)
                            .border(1.dp, NkPurpleBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                qStates = qStates.toMutableMap().apply {
                                    put(activeQ.id, qState.copy(markedForReview = !qState.markedForReview, visited = true))
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 11.dp)
                            .testTag("cbt_mark_review_btn")
                    ) {
                        Text(
                            text = if (qState.markedForReview) "Marked" else "Review",
                            color = Color.White,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    // Clear
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(nk.recessed)
                            .border(1.dp, nk.border, RoundedCornerShape(10.dp))
                            .clickable {
                                qStates = qStates.toMutableMap().apply {
                                    put(activeQ.id, qState.copy(selectedOption = null))
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 11.dp)
                    ) {
                        Text("Clear", color = nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    // Prev
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(nk.recessed)
                            .border(1.dp, nk.border, RoundedCornerShape(10.dp))
                            .clickable(enabled = currentIndex > 0) {
                                val nextIdx = (currentIndex - 1).coerceAtLeast(0)
                                currentIndex = nextIdx
                                val target = orderedQuestions[nextIdx]
                                val cur = qStates[target.id] ?: QuestionRuntimeState()
                                qStates = qStates.toMutableMap().apply { put(target.id, cur.copy(visited = true)) }
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Text("Prev", color = if (currentIndex > 0) nk.textPrimary else nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    // Save & Next
                    OrangeGradientButton(
                        text = if (currentIndex < orderedQuestions.lastIndex) "Save & Next" else "Finish",
                        onClick = {
                            if (currentIndex < orderedQuestions.lastIndex) {
                                val nextIdx = currentIndex + 1
                                currentIndex = nextIdx
                                val target = orderedQuestions[nextIdx]
                                val cur = qStates[target.id] ?: QuestionRuntimeState()
                                qStates = qStates.toMutableMap().apply { put(target.id, cur.copy(visited = true)) }
                            } else {
                                showSubmitModal = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "cbt_save_next_btn"
                    )
                }
            }

            // TCS iON Question Palette Modal
            if (showPaletteModal) {
                Dialog(onDismissRequest = { showPaletteModal = false }) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = nk.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, nk.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("TCS iON Question Palette", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                IconButton(onClick = { showPaletteModal = false }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close palette", tint = nk.textPrimary)
                                }
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(5),
                                modifier = Modifier.heightIn(max = 260.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(orderedQuestions) { idx, q ->
                                    val st = qStates[q.id] ?: QuestionRuntimeState()
                                    val isCur = idx == currentIndex
                                    val bg = when {
                                        st.markedForReview && st.selectedOption != null -> NkPurple
                                        st.markedForReview -> NkPurpleTint
                                        st.selectedOption != null -> NkEmeraldDark
                                        st.visited -> NkRoseDark.copy(alpha = 0.8f)
                                        else -> nk.recessed
                                    }
                                    val borderCol = when {
                                        isCur -> NkGold
                                        st.markedForReview -> NkPurpleBorder
                                        else -> nk.border
                                    }
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg)
                                            .border(if (isCur) 2.dp else 1.dp, borderCol, RoundedCornerShape(10.dp))
                                            .clickable {
                                                currentIndex = idx
                                                qStates = qStates.toMutableMap().apply { put(q.id, st.copy(visited = true)) }
                                                showPaletteModal = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = if (bg == nk.recessed) nk.textPrimary else Color.White,
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }

                            // Legend
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PaletteLegendRow("Answered", NkEmeraldDark, "Not Answered", NkRoseDark.copy(alpha = 0.8f))
                                PaletteLegendRow("Marked + Ans", NkPurple, "Marked Only", NkPurpleTint)
                            }
                        }
                    }
                }
            }

            // Submit Confirmation Modal
            if (showSubmitModal) {
                val answeredCnt = orderedQuestions.count { qStates[it.id]?.selectedOption != null }
                val markedCnt = orderedQuestions.count { qStates[it.id]?.markedForReview == true }
                val notVisitedCnt = orderedQuestions.count { qStates[it.id]?.visited != true }
                val notAnsweredCnt = (orderedQuestions.size - answeredCnt - notVisitedCnt).coerceAtLeast(0)

                AlertDialog(
                    onDismissRequest = { showSubmitModal = false },
                    containerColor = nk.surface,
                    title = {
                        Text("Submit CBT Test?", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CompactStatTile("Answered", "$answeredCnt", Modifier.weight(1f))
                                CompactStatTile("Not Answered", "$notAnsweredCnt", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CompactStatTile("Marked Review", "$markedCnt", Modifier.weight(1f))
                                CompactStatTile("Not Visited", "$notVisitedCnt", Modifier.weight(1f))
                            }
                        }
                    },
                    confirmButton = {
                        OrangeGradientButton(
                            text = "Confirm Submit",
                            onClick = { submitTest() },
                            testTag = "confirm_submit_cbt_btn"
                        )
                    },
                    dismissButton = {
                        TextButton(onClick = { showSubmitModal = false }) {
                            Text("Resume Test", color = NkInfoBlue, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        }

        "result" -> {
            val payload = submittedPayload
            if (payload != null) {
                MockResultView(
                    exam = exam,
                    payload = payload,
                    orderedQuestions = orderedQuestions,
                    solutions = submittedSolutions,
                    priorExamAttempts = state.testAttempts.filter { it.examId == exam.id },
                    onNewMockTest = { onNavigate(NavRoute.MockAndPyqs(mode = "mock", examId = exam.id)) },
                    onRetakeMissed = { missedIds ->
                        onNavigate(
                            NavRoute.FreePracticeRunner(
                                examId = exam.id,
                                retakeQuestionIds = missedIds,
                                headerLabel = "Retake Missed (${missedIds.size})"
                            )
                        )
                    },
                    onOpenNotes = { chId, page -> viewModel.openNotesModal(chId, page) },
                    onReport = { qId -> viewModel.openReportModal(qId) }
                )
            }
        }
    }
}

@Composable
private fun PaletteLegendRow(l1: String, c1: Color, l2: String, c2: Color) {
    val nk = LocalNkColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(c1))
            Text(l1, color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 11.sp)
        }
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(c2))
            Text(l2, color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 11.sp)
        }
    }
}
