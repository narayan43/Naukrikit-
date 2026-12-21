package com.example.model

enum class LogoKey(val raw: String) {
    RAILWAY("railway"),
    SSC("ssc"),
    UP_POLICE("up_police"),
    RPF("rpf"),
    DELHI_POLICE("delhi_police"),
    UPSSSC("upsssc"),
    DEFAULT("default");

    companion object {
        fun fromRaw(raw: String): LogoKey = entries.firstOrNull { it.raw == raw } ?: DEFAULT
    }
}

enum class SolutionSource(val label: String) {
    BOOK("Book"),
    AI_GENERATED("AI_Generated")
}

enum class Difficulty(val label: String) {
    EXAMPLE("Example"),
    EXERCISE_EASY("Exercise_Easy"),
    MODERATE("Moderate"),
    TOUGH("Tough")
}

enum class OptionKey(val raw: String, val displayIndex: Int) {
    A("a", 0),
    B("b", 1),
    C("c", 2),
    D("d", 3),
    E("e", 4);

    companion object {
        fun fromRaw(raw: String?): OptionKey? = entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) }
    }
}

enum class AppThemeMode(val raw: String) {
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode = if (raw == "light") LIGHT else DARK
    }
}

enum class ReadingFontSize(val raw: String, val baseSp: Float, val label: String) {
    SMALL("small", 14f, "Small"),
    MEDIUM("medium", 16f, "Medium"),
    LARGE("large", 18f, "Large");

    companion object {
        fun fromRaw(raw: String?): ReadingFontSize = entries.firstOrNull { it.raw == raw } ?: MEDIUM
    }
}

data class AppSettings(
    val theme: AppThemeMode = AppThemeMode.DARK,
    val fontSize: ReadingFontSize = ReadingFontSize.MEDIUM,
    val soundFeedback: Boolean = true
)

data class Subject(
    val id: String,
    val nameHindi: String,
    val nameEnglish: String,
    val slug: String, // "maths" | "di" | "reasoning" | "gk"
    val colorHex: Long
)

data class Chapter(
    val id: String,
    val subjectId: String,
    val nameHindi: String,
    val nameEnglish: String,
    val orderIndex: Int
)

data class CatalogTestRef(
    val testId: String,
    val title: String,
    val type: String, // "Mock" | "PYQ"
    val questionCount: Int,
    val durationMinutes: Int
)

data class CatalogExam(
    val id: String,
    val folder: String,
    val name: String,
    val shortName: String,
    val subtitle: String,
    val category: String, // "Railway" | "SSC" | "Police" | "State" | "Banking"
    val logoKey: LogoKey,
    val papersCount: Int,
    val questionsCount: Int,
    val totalQuestions: Int,
    val totalDurationMinutes: Int,
    val marksPerQuestion: Double,
    val negativeMarking: Double,
    val positiveMarks: Double,
    val negativeMarks: Double,
    val durationMinutes: Int,
    val syllabusExamId: String,
    val subjectIds: List<String>,
    val tests: List<CatalogTestRef>
)

data class DISeries(
    val key: String,
    val name: String,
    val colorHex: Long
)

data class DIDataPoint(
    val year: String,
    val values: Map<String, Float>
)

data class DISet(
    val id: String,
    val chapterId: String,
    val titleHindi: String,
    val passageHindi: String,
    val chartTitle: String,
    val yAxisLabel: String,
    val series: List<DISeries>,
    val data: List<DIDataPoint>
)

data class Question(
    val id: String,
    val chapterId: String,
    val diSetId: String? = null,
    val questionHindi: String,
    val questionEn: String? = null,
    val options: Map<OptionKey, String>,
    val optionsEn: Map<OptionKey, String>? = null,
    val correctAnswer: OptionKey,
    val solutionHindi: String,
    val solutionEn: String? = null,
    val solutionSource: SolutionSource,
    val difficulty: Difficulty,
    val questionType: String,
    val examPyqTag: String,
    val notePageNumber: Int
)

data class StrippedQuestion(
    val id: String,
    val chapterId: String,
    val diSetId: String? = null,
    val questionHindi: String,
    val questionEn: String? = null,
    val options: Map<OptionKey, String>,
    val optionsEn: Map<OptionKey, String>? = null,
    val solutionSource: SolutionSource,
    val difficulty: Difficulty,
    val questionType: String,
    val examPyqTag: String,
    val notePageNumber: Int
)

data class QuestionSolution(
    val questionId: String,
    val correctAnswer: OptionKey,
    val solutionHindi: String,
    val solutionEn: String?,
    val solutionSource: SolutionSource
)

data class UserAttempt(
    val id: String,
    val questionId: String,
    val mode: String, // "mock" | "pyq" | "practice"
    val selectedOption: OptionKey?,
    val isCorrect: Boolean,
    val timeTakenSeconds: Int,
    val attemptedAt: String
)

data class TestAnswerRecord(
    val selectedOption: OptionKey?,
    val isCorrect: Boolean,
    val timeTakenSeconds: Int,
    val markedForReview: Boolean
)

data class TestAttemptPayload(
    val id: String,
    val testId: String,
    val examId: String,
    val title: String,
    val score: Double,
    val maxScore: Double,
    val accuracy: Int,
    val totalTimeSeconds: Int,
    val submittedAt: String,
    val answersJson: Map<String, TestAnswerRecord>
)

data class QuestionRuntimeState(
    val selectedOption: OptionKey? = null,
    val visited: Boolean = false,
    val markedForReview: Boolean = false,
    val timeSpentSeconds: Int = 0
)

data class ActiveTestCacheState(
    val testId: String,
    val examId: String,
    val title: String,
    val currentIndex: Int,
    val endTimeTimestamp: Long,
    val remainingSeconds: Int,
    val questionOrder: List<String>,
    val optionOrderMap: Map<String, List<OptionKey>>,
    val qStates: Map<String, QuestionRuntimeState>,
    val updatedAt: String
)

data class LastPracticeSession(
    val examId: String,
    val subjectId: String?,
    val chapterId: String?,
    val label: String,
    val updatedAt: String
)

data class QuestionReport(
    val id: String,
    val questionId: String,
    val reasons: List<String>,
    val note: String?,
    val createdAt: String
)

data class NoteFormula(
    val label: String,
    val latex: String
)

data class SolvedExample(
    val problemHindi: String,
    val stepsHindi: String,
    val answerHindi: String
)

data class NotePage(
    val chapterId: String,
    val pageNumber: Int,
    val titleHindi: String,
    val questionTypes: List<String>,
    val formulas: List<NoteFormula>,
    val conceptHindi: String,
    val solvedExample: SolvedExample
)

data class BasicTrickItem(
    val id: String,
    val subject: String, // "maths" | "reasoning"
    val topicId: String,
    val title: String,
    val summary: String,
    val formulaLatex: String,
    val example: String
)

data class SyncQueueItem(
    val id: String,
    val entityType: String, // "attempt" | "test_attempt" | "bookmark" | "report"
    val payloadJson: String,
    val createdAt: String
)

data class CoachInsight(
    val message: String,
    val ctaLabel: String,
    val targetAction: String, // "basic-practice" | "practice" | "notes" | "mock-and-pyqs" | "analysis"
    val targetChapterId: String? = null
)
