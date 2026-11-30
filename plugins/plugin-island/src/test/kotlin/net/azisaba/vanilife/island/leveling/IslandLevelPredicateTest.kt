package net.azisaba.vanilife.island.leveling

import net.azisaba.vanilife.island.Island
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IslandLevelPredicateTest {
    @Test
    fun exactMatchesOnlyItsValue() {
        val predicate = IslandLevelPredicate.Exact(5)

        assertTrue(predicate.matches(5))
        assertFalse(predicate.matches(4))
        assertFalse(predicate.matches(6))
        assertEquals(5, predicate.min)
    }

    @Test
    fun atLeastIncludesItsLowerBound() {
        val predicate = IslandLevelPredicate.AtLeast(10)

        assertFalse(predicate.matches(9))
        assertTrue(predicate.matches(10))
        assertTrue(predicate.matches(Island.MAX_LEVEL))
    }

    @Test
    fun atMostIncludesItsUpperBoundAndStartsAtMinLevel() {
        val predicate = IslandLevelPredicate.AtMost(10)

        assertTrue(predicate.matches(Island.MIN_LEVEL))
        assertTrue(predicate.matches(10))
        assertFalse(predicate.matches(11))
        assertEquals(Island.MIN_LEVEL, predicate.min)
    }

    @Test
    fun betweenIsInclusiveOnBothEnds() {
        val predicate = IslandLevelPredicate.Between(5, 10)

        assertFalse(predicate.matches(4))
        assertTrue(predicate.matches(5))
        assertTrue(predicate.matches(10))
        assertFalse(predicate.matches(11))
    }

    @Test
    fun alwaysMatchesEveryLevel() {
        for (level in Island.MIN_LEVEL..Island.MAX_LEVEL) {
            assertTrue(IslandLevelPredicate.Always.matches(level))
        }
        assertEquals(Island.MIN_LEVEL, IslandLevelPredicate.Always.min)
    }

    @Test
    fun anyOfMatchesWhenOnePredicateMatchesAndUsesTheLowestMin() {
        val predicate = IslandLevelPredicate.AnyOf(
            listOf(IslandLevelPredicate.Exact(3), IslandLevelPredicate.AtLeast(20)),
        )

        assertTrue(predicate.matches(3))
        assertTrue(predicate.matches(25))
        assertFalse(predicate.matches(10))
        assertEquals(3, predicate.min)
    }

    @Test
    fun allOfMatchesWhenEveryPredicateMatchesAndUsesTheHighestMin() {
        val predicate = IslandLevelPredicate.AllOf(
            listOf(IslandLevelPredicate.AtLeast(5), IslandLevelPredicate.Between(8, 12)),
        )

        assertFalse(predicate.matches(6))
        assertTrue(predicate.matches(8))
        assertTrue(predicate.matches(12))
        assertFalse(predicate.matches(13))
        assertEquals(8, predicate.min)
    }

    @Test
    fun compositePredicatesRejectEmptyLists() {
        assertThrows<IllegalArgumentException> { IslandLevelPredicate.AnyOf(emptyList()) }
        assertThrows<IllegalArgumentException> { IslandLevelPredicate.AllOf(emptyList()) }
    }
}
