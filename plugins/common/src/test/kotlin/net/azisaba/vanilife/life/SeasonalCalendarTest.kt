package net.azisaba.vanilife.life

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeasonalCalendarTest {
    @Test
    fun snowFestivalRunsFromDecemberThroughFebruary() {
        val festival = SeasonalEvent.SNOW_FESTIVAL
        assertFalse(festival.isActive(LocalDate.of(2026, 11, 30)))
        assertTrue(festival.isActive(LocalDate.of(2026, 12, 1)))
        assertTrue(festival.isActive(LocalDate.of(2027, 1, 15)))
        assertTrue(festival.isActive(LocalDate.of(2027, 2, 28)))
        assertFalse(festival.isActive(LocalDate.of(2027, 3, 1)))
        assertTrue(festival.isActive(LocalDate.of(2028, 2, 29)))
        assertFalse(festival.isActive(LocalDate.of(2028, 3, 1)))
    }

    @Test
    fun snowFestivalIsNamedAfterTheYearItStarts() {
        val inJanuary = assertNotNull(SeasonalEvent.SNOW_FESTIVAL.occurrenceAt(LocalDate.of(2027, 1, 10)))
        assertEquals(2026, inJanuary.year)
        assertEquals(LocalDate.of(2026, 12, 1), inJanuary.start)
        assertEquals(LocalDate.of(2027, 2, 28), inJanuary.end)

        val leap = SeasonalEvent.SNOW_FESTIVAL.occurrenceStartingIn(2027)
        assertEquals(LocalDate.of(2028, 2, 29), leap.end)
    }

    @Test
    fun lastSnowFestivalIsTheOneThatEnded() {
        val last = SeasonalEvent.SNOW_FESTIVAL.lastOccurrenceBefore(LocalDate.of(2027, 3, 1))
        assertEquals(2026, last.year)
        val inSummer = SeasonalEvent.SNOW_FESTIVAL.lastOccurrenceBefore(LocalDate.of(2027, 8, 1))
        assertEquals(2026, inSummer.year)
        val inDecember = SeasonalEvent.SNOW_FESTIVAL.lastOccurrenceBefore(LocalDate.of(2027, 12, 5))
        assertEquals(2026, inDecember.year)
    }

    @Test
    fun newYearEventsFollowEachOther() {
        assertTrue(SeasonalEvent.NEW_YEARS_EVE.isActive(LocalDate.of(2026, 12, 31)))
        assertFalse(SeasonalEvent.NEW_YEARS_EVE.isActive(LocalDate.of(2027, 1, 1)))
        assertTrue(SeasonalEvent.FIRST_SUNRISE.isActive(LocalDate.of(2027, 1, 1)))
        assertTrue(SeasonalEvent.FIRST_SUNRISE.isActive(LocalDate.of(2027, 1, 3)))
        assertFalse(SeasonalEvent.FIRST_SUNRISE.isActive(LocalDate.of(2027, 1, 4)))
        assertNull(SeasonalEvent.FIRST_SUNRISE.occurrenceAt(LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun upcomingEventsAreSortedBySoonestStart() {
        val today = LocalDate.of(2026, 12, 1)
        assertEquals(listOf(SeasonalEvent.SNOW_FESTIVAL), SeasonalCalendar.active(today).map { it.event })

        val upcoming = SeasonalCalendar.upcoming(today)
        assertEquals(listOf(SeasonalEvent.NEW_YEARS_EVE, SeasonalEvent.FIRST_SUNRISE), upcoming.map { it.event })
        assertEquals(30, upcoming.first().daysUntilStart(today))
        assertEquals(LocalDate.of(2027, 1, 1), upcoming[1].start)
    }

    @Test
    fun nextSnowFestivalStartsNextDecember() {
        val next = SeasonalEvent.SNOW_FESTIVAL.nextOccurrenceAfter(LocalDate.of(2027, 3, 1))
        assertEquals(LocalDate.of(2027, 12, 1), next.start)
    }

    @Test
    fun findsTheNextFullMoonNight() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val today = LocalDate.of(2026, 12, 1)
        val night = assertNotNull(SeasonalCalendar.nextFullMoonNight(today, tokyo))
        assertFalse(night.date.isBefore(today))
        assertTrue(night.date.isBefore(today.plusDays(31)))
        assertEquals(night, MoonCalendar.fullMoonNightOf(night.date, tokyo))
    }
}
