package com.naukrikit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.AnswerRecord
import com.naukrikit.core.Catalog
import com.naukrikit.core.Question
import com.naukrikit.core.TestAttempt
import com.naukrikit.core.TestFile
import com.naukrikit.core.num
import com.naukrikit.core.parseTime
import com.naukrikit.core.pct
import com.naukrikit.data.LoadState
import com.naukrikit.data.Nk
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/** A wrong answer given faster than this (seconds) counts as rushed. */
private const val RUSHED_SEC = 20
private const val SOLUTIONS_PAGE = 25

private fun AnswerRecord.isWrong() = chosen != null && !correct

/** What one chapter cost in this test. */
private class ChapterLoss(val id: String, val total: Int, val correct: Int, val lost: Double)

private fun chapterLosses(attempt: TestAttempt, test: TestFile, questions: Map<String, Question>): List<ChapterLoss> =
    attempt.answers.filter { it.qid in questions }.groupBy { questions.getValue(it.qid).chapter_id }.map { (id, rows) ->
        val right = rows.count { it.correct }
        ChapterLoss(id, rows.size, right, (rows.size - right) * test.marks_correct + rows.count { it.isWrong() } * test.marks_wrong)
    }.filter { it.lost > 0 }.sortedWith(compareByDescending<ChapterLoss> { it.lost }.thenBy { it.correct.toDouble() / it.total })

@Composable
fun ResultScreen(attemptId: String) = WithQuestions { cat, questions ->
    val student = LocalStudent.current
    val attempts by student.attempts.collectAsStateWithLifecycle()
    val attempt = attempts.firstOrNull { it.id == attemptId }
    if (attempt == null) {
        NotFound(tr("Result not found", "नतीजा नहीं मिला"), tr("It may have been cleared from this device.", "शायद यह इस फ़ोन से हट गया है।"))
        return@WithQuestions
    }
    val loaded by produceState<LoadState<TestFile?>>(LoadState.Loading, attempt.test_id) {
        value = try {
            LoadState.Ready(Nk.content.test(attempt.test_id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadState.Ready(null)
        }
    }
    when (val l = loaded) {
        is LoadState.Ready -> ResultPage(cat, attempt, if (attempt.answers.isEmpty()) null else l.value, questions)
        else -> Loading()
    }
}

@Composable
private fun ResultPage(cat: Catalog, attempt: TestAttempt, test: TestFile?, questions: Map<String, Question>) {
    val go = LocalGo.current
    val lg = lang
    val student = LocalStudent.current
    val settings by student.settings.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf("analysis") }
    var filter by rememberSaveable { mutableStateOf(if (attempt.wrong > 0) "wrong" else "all") }
    var shown by rememberSaveable { mutableIntStateOf(SOLUTIONS_PAGE) }
    val losses = remember(attempt, test, questions) { if (test == null) emptyList() else chapterLosses(attempt, test, questions) }
    val answers = remember(attempt, filter) {
        attempt.answers.withIndex().filter { (_, a) ->
            when (filter) { "wrong" -> a.isWrong(); "skipped" -> a.chosen == null; "correct" -> a.correct; "marked" -> a.marked; else -> true }
        }
    }

    Page(list) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Filled.ChevronLeft, tr("Back", "वापस"), { go.back() })
                Column(Modifier.weight(1f)) {
                    Txt(if (test == null) attempt.title else nameIn(lg, test.title, test.title_hi), size = 18, weight = FontWeight.ExtraBold)
                    val at = parseTime(attempt.submitted_at).atZone(ZoneId.systemDefault()).toLocalDateTime()
                    Txt("${tr("Submitted", "जमा किया")} ${fmtMoment(at, "d MMM, h:mm a", lg)}", size = 13, color = nk.muted)
                }
            }
        }
        item {
            TabRow(
                listOf(TabItem("analysis", tr("Analysis", "विश्लेषण")), TabItem("solutions", tr("Solutions", "हल")), TabItem("board", tr("Leaderboard", "लीडरबोर्ड"))),
                tab, { tab = it; scope.launch { list.scrollToItem(0) } },
            )
        }
        when (tab) {
            "analysis" -> analysis(cat, attempt, test, questions, losses, lg, go) { tab = "solutions"; scope.launch { list.scrollToItem(0) } }
            "solutions" -> {
                if (test == null) {
                    item { EmptyBox(tr("Details of this test are no longer available", "इस टेस्ट की जानकारी अब उपलब्ध नहीं है")) }
                } else {
                    item {
                        val chips = listOf(
                            Triple("all", tr("All", "सभी"), attempt.answers.size), Triple("wrong", tr("Wrong", "गलत"), attempt.wrong),
                            Triple("skipped", tr("Skipped", "छोड़े"), attempt.skipped), Triple("correct", tr("Correct", "सही"), attempt.correct),
                            Triple("marked", tr("Marked", "चिह्नित"), attempt.answers.count { it.marked }),
                        ).filter { it.first == "all" || it.third > 0 }.map { it.first to "${it.second} (${it.third})" }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChipRow(chips, filter, { filter = it; shown = SOLUTIONS_PAGE }, Modifier.weight(1f))
                            QuestionLangButton()
                        }
                    }
                    for ((i, a) in answers.take(shown)) {
                        val q = questions[a.qid] ?: continue
                        item(key = a.qid) { SolutionCard(cat, i + 1, a, q, settings.qLang) }
                    }
                    if (answers.size > shown) item {
                        val more = minOf(SOLUTIONS_PAGE, answers.size - shown)
                        OutlineButton(tr("Show $more more", "$more और दिखाएँ"), { shown += SOLUTIONS_PAGE }, Modifier.fillMaxWidth())
                    }
                    if (answers.isEmpty()) item { EmptyBox(tr("Nothing here", "यहाँ कुछ नहीं है")) }
                }
            }
            else -> item {
                NkCard(padding = 24.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconBox(Icons.Filled.EmojiEvents)
                        Txt(tr("Leaderboard is coming soon", "लीडरबोर्ड जल्द आ रहा है"), size = 18, weight = FontWeight.ExtraBold, align = TextAlign.Center)
                        Txt(
                            tr(
                                "Ranks will use every student's first attempt. Only first names will be shown, and you can hide yourself.",
                                "रैंक हर छात्र के पहले प्रयास से बनेगी। सिर्फ़ पहला नाम दिखेगा, और आप खुद को छिपा सकते हैं।",
                            ),
                            size = 14, color = nk.muted, align = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.analysis(
    cat: Catalog, attempt: TestAttempt, test: TestFile?, questions: Map<String, Question>, losses: List<ChapterLoss>, lg: String, go: Go, onSolutions: () -> Unit,
) {
    item {
        HeroCard {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Txt(tr("Your score", "आपके अंक"), size = 14, weight = FontWeight.Bold, color = nk.accent)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Txt(num(attempt.score).replace('-', '−'), size = 36, weight = FontWeight.Black, color = nk.heroText)
                        Txt(" / ${num(attempt.max_score)}", Modifier.padding(bottom = 6.dp), size = 17, weight = FontWeight.Bold, color = nk.heroSoft)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Txt(tr("Time used", "लगा समय"), size = 13, color = nk.heroSoft)
                    val of = if (test == null) "" else " / ${minutesOf(test.duration_sec)}"
                    Txt("${minutesOf(attempt.time_sec)}$of ${tr("min", "मिनट")}", size = 16, weight = FontWeight.ExtraBold, color = nk.heroText)
                }
            }
            ProgressLine(pct(maxOf(0.0, attempt.score), attempt.max_score), Modifier.padding(vertical = 12.dp), color = nk.accent, track = nk.heroTrack, thick = 8.dp)
            Txt(tr("Rank, average and cut-off are coming soon.", "रैंक, औसत और कट-ऑफ जल्द आ रहे हैं।"), size = 13, color = nk.heroSoft)
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox(tr("Correct", "सही"), "${attempt.correct}", Modifier.weight(1f), color = nk.success)
                StatBox(tr("Wrong", "गलत"), "${attempt.wrong}", Modifier.weight(1f), color = nk.danger)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox(tr("Skipped", "छोड़े"), "${attempt.skipped}", Modifier.weight(1f))
                StatBox(tr("Accuracy", "सटीकता"), "${pct(attempt.correct, attempt.correct + attempt.wrong)}%", Modifier.weight(1f), color = nk.mark)
            }
        }
    }
    if (test == null) {
        item { EmptyBox(tr("Details of this test are no longer available", "इस टेस्ट की जानकारी अब उपलब्ध नहीं है")) }
        return
    }
    val sections = test.groups.flatMap { it.sections }.filter { s -> attempt.answers.any { it.section == s.id } }
    val lost = attempt.wrong * test.marks_wrong
    if (lost > 0) item {
        val rushed = attempt.answers.filter { it.isWrong() && it.time in 1 until RUSHED_SEC }
        val most = sections.maxByOrNull { s -> rushed.count { it.section == s.id } }
        NkCard(gap = 6.dp) {
            Txt(tr("Where your marks went", "आपके अंक कहाँ गए"), weight = FontWeight.ExtraBold)
            var text = "${tr("Wrong answers cost you", "गलत उत्तरों से कटे:")} ${num(lost)} ${tr("marks", "अंक")}."
            if (rushed.isNotEmpty()) {
                text += " " + tr(
                    "${rushed.size} of the ${attempt.wrong} were answered in under $RUSHED_SEC seconds",
                    "${attempt.wrong} में से ${rushed.size} उत्तर $RUSHED_SEC सेकंड से कम में दिए गए",
                )
                if (most != null && sections.size > 1) {
                    val name = nameIn(lg, most.name, most.name_hi)
                    text += tr(", most in $name", ", ज़्यादातर $name में")
                }
                text += "."
            }
            Txt(text, size = 15)
            if (rushed.isNotEmpty()) {
                val would = num(attempt.score + rushed.size * test.marks_wrong)
                Txt(tr("Skipping those instead would have given you $would.", "उन्हें छोड़ देते तो आपके अंक $would होते।"), size = 15, weight = FontWeight.Bold)
            }
        }
    }
    item { Heading(tr("Section-wise", "भाग-वार")) }
    for (s in sections) item(key = "section-${s.id}") {
        val rows = attempt.answers.filter { it.section == s.id }
        val right = rows.count { it.correct }
        val wrong = rows.count { it.isWrong() }
        val accuracy = pct(right, right + wrong)
        NkCard(gap = 8.dp) {
            Row {
                Txt(nameIn(lg, s.name, s.name_hi), Modifier.weight(1f), size = 15, weight = FontWeight.Bold)
                Txt("${num(right * test.marks_correct - wrong * test.marks_wrong).replace('-', '−')} / ${num(rows.size * test.marks_correct)}", size = 15, weight = FontWeight.Bold)
            }
            ProgressLine(accuracy, color = percentColor(accuracy, 75, 50))
            val first = if (right + wrong > 0) "$accuracy% ${tr("Accuracy", "सटीकता")}" else tr("Not attempted", "हल नहीं किया")
            Txt("$first · ✓ $right · ✗ $wrong · ${minutesOf(rows.sumOf { it.time })} ${tr("min", "मिनट")}", size = 13, color = nk.muted)
        }
    }
    if (losses.isNotEmpty()) {
        item { Title(tr("Fix these next", "पहले इन्हें सुधारें"), tr("Chapters where you lost the most marks in this test", "जिन अध्यायों में सबसे ज़्यादा अंक कटे"), Modifier.padding(top = 8.dp)) }
        for (r in losses.take(3)) item(key = "loss-${r.id}") {
            val chapter = cat.chapter(r.id)
            val subject = cat.subject(chapter?.subject_id)
            val hasNote = r.id in cat.notes && cat.exam(attempt.exam_id)?.hidden_notes?.contains(r.id) == false
            NkCard(gap = 8.dp) {
                Txt(if (chapter == null) r.id else nameIn(lg, chapter.name_en, chapter.name_hi), weight = FontWeight.Bold)
                Txt(
                    (if (subject == null) "" else nameIn(lg, subject.name_en, subject.name_hi) + " · ") +
                        tr("${r.correct} of ${r.total} right · lost ${num(r.lost)} marks", "${r.total} में से ${r.correct} सही · ${num(r.lost)} अंक छूटे"),
                    size = 13, color = nk.muted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasNote) OutlineButton(tr("Notes", "नोट्स"), { go.note(attempt.exam_id, r.id) }, ink = nk.text, edge = nk.line)
                    OutlineButton(tr("Practice", "अभ्यास"), { go.practice(exam = attempt.exam_id, chapter = r.id) })
                }
            }
        }
    }
    item {
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MainButton(tr("View solutions", "हल देखें"), onSolutions, Modifier.weight(1f))
            OutlineButton(tr("Reattempt", "फिर से दें"), { go.test(test.id) }, Modifier.weight(1f), ink = nk.text, edge = nk.line)
        }
    }
}

/** Green from good, orange from fair, else red. For bars. */
@Composable
fun percentColor(percent: Int, good: Int, fair: Int): Color = if (percent >= good) nk.success else if (percent >= fair) nk.warningFill else nk.danger

@Composable
private fun SolutionCard(cat: Catalog, n: Int, a: AnswerRecord, q: Question, qLang: String) {
    val lg = lang
    val chapter = cat.chapter(q.chapter_id)
    NkCard(gap = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                a.correct -> Pill("Q$n · ${tr("Correct", "सही")}", nk.successTint, nk.success)
                a.chosen != null -> Pill("Q$n · ${tr("Wrong", "गलत")}", nk.dangerTint, nk.danger)
                else -> Pill("Q$n · ${tr("Skipped", "छोड़े")}")
            }
            val time = if (a.chosen != null) tr("you took ${a.time}s", "${a.time} सेकंड लगे") else tr("not answered", "उत्तर नहीं दिया")
            Txt("${if (chapter == null) q.chapter_id else nameIn(lg, chapter.name_en, chapter.name_hi)} · $time", Modifier.weight(1f), size = 13, color = nk.muted)
        }
        QuestionBody(q, qLang, a.chosen, reveal = true, onChoose = null)
        SolutionBox(q)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SaveButton(q.id)
            ReportButton(q.id, long = false)
        }
    }
}
