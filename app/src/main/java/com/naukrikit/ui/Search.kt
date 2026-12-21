package com.naukrikit.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.Catalog
import com.naukrikit.core.Chapter
import com.naukrikit.core.Exam
import com.naukrikit.core.TestSummary
import com.naukrikit.core.searchHit
import com.naukrikit.core.searchNorm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val FIRST = 6
private const val MORE = 30

private class Indexed<T>(val item: T, val text: String)
private class SearchIndex(val exams: List<Indexed<Exam>>, val chapters: List<Indexed<Chapter>>, val papers: List<Indexed<TestSummary>>, val tests: List<Indexed<TestSummary>>)
private class Found(val query: String, val exams: List<Exam>, val chapters: List<Chapter>, val papers: List<TestSummary>, val tests: List<TestSummary>) {
    val total get() = exams.size + chapters.size + papers.size + tests.size
}

/** Hindi and English names of everything a student can open; the student's own exams come first. */
private fun buildIndex(cat: Catalog, mine: List<String>): SearchIndex {
    fun rank(id: String) = mine.indexOf(id).let { if (it < 0) mine.size else it }
    val exams = cat.exams.sortedBy { rank(it.id) }
    val examText = exams.associate { it.id to searchNorm("${it.name} ${it.name_hi} ${it.short_name}") }
    val chapterText = cat.chapters.associate { it.id to searchNorm("${it.name_en} ${it.name_hi}") }
    val subjectText = cat.subjects.associate { it.id to searchNorm("${it.name_en} ${it.name_hi}") }
    val tests = cat.tests.filter { it.exam_id in examText }.sortedBy { rank(it.exam_id) }.map { t ->
        val parts = listOf(searchNorm("${t.title} ${t.title_hi} ${t.year ?: ""}"), examText[t.exam_id], chapterText[t.chapter_id], subjectText[t.subject_id])
        Indexed(t, parts.filterNotNull().joinToString(" "))
    }
    return SearchIndex(
        exams = exams.map { e ->
            val c = cat.categories.firstOrNull { it.id == e.category }
            Indexed(e, "${examText[e.id]} ${searchNorm("${c?.name ?: ""} ${c?.name_hi ?: ""}")}")
        },
        chapters = cat.shownChapters.map { Indexed(it, "${chapterText[it.id]} ${subjectText[it.subject_id] ?: ""}") },
        papers = tests.filter { it.item.kind == "pyq_full" }.sortedWith(compareBy<Indexed<TestSummary>> { rank(it.item.exam_id) }.thenByDescending { it.item.date ?: "" }),
        tests = tests.filter { it.item.kind != "pyq_full" },
    )
}

@Composable
fun SearchScreen() = WithCatalog { cat ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val focus = LocalFocusManager.current
    val profile by student.profile.collectAsStateWithLifecycle()
    val recent by student.recentSearches.collectAsStateWithLifecycle()
    var q by rememberSaveable { mutableStateOf("") }
    val mine = remember(profile) { (listOfNotNull(profile?.primary) + (profile?.exams ?: emptyList())).distinct() }
    val index by produceState<SearchIndex?>(null, cat, mine) { value = withContext(Dispatchers.Default) { buildIndex(cat, mine) } }
    val query = remember(q) { searchNorm(q) }
    var found by remember { mutableStateOf<Found?>(null) }
    LaunchedEffect(query, index) {
        val ix = index
        if (query.isEmpty() || ix == null) {
            found = null
            return@LaunchedEffect
        }
        delay(200)
        found = withContext(Dispatchers.Default) {
            fun <T> hits(rows: List<Indexed<T>>): List<T> = rows.filter { searchHit(it.text, query) }.map { it.item }
            Found(query, hits(ix.exams), hits(ix.chapters), hits(ix.papers), hits(ix.tests))
        }
    }
    /** Enter, or opening a result, makes this a recent search. */
    fun keep() { if (q.isNotBlank()) student.addSearch(q.trim()) }

    val box = remember { FocusRequester() }
    var focused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!focused) { focused = true; box.requestFocus() } }
    // How many rows of each group are open. A new search starts small again.
    val open = remember(query) { mutableStateMapOf<String, Int>() }

    Column {
        Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            val label = tr("Search exams, tests, chapters and papers", "परीक्षा, टेस्ट, अध्याय और पेपर खोजें")
            OutlinedTextField(
                q, { q = it.take(80) }, Modifier.fillMaxWidth().focusRequester(box), singleLine = true,
                placeholder = { Txt(tr("Exam, test, chapter or paper", "परीक्षा, टेस्ट, अध्याय या पेपर"), color = nk.muted, maxLines = 1) },
                leadingIcon = { Icon(Icons.Filled.Search, label, tint = nk.muted) },
                trailingIcon = { if (q.isNotEmpty()) IconBtn(Icons.Filled.Close, tr("Clear search", "खोज मिटाएँ"), { q = "" }) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keep(); focus.clearFocus() }),
            )
        }
        Page {
            val f = found
            if (query.isEmpty()) {
                if (recent.isEmpty()) item {
                    Txt(tr("Type a name in English or Hindi, like “percentage”, “UPSI” or “2025”.", "हिंदी या अंग्रेज़ी में नाम लिखें, जैसे “प्रतिशत”, “UPSI” या “2025”।"), color = nk.muted)
                } else {
                    item { Heading(tr("Recent searches", "हाल की खोजें")) }
                    for (r in recent) item(key = "recent-$r") { RowLink(r, null, { q = r }) { Icon(Icons.Filled.History, null, tint = nk.muted) } }
                }
            } else if (f == null) {
                item { Loading() }
            } else {
                item { Txt(tr("${f.total} results", "${f.total} नतीजे"), size = 14, color = nk.muted) }
                if (f.total == 0) item { EmptyBox(tr("Nothing found", "कुछ नहीं मिला"), tr("Check the spelling, or try fewer words.", "वर्तनी जाँचें, या कम शब्द लिखें।")) }
                group("exams", "Exams", "परीक्षाएँ", f.exams, open, { it.id }) { e ->
                    val c = cat.categories.firstOrNull { it.id == e.category }
                    RowLink(nameIn(lg, e.name, e.name_hi), if (c == null) null else nameIn(lg, c.name, c.name_hi), { keep(); go.exam(e.id) }) { ExamLogo(e.logo, e.short_name, 40.dp) }
                }
                group("chapters", "Chapters and notes", "अध्याय और नोट्स", f.chapters, open, { it.id }) { c ->
                    // The notes, in one of the student's exams that has the chapter and shows them; else practice.
                    val having = (mine.mapNotNull { cat.exam(it) } + cat.exams).distinctBy { it.id }.filter { e -> e.stages.any { c.id in it.chapter_ids } }
                    val reader = if (c.id in cat.notes) having.firstOrNull { c.id !in it.hidden_notes } else null
                    val subject = cat.subject(c.subject_id)
                    val what = if (reader != null) tr("Notes", "नोट्स") else tr("Practice", "अभ्यास")
                    RowLink(
                        nameIn(lg, c.name_en, c.name_hi), (if (subject == null) "" else nameIn(lg, subject.name_en, subject.name_hi) + " · ") + what,
                        { keep(); if (reader != null) go.note(reader.id, c.id) else go.practice(exam = having.firstOrNull()?.id, chapter = c.id) },
                    ) { IconBox(if (reader != null) Icons.AutoMirrored.Filled.MenuBook else Icons.Filled.TrackChanges) }
                }
                group("papers", "Previous year papers", "पिछले साल के पेपर", f.papers, open, { it.id }) { t -> TestRow(t, tag = cat.exam(t.exam_id)?.short_name, onOpen = { keep() }) }
                group("tests", "Tests", "टेस्ट", f.tests, open, { it.id }) { t -> TestRow(t, tag = cat.exam(t.exam_id)?.short_name, onOpen = { keep() }) }
            }
        }
    }
}

private fun <T> LazyListScope.group(
    id: String, en: String, hi: String, items: List<T>, open: MutableMap<String, Int>, keyOf: (T) -> String, row: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return
    val n = open[id] ?: FIRST
    item(key = "head-$id") { Heading("${tr(en, hi)} (${items.size})") }
    for (x in items.take(n)) item(key = "$id-${keyOf(x)}") { row(x) }
    if (items.size > n) item(key = "more-$id") {
        val more = minOf(MORE, items.size - n)
        OutlineButton(tr("Show $more more", "$more और दिखाएँ"), { open[id] = n + MORE }, Modifier.fillMaxWidth())
    }
}
