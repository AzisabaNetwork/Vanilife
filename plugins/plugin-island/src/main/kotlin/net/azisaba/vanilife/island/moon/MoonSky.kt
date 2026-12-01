package net.azisaba.vanilife.island.moon

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** Where the in-game moon is in the sky, following the vanilla overworld sun and moon path. */
internal object MoonSky {
    private const val TICKS_PER_DAY: Double = 24000.0

    /** The vanilla celestial angle (0 = noon, 0.5 = midnight) in turns, including its smoothing around dawn and dusk. */
    fun celestialAngle(dayTime: Long): Double {
        val progress = Math.floorMod(dayTime, TICKS_PER_DAY.toLong()) / TICKS_PER_DAY - 0.25
        val fraction = progress - floor(progress)
        val smoothed = 0.5 - cos(fraction * PI) / 2.0
        return (fraction * 2.0 + smoothed) / 3.0
    }

    /** Unit vector toward the moon; the moon rises in the east (+X) and sets in the west (-X). */
    fun moonDirection(dayTime: Long): Vec {
        val angle = celestialAngle(dayTime) * 2.0 * PI
        return Vec(sin(angle), -cos(angle), 0.0)
    }

    /** Whether the moon is at least [minElevationDegrees] above the horizon. */
    fun isMoonUp(dayTime: Long, minElevationDegrees: Double): Boolean =
        moonDirection(dayTime).y >= sin(Math.toRadians(minElevationDegrees))

    /** Angle in degrees between the look direction ([x], [y], [z]) and the moon. */
    fun angleToMoon(dayTime: Long, x: Double, y: Double, z: Double): Double {
        val length = sqrt(x * x + y * y + z * z)
        if (length == 0.0) return 180.0
        val moon = moonDirection(dayTime)
        val dot = (moon.x * x + moon.y * y + moon.z * z) / length
        return Math.toDegrees(acos(dot.coerceIn(-1.0, 1.0)))
    }

    /** Elevation of the sun above the horizon in degrees; the sun is always opposite the moon. */
    fun sunElevationDegrees(dayTime: Long): Double = Math.toDegrees(asin((-moonDirection(dayTime).y).coerceIn(-1.0, 1.0)))

    /** Whether the sun is in the eastern half of the sky (+X), i.e. it is morning. */
    fun isSunInEast(dayTime: Long): Boolean = -moonDirection(dayTime).x > 0.0

    /** Angle in degrees between the look direction ([x], [y], [z]) and the sun. */
    fun angleToSun(dayTime: Long, x: Double, y: Double, z: Double): Double =
        if (x == 0.0 && y == 0.0 && z == 0.0) 180.0 else 180.0 - angleToMoon(dayTime, x, y, z)

    data class Vec(val x: Double, val y: Double, val z: Double)
}
