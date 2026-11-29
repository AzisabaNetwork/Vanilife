package net.azisaba.vanilife.island.dragon

import com.github.shynixn.mccoroutine.folia.launch
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.event.DragonBuffQueryEvent
import net.azisaba.vanilife.event.DragonCustomizationChangedEvent
import net.azisaba.vanilife.event.DragonInstalledEvent
import net.azisaba.vanilife.event.DragonRemovedEvent
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandsTable
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.world.IslandsWorld
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.Color
import org.bukkit.Particle
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.bukkit.potion.PotionEffect
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.Instant
import java.util.UUID
import java.util.logging.Level
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.random.Random

internal class DragonService(
    private val plugin: Plugin,
    private val cacheMap: IslandCacheMap,
    private val database: Database,
    private val config: ConfigurationHolder<DragonConfiguration>,
) {
    enum class Field(val translationKey: String) {
        AIR(DragonTranslations.COMMAND_FIELD_AIR),
        WATER(DragonTranslations.COMMAND_FIELD_WATER),
    }

    val presets: Map<String, String>
        get() = config.value().customPresets

    fun islandId(island: Island): String = island.position.toLong().toString()

    suspend fun install(island: Island, actor: String): Boolean {
        if (island.dragonInstalled) return false
        island.dragonInstalled(true)

        DragonInstalledEvent(islandId(island), island.owner, Instant.now()).callEvent()
        plugin.logger.info("[Dragon] Dragon installed on island ${islandId(island)} (owner ${island.owner}) by $actor")

        val ownerName = Bukkit.getOfflinePlayer(island.owner).name ?: island.owner.toString()
        island.sendMessage(Component.translatable(DragonTranslations.DRAGON_INSTALLED, NamedTextColor.LIGHT_PURPLE, Component.text(ownerName)))
        return true
    }

    suspend fun revoke(island: Island, reason: String, actor: String): Boolean {
        if (!island.dragonInstalled) return false
        island.dragonInstalled(false)

        DragonRemovedEvent(islandId(island), reason, Instant.now()).callEvent()
        plugin.logger.info("[Dragon] Dragon removed from island ${islandId(island)} ($reason) by $actor")
        return true
    }

    suspend fun setPreset(island: Island, field: Field, preset: String, changedBy: UUID) {
        when (field) {
            Field.AIR -> island.dragonPresetAir(preset)
            Field.WATER -> island.dragonPresetWater(preset)
        }
        DragonCustomizationChangedEvent(islandId(island), changedBy, field.name.lowercase(), preset).callEvent()
        plugin.logger.info("[Dragon] Island ${islandId(island)}: ${field.name.lowercase()}=$preset by $changedBy")
    }

    /**
     * Consumes the legacy ticket: restores the last air color and, while boost credit remains, grants the dragon
     * buffs to [player] for a while.
     */
    suspend fun redeemLegacy(island: Island, player: Player?): Boolean {
        if (!island.dragonLegacyExists) return false

        val credit = island.dragonLegacyBoostCredit
        island.dragonLegacyLastPresetAir?.let { island.dragonPresetAir(it) }
        island.dragonLegacy(exists = false, boostCredit = (credit - 1).coerceAtLeast(0), lastPresetAir = null)
        plugin.logger.info("[Dragon] Legacy redeemed on island ${islandId(island)} by ${player?.name ?: "console"}")

        if (player != null) {
            player.sendMessage(Component.translatable(DragonTranslations.DRAGON_LEGACY_REDEEMED, NamedTextColor.LIGHT_PURPLE, Component.text(player.name)))
            if (credit > 0) {
                val seconds = config.value().legacy.boostDurationSeconds.coerceAtLeast(1L)
                grantBuffs(island, player, (seconds * 20).toInt())
                player.sendMessage(Component.translatable(DragonTranslations.DRAGON_LEGACY_BOOST, NamedTextColor.GOLD, Component.text(seconds / 60)))
            }
        }
        return true
    }

    /** Called every tick for islands with players on them. */
    fun tick(island: Island, time: Long) {
        if (!island.dragonInstalled) return

        val intervalTicks = config.value().buff.tickIntervalSeconds.coerceAtLeast(1L) * 20L
        if (time % intervalTicks == 0L) {
            // Slightly longer than the interval so the effect never flickers off between refreshes
            val duration = (intervalTicks + 100L).toInt()
            buffTargets(island).forEach { grantBuffs(island, it, duration) }
        }

        if (time % PARTICLE_INTERVAL_TICKS == 0L) {
            spawnPresetParticles(island)
        }
    }

    private fun buffTargets(island: Island): List<Player> = IslandPlayerMap.collect(island)
        .mapNotNull(Bukkit::getPlayer)
        .filter { config.value().applyToVisitors || it.uniqueId == island.owner }

    private fun grantBuffs(island: Island, player: Player, durationTicks: Int) {
        val islandId = islandId(island)
        // Potion effects and the (synchronous) query event must run on the player's own thread
        player.scheduler.run(plugin, {
            val event = DragonBuffQueryEvent(islandId, player)
            event.callEvent()
            // Same effect type: the strongest amplifier wins; different types stack
            event.accumulator
                .groupBy { it.type }
                .mapNotNull { (_, buffs) -> buffs.maxByOrNull { it.amplifier } }
                .forEach { buff ->
                    player.addPotionEffect(PotionEffect(buff.type, durationTicks, buff.amplifier, true, false, true))
                }
        }, null)
    }

    private fun spawnPresetParticles(island: Island) {
        val air = island.dragonPresetAir?.let(::colorOf)
        val water = island.dragonPresetWater?.let(::colorOf)
        if (air == null && water == null) return

        for (player in IslandPlayerMap.collect(island).mapNotNull(Bukkit::getPlayer)) {
            player.scheduler.run(plugin, {
                val origin = player.location
                if (air != null) {
                    repeat(4) {
                        player.spawnParticle(
                            Particle.DUST,
                            origin.x + Random.nextDouble(-8.0, 8.0),
                            origin.y + Random.nextDouble(1.0, 6.0),
                            origin.z + Random.nextDouble(-8.0, 8.0),
                            1, 0.0, 0.0, 0.0, 0.0,
                            Particle.DustOptions(air, 1.2f),
                        )
                    }
                }
                if (water != null) {
                    repeat(4) {
                        player.spawnParticle(
                            Particle.DUST,
                            origin.x + Random.nextDouble(-10.0, 10.0),
                            IslandsWorld.SEA_LEVEL + 0.1,
                            origin.z + Random.nextDouble(-10.0, 10.0),
                            1, 0.0, 0.0, 0.0, 0.0,
                            Particle.DustOptions(water, 1.5f),
                        )
                    }
                }
            }, null)
        }
    }

    private fun colorOf(preset: String): Color? = presets[preset]
        ?.removePrefix("#")
        ?.toIntOrNull(16)
        ?.let(Color::fromRGB)

    /**
     * Resets every dragon island once per season, at the first start of a new season (the same moment the
     * resource world is regenerated): colors are cleared and, if enabled, a legacy ticket is granted.
     */
    fun resetIfSeasonChanged() {
        val marker = plugin.dataFolder.toPath().resolve("dragon-season.txt")
        val current = Season.currentResourceWorldPath()
        val previous = if (marker.exists()) marker.readText().trim() else null

        if (previous == current) return
        if (previous == null) {
            // First start with this feature: nothing to reset yet
            marker.parent?.toFile()?.mkdirs()
            marker.writeText(current)
            return
        }

        plugin.launch {
            try {
                val reset = resetAll()
                marker.writeText(current)
                plugin.logger.info("[Dragon] Season changed ($previous -> $current): reset ${reset.size} dragon island(s)")
                for ((position, owner) in reset) {
                    DragonRemovedEvent(position.toString(), "season_reset", Instant.now()).callEvent()
                    if (config.value().legacy.enabled) {
                        Bukkit.getPlayer(owner)?.sendMessage(
                            Component.translatable(DragonTranslations.DRAGON_LEGACY_RECEIVED, NamedTextColor.LIGHT_PURPLE)
                        )
                    }
                }
                // Refresh islands that were already loaded
                cacheMap.forEach { it.bootstrapDragonData() }
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "[Dragon] Failed to reset dragon islands for the new season", e)
            }
        }
    }

    private suspend fun resetAll(): List<Pair<Long, UUID>> = suspendTransaction(database) {
        val legacyEnabled = config.value().legacy.enabled
        val installed = IslandsTable.select(IslandsTable.id, IslandsTable.owner, IslandsTable.dragonPresetAir)
            .where { IslandsTable.dragonInstalled eq true }
            .map { Triple(it[IslandsTable.id].value, it[IslandsTable.owner], it[IslandsTable.dragonPresetAir]) }

        for ((position, _, lastAir) in installed) {
            IslandsTable.update(where = { IslandsTable.id eq position }) {
                it[IslandsTable.dragonInstalled] = false
                if (legacyEnabled) {
                    it[IslandsTable.dragonLegacyExists] = true
                    it[IslandsTable.dragonLegacyBoostCredit] = 1
                    it[IslandsTable.dragonLegacyLastPresetAir] = lastAir
                }
            }
        }

        // Colors belong to the season they were chosen in
        IslandsTable.update {
            it[IslandsTable.dragonPresetAir] = null
            it[IslandsTable.dragonPresetWater] = null
        }

        installed.map { (position, owner, _) -> position to owner }
    }

    private companion object {
        const val PARTICLE_INTERVAL_TICKS: Long = 10L
    }
}
