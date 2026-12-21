package com.naukrikit.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naukrikit.core.NoteMarkdown
import com.naukrikit.core.pct
import com.naukrikit.core.streakDays
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen() = WithCatalog { cat ->
    val student = LocalStudent.current
    val go = LocalGo.current
    val lg = lang
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by student.profile.collectAsStateWithLifecycle()
    val settings by student.settings.collectAsStateWithLifecycle()
    val prefs by student.prefs.collectAsStateWithLifecycle()
    val attempts by student.attempts.collectAsStateWithLifecycle()
    val answered by student.answered.collectAsStateWithLifecycle()
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    val savedText = tr("Your data is saved in the file.", "आपका डेटा फ़ाइल में सेव हो गया।")
    val failedText = tr("Could not save the file. Please try again.", "फ़ाइल सेव नहीं हो सकी। फिर कोशिश करें।")
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val out = context.contentResolver.openOutputStream(uri)
                    out?.use { it.write(student.exportAll().encodeToByteArray()) }
                    out != null
                } catch (e: IOException) {
                    false
                } catch (e: SecurityException) {
                    false
                }
            }
            Toast.makeText(context, if (ok) savedText else failedText, Toast.LENGTH_LONG).show()
        }
    }
    val me = profile ?: return@WithCatalog
    val days = remember(answered) { streakDays(answered.map { it.day }.toSet()) }

    Page {
        item {
            HeroCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FirstLetter(me.name)
                    Column(Modifier.weight(1f)) {
                        Txt(me.name, size = 20, weight = FontWeight.ExtraBold, color = nk.heroText)
                        Txt(tr("Saved on this phone only", "सिर्फ़ इसी फ़ोन पर सेव"), size = 13, color = nk.heroSoft)
                    }
                }
                Row(Modifier.padding(top = 14.dp)) {
                    Number("${attempts.size}", tr("Tests", "टेस्ट"), Modifier.weight(1f))
                    Number("${answered.size}", tr("Questions", "सवाल"), Modifier.weight(1f))
                    Number(if (answered.isEmpty()) "—" else "${pct(answered.count { it.correct }, answered.size)}%", tr("Accuracy", "सटीकता"), Modifier.weight(1f))
                    Number(if (days > 0) "🔥 $days" else "0", tr("Day streak", "लगातार दिन"), Modifier.weight(1f), accent = true)
                }
            }
        }
        item { HeadingWithLink(tr("My exams", "मेरी परीक्षाएँ"), "+ " + tr("Add exam", "परीक्षा जोड़ें")) { go.onboarding() } }
        for (ex in me.exams.mapNotNull { cat.exam(it) }) item(key = ex.id) {
            val on = me.primary == ex.id
            val total = cat.tests.count { it.exam_id == ex.id }
            val done = attempts.filter { it.exam_id == ex.id }.map { it.test_id }.distinct().size
            NkCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExamLogo(ex.logo, ex.short_name, 40.dp)
                    Column(Modifier.weight(1f)) {
                        Txt(nameIn(lg, ex.name, ex.name_hi), size = 15, weight = FontWeight.Bold)
                        Txt(if (done > 0) tr("$done of $total tests done", "$total में से $done टेस्ट पूरे") else tr("Not started", "शुरू नहीं किया"), size = 13, color = nk.muted)
                    }
                    SmallChoice(if (on) tr("★ Main exam", "★ मुख्य परीक्षा") else tr("Make main", "मुख्य बनाएँ"), on, { student.setProfile(me.copy(primary = ex.id)) })
                }
            }
        }
        item {
            RowLink(tr("Previous Year Papers", "पिछले साल के पेपर"), tr("All your exams, by year", "आपकी सभी परीक्षाएँ, साल के हिसाब से"), { go.papers() }) { IconBox(Icons.Filled.Description) }
        }
        item {
            RowLink(tr("My analysis", "मेरा विश्लेषण"), tr("Accuracy by subject and chapter", "विषय और अध्याय के हिसाब से सटीकता"), { go.main("analysis") }) { IconBox(Icons.Filled.BarChart) }
        }
        item {
            val n = attempts.size
            RowLink(
                tr("Test history", "टेस्ट का इतिहास"), tr("$n ${if (n == 1) "attempt" else "attempts"} · results and solutions", "$n टेस्ट · नतीजे और हल"), { go.history() },
            ) { IconBox(Icons.Filled.History) }
        }
        item {
            RowLink(tr("Help & feedback", "मदद और सुझाव"), tr("Report a problem or suggest a feature", "समस्या बताएँ या सुझाव दें"), { go.legal("contact") }) { IconBox(Icons.Filled.ChatBubbleOutline) }
        }
        item { Heading(tr("Settings", "सेटिंग")) }
        item {
            NkCard(gap = 16.dp) {
                Choice(
                    tr("Theme", "थीम"), listOf("light" to tr("Light", "लाइट"), "dark" to tr("Dark", "डार्क"), "system" to tr("Same as phone", "फ़ोन जैसी")), settings.theme,
                ) { v -> student.setSettings { it.copy(theme = v) } }
                Choice(tr("App language", "ऐप की भाषा"), listOf("en" to "English", "hi" to "हिन्दी"), settings.lang) { v -> student.setSettings { it.copy(lang = v) } }
                Choice(tr("Questions in", "सवालों की भाषा"), listOf("en" to "English", "hi" to "हिन्दी"), settings.qLang) { v -> student.setSettings { it.copy(qLang = v) } }
                Choice(
                    tr("Text size", "अक्षरों का आकार"), listOf("small" to tr("Small", "छोटा"), "medium" to tr("Medium", "मध्यम"), "large" to tr("Large", "बड़ा")), settings.font,
                ) { v -> student.setSettings { it.copy(font = v) } }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Txt("${tr("Category", "श्रेणी")} ${tr("· for cut-off comparison on results", "· नतीजों में कट-ऑफ से तुलना के लिए")}", size = 14, weight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((id, label) in listOf("general" to "General", "obc" to "OBC", "ews" to "EWS", "sc" to "SC", "st" to "ST")) {
                            SmallChoice(label, prefs.category == id, { student.setPrefs { it.copy(category = if (it.category == id) null else id) } })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val label = tr("Show me on leaderboards", "लीडरबोर्ड पर मुझे दिखाएँ")
                    Column(Modifier.weight(1f)) {
                        Txt(label, size = 14, weight = FontWeight.Bold)
                        Txt(tr("First name only. Turn off to stay hidden.", "सिर्फ़ पहला नाम। छिपे रहने के लिए बंद करें।"), size = 13, color = nk.muted)
                    }
                    NkSwitch(prefs.showOnBoard, label) { v -> student.setPrefs { it.copy(showOnBoard = v) } }
                }
            }
        }
        item { Heading(tr("Your data", "आपका डेटा")) }
        item {
            NkCard(gap = 10.dp) {
                Txt(tr("NaukriKit is free. No pass, no ads, no selling your data.", "NaukriKit मुफ़्त है। कोई पास नहीं, विज्ञापन नहीं, आपका डेटा बेचा नहीं जाता।"), size = 14, color = nk.muted)
                OutlineButton(tr("Download my data", "मेरा डेटा डाउनलोड करें"), { saveFile.launch("naukrikit-my-data.json") }, Modifier.fillMaxWidth(), ink = nk.text, edge = nk.line)
                OutlineButton(tr("Log out", "लॉग आउट"), { asking = "logout" }, Modifier.fillMaxWidth(), ink = nk.text, edge = nk.line)
                OutlineButton(tr("Delete my account", "मेरा खाता हटाएँ"), { asking = "delete" }, Modifier.fillMaxWidth(), ink = nk.danger)
            }
        }
        item {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                LinkText(tr("Terms", "शर्तें"), { go.legal("terms") })
                LinkText(tr("Privacy", "प्राइवेसी"), { go.legal("privacy") })
                LinkText(tr("About", "हमारे बारे में"), { go.legal("about") })
                LinkText(tr("Contact", "संपर्क"), { go.legal("contact") })
                LinkText(tr("Pricing", "कीमत"), { go.legal("pricing") })
                LinkText(tr("Refunds", "रिफ़ंड"), { go.legal("refund") })
            }
        }
    }

    if (asking != null) {
        val out = asking == "logout"
        AskDialog(
            if (out) tr("Log out?", "लॉग आउट करें?") else tr("Delete your account?", "खाता हटाएँ?"),
            tr(
                "Your progress is saved only on this phone, so your name, tests, saved questions and all progress are erased for good. This cannot be undone. Download your data first if you want a copy.",
                "आपकी प्रगति सिर्फ़ इसी फ़ोन पर सेव है, इसलिए आपका नाम, टेस्ट, सेव किए सवाल और सारी प्रगति हमेशा के लिए मिट जाएगी। इसे वापस नहीं लाया जा सकता। कॉपी चाहिए तो पहले अपना डेटा डाउनलोड करें।",
            ),
            if (out) tr("Log out and erase", "लॉग आउट करें और मिटाएँ") else tr("Delete everything", "सब कुछ हटाएँ"),
            { asking = null; student.clearAll() }, { asking = null }, stay = tr("Cancel", "रहने दें"),
        )
    }
}

@Composable
private fun Number(value: String, label: String, modifier: Modifier, accent: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Txt(value, size = 18, weight = FontWeight.Black, color = if (accent) nk.accent else nk.heroText, maxLines = 1)
        Txt(label, size = 12, color = nk.heroSoft, align = TextAlign.Center)
    }
}

@Composable
private fun Choice(label: String, options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Txt(label, size = 14, weight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((id, text) in options) SmallChoice(text, id == value, { onChange(id) }, Modifier.weight(1f))
        }
    }
}

/** DRAFT texts. Fill in the [brackets] and let a lawyer read them before launch. */
private val LEGAL = mapOf(
    "about" to """# About NaukriKit

NaukriKit helps Indian government-exam aspirants practise previous year papers, mock tests and chapter-wise questions in Hindi and English, for free.

NaukriKit is an independent platform. **It is not affiliated with SSC, RRB, UPPRPB or any government body.** Exam names are used only to describe the content.

Run by: [Your name / business name], [City], Uttar Pradesh, India.""",
    "contact" to """# Contact us

- Email: [support@your-domain]
- Phone: [+91-XXXXXXXXXX] (10 am to 6 pm, Monday to Saturday)
- Address: [Full postal address]

## Grievance contact

Under the Digital Personal Data Protection Act, 2023 and the IT Rules, complaints about your data or content can be sent to our grievance contact: [Name], [grievance@your-domain]. We acknowledge within 48 hours.""",
    "privacy" to """# Privacy policy (draft)

**What we collect:** your name, the exams you choose, and your test and practice activity.

**Why:** to save your progress, show your analysis and schedule revision questions. We do not sell your data and show no third-party ads.

**Where it is stored:** in this version, only on your phone.

**How long:** until you log out, delete your account or remove the app.

**Your rights:** download your data, correct it, or delete it from Profile; withdraw any optional consent at any time.

**Children:** NaukriKit is for users aged 18 and above.

**Contact:** [grievance@your-domain]. Last updated: [date].""",
    "terms" to """# Terms and conditions (draft)

1. You must be 18 or older to use NaukriKit.
2. Content is for practice only. Official answer keys and notices from the exam bodies always take precedence.
3. Some solutions are AI-written and are being verified. Report any error with the Report button.
4. Do not copy, scrape or resell NaukriKit content.
5. We may suspend accounts that misuse the service.
6. Governing law: India. Courts at [city] have jurisdiction.""",
    "pricing" to """# Pricing

NaukriKit is **free** today: all tests, practice and notes.

If paid plans are added later, prices will be listed here with GST, and existing free content will stay free.""",
    "refund" to """# Cancellation and refund

NaukriKit does not take any payments today, so there is nothing to cancel or refund.

When paid plans start, this page will state the refund window and how refunds are paid back (to the original payment method within [7] working days).""",
)

@Composable
fun LegalScreen(page: String, onBack: () -> Unit) {
    val text = LEGAL[page]
    Page {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Filled.ChevronLeft, tr("Back", "वापस"), onBack) }
        }
        item { if (text != null) NoteMarkdown(text, size = 16 * LocalScale.current) else EmptyBox(tr("Page not found", "पेज नहीं मिला")) }
    }
}
