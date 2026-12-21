package com.example.utils

import kotlin.random.Random

data class DrillQuestion(
    val topicId: String,
    val topicLabel: String,
    val prompt: String,
    val answer: String,
    val isAlphaAnswer: Boolean = false
)

data class DrillTopicOption(
    val id: String,
    val label: String
)

/**
 * 100% Client-Side Basic Practice Generator matching specification Section 6.4 exact ranges.
 */
object DrillGenerator {

    val mathsTopics = listOf(
        DrillTopicOption("mix_maths", "Mix All"),
        DrillTopicOption("addition", "Addition"),
        DrillTopicOption("subtraction", "Subtraction"),
        DrillTopicOption("multiplication", "Multiply"),
        DrillTopicOption("division", "Division"),
        DrillTopicOption("squares", "Squares"),
        DrillTopicOption("cubes", "Cubes"),
        DrillTopicOption("sqrt", "√ Roots"),
        DrillTopicOption("cbrt", "∛ Roots"),
        DrillTopicOption("mul_50", "× 50 Trick"),
        DrillTopicOption("mul_25", "× 25 Trick"),
        DrillTopicOption("mul_11", "× 11 Trick"),
        DrillTopicOption("sq_5", "Square (..5)")
    )

    val reasoningTopics = listOf(
        DrillTopicOption("mix_reasoning", "Mix All"),
        DrillTopicOption("alpha_pos", "A=1 .. Z=26"),
        DrillTopicOption("reverse_pos", "Reverse (Z=1)"),
        DrillTopicOption("opposite_pair", "Opposite Pair")
    )

    private val concreteMathsIds = mathsTopics.drop(1).map { it.id }
    private val concreteReasoningIds = reasoningTopics.drop(1).map { it.id }

    fun generate(subject: String, topicId: String): DrillQuestion {
        val resolved = when (topicId) {
            "mix_maths" -> concreteMathsIds.random()
            "mix_reasoning" -> concreteReasoningIds.random()
            else -> topicId
        }
        return when (resolved) {
            "addition" -> {
                val a = Random.nextInt(12, 96)
                val b = Random.nextInt(12, 96)
                DrillQuestion("addition", "Addition", "$a + $b = ?", (a + b).toString())
            }
            "subtraction" -> {
                val b = Random.nextInt(12, 66)
                val diff = Random.nextInt(10, 76)
                val a = b + diff
                DrillQuestion("subtraction", "Subtraction", "$a − $b = ?", diff.toString())
            }
            "multiplication" -> {
                val a = Random.nextInt(2, 20)
                val b = Random.nextInt(2, 20)
                DrillQuestion("multiplication", "Multiply", "$a × $b = ?", (a * b).toString())
            }
            "division" -> {
                val b = Random.nextInt(2, 16)
                val q = Random.nextInt(3, 26)
                DrillQuestion("division", "Division", "${b * q} ÷ $b = ?", q.toString())
            }
            "squares" -> {
                val n = Random.nextInt(2, 31)
                DrillQuestion("squares", "Squares", "$n² = ?", (n * n).toString())
            }
            "sqrt" -> {
                val n = Random.nextInt(2, 31)
                DrillQuestion("sqrt", "√ Roots", "√${n * n} = ?", n.toString())
            }
            "cubes" -> {
                val n = Random.nextInt(2, 16)
                DrillQuestion("cubes", "Cubes", "$n³ = ?", (n * n * n).toString())
            }
            "cbrt" -> {
                val n = Random.nextInt(2, 16)
                DrillQuestion("cbrt", "∛ Roots", "∛${n * n * n} = ?", n.toString())
            }
            "mul_50" -> {
                val n = 2 * Random.nextInt(4, 49)
                DrillQuestion("mul_50", "× 50 Trick", "$n × 50 = ?", (n * 50).toString())
            }
            "mul_25" -> {
                val n = 4 * Random.nextInt(3, 31)
                DrillQuestion("mul_25", "× 25 Trick", "$n × 25 = ?", (n * 25).toString())
            }
            "mul_11" -> {
                val n = Random.nextInt(12, 90)
                DrillQuestion("mul_11", "× 11 Trick", "$n × 11 = ?", (n * 11).toString())
            }
            "sq_5" -> {
                val a = Random.nextInt(1, 10)
                val n = 10 * a + 5
                DrillQuestion("sq_5", "Square (..5)", "$n² = ?", (n * n).toString())
            }
            "alpha_pos" -> {
                val pos = Random.nextInt(1, 27)
                val ch = ('A'.code + pos - 1).toChar()
                DrillQuestion("alpha_pos", "A=1 .. Z=26", "Position of '$ch' (A=1)?", pos.toString(), isAlphaAnswer = false)
            }
            "reverse_pos" -> {
                val pos = Random.nextInt(1, 27)
                val ch = ('A'.code + pos - 1).toChar()
                val rev = 27 - pos
                DrillQuestion("reverse_pos", "Reverse (Z=1)", "Reverse Pos of '$ch' (Z=1)?", rev.toString(), isAlphaAnswer = false)
            }
            "opposite_pair" -> {
                val pos = Random.nextInt(1, 27)
                val ch = ('A'.code + pos - 1).toChar()
                val opp = ('A'.code + (27 - pos) - 1).toChar()
                DrillQuestion("opposite_pair", "Opposite Pair", "Opposite Letter of '$ch'?", opp.toString(), isAlphaAnswer = true)
            }
            else -> generate(subject, if (subject == "reasoning") "mix_reasoning" else "mix_maths")
        }
    }
}
