package net.azisaba.vanilife.island.taketori

import kotlinx.serialization.Serializable

/** Chances of the bamboo-cutter events; see [FiveTreasuresListener]. */
@Serializable
internal data class FiveTreasuresConfiguration(
    /** Chance that bamboo broken on an island glows and spills gold. */
    val glowingBambooChance: Double = 1.0 / 250,
    /** Minimum time between two glowing bamboos for one player, so that placing and breaking bamboo is not worth it. */
    val glowingBambooCooldownSeconds: Long = 600,
    /** Chance that a glowing bamboo also holds the jeweled branch. */
    val jeweledBranchChance: Double = 0.2,
    /** Chance per natural stone block mined in the resource world. */
    val stoneBeggingBowlChance: Double = 1.0 / 4000,
    /** Chance per item taken out of a furnace, smoker or blast furnace. */
    val fireRatRobeChance: Double = 1.0 / 600,
    /** Chance per fish caught. */
    val swallowCowryChance: Double = 1.0 / 150,
)
