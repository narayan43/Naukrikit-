package com.naukrikit.core

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

// The app's rules, the same as the web app's. No Android imports here, so the unit tests run on a computer.

// ---------- small helpers ----------

/** Rounds halves up, like the web app (Kotlin's own round() rounds halves to even). */
fun jsRound(x: Double): Long = floor(x + 0.5).toLong()
fun round2(n: Double): Double = jsRound(n * 100) / 100.0
fun pct(a: Double, b: Double): Int = if (b != 0.0) jsRound(a / b * 100).toInt() else 0
fun pct(a: Int, b: Int): Int = pct(a.toDouble(), b.toDouble())

/** 2.0 → "2", 2.5 → "2.5", 0.3333 → "0.33" */
fun num(n: Double): String {
    val r = round2(n)
    return if (r == floor(r)) r.toLong().toString() else r.toString()
}

/** The text in the wanted language, or the other language when it is missing. */
fun pick(b: Bi?, lang: String): String = if (b == null) "" else if (lang == "hi") b.hi.ifEmpty { b.en } else b.en.ifEmpty { b.hi }
fun pick(o: QOption, lang: String): String = pick(Bi(o.hi, o.en), lang)

/** 65 → "01:05", 3661 → "1:01:01" */
fun fmtTime(sec: Int): String {
    val s = max(0, sec)
    val h = s / 3600
    val m = (s % 3600) / 60
    val r = s % 60
    fun two(n: Int) = n.toString().padStart(2, '0')
    return if (h > 0) "$h:${two(m)}:${two(r)}" else "${two(m)}:${two(r)}"
}

/** Reads both "…Z" (made on the phone) and "…+00:00" (from the server). */
fun parseTime(iso: String): Instant = OffsetDateTime.parse(iso).toInstant()
fun dayOf(iso: String, zone: ZoneId = ZoneId.systemDefault()): LocalDate = parseTime(iso).atZone(zone).toLocalDate()

/** Days in a row with activity, counted back from today (or from yesterday when there is nothing yet today). */
fun streakDays(days: Set<LocalDate>, today: LocalDate = LocalDate.now()): Int {
    var d = if (today in days) today else today.minusDays(1)
    var n = 0
    while (d in days) { n++; d = d.minusDays(1) }
    return n
}

// ---------- the content as students see it ----------

class Catalog(
    val categories: List<Category>, val subjects: List<Subject>, val chapters: List<Chapter>,
    allExams: List<Exam>, allPapers: List<Paper>, allTests: List<TestSummary>,
    /** Chapter ids that have a note. */
    val notes: Set<String>,
) {
    val papers: List<Paper> = allPapers.filter { it.status != "hidden" }

    /** Only live exams in a live category. Exams with status "library" or "hidden" must never be shown. */
    val exams: List<Exam> = allExams.filter { e -> e.status == "live" && categories.any { it.id == e.category && it.status == "live" } }

    private val hiddenPapers = allPapers.filter { it.status == "hidden" }.map { it.id }.toSet()
    val tests: List<TestSummary> = allTests.filter { t ->
        val fromPaper = t.kind == "pyq_full" || t.kind == "pyq_sectional"
        t.status == "live" && !(fromPaper && t.papers.any { it in hiddenPapers })
    }

    private val chapterById = chapters.associateBy { it.id }
    private val subjectById = subjects.associateBy { it.id }
    private val testById = tests.associateBy { it.id }
    private val examById = exams.associateBy { it.id }
    fun chapter(id: String?): Chapter? = chapterById[id]
    fun subject(id: String?): Subject? = subjectById[id]
    fun test(id: String?): TestSummary? = testById[id]
    fun exam(id: String?): Exam? = examById[id]

    val shownSubjects: List<Subject> = subjects.filter { it.status != "hidden" }
    val shownChapters: List<Chapter> = chapters.filter { it.status != "hidden" && subjectById[it.subject_id]?.status != "hidden" }

    /** Exams under their category headings, in order. Empty categories are left out. */
    val examsByCategory: List<Pair<Category, List<Exam>>> =
        categories.map { c -> c to exams.filter { it.category == c.id } }.filter { it.second.isNotEmpty() }
}

/** Tests with a fixed place come first, in that order. The rest keep their order. */
fun byPlace(list: List<TestSummary>): List<TestSummary> = list.sortedBy { it.order ?: 1e9 }

// ---------- taking and scoring a test ----------

/** The parts and sections this student takes: the section they did not choose is left out. */
fun sectionsInPlay(test: TestFile, choice: String?): List<TestGroup> {
    val skip = test.choice?.sections?.filter { it != choice }?.toSet() ?: emptySet()
    return test.groups.map { g -> g.copy(sections = g.sections.filter { it.id !in skip }) }
}

fun scoreAttempt(
    id: String, test: TestFile, questions: Map<String, Question>, choice: String?,
    answers: Map<String, String>, marked: Collection<String>, timeSpent: Map<String, Double>, startedAt: String, submittedAt: String,
): TestAttempt {
    val rows = sectionsInPlay(test, choice).flatMap { g ->
        g.sections.flatMap { s ->
            s.question_ids.map { qid ->
                val chosen = answers[qid]
                AnswerRecord(
                    qid = qid, chosen = chosen,
                    correct = chosen != null && chosen == questions[qid]?.answer,
                    time = jsRound(timeSpent[qid] ?: 0.0).toInt(), marked = qid in marked, section = s.id,
                )
            }
        }
    }
    val correct = rows.count { it.correct }
    val wrong = rows.count { it.chosen != null && !it.correct }
    return TestAttempt(
        id = id, test_id = test.id, exam_id = test.exam_id, stage_id = test.stage_id, kind = test.kind, title = test.title,
        started_at = startedAt, submitted_at = submittedAt,
        score = round2(correct * test.marks_correct - wrong * test.marks_wrong), max_score = round2(rows.size * test.marks_correct),
        correct = correct, wrong = wrong, skipped = rows.size - correct - wrong, time_sec = rows.sumOf { it.time },
        answers = rows, choice = choice,
    )
}

/** State of one question in a running test. */
fun questionState(run: RunState, qid: String): String {
    val answered = run.answers[qid] != null
    val marked = qid in run.marked
    return when {
        answered && marked -> "answered-marked"
        marked -> "marked"
        answered -> "answered"
        qid in run.visited -> "not-answered"
        else -> "not-visited"
    }
}

// ---------- mistakes ----------

data class Mistake(val qid: String, val at: Long)

/** Questions whose LATEST answer (test or practice) was wrong, newest first. A later right answer takes one off. */
fun mistakesOf(attempts: List<TestAttempt>, practice: List<PracticeRecord>): List<Mistake> {
    val last = LinkedHashMap<String, Pair<Boolean, Long>>()
    fun add(qid: String, correct: Boolean, at: Long) {
        val p = last[qid]
        if (p == null || at >= p.second) last[qid] = correct to at
    }
    for (a in attempts) {
        val at = parseTime(a.submitted_at).toEpochMilli()
        for (x in a.answers) if (x.chosen != null) add(x.qid, x.correct, at)
    }
    for (p in practice) add(p.qid, p.correct, parseTime(p.at).toEpochMilli())
    return last.filterValues { !it.first }.map { (qid, v) -> Mistake(qid, v.second) }.sortedByDescending { it.at }
}

// ---------- notes ----------

data class NotePart(val title: String, val md: String)
data class SplitNote(val title: String, val intro: String, val parts: List<NotePart>)

/** Splits a note at its "## " headings. */
fun splitNote(md: String): SplitNote {
    val lines = md.split("\n").toMutableList()
    val title = if (lines.first().startsWith("# ")) lines.removeAt(0).drop(2).trim() else ""
    val intro = mutableListOf<String>()
    val titles = mutableListOf<String>()
    val bodies = mutableListOf<StringBuilder>()
    for (line in lines) {
        if (line.startsWith("## ")) { titles.add(line.drop(3).trim()); bodies.add(StringBuilder()) }
        else if (bodies.isNotEmpty()) bodies.last().append(line).append("\n")
        else intro.add(line)
    }
    return SplitNote(title, intro.joinToString("\n").trim(), titles.mapIndexed { i, t -> NotePart(t, bodies[i].toString()) })
}

fun readMinutes(md: String): Int = max(1, jsRound(md.split(Regex("\\s+")).count { it.isNotEmpty() } / 180.0).toInt())

// ---------- the exam page ----------

private val TAB_LABELS = mapOf(
    "mock" to ("Full Mock" to "फुल मॉक"),
    "year" to ("Previous Year Papers" to "पिछले साल के पेपर"),
    "sectional" to ("Sectional" to "सेक्शनल"),
    "chapter" to ("Chapter Test" to "अध्याय टेस्ट"),
    "pyq_sectional" to ("PYQ by Subject" to "PYQ विषय-वार"),
    "pyq_chapter" to ("PYQ by Chapter" to "PYQ अध्याय-वार"),
    "study" to ("Notes" to "नोट्स"),
    "pyq" to ("PYQ" to "PYQ"),
    "practice" to ("Practice" to "अभ्यास"),
    "custom" to ("Practice" to "अभ्यास"),
)
private val DEFAULT_TABS = listOf("mock", "year", "sectional", "chapter", "pyq_sectional", "pyq_chapter", "study").map { HubTab(it) }

/** The stage's own tab list, else the exam's, else the default one. */
fun tabsFor(exam: Exam, stage: Stage): List<HubTab> =
    stage.tabs.ifEmpty { exam.tabs }.ifEmpty { DEFAULT_TABS }.filter { it.type in TAB_LABELS && (it.type != "custom" || it.ref != null) }

fun tabLabel(t: HubTab, lang: String): String {
    val own = if (lang == "hi") t.label_hi?.ifEmpty { null } ?: t.label else t.label
    val std = TAB_LABELS.getValue(t.type)
    return own?.ifEmpty { null } ?: if (lang == "hi") std.second else std.first
}

data class Chip(val id: String, val label: String, val count: Int)

/** Everything the list part of an exam page needs. groupOf gives the heading above a test ("" = no heading). */
data class HubList(val chips: List<Chip>, val current: String, val tests: List<TestSummary>, val groupOf: (TestSummary) -> String)

const val OTHER_CHIP = "~other"

/**
 * The tests of one tab. filter = the chip the student tapped, or null.
 * formatDate turns "2023-02-01" into "1 Feb 2023" in the app language.
 */
fun hubList(cat: Catalog, stage: Stage, tab: HubTab, filter: String?, lang: String, formatDate: (String) -> String): HubList {
    val all = cat.tests.filter { it.stage_id == stage.id }
    fun of(kind: String) = all.filter { it.kind == kind }
    val byDate = compareByDescending<TestSummary> { it.date ?: "" }.thenBy { it.shift ?: 0 }
    val order = cat.chapters.withIndex().associate { (i, c) -> c.id to i }
    val byChapter = compareBy<TestSummary>({ order[it.chapter_id] ?: Int.MAX_VALUE }, { it.set_no ?: Int.MAX_VALUE })
    val yearOf = { t: TestSummary -> t.year?.takeIf { it != 0 }?.toString() }
    val none = { _: TestSummary -> "" }

    fun chipsOf(pool: List<TestSummary>, known: List<Pair<String, String>>, keyOf: (TestSummary) -> String?): List<Chip> {
        val out = known.map { (id, label) -> Chip(id, label, pool.count { keyOf(it) == id }) }.filter { it.count > 0 }
        val rest = pool.size - out.sumOf { it.count }
        return if (rest > 0) out + Chip(OTHER_CHIP, if (lang == "hi") "अन्य" else "Other", rest) else out
    }
    fun withChips(
        pool: List<TestSummary>, known: List<Pair<String, String>>, keyOf: (TestSummary) -> String?,
        sort: Comparator<TestSummary>?, groupOf: (TestSummary) -> String,
    ): HubList {
        val chips = chipsOf(pool, known, keyOf)
        val current = chips.firstOrNull { it.id == filter }?.id ?: chips.firstOrNull()?.id ?: ""
        val named = chips.map { it.id }.toSet()
        val under = pool.filter { t -> val k = keyOf(t); if (current == OTHER_CHIP) k == null || k !in named else k == current }
        return HubList(chips, current, byPlace(if (sort == null) under else under.sortedWith(sort)), groupOf)
    }

    return when (tab.type) {
        "mock" -> HubList(emptyList(), "", byPlace(of("mock_full")), none)
        "pyq" -> HubList(emptyList(), "", byPlace(of("pyq_full").sortedWith(byDate))) { yearOf(it) ?: "" }
        "year" -> {
            val papers = of("pyq_full")
            val years = papers.mapNotNull(yearOf).distinct().sortedByDescending { it.toInt() }
            withChips(papers, years.map { it to it }, yearOf, byDate) { t -> t.date?.ifEmpty { null }?.let(formatDate) ?: "" }
        }
        "sectional", "pyq_sectional" -> {
            val pyq = tab.type == "pyq_sectional"
            val known = stage.sections.map { it.id to (if (lang == "hi") it.name_hi else it.name) }
            withChips(of(if (pyq) "pyq_sectional" else "mock_sectional"), known, { it.section_id }, byDate) { t -> if (pyq) yearOf(t) ?: "" else "" }
        }
        "chapter", "pyq_chapter" -> {
            val known = cat.subjects.map { it.id to (if (lang == "hi") it.name_hi else it.name_en) }
            val subjectOf = { t: TestSummary -> t.subject_id ?: cat.chapter(t.chapter_id)?.subject_id }
            withChips(of(if (tab.type == "chapter") "mock_chapter" else "pyq_chapter"), known, subjectOf, byChapter) { t ->
                cat.chapter(t.chapter_id)?.let { if (lang == "hi") it.name_hi else it.name_en } ?: ""
            }
        }
        "custom" -> {
            val pool = all.filter { it.kind == "custom" && it.custom_id == tab.ref }.sortedBy { it.ord ?: Int.MAX_VALUE }
            val known = LinkedHashMap<String, String>()
            for (t in pool) t.chip?.ifEmpty { null }?.let { known[it] = (if (lang == "hi") t.chip_hi?.ifEmpty { null } else null) ?: it }
            if (known.isEmpty()) HubList(emptyList(), "", byPlace(pool), none)
            else withChips(pool, known.toList(), { it.chip }, null, none)
        }
        else -> HubList(emptyList(), "", emptyList(), none) // practice, study: not test lists
    }
}

/** The number beside a tab's name. 0 = show no number. */
fun tabCount(cat: Catalog, exam: Exam, stage: Stage, tab: HubTab): Int {
    fun of(kind: String) = cat.tests.count { it.stage_id == stage.id && it.kind == kind }
    return when (tab.type) {
        "mock" -> of("mock_full")
        "pyq", "year" -> of("pyq_full")
        "sectional" -> of("mock_sectional")
        "chapter" -> of("mock_chapter")
        "pyq_sectional" -> of("pyq_sectional")
        "pyq_chapter" -> of("pyq_chapter")
        "custom" -> cat.tests.count { it.stage_id == stage.id && it.kind == "custom" && it.custom_id == tab.ref }
        "study" -> {
            val inStage = cat.shownSubjects.filter { s -> stage.sections.any { s.id in it.subject_ids } }.map { it.id }.toSet()
            cat.shownChapters.count { it.subject_id in inStage && it.id in stage.chapter_ids && it.id !in exam.hidden_notes }
        }
        else -> 0
    }
}

/** The stage an exam page opens on: the last one that has tests, else the last one. */
fun defaultStage(cat: Catalog, exam: Exam): Stage? =
    exam.stages.lastOrNull { s -> cat.tests.any { it.stage_id == s.id } } ?: exam.stages.lastOrNull()

// ---------- search ----------

/** Lower case, letters, marks and digits only. \p{M} keeps Hindi matras. */
fun searchNorm(s: String): String =
    java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFC).replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), " ").trim()

/** True when every word of the query is somewhere in the text (both already through searchNorm). */
fun searchHit(text: String, query: String): Boolean = query.split(" ").filter { it.isNotEmpty() }.let { w -> w.isNotEmpty() && w.all { it in text } }

/** Seconds counted for one answer on the Saved page, so a page left open does not spoil the averages. */
fun capSeconds(sec: Int, most: Int = 180): Int = min(most, max(0, sec))
