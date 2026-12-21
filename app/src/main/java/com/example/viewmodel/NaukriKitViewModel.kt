package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.CatalogData
import com.example.data.ContentService
import com.example.data.LocalStorageRepository
import com.example.model.*
import com.example.utils.CoachRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

sealed interface NavRoute {
    data object Home : NavRoute
    data class MockAndPyqs(val mode: String = "mock", val examId: String? = null) : NavRoute
    data class PracticeHub(val examId: String? = null) : NavRoute
    data object StudyPicker : NavRoute
    data object Analysis : NavRoute
    data object ExamSelect : NavRoute
    data class ExamHub(val examId: String, val initialTab: String = "tests") : NavRoute
    data class MockTestRunner(
        val examId: String,
        val testId: String,
        val title: String,
        val durationMinutes: Int,
        val subjectFilter: String? = null,
        val chapterFilter: String? = null,
        val autoStart: Boolean = false
    ) : NavRoute
    data class FreePracticeRunner(
        val examId: String,
        val subjectFilter: String? = null,
        val chapterFilter: String? = null,
        val initialScope: String = "all", // "all" | "wrong" | "saved"
        val retakeQuestionIds: List<String>? = null,
        val headerLabel: String = "All Subjects"
    ) : NavRoute
    data class BasicPractice(
        val initialSubject: String = "maths",
        val initialTopicId: String = "mix_maths"
    ) : NavRoute
    data object Profile : NavRoute
}

data class NotesModalRequest(
    val chapterId: String,
    val pageNumber: Int = 1,
    val mode: String = "Doc"
)

data class NaukriKitUiState(
    val navStack: List<NavRoute> = listOf(NavRoute.Home),
    val settings: AppSettings = AppSettings(),
    val myExamIds: List<String> = CatalogData.DEFAULT_MY_EXAMS,
    val attempts: List<UserAttempt> = emptyList(),
    val testAttempts: List<TestAttemptPayload> = emptyList(),
    val bookmarks: Set<String> = emptySet(),
    val activeTestCache: ActiveTestCacheState? = null,
    val lastPractice: LastPracticeSession? = null,
    val coachInsight: CoachInsight? = null,
    val sessionSolvedCount: Int = 0,
    val mockHubActiveMode: String = "mock",
    val notesModal: NotesModalRequest? = null,
    val reportQuestionId: String? = null,
    val snackbarMessage: String? = null
) {
    val currentRoute: NavRoute get() = navStack.lastOrNull() ?: NavRoute.Home

    val myExams: List<CatalogExam>
        get() = myExamIds.mapNotNull { ContentService.getExamById(it) }
            .ifEmpty { CatalogData.DEFAULT_MY_EXAMS.mapNotNull { ContentService.getExamById(it) } }

    val totalAttempted: Int get() = attempts.size

    val overallAccuracy: Int
        get() = if (attempts.isEmpty()) 0 else ((attempts.count { it.isCorrect }.toDouble() / attempts.size) * 100.0).roundToInt()

    val avgTimeSeconds: Int
        get() = if (attempts.isEmpty()) 0 else attempts.map { it.timeTakenSeconds }.average().roundToInt()
}

class NaukriKitViewModel(application: Application) : AndroidViewModel(application) {

    val repo = LocalStorageRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<NaukriKitUiState> = _uiState.asStateFlow()

    private fun loadInitialState(): NaukriKitUiState {
        val attempts = repo.getUserAttempts()
        val testAttempts = repo.getTestAttempts()
        return NaukriKitUiState(
            settings = repo.getSettings(),
            myExamIds = repo.getMyExamIds(),
            attempts = attempts,
            testAttempts = testAttempts,
            bookmarks = repo.getBookmarks(),
            activeTestCache = repo.getAnyActiveTestCache(),
            lastPractice = repo.getLastPracticeSession(),
            coachInsight = CoachRules.evaluateCoachInsight(attempts, testAttempts)
        )
    }

    fun navigate(route: NavRoute, clearBackStack: Boolean = false) {
        _uiState.update { state ->
            val newMode = if (route is NavRoute.MockAndPyqs) route.mode else state.mockHubActiveMode
            val stack = if (clearBackStack) {
                if (route == NavRoute.Home) listOf(NavRoute.Home) else listOf(NavRoute.Home, route)
            } else {
                if (state.currentRoute == route) state.navStack else state.navStack + route
            }
            state.copy(navStack = stack, mockHubActiveMode = newMode)
        }
    }

    fun updateMockHubMode(mode: String) {
        _uiState.update { state ->
            val updatedStack = state.navStack.mapIndexed { idx, r ->
                if (idx == state.navStack.lastIndex && r is NavRoute.MockAndPyqs) r.copy(mode = mode) else r
            }
            state.copy(navStack = updatedStack, mockHubActiveMode = mode)
        }
    }

    fun navigateBack(): Boolean {
        val stack = _uiState.value.navStack
        if (stack.size <= 1) return false
        _uiState.update { state ->
            val popped = state.navStack.dropLast(1)
            val top = popped.lastOrNull()
            val mode = if (top is NavRoute.MockAndPyqs) top.mode else state.mockHubActiveMode
            state.copy(
                navStack = popped,
                mockHubActiveMode = mode,
                activeTestCache = repo.getAnyActiveTestCache(),
                lastPractice = repo.getLastPracticeSession()
            )
        }
        return true
    }

    fun saveSelectedExams(ids: List<String>) {
        if (ids.isEmpty()) return
        repo.saveMyExamIds(ids)
        _uiState.update { it.copy(myExamIds = ids, snackbarMessage = "${ids.size} exams saved") }
        navigate(NavRoute.Home, clearBackStack = true)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_uiState.value.settings)
        repo.saveSettings(next)
        _uiState.update { it.copy(settings = next) }
    }

    fun recordPracticeAttempt(
        questionId: String,
        selectedOption: OptionKey,
        isCorrect: Boolean,
        timeTakenSeconds: Int
    ) {
        val attempt = UserAttempt(
            id = repo.generateUuid(),
            questionId = questionId,
            mode = "practice",
            selectedOption = selectedOption,
            isCorrect = isCorrect,
            timeTakenSeconds = timeTakenSeconds.coerceAtLeast(1),
            attemptedAt = repo.nowIso()
        )
        repo.recordUserAttempt(attempt)
        refreshStats(incrementSession = 1)
    }

    fun saveLastPractice(examId: String, subjectId: String?, chapterId: String?, label: String) {
        val session = LastPracticeSession(
            examId = examId,
            subjectId = subjectId,
            chapterId = chapterId,
            label = label,
            updatedAt = repo.nowIso()
        )
        repo.saveLastPracticeSession(session)
        _uiState.update { it.copy(lastPractice = session) }
    }

    fun recordMockTestSubmission(
        payload: TestAttemptPayload,
        perQuestionAttempts: List<UserAttempt>
    ) {
        repo.recordTestAttempt(payload)
        perQuestionAttempts.forEach { repo.recordUserAttempt(it) }
        repo.clearActiveTestCache(payload.testId)
        refreshStats(incrementSession = perQuestionAttempts.size)
    }

    fun saveActiveTestCache(cache: ActiveTestCacheState) {
        repo.saveActiveTestCache(cache)
        _uiState.update { it.copy(activeTestCache = cache) }
    }

    fun toggleBookmark(questionId: String) {
        val updated = repo.toggleBookmark(questionId)
        _uiState.update { it.copy(bookmarks = updated) }
    }

    fun openNotesModal(chapterId: String, pageNumber: Int = 1, mode: String = "Doc") {
        _uiState.update { it.copy(notesModal = NotesModalRequest(chapterId, pageNumber, mode)) }
    }

    fun closeNotesModal() {
        _uiState.update { it.copy(notesModal = null) }
    }

    fun openReportModal(questionId: String) {
        _uiState.update { it.copy(reportQuestionId = questionId) }
    }

    fun closeReportModal() {
        _uiState.update { it.copy(reportQuestionId = null) }
    }

    fun submitQuestionReport(questionId: String, reasons: List<String>, note: String?) {
        repo.saveReport(
            QuestionReport(
                id = repo.generateUuid(),
                questionId = questionId,
                reasons = reasons,
                note = note,
                createdAt = repo.nowIso()
            )
        )
        _uiState.update { it.copy(reportQuestionId = null, snackbarMessage = "Question report saved locally") }
    }

    fun resetLocalProgress() {
        repo.resetLocalProgress()
        _uiState.update {
            it.copy(
                attempts = emptyList(),
                testAttempts = emptyList(),
                bookmarks = emptySet(),
                activeTestCache = null,
                lastPractice = null,
                coachInsight = null,
                sessionSolvedCount = 0,
                snackbarMessage = "All local progress has been reset"
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun refreshStats(incrementSession: Int = 0) {
        val attempts = repo.getUserAttempts()
        val testAttempts = repo.getTestAttempts()
        _uiState.update { state ->
            state.copy(
                attempts = attempts,
                testAttempts = testAttempts,
                activeTestCache = repo.getAnyActiveTestCache(),
                lastPractice = repo.getLastPracticeSession(),
                coachInsight = CoachRules.evaluateCoachInsight(attempts, testAttempts),
                sessionSolvedCount = state.sessionSolvedCount + incrementSession
            )
        }
    }
}
