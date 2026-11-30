package net.azisaba.vanilife.island.leveling

import kotlinx.serialization.Serializable
import net.azisaba.vanilife.island.leveling.requirements.LevelUpRequirement
import net.azisaba.vanilife.island.leveling.requirements.LevelUpRequirementProvider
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
)
