package net.azisaba.vanilife.island.leveling

import kotlinx.serialization.Serializable
import net.azisaba.serialization.IntProvider
import net.azisaba.vanilife.ItemStackProvider
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.leveling.requirements.LevelUpRequirement
import net.azisaba.vanilife.island.leveling.requirements.LevelUpRequirementProvider
import net.kyori.adventure.key.Key
import kotlin.time.Duration

@Serializable
internal data class LevelingConfiguration(
    val levelUpCheckIntervalTicks: Long = 20L * 60,
    // Grows from 150 score for Lv2 to 6000 for Lv50: about an hour or two of play to Lv10, tens of hours to Lv50
    val levelUpRequirements: LevelUpRequirementProvider = LevelUpRequirementProvider.EaseIn(
        min = LevelUpRequirement(minScore = 150.0, minVisitors = 0, minTotalStayTime = Duration.ZERO),
        max = LevelUpRequirement(minScore = 6000.0, minVisitors = 0, minTotalStayTime = Duration.ZERO),
        exponent = 2.0,
    ),
    val stars: StarConfiguration = StarConfiguration(),
)

/**
 * Stars keep the island growing after the max level: every [scorePerStar] score earned at the max level becomes a
 * star, and each new star sends a treasure wrack with one of [rewards] to the island.
 */
@Serializable
internal data class StarConfiguration(
    // The same as the last level up, so a star feels like one more level
    val scorePerStar: Double = 6000.0,
    // At most this many treasure wracks per check, e.g. for islands that kept score from before stars existed
    val maxRewardsAtOnce: Int = 3,
    val rewards: List<ItemStackProvider> = listOf(
        reward("minecraft", "diamond", 2, 4),
        reward("minecraft", "emerald", 8, 16),
        reward("minecraft", "experience_bottle", 8, 16),
        reward("minecraft", "golden_apple", 2, 3),
        reward("minecraft", "ender_pearl", 4, 8),
        reward("minecraft", "netherite_scrap", 1, 1),
        reward(Vanilife.NAMESPACE, "travel_ticket", 2, 3),
    ),
) {
    init {
        require(scorePerStar > 0) { "scorePerStar must be > 0, but was $scorePerStar" }
        require(maxRewardsAtOnce >= 0) { "maxRewardsAtOnce must be >= 0, but was $maxRewardsAtOnce" }
    }
}

private fun reward(namespace: String, name: String, min: Int, max: Int): ItemStackProvider = ItemStackProvider(
    id = Key.key(namespace, name),
    count = if (min == max) IntProvider.Constant(min) else IntProvider.Uniform(min, max),
)
