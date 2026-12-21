package com.naukrikit.core

import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Compares this app's rules with results made by the web app's own code (nk-vectors.json).
 * If a test fails, the app code is wrong. Never change the expected values.
 */
class NkLogicTest {
    private val v: JsonObject = NkJson.parseToJsonElement(
        javaClass.classLoader!!.getResource("nk-vectors.json")!!.readText(),
    ).jsonObject

    /** Unit tests run in the app module folder; the second path is for a run from the project root. */
    private val assets: File = listOf("src/main/assets", "app/src/main/assets").map(::File).first { File(it, "content").isDirectory }
    private fun contentFrom(change: (String, String) -> String = { _, text -> text }) =
        CsvContent { name -> change(name, File(assets, "content/$name").readText()) }
    private val content = contentFrom()
    private val catalog get() = content.catalog

    private fun JsonElement.o() = this as JsonObject
    private fun JsonObject.s(k: String) = getValue(k).jsonPrimitive.content
    private fun JsonObject.i(k: String) = getValue(k).jsonPrimitive.int
    private fun JsonObject.d(k: String) = getValue(k).jsonPrimitive.double
    private fun JsonArray.d(i: Int) = this[i].jsonPrimitive.double

    @Test fun scoresLikeTheWebApp() {
        for (row in v.getValue("score").jsonArray.map { it.o() }) {
            val test = content.test(row.s("test_id"))!!
            val a = scoreAttempt(
                id = "x", test = test, questions = content.questions, choice = (row["choice"] as? JsonPrimitive)?.contentOrNull,
                answers = row.getValue("answers").o().mapValues { it.value.jsonPrimitive.content },
                marked = row.getValue("marked").jsonArray.map { it.jsonPrimitive.content },
                timeSpent = row.getValue("timeSpent").o().mapValues { it.value.jsonPrimitive.double },
                startedAt = "2026-12-01T10:00:00.000Z", submittedAt = "2026-12-01T11:00:00.000Z",
            )
            val e = row.getValue("expect").o()
            val name = row.s("test_id")
            assertEquals(name, e.d("score"), a.score, 1e-9)
            assertEquals(name, e.d("max_score"), a.max_score, 1e-9)
            assertEquals(name, e.i("correct"), a.correct)
            assertEquals(name, e.i("wrong"), a.wrong)
            assertEquals(name, e.i("skipped"), a.skipped)
            assertEquals(name, e.i("time_sec"), a.time_sec)
            assertEquals(name, e.i("count"), a.answers.size)
            assertEquals(name, e.i("marked"), a.answers.count { it.marked })
            assertEquals(name, e.s("first"), a.answers.first().qid)
            assertEquals(name, e.s("last"), a.answers.last().qid)
        }
    }

    @Test fun revisionDatesMatchTheWebApp() {
        for ((n, history) in v.getValue("srs").jsonArray.withIndex()) {
            var card: SrsCard? = null
            for ((i, step) in history.jsonArray.map { it.o() }.withIndex()) {
                val c = Fsrs.next(card, Instant.parse(step.s("at")), step.i("rating"), fuzz = null)
                val at = "history $n step $i"
                assertEquals(at, Instant.parse(step.s("due")), Instant.parse(c.due))
                assertEquals(at, step.d("stability"), c.stability, 1e-6)
                assertEquals(at, step.d("difficulty"), c.difficulty, 1e-6)
                assertEquals(at, step.i("elapsed_days"), c.elapsed_days)
                assertEquals(at, step.i("scheduled_days"), c.scheduled_days)
                assertEquals(at, step.i("reps"), c.reps)
                assertEquals(at, step.i("lapses"), c.lapses)
                assertEquals(at, step.i("state"), c.state)
                card = c
            }
        }
    }

    @Test fun randomSpreadStaysInRange() {
        for (r in v.getValue("fuzz").jsonArray.map { it.o() }) {
            assertEquals(r.toString(), r.i("min_ivl") to r.i("max_ivl"), Fsrs.fuzzRange(r.d("interval"), r.i("elapsed"), Fsrs.MAX_DAYS))
        }
    }

    @Test fun notesSplitLikeTheWebApp() {
        for (n in v.getValue("notes").jsonArray.map { it.o() }) {
            val md = content.note(n.s("id"))!!.md
            val s = splitNote(md)
            assertEquals(n.s("title"), s.title)
            assertEquals(n.s("intro"), s.intro)
            assertEquals(n.i("minutes"), readMinutes(md))
            assertEquals(n.getValue("parts").jsonArray.map { it.jsonPrimitive.content }, s.parts.map { it.title })
            assertEquals(n.getValue("lengths").jsonArray.map { it.jsonPrimitive.int }, s.parts.map { it.md.length })
        }
    }

    @Test fun mistakesAreTheLatestWrongAnswers() {
        val m = v.getValue("mistakes").o()
        val attempts = m.getValue("attempts").jsonArray.map { e ->
            TestAttempt(id = "a", test_id = "t", submitted_at = e.o().s("submitted_at"), answers = NkJson.decodeFromJsonElement<List<AnswerRecord>>(e.o().getValue("answers")))
        }
        val practice = NkJson.decodeFromJsonElement<List<PracticeRecord>>(m.getValue("practice"))
        assertEquals(m.getValue("expect").jsonArray.map { it.jsonPrimitive.content }, mistakesOf(attempts, practice).map { it.qid })
    }

    @Test fun smallHelpers() {
        for (t in v.getValue("time").jsonArray.map { it.jsonArray }) assertEquals(t[1].jsonPrimitive.content, fmtTime(t[0].jsonPrimitive.int))
        for (t in v.getValue("pct").jsonArray.map { it.jsonArray }) assertEquals(t[2].jsonPrimitive.int, pct(t.d(0), t.d(1)))
        for (t in v.getValue("round2").jsonArray.map { it.jsonArray }) assertEquals(t.d(1), round2(t.d(0)), 1e-12)
        val today = LocalDate.of(2026, 12, 20)
        assertEquals(3, streakDays(setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(4)), today))
        assertEquals(1, streakDays(setOf(today.minusDays(1)), today))
        assertEquals(0, streakDays(setOf(today.minusDays(2)), today))
        assertEquals(LocalDate.of(2026, 12, 20), dayOf("2026-12-20T05:00:00+00:00", ZoneOffset.UTC))
    }

    @Test fun onlyLiveExamsAreShown() {
        assertEquals(listOf("up-si", "ssc-gd", "rrb-group-d", "rrb-alp"), catalog.exams.map { it.id })
        assertEquals(676, catalog.tests.size)
    }

    @Test fun examPageListsMatchTheWebApp() {
        val exam = catalog.exam("ssc-gd")!!
        val stage = defaultStage(catalog, exam)!!
        val tabs = tabsFor(exam, stage)
        assertEquals(listOf("mock", "year", "sectional", "chapter", "pyq_sectional", "pyq_chapter", "study"), tabs.map { it.key })
        assertEquals(listOf(2, 1, 5, 38, 5, 46, 87), tabs.map { tabCount(catalog, exam, stage, it) })
        for (tab in tabs.filter { it.type != "study" }) {
            val all = hubList(catalog, stage, tab, null, "en") { it }
            val total = if (all.chips.isEmpty()) all.tests.size else all.chips.sumOf { it.count }
            assertEquals(tab.key, tabCount(catalog, exam, stage, tab), total)
            for (chip in all.chips) assertEquals(chip.count, hubList(catalog, stage, tab, chip.id, "en") { it }.tests.size)
        }
        assertEquals("rrb-alp-cbt2", defaultStage(catalog, catalog.exam("rrb-alp")!!)!!.id)
    }

    @Test fun hiddenThingsStayHidden() {
        // The same files with "hidden" in the last column (status) of some rows.
        val change = mapOf("tests.csv" to "ssc-gd-cbe-mock-1,", "papers.csv" to "ssc-gd-2023-02-01-s1,", "subjects.csv" to "maths,")
        val hidden = contentFrom { name, text ->
            val start = change[name]
            if (start == null) text else text.lines().joinToString("\n") { if (it.startsWith(start)) it.removeSuffix("live") + "hidden" else it }
        }
        val c = hidden.catalog
        assertEquals(null, hidden.test("ssc-gd-cbe-mock-1"))
        assertEquals(null, c.test("ssc-gd-cbe-mock-1"))
        assertTrue(c.tests.none { it.kind == "pyq_full" && "ssc-gd-2023-02-01-s1" in it.papers })
        assertTrue(c.papers.none { it.id == "ssc-gd-2023-02-01-s1" })
        assertTrue(c.shownSubjects.none { it.id == "maths" })
        assertTrue(c.shownChapters.none { it.subject_id == "maths" })
    }

    @Test fun searchWorksInBothLanguages() {
        assertTrue(searchHit(searchNorm("Percentage प्रतिशत"), searchNorm("प्रतिशत")))
        assertTrue(searchHit(searchNorm("SSC GD Constable · 2023"), searchNorm("2023  ssc")))
        assertTrue(!searchHit(searchNorm("Percentage"), ""))
    }

    @Test fun csvReaderHandlesQuotesCommasAndLineBreaks() {
        val rows = parseCsv("\uFEFFid,text\r\n1,\"a, \"\"b\"\"\nc\"\n2,\n")
        assertEquals(listOf(mapOf("id" to "1", "text" to "a, \"b\"\nc"), mapOf("id" to "2", "text" to "")), rows)
    }

    @Test fun contentIsComplete() {
        assertEquals(519, content.questions.size)
        assertEquals(8, catalog.notes.size)
        for (t in catalog.tests) {
            val ids = content.test(t.id)!!.groups.flatMap { g -> g.sections.flatMap { it.question_ids } }
            assertEquals(t.id, t.question_count, ids.size)
            assertEquals(t.id, t.duration_sec, content.test(t.id)!!.groups.sumOf { it.duration_sec })
            assertTrue(t.id, ids.all { it in content.questions })
        }
        for (q in content.questions.values) {
            assertTrue(q.id, q.options.size >= 2 && q.options.any { it.key == q.answer })
            for (file in q.images + q.options.mapNotNull { it.img }) assertTrue(file, File(assets, "images/$file").isFile)
        }
        for (e in catalog.exams) assertTrue(e.logo, File(assets, "images/${e.logo}").isFile)
    }
}
