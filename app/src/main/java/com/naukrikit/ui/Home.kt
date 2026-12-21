package com.naukrikit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.Fsrs
import com.naukrikit.core.Question
import com.naukrikit.core.byPlace
import com.naukrikit.core.fmtTime
import com.naukrikit.core.parseTime
import com.naukrikit.core.pct
import com.naukrikit.core.streakDays
import com.naukrikit.data.Answered
import java.time.LocalDate

/** Questions a day the student aims for. */
private const val DAILY_GOAL = 50

/** Right answers and all answers of one chapter or subject. */
data class Tally(val n: Int = 0, val right: Int = 0, val time: Int = 0) {
    val percent: Int get() = pct(right, n)
}

/** Results by chapter, or by another part of the question. */
fun tally(answered: List<Answered>, questions: Map<String, Question>, keyOf: (Question) -> String): Map<String, Tally> {
    val out = LinkedHashMap<String, Tally>()
    for (a in answered) {
        val q = questions[a.qid] ?: continue
        val old = out[keyOf(q)] ?: Tally()
        out[keyOf(q)] = Tally(old.n + 1, old.right + (if (a.correct) 1 else 0), old.time + a.time)
    }
    return out
}

@Composable
fun HomeScreen() = WithCatalog { cat ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val profile by student.profile.collectAsStateWithLifecycle()
    val attempts by student.attempts.collectAsStateWithLifecycle()
    val answered by student.answered.collectAsStateWithLifecycle()
    val mistakes by student.mistakes.collectAsStateWithLifecycle()
    val srs by student.srs.collectAsStateWithLifecycle()
    val runs by student.runs.collectAsStateWithLifecycle()
    val questions = questionsOrEmpty()

    val mine = (profile?.exams ?: emptyList()).mapNotNull { cat.exam(it) }
    val primary = cat.exam(profile?.primary) ?: mine.firstOrNull() ?: cat.exams.firstOrNull()
    if (primary == null) {
        Page { item { EmptyBox(tr("No exams are open yet", "अभी कोई परीक्षा खुली नहीं है"), tr("Please check back soon.", "कृपया थोड़ी देर बाद देखें।")) } }
        return@WithCatalog
    }
    val tests = remember(cat, primary) { cat.tests.filter { it.exam_id == primary.id } }
    val doneIds = remember(attempts) { attempts.map { it.test_id }.toSet() }
    val done = tests.count { it.id in doneIds }
    val mocks = tests.count { it.kind.startsWith("mock") }
    val papers = tests.count { it.kind == "pyq_full" }
    val today = LocalDate.now()
    val todayQs = answered.count { it.day == today }
    val days = remember(answered, today) { streakDays(answered.map { it.day }.toSet(), today) }
    val accuracy = pct(answered.count { it.correct }, answered.size)
    val resume = runs.keys.firstNotNullOfOrNull { cat.test(it) }
    val next = byPlace(tests.filter { it.kind == "mock_full" && it.id !in doneIds }).firstOrNull() ?: tests.firstOrNull { it.id !in doneIds }
    val due = srs.values.count { Fsrs.isDue(it) }
    val weak = remember(answered, questions) {
        tally(answered, questions) { it.chapter_id }.filterValues { it.n >= 3 }.minByOrNull { it.value.percent }
    }
    val weakChapter = cat.chapter(weak?.key)
    val weekAgo = System.currentTimeMillis() - 7 * 86_400_000L
    val weekTests = attempts.filter { parseTime(it.submitted_at).toEpochMilli() >= weekAgo }
    val weekQs = answered.count { it.at >= weekAgo }
    val others = mine.filter { it.id != primary.id }

    Page {
        item {
            val line = nk.line
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(nk.card)
                    .drawBehind {
                        drawRoundRect(
                            line, cornerRadius = CornerRadius(16.dp.toPx()),
                            style = Stroke(1.dp.toPx() * 2, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                        )
                    }
                    .clickable(role = Role.Button) { go.onboarding() }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExamLogo(primary.logo, primary.short_name, 42.dp)
                Column(Modifier.weight(1f)) {
                    val stage = primary.stages.firstOrNull()
                    val facts = if (stage == null) "" else " · ${stage.pattern_questions} ${tr("Qs", "प्रश्न")} · ${stage.duration_min} ${tr("min", "मिनट")}"
                    Txt(tr("My prep", "मेरी तैयारी") + facts, size = 13, color = nk.muted)
                    Txt(nameIn(lg, primary.name, primary.name_hi), size = 17, weight = FontWeight.ExtraBold)
                }
                Txt(tr("Change", "बदलें"), size = 14, weight = FontWeight.Bold, color = nk.mark)
            }
        }
        item {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigCard(
                    Modifier.weight(1f), Icons.AutoMirrored.Filled.Assignment, nk.accent, nk.onAccent, Color.Black, nk.accent,
                    if (mocks > 0) "$mocks ${tr(if (mocks == 1) "test" else "tests", "टेस्ट")}" else tr("Coming soon", "जल्द आ रहा है"),
                    tr("Mock Test", "मॉक टेस्ट"), tr("Full · Sectional · Chapter", "फुल · सेक्शनल · अध्याय"), tr("Start", "शुरू करो"),
                ) { go.exam(primary.id, "mock") }
                BigCard(
                    Modifier.weight(1f), Icons.Filled.Description, nk.hero, nk.heroText, nk.accent, nk.onAccent,
                    if (papers > 0) "$papers ${tr(if (papers == 1) "paper" else "papers", "पेपर")}" else tr("Coming soon", "जल्द आ रहा है"),
                    tr("Previous Papers", "पिछले साल के पेपर"), tr("By year · by subject", "साल · विषय के हिसाब से"), tr("Open", "खोलो"),
                ) { go.exam(primary.id, "year") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HalfButton(Icons.Filled.TrackChanges, tr("Practice", "अभ्यास"), Modifier.weight(1f)) { go.practice(exam = primary.id) }
                HalfButton(Icons.AutoMirrored.Filled.MenuBook, tr("Notes", "नोट्स"), Modifier.weight(1f)) { go.study(exam = primary.id) }
            }
        }
        item { DoneLine(done, tests.size) }
        item {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Title(tr("Ready for today's practice?", "आज की तैयारी शुरू करें?"), "${tr("Hello", "नमस्ते")}, ${profile?.name ?: ""}", Modifier.weight(1f))
                if (days > 0) Row(
                    Modifier.clip(CircleShape).background(nk.card).border(1.dp, nk.border, CircleShape).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, null, Modifier.size(18.dp), tint = nk.mark)
                    Txt("$days ${tr(if (days == 1) "day" else "days", "दिन")}", size = 14, weight = FontWeight.Bold)
                }
            }
        }
        item {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox(tr("Today", "आज"), "$todayQs", Modifier.weight(1f).fillMaxHeight(), " ${tr("Qs", "प्रश्न")}")
                StatBox(
                    tr("Accuracy", "सटीकता"), if (answered.isEmpty()) "—" else "$accuracy%", Modifier.weight(1f).fillMaxHeight(),
                    color = if (answered.isNotEmpty() && accuracy >= 60) nk.success else nk.text,
                )
                StatBox(tr("Daily goal", "रोज़ का लक्ष्य"), "${minOf(todayQs, DAILY_GOAL)}", Modifier.weight(1f).fillMaxHeight(), "/$DAILY_GOAL")
            }
        }
        if (resume != null) item {
            val run = runs[resume.id]
            NkCard(border = nk.mark, onClick = { go.test(resume.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBox(Icons.Filled.PauseCircle)
                    Column(Modifier.weight(1f)) {
                        Txt(tr("Unfinished test", "अधूरा टेस्ट"), size = 13, color = nk.muted)
                        Txt(nameIn(lg, resume.title, resume.title_hi), weight = FontWeight.Bold)
                        if (run != null) Txt(
                            "${fmtTime((run.msLeft() / 1000).toInt())} ${tr("left", "बाकी")} · ${run.answers.size} / ${resume.attempt_count} ${tr("answered", "हल किए")}",
                            size = 13, color = nk.muted,
                        )
                    }
                    Txt(tr("Resume", "जारी रखें"), size = 14, weight = FontWeight.Bold, color = nk.mark)
                }
            }
        }
        if (next != null) {
            item { Heading(tr("Suggested next test", "अगला सुझाया टेस्ट")) }
            item {
                NkCard(gap = 4.dp) {
                    Txt(kindLabel(next.kind).uppercase(), size = 12, weight = FontWeight.ExtraBold, color = nk.mark)
                    Txt(nameIn(lg, next.title, next.title_hi), weight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Txt(testFacts(next), Modifier.weight(1f), size = 13, color = nk.muted)
                        OutlineButton(tr("Start", "शुरू करें"), { go.test(next.id) })
                    }
                }
            }
        }
        if (due > 0 || mistakes.isNotEmpty() || weakChapter != null) {
            item { Heading(tr("Practice for you", "आपके लिए अभ्यास")) }
            if (due > 0) item {
                RowLink(tr("Revise $due questions", "$due सवाल दोहराएँ"), tr("Due today from your past mistakes", "पिछली गलतियों से, आज के लिए"), { go.practice(due = true) }) {
                    IconBox(Icons.Filled.Repeat)
                }
            }
            if (mistakes.isNotEmpty()) item {
                val n = mistakes.size
                RowLink(
                    tr("Fix $n ${if (n == 1) "mistake" else "mistakes"}", "$n गलतियाँ सुधारें"), tr("Wrong answers from tests and practice", "टेस्ट और अभ्यास के गलत उत्तर"),
                    { go.saved("mistakes") },
                ) { IconBox(Icons.Filled.Cancel, nk.danger) }
            }
            if (weakChapter != null && weak != null) item {
                RowLink(
                    "${tr("Weak chapter", "कमज़ोर अध्याय")}: ${nameIn(lg, weakChapter.name_en, weakChapter.name_hi)}",
                    "${weak.value.percent}% ${tr("correct", "सही")} · ${weak.value.n} ${tr("answered", "हल किए")}", { go.practice(chapter = weakChapter.id) },
                ) { IconBox(Icons.AutoMirrored.Filled.TrendingUp, nk.danger) }
            }
        }
        if (attempts.isNotEmpty()) {
            item { HeadingWithLink(tr("This week", "इस हफ़्ते"), tr("Analysis", "विश्लेषण")) { go.main("analysis") } }
            item {
                val best = weekTests.maxOfOrNull { pct(maxOf(0.0, it.score), it.max_score) }
                NkCard {
                    Row {
                        WeekStat("${weekTests.size}", tr("Tests", "टेस्ट"), Modifier.weight(1f))
                        WeekStat("$weekQs", tr("Questions", "सवाल"), Modifier.weight(1f))
                        WeekStat(if (best == null) "—" else "$best%", tr("Best score", "सबसे अच्छा"), Modifier.weight(1f))
                    }
                }
            }
        }
        item { HeadingWithLink(tr("My exams", "मेरी परीक्षाएँ"), "+ " + tr("Add exam", "परीक्षा जोड़ें")) { go.onboarding() } }
        if (others.isEmpty()) item { Txt(tr("Preparing for more than one exam? Add it here.", "एक से ज़्यादा परीक्षा की तैयारी? यहाँ जोड़ें।"), size = 14, color = nk.muted) }
        for (ex in others) item(key = "exam-${ex.id}") {
            val all = cat.tests.filter { it.exam_id == ex.id }
            val n = all.count { it.id in doneIds }
            RowLink(
                nameIn(lg, ex.name, ex.name_hi), if (n > 0) "$n / ${all.size} ${tr("tests", "टेस्ट")}" else tr("Not started", "शुरू नहीं किया"), { go.exam(ex.id) },
            ) { ExamLogo(ex.logo, ex.short_name, 40.dp) }
        }
    }
}

@Composable
private fun BigCard(
    modifier: Modifier, icon: ImageVector, back: Color, ink: Color, buttonBack: Color, buttonInk: Color,
    count: String, title: String, sub: String, button: String, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.fillMaxHeight().clip(shape).background(back).border(1.dp, if (nk.isLight) nk.ctaEdge else nk.border, shape).clickable(role = Role.Button, onClick = onClick)) {
        Icon(icon, null, Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-6).dp).size(84.dp), tint = ink.copy(alpha = 0.15f))
        Column(Modifier.fillMaxWidth().fillMaxHeight().padding(16.dp)) {
            Txt(count, size = 14, weight = FontWeight.Bold, color = ink)
            Txt(title, size = 21, weight = FontWeight.Black, color = ink)
            Txt(sub, size = 13, weight = FontWeight.SemiBold, color = ink)
            Spacer(Modifier.weight(1f).heightIn(min = 10.dp))
            Row(
                Modifier.padding(top = 10.dp).clip(CircleShape).background(buttonBack).padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Txt(button, size = 15, weight = FontWeight.ExtraBold, color = buttonInk)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp), tint = buttonInk)
            }
        }
    }
}

@Composable
private fun HalfButton(icon: ImageVector, text: String, modifier: Modifier, onClick: () -> Unit) {
    NkCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = nk.mark)
            Txt(text, weight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WeekStat(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Txt(value, size = 20, weight = FontWeight.Black)
        Txt(label, size = 13, color = nk.muted, align = TextAlign.Center)
    }
}
