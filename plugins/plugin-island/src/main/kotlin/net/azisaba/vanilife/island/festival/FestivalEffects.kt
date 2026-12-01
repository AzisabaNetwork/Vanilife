package net.azisaba.vanilife.island.festival

/**
 * What the island festival changes for everyone while it is on. [IslandFestival] sets these every second;
 * outside the festival they are all 1.
 */
object FestivalEffects {
    /** Multiplier on every island score gain. */
    @Volatile
    var scoreMultiplier: Double = 1.0
        internal set

    /** Multiplier on the time between wracks; below 1, wracks drift in more often. */
    @Volatile
    var wrackIntervalMultiplier: Double = 1.0
        internal set

    internal fun apply(active: Boolean, config: FestivalConfiguration) {
        scoreMultiplier = if (active) config.scoreMultiplier.coerceAtLeast(1.0) else 1.0
        wrackIntervalMultiplier = if (active) config.wrackIntervalMultiplier.coerceIn(0.05, 1.0) else 1.0
    }
}
