package com.naukrikit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.Profile
import com.naukrikit.data.nowIso

/** A name is enough: this version has no accounts yet, everything stays on this phone. */
@Composable
fun LoginScreen() {
    val student = LocalStudent.current
    var legal by rememberSaveable { mutableStateOf<String?>(null) }
    val open = legal
    if (open != null) {
        BackHandler { legal = null }
        LegalScreen(open) { legal = null }
        return
    }
    val settings by student.settings.collectAsStateWithLifecycle()
    var adult by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                ChipButton("English", settings.lang == "en", { student.setSettings { it.copy(lang = "en") } }, role = Role.RadioButton)
                ChipButton("हिन्दी", settings.lang == "hi", { student.setSettings { it.copy(lang = "hi") } }, role = Role.RadioButton)
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BrandName(38)
                Txt(tr("Government exam prep, simple and free", "सरकारी परीक्षा की तैयारी, आसान और मुफ़्त"), color = nk.muted, align = TextAlign.Center)
            }
            NkCard(padding = 18.dp, gap = 14.dp) {
                Txt(tr("Start preparing", "तैयारी शुरू करें"), size = 20, weight = FontWeight.ExtraBold)
                Row(
                    Modifier.fillMaxWidth().toggleable(adult, role = Role.Checkbox, onValueChange = { adult = it }),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NkCheck(adult)
                    Txt(
                        tr("I am 18 or older and agree to the Terms and Privacy Policy.", "मेरी उम्र 18 साल या उससे ज़्यादा है और मैं शर्तों और प्राइवेसी पॉलिसी से सहमत हूँ।"),
                        Modifier.weight(1f), size = 14,
                    )
                }
                Row {
                    LinkText(tr("Terms", "शर्तें"), { legal = "terms" })
                    LinkText(tr("Privacy Policy", "प्राइवेसी पॉलिसी"), { legal = "privacy" })
                }
                OutlinedTextField(
                    name, { name = it.take(80) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Txt(tr("Your name", "आपका नाम"), size = 13, color = nk.muted) },
                )
                MainButton(
                    tr("Start", "शुरू करें"),
                    { student.setProfile(Profile(name = name.trim().ifEmpty { "Aspirant" }, adult_confirmed = true, created_at = nowIso())) },
                    Modifier.fillMaxWidth(), enabled = adult,
                )
                if (!adult) Txt(tr("Tick the box above to continue.", "आगे बढ़ने के लिए ऊपर का बॉक्स टिक करें।"), size = 13, color = nk.muted)
                Txt(tr("Your progress is saved only on this phone.", "आपकी प्रगति सिर्फ़ इसी फ़ोन पर सेव होती है।"), size = 13, color = nk.muted)
            }
        }
    }
}

/** The tick box only; the whole row around it is what the student taps. */
@Composable
fun NkCheck(on: Boolean) = Checkbox(
    on, null,
    colors = CheckboxDefaults.colors(checkedColor = nk.mark, checkmarkColor = nk.onMark, uncheckedColor = nk.line),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) = WithCatalog { cat ->
    val student = LocalStudent.current
    val profile by student.profile.collectAsStateWithLifecycle()
    val lg = lang
    var picked by rememberSaveable { mutableStateOf(profile?.exams?.filter { cat.exam(it) != null } ?: emptyList()) }
    var primary by rememberSaveable { mutableStateOf(profile?.primary) }
    val counts = remember(cat) { cat.tests.groupingBy { it.exam_id }.eachCount() }

    fun toggle(id: String) {
        picked = if (id in picked) picked - id else picked + id
        if (primary !in picked) primary = picked.firstOrNull()
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            Page {
                item {
                    Title(
                        tr("Choose your exams", "अपनी परीक्षाएँ चुनें"),
                        tr(
                            "Pick one or more. Star the exam you practise most: the big buttons on Home open it.",
                            "एक या ज़्यादा चुनें। जिसकी सबसे ज़्यादा तैयारी करते हैं उसे मुख्य बनाएँ: होम के बड़े बटन उसी को खोलते हैं।",
                        ),
                    )
                }
                for ((category, exams) in cat.examsByCategory) {
                    item { Heading(nameIn(lg, category.name, category.name_hi)) }
                    for (ex in exams) item(key = ex.id) {
                        val on = ex.id in picked
                        NkCard(border = if (on) nk.mark else nk.border, padding = 0.dp) {
                            Row(
                                Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox, onValueChange = { toggle(ex.id) }).padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ExamLogo(ex.logo, ex.short_name)
                                Column(Modifier.weight(1f)) {
                                    Txt(nameIn(lg, ex.name, ex.name_hi), weight = FontWeight.Bold)
                                    val stages = ex.stages.joinToString(" · ") { nameIn(lg, it.name, it.name_hi) }
                                    val n = counts[ex.id] ?: 0
                                    Txt("$stages · ${if (n > 0) "$n ${tr("tests", "टेस्ट")}" else tr("Coming soon", "जल्द आ रहा है")}", size = 13, color = nk.muted)
                                }
                                val box = RoundedCornerShape(8.dp)
                                Box(
                                    Modifier.size(28.dp).clip(box).background(if (on) nk.mark else nk.inner).border(1.dp, if (on) nk.mark else nk.line, box),
                                    contentAlignment = Alignment.Center,
                                ) { if (on) Icon(Icons.Filled.Check, null, Modifier.size(20.dp), tint = nk.onMark) }
                            }
                            if (on) {
                                val main = primary == ex.id
                                OutlineButton(
                                    if (main) tr("Primary", "मुख्य") else tr("Make primary", "मुख्य बनाएँ"), { primary = ex.id },
                                    Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                    icon = if (main) Icons.Filled.Star else Icons.Filled.StarBorder, ink = if (main) nk.mark else nk.text, edge = if (main) nk.mark else nk.line,
                                )
                            }
                        }
                    }
                }
            }
        }
        Line()
        Box(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(12.dp), contentAlignment = Alignment.Center) {
            MainButton(
                tr("Continue", "आगे बढ़ें"),
                {
                    val p = profile
                    if (p != null) {
                        student.setProfile(p.copy(exams = picked, primary = primary ?: picked.firstOrNull()))
                        onDone()
                    }
                },
                Modifier.widthIn(max = 480.dp).fillMaxWidth(), enabled = picked.isNotEmpty(),
            )
        }
    }
}
