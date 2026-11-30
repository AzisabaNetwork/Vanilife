package net.azisaba.vanilife.life

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoonCalendarTest {
    private val tokyo: ZoneId = ZoneId.of("Asia/Tokyo")

    @Test
    fun fullMoonsMatchPublishedTimes() {
        // Full moons of lunar eclipses and other well-known dates (UTC)
        listOf(
            "2000-01-21T04:40:00Z",
            "2022-11-08T11:02:00Z",
            "2024-09-18T02:34:00Z",
            "2025-03-14T06:55:00Z",
            "2025-09-07T18:09:00Z",
            "2025-10-07T03:48:00Z",
        ).map(Instant::parse).forEach { expected ->
            val actual = MoonCalendar.nearestFullMoon(expected)
            val error = Duration.between(expected, actual).abs()
            assertTrue(error < Duration.ofMinutes(10), "expected $expected but was $actual")
        }
    }

    @Test
    fun nearestFullMoonIsWithinHalfALunation() {
        var instant = Instant.parse("2026-01-01T00:00:00Z")
        repeat(60) {
            val fullMoon = MoonCalendar.nearestFullMoon(instant)
            assertTrue(abs(fullMoon.toEpochMilli() - instant.toEpochMilli()) <= Duration.ofHours(15 * 24L).toMillis())
            instant = instant.plus(Duration.ofDays(7))
        }
    }

    @Test
    fun eachFullMoonHasExactlyOneNight() {
        val nights = generateSequence(LocalDate.of(2026, 1, 1)) { it.plusDays(1) }
            .takeWhile { it.year == 2026 }
            .mapNotNull { MoonCalendar.fullMoonNightOf(it, tokyo) }
            .toList()

        // 2026 has 13 full moons (two in May)
        assertEquals(13, nights.size)
        nights.zipWithNext().forEach { (a, b) ->
            val days = Duration.between(a.date.atStartOfDay(), b.date.atStartOfDay()).toDays()
            assertTrue(days in 29..30, "${a.date} -> ${b.date}")
        }
    }

    @Test
    fun fullMoonNightIsTheNightClosestToTheFullMoon() {
        // 2024-09-18 02:34 UTC is 11:34 in Tokyo: the night of the 17th
        assertNotNull(MoonCalendar.fullMoonNightOf(LocalDate.of(2024, 9, 17), tokyo))
        assertNull(MoonCalendar.fullMoonNightOf(LocalDate.of(2024, 9, 18), tokyo))
        // 2025-10-07 03:48 UTC is 12:48 in Tokyo: the night of the 7th
        assertNull(MoonCalendar.fullMoonNightOf(LocalDate.of(2025, 10, 6), tokyo))
        assertNotNull(MoonCalendar.fullMoonNightOf(LocalDate.of(2025, 10, 7), tokyo))
    }

    @Test
    fun currentNightOnlyDuringMoonViewingHours() {
        fun at(text: String) = MoonCalendar.currentFullMoonNight(ZonedDateTime.of(LocalDateTime.parse(text), tokyo))

        assertNull(at("2024-09-17T17:59"))
        assertEquals(LocalDate.of(2024, 9, 17), at("2024-09-17T18:00")?.date)
        assertEquals(LocalDate.of(2024, 9, 17), at("2024-09-17T23:30")?.date)
        assertEquals(LocalDate.of(2024, 9, 17), at("2024-09-18T04:59")?.date)
        assertNull(at("2024-09-18T05:00"))
        assertNull(at("2024-09-18T20:00"))
    }

    @Test
    fun harvestMoonIsTheFullMoonClosestToTheAutumnEquinox() {
        assertTrue(MoonCalendar.isHarvestMoon(LocalDate.of(2024, 9, 17), tokyo))
        assertTrue(MoonCalendar.isHarvestMoon(LocalDate.of(2025, 10, 7), tokyo))
        assertFalse(MoonCalendar.isHarvestMoon(LocalDate.of(2025, 9, 7), tokyo))

        val harvestMoons2026 = generateSequence(LocalDate.of(2026, 1, 1)) { it.plusDays(1) }
            .takeWhile { it.year == 2026 }
            .mapNotNull { MoonCalendar.fullMoonNightOf(it, tokyo) }
            .filter { it.harvestMoon }
            .toList()
        assertEquals(listOf(LocalDate.of(2026, 9, 26)), harvestMoons2026.map { it.date })
    }
}
