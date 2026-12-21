package com.naukrikit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.jsRound
import com.naukrikit.core.pct
import java.time.LocalDate

@Composable
fun AnalysisScreen() = WithQuestions { cat, questions ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val answered by student.answered.collectAsStateWithLifecycle()
    val attempts by student.attempts.collectAsStateWithLifecycle()
    if (answered.isEmpty()) {
        Page {
            item { Title(tr("Analysis", "विश्लेषण")) }
            item { EmptyBox(tr("No data yet", "अभी कोई जानकारी नहीं"), tr("Take a test or answer a few practice questions; your charts appear here.", "एक टेस्ट दें या कुछ सवाल हल करें; आपके चार्ट यहाँ दिखेंगे।")) }
        }
        return@WithQuestions
    }
    val subjects = remember(answered, questions) { tally(answered, questions) { it.subject_id }.toList().sortedByDescending { it.second.n } }
    val weak = remember(answered, questions) { tally(answered, questions) { it.chapter_id }.toList().filter { it.second.n >= 3 }.sortedBy { it.second.percent }.take(8) }
    val scores = remember(attempts) { attempts.take(12).reversed() }
    val today = LocalDate.now()
    val days = remember(answered, today) { (13 downTo 0).map { back -> today.minusDays(back.toLong()).let { d -> d to answered.count { it.day == d } } } }

    Page {
        item { Title(tr("Analysis", "विश्लेषण"), tr("Based on every test and practice question you have answered", "आपके हल किए हर टेस्ट और अभ्यास सवाल के आधार पर")) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(tr("Questions answered", "हल किए सवाल"), "${answered.size}", Modifier.weight(1f))
                    StatBox(tr("Accuracy", "सटीकता"), "${pct(answered.count { it.correct }, answered.size)}%", Modifier.weight(1f), color = nk.mark)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(tr("Avg time / question", "औसत समय / सवाल"), "${jsRound(answered.sumOf { it.time }.toDouble() / answered.size)}s", Modifier.weight(1f))
                    StatBox(tr("Tests taken", "दिए गए टेस्ट"), "${attempts.size}", Modifier.weight(1f))
                }
            }
        }
        item {
            NkCard(gap = 12.dp) {
                Txt(tr("Accuracy by subject", "विषय के हिसाब से सटीकता"), size = 17, weight = FontWeight.ExtraBold)
                for ((id, t) in subjects) {
                    val s = cat.subject(id)
                    val avg = jsRound(t.time.toDouble() / t.n)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Txt(if (s == null) id else nameIn(lg, s.name_en, s.name_hi), Modifier.weight(1f), size = 14, weight = FontWeight.Bold)
                            Txt("${t.percent}%", size = 14, weight = FontWeight.ExtraBold)
                        }
                        ProgressLine(t.percent, thick = 12.dp)
                        Txt(tr("${t.n} Qs · ${avg}s avg", "${t.n} सवाल · औसत $avg सेकंड"), size = 12, color = nk.muted)
                    }
                }
            }
        }
        item {
            NkCard(gap = 10.dp) {
                Txt(tr("Weak chapters", "कमज़ोर अध्याय"), size = 17, weight = FontWeight.ExtraBold)
                Txt(tr("Chapters with at least 3 answers, lowest accuracy first.", "कम से कम 3 उत्तर वाले अध्याय, सबसे कम सटीकता पहले।"), size = 13, color = nk.muted)
                if (weak.isEmpty()) Txt(tr("Answer a few more questions per chapter to see this.", "इसे देखने के लिए हर अध्याय के कुछ और सवाल हल करें।"), size = 14)
                for ((id, t) in weak) {
                    val c = cat.chapter(id)
                    val name = if (c == null) id else nameIn(lg, c.name_en, c.name_hi)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row {
                                Txt(name, Modifier.weight(1f), size = 14, weight = FontWeight.SemiBold)
                                Txt("${t.right}/${t.n} · ${t.percent}%", size = 14, weight = FontWeight.Bold)
                            }
                            ProgressLine(t.percent, color = percentColor(t.percent, 75, 50))
                        }
                        IconBtn(Icons.Filled.TrackChanges, tr("Practise $name", "$name का अभ्यास करें"), { go.practice(chapter = id) }, tint = nk.mark)
                    }
                }
            }
        }
        if (scores.size > 1) item {
            NkCard(gap = 10.dp) {
                Txt(tr("Test scores over time", "समय के साथ टेस्ट के अंक"), size = 17, weight = FontWeight.ExtraBold)
                ScoreLine(scores.map { pct(maxOf(0.0, it.score), it.max_score) })
            }
        }
        item {
            NkCard(gap = 10.dp) {
                Txt(tr("Questions per day (last 14 days)", "हर दिन के सवाल (पिछले 14 दिन)"), size = 17, weight = FontWeight.ExtraBold)
                DayBars(days)
            }
        }
    }
}

/** Percent of each test, oldest first, with lines at 0, 50 and 100. */
@Composable
private fun ScoreLine(values: List<Int>) {
    val c = nk
    val label = values.joinToString(", ") { "$it%" }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(160.dp), verticalArrangement = Arrangement.SpaceBetween) {
            for (t in listOf("100%", "50%", "0%")) Txt(t, size = 11, color = nk.muted)
        }
        Column(Modifier.weight(1f)) {
            Canvas(Modifier.fillMaxWidth().height(160.dp).padding(vertical = 8.dp).semantics { contentDescription = label }) {
                val step = size.width / values.size
                fun at(i: Int) = Offset(step * (i + 0.5f), size.height * (1f - values[i] / 100f))
                for (y in listOf(0f, 0.5f, 1f)) drawLine(c.border, Offset(0f, size.height * y), Offset(size.width, size.height * y), 1.dp.toPx())
                for (i in 1 until values.size) drawLine(c.mark, at(i - 1), at(i), 2.5.dp.toPx())
                for (i in values.indices) drawCircle(c.mark, 4.dp.toPx(), at(i))
            }
            Row {
                for (i in values.indices) Txt("T${i + 1}", Modifier.weight(1f), size = 10, color = nk.muted, align = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DayBars(days: List<Pair<LocalDate, Int>>) {
    val most = maxOf(1, days.maxOf { it.second })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        for ((day, n) in days) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(if (n > 0) "$n" else "", size = 10, color = nk.muted, maxLines = 1)
            val high = if (n == 0) 2.dp else (4 + 110 * n / most).dp
            Box(Modifier.fillMaxWidth().height(high).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(if (n > 0) nk.mark else nk.soft))
            Txt("${day.dayOfMonth}", size = 10, color = nk.muted, maxLines = 1)
        }
    }
}
