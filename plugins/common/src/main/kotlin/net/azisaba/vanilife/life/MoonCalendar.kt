package net.azisaba.vanilife.life

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Real-world full moons, used for moon-viewing nights.
 *
 * Full moon times follow Jean Meeus, "Astronomical Algorithms" (2nd ed.), chapter 49, without the planetary
 * corrections and the TT-UT difference, which keeps them within a few minutes of the published times.
 *
 * A full-moon night is the night (evening of a date to the next morning) whose midnight is closest to the full moon,
 * so each full moon gets exactly one night. Moon-viewing runs from [NIGHT_START] to [NIGHT_END] the next morning.
 */
object MoonCalendar {
    /** Moon-viewing starts at this local time on the evening of a full-moon night. */
    val NIGHT_START: LocalTime = LocalTime.of(18, 0)

    /** Moon-viewing ends at this local time on the morning after a full-moon night. */
    val NIGHT_END: LocalTime = LocalTime.of(5, 0)

    private const val SYNODIC_MONTH: Double = 29.530588861
    private const val FIRST_NEW_MOON_JDE: Double = 2451550.09766
    private const val UNIX_EPOCH_JD: Double = 2440587.5
    private const val MILLIS_PER_DAY: Double = 86_400_000.0

    /** A full-moon night, identified by the date of its evening. */
    data class FullMoonNight(val date: LocalDate, val fullMoon: Instant, val harvestMoon: Boolean)

    /** Returns the full moon of lunation [lunation], counted from the new moon of 6 January 2000. */
    fun fullMoon(lunation: Long): Instant {
        val k = lunation + 0.5
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val jde = FIRST_NEW_MOON_JDE + SYNODIC_MONTH * k + 0.00015437 * t2 - 0.000000150 * t3 + 0.00000000073 * t4
        val e = 1 - 0.002516 * t - 0.0000074 * t2
        val m = Math.toRadians(2.5534 + 29.10535670 * k - 0.0000014 * t2 - 0.00000011 * t3)
        val mp = Math.toRadians(201.5643 + 385.81693528 * k + 0.0107582 * t2 + 0.00001238 * t3 - 0.000000058 * t4)
        val f = Math.toRadians(160.7108 + 390.67050284 * k - 0.0016118 * t2 - 0.00000227 * t3 + 0.000000011 * t4)
        val omega = Math.toRadians(124.7746 - 1.56375588 * k + 0.0020672 * t2 + 0.00000215 * t3)

        val correction = -0.40614 * sin(mp) +
            0.17302 * e * sin(m) +
            0.01614 * sin(2 * mp) +
            0.01043 * sin(2 * f) +
            0.00734 * e * sin(mp - m) -
            0.00515 * e * sin(mp + m) +
            0.00209 * e * e * sin(2 * m) -
            0.00111 * sin(mp - 2 * f) -
            0.00057 * sin(mp + 2 * f) +
            0.00056 * e * sin(2 * mp + m) -
            0.00042 * sin(3 * mp) +
            0.00042 * e * sin(m + 2 * f) +
            0.00038 * e * sin(m - 2 * f) -
            0.00024 * e * sin(2 * mp - m) -
            0.00017 * sin(omega) -
            0.00007 * sin(mp + 2 * m) +
            0.00004 * sin(2 * mp - 2 * f) +
            0.00004 * sin(3 * m) +
            0.00003 * sin(mp + m - 2 * f) +
            0.00003 * sin(2 * mp + 2 * f) -
            0.00003 * sin(mp + m + 2 * f) +
            0.00003 * sin(mp - m + 2 * f) -
            0.00002 * sin(mp - m - 2 * f) -
            0.00002 * sin(3 * mp + m) +
            0.00002 * sin(4 * mp)

        return Instant.ofEpochMilli(((jde + correction - UNIX_EPOCH_JD) * MILLIS_PER_DAY).roundToLong())
    }

    /** Returns the full moon closest to [instant]. */
    fun nearestFullMoon(instant: Instant): Instant {
        val jd = instant.toEpochMilli() / MILLIS_PER_DAY + UNIX_EPOCH_JD
        val estimate = floor((jd - FIRST_NEW_MOON_JDE) / SYNODIC_MONTH - 0.5).toLong()
        return (estimate - 1..estimate + 1)
            .map(::fullMoon)
            .minBy { abs(it.toEpochMilli() - instant.toEpochMilli()) }
    }

    /**
     * Returns the full-moon night whose evening is on [date], or null when the full moon is not closest to the
     * midnight after that evening.
     */
    fun fullMoonNightOf(date: LocalDate, zone: ZoneId): FullMoonNight? {
        val midnight = date.plusDays(1).atStartOfDay(zone).toInstant()
        val fullMoon = nearestFullMoon(midnight)
        if (nightDateOfFullMoon(fullMoon, zone) != date) return null
        return FullMoonNight(date, fullMoon, harvestMoon = isHarvestMoon(date, zone))
    }

    /** Returns the full-moon night in progress at [now], or null outside of moon-viewing hours on a full-moon night. */
    fun currentFullMoonNight(now: ZonedDateTime): FullMoonNight? {
        val time = now.toLocalTime()
        val date = when {
            time >= NIGHT_START -> now.toLocalDate()
            time < NIGHT_END -> now.toLocalDate().minusDays(1)
            else -> return null
        }
        return fullMoonNightOf(date, now.zone)
    }

    /**
     * Whether the full-moon night on [date] is the harvest moon of its year: the one closest to the autumn equinox,
     * which is about when the traditional mid-autumn moon is viewed.
     */
    fun isHarvestMoon(date: LocalDate, zone: ZoneId): Boolean {
        val equinox = LocalDate.of(date.year, Month.SEPTEMBER, HARVEST_MOON_REFERENCE_DAY)
        val fullMoon = nearestFullMoon(equinox.plusDays(1).atStartOfDay(zone).toInstant())
        return nightDateOfFullMoon(fullMoon, zone) == date
    }

    /** The evening date of the night whose midnight is closest to [fullMoon]. */
    private fun nightDateOfFullMoon(fullMoon: Instant, zone: ZoneId): LocalDate {
        val local = fullMoon.atZone(zone)
        return if (local.hour < 12) local.toLocalDate().minusDays(1) else local.toLocalDate()
    }

    private const val HARVEST_MOON_REFERENCE_DAY: Int = 23
}
