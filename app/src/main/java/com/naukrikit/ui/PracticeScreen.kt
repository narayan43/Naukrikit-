package com.naukrikit.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.naukrikit.core.Catalog
import com.naukrikit.core.Fsrs
import com.naukrikit.core.Question
import com.naukrikit.core.SrsCard
import com.naukrikit.core.dayOf
import com.naukrikit.core.jsRound
import com.naukrikit.core.parseTime
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PracticeScreen(first: PracticeFilter) = WithQuestions { cat, questions ->
    val vm = viewModel<PracticeVm> { PracticeVm(first, cat, questions) }
    var filters by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        PracticeBar(cat, vm) { filters = !filters }
        if (filters) Filters(cat, vm)
        Line()
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (vm.pages.isEmpty()) {
                val due = vm.filter.due
                Page {
                    item {
                        EmptyBox(
                            if (due) tr("Nothing due for revision", "अभी कुछ दोहराना नहीं है") else tr("No questions match these filters", "इन फ़िल्टर में कोई सवाल नहीं"),
                            if (due) tr("Questions you get wrong come back here, and right ones return after a gap.", "गलत हुए सवाल यहाँ लौटते हैं, और सही हुए सवाल कुछ दिन बाद।")
                            else tr("Try another subject or difficulty.", "दूसरा विषय या स्तर चुनें।"),
                        ) {
                            if (vm.filter != PracticeFilter()) OutlineButton(tr("Practise all questions", "सभी सवालों का अभ्यास करें"), { vm.change(PracticeFilter()) })
                        }
                    }
                }
            } else key(vm.session) {
                val pager = rememberPagerState { vm.pages.size + 1 }
                LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { vm.onPage(it) } }
                VerticalPager(pager, Modifier.widthIn(max = 640.dp).fillMaxSize(), key = { i -> vm.pages.getOrNull(i)?.key ?: -1 }) { i ->
                    val page = vm.pages.getOrNull(i)
                    val q = questions[page?.qid]
                    if (page == null || q == null) SetFinished(vm) else QuestionPage(cat, vm, page, q)
                }
            }
        }
    }
}

@Composable
private fun PracticeBar(cat: Catalog, vm: PracticeVm, onFilters: () -> Unit) {
    val go = LocalGo.current
    val lg = lang
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Count(Icons.AutoMirrored.Filled.List, vm.answers.size, tr("Attempted", "हल किए"), nk.text)
            Count(Icons.Filled.CheckCircle, vm.answers.values.count { it.correct }, tr("Correct", "सही"), nk.success)
            Count(Icons.Filled.SkipNext, vm.skipped.size, tr("Skipped", "छोड़े"), nk.muted)
            Box(Modifier.weight(1f))
            QuestionLangButton()
        }
        val f = vm.filter
        val source = when (f.set) {
            "saved" -> tr("Saved", "सेव किए")
            "mistakes" -> tr("Mistakes", "गलतियाँ")
            else -> cat.exam(vm.examId)?.short_name ?: ""
        }
        val subject = cat.subject(f.subject)
        val chapter = cat.chapter(f.chapter)
        val label = listOfNotNull(
            source, subject?.let { nameIn(lg, it.name_en, it.name_hi) }, chapter?.let { nameIn(lg, it.name_en, it.name_hi) },
            if (f.due) tr("Revision", "दोहराना") else null,
        ).joinToString(" · ")
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(label, onFilters, Modifier.weight(1f), icon = Icons.Filled.FilterList, ink = nk.text, edge = nk.line)
            OutlineButton(tr("Drills", "ड्रिल"), { go.drills() }, icon = Icons.Filled.Bolt)
        }
    }
}

@Composable
private fun Count(icon: ImageVector, n: Int, label: String, color: Color) {
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "$label $n" }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, Modifier.size(20.dp), tint = color)
        Txt("$n", weight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
private fun Filters(cat: Catalog, vm: PracticeVm) {
    val student = LocalStudent.current
    val lg = lang
    val f = vm.filter
    val profile by student.profile.collectAsStateWithLifecycle()
    val exams = (profile?.exams ?: emptyList()).mapNotNull { cat.exam(it) }
    val chapters = cat.shownChapters.filter { it.id in vm.syllabus }
    val subjects = cat.shownSubjects.filter { s -> chapters.any { it.subject_id == s.id } }
    Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).background(nk.card).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (f.set != null) ChipButton(
            (if (f.set == "saved") tr("Saved questions", "सेव किए सवाल") else tr("My mistakes", "मेरी गलतियाँ")) + "  ✕", true, { vm.change(PracticeFilter()) }, role = Role.Button,
        )
        ChipRow(exams.map { it.id to it.short_name }, if (f.set == null) vm.examId ?: "" else "", { vm.change(PracticeFilter(exam = it, diff = f.diff, due = f.due)) })
        ChipRow(
            listOf("" to tr("All subjects", "सभी विषय")) + subjects.map { it.id to nameIn(lg, it.name_en, it.name_hi) }, f.subject ?: "",
            { vm.change(f.copy(subject = it.ifEmpty { null }, chapter = null)) },
        )
        ChapterChoice(
            listOf("" to tr("All chapters", "सभी अध्याय")) + chapters.filter { f.subject == null || it.subject_id == f.subject }.map { it.id to nameIn(lg, it.name_en, it.name_hi) },
            f.chapter ?: "",
        ) { vm.change(f.copy(chapter = it.ifEmpty { null })) }
        ChipRow(
            listOf("all" to tr("Any difficulty", "कोई भी स्तर"), "easy" to tr("Easy", "आसान"), "medium" to tr("Medium", "मध्यम"), "hard" to tr("Hard", "कठिन")),
            f.diff, { vm.change(f.copy(diff = it)) },
        )
        if (f.set == null) ChipButton(tr("Revision due only", "सिर्फ़ दोहराने वाले"), f.due, { vm.change(f.copy(due = !f.due)) }, role = Role.Checkbox)
    }
}

/** A button that opens the list of chapters. */
@Composable
fun ChapterChoice(items: List<Pair<String, String>>, value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlineButton(
            items.firstOrNull { it.first == value }?.second ?: "", { open = true }, Modifier.fillMaxWidth(),
            icon = Icons.Filled.ArrowDropDown, ink = nk.text, edge = nk.line,
        )
        DropdownMenu(open, { open = false }, Modifier.heightIn(max = 420.dp)) {
            for ((id, label) in items) DropdownMenuItem(
                text = { Txt(label, size = 15, weight = if (id == value) FontWeight.ExtraBold else FontWeight.Normal) },
                onClick = { open = false; onChange(id) },
            )
        }
    }
}

/** "in 10 min", "in 3 days" */
@Composable
private fun nextDue(card: SrsCard?): String {
    if (card == null) return ""
    val minutes = jsRound((parseTime(card.due).toEpochMilli() - System.currentTimeMillis()) / 60000.0)
    val hours = jsRound(minutes / 60.0)
    val days = jsRound(hours / 24.0)
    return when {
        minutes <= 0 -> tr("next revision now", "अभी फिर आएगा")
        minutes < 60 -> tr("next revision in $minutes min", "$minutes मिनट बाद फिर आएगा")
        hours < 24 -> tr("next revision in $hours h", "$hours घंटे बाद फिर आएगा")
        else -> tr("next revision in $days ${if (days == 1L) "day" else "days"}", "$days दिन बाद फिर आएगा")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionPage(cat: Catalog, vm: PracticeVm, page: PracticePage, q: Question) {
    val student = LocalStudent.current
    val lg = lang
    val settings by student.settings.collectAsStateWithLifecycle()
    val srs by student.srs.collectAsStateWithLifecycle()
    val answer = vm.answers[page.key]
    val chapter = cat.chapter(q.chapter_id)
    val paper = cat.papers.firstOrNull { it.id == q.paper_id }?.title ?: ""
    // Long questions scroll first; at the end the swipe goes on to the next page.
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(if (chapter == null) q.chapter_id else nameIn(lg, chapter.name_en, chapter.name_hi), ink = nk.text)
            Pill(if (paper.isNotEmpty()) "PYQ · $paper" else tr("Practice question", "अभ्यास प्रश्न"))
            val level = q.difficulty
            if (level != null) Pill(tr("difficulty $level/5", "स्तर $level/5"))
            if (answer == null && Fsrs.isDue(srs[q.id])) Pill(tr("revision", "दोहराएँ"), nk.tint, nk.text)
        }
        QuestionBody(q, settings.qLang, answer?.chosen, reveal = answer != null, onChoose = if (answer == null) { key -> vm.answer(page, key) } else null)
        if (answer == null) {
            SwipeHint(Icons.Filled.SkipNext, tr("Swipe up to skip", "छोड़ने के लिए ऊपर स्वाइप करें"))
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Txt(
                    if (answer.correct) tr("Correct!", "सही!") else tr("Not quite", "गलत"), weight = FontWeight.ExtraBold,
                    color = if (answer.correct) nk.success else nk.danger,
                )
                val again = if (answer.correct) nextDue(srs[q.id]) else tr("will come back in this session", "इसी सत्र में फिर आएगा")
                Txt("${answer.time}s · $again", Modifier.weight(1f), size = 14, color = nk.muted)
            }
            SolutionBox(q)
            SaveButton(q.id)
            SwipeHint(Icons.Filled.KeyboardArrowDown, tr("Swipe up for the next question", "अगले सवाल के लिए ऊपर स्वाइप करें"))
        }
    }
}

@Composable
private fun SwipeHint(icon: ImageVector, text: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = nk.muted)
        Txt(text, size = 14, color = nk.muted)
    }
}

@Composable
private fun SetFinished(vm: PracticeVm) {
    val student = LocalStudent.current
    val go = LocalGo.current
    val practice by student.practice.collectAsStateWithLifecycle()
    val today = remember(practice) { LocalDate.now().let { day -> practice.takeLastWhile { dayOf(it.at) == day }.size } }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
        EmptyBox(
            tr("You reached the end of this set", "यह सेट पूरा हुआ"),
            tr("Change filters for more, or come back later for revisions.", "और सवालों के लिए फ़िल्टर बदलें, या बाद में दोहराने आएँ।") + " " +
                tr("$today answered today.", "आज $today सवाल हल किए।"),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (vm.filter != PracticeFilter()) MainButton(tr("Practise all questions", "सभी सवालों का अभ्यास करें"), { vm.change(PracticeFilter()) })
                OutlineButton(tr("Speed Drills", "स्पीड ड्रिल"), { go.drills() }, icon = Icons.Filled.Bolt)
            }
        }
    }
}
