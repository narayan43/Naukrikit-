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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogData
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.DrillGenerator
import com.example.utils.SoundHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 100% Client-Side Basic Practice Speed Drills (0 DB/network calls).
 * Features 0-delay auto-submit evaluation, numeric 3x4 & alphabet A-Z keypads, and Tricks study tab.
 */
@Composable
fun BasicPracticeScreen(
    initialSubject: String = "maths",
    initialTopicId: String = "mix_maths",
    soundEnabled: Boolean,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var subject by remember(initialSubject) { mutableStateOf(initialSubject) } // "maths" | "reasoning"
    var subTab by remember { mutableStateOf("practice") } // "practice" | "study"
    var topicId by remember(initialTopicId) { mutableStateOf(initialTopicId) }

    var question by remember(subject, topicId) { mutableStateOf(DrillGenerator.generate(subject, topicId)) }
    var userInput by remember { mutableStateOf("") }
    var feedbackState by remember { mutableStateOf("idle") } // "idle" | "correct" | "wrong"
    var questionStartMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Live HUD Stats
    var streak by remember { mutableIntStateOf(0) }
    var totalSolved by remember { mutableIntStateOf(0) }
    var totalCorrect by remember { mutableIntStateOf(0) }
    var totalResponseMs by remember { mutableLongStateOf(0L) }

    val accuracy = if (totalSolved > 0) ((totalCorrect.toDouble() / totalSolved) * 100.0).roundToInt() else 0
    val avgSec = if (totalSolved > 0) ((totalResponseMs / totalSolved.toDouble()) / 100.0).roundToInt() / 10.0 else 0.0

    fun loadNextQuestion(newSub: String = subject, newTopic: String = topicId) {
        question = DrillGenerator.generate(newSub, newTopic)
        userInput = ""
        feedbackState = "idle"
        questionStartMs = System.currentTimeMillis()
    }

    fun handleKeyInput(token: String) {
        if (feedbackState != "idle") return
        when (token) {
            "C" -> userInput = ""
            "DEL" -> if (userInput.isNotEmpty()) userInput = userInput.dropLast(1)
            else -> {
                val next = (userInput + token).uppercase()
                userInput = next
                // Exact 0-Delay Auto-Submit when input length reaches answer length
                if (next.length >= question.answer.length) {
                    val elapsed = (System.currentTimeMillis() - questionStartMs).coerceAtLeast(150L)
                    totalSolved += 1
                    totalResponseMs += elapsed
                    val isRight = next.equals(question.answer, ignoreCase = true)
                    if (isRight) {
                        totalCorrect += 1
                        streak += 1
                        feedbackState = "correct"
                        SoundHaptics.playCorrect(context, soundEnabled)
                        scope.launch {
                            delay(380L)
                            loadNextQuestion()
                        }
                    } else {
                        streak = 0
                        feedbackState = "wrong"
                        SoundHaptics.playWrong(context, soundEnabled)
                        scope.launch {
                            delay(750L)
                            loadNextQuestion()
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg)
    ) {
        // Header + Subject Switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(nk.surface)
                .border(1.dp, nk.border)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = nk.textPrimary)
                }
                Text("Basic Calculation & Speed Drills", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            // Top Subject Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(nk.recessed)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("maths" to "Maths (Quick Calc)", "reasoning" to "Reasoning (Alphabet)").forEach { (id, label) ->
                    val active = subject == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) NkOrangeStart else Color.Transparent)
                            .clickable {
                                subject = id
                                val defaultTopic = if (id == "maths") "mix_maths" else "mix_reasoning"
                                topicId = defaultTopic
                                loadNextQuestion(id, defaultTopic)
                            }
                            .padding(vertical = 9.dp)
                            .testTag("basic_subject_$id"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (active) Color.White else nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Sub-Tabs + Live HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("practice" to "Practice", "study" to "Study (Tricks)").forEach { (id, label) ->
                        val active = subTab == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) NkBlueStart else nk.recessed)
                                .clickable { subTab = id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("basic_tab_$id")
                        ) {
                            Text(label, color = if (active) Color.White else nk.textMuted, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                // Live HUD
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    HudMetric(Icons.Filled.LocalFireDepartment, "$streak", NkOrangeStart)
                    HudMetric(Icons.Filled.AccessTime, "${avgSec}s", NkGold)
                    HudMetric(Icons.Filled.CheckCircle, "$accuracy%", NkEmerald)
                }
            }
        }

        if (subTab == "practice") {
            val topics = if (subject == "maths") DrillGenerator.mathsTopics else DrillGenerator.reasoningTopics

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Topic Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    topics.forEach { t ->
                        val active = topicId == t.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NkOrangeStart else nk.surface)
                                .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    topicId = t.id
                                    loadNextQuestion(subject, t.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(t.label, color = if (active) Color.White else nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                // Prompt & Auto-Submit Display Box
                val boxBorder = when (feedbackState) {
                    "correct" -> NkEmerald
                    "wrong" -> NkRose
                    else -> NkOrangeStart.copy(alpha = 0.6f)
                }
                NkCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    borderColor = boxBorder
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = question.topicLabel.uppercase(),
                            color = NkGold,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = question.prompt,
                            color = nk.textPrimary,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 28.sp,
                            textAlign = TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(nk.recessed)
                                .border(2.dp, boxBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userInput.ifEmpty { "Type answer..." },
                                color = when {
                                    feedbackState == "correct" -> NkEmerald
                                    feedbackState == "wrong" -> NkRose
                                    userInput.isEmpty() -> nk.textMuted
                                    else -> nk.textPrimary
                                },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (userInput.isEmpty()) 15.sp else 24.sp
                            )
                        }

                        if (feedbackState == "wrong") {
                            Text(
                                text = "Answer: ${question.answer}",
                                color = NkRose,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        } else if (feedbackState == "correct") {
                            Text(
                                text = "Correct! Next...",
                                color = NkEmerald,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Custom On-Screen Mobile Keypad (3x4 Numeric or 7-col A-Z)
                if (!question.isAlphaAnswer) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "DEL")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowKeys ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowKeys.forEach { k ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (k == "C" || k == "DEL") nk.surfaceElevated else nk.surface)
                                            .border(1.dp, nk.border, RoundedCornerShape(12.dp))
                                            .clickable { handleKeyInput(k) }
                                            .testTag("keypad_$k"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (k == "DEL") {
                                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = NkRose, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text(
                                                text = k,
                                                color = if (k == "C") NkAmber else nk.textPrimary,
                                                fontFamily = InterFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 19.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val letters = ('A'..'Z').map { it.toString() }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        letters.chunked(7).forEach { rowLetters ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowLetters.forEach { ch ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(nk.surface)
                                            .border(1.dp, nk.border, RoundedCornerShape(10.dp))
                                            .clickable { handleKeyInput(ch) }
                                            .testTag("alpha_key_$ch"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(ch, color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                                repeat(7 - rowLetters.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Study (Tricks) Sub-Tab
            val tricks = remember(subject) { CatalogData.basicTricks.filter { it.subject == subject } }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tricks, key = { it.id }) { trick ->
                    NkCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(trick.title, color = NkGold, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(trick.summary, color = nk.textSecondary, fontFamily = DevanagariFontFamily, fontSize = 13.sp, lineHeight = 20.sp)
                            MathText(text = "$$${trick.formulaLatex}$$")
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NkEmerald.copy(alpha = 0.14f))
                                    .padding(10.dp)
                            ) {
                                Text("Example: ${trick.example}", color = nk.emeraldText, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                            OrangeGradientButton(
                                text = "Practice This Trick",
                                onClick = {
                                    topicId = trick.topicId
                                    subTab = "practice"
                                    loadNextQuestion(subject, trick.topicId)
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

@Composable
private fun HudMetric(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Text(value, color = tint, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
    }
}
