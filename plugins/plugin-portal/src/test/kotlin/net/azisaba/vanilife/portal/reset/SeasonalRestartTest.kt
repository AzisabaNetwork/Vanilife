package net.azisaba.vanilife.portal.reset

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeasonalRestartTest {
    @Test
    fun notDueWithinTheSameSeason() {
        assertFalse(SeasonalRestart.isDue("2026/fall", LocalDateTime.of(2026, 11, 30, 12, 0), 5))
    }

    @Test
    fun waitsForTheRestartHourOnTheFirstDay() {
        assertFalse(SeasonalRestart.isDue("2026/fall", LocalDateTime.of(2026, 12, 1, 0, 0), 5))
        assertFalse(SeasonalRestart.isDue("2026/fall", LocalDateTime.of(2026, 12, 1, 4, 59), 5))
        assertTrue(SeasonalRestart.isDue("2026/fall", LocalDateTime.of(2026, 12, 1, 5, 0), 5))
    }

    @Test
    fun dueLaterInTheNewSeason() {
        assertTrue(SeasonalRestart.isDue("2026/fall", LocalDateTime.of(2026, 12, 2, 1, 0), 5))
    }

    @Test
    fun winterCarriesOverIntoTheNextYear() {
        assertFalse(SeasonalRestart.isDue("2026/winter", LocalDateTime.of(2027, 1, 10, 12, 0), 5))
        assertTrue(SeasonalRestart.isDue("2026/winter", LocalDateTime.of(2027, 3, 1, 5, 0), 5))
    }
}
