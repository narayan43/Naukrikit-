package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogData
import com.example.data.ContentService
import com.example.model.CatalogExam
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NavRoute
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

private data class ExploreTile(
    val title: String,
    val subtitleHindi: String,
    val icon: ImageVector,
    val iconTint: Color,
    val action: () -> Unit,
    val tag: String
)

private data class HighlightSlide(
    val badge: String,
    val title: String,
    val subtitleHindi: String,
    val cta: String,
    val accent: Color,
    val target: String
)

@Composable
fun HomeScreen(
    state: NaukriKitUiState,
    onNavigate: (NavRoute) -> Unit,
    onOpenNotes: (String) -> Unit
) {
    val nk = LocalNkColors.current
    val scope = rememberCoroutineScope()
    val ongoingExams = remember { CatalogData.ONGOING_EXAM_IDS.mapNotNull { ContentService.getExamById(it) } }
    val firstExam = state.myExams.first()

    val exploreTiles = remember(state.myExams) {
        listOf(
            ExploreTile("Study", "अध्याय व नोट्स", Icons.Filled.MenuBook, NkGold, { onNavigate(NavRoute.StudyPicker) }, "tile_study"),
            ExploreTile("PYPs", "विगत वर्ष पेपर", Icons.Filled.Description, if (nk.isDark) Color.White else nk.textPrimary, { onNavigate(NavRoute.MockAndPyqs(mode = "pyqs")) }, "tile_pyps"),
            ExploreTile("Notes", "PDF कॉन्सेप्ट", Icons.Filled.EditNote, NkGold, { onOpenNotes("ch_percentage") }, "tile_notes"),
            ExploreTile("Tests", "CBT मॉक टेस्ट", Icons.Filled.BarChart, if (nk.isDark) Color.White else nk.textPrimary, { onNavigate(NavRoute.MockAndPyqs(mode = "mock")) }, "tile_tests"),
            ExploreTile("Practice", "असीमित प्रश्न", Icons.Filled.Bolt, NkGold, { onNavigate(NavRoute.PracticeHub()) }, "tile_practice"),
            ExploreTile("Analysis", "सटीकता व गति", Icons.AutoMirrored.Filled.TrendingUp, if (nk.isDark) Color.White else nk.textPrimary, { onNavigate(NavRoute.Analysis) }, "tile_analysis")
        )
    }

    val slides = remember {
        listOf(
            HighlightSlide(
                badge = "TCS iON CBT Mode",
                title = "Full CBT Mock Tests with Negative Marking",
                subtitleHindi = "असली परीक्षा टाइमर, प्रश्न पैलेट और रिएक्शन-टाइम ट्रैकिंग के साथ।",
                cta = "Start Mock Test",
                accent = NkOrangeStart,
                target = "tests"
            ),
            HighlightSlide(
                badge = "Hindi + LaTeX",
                title = "Unlimited Hindi + LaTeX Practice & Instant Solutions",
                subtitleHindi = "हर प्रश्न का चरणबद्ध हिंदी हल और ऑटो-स्क्रॉल कॉन्सेप्ट नोट्स।",
                cta = "Practice Now",
                accent = NkBlueStart,
                target = "study"
            ),
            HighlightSlide(
                badge = "0-Delay Auto-Submit",
                title = "Daily Speed Drills — Maths & Reasoning Tricks",
                subtitleHindi = "बिना Enter दबाए तेज़ गणना, वर्ग, घन और EJOTY अभ्यास।",
                cta = "Launch Speed Drill",
                accent = NkGold,
                target = "basic-practice"
            ),
            HighlightSlide(
                badge = "Exam Bank",
                title = "Chapter-Wise PDF Notes & Official PYQs",
                subtitleHindi = "RRB, SSC CGL, UP Police और ALP के पिछले वर्षों के प्रश्न।",
                cta = "Explore PYQs",
                accent = NkEmerald,
                target = "pyq"
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // 1. Top Basic Practice Hero Card
        item {
            BasicPracticeHeroCard(
                onStart = { onNavigate(NavRoute.BasicPractice()) }
            )
        }

        // 2. Explore NaukriKit (3x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXPLORE NAUKRIKIT",
                        color = nk.textMuted,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                    if (state.totalAttempted > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(NkOrangeStart.copy(alpha = 0.16f))
                                .border(1.dp, NkOrangeStart.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${state.totalAttempted} Qs • ${state.overallAccuracy}% Accuracy",
                                color = NkOrangeStart,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    exploreTiles.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { tile ->
                                NkCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(tile.tag),
                                    onClick = tile.action,
                                    cornerRadius = 14.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(nk.recessed),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = tile.title,
                                                tint = tile.iconTint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = tile.title,
                                            color = nk.textPrimary,
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = tile.subtitleHindi,
                                            color = nk.textMuted,
                                            fontFamily = DevanagariFontFamily,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Auto-Sliding Highlights / Offers Carousel (4000ms)
        item {
            val pagerState = rememberPagerState(pageCount = { slides.size })
            val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

            LaunchedEffect(isDragged, pagerState.currentPage) {
                if (!isDragged) {
                    delay(4000L)
                    val next = (pagerState.currentPage + 1) % slides.size
                    pagerState.animateScrollToPage(next)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth(),
                    pageSpacing = 12.dp
                ) { page ->
                    val s = slides[page]
                    NkCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = s.accent.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(nk.surface, s.accent.copy(alpha = if (nk.isDark) 0.14f else 0.08f))
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(s.accent.copy(alpha = 0.2f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = s.badge,
                                    color = if (s.accent == NkGold && !nk.isDark) Color(0xFFB45309) else s.accent,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = s.title,
                                color = nk.textPrimary,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = s.subtitleHindi,
                                color = nk.textSecondary,
                                fontFamily = DevanagariFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                            OrangeGradientButton(
                                text = s.cta,
                                onClick = {
                                    when (s.target) {
                                        "tests" -> onNavigate(NavRoute.MockAndPyqs(mode = "mock"))
                                        "study" -> onNavigate(NavRoute.PracticeHub())
                                        "basic-practice" -> onNavigate(NavRoute.BasicPractice())
                                        "pyq" -> onNavigate(NavRoute.MockAndPyqs(mode = "pyqs"))
                                    }
                                },
                                testTag = "carousel_cta_$page"
                            )
                        }
                    }
                }
                // Dot indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(slides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (active) NkOrangeStart else nk.textMuted.copy(alpha = 0.35f))
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }
            }
        }

        // 4. Conditional Continue Where You Left Off & Smart Coach Insights
        val hasContinue = state.activeTestCache != null || state.lastPractice != null
        val coach = state.coachInsight
        if (hasContinue || coach != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (hasContinue) {
                        val activeTest = state.activeTestCache
                        val lastPractice = state.lastPractice
                        val title = activeTest?.title ?: lastPractice?.label ?: "Resume Session"
                        val subtitle = if (activeTest != null) {
                            val mins = max(1, ((activeTest.endTimeTimestamp - System.currentTimeMillis()) / 60000L).toInt())
                            "$mins mins remaining • Active CBT Test"
                        } else {
                            "Recent Practice Session"
                        }

                        NkCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = NkBlueStart.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Continue Where You Left Off",
                                        color = NkInfoBlue,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = title,
                                        color = nk.textPrimary,
                                        fontFamily = DevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitle,
                                        color = nk.textMuted,
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp
                                    )
                                }
                                BlueGradientButton(
                                    text = "Resume >",
                                    onClick = {
                                        if (activeTest != null) {
                                            val mins = max(1, ((activeTest.endTimeTimestamp - System.currentTimeMillis()) / 60000L).toInt())
                                            onNavigate(
                                                NavRoute.MockTestRunner(
                                                    examId = activeTest.examId,
                                                    testId = activeTest.testId,
                                                    title = activeTest.title,
                                                    durationMinutes = mins,
                                                    autoStart = true
                                                )
                                            )
                                        } else if (lastPractice != null) {
                                            onNavigate(
                                                NavRoute.FreePracticeRunner(
                                                    examId = lastPractice.examId,
                                                    subjectFilter = lastPractice.subjectId,
                                                    chapterFilter = lastPractice.chapterId,
                                                    headerLabel = lastPractice.label
                                                )
                                            )
                                        }
                                    },
                                    testTag = "continue_resume_btn"
                                )
                            }
                        }
                    }

                    if (coach != null) {
                        NkCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = NkOrangeStart.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Psychology, contentDescription = null, tint = NkOrangeStart)
                                    Text(
                                        text = "Smart Coach Insights",
                                        color = NkOrangeStart,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                Text(
                                    text = coach.message,
                                    color = nk.textPrimary,
                                    fontFamily = DevanagariFontFamily,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp
                                )
                                OrangeGradientButton(
                                    text = coach.ctaLabel,
                                    onClick = {
                                        when (coach.targetAction) {
                                            "basic-practice" -> onNavigate(NavRoute.BasicPractice())
                                            "practice" -> onNavigate(NavRoute.PracticeHub())
                                            "notes" -> onOpenNotes(coach.targetChapterId ?: "ch_percentage")
                                            "mock-and-pyqs" -> onNavigate(NavRoute.MockAndPyqs(mode = "mock"))
                                            else -> onNavigate(NavRoute.Analysis)
                                        }
                                    },
                                    testTag = "smart_coach_cta_btn"
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Ongoing / Trending Exams
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ONGOING EXAMS",
                        color = nk.textMuted,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NkEmerald.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Trending Now",
                            color = nk.emeraldText,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ongoingExams.forEach { exam ->
                        OngoingExamCard(
                            exam = exam,
                            onClick = { onNavigate(NavRoute.ExamHub(examId = exam.id)) }
                        )
                    }
                }
            }
        }

        // 6. My Selected Exams (Horizontal Sliding Carousel) + Add More Exams
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "MY SELECTED EXAMS (${state.myExams.size})",
                    color = nk.textMuted,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.myExams, key = { it.id }) { exam ->
                        NkCard(
                            modifier = Modifier
                                .width(265.dp)
                                .defaultMinSize(minHeight = 136.dp)
                                .testTag("selected_exam_${exam.id}"),
                            onClick = { onNavigate(NavRoute.ExamHub(examId = exam.id)) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExamBadge(exam = exam, size = ExamBadgeSize.MD)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(nk.recessed)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${exam.tests.size} Tests Ready",
                                            color = NkGold,
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = "Open >",
                                        color = NkOrangeStart,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Dashed-border + Add More Exams button
                OutlinedButton(
                    onClick = { onNavigate(NavRoute.ExamSelect) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("add_more_exams_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, NkOrangeStart.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null, tint = NkOrangeStart)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "+ Add More Exams",
                        color = NkOrangeStart,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 7. Bottom Homepage Row (2 Cards: Daily Speed Challenge + Recent Activity)
        item {
            val latestTest = state.testAttempts.firstOrNull()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Daily Speed Challenge",
                                color = nk.textPrimary,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Maths & Reasoning Auto-Drill",
                                color = nk.textMuted,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp
                            )
                        }
                        OrangeGradientButton(
                            text = "Play",
                            onClick = { onNavigate(NavRoute.BasicPractice()) },
                            testTag = "home_daily_speed_play"
                        )
                    }
                }

                NkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Recent Activity",
                                color = nk.textPrimary,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (latestTest != null) {
                                    "${latestTest.title} • Score: ${latestTest.score}/${latestTest.maxScore.toInt()} • ${latestTest.accuracy}% Accuracy"
                                } else {
                                    "Start your first CBT Mock or Practice set for ${firstExam.shortName}"
                                },
                                color = nk.textMuted,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BlueGradientButton(
                            text = "Resume",
                            onClick = {
                                if (latestTest != null) {
                                    onNavigate(NavRoute.Analysis)
                                } else {
                                    onNavigate(NavRoute.ExamHub(examId = firstExam.id))
                                }
                            },
                            testTag = "home_recent_resume"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BasicPracticeHeroCard(onStart: () -> Unit) {
    val nk = LocalNkColors.current
    val chips = listOf("+", "−", "×", "÷", "√", "x²", "x³", "A = 1")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (nk.isDark) {
                    Brush.linearGradient(
                        listOf(Color(0xFF101A3B), Color(0xFF1B2459), Color(0x667C2D12))
                    )
                } else {
                    Brush.linearGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFEFF6FF), Color(0xFFFFF7ED))
                    )
                }
            )
            .border(1.dp, nk.border, RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chips.forEach { sym ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (nk.isDark) Color(0xE609112E) else Color(0xFF0F172A))
                            .border(1.dp, NkGold.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = sym,
                            color = NkGold,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Text(
                text = "Basic Calculation & Speed Drills",
                color = nk.textPrimary,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp
            )
            Text(
                text = "Auto-submit mental math, roots, squares & alphabet numbering",
                color = nk.textSecondary,
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            OrangeGradientButton(
                text = "Start Basic Calculation Practice →",
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                testTag = "hero_basic_practice_btn"
            )
        }
    }
}

@Composable
private fun OngoingExamCard(
    exam: CatalogExam,
    onClick: () -> Unit
) {
    val nk = LocalNkColors.current
    val negLabel = if (exam.negativeMarks > 0.0) "-${exam.negativeMarks}" else "No Negative"
    NkCard(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 124.dp)
            .testTag("ongoing_exam_${exam.id}"),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ExamBadge(exam = exam, size = ExamBadgeSize.MD, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(nk.recessed)
                        .border(1.dp, nk.border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = exam.category,
                        color = NkInfoBlue,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${exam.papersCount} Papers • +${exam.positiveMarks}/$negLabel",
                    color = nk.textMuted,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Explore",
                        color = NkOrangeStart,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = NkOrangeStart,
                        modifier = Modifier.size(15.dp).padding(start = 2.dp)
                    )
                }
            }
        }
    }
}
