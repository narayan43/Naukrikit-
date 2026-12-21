package com.naukrikit.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.HubTab
import com.naukrikit.core.byPlace
import com.naukrikit.core.defaultStage
import com.naukrikit.core.hubList
import com.naukrikit.core.num
import com.naukrikit.core.tabCount
import com.naukrikit.core.tabLabel
import com.naukrikit.core.tabsFor
import kotlinx.coroutines.launch

@Composable
fun TestsScreen() = WithCatalog { cat ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val attempts by student.attempts.collectAsStateWithLifecycle()
    val taken = remember(attempts) { attempts.map { it.test_id }.toSet() }
    val byExam = remember(cat) { cat.tests.groupBy { it.exam_id } }
    Page {
        item { Title(tr("Tests", "टेस्ट"), tr("Previous year papers and mock tests for every exam", "हर परीक्षा के पिछले साल के पेपर और मॉक टेस्ट")) }
        if (cat.exams.isEmpty()) item { EmptyBox(tr("No exams are open yet", "अभी कोई परीक्षा खुली नहीं है"), tr("Please check back soon.", "कृपया थोड़ी देर बाद देखें।")) }
        for ((category, exams) in cat.examsByCategory) {
            item { Heading(nameIn(lg, category.name, category.name_hi)) }
            for (ex in exams) item(key = ex.id) {
                val tests = byExam[ex.id] ?: emptyList()
                fun count(kind: String) = tests.count { it.kind.startsWith(kind) }
                val sub = if (tests.isEmpty()) tr("Coming soon", "जल्द आ रहा है") else listOfNotNull(
                    "${count("pyq")} ${tr("PYQ tests", "PYQ टेस्ट")}", "${count("mock")} ${tr("mocks", "मॉक")}",
                    if (count("custom") > 0) "${count("custom")} ${tr("practice tests", "अभ्यास टेस्ट")}" else null,
                    "${tests.count { it.id in taken }} ${tr("done", "पूरे")}",
                ).joinToString(" · ")
                RowLink(nameIn(lg, ex.name, ex.name_hi), sub, { go.exam(ex.id) }) { ExamLogo(ex.logo, ex.short_name, 48.dp) }
            }
        }
    }
}

/** A short page for an exam, test or result that does not exist (any more). */
@Composable
fun NotFound(title: String, text: String? = null) {
    val go = LocalGo.current
    Page { item { EmptyBox(title, text) { MainButton(tr("See all exams", "सभी परीक्षाएँ देखें"), { go.main("tests") }) } } }
}

private const val PAGE_SIZE = 20

@Composable
fun ExamScreen(examId: String, firstTab: String?) = WithCatalog { cat ->
    val exam = cat.exam(examId)
    if (exam == null) {
        NotFound(tr("Exam not found", "परीक्षा नहीं मिली"))
        return@WithCatalog
    }
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val attempts by student.attempts.collectAsStateWithLifecycle()
    var stageId by rememberSaveable { mutableStateOf(defaultStage(cat, exam)?.id) }
    var tabId by rememberSaveable { mutableStateOf(firstTab) }
    var chip by rememberSaveable { mutableStateOf<String?>(null) }
    var page by rememberSaveable { mutableIntStateOf(1) }

    val stage = exam.stages.firstOrNull { it.id == stageId } ?: defaultStage(cat, exam)
    if (stage == null) {
        Page {
            item { Title(nameIn(lg, exam.name, exam.name_hi)) }
            item { ComingSoon(tr("Tests for this exam are being prepared.", "इस परीक्षा के टेस्ट तैयार हो रहे हैं।")) { MainButton(tr("See all exams", "सभी परीक्षाएँ देखें"), { go.main("tests") }) } }
        }
        return@WithCatalog
    }
    val tabs = remember(exam, stage) { tabsFor(exam, stage) }
    val tab = tabs.firstOrNull { it.key == tabId } ?: tabs.firstOrNull() ?: HubTab("mock")
    val tests = remember(cat, stage) { cat.tests.filter { it.stage_id == stage.id } }
    val doneIds = remember(attempts) { attempts.map { it.test_id }.toSet() }
    val hub = remember(cat, stage, tab, chip, lg) { hubList(cat, stage, tab, chip, lg) { fmtIsoDay(it, lg) } }
    val isTests = tab.type != "practice" && tab.type != "study"
    val stageSoon = isTests && tests.isEmpty()
    val next = if (isTests) hub.tests.firstOrNull { it.id !in doneIds } else null
    val chapters = cat.shownChapters.filter { it.id in stage.chapter_ids && it.id !in exam.hidden_notes }
    val subjects = cat.shownSubjects.filter { s -> stage.sections.any { s.id in it.subject_ids } }
    val pages = maxOf(1, (hub.tests.size + PAGE_SIZE - 1) / PAGE_SIZE)
    val cur = page.coerceIn(1, pages)
    val start = (cur - 1) * PAGE_SIZE
    val shown = hub.tests.drop(start).take(PAGE_SIZE)
    val grouped = hub.tests.any { hub.groupOf(it).isNotEmpty() }

    Page(list) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBtn(Icons.Filled.ChevronLeft, tr("Back", "वापस"), { go.back() })
                    Column(Modifier.weight(1f)) {
                        Txt(nameIn(lg, exam.name, exam.name_hi), size = 19, weight = FontWeight.ExtraBold)
                        Txt(
                            "${stage.pattern_questions} ${tr("Qs", "प्रश्न")} · ${stage.duration_min} ${tr("min", "मिनट")} · +${num(stage.marks_correct)} / −${num(stage.marks_wrong)}",
                            size = 13, color = nk.muted,
                        )
                    }
                    LinkText(tr("Change", "बदलें"), { go.onboarding() })
                }
                if (tests.isNotEmpty()) DoneLine(tests.count { it.id in doneIds }, tests.size)
                if (stage.time_groups.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = nk.muted)
                    val parts = stage.time_groups.map { "${nameIn(lg, it.name, it.name_hi)} ${it.duration_min} ${tr("min", "मिनट")}" }.joinToString(" → ")
                    Txt("$parts. ${tr("Each part opens after the one before it is submitted.", "हर भाग पिछला भाग सबमिट करने के बाद खुलता है।")}", size = 13, color = nk.muted)
                }
                if (exam.stages.size > 1) ChipRow(exam.stages.map { it.id to nameIn(lg, it.name, it.name_hi) }, stage.id, { stageId = it; chip = null; page = 1 })
                if (!stageSoon) TabRow(
                    tabs.map { TabItem(it.key, tabLabel(it, lg), tabCount(cat, exam, stage, it)) }, tab.key, { tabId = it; chip = null; page = 1 },
                )
                if (isTests && hub.chips.size > 1) ChipRow(hub.chips.map { it.id to "${it.label} (${it.count})" }, hub.current, { chip = it; page = 1 })
            }
        }
        if (next != null) item {
            HeroCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Txt(tr("UP NEXT FOR YOU", "आपका अगला टेस्ट"), size = 12, weight = FontWeight.ExtraBold, color = nk.accent)
                        Txt(nameIn(lg, next.title, next.title_hi), weight = FontWeight.ExtraBold, color = nk.heroText)
                        Txt("${next.attempt_count} ${tr("Qs", "प्रश्न")} · ${minutesOf(next.duration_sec)} ${tr("min", "मिनट")}", size = 13, color = nk.heroSoft)
                    }
                    MainButton(tr("Start", "शुरू करें") + " →", { go.test(next.id) })
                }
            }
        }
        if (tab.type == "mock" && hub.tests.any { !it.manual }) item {
            val name = exam.short_name
            Txt(
                if (stage.mock_source == "own_first") tr("Mocks follow the $name pattern, with this exam's own questions first.", "मॉक $name के पैटर्न पर हैं, पहले इसी परीक्षा के सवाल लिए गए हैं।")
                else tr("Mocks follow the $name pattern and mix questions from all exams at this exam's level.", "मॉक $name के पैटर्न पर हैं और इनमें इसी स्तर के सभी परीक्षाओं के सवाल मिले हैं।"),
                size = 13, color = nk.muted,
            )
        }
        if (stageSoon) item {
            val en = if (exam.stages.size > 1) "${exam.short_name} ${stage.name}" else exam.short_name
            val hi = if (exam.stages.size > 1) "${exam.short_name} ${stage.name_hi.ifEmpty { stage.name }}" else exam.short_name
            ComingSoon(tr("$en tests are being prepared.", "$hi के टेस्ट तैयार हो रहे हैं।")) {
                if (chapters.isNotEmpty()) OutlineButton(tr("Read notes meanwhile", "तब तक नोट्स पढ़ें"), { go.study(exam = exam.id) })
            }
        } else if (isTests && hub.tests.isEmpty()) item {
            val empty = when (tab.type) {
                "mock" -> tr("No full mocks yet", "अभी कोई फुल मॉक नहीं है")
                "pyq", "year" -> tr("No previous year papers in this stage yet", "इस चरण के पिछले साल के पेपर अभी नहीं हैं")
                "sectional" -> tr("No sectional mocks yet", "अभी कोई सेक्शनल मॉक नहीं है")
                "pyq_sectional" -> tr("No subject-wise papers yet", "अभी विषय-वार पेपर नहीं हैं")
                "chapter", "pyq_chapter" -> tr("No chapter tests yet", "अभी कोई अध्याय टेस्ट नहीं है")
                else -> tr("Nothing here yet", "अभी यहाँ कुछ नहीं है")
            }
            ComingSoon(empty) {
                if (tab.type != "mock" && tabs.any { it.type == "mock" } && tests.any { it.kind == "mock_full" }) {
                    OutlineButton(tr("Try a full mock meanwhile", "तब तक एक फुल मॉक दें"), { tabId = "mock"; chip = null; page = 1 })
                }
            }
        }
        if (isTests && hub.tests.size > PAGE_SIZE) item {
            val end = minOf(start + PAGE_SIZE, hub.tests.size)
            Txt(tr("Showing ${start + 1}–$end of ${hub.tests.size}", "${hub.tests.size} में से ${start + 1}–$end"), size = 13, color = nk.muted)
        }
        shown.forEachIndexed { i, t ->
            val group = hub.groupOf(t)
            if (grouped && (i == 0 || hub.groupOf(shown[i - 1]) != group)) item { Heading(group.ifEmpty { tr("Other", "अन्य") }) }
            item(key = t.id) { TestRow(t, start + i + 1) }
        }
        if (isTests && pages > 1) item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                fun open(p: Int) { page = p; scope.launch { list.scrollToItem(0) } }
                IconBtn(Icons.Filled.ChevronLeft, tr("Previous page", "पिछला पेज"), { open(cur - 1) }, enabled = cur > 1)
                Txt("$cur / $pages", Modifier.padding(horizontal = 16.dp), weight = FontWeight.Bold)
                IconBtn(Icons.Filled.ChevronRight, tr("Next page", "अगला पेज"), { open(cur + 1) }, enabled = cur < pages)
            }
        }
        if (tab.type == "practice") {
            item { RowLink(tr("All subjects, mixed", "सभी विषय, मिले-जुले"), null, { go.practice(exam = exam.id) }) { IconBox(Icons.Filled.TrackChanges) } }
            for (s in subjects) item(key = "p-${s.id}") {
                RowLink(nameIn(lg, s.name_en, s.name_hi), null, { go.practice(exam = exam.id, subject = s.id) }) { IconBox(Icons.Filled.TrackChanges) }
            }
        }
        if (tab.type == "study") {
            val withChapters = subjects.map { s -> s to chapters.count { it.subject_id == s.id } }.filter { it.second > 0 }
            if (withChapters.isEmpty()) item { ComingSoon(tr("No notes for this exam yet", "इस परीक्षा के नोट्स अभी नहीं हैं")) }
            for ((s, n) in withChapters) item(key = "s-${s.id}") {
                RowLink(nameIn(lg, s.name_en, s.name_hi), null, { go.study(exam = exam.id, subject = s.id) }, trailing = "$n ${tr("chapters", "अध्याय")}") {
                    IconBox(Icons.AutoMirrored.Filled.MenuBook)
                }
            }
        }
    }
}

/** Previous Year Papers of all the student's exams, by year. */
@Composable
fun PapersScreen() = WithCatalog { cat ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val profile by student.profile.collectAsStateWithLifecycle()
    val exams = (profile?.exams ?: emptyList()).mapNotNull { cat.exam(it) }
    var picked by rememberSaveable { mutableStateOf(profile?.primary) }
    var closed by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    val exam = exams.firstOrNull { it.id == picked } ?: exams.firstOrNull()
    val papers = cat.tests.filter { it.kind == "pyq_full" && it.exam_id == exam?.id }
        .sortedWith(compareByDescending<com.naukrikit.core.TestSummary> { it.date ?: "" }.thenBy { it.shift ?: 0 })
    val years = papers.map { it.year ?: 0 }.distinct().sortedDescending()
    Page {
        item { Title(tr("Previous Year Papers", "पिछले साल के पेपर"), tr("Real papers from all your exams, newest first", "आपकी सभी परीक्षाओं के असली पेपर, नए पहले")) }
        item { ChipRow(exams.map { it.id to it.short_name }, exam?.id ?: "", { picked = it }) }
        if (papers.isEmpty()) item {
            ComingSoon(tr("Previous year papers for this exam are being added.", "इस परीक्षा के पिछले साल के पेपर जोड़े जा रहे हैं।")) {
                if (exam != null && cat.tests.any { it.exam_id == exam.id && it.kind == "mock_full" }) {
                    OutlineButton(tr("Try a full mock meanwhile", "तब तक एक फुल मॉक दें"), { go.exam(exam.id, "mock") })
                }
            }
        }
        for (y in years) {
            val list = byPlace(papers.filter { (it.year ?: 0) == y })
            val open = y !in closed
            item(key = "year-$y") {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { closed = if (open) closed + y else closed - y }.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val title = if (y == 0) tr("Year not known", "साल पता नहीं") else "$y"
                    Txt("$title · ${list.size} ${tr(if (list.size == 1) "paper" else "papers", "पेपर")}", Modifier.weight(1f), size = 17, weight = FontWeight.ExtraBold)
                    Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (open) tr("Close", "बंद करें") else tr("Open", "खोलें"), tint = nk.muted)
                }
            }
            if (open) list.forEachIndexed { i, t -> item(key = t.id) { TestRow(t, i + 1) } }
        }
    }
}
