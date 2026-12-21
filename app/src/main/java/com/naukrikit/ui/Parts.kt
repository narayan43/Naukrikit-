package com.naukrikit.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.Catalog
import com.naukrikit.core.Question
import com.naukrikit.data.LoadState
import com.naukrikit.data.Nk

// ---------- page frame ----------

/** A scrolling page with the usual side space. On tablets the content stays 640dp wide. */
@Composable
fun Page(state: LazyListState = rememberLazyListState(), gap: Dp = 12.dp, content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 640.dp).fillMaxSize(), state = state,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(gap), content = content,
        )
    }
}

@Composable
fun Title(title: String, sub: String? = null, modifier: Modifier = Modifier) {
    Column(modifier) {
        Txt(title, Modifier.semantics { heading() }, size = 22, weight = FontWeight.ExtraBold)
        if (sub != null) Txt(sub, size = 14, color = nk.muted)
    }
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) =
    Txt(text, modifier.padding(top = 8.dp).semantics { heading() }, size = 17, weight = FontWeight.ExtraBold)

/** A heading with a link on the right. */
@Composable
fun HeadingWithLink(text: String, link: String, onLink: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Heading(text, Modifier.weight(1f))
        LinkText(link, onLink)
    }
}

@Composable
fun LinkText(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = nk.mark) {
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Txt(text, size = 15, weight = FontWeight.Bold, color = color) }
}

@Composable
fun BrandName(size: Int = 22) {
    val s = size * LocalScale.current
    val c = nk
    val name = buildAnnotatedString {
        append("Naukri")
        withStyle(if (c.isLight) SpanStyle(color = Color.Black, background = c.accent) else SpanStyle(color = c.accent)) { append("Kit") }
    }
    androidx.compose.material3.Text(name, color = c.text, fontSize = s.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
}

// ---------- cards and rows ----------

@Composable
fun NkCard(
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, color: Color = nk.card, border: Color = nk.border, radius: Dp = 16.dp,
    padding: Dp = 14.dp, gap: Dp = 0.dp, content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    var m = modifier.fillMaxWidth().clip(shape).background(color).border(1.dp, border, shape)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Column(m.padding(padding), verticalArrangement = Arrangement.spacedBy(gap), content = content)
}

/** The dark block: score, profile, "Up next". */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    NkCard(modifier, color = nk.hero, border = nk.heroBorder, radius = 20.dp, padding = 18.dp, content = content)

/** Icon, title, small line, arrow. */
@Composable
fun RowLink(title: String, sub: String?, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: String? = null, icon: @Composable () -> Unit) {
    NkCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            icon()
            Column(Modifier.weight(1f)) {
                Txt(title, weight = FontWeight.Bold)
                if (sub != null) Txt(sub, size = 13, color = nk.muted)
            }
            if (trailing != null) Txt(trailing, size = 13, color = nk.muted)
            Icon(Icons.Filled.ChevronRight, null, tint = nk.muted)
        }
    }
}

@Composable
fun IconBox(icon: ImageVector, tint: Color = nk.mark) {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(nk.inner), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(22.dp), tint = tint)
    }
}

@Composable
fun IconBtn(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = nk.text, enabled: Boolean = true) {
    IconButton(onClick, modifier.size(48.dp), enabled = enabled) { Icon(icon, label, tint = if (enabled) tint else tint.copy(alpha = 0.35f)) }
}

/** The square with a number at the left of a test, note or result. */
@Composable
fun Tile(main: String, small: String? = null, back: Color = nk.tint, ink: Color = nk.mark) {
    Column(
        Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(back).padding(4.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Txt(main, size = 14, weight = FontWeight.Black, color = ink, maxLines = 1)
        if (small != null) Txt(small, size = 11, weight = FontWeight.Bold, color = ink, maxLines = 1)
    }
}

@Composable
fun Pill(text: String, back: Color = nk.inner, ink: Color = nk.muted) {
    Box(Modifier.clip(CircleShape).background(back).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Txt(text, size = 12, weight = FontWeight.Bold, color = ink)
    }
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier = Modifier, small: String = "", color: Color = nk.text) {
    NkCard(modifier, padding = 12.dp) {
        Txt(label, size = 13, color = nk.muted, maxLines = 2)
        Row(verticalAlignment = Alignment.Bottom) {
            Txt(value, size = 19, weight = FontWeight.Black, color = color)
            if (small.isNotEmpty()) Txt(small, size = 13, weight = FontWeight.Bold, color = nk.muted)
        }
    }
}

/** percent: 0 to 100 */
@Composable
fun ProgressLine(percent: Int, modifier: Modifier = Modifier, color: Color = nk.mark, track: Color = nk.soft, thick: Dp = 6.dp) {
    Box(modifier.fillMaxWidth().height(thick).clip(CircleShape).background(track)) {
        if (percent > 0) Box(Modifier.fillMaxWidth(percent.coerceIn(0, 100) / 100f).fillMaxHeight().clip(CircleShape).background(color))
    }
}

@Composable
fun DoneLine(done: Int, total: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val p = if (done > 0) maxOf(2, com.naukrikit.core.pct(done, total)) else 0
        ProgressLine(p, Modifier.weight(1f))
        Txt("$done / $total ${tr("tests done", "टेस्ट पूरे")}", size = 13, weight = FontWeight.SemiBold, color = nk.muted)
    }
}

// ---------- buttons ----------

/** The yellow button. */
@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) =
    BaseButton(text, onClick, modifier, enabled, icon, nk.accent, nk.onAccent, if (nk.isLight) nk.ctaEdge else null)

/** Black on white, or white on black: "Submit". */
@Composable
fun StrongButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    BaseButton(text, onClick, modifier, enabled, null, nk.text, nk.bg, null)

@Composable
fun OutlineButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null,
    ink: Color = nk.mark, edge: Color = ink,
) = BaseButton(text, onClick, modifier, enabled, icon, Color.Transparent, ink, edge)

@Composable
private fun BaseButton(text: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean, icon: ImageVector?, back: Color, ink: Color, edge: Color?) {
    Button(
        onClick, modifier.heightIn(min = 48.dp).alpha(if (enabled) 1f else 0.4f), enabled = enabled, shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = back, contentColor = ink, disabledContainerColor = back, disabledContentColor = ink),
        border = if (edge != null) BorderStroke(1.dp, edge) else null,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.padding(end = 6.dp).size(18.dp), tint = ink)
        Txt(text, size = 15, weight = FontWeight.ExtraBold, color = ink, align = TextAlign.Center)
    }
}

// ---------- choices ----------

/** One round choice. Active: text colour as background. */
@Composable
fun ChipButton(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, role: Role = Role.Tab) {
    Box(
        modifier.clip(CircleShape).background(if (on) nk.text else nk.card).border(1.dp, if (on) nk.text else nk.line, CircleShape)
            .selectable(on, role = role, onClick = onClick).heightIn(min = 42.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Txt(text, size = 14, weight = FontWeight.Bold, color = if (on) nk.bg else nk.text, maxLines = 1) }
}

/** A row of chips that scrolls sideways and keeps the active one in view. items = id to label. */
@Composable
fun ChipRow(items: List<Pair<String, String>>, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, side: Dp = 0.dp) {
    val state = rememberLazyListState()
    val index = items.indexOfFirst { it.first == value }
    LaunchedEffect(index, items.size) { if (index >= 0) state.animateScrollToItem(maxOf(0, index - 1)) }
    LazyRow(modifier.fillMaxWidth(), state = state, contentPadding = PaddingValues(horizontal = side), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(items) { _, (id, label) -> ChipButton(label, id == value, { onChange(id) }) }
    }
}

data class TabItem(val id: String, val label: String, val count: Int = 0)

/** Tabs with a line under the active one. */
@Composable
fun TabRow(items: List<TabItem>, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    val index = items.indexOfFirst { it.id == value }
    LaunchedEffect(index, items.size) { if (index >= 0) state.animateScrollToItem(maxOf(0, index - 1)) }
    Column(modifier.fillMaxWidth()) {
        LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            itemsIndexed(items) { _, t ->
                val on = t.id == value
                Column(Modifier.selectable(on, role = Role.Tab, onClick = { onChange(t.id) }), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.heightIn(min = 46.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(t.label, size = 15, weight = FontWeight.Bold, color = if (on) nk.text else nk.muted, maxLines = 1)
                        if (t.count > 0) Txt(" ${t.count}", size = 13, weight = FontWeight.SemiBold, color = nk.muted)
                    }
                    Box(Modifier.size(width = 56.dp, height = 3.dp).clip(CircleShape).background(if (on) nk.mark else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(nk.border))
    }
}

/** Two to five small choices side by side, as in Settings. Active: "selected" background with an outline. */
@Composable
fun SmallChoice(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.clip(shape).background(if (on) nk.selected else nk.inner).border(1.dp, if (on) nk.mark else nk.border, shape)
            .selectable(on, role = Role.RadioButton, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Txt(text, size = 14, weight = FontWeight.Bold, align = TextAlign.Center) }
}

// ---------- waiting, empty, wrong ----------

@Composable
fun Loading(label: String? = null) {
    Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(color = nk.mark)
        Txt(label ?: tr("Loading…", "लोड हो रहा है…"), color = nk.muted)
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    NkCard(Modifier.padding(16.dp), border = nk.danger, gap = 8.dp) {
        Txt(tr("Something went wrong", "कुछ गड़बड़ हो गई"), weight = FontWeight.Bold)
        Txt(message, size = 13, color = nk.muted)
        OutlineButton(tr("Try again", "फिर कोशिश करें"), onRetry)
    }
}

@Composable
fun EmptyBox(title: String, text: String? = null, action: (@Composable () -> Unit)? = null) {
    NkCard(padding = 24.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Txt(title, weight = FontWeight.Bold, align = TextAlign.Center)
            if (text != null) Txt(text, size = 14, color = nk.muted, align = TextAlign.Center)
            action?.invoke()
        }
    }
}

@Composable
fun ComingSoon(text: String, action: (@Composable () -> Unit)? = null) {
    NkCard(padding = 24.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBox(Icons.Filled.HourglassEmpty)
            Txt(tr("Coming soon", "जल्द आ रहा है"), size = 18, weight = FontWeight.ExtraBold)
            Txt(text, size = 14, color = nk.muted, align = TextAlign.Center)
            action?.invoke()
        }
    }
}

@Composable
fun SoonPill() = Pill(tr("Coming soon", "जल्द आ रहा है"), nk.tint, nk.text)

/** Shows content once the catalog is read; before that a spinner, or the error with a retry button. */
@Composable
fun WithCatalog(content: @Composable (Catalog) -> Unit) {
    val state by Nk.content.catalog.collectAsStateWithLifecycle()
    when (val s = state) {
        is LoadState.Ready -> content(s.value)
        is LoadState.Failed -> ErrorBox(s.message) { Nk.content.retry() }
        LoadState.Loading -> Loading()
    }
}

/** The same for the catalog and all questions. */
@Composable
fun WithQuestions(content: @Composable (Catalog, Map<String, Question>) -> Unit) {
    WithCatalog { cat ->
        val state by Nk.content.questions.collectAsStateWithLifecycle()
        when (val s = state) {
            is LoadState.Ready -> content(cat, s.value)
            is LoadState.Failed -> ErrorBox(s.message) { Nk.content.retry() }
            LoadState.Loading -> Loading(tr("Loading questions…", "सवाल लोड हो रहे हैं…"))
        }
    }
}

/** All questions by id. Empty until they are read. */
@Composable
fun questionsOrEmpty(): Map<String, Question> {
    val state by Nk.content.questions.collectAsStateWithLifecycle()
    return (state as? LoadState.Ready)?.value ?: emptyMap()
}

// ---------- pictures ----------

@Composable
fun picture(file: String): ImageBitmap? {
    var bitmap by remember(file) { mutableStateOf(Nk.content.cachedPicture(file)) }
    LaunchedEffect(file) { if (bitmap == null) bitmap = Nk.content.picture(file) }
    return bitmap
}

@Composable
fun ExamLogo(file: String, name: String, size: Dp = 44.dp) {
    val bitmap = picture(file)
    if (bitmap != null) Image(bitmap, "$name logo", Modifier.size(size)) else Box(Modifier.size(size))
}
