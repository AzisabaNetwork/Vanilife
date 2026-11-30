package net.azisaba.vanilife.island.leveling.score

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class ScoringRuleTest {
    private val rule = ScoringRule(
        baseScore = 10.0,
        minMultiplier = 0.5,
        decayCount = 5,
        recoveryDuration = 10.minutes,
    )
    private val now = 1_000_000_000L

    @Test
    fun freshContextScoresTheBaseScoreAndDecays() {
        val result = rule.calculate(ScoringContext(1.0, now), now)

        assertEquals(10.0, result.score, EPSILON)
        assertEquals(0.9, result.nextContext.multiplier, EPSILON)
        assertEquals(now, result.nextContext.lastUpdatedAtMillis)
    }

    @Test
    fun repeatedScoringDecaysDownToTheMinimumMultiplier() {
        var context = ScoringContext(1.0, now)
        val scores = List(7) {
            val result = rule.calculate(context, now)
            context = result.nextContext
            result.score
        }

        listOf(10.0, 9.0, 8.0, 7.0, 6.0, 5.0, 5.0).zip(scores).forEach { (expected, actual) ->
            assertEquals(expected, actual, EPSILON)
        }
    }

    @Test
    fun multiplierRecoversLinearlyOverTime() {
        val context = ScoringContext(0.5, now)

        assertEquals(7.5, rule.calculate(context, now + 5.minutes.inWholeMilliseconds).score, EPSILON)
        assertEquals(10.0, rule.calculate(context, now + 10.minutes.inWholeMilliseconds).score, EPSILON)
        assertEquals(10.0, rule.calculate(context, now + 60.minutes.inWholeMilliseconds).score, EPSILON)
    }

    @Test
    fun clockGoingBackwardsDoesNotRecoverOrBreakTheMultiplier() {
        val result = rule.calculate(ScoringContext(0.5, now), now - 60.minutes.inWholeMilliseconds)

        assertEquals(5.0, result.score, EPSILON)
        assertEquals(0.5, result.nextContext.multiplier, EPSILON)
    }

    @Test
    fun outOfRangeMultipliersAreClamped() {
        assertEquals(5.0, rule.calculate(ScoringContext(0.0, now), now).score, EPSILON)
        assertEquals(10.0, rule.calculate(ScoringContext(2.0, now), now).score, EPSILON)
    }

    @Test
    fun zeroRecoveryDurationAlwaysScoresTheBaseScore() {
        val instant = rule.copy(recoveryDuration = Duration.ZERO)

        val result = instant.calculate(ScoringContext(0.5, now), now)

        assertEquals(10.0, result.score, EPSILON)
        assertEquals(0.9, result.nextContext.multiplier, EPSILON)
    }

    @Test
    fun nonPositiveDecayCountDropsStraightToTheMinimum() {
        val result = rule.copy(decayCount = 0).calculate(ScoringContext(1.0, now), now)

        assertEquals(10.0, result.score, EPSILON)
        assertEquals(0.5, result.nextContext.multiplier, EPSILON)
    }

    private companion object {
        const val EPSILON = 1e-9
    }
}
