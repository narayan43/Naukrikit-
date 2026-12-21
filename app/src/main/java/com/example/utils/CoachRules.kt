package com.example.utils

import com.example.data.CatalogData
import com.example.data.ContentService
import com.example.model.CoachInsight
import com.example.model.TestAttemptPayload
import com.example.model.UserAttempt
import kotlin.math.roundToInt

/**
 * Exact 6-Priority Smart Coach Rule Engine from specification Section 6.3.
 */
object CoachRules {

    fun evaluateCoachInsight(
        attempts: List<UserAttempt>,
        testAttempts: List<TestAttemptPayload>
    ): CoachInsight? {
        // Priority 1: No history -> hidden
        if (attempts.isEmpty() && testAttempts.isEmpty()) return null

        // Priority 2: Slow Speed — last 20 attempts, >= 5 and avg > 60s
        val last20 = attempts.takeLast(20)
        if (last20.size >= 5) {
            val avgTime = last20.map { it.timeTakenSeconds }.average()
            if (avgTime > 60.0) {
                return CoachInsight(
                    message = "Avg speed is >1 min/Q — sharpen calculation speed in Basic Practice.",
                    ctaLabel = "Open Basic Practice",
                    targetAction = "basic-practice"
                )
            }
        }

        // Priority 3: High Skip Rate — up to 3 most recent testAttempts, skipped / total > 0.2
        val recent3Tests = testAttempts.take(3)
        if (recent3Tests.isNotEmpty()) {
            var totalSkipped = 0
            var totalQs = 0
            recent3Tests.forEach { t ->
                totalQs += t.answersJson.size
                totalSkipped += t.answersJson.values.count { it.selectedOption == null }
            }
            if (totalQs > 0 && (totalSkipped.toDouble() / totalQs.toDouble()) > 0.20) {
                return CoachInsight(
                    message = "You're skipping over 20% of questions — practice option elimination in Practice mode.",
                    ctaLabel = "Start Practice",
                    targetAction = "practice"
                )
            }
        }

        // Priority 4: Weakest Chapter — >= 5 attempts and accuracy < 50%
        val qToChapter = CatalogData.masterQuestions.associate { it.id to it.chapterId }
        val chapterGroups = attempts.groupBy { qToChapter[it.questionId] ?: "unknown" }
            .filterKeys { it != "unknown" }

        var weakestChapterId: String? = null
        var weakestAcc = 101
        chapterGroups.forEach { (chId, chAttempts) ->
            if (chAttempts.size >= 5) {
                val acc = ((chAttempts.count { it.isCorrect }.toDouble() / chAttempts.size) * 100.0).roundToInt()
                if (acc < 50 && acc < weakestAcc) {
                    weakestAcc = acc
                    weakestChapterId = chId
                }
            }
        }
        if (weakestChapterId != null) {
            val chName = ContentService.getChapterById(weakestChapterId!!)?.nameHindi ?: weakestChapterId!!
            return CoachInsight(
                message = "Accuracy is $weakestAcc% in $chName — revise notes & re-practice.",
                ctaLabel = "Open Chapter Notes",
                targetAction = "notes",
                targetChapterId = weakestChapterId
            )
        }

        // Priority 5: High Accuracy — >= 15 attempts and overall accuracy > 80%
        if (attempts.size >= 15) {
            val overallAcc = (attempts.count { it.isCorrect }.toDouble() / attempts.size) * 100.0
            if (overallAcc > 80.0) {
                return CoachInsight(
                    message = "Strong accuracy! Challenge yourself with a full timed Mock Test.",
                    ctaLabel = "Take Mock Test",
                    targetAction = "mock-and-pyqs"
                )
            }
        }

        // Priority 6: Fallback
        return CoachInsight(
            message = "Keep building momentum — review your accuracy and reaction times in Analysis.",
            ctaLabel = "View Analysis",
            targetAction = "analysis"
        )
    }
}
