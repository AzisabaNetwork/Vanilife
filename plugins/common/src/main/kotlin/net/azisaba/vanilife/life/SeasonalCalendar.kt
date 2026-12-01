package net.azisaba.vanilife.life

import java.time.LocalDate
import java.time.Month
import java.time.MonthDay
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Seasonal events that open and close by themselves on real-world dates, every year.
 *
 * Each event runs from [start] to [end] (both inclusive) in the server's time zone. An event whose [end] comes before
 * its [start] in the calendar runs over the new year, e.g. the snow festival from December into February.
 */
enum class SeasonalEvent(val start: MonthDay, val end: MonthDay) {
    /** Snow piles up on the islands and players enter snow sculptures, voted for with likes. */
    SNOW_FESTIVAL(MonthDay.of(Month.DECEMBER, 1), MonthDay.of(Month.FEBRUARY, 29)),

    /** New Year's Eve, ending with a countdown at midnight. */
    NEW_YEARS_EVE(MonthDay.of(Month.DECEMBER, 31), MonthDay.of(Month.DECEMBER, 31)),

    /** The first sunrise of the year: watching an in-game sunrise from an island brings the album of last year. */
    FIRST_SUNRISE(MonthDay.of(Month.JANUARY, 1), MonthDay.of(Month.JANUARY, 3)),
    ;

    val translationKey: String = "seasonal_event.vanilife.${name.lowercase()}"

    private val wrapsAround: Boolean = end.isBefore(start)

    fun isActive(date: LocalDate): Boolean {
        val day = MonthDay.from(date)
        return if (wrapsAround) !day.isBefore(start) || !day.isAfter(end) else !day.isBefore(start) && !day.isAfter(end)
    }

    /** The run of this event that includes [date], or null if it is not running then. */
    fun occurrenceAt(date: LocalDate): Occurrence? {
        if (!isActive(date)) return null
        val startYear = if (wrapsAround && MonthDay.from(date).isBefore(start)) date.year - 1 else date.year
        return occurrenceStartingIn(startYear)
    }

    /** The next run of this event that starts after [date]. */
    fun nextOccurrenceAfter(date: LocalDate): Occurrence {
        val thisYear = occurrenceStartingIn(date.year)
        return if (thisYear.start.isAfter(date)) thisYear else occurrenceStartingIn(date.year + 1)
    }

    /** The most recent run of this event that ended before [date]. */
    fun lastOccurrenceBefore(date: LocalDate): Occurrence {
        var year = date.year
        while (true) {
            val occurrence = occurrenceStartingIn(year)
            if (occurrence.end.isBefore(date)) return occurrence
            year--
        }
    }

    /** The run of this event that starts in [year]; February 29 becomes February 28 in common years. */
    fun occurrenceStartingIn(year: Int): Occurrence {
        val endYear = if (wrapsAround) year + 1 else year
        return Occurrence(this, start.atYear(year), end.atYear(endYear))
    }

    /** One run of a seasonal event, from [start] to [end] (both inclusive). */
    data class Occurrence(val event: SeasonalEvent, val start: LocalDate, val end: LocalDate) {
        /** The year the run starts in, which names it: the snow festival from December 2026 is the 2026 one. */
        val year: Int get() = start.year

        fun daysUntilStart(today: LocalDate): Long = ChronoUnit.DAYS.between(today, start)

        fun daysLeft(today: LocalDate): Long = ChronoUnit.DAYS.between(today, end)
    }
}

/** What the seasonal calendar shows on a given day: running events and those coming next. */
object SeasonalCalendar {
    /** Events running on [date]. */
    fun active(date: LocalDate): List<SeasonalEvent.Occurrence> = SeasonalEvent.entries.mapNotNull { it.occurrenceAt(date) }

    /** Events that are not running on [date], by their next start, soonest first. */
    fun upcoming(date: LocalDate): List<SeasonalEvent.Occurrence> = SeasonalEvent.entries
        .filter { !it.isActive(date) }
        .map { it.nextOccurrenceAfter(date) }
        .sortedBy { it.start }

    /** The evening of the next full-moon night on or after [date], within [searchDays] days. */
    fun nextFullMoonNight(date: LocalDate, zone: ZoneId, searchDays: Int = 32): MoonCalendar.FullMoonNight? =
        (0 until searchDays).asSequence()
            .map { date.plusDays(it.toLong()) }
            .firstNotNullOfOrNull { MoonCalendar.fullMoonNightOf(it, zone) }
}
