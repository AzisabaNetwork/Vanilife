package net.azisaba.vanilife.island.seasonal

import kotlinx.serialization.Serializable

/** Settings of the seasonal events ([net.azisaba.vanilife.life.SeasonalEvent]); the dates themselves are fixed. */
@Serializable
internal data class SeasonalConfiguration(
    val snow: SnowConfiguration = SnowConfiguration(),
    val contest: ContestConfiguration = ContestConfiguration(),
    val newYear: NewYearConfiguration = NewYearConfiguration(),
)

@Serializable
internal data class SnowConfiguration(
    // Whether snow piles up around players on islands during the snow festival and melts in March
    val snowfall: Boolean = true,
    // Seconds between two snowfalls (or thaws) around each player
    val intervalSeconds: Int = 2,
    // Columns tried around each player per snowfall
    val columnsPerFall: Int = 4,
    // Blocks around the player where snow falls
    val radius: Int = 24,
    // Snow layers never pile higher than this (1-7)
    val maxLayers: Int = 2,
    // Snowflakes around players on islands, which only that player sees
    val particles: Boolean = true,
)

@Serializable
internal data class ContestConfiguration(
    // Score given to the top islands of the snow sculpture contest, first place first
    val prizeScores: List<Double> = listOf(3000.0, 2000.0, 1000.0),
    // Score given to every other island that got at least one vote
    val participationScore: Double = 300.0,
    // How many islands the contest dialog lists
    val listedEntries: Int = 20,
)

@Serializable
internal data class NewYearConfiguration(
    // Seconds counted down in titles before midnight on New Year's Eve
    val countdownSeconds: Int = 10,
    // Fireworks around every online player at midnight
    val fireworks: Boolean = true,
    // Seconds a player must look at the rising sun from an island
    val sunriseGazeSeconds: Int = 5,
)
