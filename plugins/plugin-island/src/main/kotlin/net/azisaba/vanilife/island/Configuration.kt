package net.azisaba.vanilife.island

import kotlinx.serialization.Serializable
import net.azisaba.vanilife.DatabaseConfiguration
import net.azisaba.vanilife.island.boost.DropBoostConfiguration
import net.azisaba.vanilife.island.dragon.DragonConfiguration
import net.azisaba.vanilife.island.festival.FestivalConfiguration
import net.azisaba.vanilife.island.gathering.GatheringConfiguration
import net.azisaba.vanilife.island.hunger.HungerConfiguration
import net.azisaba.vanilife.island.leveling.LevelingConfiguration
import net.azisaba.vanilife.island.seasonal.SeasonalConfiguration
import net.azisaba.vanilife.island.taketori.FiveTreasuresConfiguration
import net.azisaba.vanilife.island.wrack.WrackConfiguration

@Serializable
internal data class Configuration(
    val database: DatabaseConfiguration = DatabaseConfiguration(),
    val leveling: LevelingConfiguration = LevelingConfiguration(),
    val dropBoost: DropBoostConfiguration = DropBoostConfiguration(),
    val wrack: WrackConfiguration = WrackConfiguration(),
    val dragon: DragonConfiguration = DragonConfiguration(),
    val fiveTreasures: FiveTreasuresConfiguration = FiveTreasuresConfiguration(),
    val gathering: GatheringConfiguration = GatheringConfiguration(),
    val festival: FestivalConfiguration = FestivalConfiguration(),
    val hunger: HungerConfiguration = HungerConfiguration(),
    val seasonal: SeasonalConfiguration = SeasonalConfiguration(),
)
