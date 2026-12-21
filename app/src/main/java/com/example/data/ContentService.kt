package com.example.data

import com.example.model.*
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Local-First Single Master JSON Simulator (Cloudflare Worker Slicing pattern).
 * One master dataset powers both stripped CBT Mock mode and instant-solution Practice batches.
 */
object ContentService {

    fun getCatalogExams(): List<CatalogExam> = CatalogData.exams

    fun getExamById(examId: String): CatalogExam? = CatalogData.exams.firstOrNull { it.id == examId }

    fun getSubjects(): List<Subject> = CatalogData.subjects

    fun getSubjectsForExam(exam: CatalogExam): List<Subject> =
        CatalogData.subjects.filter { it.id in exam.subjectIds }

    fun getChapters(): List<Chapter> = CatalogData.chapters

    fun getChaptersForSubject(subjectId: String): List<Chapter> =
        CatalogData.chapters.filter { it.subjectId == subjectId }.sortedBy { it.orderIndex }

    fun getChapterById(chapterId: String): Chapter? = CatalogData.chapters.firstOrNull { it.id == chapterId }

    fun getSubjectByChapterId(chapterId: String): Subject? {
        val ch = getChapterById(chapterId) ?: return null
        return CatalogData.subjects.firstOrNull { it.id == ch.subjectId }
    }

    fun getDISet(diSetId: String?): DISet? =
        if (diSetId == null) null else CatalogData.diSets.firstOrNull { it.id == diSetId }

    fun getNotesForChapter(chapterId: String): List<NotePage> {
        val exact = CatalogData.notePages.filter { it.chapterId == chapterId }.sortedBy { it.pageNumber }
        if (exact.isNotEmpty()) return exact
        val chapter = getChapterById(chapterId)
        return listOf(
            NotePage(
                chapterId = chapterId,
                pageNumber = 1,
                titleHindi = "${chapter?.nameHindi ?: "अध्याय"} — त्वरित कॉन्सेप्ट नोट्स",
                questionTypes = listOf("Core Concept", "Exam Shortcuts"),
                formulas = listOf(
                    NoteFormula("त्वरित परीक्षा नियम", "\\text{Accuracy} = \\frac{\\text{Correct}}{\\text{Attempted}} \\times 100")
                ),
                conceptHindi = "इस अध्याय के सभी प्रमुख प्रश्नों को समय-सीमा में हल करने के लिए विकल्प विलोपन (Option Elimination) और मानक सूत्रों का नियमित अभ्यास करें।",
                solvedExample = SolvedExample(
                    problemHindi = "प्रत्येक प्रश्न को पहले 40 सेकंड में हल करने का लक्ष्य रखें।",
                    stepsHindi = "कठिन प्रश्नों को Mark for Review करके अगले प्रश्न पर बढ़ें।",
                    answerHindi = "उच्च सटीकता सुनिश्चित करें"
                )
            )
        )
    }

    fun getQuestionsForExam(examId: String): List<Question> {
        val exam = getExamById(examId) ?: return CatalogData.masterQuestions
        val validChapters = CatalogData.chapters.filter { it.subjectId in exam.subjectIds }.map { it.id }.toSet()
        val scoped = CatalogData.masterQuestions.filter { it.chapterId in validChapters }
        return scoped.ifEmpty { CatalogData.masterQuestions }
    }

    /**
     * Exact proportional timer formula from specification Section 6.1.
     */
    fun calculateSubjectTime(
        examTotalMinutes: Int,
        examTotalQuestions: Int,
        subjectQuestions: Int
    ): Int {
        if (subjectQuestions <= 0 || examTotalQuestions <= 0 || examTotalMinutes <= 0) return 1
        return max(1, ((subjectQuestions.toDouble() / examTotalQuestions.toDouble()) * examTotalMinutes).roundToInt())
    }

    /**
     * Mode 1: Mock / CBT Mode — strips correctAnswer, solutionHindi, and solutionEn until submission.
     */
    fun getTestForMock(
        testId: String,
        examMeta: CatalogExam,
        subjectFilter: String? = null,
        chapterFilter: String? = null
    ): List<StrippedQuestion> {
        val pool = resolveQuestionsForTest(testId, examMeta, subjectFilter, chapterFilter)
        return pool.map { q ->
            StrippedQuestion(
                id = q.id,
                chapterId = q.chapterId,
                diSetId = q.diSetId,
                questionHindi = q.questionHindi,
                questionEn = q.questionEn,
                options = q.options,
                optionsEn = q.optionsEn,
                solutionSource = q.solutionSource,
                difficulty = q.difficulty,
                questionType = q.questionType,
                examPyqTag = q.examPyqTag,
                notePageNumber = q.notePageNumber
            )
        }
    }

    /**
     * Returns answer key & Hindi solutions from the exact same master dataset after test submission.
     */
    fun getTestSolutions(questionIds: List<String>): Map<String, QuestionSolution> {
        val idSet = questionIds.toSet()
        return CatalogData.masterQuestions
            .filter { it.id in idSet }
            .associate { q ->
                q.id to QuestionSolution(
                    questionId = q.id,
                    correctAnswer = q.correctAnswer,
                    solutionHindi = q.solutionHindi,
                    solutionEn = q.solutionEn,
                    solutionSource = q.solutionSource
                )
            }
    }

    /**
     * Mode 2: Practice Batch Slicing — returns 5 questions at a time with answers & solutions attached.
     */
    fun getPracticeBatch(
        examId: String,
        batchNumber: Int,
        batchSize: Int = 5,
        subjectFilter: String? = null,
        chapterFilter: String? = null,
        retakeQuestionIds: List<String>? = null
    ): Pair<List<Question>, Boolean> {
        val fullList = if (!retakeQuestionIds.isNullOrEmpty()) {
            val idSet = retakeQuestionIds.toSet()
            CatalogData.masterQuestions.filter { it.id in idSet }
        } else {
            var base = getQuestionsForExam(examId)
            if (!subjectFilter.isNullOrBlank()) {
                val chapterIds = getChaptersForSubject(subjectFilter).map { it.id }.toSet()
                base = base.filter { it.chapterId in chapterIds }
            }
            if (!chapterFilter.isNullOrBlank()) {
                base = base.filter { it.chapterId == chapterFilter }
            }
            base
        }
        val start = (batchNumber - 1) * batchSize
        if (start >= fullList.size) return emptyList<Question>() to false
        val end = minOf(start + batchSize, fullList.size)
        return fullList.subList(start, end) to (end < fullList.size)
    }

    fun getAllPracticePool(
        examId: String,
        subjectFilter: String? = null,
        chapterFilter: String? = null,
        retakeQuestionIds: List<String>? = null
    ): List<Question> {
        if (!retakeQuestionIds.isNullOrEmpty()) {
            val idSet = retakeQuestionIds.toSet()
            return CatalogData.masterQuestions.filter { it.id in idSet }
        }
        var base = getQuestionsForExam(examId)
        if (!subjectFilter.isNullOrBlank()) {
            val chapterIds = getChaptersForSubject(subjectFilter).map { it.id }.toSet()
            base = base.filter { it.chapterId in chapterIds }
        }
        if (!chapterFilter.isNullOrBlank()) {
            base = base.filter { it.chapterId == chapterFilter }
        }
        return base
    }

    private fun resolveQuestionsForTest(
        testId: String,
        examMeta: CatalogExam,
        subjectFilter: String?,
        chapterFilter: String?
    ): List<Question> {
        var base = getQuestionsForExam(examMeta.id)
        if (!subjectFilter.isNullOrBlank()) {
            val chIds = getChaptersForSubject(subjectFilter).map { it.id }.toSet()
            base = base.filter { it.chapterId in chIds }
        }
        if (!chapterFilter.isNullOrBlank()) {
            base = base.filter { it.chapterId == chapterFilter }
        }
        val ref = examMeta.tests.firstOrNull { it.testId == testId }
        val targetCount = ref?.questionCount ?: base.size
        return base.take(minOf(targetCount, base.size))
    }
}
