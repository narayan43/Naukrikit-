package com.naukrikit.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naukrikit.core.Question
import com.naukrikit.core.RunState
import com.naukrikit.core.TestFile
import com.naukrikit.core.TestGroup
import com.naukrikit.core.TestSection
import com.naukrikit.core.scoreAttempt
import com.naukrikit.core.sectionsInPlay
import com.naukrikit.data.LoadState
import com.naukrikit.data.Nk
import com.naukrikit.data.nowIso
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LoadedTest(val test: TestFile, val questions: Map<String, Question>)

/**
 * One running test. Everything here runs on the main thread. The run is saved after every change, so the
 * student can always go on, also when the phone closed the app. Right answers are read only in finish().
 */
class TestVm(private val testId: String) : ViewModel() {
    private val student = checkNotNull(Nk.student.value)

    private val loadState = MutableStateFlow<LoadState<LoadedTest?>>(LoadState.Loading)
    /** Ready(null) = there is no such test. */
    val load: StateFlow<LoadState<LoadedTest?>> get() = loadState
    private val runState = MutableStateFlow<RunState?>(null)
    val run: StateFlow<RunState?> get() = runState
    private val clock = MutableStateFlow(System.currentTimeMillis())
    val now: StateFlow<Long> get() = clock
    private val resultState = MutableStateFlow<String?>(null)
    /** The attempt to open once the test is submitted. */
    val resultId: StateFlow<String?> get() = resultState

    private var finished = false
    private var foreground = false
    /** When the open question came on the screen (elapsedRealtime), or null while nobody is looking at it. */
    private var seenSince: Long? = null

    init { open() }

    fun open() {
        loadState.value = LoadState.Loading
        viewModelScope.launch {
            loadState.value = try {
                val test = Nk.content.test(testId)
                val all = Nk.content.allQuestions()
                val ids = test?.groups?.flatMap { g -> g.sections.flatMap { it.question_ids } } ?: emptyList()
                val missing = ids.filter { it !in all }
                when {
                    test == null || ids.isEmpty() -> LoadState.Ready(null)
                    missing.isNotEmpty() -> LoadState.Failed("${missing.size} questions of this test are missing (${missing.first()})")
                    else -> { restore(test); LoadState.Ready(LoadedTest(test, all)) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadState.Failed(e.message ?: e.toString())
            }
            while (runState.value != null || !finished) { delay(500); tick() }
        }
    }

    private fun test(): TestFile? = (loadState.value as? LoadState.Ready)?.value?.test
    fun groups(test: TestFile, run: RunState): List<TestGroup> = sectionsInPlay(test, run.choice)

    /** Takes up an unfinished run. A paused one gets the time that was left; any other clock kept running. */
    private fun restore(test: TestFile) {
        val saved = student.runs.value[testId] ?: return
        val group = sectionsInPlay(test, saved.choice).getOrNull(saved.groupIdx)
        val ids = group?.sections?.flatMap { it.question_ids } ?: emptyList()
        if (ids.isEmpty()) return
        val left = saved.pausedLeft
        put(
            saved.copy(
                current = if (saved.current in ids) saved.current else ids.first(),
                groupEndsAt = if (left != null) System.currentTimeMillis() + left else saved.groupEndsAt, pausedLeft = null,
            ),
        )
        seenSince = if (foreground) SystemClock.elapsedRealtime() else null
    }

    private fun put(run: RunState) {
        if (finished) return
        runState.value = run
        student.saveRun(testId, run)
    }

    /** Adds the seconds since the question came on the screen. */
    private fun bank(run: RunState): RunState {
        val since = seenSince ?: return run
        val t = SystemClock.elapsedRealtime()
        seenSince = t
        if (run.phase != "running") return run
        return run.copy(timeSpent = run.timeSpent + (run.current to (run.timeSpent[run.current] ?: 0.0) + (t - since) / 1000.0))
    }

    /** Seconds on the open question, with those not added yet. */
    fun secondsOnCurrent(run: RunState): Int {
        val since = seenSince
        val open = if (since == null) 0.0 else (SystemClock.elapsedRealtime() - since) / 1000.0
        return ((run.timeSpent[run.current] ?: 0.0) + open).toInt()
    }

    fun onForeground() {
        foreground = true
        if (runState.value != null) seenSince = SystemClock.elapsedRealtime()
        tick()
    }

    fun onBackground() {
        foreground = false
        val run = runState.value
        if (run != null && seenSince != null) put(bank(run))
        seenSince = null
    }

    private fun tick() {
        clock.value = System.currentTimeMillis()
        val run = runState.value ?: return
        if (test() != null && run.phase == "running" && run.pausedLeft == null && clock.value >= run.groupEndsAt) submitPart()
    }

    fun start(lang: String, choice: String?) {
        val test = test() ?: return
        if (runState.value != null) return
        student.setSettings { it.copy(qLang = lang) }
        val group = sectionsInPlay(test, choice).first()
        val first = group.sections.first { it.question_ids.isNotEmpty() }.question_ids.first()
        seenSince = SystemClock.elapsedRealtime()
        clock.value = System.currentTimeMillis()
        put(
            RunState(
                startedAt = nowIso(), lang = lang, choice = choice, groupEndsAt = clock.value + group.duration_sec * 1000L,
                current = first, visited = listOf(first),
            ),
        )
    }

    fun startNextPart() {
        val test = test() ?: return
        val run = runState.value ?: return
        val group = groups(test, run).getOrNull(run.groupIdx + 1) ?: return
        if (run.phase != "between") return
        val first = group.sections.first { it.question_ids.isNotEmpty() }.question_ids.first()
        seenSince = SystemClock.elapsedRealtime()
        clock.value = System.currentTimeMillis()
        put(
            run.copy(
                phase = "running", groupIdx = run.groupIdx + 1, groupEndsAt = clock.value + group.duration_sec * 1000L,
                current = first, visited = run.visited + first,
            ),
        )
    }

    private fun change(edit: (RunState) -> RunState) {
        val run = runState.value ?: return
        if (run.phase == "running" && run.pausedLeft == null) put(edit(run))
    }

    fun goTo(qid: String) = change { bank(it).copy(current = qid, visited = if (qid in it.visited) it.visited else it.visited + qid) }
    fun choose(key: String) = change { it.copy(answers = it.answers + (it.current to key)) }
    fun clear() = change { it.copy(answers = it.answers - it.current) }
    fun mark(on: Boolean) = change { it.copy(marked = if (on) (it.marked - it.current) + it.current else it.marked - it.current) }
    fun setLang(lang: String) {
        change { it.copy(lang = lang) }
        student.setSettings { it.copy(qLang = lang) }
    }

    /** Stops the clock. Only this does. */
    fun pause() {
        change { bank(it).copy(pausedLeft = maxOf(0L, it.groupEndsAt - System.currentTimeMillis())) }
        seenSince = null
    }

    fun submitPart() {
        val test = test() ?: return
        val run = runState.value ?: return
        if (finished || run.phase != "running") return
        val done = bank(run)
        if (done.groupIdx < groups(test, done).lastIndex) put(done.copy(phase = "between")) else finish(test, done)
    }

    private fun finish(test: TestFile, run: RunState) {
        if (finished) return
        finished = true
        val questions = (loadState.value as? LoadState.Ready)?.value?.questions ?: emptyMap()
        val attempt = scoreAttempt(
            id = UUID.randomUUID().toString(), test = test, questions = questions, choice = run.choice, answers = run.answers,
            marked = run.marked, timeSpent = run.timeSpent, startedAt = run.startedAt, submittedAt = nowIso(),
        )
        student.finishTest(attempt)
        resultState.value = attempt.id
    }
}

/** One question with the section it stands in. */
class Placed(val qid: String, val section: TestSection)
