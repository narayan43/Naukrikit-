package com.naukrikit.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One Json for the whole app. Unknown fields must never crash the app: the content files will gain fields later. */
val NkJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
    encodeDefaults = true
    isLenient = true
}

// ---------- content (read only, made by CsvContent.kt) ----------

/** The same text in Hindi and English. Either may be empty; use pick(). */
data class Bi(val hi: String = "", val en: String = "")

data class Subject(
    val id: String, val name_en: String = "", val name_hi: String = "", val status: String = "live",
)

data class Chapter(
    val id: String, val subject_id: String, val name_en: String = "", val name_hi: String = "", val order: Int = 0, val status: String = "live",
)

data class Category(
    val id: String, val name: String = "", val name_hi: String = "", val sort: Int = 0, val status: String = "live",
)

data class StageSection(
    val id: String, val name: String = "", val name_hi: String = "", val count: Int = 0, val subject_ids: List<String> = emptyList(),
)

data class TimeGroup(
    val code: String, val name: String = "", val name_hi: String = "", val duration_min: Int = 0, val sections: List<String> = emptyList(),
)

/** "Attempt English OR Hindi": the student answers one of these sections. */
data class Choice(
    val sections: List<String> = emptyList(), val label: String = "", val label_hi: String = "",
)

data class Stage(
    val id: String, val code: String = "", val name: String = "", val name_hi: String = "",
    val duration_min: Int = 0, val marks_correct: Double = 1.0, val marks_wrong: Double = 0.0, val pattern_questions: Int = 0,
    val sections: List<StageSection> = emptyList(), val time_groups: List<TimeGroup> = emptyList(), val choice: Choice? = null,
    val chapter_ids: List<String> = emptyList(), val mock_source: String? = null,
    /** Read it with tabsFor(). */
    val tabs: List<HubTab> = emptyList(),
)

data class Exam(
    val id: String, val name: String = "", val name_hi: String = "", val short_name: String = "", val category: String = "",
    val logo: String = "logo-default.png", val level: String = "", val status: String = "library", val hidden_notes: List<String> = emptyList(),
    val stages: List<Stage> = emptyList(), val tabs: List<HubTab> = emptyList(),
)

/** One tab of an exam page. key is used in routes: the type, or "c-<ref>" for a custom section. */
data class HubTab(val type: String, val label: String? = null, val label_hi: String? = null, val ref: String? = null) {
    val key: String get() = if (type == "custom") "c-$ref" else type
}

data class Paper(
    val id: String, val exam_id: String = "", val stage_id: String = "", val year: Int = 0, val date: String = "", val shift: Int = 0, val title: String = "",
    val status: String = "live",
)

/** One test in a list. kind: pyq_full, pyq_sectional, pyq_chapter, mock_full, mock_sectional, mock_chapter, custom. */
data class TestSummary(
    val id: String, val kind: String, val exam_id: String = "", val stage_id: String = "", val title: String = "", val title_hi: String = "",
    val year: Int? = null, val date: String? = null, val shift: Int? = null,
    val section_id: String? = null, val subject_id: String? = null, val chapter_id: String? = null, val set_no: Int? = null,
    val question_count: Int = 0, val attempt_count: Int = 0, val duration_sec: Int = 0,
    val marks_correct: Double = 1.0, val marks_wrong: Double = 0.0,
    val custom_id: String? = null, val chip: String? = null, val chip_hi: String? = null, val ord: Int? = null, val order: Double? = null,
    val manual: Boolean = false, val papers: List<String> = emptyList(), val choice: Choice? = null,
    val status: String = "live",
)

data class TestSection(val id: String, val name: String = "", val name_hi: String = "", val question_ids: List<String> = emptyList())
data class TestGroup(val code: String = "main", val name: String = "", val name_hi: String = "", val duration_sec: Int = 0, val sections: List<TestSection> = emptyList())

/** One full test: tests.csv + test_sections.csv */
data class TestFile(
    val id: String, val kind: String, val exam_id: String = "", val stage_id: String = "", val title: String = "", val title_hi: String = "",
    val question_count: Int = 0, val attempt_count: Int = 0, val duration_sec: Int = 0,
    val marks_correct: Double = 1.0, val marks_wrong: Double = 0.0, val choice: Choice? = null,
    val papers: List<String> = emptyList(), val groups: List<TestGroup> = emptyList(),
)

data class QOption(val key: String, val hi: String = "", val en: String = "", val img: String? = null)

/** images and QOption.img are file names in assets/images/ */
data class Question(
    val id: String, val paper_id: String = "", val no: Int = 0, val section_id: String = "", val subject_id: String = "", val chapter_id: String = "",
    val q: Bi = Bi(), val passage: Bi? = null, val images: List<String> = emptyList(), val options: List<QOption> = emptyList(),
    val answer: String? = null, val solution: String = "", val solution_source: String = "ai_unverified",
    val difficulty: Int? = null, val status: String = "approved", val tags: List<String> = emptyList(),
)

data class NoteFile(val chapter_id: String = "", val md: String = "", val source: String = "", val status: String = "live")

// ---------- the student's own data ----------

@Serializable data class AnswerRecord(
    val qid: String, val chosen: String? = null, val correct: Boolean = false, val time: Int = 0, val marked: Boolean = false, val section: String = "",
)

@Serializable data class TestAttempt(
    val id: String, val test_id: String, val exam_id: String = "", val stage_id: String = "", val kind: String = "", val title: String = "",
    val started_at: String = "", val submitted_at: String = "",
    val score: Double = 0.0, val max_score: Double = 0.0, val correct: Int = 0, val wrong: Int = 0, val skipped: Int = 0, val time_sec: Int = 0,
    val answers: List<AnswerRecord> = emptyList(), val choice: String? = null,
)

@Serializable data class PracticeRecord(val qid: String, val correct: Boolean, val time: Int = 0, val at: String)

@Serializable data class Profile(
    val name: String, val exams: List<String> = emptyList(), val primary: String? = null, val adult_confirmed: Boolean = false, val created_at: String = "",
)

/** theme: dark | light | system. lang = menus and labels. qLang = questions and options. font: small | medium | large */
@Serializable data class Settings(val theme: String = "dark", val lang: String = "en", val qLang: String = "hi", val font: String = "medium")

/** category: general | obc | ews | sc | st, or null. Kept on the phone only. */
@Serializable data class Prefs(val category: String? = null, val showOnBoard: Boolean = true)

@Serializable data class NoteRead(val parts: List<Int> = emptyList(), val total: Int = 0, val done: Boolean = false, val at: String = "")

/** A spaced-repetition card. state: 0 new, 1 learning, 2 review, 3 relearning. Dates are ISO text in UTC. */
@Serializable data class SrsCard(
    val due: String, val stability: Double = 0.0, val difficulty: Double = 0.0, val elapsed_days: Int = 0, val scheduled_days: Int = 0,
    val reps: Int = 0, val lapses: Int = 0, val state: Int = 0, val last_review: String? = null,
)

/** A test in progress. Saved after every change, so the phone may kill the app at any moment. */
@Serializable data class RunState(
    /** running | between (a part was submitted, the next one not started) */
    val phase: String = "running",
    val startedAt: String, val lang: String, val choice: String? = null, val groupIdx: Int = 0,
    /** When this part's time ends: System.currentTimeMillis() clock. */
    val groupEndsAt: Long,
    val current: String,
    val answers: Map<String, String> = emptyMap(), val marked: List<String> = emptyList(), val visited: List<String> = emptyList(),
    /** question id → seconds spent */
    val timeSpent: Map<String, Double> = emptyMap(),
    /** Set only while paused: milliseconds that were left. */
    val pausedLeft: Long? = null,
)
