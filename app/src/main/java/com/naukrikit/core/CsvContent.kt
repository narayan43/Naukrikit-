package com.naukrikit.core

/**
 * Reads the content CSV files. Rules of the files:
 * - UTF-8. A cell with a comma, a quote or a line break stands in "double quotes", and a quote inside is written twice.
 *   So never split a file by lines or commas. Only parseCsv() may read it.
 * - Columns are found by their NAME in the first row, never by position.
 * - A list of ids in one cell is separated by spaces. The tab list of an exam is separated by "|".
 * - The order of the rows is the order on the screen. Never sort them while reading.
 */
fun parseCsv(text: String): List<Map<String, String>> {
    val rows = ArrayList<List<String>>()
    var row = ArrayList<String>()
    val cell = StringBuilder()
    var quoted = false
    var i = if (text.startsWith("\uFEFF")) 1 else 0
    fun endCell() { row.add(cell.toString()); cell.setLength(0) }
    while (i < text.length) {
        val c = text[i]
        if (quoted) {
            if (c != '"') cell.append(c)
            else if (i + 1 < text.length && text[i + 1] == '"') { cell.append('"'); i++ }
            else quoted = false
        } else when (c) {
            '"' -> quoted = true
            ',' -> endCell()
            '\n' -> { endCell(); rows.add(row); row = ArrayList() }
            '\r' -> {}
            else -> cell.append(c)
        }
        i++
    }
    if (cell.isNotEmpty() || row.isNotEmpty()) { endCell(); rows.add(row) }
    val filled = rows.filter { r -> r.any { it.isNotEmpty() } }
    if (filled.isEmpty()) return emptyList()
    val head = filled.first()
    return filled.drop(1).map { r ->
        require(r.size == head.size) { "CSV row starting with '${r.first()}' has ${r.size} cells, expected ${head.size}" }
        head.zip(r).toMap()
    }
}

/**
 * All content. open("questions.csv") must return the text of that file.
 * Make ONE object for the whole app and use it only on a background thread. Each file is read once, when first needed.
 */
class CsvContent(private val open: (String) -> String) {
    private fun rows(name: String): List<Map<String, String>> =
        try { parseCsv(open("$name.csv")) } catch (e: Exception) { throw IllegalStateException("Cannot read $name.csv: ${e.message}", e) }

    private fun Map<String, String>.s(k: String): String = this[k] ?: ""
    private fun Map<String, String>.orNull(k: String): String? = this[k]?.ifEmpty { null }
    private fun Map<String, String>.int(k: String): Int = s(k).toIntOrNull() ?: 0
    private fun Map<String, String>.dbl(k: String): Double = s(k).toDoubleOrNull() ?: 0.0
    private fun Map<String, String>.list(k: String): List<String> = s(k).split(" ").filter { it.isNotEmpty() }
    private fun Map<String, String>.status(): String = s("status").ifEmpty { "live" }

    /** "mock|year" or, for a tab with its own name, "custom;Name;नाम;ref" */
    private fun tabs(cell: String): List<HubTab> = cell.split("|").filter { it.isNotEmpty() }.map { t ->
        val p = t.split(";")
        HubTab(p[0], p.getOrNull(1)?.ifEmpty { null }, p.getOrNull(2)?.ifEmpty { null }, p.getOrNull(3)?.ifEmpty { null })
    }

    private val notes: Map<String, NoteFile> by lazy {
        rows("notes").associate { it.s("chapter_id") to NoteFile(it.s("chapter_id"), it.s("text"), it.s("source"), it.status()) }
    }

    val catalog: Catalog by lazy {
        val subjects = rows("subjects").map { Subject(it.s("id"), it.s("name_en"), it.s("name_hi"), it.status()) }
        val chapters = rows("chapters").map { Chapter(it.s("id"), it.s("subject_id"), it.s("name_en"), it.s("name_hi"), it.int("order"), it.status()) }
        val sections = rows("stage_sections").groupBy { it.s("stage_id") }
        val stages = rows("stages").groupBy({ it.s("exam_id") }, { r ->
            val mine = sections[r.s("id")] ?: emptyList()
            val subjectIds = mine.flatMap { it.list("subject_ids") }.toSet()
            Stage(
                id = r.s("id"), code = r.s("code"), name = r.s("name_en"), name_hi = r.s("name_hi"),
                duration_min = r.int("duration_min"), marks_correct = r.dbl("marks_correct"), marks_wrong = r.dbl("marks_wrong"),
                pattern_questions = r.int("pattern_questions"),
                sections = mine.map { StageSection(it.s("section_id"), it.s("name_en"), it.s("name_hi"), it.int("question_count"), it.list("subject_ids")) },
                time_groups = mine.filter { it.s("part_code").isNotEmpty() }.groupBy { it.s("part_code") }.map { (code, l) ->
                    TimeGroup(code, l[0].s("part_name_en"), l[0].s("part_name_hi"), l[0].int("part_duration_min"), l.map { it.s("section_id") })
                },
                choice = if (r.list("choice_sections").isEmpty()) null else Choice(r.list("choice_sections"), r.s("choice_label_en"), r.s("choice_label_hi")),
                chapter_ids = chapters.filter { it.subject_id in subjectIds }.map { it.id },
                mock_source = r.orNull("mock_source"), tabs = tabs(r.s("tabs")),
            )
        })
        val choices = stages.values.flatten().associate { it.id to it.choice }
        Catalog(
            categories = rows("categories").map { Category(it.s("id"), it.s("name_en"), it.s("name_hi"), it.int("sort"), it.status()) },
            subjects = subjects, chapters = chapters,
            allExams = rows("exams").map {
                Exam(
                    id = it.s("id"), name = it.s("name_en"), name_hi = it.s("name_hi"), short_name = it.s("short_name"), category = it.s("category_id"),
                    logo = it.s("logo"), level = it.s("level"), status = it.s("status"), hidden_notes = it.list("hidden_notes"),
                    stages = stages[it.s("id")] ?: emptyList(), tabs = tabs(it.s("tabs")),
                )
            },
            allPapers = rows("papers").map { Paper(it.s("id"), it.s("exam_id"), it.s("stage_id"), it.int("year"), it.s("date"), it.int("shift"), it.s("title"), it.status()) },
            allTests = rows("tests").map {
                TestSummary(
                    id = it.s("id"), kind = it.s("kind"), exam_id = it.s("exam_id"), stage_id = it.s("stage_id"), title = it.s("title_en"), title_hi = it.s("title_hi"),
                    year = it.s("year").toIntOrNull(), date = it.orNull("date"), shift = it.s("shift").toIntOrNull(),
                    section_id = it.orNull("section_id"), subject_id = it.orNull("subject_id"), chapter_id = it.orNull("chapter_id"), set_no = it.s("set_no").toIntOrNull(),
                    question_count = it.int("question_count"), attempt_count = it.int("attempt_count"), duration_sec = it.int("duration_sec"),
                    marks_correct = it.dbl("marks_correct"), marks_wrong = it.dbl("marks_wrong"),
                    custom_id = it.orNull("custom_id"), chip = it.orNull("chip_en"), chip_hi = it.orNull("chip_hi"), ord = it.s("chip_order").toIntOrNull(),
                    order = it.s("place").toDoubleOrNull(), manual = it.s("by_hand") == "yes", papers = it.list("paper_ids"),
                    choice = if (it.s("has_choice") == "yes") choices[it.s("stage_id")] else null, status = it.status(),
                )
            },
            notes = notes.values.filter { it.status != "hidden" }.map { it.chapter_id }.toSet(),
        )
    }

    private val testSections: Map<String, List<Map<String, String>>> by lazy { rows("test_sections").groupBy { it.s("test_id") } }

    /** One full test with its question ids, or null when it does not exist or is hidden. */
    fun test(id: String): TestFile? {
        val t = catalog.test(id) ?: return null
        val groups = (testSections[id] ?: return null).groupBy { it.s("part_code") }.map { (code, l) ->
            TestGroup(
                code, l[0].s("part_name_en"), l[0].s("part_name_hi"), l[0].int("part_duration_sec"),
                l.map { TestSection(it.s("section_id"), it.s("section_name_en"), it.s("section_name_hi"), it.list("question_ids")) },
            )
        }
        return TestFile(
            id = t.id, kind = t.kind, exam_id = t.exam_id, stage_id = t.stage_id, title = t.title, title_hi = t.title_hi,
            question_count = t.question_count, attempt_count = t.attempt_count, duration_sec = t.duration_sec,
            marks_correct = t.marks_correct, marks_wrong = t.marks_wrong, choice = t.choice, papers = t.papers, groups = groups,
        )
    }

    /** Every question by its id, in file order. */
    val questions: Map<String, Question> by lazy {
        rows("questions").filter { it.s("status") != "excluded" }.map { r ->
            val passage = Bi(r.s("passage_hi"), r.s("passage_en"))
            Question(
                id = r.s("id"), paper_id = r.s("paper_id"), no = r.int("no"), section_id = r.s("section_id"), subject_id = r.s("subject_id"), chapter_id = r.s("chapter_id"),
                q = Bi(r.s("question_hi"), r.s("question_en")), passage = if (passage == Bi()) null else passage, images = r.list("images"),
                options = listOf("a", "b", "c", "d", "e").map { QOption(it, r.s("option_${it}_hi"), r.s("option_${it}_en"), r.orNull("option_${it}_image")) }
                    .filter { it.hi.isNotEmpty() || it.en.isNotEmpty() || it.img != null },
                answer = r.orNull("answer"), solution = r.s("solution"), solution_source = r.s("solution_source"),
                difficulty = r.s("difficulty").toIntOrNull(), status = r.s("status"), tags = r.list("tags"),
            )
        }.associateBy { it.id }
    }

    /** The note of a chapter, or null. */
    fun note(chapterId: String): NoteFile? = notes[chapterId]?.takeIf { it.status != "hidden" }
}
