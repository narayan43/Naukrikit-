package com.naukrikit.ui

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.naukrikit.core.Catalog
import com.naukrikit.core.Fsrs
import com.naukrikit.core.Question
import com.naukrikit.core.mistakesOf
import com.naukrikit.core.parseTime
import com.naukrikit.data.Nk

/** null = everything. diff: all, easy, medium, hard. set: "saved" or "mistakes" = the student's own list. */
data class PracticeFilter(
    val exam: String? = null, val subject: String? = null, val chapter: String? = null, val diff: String = "all", val due: Boolean = false, val set: String? = null,
)

/** One page of the pager. The same question can come twice, so each page has its own key. */
data class PracticePage(val key: Int, val qid: String)
data class PracticeAnswer(val chosen: String, val correct: Boolean, val time: Int)

class PracticeVm(first: PracticeFilter, private val cat: Catalog, private val questions: Map<String, Question>) : ViewModel() {
    private val student = checkNotNull(Nk.student.value)

    var filter by mutableStateOf(first)
        private set
    /** Goes up when a new list is made: the pager then starts at the top again. */
    var session by mutableIntStateOf(0)
        private set
    val pages = mutableStateListOf<PracticePage>()
    val answers = mutableStateMapOf<Int, PracticeAnswer>()
    val skipped = mutableStateMapOf<Int, Boolean>()

    private var nextKey = 0
    private var position = 0
    private val seenAt = HashMap<Int, Long>()
    /** The saved or wrong questions, read once, so answering does not pull questions out from under the student. */
    private var own: List<String> = emptyList()

    val examId: String?
        get() = (cat.exam(filter.exam) ?: cat.exam(student.profile.value?.primary) ?: cat.exams.firstOrNull())?.id

    /** The chapters that can be chosen with the open exam or list. */
    var syllabus: Set<String> = emptySet()
        private set

    init { build() }

    fun change(f: PracticeFilter) {
        if (f == filter) return
        filter = f
        build()
    }

    private fun build() {
        val f = filter
        if (f.set != null && own.isEmpty()) {
            own = if (f.set == "saved") student.saved.value else mistakesOf(student.attempts.value, student.practice.value).map { it.qid }
        }
        syllabus = if (f.set != null) own.mapNotNull { questions[it]?.chapter_id }.toSet()
        else cat.exam(examId)?.stages?.flatMap { it.chapter_ids }?.toSet() ?: emptySet()
        val shown = cat.shownChapters.map { it.id }.toSet()
        val levels = when (f.diff) { "easy" -> 1..2; "medium" -> 3..3; "hard" -> 4..5; else -> 0..9 }
        val pool = questions.values.filter { q ->
            q.answer != null && q.chapter_id in syllabus && q.chapter_id in shown && (f.subject == null || q.subject_id == f.subject) &&
                (f.chapter == null || q.chapter_id == f.chapter) && (q.difficulty ?: 3) in levels
        }
        val queue = if (f.set != null) {
            val ids = pool.map { it.id }.toSet()
            own.filter { it in ids }
        } else {
            val cards = student.srs.value
            val due = pool.filter { Fsrs.isDue(cards[it.id]) }.sortedBy { parseTime(cards.getValue(it.id).due) }
            val fresh = if (f.due) emptyList() else pool.filter { it.id !in cards }.shuffled()
            (due + fresh).map { it.id }
        }
        pages.clear()
        pages.addAll(queue.map { PracticePage(nextKey++, it) })
        answers.clear()
        skipped.clear()
        seenAt.clear()
        position = 0
        session++
    }

    /** The pager stopped at this page. Pages passed without an answer count as skipped. */
    fun onPage(index: Int) {
        for (i in position until minOf(index, pages.size)) if (pages[i].key !in answers) skipped[pages[i].key] = true
        position = index
        pages.getOrNull(index)?.let { p -> if (p.key !in seenAt) seenAt[p.key] = SystemClock.elapsedRealtime() }
    }

    fun answer(page: PracticePage, chosen: String) {
        val q = questions[page.qid] ?: return
        if (page.key in answers) return
        val now = SystemClock.elapsedRealtime()
        val time = ((now - (seenAt[page.key] ?: now) + 500) / 1000).toInt().coerceIn(0, 3600)
        val correct = chosen == q.answer
        answers[page.key] = PracticeAnswer(chosen, correct, time)
        skipped.remove(page.key)
        student.answerPractice(q.id, correct, time)
        if (!correct) {
            val i = pages.indexOfFirst { it.key == page.key }
            pages.add(minOf(pages.size, i + 6), PracticePage(nextKey++, q.id))
        }
    }
}
