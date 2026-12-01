package net.azisaba.vanilife.island.boost

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DropBoostTest {
    private fun boost(percent: Int, endsAt: Long) = DropBoost(id = 0, percent = percent, startsAtMillis = 0, endsAtMillis = endsAt, activatedBy = null)

    @Test
    fun runningBoostsAddUp() {
        val boosts = listOf(boost(50, endsAt = 200), boost(100, endsAt = 300), boost(30, endsAt = 100))
        assertEquals(180, DropBoost.totalPercent(boosts, nowMillis = 50))
        assertEquals(150, DropBoost.totalPercent(boosts, nowMillis = 100))
        assertEquals(0, DropBoost.totalPercent(boosts, nowMillis = 300))
    }

    @Test
    fun wholeMultipliersAreExact() {
        assertEquals(4, DropBoost.boostedAmount(2, 100, Random(1)))
        assertEquals(9, DropBoost.boostedAmount(3, 200, Random(1)))
    }

    @Test
    fun noBoostKeepsTheAmount() {
        assertEquals(5, DropBoost.boostedAmount(5, 0, Random(1)))
        assertEquals(0, DropBoost.boostedAmount(0, 150, Random(1)))
    }

    @Test
    fun fractionalPartAddsItemsByChance() {
        val random = Random(42)
        repeat(1000) {
            val amount = DropBoost.boostedAmount(4, 150, random)
            assertTrue(amount in 8..12, "4 items at +150% must become 8 to 12, but was $amount")
        }
        val total = (1..10_000).sumOf { DropBoost.boostedAmount(1, 50, random) }
        assertTrue(total in 14_500..15_500, "+50% should give about 1.5 items each, but gave $total for 10000")
    }

    @Test
    fun multiplierIsShownWithoutTrailingZeros() {
        assertEquals("1.5", DropBoost.multiplierOf(50))
        assertEquals("3", DropBoost.multiplierOf(200))
        assertEquals("1.25", DropBoost.multiplierOf(25))
    }
}
