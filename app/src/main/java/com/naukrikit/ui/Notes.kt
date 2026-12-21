package com.naukrikit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.Catalog
import com.naukrikit.core.Chapter
import com.naukrikit.core.Exam
import com.naukrikit.core.NoteMarkdown
import com.naukrikit.core.NoteRead
import com.naukrikit.core.byPlace
import com.naukrikit.core.pct
import com.naukrikit.core.readMinutes
import com.naukrikit.core.splitNote
import com.naukrikit.data.Nk
import com.naukrikit.data.nowIso
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Below this accuracy (with 3 or more answers) a chapter counts as weak and moves to the top. */
private const val WEAK_PCT = 60

private class NoteInfo(val parts: Int, val minutes: Int)

@Composable
fun StudyScreen(firstExam: String?, firstSubject: String?) = WithCatalog { cat ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val profile by student.profile.collectAsStateWithLifecycle()
    val answered by student.answered.collectAsStateWithLifecycle()
    val reads by student.noteReads.collectAsStateWithLifecycle()
    val questions = questionsOrEmpty()
    var examId by rememberSaveable { mutableStateOf(firstExam) }
    var subjectId by rememberSaveable { mutableStateOf(firstSubject) }

    val mine = (profile?.exams ?: emptyList()).mapNotNull { cat.exam(it) }
    val exam = cat.exam(examId) ?: cat.exam(profile?.primary) ?: mine.firstOrNull() ?: cat.exams.firstOrNull()
    if (exam == null) {
        Page { item { EmptyBox(tr("No exams are open yet", "अभी कोई परीक्षा खुली नहीं है")) } }
        return@WithCatalog
    }
    val syllabus = remember(exam) { exam.stages.flatMap { it.chapter_ids }.toSet() - exam.hidden_notes.toSet() }
    val inExam = remember(cat, syllabus) { cat.shownChapters.filter { it.id in syllabus } }
    val subjects = cat.shownSubjects.filter { s -> inExam.any { it.subject_id == s.id } }
    val subject = subjects.firstOrNull { it.id == subjectId } ?: subjects.firstOrNull()
    val chapters = inExam.filter { it.subject_id == subject?.id }
    val withNotes = chapters.filter { it.id in cat.notes }.map { it.id }
    val info by produceState(emptyMap<String, NoteInfo>(), withNotes) {
        value = withNotes.mapNotNull { id -> Nk.content.note(id)?.let { id to NoteInfo(maxOf(1, splitNote(it.md).parts.size), readMinutes(it.md)) } }.toMap()
    }
    val results = remember(answered, questions) { if (answered.size < 3) emptyMap() else tally(answered, questions) { it.chapter_id } }
    fun weak(id: String): Int? = results[id]?.takeIf { it.n >= 3 && it.percent < WEAK_PCT }?.percent
    val sorted = chapters.sortedWith(compareBy<Chapter>({ if (weak(it.id) != null) 0 else if (it.id in cat.notes) 1 else 2 }, { weak(it.id) ?: 0 }))
    val open = reads.entries.filter { (id, r) -> !r.done && r.parts.isNotEmpty() && r.parts.size < r.total && id in syllabus && id in cat.notes }.maxByOrNull { it.value.at }
    val openChapter = cat.chapter(open?.key)

    Page(gap = 10.dp) {
        item { Title(tr("Notes", "नोट्स"), "${nameIn(lg, exam.name, exam.name_hi)} · ${tr("short notes by chapter", "अध्याय-वार छोटे नोट्स")}") }
        if (mine.size > 1) item { ChipRow(mine.map { it.id to it.short_name }, exam.id, { examId = it; subjectId = null }) }
        if (subject == null) item { EmptyBox(tr("No notes for this exam yet", "इस परीक्षा के नोट्स अभी नहीं हैं")) }
        else {
            item { TabRow(subjects.map { TabItem(it.id, nameIn(lg, it.name_en, it.name_hi)) }, subject.id, { subjectId = it }) }
            if (open != null && openChapter != null) item {
                val r = open.value
                NkCard(border = nk.mark, gap = 6.dp, onClick = { go.note(exam.id, openChapter.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt(tr("Continue reading", "पढ़ना जारी रखें"), size = 13, color = nk.muted)
                            Txt(nameIn(lg, openChapter.name_en, openChapter.name_hi), weight = FontWeight.Bold)
                        }
                        Txt(tr("Open", "खोलें") + " →", size = 15, weight = FontWeight.Bold, color = nk.mark)
                    }
                    ProgressLine(pct(r.parts.size, r.total))
                    Txt(tr("${r.parts.size} of ${r.total} parts read", "${r.total} में से ${r.parts.size} भाग पढ़े"), size = 13, color = nk.muted)
                }
            }
            item {
                val count = tr("${withNotes.size} of ${chapters.size} have notes", "${chapters.size} में से ${withNotes.size} के नोट्स हैं")
                Txt("${nameIn(lg, subject.name_en, subject.name_hi)} · $count", size = 14, weight = FontWeight.Bold)
            }
            if (results.isNotEmpty()) item { Txt(tr("Weak chapters first", "कमज़ोर अध्याय पहले"), size = 13, color = nk.muted) }
            for (c in sorted) item(key = c.id) {
                ChapterRow(c, c.id in cat.notes, reads[c.id], info[c.id], weak(c.id)) { go.note(exam.id, c.id) }
            }
        }
    }
}

@Composable
private fun ChapterRow(c: Chapter, has: Boolean, r: NoteRead?, info: NoteInfo?, weak: Int?, onClick: () -> Unit) {
    NkCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                !has -> Tile("—", back = nk.inner, ink = nk.muted)
                r != null && r.done -> Tile("✓", tr("read", "पढ़ा"), nk.successTint, nk.success)
                r != null && r.parts.isNotEmpty() -> Tile("${pct(r.parts.size, r.total)}%", tr("read", "पढ़ा"))
                else -> Tile(tr("New", "नया"))
            }
            Column(Modifier.weight(1f)) {
                Txt(nameIn(lang, c.name_en, c.name_hi), size = 15, weight = FontWeight.Bold)
                Txt(
                    when {
                        !has -> tr("Notes coming soon · practise this chapter", "नोट्स जल्द · इस अध्याय का अभ्यास करें")
                        info != null -> tr("${info.parts} parts · ${info.minutes} min read", "${info.parts} भाग · ${info.minutes} मिनट")
                        else -> tr("Notes ready", "नोट्स तैयार")
                    },
                    size = 13, color = nk.muted,
                )
            }
            if (weak != null) Pill("$weak% ${tr("right", "सही")}", nk.dangerTint, nk.danger)
            Icon(Icons.Filled.ChevronRight, null, tint = nk.muted)
        }
    }
}

@Composable
fun NoteScreen(examId: String, chapterId: String) = WithCatalog { cat ->
    val go = LocalGo.current
    val lg = lang
    val chapter = cat.chapter(chapterId)
    val exam = cat.exam(examId)
    when {
        chapter == null || exam == null -> Page {
            item { EmptyBox(tr("Chapter not found", "अध्याय नहीं मिला")) { OutlineButton(tr("All notes", "सभी नोट्स"), { go.main("study") }) } }
        }
        chapterId in exam.hidden_notes -> Page {
            item {
                val name = nameIn(lg, chapter.name_en, chapter.name_hi)
                EmptyBox(
                    tr("$name is not part of ${exam.name}", "$name ${exam.name_hi} का हिस्सा नहीं है"),
                    tr("These notes are not shown for this exam. Pick another chapter to read.", "ये नोट्स इस परीक्षा के लिए नहीं दिखाए जाते। पढ़ने के लिए दूसरा अध्याय चुनें।"),
                ) { OutlineButton(tr("See notes for this exam", "इस परीक्षा के नोट्स देखें"), { go.study(exam = exam.id) }) }
            }
        }
        chapterId !in cat.notes -> Page {
            item { NoteTop(chapter, cat, "") }
            item {
                EmptyBox(
                    tr("Notes coming soon", "नोट्स जल्द आएँगे"),
                    tr("Notes for this chapter are not written yet. Practise its questions meanwhile.", "इस अध्याय के नोट्स अभी नहीं लिखे गए। तब तक इसके सवालों का अभ्यास करें।"),
                )
            }
            item { TestYourself(cat, exam, chapter, hasNote = false) }
        }
        else -> {
            val md by produceState<String?>(null, chapterId) { value = Nk.content.note(chapterId)?.md ?: "" }
            val text = md
            if (text == null) Loading() else Reader(cat, exam, chapter, text)
        }
    }
}

@Composable
private fun NoteTop(chapter: Chapter, cat: Catalog, facts: String, buttons: @Composable () -> Unit = {}) {
    val go = LocalGo.current
    val lg = lang
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBtn(Icons.Filled.ChevronLeft, tr("Back to chapters", "अध्यायों पर वापस"), { go.back() })
        Column(Modifier.weight(1f)) {
            Txt(nameIn(lg, chapter.name_en, chapter.name_hi), size = 18, weight = FontWeight.ExtraBold, maxLines = 2)
            val subject = cat.subject(chapter.subject_id)
            Txt((if (subject == null) "" else nameIn(lg, subject.name_en, subject.name_hi)) + facts, size = 13, color = nk.muted)
        }
        buttons()
    }
}

@Composable
private fun Reader(cat: Catalog, exam: Exam, chapter: Chapter, md: String) {
    val student = LocalStudent.current
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val font by student.noteFont.collectAsStateWithLifecycle()
    val reads by student.noteReads.collectAsStateWithLifecycle()
    val note = remember(md) { splitNote(md) }
    val minutes = remember(md) { readMinutes(md) }
    val total = maxOf(1, note.parts.size)
    val read = reads[chapter.id]
    val seen = read?.parts?.toSet() ?: emptySet()
    // A part's height is only right once its text is drawn, so parts count as read only after that.
    val measured = remember(md, font) { mutableStateMapOf<Int, Boolean>() }
    val firstPart = (if (note.title.isNotEmpty()) 1 else 0) + (if (note.intro.isNotEmpty() && note.parts.isNotEmpty()) 1 else 0)

    // A part counts as read once its end has stayed on the screen for a moment.
    LaunchedEffect(chapter.id, md, measured) {
        snapshotFlow {
            val view = list.layoutInfo
            val bottom = view.viewportEndOffset - (view.viewportEndOffset - view.viewportStartOffset) * 15 / 100
            view.visibleItemsInfo.mapNotNull { row ->
                val part = row.index - firstPart
                part.takeIf { it in 0 until total && measured[it] == true && row.offset + row.size in view.viewportStartOffset..bottom }
            }
        }.collectLatest { parts ->
            if (parts.isEmpty()) return@collectLatest
            delay(250)
            val old = student.noteReads.value[chapter.id]
            val now = ((old?.parts ?: emptyList()) + parts).distinct().sorted()
            if (old == null || now.size > old.parts.size) student.setNoteRead(chapter.id, NoteRead(now, total, old?.done ?: false, nowIso()))
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(nk.bg).padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteTop(chapter, cat, tr(" · $total parts · $minutes min read", " · $total भाग · $minutes मिनट")) {
                IconBtn(Icons.Filled.TextDecrease, tr("Smaller text", "छोटे अक्षर"), { student.setNoteFont(font - 1) }, enabled = font > 14)
                IconBtn(Icons.Filled.TextIncrease, tr("Bigger text", "बड़े अक्षर"), { student.setNoteFont(font + 1) }, enabled = font < 21)
            }
            ProgressLine(pct(seen.size, total), thick = 4.dp)
            if (note.parts.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(note.parts) { i, p ->
                    val done = i in seen
                    Box(
                        Modifier.clip(CircleShape).background(if (done) nk.successTint else nk.inner)
                            .clickable(role = Role.Button) { scope.launch { list.animateScrollToItem(firstPart + i) } }.heightIn(min = 40.dp).padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Txt("${i + 1}. ${p.title}", size = 13, weight = FontWeight.Bold, color = if (done) nk.success else nk.text, maxLines = 1) }
                }
            }
        }
        Line()
        Box(Modifier.weight(1f)) {
            Page(list) {
                if (note.title.isNotEmpty()) item { Txt(note.title, size = 15, weight = FontWeight.Bold, color = nk.muted) }
                if (note.parts.isEmpty()) item { NoteMarkdown(note.intro, size = font.toFloat(), onMeasured = { measured[0] = true }) }
                else if (note.intro.isNotEmpty()) item { NoteMarkdown(note.intro, size = font.toFloat()) }
                itemsIndexed(note.parts) { i, p -> NoteMarkdown("## ${i + 1}. ${p.title}\n${p.md}", size = font.toFloat(), onMeasured = { measured[i] = true }) }
                item {
                    Txt(
                        tr("AI-written notes · being reviewed. Spotted a mistake? Tell us from Profile.", "AI के लिखे नोट्स · जाँच जारी है। गलती दिखे तो प्रोफ़ाइल से बताएँ।"),
                        size = 13, color = nk.muted,
                    )
                }
                item { TestYourself(cat, exam, chapter, hasNote = true, total = total) }
            }
        }
    }
}

@Composable
private fun TestYourself(cat: Catalog, exam: Exam, chapter: Chapter, hasNote: Boolean, total: Int = 0) {
    val student = LocalStudent.current
    val go = LocalGo.current
    val answered by student.answered.collectAsStateWithLifecycle()
    val reads by student.noteReads.collectAsStateWithLifecycle()
    val questions = questionsOrEmpty()
    val name = nameIn(lang, chapter.name_en, chapter.name_hi)
    val mine = remember(answered, questions) { answered.filter { questions[it.qid]?.chapter_id == chapter.id } }
    val stage = exam.stages.firstOrNull { chapter.id in it.chapter_ids } ?: exam.stages.firstOrNull()
    val test = byPlace(cat.tests.filter { it.stage_id == stage?.id && it.chapter_id == chapter.id }).sortedBy { if (it.kind == "mock_chapter") 0 else 1 }.firstOrNull()
    val read = reads[chapter.id]
    val done = read?.done == true
    NkCard(gap = 10.dp) {
        Txt(if (hasNote) tr("Done reading? Test yourself", "पढ़ लिया? अब खुद को परखें") else tr("Practise this chapter", "इस अध्याय का अभ्यास करें"), size = 17, weight = FontWeight.ExtraBold)
        val right = mine.count { it.correct }
        Txt(
            if (mine.isEmpty()) tr("You haven't answered questions from this chapter yet.", "आपने इस अध्याय के सवाल अभी हल नहीं किए हैं।")
            else tr("You got $right of ${mine.size} right in $name so far.", "$name में अब तक ${mine.size} में से $right सही।"),
            size = 14, color = nk.muted,
        )
        if (test != null) MainButton("${tr("Chapter test", "अध्याय टेस्ट")} · ${test.question_count} ${tr("questions", "प्रश्न")}", { go.test(test.id) }, Modifier.fillMaxWidth())
        else Txt(tr("No chapter test yet", "अभी अध्याय टेस्ट नहीं"), size = 14, color = nk.muted)
        OutlineButton(tr("Practice", "अभ्यास"), { go.practice(exam = exam.id, chapter = chapter.id) }, Modifier.fillMaxWidth(), icon = Icons.Filled.TrackChanges)
        if (hasNote) OutlineButton(
            if (done) tr("✓ Marked as read", "✓ पढ़ा हुआ") else tr("Mark as read", "पढ़ा हुआ चिह्नित करें"),
            { student.setNoteRead(chapter.id, NoteRead(read?.parts ?: emptyList(), total, !done, nowIso())) },
            Modifier.fillMaxWidth(), ink = if (done) nk.success else nk.text, edge = if (done) nk.success else nk.line,
        )
    }
}
