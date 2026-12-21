package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NaukriKitViewModel
import com.example.viewmodel.NavRoute
import kotlinx.coroutines.launch

private data class DrawerMenuItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val route: NavRoute
)

private data class BottomTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val route: NavRoute
)

@Composable
fun NaukriKitApp(viewModel: NaukriKitViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNotifications by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    NaukriKitTheme(settings = state.settings) {
        val nk = LocalNkColors.current
        val currentRoute = state.currentRoute

        // Hide shell chrome on full-screen distraction-free runners
        val isFullScreenRunner = currentRoute is NavRoute.MockTestRunner ||
            currentRoute is NavRoute.FreePracticeRunner ||
            currentRoute is NavRoute.BasicPractice

        // Exact 9 Drawer Menu Items in required order
        val drawerItems = remember {
            listOf(
                DrawerMenuItem("home", "Home", Icons.Filled.Home, NavRoute.Home),
                DrawerMenuItem("mock-and-pyqs", "Mock Test & PYQs", Icons.Filled.FactCheck, NavRoute.MockAndPyqs(mode = "mock")),
                DrawerMenuItem("previous-year-papers", "Previous Year Papers", Icons.Filled.Description, NavRoute.MockAndPyqs(mode = "pyqs")),
                DrawerMenuItem("practice", "Practice", Icons.Filled.TrackChanges, NavRoute.PracticeHub()),
                DrawerMenuItem("study", "Study", Icons.Filled.MenuBook, NavRoute.StudyPicker),
                DrawerMenuItem("basic-practice", "Basic Practice", Icons.Filled.Bolt, NavRoute.BasicPractice()),
                DrawerMenuItem("analysis", "Analysis", Icons.Filled.BarChart, NavRoute.Analysis),
                DrawerMenuItem("profile", "Profile", Icons.Filled.Person, NavRoute.Profile),
                DrawerMenuItem("exam-select", "Manage Exams", Icons.Filled.AddCircleOutline, NavRoute.ExamSelect)
            )
        }

        // Exact 5 Bottom Bar Tabs
        val bottomTabs = remember {
            listOf(
                BottomTabItem("home", "Home", Icons.Filled.Home, NavRoute.Home),
                BottomTabItem("pyqs", "PYQs", Icons.Filled.Description, NavRoute.MockAndPyqs(mode = "pyqs")),
                BottomTabItem("practice", "Practice", Icons.Filled.TrackChanges, NavRoute.PracticeHub()),
                BottomTabItem("study", "Study", Icons.Filled.MenuBook, NavRoute.StudyPicker),
                BottomTabItem("analysis", "Analysis", Icons.Filled.BarChart, NavRoute.Analysis)
            )
        }

        // Active Drawer & Bottom Bar sync rule (Section 3.4)
        val activeDrawerId = when (currentRoute) {
            is NavRoute.Home -> "home"
            is NavRoute.MockAndPyqs -> if (state.mockHubActiveMode == "pyqs") "previous-year-papers" else "mock-and-pyqs"
            is NavRoute.PracticeHub, is NavRoute.FreePracticeRunner -> "practice"
            is NavRoute.StudyPicker -> "study"
            is NavRoute.BasicPractice -> "basic-practice"
            is NavRoute.Analysis -> "analysis"
            is NavRoute.Profile -> "profile"
            is NavRoute.ExamSelect -> "exam-select"
            is NavRoute.ExamHub -> "home"
            is NavRoute.MockTestRunner -> "mock-and-pyqs"
        }

        val activeBottomId = when (currentRoute) {
            is NavRoute.Home -> "home"
            is NavRoute.MockAndPyqs -> if (state.mockHubActiveMode == "pyqs") "pyqs" else ""
            is NavRoute.PracticeHub -> "practice"
            is NavRoute.StudyPicker -> "study"
            is NavRoute.Analysis -> "analysis"
            else -> ""
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !isFullScreenRunner,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier
                        .width(288.dp)
                        .fillMaxHeight(),
                    drawerContainerColor = nk.bg,
                    drawerContentColor = nk.textPrimary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(1.dp, nk.border)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Drawer Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                NaukriKitLogo(compact = true) {
                                    scope.launch { drawerState.close() }
                                    viewModel.navigate(NavRoute.Home, clearBackStack = true)
                                }
                                IconButton(onClick = { scope.launch { drawerState.close() } }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close drawer", tint = nk.textPrimary)
                                }
                            }

                            drawerItems.forEach { item ->
                                val selected = activeDrawerId == item.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) NkOrangeStart.copy(alpha = 0.16f) else Color.Transparent)
                                        .border(
                                            width = if (selected) 1.dp else 0.dp,
                                            color = if (selected) NkOrangeStart.copy(alpha = 0.45f) else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            scope.launch { drawerState.close() }
                                            viewModel.navigate(item.route, clearBackStack = item.id == "home")
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("drawer_item_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (selected) NkOrangeStart else nk.textMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = item.label,
                                        color = if (selected) NkOrangeStart else nk.textPrimary,
                                        fontFamily = InterFontFamily,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        // Drawer Footer Card
                        NkCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("NAUKRIKIT", color = NkOrangeStart, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                Text("RRB • SSC • UP Police • ALP", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = nk.bg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isFullScreenRunner) {
                        StickyTopBrandHeader(
                            sessionSolved = state.sessionSolvedCount,
                            showNotifications = showNotifications,
                            onDismissNotifications = { showNotifications = false },
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onGoHome = { viewModel.navigate(NavRoute.Home, clearBackStack = true) },
                            onToggleNotifications = { showNotifications = !showNotifications },
                            onGoMockAndPyqs = {
                                showNotifications = false
                                viewModel.navigate(NavRoute.MockAndPyqs(mode = "mock"))
                            }
                        )
                    } else {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(nk.surface)
                                .statusBarsPadding()
                        )
                    }
                },
                bottomBar = {
                    if (!isFullScreenRunner) {
                        StickyBottomNavBar(
                            tabs = bottomTabs,
                            activeTabId = activeBottomId,
                            onSelectTab = { route ->
                                viewModel.navigate(route, clearBackStack = route is NavRoute.Home)
                            }
                        )
                    } else {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(nk.surface)
                                .navigationBarsPadding()
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    ScreenHost(
                        state = state,
                        viewModel = viewModel
                    )
                }
            }
        }

        // Global Modals (NotesModal & ReportQuestionModal)
        state.notesModal?.let { req ->
            NotesModal(
                chapterId = req.chapterId,
                targetPageNumber = req.pageNumber,
                initialMode = req.mode,
                onDismiss = { viewModel.closeNotesModal() },
                onPracticeChapter = { chId ->
                    val examId = state.myExams.first().id
                    viewModel.navigate(
                        NavRoute.FreePracticeRunner(
                            examId = examId,
                            chapterFilter = chId,
                            headerLabel = "Chapter Practice"
                        )
                    )
                }
            )
        }

        state.reportQuestionId?.let { qId ->
            ReportQuestionModal(
                questionId = qId,
                onDismiss = { viewModel.closeReportModal() },
                onSubmit = { reasons, note -> viewModel.submitQuestionReport(qId, reasons, note) }
            )
        }
    }
}

@Composable
private fun StickyTopBrandHeader(
    sessionSolved: Int,
    showNotifications: Boolean,
    onDismissNotifications: () -> Unit,
    onOpenDrawer: () -> Unit,
    onGoHome: () -> Unit,
    onToggleNotifications: () -> Unit,
    onGoMockAndPyqs: () -> Unit
) {
    val nk = LocalNkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(nk.bg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Hamburger (40x40 rounded-xl #101A3B surface, #1E2D5A border)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(nk.surface)
                    .border(1.dp, nk.border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenDrawer)
                    .testTag("top_menu_drawer_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Menu, contentDescription = "Open menu", tint = nk.textPrimary, modifier = Modifier.size(22.dp))
            }

            // Center Brand Logo
            NaukriKitLogo(onClick = onGoHome)

            // Right Notification Bell with Unread Dot + Popover
            Box {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(nk.surface)
                        .border(1.dp, nk.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleNotifications)
                        .testTag("top_notification_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Session notifications", tint = NkGold, modifier = Modifier.size(21.dp))
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(9.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NkOrangeStart)
                    )
                }

                DropdownMenu(
                    expanded = showNotifications,
                    onDismissRequest = onDismissNotifications,
                    containerColor = nk.surface
                ) {
                    Column(
                        modifier = Modifier
                            .width(260.dp)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Session: $sessionSolved questions solved. Check Mock Test & PYQs!",
                            color = nk.textPrimary,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        OrangeGradientButton(
                            text = "Open Mock Test & PYQs",
                            onClick = onGoMockAndPyqs,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = nk.border, thickness = 1.dp)
    }
}

@Composable
private fun StickyBottomNavBar(
    tabs: List<BottomTabItem>,
    activeTabId: String,
    onSelectTab: (NavRoute) -> Unit
) {
    val nk = LocalNkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(nk.navBarBg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = nk.border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val active = activeTabId == tab.id
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) NkOrangeStart.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onSelectTab(tab.route) }
                        .padding(vertical = 6.dp)
                        .testTag("bottom_tab_${tab.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (active) NkOrangeStart else nk.textMuted,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = tab.label,
                        color = if (active) NkOrangeStart else nk.textMuted,
                        fontFamily = InterFontFamily,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenHost(
    state: NaukriKitUiState,
    viewModel: NaukriKitViewModel
) {
    when (val route = state.currentRoute) {
        is NavRoute.Home -> HomeScreen(
            state = state,
            onNavigate = { viewModel.navigate(it) },
            onOpenNotes = { chId -> viewModel.openNotesModal(chId) }
        )
        is NavRoute.ExamSelect -> ExamSelectScreen(
            currentSelectedIds = state.myExamIds,
            onBack = { viewModel.navigateBack() },
            onSave = { ids -> viewModel.saveSelectedExams(ids) }
        )
        is NavRoute.MockAndPyqs -> MockAndPyqsScreen(
            myExams = state.myExams,
            activeMode = state.mockHubActiveMode,
            initialExamId = route.examId,
            onModeChange = { viewModel.updateMockHubMode(it) },
            onNavigate = { viewModel.navigate(it) },
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.PracticeHub -> PracticeHubScreen(
            state = state,
            initialExamId = route.examId,
            onNavigate = { viewModel.navigate(it) },
            onOpenNotes = { chId -> viewModel.openNotesModal(chId) },
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.StudyPicker -> StudyPickerScreen(
            state = state,
            onNavigate = { viewModel.navigate(it) },
            onOpenNotes = { chId -> viewModel.openNotesModal(chId) },
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.ExamHub -> ExamHubScreen(
            examId = route.examId,
            initialTab = route.initialTab,
            onNavigate = { viewModel.navigate(it) },
            onOpenNotes = { chId, mode -> viewModel.openNotesModal(chId, 1, mode) },
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.MockTestRunner -> MockTestScreen(
            route = route,
            state = state,
            viewModel = viewModel,
            onNavigate = { viewModel.navigate(it) },
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.FreePracticeRunner -> FreePracticeScreen(
            route = route,
            state = state,
            viewModel = viewModel,
            onNavigate = { viewModel.navigate(it) },
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.BasicPractice -> BasicPracticeScreen(
            initialSubject = route.initialSubject,
            initialTopicId = route.initialTopicId,
            soundEnabled = state.settings.soundFeedback,
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.Analysis -> AnalyticsScreen(
            state = state,
            onNavigate = { viewModel.navigate(it) },
            onBack = { viewModel.navigateBack() }
        )
        is NavRoute.Profile -> ProfileScreen(
            state = state,
            onUpdateSettings = { viewModel.updateSettings(it) },
            onResetProgress = { viewModel.resetLocalProgress() },
            onNavigate = { viewModel.navigate(it) },
            onBack = { viewModel.navigateBack() }
        )
    }
}
