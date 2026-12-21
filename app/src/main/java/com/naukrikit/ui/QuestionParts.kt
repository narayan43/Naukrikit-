package com.naukrikit.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.QOption
import com.naukrikit.core.Question
import com.naukrikit.core.RichText
import com.naukrikit.core.pick

/** Passage, question, pictures and options. reveal = show which option is right. */
@Composable
fun QuestionBody(q: Question, qLang: String, chosen: String?, reveal: Boolean, onChoose: ((String) -> Unit)?) {
    val scale = LocalScale.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val passage = pick(q.passage, qLang)
        if (passage.isNotEmpty()) NkCard(color = nk.inner) { RichText(passage, size = 15 * scale) }
        RichText(pick(q.q, qLang), size = 17 * scale, weight = 600)
        for (file in q.images) QuestionPicture(file, tr("Question figure", "प्रश्न का चित्र"), zoom = true)
        for (o in q.options) OptionCard(q, o, qLang, chosen, reveal, onChoose)
    }
}

@Composable
private fun OptionCard(q: Question, o: QOption, qLang: String, chosen: String?, reveal: Boolean, onChoose: ((String) -> Unit)?) {
    val isChosen = chosen == o.key
    val right = reveal && q.answer == o.key
    val wrong = reveal && isChosen && !right
    val edge = when { right -> nk.success; wrong -> nk.danger; isChosen -> nk.mark; else -> nk.line }
    val back = when { right -> nk.successTint; wrong -> nk.dangerTint; isChosen -> nk.selected; else -> nk.inner }
    val shape = RoundedCornerShape(12.dp)
    val text = pick(o, qLang)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(back).border(if (isChosen || right) 2.dp else 1.dp, edge, shape)
            .selectable(isChosen, enabled = onChoose != null, role = Role.RadioButton, onClick = { onChoose?.invoke(o.key) })
            .heightIn(min = 54.dp).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(when { right -> nk.success; wrong -> nk.danger; isChosen -> nk.mark; else -> nk.soft }),
            contentAlignment = Alignment.Center,
        ) {
            Txt(o.key.uppercase(), size = 14, weight = FontWeight.ExtraBold, color = when { right || wrong -> nk.onStatus; isChosen -> nk.onMark; else -> nk.muted })
        }
        Column(Modifier.weight(1f)) {
            if (text.isNotEmpty()) RichText(text, size = 16 * LocalScale.current, weight = 500)
            val picture = o.img
            if (picture != null) QuestionPicture(picture, "${tr("Option", "विकल्प")} ${o.key.uppercase()}", zoom = false)
        }
        if (right) Icon(Icons.Filled.CheckCircle, tr("Correct answer", "सही उत्तर"), tint = nk.success)
        if (wrong) Icon(Icons.Filled.Cancel, tr("Your answer, wrong", "आपका उत्तर, गलत"), tint = nk.danger)
    }
}

/** On white, because the pictures have black lines. */
@Composable
private fun QuestionPicture(file: String, label: String, zoom: Boolean) {
    val bitmap = picture(file) ?: return
    var open by rememberSaveable(file) { mutableStateOf(false) }
    Box(
        Modifier.widthIn(max = (bitmap.width + 16).dp).clip(RoundedCornerShape(8.dp)).background(Color.White)
            .then(if (zoom) Modifier.clickable { open = true } else Modifier).padding(8.dp),
    ) {
        Image(bitmap, label, Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat() / bitmap.height), contentScale = ContentScale.Fit)
    }
    if (open) ZoomDialog(bitmap, label) { open = false }
}

@Composable
private fun ZoomDialog(bitmap: ImageBitmap, label: String, onClose: () -> Unit) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var move by remember { mutableStateOf(Offset.Zero) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color.White).pointerInput(Unit) {
                detectTransformGestures { _, pan, change, _ ->
                    zoom = (zoom * change).coerceIn(1f, 6f)
                    move = if (zoom == 1f) Offset.Zero else move + pan
                }
            },
        ) {
            Image(
                bitmap, label,
                Modifier.fillMaxSize().padding(16.dp).graphicsLayer(scaleX = zoom, scaleY = zoom, translationX = move.x, translationY = move.y),
                contentScale = ContentScale.Fit,
            )
            IconBtn(Icons.Filled.Close, tr("Close", "बंद करें"), onClose, Modifier.align(Alignment.TopEnd).padding(8.dp), tint = Color.Black)
        }
    }
}

@Composable
private fun sourceLabel(source: String): String = when (source) {
    "official" -> tr("Official solution", "आधिकारिक हल")
    "teacher" -> tr("Teacher’s solution", "शिक्षक का हल")
    "ai_verified" -> tr("AI solution · checked", "AI हल · जाँचा हुआ")
    else -> tr("AI solution · being verified", "AI हल · जाँच जारी")
}

@Composable
fun SolutionBox(q: Question) {
    NkCard(color = nk.inner, border = nk.success, gap = 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Txt("${tr("Answer", "उत्तर")}: ${q.answer?.uppercase() ?: "—"}", weight = FontWeight.ExtraBold, color = nk.success)
            Pill(sourceLabel(q.solution_source), nk.soft, nk.muted)
        }
        if (q.status == "needs_review") Pill(tr("answer under review", "उत्तर की जाँच जारी"), nk.warningTint, nk.warning)
        RichText(q.solution.ifEmpty { tr("Solution coming soon.", "हल जल्द आएगा।") }, size = 15 * LocalScale.current)
    }
}

@Composable
fun SaveButton(qid: String) {
    val student = LocalStudent.current
    val saved by student.saved.collectAsStateWithLifecycle()
    val on = qid in saved
    OutlineButton(
        if (on) tr("Saved", "सेव है") else tr("Save", "सेव करें"), { student.toggleSaved(qid) },
        icon = if (on) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, ink = if (on) nk.mark else nk.text, edge = nk.line,
    )
}

@Composable
fun ReportButton(qid: String, long: Boolean) {
    val student = LocalStudent.current
    val reports by student.reports.collectAsStateWithLifecycle()
    val on = qid in reports
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { student.toggleReport(qid) }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Flag, null, Modifier.size(20.dp), tint = if (on) nk.danger else nk.muted)
        Txt(
            when {
                on -> tr("Reported · tap to undo", "रिपोर्ट हो गई · वापस लें")
                long -> tr("Report a problem with this question", "इस सवाल में गलती बताएँ")
                else -> tr("Report a problem", "गलती बताएँ")
            },
            size = 14, weight = FontWeight.SemiBold, color = nk.muted,
        )
    }
}

/** Changes the language of questions and options. */
@Composable
fun QuestionLangButton() {
    val student = LocalStudent.current
    val settings by student.settings.collectAsStateWithLifecycle()
    val hindi = settings.qLang == "hi"
    OutlineButton(
        if (hindi) "हि" else "EN", { student.setSettings { it.copy(qLang = if (hindi) "en" else "hi") } },
        icon = Icons.Filled.Translate, ink = nk.text, edge = nk.line,
    )
}
