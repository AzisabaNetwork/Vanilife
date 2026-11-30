package net.azisaba.vanilife.island

import net.azisaba.exposed.component
import net.kyori.adventure.text.Component
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.between
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.java.javaUUID
import java.util.*

object IslandsTable : LongIdTable("islands", "position") {
    val owner: Column<UUID> = javaUUID("owner").uniqueIndex()

    val level: Column<Int> = integer("level").default(Island.MIN_LEVEL).check { it.between(Island.MIN_LEVEL, Island.MAX_LEVEL) }

    val score: Column<Double> = double("score").default(0.0)

    // Stars earned after reaching the max level; see LevelDataAccessor.addStars
    val stars: Column<Int> = integer("stars").default(0)

    // Total likes received; see likes/LikeAccessor
    val likes: Column<Int> = integer("likes").default(0)

    // Whether the owner found all five impossible treasures; see taketori/FiveTreasures
    val fiveTreasures: Column<Boolean> = bool("five_treasures").default(false)

    // A SQL DEFAULT would be rendered as the JSON string "Untitled", which PostgreSQL parses as a column reference
    val displayName: Column<Component> = component("display_name").clientDefault { Component.text("Untitled") }

    val spawnOffsetX: Column<Double> = double("spawn_offset_x").default(0.0)

    val spawnOffsetY: Column<Double> = double("spawn_offset_y").default(0.0)

    val spawnOffsetZ: Column<Double> = double("spawn_offset_z").default(0.0)

    val spawnYaw: Column<Float> = float("spawn_yaw").default(90f)

    val spawnPitch: Column<Float> = float("spawn_pitch").default(0f)

    val skyRainLevel: Column<Float> = float("sky_rain_level").default(0f)

    val skyThunderLevel: Column<Float> = float("sky_thunder_level").default(0f)

    // Dragon-Island (see dragon/DragonAccessor)
    val dragonInstalled: Column<Boolean> = bool("dragon_installed").default(false)

    val dragonPresetAir: Column<String?> = varchar("dragon_preset_air", 64).nullable()

    val dragonPresetWater: Column<String?> = varchar("dragon_preset_water", 64).nullable()

    val dragonLegacyExists: Column<Boolean> = bool("dragon_legacy_exists").default(false)

    val dragonLegacyBoostCredit: Column<Int> = integer("dragon_legacy_boost_credit").default(0)

    val dragonLegacyLastPresetAir: Column<String?> = varchar("dragon_legacy_last_preset_air", 64).nullable()
}
