package net.azisaba.vanilife.island.festival

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FestivalGaugeTest {
    private val goal = 3000L
    private val duration = 1000L
    private val now = 10_000L

    @Test
    fun donationBelowGoalOnlyFillsTheGauge() {
        val filled = FestivalGauge.EMPTY.fill(1200, goal, duration, now)
        assertEquals(0, filled.fills)
        assertEquals(FestivalGauge(progress = 1200, endsAtMillis = 0, festivals = 0), filled.gauge)
        assertFalse(filled.gauge.isActive(now))
    }

    @Test
    fun fillingTheGaugeStartsTheFestivalNowAndKeepsTheRest() {
        val filled = FestivalGauge(progress = 2500, endsAtMillis = 0, festivals = 2).fill(1000, goal, duration, now)
        assertEquals(1, filled.fills)
        assertEquals(FestivalGauge(progress = 500, endsAtMillis = now + duration, festivals = 3), filled.gauge)
        assertTrue(filled.gauge.isActive(now))
        assertFalse(filled.gauge.isActive(now + duration))
    }

    @Test
    fun aLargeDonationFillsTheGaugeSeveralTimes() {
        val filled = FestivalGauge.EMPTY.fill(9100, goal, duration, now)
        assertEquals(3, filled.fills)
        assertEquals(FestivalGauge(progress = 100, endsAtMillis = now + 3 * duration, festivals = 3), filled.gauge)
    }

    @Test
    fun fillingDuringTheFestivalExtendsIt() {
        val running = FestivalGauge(progress = 0, endsAtMillis = now + 400, festivals = 1)
        val filled = running.fill(goal, goal, duration, now)
        assertEquals(now + 400 + duration, filled.gauge.endsAtMillis)
    }

    @Test
    fun fillingAfterTheFestivalEndedStartsFromNow() {
        val ended = FestivalGauge(progress = 0, endsAtMillis = now - 400, festivals = 1)
        assertEquals(now + duration, ended.fill(goal, goal, duration, now).gauge.endsAtMillis)
    }

    @Test
    fun fractionIsClampedToTheGauge() {
        assertEquals(0.5, FestivalGauge(progress = 1500, endsAtMillis = 0, festivals = 0).fraction(goal))
        assertEquals(1.0, FestivalGauge(progress = 4000, endsAtMillis = 0, festivals = 0).fraction(goal))
        assertEquals(0.0, FestivalGauge(progress = 1500, endsAtMillis = 0, festivals = 0).fraction(0))
    }
}
