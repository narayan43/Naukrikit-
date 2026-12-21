package com.naukrikit.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naukrikit.core.RichText
import com.naukrikit.core.num
import com.naukrikit.core.pct
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Speed Drills: quick sums and alphabet questions. The answer is checked as soon as it is long enough. Nothing here is saved. */
@Composable
fun DrillsScreen() {
    val go = LocalGo.current
    val lg = lang
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val buzz = remember { Buzz(context.applicationContext) }
    DisposableEffect(buzz) { onDispose { buzz.release() } }

    var subject by rememberSaveable { mutableStateOf("maths") }
    var topic by rememberSaveable { mutableStateOf(MIX) }
    var tab by rememberSaveable { mutableStateOf("practice") }
    var sound by rememberSaveable { mutableStateOf(true) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var solved by rememberSaveable { mutableIntStateOf(0) }
    var correct by rememberSaveable { mutableIntStateOf(0) }
    var spentMs by rememberSaveable { mutableLongStateOf(0L) }

    var question by remember { mutableStateOf(newDrill(subject, topic)) }
    var typed by remember { mutableStateOf("") }
    var right by remember { mutableStateOf<Boolean?>(null) } // null = not answered yet
    var since by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var coming by remember { mutableStateOf<Job?>(null) }

    fun next() {
        coming?.cancel()
        question = newDrill(subject, topic)
        typed = ""
        right = null
        since = SystemClock.elapsedRealtime()
    }
    fun open(newSubject: String, newTopic: String) {
        subject = newSubject
        topic = newTopic
        next()
    }
    fun press(key: String) {
        if (right != null) return
        when (key) {
            "C" -> typed = ""
            "DEL" -> typed = typed.dropLast(1)
            else -> {
                typed += key
                if (typed.length < question.answer.length) return
                val ok = typed == question.answer
                solved++
                spentMs += SystemClock.elapsedRealtime() - since
                if (ok) { correct++; streak++ } else streak = 0
                right = ok
                if (sound) buzz.answer(ok)
                coming = scope.launch { delay(if (ok) 380L else 1000L); next() }
            }
        }
    }

    Page {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Filled.ChevronLeft, tr("Back", "वापस"), { go.back() })
                Title(tr("Speed Drills", "स्पीड ड्रिल"), tr("Quick sums and alphabet practice", "तेज़ गणना और वर्णमाला का अभ्यास"), Modifier.weight(1f))
                IconBtn(
                    if (sound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    if (sound) tr("Turn sound off", "आवाज़ बंद करें") else tr("Turn sound on", "आवाज़ चालू करें"), { sound = !sound },
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallChoice(tr("Maths (Quick Calc)", "गणित (तेज़ गणना)"), subject == "maths", { open("maths", MIX) }, Modifier.weight(1f))
                SmallChoice(tr("Reasoning (Alphabet)", "रीज़निंग (वर्णमाला)"), subject == "reasoning", { open("reasoning", MIX) }, Modifier.weight(1f))
            }
        }
        item { TabRow(listOf(TabItem("practice", tr("Practice", "अभ्यास")), TabItem("tricks", tr("Study (Tricks)", "पढ़ें (ट्रिक)"))), tab, { tab = it; next() }) }
        if (tab == "practice") {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Live(Icons.Filled.LocalFireDepartment, "$streak", tr("Right in a row", "लगातार सही"), nk.mark)
                    Live(Icons.Filled.AccessTime, if (solved == 0) "—" else "${num(((spentMs / solved) / 100) / 10.0)}s", tr("Average time", "औसत समय"), nk.text)
                    Live(Icons.Filled.CheckCircle, "${pct(correct, solved)}%", tr("Accuracy", "सटीकता"), nk.success)
                }
            }
            item { ChipRow(DRILL_TOPICS.getValue(subject).map { it.id to nameIn(lg, it.en, it.hi) }, topic, { open(subject, it) }) }
            item {
                val edge = when (right) { true -> nk.success; false -> nk.danger; null -> nk.line }
                val name = DRILL_TOPICS.getValue(subject).firstOrNull { it.id == question.topic }
                NkCard(border = edge, padding = 18.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (name != null) Txt(nameIn(lg, name.en, name.hi), size = 13, weight = FontWeight.Bold, color = nk.muted)
                        Txt(nameIn(lg, question.en, question.hi), size = 27, weight = FontWeight.Black, align = TextAlign.Center)
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            Modifier.fillMaxWidth(0.75f).clip(shape).background(nk.inner).border(2.dp, edge, shape).heightIn(min = 58.dp).padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (typed.isEmpty()) Txt(tr("Type the answer", "उत्तर लिखें"), color = nk.muted)
                            else Txt(typed, size = 24, weight = FontWeight.Black, color = if (right == null) nk.text else edge)
                        }
                        Txt(
                            when (right) { true -> tr("Correct!", "सही!"); false -> "${tr("Answer", "उत्तर")}: ${question.answer}"; null -> " " },
                            weight = FontWeight.ExtraBold, color = edge,
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (question.letter) {
                        for (line in ('A'..'Z').map { it.toString() }.chunked(7)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (k in line) Key(k) { press(k) }
                            repeat(7 - line.size) { Spacer(Modifier.weight(1f)) }
                        }
                    } else {
                        for (line in listOf("123", "456", "789")) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (k in line) Key(k.toString()) { press(k.toString()) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Key("C") { press("C") }
                            Key("0") { press("0") }
                            Key("DEL", Icons.AutoMirrored.Filled.Backspace) { press("DEL") }
                        }
                    }
                }
            }
        } else {
            for (t in DRILL_TRICKS.filter { it.subject == subject }) item(key = t.topic) {
                NkCard(gap = 10.dp) {
                    Txt(t.title, weight = FontWeight.ExtraBold)
                    Txt(t.text, size = 15, color = nk.muted)
                    RichText("$$" + t.formula + "$$", size = 17 * LocalScale.current)
                    NkCard(color = nk.inner, padding = 10.dp) { Txt("${tr("Example", "उदाहरण")}: ${t.example}", size = 14, weight = FontWeight.SemiBold) }
                    MainButton(tr("Practise this trick", "इस ट्रिक का अभ्यास करें"), { tab = "practice"; open(subject, t.topic) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Live(icon: ImageVector, value: String, label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, label, Modifier.size(20.dp), tint = color)
        Txt(value, weight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
private fun RowScope.Key(text: String, icon: ImageVector? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.weight(1f).clip(shape).background(nk.card).border(1.dp, nk.line, shape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Icon(icon, tr("Delete last", "आखिरी मिटाएँ"), tint = nk.text)
        else Txt(text, size = 19, weight = FontWeight.ExtraBold, color = if (text == "C") nk.danger else nk.text)
    }
}
