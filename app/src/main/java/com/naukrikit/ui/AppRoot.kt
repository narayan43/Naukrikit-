package com.naukrikit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.naukrikit.core.Fsrs
import com.naukrikit.core.streakDays
import com.naukrikit.data.LoadState
import com.naukrikit.data.Nk
import com.naukrikit.data.StudentRepository
import kotlinx.coroutines.launch

/** The whole app: login first, then the choice of exams, then the pages. */
@Composable
fun AppRoot() {
    val repo by Nk.student.collectAsStateWithLifecycle()
    val student = repo
    if (student == null) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }
    val settings by student.settings.collectAsStateWithLifecycle()
    val profile by student.profile.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalStudent provides student) {
        NkTheme(settings) {
            Box(Modifier.fillMaxSize().background(nk.bg)) {
                val p = profile
                when {
                    p == null -> Entry { LoginScreen() }
                    p.exams.isEmpty() -> Entry { OnboardingScreen(onDone = {}) }
                    else -> MainApp(student)
                }
            }
        }
    }
}

@Composable
private fun Entry(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) { content() }

private class Tab(val route: String, val en: String, val hi: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Home", "होम", Icons.Filled.Home),
    Tab("tests", "Tests", "टेस्ट", Icons.AutoMirrored.Filled.Assignment),
    Tab("practice", "Practice", "अभ्यास", Icons.Filled.TrackChanges),
    Tab("study", "Study", "पढ़ाई", Icons.AutoMirrored.Filled.MenuBook),
    Tab("analysis", "Analysis", "विश्लेषण", Icons.Filled.BarChart),
)

private fun optional(vararg names: String): List<NamedNavArgument> = names.map { navArgument(it) { nullable = true; defaultValue = null } }
private fun NavBackStackEntry.arg(name: String): String? = arguments?.getString(name)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainApp(student: StudentRepository) {
    val nav = rememberNavController()
    val go = remember(nav) { Go(nav) }
    val entry by nav.currentBackStackEntryAsState()
    // "exam/{examId}?tab={tab}" → "exam"
    val page = entry?.destination?.route?.substringBefore('?')?.substringBefore('/') ?: "home"
    val bars = page !in setOf("test", "onboarding", "legal")
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    CompositionLocalProvider(LocalGo provides go) {
        ModalNavigationDrawer(
            drawerState = drawer, gesturesEnabled = drawer.isOpen,
            drawerContent = {
                ModalDrawerSheet(drawerContainerColor = nk.card) { SideMenu(student, page) { action -> scope.launch { drawer.close() }; action() } }
            },
        ) {
            Scaffold(
                containerColor = nk.bg,
                topBar = { if (bars) TopBar { scope.launch { drawer.open() } } },
                bottomBar = { if (bars) BottomBar(page) },
            ) { inner ->
                NavHost(
                    nav, startDestination = "home", modifier = Modifier.fillMaxSize().padding(inner).consumeWindowInsets(inner).imePadding(),
                    enterTransition = { fadeIn(tween(150)) }, exitTransition = { fadeOut(tween(100)) },
                    popEnterTransition = { fadeIn(tween(150)) }, popExitTransition = { fadeOut(tween(100)) },
                ) {
                    composable("home") { HomeScreen() }
                    composable("tests") { TestsScreen() }
                    composable("onboarding") { OnboardingScreen(onDone = { go.home() }) }
                    composable("papers") { PapersScreen() }
                    composable(Go.EXAM, optional("tab")) { ExamScreen(it.arg("examId") ?: "", it.arg("tab")) }
                    composable(Go.TEST) { TestScreen(it.arg("testId") ?: "") }
                    composable(Go.RESULT) { ResultScreen(it.arg("attemptId") ?: "") }
                    composable(Go.PRACTICE, optional("exam", "subject", "chapter", "due", "set")) {
                        PracticeScreen(PracticeFilter(it.arg("exam"), it.arg("subject"), it.arg("chapter"), "all", it.arg("due") == "1", it.arg("set")))
                    }
                    composable(Go.STUDY, optional("exam", "subject")) { StudyScreen(it.arg("exam"), it.arg("subject")) }
                    composable(Go.NOTE) { NoteScreen(it.arg("examId") ?: "", it.arg("chapterId") ?: "") }
                    composable("analysis") { AnalysisScreen() }
                    composable(Go.SAVED, optional("tab")) { SavedScreen(it.arg("tab")) }
                    composable("history") { HistoryScreen() }
                    composable("search") { SearchScreen() }
                    composable("profile") { ProfileScreen() }
                    composable(Go.LEGAL) { LegalScreen(it.arg("page") ?: "") { go.back() } }
                    composable("drills") { DrillsScreen() }
                }
            }
        }
        BackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
    }
}

@Composable
private fun TopBar(onMenu: () -> Unit) {
    val go = LocalGo.current
    Column(Modifier.fillMaxWidth().background(nk.bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.Filled.Menu, tr("Open menu", "मेन्यू खोलें"), onMenu)
            Box(Modifier.weight(1f)) {
                Box(Modifier.clip(RoundedCornerShape(8.dp)).clickable { go.home() }.padding(6.dp)) { BrandName() }
            }
            IconBtn(Icons.Filled.Search, tr("Search", "खोजें"), { go.search() })
            IconBtn(Icons.Filled.Person, tr("Profile", "प्रोफ़ाइल"), { go.profile() })
        }
        Line()
    }
}

@Composable
fun Line() = Box(Modifier.fillMaxWidth().height(1.dp).background(nk.border))

@Composable
private fun BottomBar(page: String) {
    val go = LocalGo.current
    Column(Modifier.fillMaxWidth().background(nk.card).navigationBarsPadding()) {
        Line()
        Row(Modifier.fillMaxWidth()) {
            for (t in TABS) {
                val on = t.route == page
                Column(
                    Modifier.weight(1f).selectable(on, role = Role.Tab, onClick = { go.main(t.route) }).heightIn(min = 58.dp).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = if (on) nk.mark else nk.muted)
                    Txt(tr(t.en, t.hi), size = 11, weight = FontWeight.Bold, color = if (on) nk.mark else nk.muted, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SideMenu(student: StudentRepository, page: String, run: (() -> Unit) -> Unit) {
    val go = LocalGo.current
    val profile by student.profile.collectAsStateWithLifecycle()
    val settings by student.settings.collectAsStateWithLifecycle()
    val answered by student.answered.collectAsStateWithLifecycle()
    val srs by student.srs.collectAsStateWithLifecycle()
    val catalog by Nk.content.catalog.collectAsStateWithLifecycle()
    val name = profile?.name ?: ""
    val exam = (catalog as? LoadState.Ready)?.value?.exam(profile?.primary)
    val days = remember(answered) { streakDays(answered.map { it.day }.toSet()) }
    val due = remember(srs, page) { srs.values.count { Fsrs.isDue(it) } }
    val dark = !isLight(settings.theme, isSystemInDarkTheme())

    Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
        Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FirstLetter(name)
            Column(Modifier.weight(1f)) {
                Txt(name, weight = FontWeight.ExtraBold, maxLines = 1)
                val streak = if (days > 0) " · 🔥 $days ${tr(if (days == 1) "day" else "days", "दिन")}" else ""
                Txt((exam?.short_name ?: tr("No exam yet", "अभी कोई परीक्षा नहीं")) + streak, size = 13, color = nk.muted)
            }
            IconBtn(Icons.Filled.Close, tr("Close menu", "मेन्यू बंद करें"), { run {} })
        }
        MenuRow(Icons.Filled.Home, tr("Home", "होम"), page == "home") { run { go.home() } }
        MenuRow(Icons.Filled.Search, tr("Search", "खोजें"), page == "search") { run { go.search() } }
        MenuRow(Icons.AutoMirrored.Filled.Assignment, tr("Tests", "टेस्ट"), page == "tests") { run { go.main("tests") } }
        MenuRow(Icons.Filled.Description, tr("Previous Year Papers", "पिछले साल के पेपर"), page == "papers") { run { go.papers() } }
        MenuRow(Icons.Filled.TrackChanges, tr("Practice", "अभ्यास"), page == "practice", if (due > 0) tr("$due due", "$due बाकी") else null) { run { go.main("practice") } }
        MenuRow(Icons.Filled.Bolt, tr("Speed Drills", "स्पीड ड्रिल"), page == "drills") { run { go.drills() } }
        MenuRow(Icons.AutoMirrored.Filled.MenuBook, tr("Notes", "नोट्स"), page == "study") { run { go.main("study") } }
        MenuRow(Icons.Filled.BarChart, tr("Analysis", "विश्लेषण"), page == "analysis") { run { go.main("analysis") } }
        MenuHead(tr("You", "आप"))
        MenuRow(Icons.Filled.School, tr("My exams", "मेरी परीक्षाएँ"), false, profile?.exams?.size?.toString()) { run { go.onboarding() } }
        MenuRow(Icons.Filled.Bookmark, tr("Saved & mistakes", "सेव किए सवाल और गलतियाँ"), page == "saved") { run { go.saved() } }
        MenuRow(Icons.Filled.Person, tr("Profile & settings", "प्रोफ़ाइल और सेटिंग"), page == "profile") { run { go.profile() } }
        MenuRow(Icons.Filled.History, tr("Test history", "टेस्ट का इतिहास"), page == "history") { run { go.history() } }
        MenuHead(tr("Help", "मदद"))
        MenuRow(Icons.Filled.ChatBubbleOutline, tr("Help & feedback", "मदद और सुझाव"), false) { run { go.legal("contact") } }
        MenuRow(Icons.Filled.Info, tr("Terms & Privacy", "शर्तें और प्राइवेसी"), false) { run { go.legal("terms") } }
        Line()
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DarkMode, null, tint = nk.muted)
            Txt(tr("Dark theme", "डार्क थीम"), Modifier.weight(1f).padding(start = 12.dp), weight = FontWeight.SemiBold)
            NkSwitch(dark, tr("Dark theme", "डार्क थीम")) { on -> student.setSettings { it.copy(theme = if (on) "dark" else "light") } }
        }
    }
}

@Composable
fun FirstLetter(name: String) {
    Box(Modifier.size(48.dp).clip(CircleShape).background(nk.accent), contentAlignment = Alignment.Center) {
        Txt(name.trim().take(1).uppercase().ifEmpty { "?" }, size = 20, weight = FontWeight.Black, color = nk.onAccent)
    }
}

@Composable
fun NkSwitch(on: Boolean, label: String, onChange: (Boolean) -> Unit) {
    Switch(
        on, onChange, Modifier.semantics { contentDescription = label },
        colors = SwitchDefaults.colors(
            checkedThumbColor = nk.onMark, checkedTrackColor = nk.mark, checkedBorderColor = nk.mark,
            uncheckedThumbColor = nk.muted, uncheckedTrackColor = nk.inner, uncheckedBorderColor = nk.line,
        ),
    )
}

@Composable
private fun MenuHead(text: String) = Txt(text, Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp), size = 13, weight = FontWeight.Bold, color = nk.muted)

@Composable
private fun MenuRow(icon: ImageVector, label: String, on: Boolean, tag: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) nk.tint else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = if (on) nk.mark else nk.muted)
        Txt(label, Modifier.weight(1f), size = 15, weight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) nk.mark else nk.text)
        if (tag != null) Pill(tag, nk.tint, nk.text)
    }
}
