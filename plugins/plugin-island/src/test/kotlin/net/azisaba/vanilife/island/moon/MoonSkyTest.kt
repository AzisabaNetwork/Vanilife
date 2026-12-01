package net.azisaba.vanilife.island.moon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MoonSkyTest {
    @Test
    fun moonIsOverheadAtMidnightAndBelowAtNoon() {
        val midnight = MoonSky.moonDirection(18000)
        assertEquals(1.0, midnight.y, 1e-9)
        assertEquals(-1.0, MoonSky.moonDirection(6000).y, 1e-9)
    }

    @Test
    fun moonRisesInTheEastAndSetsInTheWest() {
        val evening = MoonSky.moonDirection(14000)
        assertTrue(evening.x > 0 && evening.y > 0, "evening moon $evening")
        val morning = MoonSky.moonDirection(22000)
        assertTrue(morning.x < 0 && morning.y > 0, "morning moon $morning")
    }

    @Test
    fun moonIsUpOnlyAtNight() {
        assertFalse(MoonSky.isMoonUp(6000, 15.0))
        assertFalse(MoonSky.isMoonUp(12000, 15.0))
        assertTrue(MoonSky.isMoonUp(18000, 15.0))
        assertTrue(MoonSky.isMoonUp(30000 + 12000, 15.0))
    }

    @Test
    fun angleToMoonMeasuresLookDirection() {
        assertEquals(0.0, MoonSky.angleToMoon(18000, 0.0, 1.0, 0.0), 1e-6)
        assertEquals(90.0, MoonSky.angleToMoon(18000, 1.0, 0.0, 0.0), 1e-6)
        assertEquals(180.0, MoonSky.angleToMoon(18000, 0.0, 0.0, 0.0))
    }

    @Test
    fun sunRisesInTheEastInTheMorning() {
        val dawn = 23500L
        assertTrue(MoonSky.isSunInEast(dawn))
        assertTrue(MoonSky.sunElevationDegrees(dawn) in -10.0..15.0, "dawn sun ${MoonSky.sunElevationDegrees(dawn)}")
        assertEquals(90.0, MoonSky.sunElevationDegrees(6000), 1e-6)
        assertFalse(MoonSky.isSunInEast(12000))
        assertTrue(MoonSky.angleToSun(dawn, 1.0, 0.0, 0.0) < 15.0)
        assertEquals(180.0, MoonSky.angleToSun(dawn, 0.0, 0.0, 0.0))
    }
}
