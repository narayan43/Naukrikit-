package com.naukrikit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.RunState
import com.naukrikit.core.TestSummary
import com.naukrikit.core.jsRound
import com.naukrikit.core.num

/** Milliseconds left in the open part of an unfinished test. */
fun RunState.msLeft(now: Long = System.currentTimeMillis()): Long = maxOf(0L, pausedLeft ?: (groupEndsAt - now))

fun minutesOf(seconds: Int): Long = jsRound(seconds / 60.0)

/** "80 Qs · 60 min · 160 marks" */
@Composable
fun testFacts(t: TestSummary): String =
    "${t.attempt_count} ${tr("Qs", "प्रश्न")} · ${minutesOf(t.duration_sec)} ${tr("min", "मिनट")} · ${num(t.attempt_count * t.marks_correct)} ${tr("marks", "अंक")}"

@Composable
fun kindLabel(kind: String): String = when (kind) {
    "pyq_full" -> tr("Previous year paper", "पिछले वर्ष का पेपर")
    "pyq_sectional" -> tr("PYQ sectional", "PYQ सेक्शनल")
    "pyq_chapter" -> tr("PYQ chapter-wise", "PYQ अध्यायवार")
    "mock_full" -> tr("Full mock", "फुल मॉक")
    "mock_sectional" -> tr("Sectional mock", "सेक्शनल मॉक")
    "mock_chapter" -> tr("Chapter practice set", "अध्याय अभ्यास सेट")
    else -> tr("Practice test", "अभ्यास टेस्ट")
}

/** One test in a list. n = its number, tag = the exam's name when the list mixes exams, onOpen = called just before it opens. */
@Composable
fun TestRow(t: TestSummary, n: Int? = null, tag: String? = null, onOpen: () -> Unit = {}) {
    val student = LocalStudent.current
    val go = LocalGo.current
    val attempts by student.attempts.collectAsStateWithLifecycle()
    val runs by student.runs.collectAsStateWithLifecycle()
    val last = attempts.firstOrNull { it.test_id == t.id }
    val run = runs[t.id]
    val number = n?.toString()?.padStart(2, '0') ?: "·"
    val left = if (run == null) 0L else minutesOf((run.msLeft() / 1000).toInt())
    val facts = listOfNotNull(
        tag, testFacts(t),
        when {
            run != null -> tr("$left min left", "$left मिनट बाकी")
            last != null -> "${tr("scored", "मिले")} ${num(last.score)}/${num(last.max_score)}"
            else -> null
        },
    )
    NkCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                run != null -> Tile(number, tr("paused", "रुका"))
                last != null -> Tile(num(maxOf(0.0, last.score)), "/${num(last.max_score)}", nk.successTint, nk.success)
                else -> Tile(number)
            }
            Column(Modifier.weight(1f)) {
                Txt(nameIn(lang, t.title, t.title_hi), size = 15, weight = FontWeight.Bold)
                Txt(facts.joinToString(" · "), size = 13, color = nk.muted)
            }
            when {
                run != null -> MainButton(tr("Resume", "जारी रखें"), { onOpen(); go.test(t.id) })
                last != null -> OutlineButton(tr("Result", "नतीजा"), { onOpen(); go.result(last.id) }, ink = nk.text, edge = nk.line)
                else -> OutlineButton(tr("Start", "शुरू करें"), { onOpen(); go.test(t.id) })
            }
        }
    }
}
