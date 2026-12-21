package com.naukrikit.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Spaced repetition (FSRS-5), the same numbers as the web app, so a card made on the phone continues on the web.
 * Do not change any number here. The unit tests compare it with the web app's results.
 */
object Fsrs {
    const val AGAIN = 1
    const val HARD = 2
    const val GOOD = 3
    const val EASY = 4
    const val MAX_DAYS = 180
    private const val NEW = 0
    private const val LEARNING = 1
    private const val REVIEW = 2
    private const val RELEARNING = 3
    private const val S_MIN = 0.01
    private const val S_MAX = 36500.0
    private const val FACTOR = 19.0 / 81.0

    private val w = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575, 0.1192,
        1.01925, 1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621,
    )

    private fun r8(x: Double): Double = BigDecimal(x).setScale(8, RoundingMode.HALF_UP).toDouble()
    private fun clamp(x: Double, lo: Double, hi: Double): Double = min(max(x, lo), hi)

    private fun initStability(g: Int) = max(w[g - 1], 0.1)
    private fun initDifficulty(g: Int) = clampD(w[4] - exp((g - 1) * w[5]) + 1)
    private fun clampD(d: Double) = min(max(r8(d), 1.0), 10.0)
    private fun nextDifficulty(d: Double, g: Int): Double {
        val delta = -w[6] * (g - 3)
        val damped = d + r8(delta * (10 - d) / 9)
        return clampD(r8(w[7] * initDifficulty(EASY) + (1 - w[7]) * damped))
    }
    private fun recallStability(d: Double, s: Double, r: Double, g: Int): Double {
        val hard = if (g == HARD) w[15] else 1.0
        val easy = if (g == EASY) w[16] else 1.0
        return r8(clamp(s * (1 + exp(w[8]) * (11 - d) * s.pow(-w[9]) * (exp((1 - r) * w[10]) - 1) * hard * easy), S_MIN, S_MAX))
    }
    private fun forgetStability(d: Double, s: Double, r: Double): Double =
        r8(clamp(w[11] * d.pow(-w[12]) * ((s + 1).pow(w[13]) - 1) * exp((1 - r) * w[14]), S_MIN, S_MAX))
    private fun shortTermStability(s: Double, g: Int): Double = r8(clamp(s * exp(w[17] * (g - 3 + w[18])), S_MIN, S_MAX))

    private val intervalModifier = r8((0.9.pow(1 / -0.5) - 1) / FACTOR)

    /** Smallest and largest number of days the random spread may give. */
    fun fuzzRange(interval: Double, elapsed: Int, most: Int): Pair<Int, Int> {
        var delta = 1.0
        delta += 0.15 * max(min(interval, 7.0) - 2.5, 0.0)
        delta += 0.1 * max(min(interval, 20.0) - 7.0, 0.0)
        delta += 0.05 * max(interval - 20.0, 0.0)
        val ivl = min(interval, most.toDouble())
        var lo = max(2, jsRound(ivl - delta).toInt())
        val hi = min(jsRound(ivl + delta).toInt(), most)
        if (ivl > elapsed) lo = max(lo, elapsed + 1)
        return min(lo, hi) to hi
    }

    /** fuzz: a random number from 0 up to 1, or null for no spread (tests). */
    private fun interval(s: Double, elapsed: Int, fuzz: Double?): Int {
        val days = min(max(1L, jsRound(s * intervalModifier)), MAX_DAYS.toLong()).toDouble()
        if (fuzz == null || days < 2.5) return days.toInt()
        val (lo, hi) = fuzzRange(days, elapsed, MAX_DAYS)
        return floor(fuzz * (hi - lo + 1) + lo).toInt()
    }

    private fun iso(t: Instant) = t.truncatedTo(ChronoUnit.MILLIS).toString()

    /** The card after one answer. card = null for a question never seen before. rating: AGAIN, GOOD or EASY. */
    fun next(card: SrsCard?, now: Instant, rating: Int, fuzz: Double? = Math.random()): SrsCard {
        val old = card ?: SrsCard(due = iso(now))
        val elapsed = if (old.state != NEW && old.last_review != null) {
            ChronoUnit.DAYS.between(parseTime(old.last_review).atZone(ZoneOffset.UTC).toLocalDate(), now.atZone(ZoneOffset.UTC).toLocalDate()).toInt()
        } else 0
        val base = old.copy(last_review = iso(now), elapsed_days = elapsed, reps = old.reps + 1)
        fun minutes(c: SrsCard, n: Long, state: Int) = c.copy(scheduled_days = 0, due = iso(now.plusSeconds(n * 60)), state = state)
        fun days(c: SrsCard, n: Int) = c.copy(scheduled_days = n, due = iso(now.plusSeconds(n * 86400L)), state = REVIEW)

        return when (old.state) {
            NEW -> {
                val c = base.copy(difficulty = initDifficulty(rating), stability = initStability(rating))
                when (rating) {
                    AGAIN -> minutes(c, 1, LEARNING)
                    HARD -> minutes(c, 5, LEARNING)
                    GOOD -> minutes(c, 10, LEARNING)
                    else -> days(c, interval(c.stability, elapsed, fuzz))
                }
            }
            LEARNING, RELEARNING -> {
                val c = base.copy(difficulty = nextDifficulty(old.difficulty, rating), stability = shortTermStability(old.stability, rating))
                when (rating) {
                    AGAIN -> minutes(c, 5, old.state)
                    HARD -> minutes(c, 10, old.state)
                    GOOD -> days(c, interval(c.stability, elapsed, fuzz))
                    else -> {
                        val good = interval(shortTermStability(old.stability, GOOD), elapsed, fuzz)
                        days(c, max(interval(c.stability, elapsed, fuzz), good + 1))
                    }
                }
            }
            else -> {
                val d = old.difficulty
                val s = old.stability
                val r = r8((1 + FACTOR * elapsed / s).pow(-0.5))
                if (rating == AGAIN) {
                    val stab = clamp(r8(s / exp(w[17] * w[18])), S_MIN, forgetStability(d, s, r))
                    minutes(base.copy(difficulty = nextDifficulty(d, AGAIN), stability = stab, lapses = old.lapses + 1), 5, RELEARNING)
                } else {
                    var hard = interval(recallStability(d, s, r, HARD), elapsed, fuzz)
                    var good = interval(recallStability(d, s, r, GOOD), elapsed, fuzz)
                    hard = min(hard, good)
                    good = max(good, hard + 1)
                    val easy = max(interval(recallStability(d, s, r, EASY), elapsed, fuzz), good + 1)
                    val n = if (rating == HARD) hard else if (rating == GOOD) good else easy
                    days(base.copy(difficulty = nextDifficulty(d, rating), stability = recallStability(d, s, r, rating)), n)
                }
            }
        }
    }

    /** Right = GOOD, right and fast (practice only, under 20 seconds) = EASY, wrong = AGAIN. */
    fun ratingFor(correct: Boolean, fast: Boolean = false): Int = if (!correct) AGAIN else if (fast) EASY else GOOD

    fun isDue(card: SrsCard?, now: Instant = Instant.now()): Boolean = card != null && !parseTime(card.due).isAfter(now)
}
