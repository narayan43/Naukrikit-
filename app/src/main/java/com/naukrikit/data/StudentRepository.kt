package com.naukrikit.data

import android.content.Context
import com.naukrikit.core.Fsrs
import com.naukrikit.core.JsonStore
import com.naukrikit.core.Mistake
import com.naukrikit.core.NkJson
import com.naukrikit.core.NoteRead
import com.naukrikit.core.PracticeRecord
import com.naukrikit.core.Prefs
import com.naukrikit.core.Profile
import com.naukrikit.core.RunState
import com.naukrikit.core.Settings
import com.naukrikit.core.SrsCard
import com.naukrikit.core.TestAttempt
import com.naukrikit.core.dayOf
import com.naukrikit.core.mistakesOf
import com.naukrikit.core.parseTime
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** One answered question, from a test or from practice. */
data class Answered(val qid: String, val correct: Boolean, val time: Int, val at: Long, val day: LocalDate)

fun nowIso(): String = Instant.now().truncatedTo(ChronoUnit.MILLIS).toString()

/** Everything the student does. It is saved on this phone only. Make it on a background thread: it reads files. */
class StudentRepository(context: Context) {
    private val store = JsonStore(context)
    private val strings = ListSerializer(String.serializer())

    private val profileKey = store.key("profile", Profile.serializer().nullable, null)
    private val settingsKey = store.key("settings", Settings.serializer(), Settings())
    private val prefsKey = store.key("prefs", Prefs.serializer(), Prefs())
    private val attemptsKey = store.key("attempts", ListSerializer(TestAttempt.serializer()), emptyList())
    private val practiceKey = store.key("practice", ListSerializer(PracticeRecord.serializer()), emptyList())
    private val srsKey = store.key("srs", MapSerializer(String.serializer(), SrsCard.serializer()), emptyMap())
    private val savedKey = store.key("saved", strings, emptyList())
    private val reportsKey = store.key("reports", strings, emptyList())
    private val runsKey = store.key("runs", MapSerializer(String.serializer(), RunState.serializer()), emptyMap())
    private val noteReadsKey = store.key("note_reads", MapSerializer(String.serializer(), NoteRead.serializer()), emptyMap())
    private val noteFontKey = store.key("note_font", Int.serializer(), 16)
    private val recentKey = store.key("recent_searches", strings, emptyList())

    val profile: StateFlow<Profile?> get() = profileKey.flow
    val settings: StateFlow<Settings> get() = settingsKey.flow
    val prefs: StateFlow<Prefs> get() = prefsKey.flow
    /** Newest first. */
    val attempts: StateFlow<List<TestAttempt>> get() = attemptsKey.flow
    /** Oldest first. */
    val practice: StateFlow<List<PracticeRecord>> get() = practiceKey.flow
    val srs: StateFlow<Map<String, SrsCard>> get() = srsKey.flow
    val saved: StateFlow<List<String>> get() = savedKey.flow
    val reports: StateFlow<List<String>> get() = reportsKey.flow
    val runs: StateFlow<Map<String, RunState>> get() = runsKey.flow
    val noteReads: StateFlow<Map<String, NoteRead>> get() = noteReadsKey.flow
    val noteFont: StateFlow<Int> get() = noteFontKey.flow
    val recentSearches: StateFlow<List<String>> get() = recentKey.flow

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val answered: StateFlow<List<Answered>> = combine(attemptsKey.flow, practiceKey.flow) { tests, practice ->
        val out = ArrayList<Answered>()
        for (a in tests) {
            val at = parseTime(a.submitted_at).toEpochMilli()
            val day = dayOf(a.submitted_at)
            for (x in a.answers) if (x.chosen != null) out.add(Answered(x.qid, x.correct, x.time, at, day))
        }
        for (p in practice) out.add(Answered(p.qid, p.correct, p.time, parseTime(p.at).toEpochMilli(), dayOf(p.at)))
        out.toList()
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val mistakes: StateFlow<List<Mistake>> = combine(attemptsKey.flow, practiceKey.flow) { tests, practice -> mistakesOf(tests, practice) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun setProfile(p: Profile) = profileKey.set(p)
    fun setSettings(change: (Settings) -> Settings) = settingsKey.update(change)
    fun setPrefs(change: (Prefs) -> Prefs) = prefsKey.update(change)
    fun setNoteFont(size: Int) = noteFontKey.set(size.coerceIn(14, 21))
    fun setNoteRead(chapterId: String, r: NoteRead) = noteReadsKey.update { it + (chapterId to r) }
    fun addSearch(text: String) = recentKey.update { old -> (listOf(text) + old.filter { it != text }).take(6) }

    fun toggleSaved(qid: String) = savedKey.update { if (qid in it) it - qid else listOf(qid) + it }
    fun toggleReport(qid: String) = reportsKey.update { if (qid in it) it - qid else it + qid }

    fun saveRun(testId: String, run: RunState?) = runsKey.update { if (run == null) it - testId else it + (testId to run) }

    /** One answer in Practice or on the Saved page. */
    fun answerPractice(qid: String, correct: Boolean, seconds: Int) {
        practiceKey.update { (it + PracticeRecord(qid, correct, seconds, nowIso())).takeLast(5000) }
        val rating = Fsrs.ratingFor(correct, fast = correct && seconds < 20)
        srsKey.update { it + (qid to Fsrs.next(it[qid], Instant.now(), rating)) }
    }

    /** Saves a finished test once, moves its questions in the revision plan, and forgets the unfinished copy. */
    fun finishTest(attempt: TestAttempt) {
        if (attempts.value.none { it.id == attempt.id }) {
            attemptsKey.update { (listOf(attempt) + it).take(500) }
            val now = Instant.now()
            srsKey.update { old ->
                val cards = old.toMutableMap()
                for (a in attempt.answers) if (a.chosen != null) cards[a.qid] = Fsrs.next(cards[a.qid], now, Fsrs.ratingFor(a.correct))
                cards
            }
        }
        saveRun(attempt.test_id, null)
    }

    /** For "Download my data". */
    fun exportAll(): String {
        fun <T> json(type: KSerializer<T>, value: T): JsonElement = NkJson.encodeToJsonElement(type, value)
        val all = JsonObject(
            mapOf(
                "profile" to json(Profile.serializer().nullable, profile.value),
                "settings" to json(Settings.serializer(), settings.value),
                "attempts" to json(ListSerializer(TestAttempt.serializer()), attempts.value),
                "practice" to json(ListSerializer(PracticeRecord.serializer()), practice.value),
                "srs" to json(MapSerializer(String.serializer(), SrsCard.serializer()), srs.value),
                "reports" to json(strings, reports.value),
                "saved" to json(strings, saved.value),
                "note_reads" to json(MapSerializer(String.serializer(), NoteRead.serializer()), noteReads.value),
                "prefs" to json(Prefs.serializer(), prefs.value),
            ),
        )
        return Json { prettyPrint = true }.encodeToString(JsonElement.serializer(), all)
    }

    /** Log out or delete: removes everything on this phone, except the look and language. */
    fun clearAll() {
        val look = settings.value
        store.clearAll()
        settingsKey.set(look)
    }
}
