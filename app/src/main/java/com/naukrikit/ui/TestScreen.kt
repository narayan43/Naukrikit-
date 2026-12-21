package com.naukrikit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.naukrikit.core.NkColors
import com.naukrikit.core.RunState
import com.naukrikit.core.TestFile
import com.naukrikit.core.fmtTime
import com.naukrikit.core.num
import com.naukrikit.core.questionState
import com.naukrikit.data.LoadState

@Composable
fun TestScreen(testId: String) {
    val vm = viewModel<TestVm> { TestVm(testId) }
    val go = LocalGo.current
    val load by vm.load.collectAsStateWithLifecycle()
    val run by vm.run.collectAsStateWithLifecycle()
    val resultId by vm.resultId.collectAsStateWithLifecycle()

    LifecycleStartEffect(vm) {
        vm.onForeground()
        onStopOrDispose { vm.onBackground() }
    }
    LaunchedEffect(resultId) { resultId?.let { go.resultAfterTest(it) } }

    when (val l = load) {
        LoadState.Loading -> Loading(tr("Loading test…", "टेस्ट खुल रहा है…"))
        is LoadState.Failed -> ErrorBox(l.message) { vm.open() }
        is LoadState.Ready -> {
            val loaded = l.value
            val r = run
            when {
                loaded == null -> NotFound(tr("Test not found", "टेस्ट नहीं मिला"))
                resultId != null -> Loading()
                r == null -> Instructions(loaded.test, vm)
                r.phase == "between" -> BetweenParts(loaded.test, r, vm)
                else -> Running(loaded, r, vm)
            }
        }
    }
}

// ---------- before the test ----------

@Composable
private fun Instructions(test: TestFile, vm: TestVm) {
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val settings by student.settings.collectAsStateWithLifecycle()
    var qLang by rememberSaveable { mutableStateOf(settings.qLang) }
    var choice by rememberSaveable { mutableStateOf<String?>(null) }
    var read by rememberSaveable { mutableStateOf(false) }
    val sections = test.groups.flatMap { it.sections }
    val pick = test.choice
    val min = tr("min", "मिनट")

    Page {
        item { LinkText("← " + tr("Back", "वापस"), { go.back() }, color = nk.text) }
        item { Title(nameIn(lg, test.title, test.title_hi)) }
        item {
            NkCard(gap = 10.dp) {
                Txt(
                    "${test.attempt_count} ${tr("questions to attempt", "सवाल हल करने हैं")} · ${minutesOf(test.duration_sec)} $min · " +
                        "${tr("correct", "सही")} +${num(test.marks_correct)} · ${tr("wrong", "गलत")} −${num(test.marks_wrong)} · ${tr("skipped", "छोड़ा")} 0",
                    weight = FontWeight.SemiBold,
                )
                for (g in test.groups) {
                    if (test.groups.size > 1) Txt("${nameIn(lg, g.name, g.name_hi)} · ${minutesOf(g.duration_sec)} $min", Modifier.padding(top = 4.dp), size = 15, weight = FontWeight.ExtraBold)
                    for (s in g.sections) Row {
                        Txt(nameIn(lg, s.name, s.name_hi), Modifier.weight(1f), size = 15)
                        Txt("${s.question_ids.size} ${tr("Qs", "प्रश्न")}", size = 15, color = nk.muted)
                    }
                }
                if (test.groups.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Lock, null, Modifier.size(18.dp), tint = nk.muted)
                    Txt(
                        tr(
                            "Each part has its own timer. The next part opens only after you submit the current one, and you cannot go back.",
                            "हर भाग का अपना समय है। अगला भाग तभी खुलता है जब आप मौजूदा भाग सबमिट करते हैं, और आप वापस नहीं जा सकते।",
                        ),
                        size = 14,
                    )
                }
                Line()
                Txt("• " + tr("Tap an option to answer. Use Mark & Next to come back to a question later.", "उत्तर देने के लिए विकल्प पर टैप करें। सवाल पर बाद में लौटने के लिए \"चिह्नित, आगे\" दबाएँ।"), size = 14)
                Txt(
                    "• " + tr(
                        "Use Pause to stop the clock and come back later. If you close the app without pausing, the clock keeps running. When time ends, the test is submitted automatically.",
                        "समय रोकने और बाद में लौटने के लिए रोकें (Pause) बटन दबाएँ। बिना रोके ऐप बंद करने पर समय चलता रहता है। समय पूरा होने पर टेस्ट अपने आप सबमिट हो जाता है।",
                    ),
                    size = 14,
                )
                Txt("• " + tr("Answers and solutions appear after you submit.", "उत्तर और हल सबमिट करने के बाद दिखते हैं।"), size = 14)
            }
        }
        if (pick != null) item {
            NkCard(gap = 10.dp) {
                Txt(nameIn(lg, pick.label, pick.label_hi), weight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (id in pick.sections) {
                        val s = sections.firstOrNull { it.id == id }
                        SmallChoice(if (s == null) id else nameIn(lg, s.name, s.name_hi), choice == id, { choice = id }, Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            NkCard(gap = 10.dp) {
                Txt(tr("Question language", "प्रश्नों की भाषा"), weight = FontWeight.Bold)
                Txt(tr("You can switch it during the test too", "टेस्ट के दौरान भी बदल सकते हैं"), size = 13, color = nk.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallChoice("हिन्दी", qLang == "hi", { qLang = "hi" }, Modifier.weight(1f))
                    SmallChoice("English", qLang == "en", { qLang = "en" }, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().toggleable(read, role = Role.Checkbox, onValueChange = { read = it }).padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NkCheck(read)
                Txt(tr("I have read the instructions", "मैंने निर्देश पढ़ लिए हैं"), weight = FontWeight.SemiBold)
            }
        }
        item {
            MainButton(tr("I am ready to begin", "मैं तैयार हूँ, शुरू करें"), { vm.start(qLang, choice) }, Modifier.fillMaxWidth(), enabled = read && (pick == null || choice != null))
        }
    }
}

@Composable
private fun BetweenParts(test: TestFile, run: RunState, vm: TestVm) {
    val go = LocalGo.current
    val lg = lang
    val groups = vm.groups(test, run)
    val old = groups[run.groupIdx]
    val next = groups.getOrNull(run.groupIdx + 1) ?: return
    val oldName = nameIn(lg, old.name, old.name_hi)
    val nextName = nameIn(lg, next.name, next.name_hi)
    BackHandler { go.home() }
    Page {
        item {
            NkCard(padding = 24.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBox(Icons.Filled.Lock)
                    Txt(tr("$oldName submitted", "$oldName जमा हो गया"), size = 20, weight = FontWeight.ExtraBold, align = TextAlign.Center)
                    val count = next.sections.sumOf { it.question_ids.size }
                    Txt(
                        "${tr("You cannot return to it. Next:", "अब आप इसमें वापस नहीं जा सकते। अगला:")} $nextName, $count ${tr("questions", "सवाल")}, ${minutesOf(next.duration_sec)} ${tr("min", "मिनट")}.",
                        color = nk.muted, align = TextAlign.Center,
                    )
                    MainButton(tr("Start $nextName", "$nextName शुरू करें"), { vm.startNextPart() })
                }
            }
        }
    }
}

// ---------- during the test ----------

private class Look(val back: Color, val ink: Color, val edge: Color)

private fun lookOf(state: String, c: NkColors): Look = when (state) {
    "answered" -> Look(c.success, c.onStatus, c.success)
    "not-answered" -> Look(c.card, c.danger, c.danger)
    "marked" -> Look(c.accent, c.onAccent, if (c.isLight) c.ctaEdge else c.accent)
    "answered-marked" -> Look(c.accent, c.onAccent, c.success)
    else -> Look(c.soft, c.text, c.border)
}

@Composable
private fun Running(loaded: LoadedTest, run: RunState, vm: TestVm) {
    val go = LocalGo.current
    val lg = lang
    val now by vm.now.collectAsStateWithLifecycle()
    val groups = remember(loaded, run.choice) { vm.groups(loaded.test, run) }
    val group = groups[run.groupIdx]
    val flat = remember(group) { group.sections.flatMap { s -> s.question_ids.map { Placed(it, s) } } }
    val index = maxOf(0, flat.indexOfFirst { it.qid == run.current })
    val current = flat[index]
    val question = loaded.questions.getValue(current.qid)
    val left = ((run.groupEndsAt - now) / 1000).toInt().coerceAtLeast(0)
    val lastPart = run.groupIdx == groups.lastIndex
    val groupName = nameIn(lg, group.name, group.name_hi)
    var sheet by rememberSaveable { mutableStateOf(false) }
    var pausing by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { pausing = true }
    fun next() { if (index < flat.lastIndex) vm.goTo(flat[index + 1].qid) else sheet = true }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(nk.card).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconBtn(Icons.Filled.Pause, tr("Pause test", "टेस्ट रोकें"), { pausing = true }, Modifier.clip(RoundedCornerShape(12.dp)).background(nk.inner))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(fmtTime(left), size = 21, weight = FontWeight.Black, color = if (left < 300) nk.danger else nk.text)
                    Txt((if (groups.size > 1) "$groupName · " else "") + tr("time left", "समय बाकी"), size = 12, color = nk.muted, maxLines = 1)
                }
                SmallChoice("EN", run.lang == "en", { vm.setLang("en") })
                SmallChoice("हि", run.lang == "hi", { vm.setLang("hi") })
                IconBtn(Icons.Filled.GridView, tr("All questions", "सभी सवाल"), { sheet = true }, Modifier.clip(RoundedCornerShape(12.dp)).background(nk.text), tint = nk.bg)
            }
            if (group.sections.size > 1) ChipRow(
                group.sections.map { s -> s.id to "${nameIn(lg, s.name, s.name_hi)} ${s.question_ids.count { it in run.answers }}/${s.question_ids.size}" },
                current.section.id, { id -> group.sections.firstOrNull { it.id == id }?.question_ids?.firstOrNull()?.let { vm.goTo(it) } }, side = 12.dp,
            )
            Strip(flat.map { questionState(run, it.qid) }, index)
        }
        Line()
        // key: a new question starts at the top
        key(current.qid) {
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Txt("${tr("Question", "सवाल")} ${index + 1} ${tr("of", "/")} ${flat.size}", Modifier.weight(1f), weight = FontWeight.ExtraBold)
                        Pill("+${num(loaded.test.marks_correct)}", nk.successTint, nk.success)
                        Pill("−${num(loaded.test.marks_wrong)}", nk.dangerTint, nk.danger)
                        Pill(fmtTime(remember(now, run) { vm.secondsOnCurrent(run) }), nk.inner, nk.text)
                    }
                    if (current.qid in run.marked) Pill("★ " + tr("Marked for review", "रिव्यू के लिए चिह्नित"), nk.accent, nk.onAccent)
                    QuestionBody(question, run.lang, run.answers[current.qid], reveal = false, onChoose = { vm.choose(it) })
                    ReportButton(current.qid, long = true)
                }
            }
        }
        Line()
        Row(Modifier.fillMaxWidth().background(nk.card).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(tr("Mark & Next", "चिह्नित, आगे"), { vm.mark(true); next() }, Modifier.weight(1.1f))
            OutlineButton(tr("Clear", "हटाएँ"), { vm.clear() }, Modifier.weight(0.8f), enabled = current.qid in run.answers, ink = nk.text, edge = nk.line)
            MainButton(tr("Save & Next", "सेव, आगे") + " →", { vm.mark(false); next() }, Modifier.weight(1.3f))
        }
    }

    if (sheet) QuestionSheet(
        run, flat, current.qid, if (lastPart) tr("Submit test", "टेस्ट सबमिट करें") else tr("Submit $groupName", "$groupName सबमिट करें"),
        onOpen = { vm.goTo(it); sheet = false }, onSubmit = { sheet = false; confirm = true }, onClose = { sheet = false },
    )
    if (pausing) AskDialog(
        tr("Pause the test?", "टेस्ट रोकें?"),
        tr(
            "Your answers and the ${fmtTime(left)} left are saved. Resume any time from Home or the test list.",
            "आपके उत्तर और बचा हुआ समय (${fmtTime(left)}) सेव रहेंगे। होम या टेस्ट की सूची से कभी भी फिर शुरू करें।",
        ),
        tr("Pause & exit", "रोकें और बाहर जाएँ"), { vm.pause(); go.home() }, { pausing = false },
    )
    if (confirm) {
        val states = flat.map { questionState(run, it.qid) }
        AskDialog(
            if (lastPart) tr("Submit the test?", "टेस्ट सबमिट करें?") else tr("Submit $groupName?", "$groupName सबमिट करें?"),
            tr("${fmtTime(left)} still left.", "अभी ${fmtTime(left)} बाकी है।") + " " +
                if (lastPart) tr("You can't change answers after this.", "इसके बाद उत्तर नहीं बदल सकते।")
                else tr("You can't come back to $groupName.", "आप $groupName में वापस नहीं आ सकते।"),
            tr("Submit", "सबमिट"), { confirm = false; vm.submitPart() }, { confirm = false },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SumBox(states.count { it == "answered" || it == "answered-marked" }, tr("Answered", "हल किए"), nk.successTint, nk.success, Modifier.weight(1f))
                SumBox(states.count { it == "not-answered" }, tr("Skipped", "छोड़े"), nk.dangerTint, nk.danger, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SumBox(states.count { it == "marked" || it == "answered-marked" }, tr("Marked", "चिह्नित"), nk.tint, nk.text, Modifier.weight(1f))
                SumBox(states.count { it == "not-visited" }, tr("Not seen", "नहीं देखे"), nk.inner, nk.text, Modifier.weight(1f))
            }
        }
    }
}

/** One small tick for each question, coloured by its state. The open question is taller. */
@Composable
private fun Strip(states: List<String>, current: Int) {
    val c = nk
    Canvas(Modifier.fillMaxWidth().height(9.dp).padding(horizontal = 12.dp)) {
        val step = size.width / states.size
        val w = (step - 1.dp.toPx()).coerceAtLeast(1f)
        states.forEachIndexed { i, s ->
            val color = when (s) {
                "answered" -> c.success
                "not-answered" -> c.danger.copy(alpha = 0.45f)
                "marked", "answered-marked" -> c.accent
                else -> c.soft
            }
            val h = if (i == current) size.height else size.height * 0.55f
            drawRoundRect(if (i == current) c.text else color, Offset(i * step, (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestionSheet(run: RunState, flat: List<Placed>, current: String, submit: String, onOpen: (String) -> Unit, onSubmit: () -> Unit, onClose: () -> Unit) {
    val c = nk
    val lg = lang
    val numbers = flat.withIndex().associate { (i, p) -> p.qid to i + 1 }
    val states = flat.associate { it.qid to questionState(run, it.qid) }
    fun count(vararg names: String) = states.values.count { it in names }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Txt(tr("All questions", "सभी सवाल"), size = 18, weight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Legend(count("answered", "answered-marked"), tr("Answered", "हल किए"), lookOf("answered", c), Modifier.weight(1f))
                Legend(count("not-answered"), tr("Not answered", "हल नहीं किए"), lookOf("not-answered", c), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Legend(count("marked", "answered-marked"), tr("Marked for review", "रिव्यू के लिए"), lookOf("marked", c), Modifier.weight(1f))
                Legend(count("not-visited"), tr("Not seen yet", "अभी नहीं देखे"), lookOf("not-visited", c), Modifier.weight(1f))
            }
            for ((section, items) in flat.groupBy { it.section }) {
                Txt(nameIn(lg, section.name, section.name_hi), size = 15, weight = FontWeight.Bold)
                for (line in items.chunked(6)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (p in line) {
                        val state = states.getValue(p.qid)
                        val look = lookOf(state, c)
                        val shape = RoundedCornerShape(10.dp)
                        val label = "${tr("Question", "सवाल")} ${numbers[p.qid]}, ${stateLabel(state)}"
                        Box(
                            Modifier.weight(1f).aspectRatio(1f)
                                .then(if (p.qid == current) Modifier.border(2.dp, c.text, RoundedCornerShape(13.dp)).padding(3.dp) else Modifier)
                                .clip(shape).background(look.back).border(2.dp, look.edge, shape).clickable(role = Role.Button) { onOpen(p.qid) }
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) { Txt("${numbers[p.qid]}", size = 15, weight = FontWeight.ExtraBold, color = look.ink, maxLines = 1) }
                    }
                    repeat(6 - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            StrongButton(submit, onSubmit, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun stateLabel(state: String): String = when (state) {
    "answered" -> tr("answered", "हल किया")
    "not-answered" -> tr("not answered", "हल नहीं किया")
    "marked" -> tr("marked for review", "रिव्यू के लिए चिह्नित")
    "answered-marked" -> tr("answered and marked", "हल किया और चिह्नित")
    else -> tr("not seen", "नहीं देखा")
}

@Composable
private fun Legend(n: Int, label: String, look: Look, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val shape = RoundedCornerShape(8.dp)
        Box(Modifier.size(width = 36.dp, height = 28.dp).clip(shape).background(look.back).border(1.dp, look.edge, shape), contentAlignment = Alignment.Center) {
            Txt("$n", size = 13, weight = FontWeight.ExtraBold, color = look.ink)
        }
        Txt(label, size = 13)
    }
}

@Composable
private fun SumBox(n: Int, label: String, back: Color, ink: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(back).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Txt("$n", size = 20, weight = FontWeight.Black, color = ink)
        Txt(label, size = 13, weight = FontWeight.SemiBold, color = ink)
    }
}

/** A question with two buttons: stay ("Keep going"), and the action. */
@Composable
fun AskDialog(
    title: String, text: String, action: String, onAction: () -> Unit, onClose: () -> Unit, stay: String? = null, extra: @Composable () -> Unit = {},
) {
    Dialog(onClose) {
        NkCard(padding = 20.dp, gap = 12.dp) {
            Txt(title, size = 19, weight = FontWeight.ExtraBold)
            Txt(text, size = 15, color = nk.muted)
            extra()
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton(stay ?: tr("Keep going", "जारी रखें"), onClose, Modifier.weight(1f), ink = nk.text, edge = nk.line)
                StrongButton(action, onAction, Modifier.weight(1f))
            }
        }
    }
}
