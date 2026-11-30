package net.azisaba.vanilife.island.leveling.requirements

import net.azisaba.vanilife.island.Island
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.math.sqrt
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

class LevelUpRequirementProviderTest {
    private val min = LevelUpRequirement(minScore = 10.0, minVisitors = 0, minTotalStayTime = Duration.ZERO)
    private val max = LevelUpRequirement(minScore = 1010.0, minVisitors = 10, minTotalStayTime = 10.hours)

    // Halfway between START_LEVEL (2) and MAX_LEVEL (50)
    private val midLevel = (LevelUpRequirementProvider.START_LEVEL + Island.MAX_LEVEL) / 2

    @Test
    fun constantIgnoresTheLevel() {
        val provider = LevelUpRequirementProvider.Constant(min)

        assertEquals(min, provider.requirementAt(LevelUpRequirementProvider.START_LEVEL))
        assertEquals(min, provider.requirementAt(Island.MAX_LEVEL))
    }

    @Test
    fun linearHitsBothEndsAndTheMidpoint() {
        val provider = LevelUpRequirementProvider.Linear(min, max)

        assertEquals(min, provider.requirementAt(LevelUpRequirementProvider.START_LEVEL))
        assertEquals(max, provider.requirementAt(Island.MAX_LEVEL))
        assertEquals(
            LevelUpRequirement(minScore = 510.0, minVisitors = 5, minTotalStayTime = 5.hours),
            provider.requirementAt(midLevel),
        )
    }

    @Test
    fun easingCurvesHitBothEnds() {
        val providers = listOf(
            LevelUpRequirementProvider.EaseIn(min, max, 2.0),
            LevelUpRequirementProvider.EaseOut(min, max, 2.0),
            LevelUpRequirementProvider.EaseInOut(min, max, 2.0),
            LevelUpRequirementProvider.Exponential(min, max, 2.0),
        )

        for (provider in providers) {
            assertScore(min.minScore, provider.requirementAt(LevelUpRequirementProvider.START_LEVEL), provider)
            assertScore(max.minScore, provider.requirementAt(Island.MAX_LEVEL), provider)
        }
    }

    @Test
    fun easingCurvesShapeTheMidpoint() {
        assertScore(260.0, LevelUpRequirementProvider.EaseIn(min, max, 2.0).requirementAt(midLevel))
        assertScore(760.0, LevelUpRequirementProvider.EaseOut(min, max, 2.0).requirementAt(midLevel))
        assertScore(510.0, LevelUpRequirementProvider.EaseInOut(min, max, 2.0).requirementAt(midLevel))
        assertScore(10.0 + 1000.0 * (sqrt(2.0) - 1), LevelUpRequirementProvider.Exponential(min, max, 2.0).requirementAt(midLevel))
    }

    @Test
    fun requirementsNeverDecreaseAsTheLevelRises() {
        val providers = listOf(
            LevelUpRequirementProvider.Linear(min, max),
            LevelUpRequirementProvider.EaseIn(min, max, 3.0),
            LevelUpRequirementProvider.EaseOut(min, max, 3.0),
            LevelUpRequirementProvider.EaseInOut(min, max, 3.0),
            LevelUpRequirementProvider.Exponential(min, max, 5.0),
        )

        for (provider in providers) {
            (LevelUpRequirementProvider.START_LEVEL until Island.MAX_LEVEL).forEach { level ->
                val current = provider.requirementAt(level)
                val next = provider.requirementAt(level + 1)
                assert(next.minScore >= current.minScore) { "$provider decreased minScore at level ${level + 1}" }
                assert(next.minVisitors >= current.minVisitors) { "$provider decreased minVisitors at level ${level + 1}" }
                assert(next.minTotalStayTime >= current.minTotalStayTime) {
                    "$provider decreased minTotalStayTime at level ${level + 1}"
                }
            }
        }
    }

    @Test
    fun interpolatingProvidersRejectLevelsOutsideTheRange() {
        val provider = LevelUpRequirementProvider.Linear(min, max)

        assertThrows<IllegalArgumentException> { provider.requirementAt(Island.MIN_LEVEL) }
        assertThrows<IllegalArgumentException> { provider.requirementAt(Island.MAX_LEVEL + 1) }
    }

    @Test
    fun invalidCurveParametersAreRejected() {
        assertThrows<IllegalArgumentException> { LevelUpRequirementProvider.EaseIn(min, max, 0.0) }
        assertThrows<IllegalArgumentException> { LevelUpRequirementProvider.EaseOut(min, max, -1.0) }
        assertThrows<IllegalArgumentException> { LevelUpRequirementProvider.EaseInOut(min, max, 0.0) }
        assertThrows<IllegalArgumentException> { LevelUpRequirementProvider.Exponential(min, max, 1.0) }
        assertThrows<IllegalArgumentException> { LevelUpRequirementProvider.Exponential(min, max, 0.0) }
    }

    @Test
    fun clampLimitsEachFieldIndependently() {
        val provider = LevelUpRequirementProvider.Clamp(
            base = LevelUpRequirementProvider.Linear(min, max),
            min = LevelUpRequirement(minScore = 100.0, minVisitors = 2, minTotalStayTime = 1.hours),
            max = LevelUpRequirement(minScore = 500.0, minVisitors = 8, minTotalStayTime = 6.hours),
        )

        assertEquals(
            LevelUpRequirement(minScore = 100.0, minVisitors = 2, minTotalStayTime = 1.hours),
            provider.requirementAt(LevelUpRequirementProvider.START_LEVEL),
        )
        assertEquals(
            LevelUpRequirement(minScore = 500.0, minVisitors = 8, minTotalStayTime = 6.hours),
            provider.requirementAt(Island.MAX_LEVEL),
        )
    }

    @Test
    fun clampWithoutBoundsKeepsTheBase() {
        val base = LevelUpRequirementProvider.Linear(min, max)
        val provider = LevelUpRequirementProvider.Clamp(base, min = null, max = null)

        assertEquals(base.requirementAt(midLevel), provider.requirementAt(midLevel))
    }

    @Test
    fun overrideReplacesOnlyTheListedLevels() {
        val special = LevelUpRequirement(minScore = 9999.0, minVisitors = 99, minTotalStayTime = 99.hours)
        val base = LevelUpRequirementProvider.Linear(min, max)
        val provider = LevelUpRequirementProvider.Override(
            base = base,
            overrides = mapOf(10 to LevelUpRequirementProvider.Constant(special)),
        )

        assertEquals(special, provider.requirementAt(10))
        assertEquals(base.requirementAt(11), provider.requirementAt(11))
    }

    private fun assertScore(expected: Double, actual: LevelUpRequirement, provider: Any? = null) {
        assertEquals(expected, actual.minScore, 1e-9, provider?.toString())
    }
}
