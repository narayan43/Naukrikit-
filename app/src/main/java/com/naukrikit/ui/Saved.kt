package com.naukrikit.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.Question
import com.naukrikit.core.capSeconds
import com.naukrikit.core.fmtTime
import com.naukrikit.core.num
import com.naukrikit.core.parseTime
import com.naukrikit.core.pct
import java.time.Instant
import java.time.ZoneId

private const val PAGE = 20

private class Listed(val q: Question, val at: Long)
private class Reply(val chosen: String, val correct: Boolean, val at: Long)

private fun localDate(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

@Composable
fun SavedScreen(firstTab: String?) = WithQuestions { cat, questions ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val saved by student.saved.collectAsStateWithLifecycle()
    val mistakes by student.mistakes.collectAsStateWithLifecycle()
    val settings by student.settings.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(if (firstTab == "mistakes") "mistakes" else "saved") }
    var subjectId by rememberSaveable { mutableStateOf("") }
    var chapterId by rememberSaveable { mutableStateOf("") }
    var shown by rememberSaveable { mutableIntStateOf(PAGE) }
    // Answers given on this visit. A mistake answered right stays on the screen, with its solution, until the student leaves the list.
    val replies = remember(tab) { mutableStateMapOf<String, Reply>() }
    var since by remember(tab) { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val byId = remember(cat, questions) {
        val chapters = cat.shownChapters.map { it.id }.toSet()
        questions.filterValues { it.answer != null && it.chapter_id in chapters }
    }
    val savedList = saved.mapNotNull { id -> byId[id]?.let { Listed(it, 0) } }
    val wrongList = mistakes.mapNotNull { m -> byId[m.qid]?.let { Listed(it, m.at) } }
    val live = if (tab == "saved") savedList else wrongList
    val items = if (tab == "saved") savedList else {
        (wrongList.filter { it.q.id !in replies } + replies.entries.mapNotNull { (id, r) -> byId[id]?.let { Listed(it, r.at) } }).sortedByDescending { it.at }
    }
    val subjects = cat.subjects.filter { s -> items.any { it.q.subject_id == s.id } }
    val subject = subjects.firstOrNull { it.id == subjectId }?.id ?: ""
    val inSubject = items.filter { subject.isEmpty() || it.q.subject_id == subject }
    val chapters = cat.chapters.filter { c -> inSubject.any { it.q.chapter_id == c.id } }
    val chapter = chapters.firstOrNull { it.id == chapterId }?.id ?: ""
    val list = inSubject.filter { chapter.isEmpty() || it.q.chapter_id == chapter }
    val liveIds = live.map { it.q.id }.toSet()
    val toPractise = list.count { it.q.id in liveIds }

    fun answer(x: Listed, key: String) {
        if (x.q.id in replies) return
        val now = SystemClock.elapsedRealtime()
        val correct = key == x.q.answer
        replies[x.q.id] = Reply(key, correct, x.at)
        student.answerPractice(x.q.id, correct, capSeconds(((now - since + 500) / 1000).toInt()))
        since = now
    }

    Page {
        item { Title(tr("Saved & mistakes", "सेव किए सवाल और गलतियाँ"), tr("Answer again here, or practise the whole list", "यहीं फिर से हल करें, या पूरी सूची का अभ्यास करें")) }
        item {
            TabRow(
                listOf(TabItem("saved", tr("Saved questions", "सेव किए सवाल"), savedList.size), TabItem("mistakes", tr("My mistakes", "मेरी गलतियाँ"), wrongList.size)),
                tab, { tab = it; subjectId = ""; chapterId = ""; shown = PAGE },
            )
        }
        if (items.isEmpty()) {
            item {
                val button: @Composable () -> Unit = { MainButton(tr("Practice", "अभ्यास"), { go.practice() }) }
                if (tab == "saved") EmptyBox(
                    tr("No saved questions yet", "अभी कोई सवाल सेव नहीं है"),
                    tr("Tap Save on any question in Practice or in a test’s solutions. It will wait for you here.", "अभ्यास में या टेस्ट के हल में किसी भी सवाल पर \"सेव करें\" दबाएँ। वह यहाँ मिलेगा।"), button,
                ) else EmptyBox(
                    tr("No mistakes to fix", "सुधारने के लिए कोई गलती नहीं"),
                    tr(
                        "Questions you get wrong in tests and practice come here. Answer one right later and it leaves the list.",
                        "टेस्ट और अभ्यास में गलत हुए सवाल यहाँ आते हैं। बाद में सही हल करने पर सवाल सूची से हट जाता है।",
                    ),
                    button,
                )
            }
            return@Page
        }
        if (subjects.size > 1) item {
            ChipRow(
                listOf("" to tr("All subjects", "सभी विषय")) + subjects.map { it.id to nameIn(lg, it.name_en, it.name_hi) }, subject,
                { subjectId = it; chapterId = ""; shown = PAGE },
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChapterChoice(
                    listOf("" to tr("All chapters", "सभी अध्याय")) + chapters.map { it.id to nameIn(lg, it.name_en, it.name_hi) }, chapter, Modifier.weight(1f),
                ) { chapterId = it; shown = PAGE }
                QuestionLangButton()
            }
        }
        if (toPractise > 0) item {
            MainButton(
                tr("Practise these ($toPractise)", "इनका अभ्यास करें ($toPractise)"), { go.practice(subject = subject, chapter = chapter, set = tab) },
                Modifier.fillMaxWidth(), icon = Icons.Filled.TrackChanges,
            )
        }
        for (x in list.take(shown)) item(key = x.q.id) {
            val q = x.q
            val r = replies[q.id]
            val c = cat.chapter(q.chapter_id)
            NkCard(gap = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val wrongOn = if (tab == "mistakes") " · ${tr("wrong on", "गलत हुआ")} ${fmtDay(localDate(x.at), "d MMM", lg)}" else ""
                    Txt((if (c == null) "" else nameIn(lg, c.name_en, c.name_hi)) + wrongOn, Modifier.weight(1f), size = 13, color = nk.muted)
                    SaveButton(q.id)
                }
                QuestionBody(q, settings.qLang, r?.chosen, reveal = r != null, onChoose = if (r == null) { key -> answer(x, key) } else null)
                if (r != null) {
                    Txt(
                        when {
                            r.correct && tab == "mistakes" -> tr("Correct! It is now off your mistakes list.", "सही! यह अब आपकी गलतियों की सूची से हट गया।")
                            r.correct -> tr("Correct!", "सही!")
                            tab == "mistakes" -> tr("Not yet. It stays in this list.", "अभी नहीं। यह सूची में रहेगा।")
                            else -> tr("Not quite. It is added to My mistakes.", "गलत। यह \"मेरी गलतियाँ\" में जुड़ गया।")
                        },
                        size = 15, weight = FontWeight.ExtraBold, color = if (r.correct) nk.success else nk.danger,
                    )
                    SolutionBox(q)
                }
            }
        }
        if (list.size > shown) item {
            val more = minOf(PAGE, list.size - shown)
            OutlineButton(tr("Show $more more", "$more और दिखाएँ"), { shown += PAGE }, Modifier.fillMaxWidth())
        }
    }
}

/** Every submitted test, newest first, by month. */
@Composable
fun HistoryScreen() {
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val attempts by student.attempts.collectAsStateWithLifecycle()
    val byMonth = remember(attempts, lg) {
        attempts.map { it to localDate(parseTime(it.submitted_at).toEpochMilli()) }.sortedByDescending { it.first.submitted_at }.groupBy { fmtDay(it.second, "MMMM yyyy", lg) }
    }
    Page {
        item {
            val n = attempts.size
            Title(
                tr("Test history", "टेस्ट का इतिहास"),
                tr("$n ${if (n == 1) "attempt" else "attempts"} · tap one for its result and solutions", "$n टेस्ट दिए · नतीजा और हल देखने के लिए टैप करें"),
            )
        }
        if (attempts.isEmpty()) item { EmptyBox(tr("No tests yet", "अभी कोई टेस्ट नहीं"), tr("Your submitted tests will show here.", "आपके दिए टेस्ट यहाँ दिखेंगे।")) }
        for ((month, rows) in byMonth) {
            item(key = month) { Txt(month, size = 14, weight = FontWeight.Bold, color = nk.muted) }
            for ((a, day) in rows) item(key = a.id) {
                val p = pct(maxOf(0.0, a.score), a.max_score)
                val score = num(a.score).replace('-', '−')
                RowLink(
                    a.title,
                    "${fmtDay(day, "d MMM", lg)} · $score/${num(a.max_score)} · ${tr("${a.correct} right, ${a.wrong} wrong", "${a.correct} सही, ${a.wrong} गलत")} · ${fmtTime(a.time_sec)}",
                    { go.result(a.id) },
                ) {
                    when {
                        p >= 60 -> Tile(score, back = nk.successTint, ink = nk.success)
                        p >= 35 -> Tile(score, back = nk.warningTint, ink = nk.warning)
                        else -> Tile(score, back = nk.dangerTint, ink = nk.danger)
                    }
                }
            }
        }
    }
}
