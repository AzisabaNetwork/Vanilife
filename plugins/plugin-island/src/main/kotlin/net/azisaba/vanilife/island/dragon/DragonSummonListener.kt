package net.azisaba.vanilife.island.dragon

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.testing.TestCommand
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.world.IslandPosition
import net.azisaba.vanilife.world.IslandsWorld
import net.kyori.adventure.key.Key
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.entity.EnderCrystal
import org.bukkit.entity.EnderDragon
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.entity.EntityPlaceEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Level

/**
 * Summoning the Ender Dragon on an island.
 *
 * The resource world's End layer is not a real End dimension, so no dragon fight ever starts there. Instead,
 * placing [DragonConfiguration.Summon.crystals] end crystals close together on your own island summons a dragon above
 * them. It circles that spot (see [DragonPathNodes]) and defeating it makes the island a dragon island through the
 * usual [DragonKillListener], wherever the final blow lands. Dragons never break blocks on the islands world.
 */
internal class DragonSummonListener(
    private val plugin: Plugin,
    private val cacheMap: IslandCacheMap,
    private val config: ConfigurationHolder<DragonConfiguration>,
) : Listener {
    /** Islands with a summoned dragon currently loaded, so each island fights one dragon at a time. */
    private val activeIslands: MutableSet<IslandPosition> = ConcurrentHashMap.newKeySet()

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onEntityPlace(event: EntityPlaceEvent) {
        val crystal = event.entity as? EnderCrystal ?: return
        val player = event.player ?: return
        val settings = config.value().summon
        if (!settings.enabled || crystal.world !is IslandsWorld) return

        val position = islandAt(crystal.location) ?: return
        if (!maySummon(player, position)) return

        // The crystal is only in the world once the event is over
        crystal.scheduler.runDelayed(plugin, { checkSummon(player, crystal, position, settings) }, null, 1L)
    }

    private fun checkSummon(player: Player, placed: EnderCrystal, position: IslandPosition, settings: DragonConfiguration.Summon) {
        if (!placed.isValid) return
        val required = settings.crystals.coerceAtLeast(1)
        val crystals = (listOf(placed) + placed.getNearbyEntities(settings.radius, settings.radius, settings.radius).filterIsInstance<EnderCrystal>())
            .filter { islandAt(it.location) == position }
            .sortedBy { it.location.distanceSquared(placed.location) }
            .take(required)

        if (crystals.size < required) {
            player.sendActionBar(
                Component.translatable(
                    DragonTranslations.DRAGON_SUMMON_PROGRESS,
                    NamedTextColor.LIGHT_PURPLE,
                    Component.text(crystals.size),
                    Component.text(required),
                )
            )
            return
        }
        if (!activeIslands.add(position)) {
            player.sendActionBar(Component.translatable(DragonTranslations.DRAGON_SUMMON_ALREADY, NamedTextColor.RED))
            return
        }

        val world = placed.world
        val centerX = crystals.sumOf { it.location.x } / crystals.size
        val centerZ = crystals.sumOf { it.location.z } / crystals.size
        val centerY = crystals.maxOf { it.location.y }
        crystals.forEach { crystal ->
            world.spawnParticle(Particle.EXPLOSION, crystal.location, 1)
            crystal.remove()
        }

        val center = Location(world, centerX, centerY, centerZ)
        try {
            world.spawn(center.clone().add(0.0, SPAWN_HEIGHT, 0.0), EnderDragon::class.java) { dragon ->
                val container = dragon.persistentDataContainer
                container.set(SUMMONED_ISLAND_KEY, PersistentDataType.LONG, position.toLong())
                container.set(CENTER_KEY, PersistentDataType.INTEGER_ARRAY, intArrayOf(center.blockX, center.blockY, center.blockZ))
                dragon.phase = EnderDragon.Phase.CIRCLING
            }
        } catch (e: Exception) {
            activeIslands.remove(position)
            plugin.logger.log(Level.WARNING, "[Dragon] Failed to summon a dragon on island ${position.toLong()}", e)
            return
        }

        plugin.logger.info("[Dragon] ${player.name} summoned a dragon on island ${position.toLong()}")
        val sound = Sound.sound(SUMMON_SOUND, Sound.Source.HOSTILE, 4.0f, 1.0f)
        for (nearby in center.getNearbyPlayers(ANNOUNCE_RADIUS)) {
            nearby.playSound(sound, centerX, centerY, centerZ)
            nearby.sendMessage(Component.translatable(DragonTranslations.DRAGON_SUMMONED, NamedTextColor.LIGHT_PURPLE, Component.text(player.name)))
        }
    }

    /** Sets a summoned dragon up every time it enters the world: when summoned, and when its chunk loads again. */
    @EventHandler
    fun onEntityAddToWorld(event: EntityAddToWorldEvent) {
        val dragon = event.entity as? EnderDragon ?: return
        val container = dragon.persistentDataContainer
        val islandId = container.get(SUMMONED_ISLAND_KEY, PersistentDataType.LONG) ?: return
        val center = container.get(CENTER_KEY, PersistentDataType.INTEGER_ARRAY)?.takeIf { it.size == 3 } ?: return
        activeIslands.add(IslandPosition.fromLong(islandId))

        val world = dragon.world
        val podium = Location(world, center[0] + 0.5, center[1].toDouble(), center[2] + 0.5)
        dragon.setPodium(podium)
        if (!DragonPathNodes.centerOn(dragon, center[0], center[1] + NODE_HEIGHT, center[2])) {
            plugin.logger.warning("[Dragon] Could not move the path nodes of a summoned dragon; it is kept close by teleporting it back")
        }

        // Bring a stray dragon back (the scheduler stops by itself when the dragon is removed or unloaded)
        dragon.scheduler.runAtFixedRate(
            plugin,
            {
                val location = dragon.location
                val dx = location.x - podium.x
                val dz = location.z - podium.z
                val leash = config.value().summon.leashRadius
                if (!dragon.isDead && dx * dx + dz * dz > leash * leash) {
                    dragon.teleportAsync(podium.clone().add(0.0, SPAWN_HEIGHT, 0.0)).thenRun {
                        dragon.scheduler.run(plugin, { dragon.phase = EnderDragon.Phase.CIRCLING }, null)
                    }
                }
            },
            null,
            LEASH_CHECK_TICKS,
            LEASH_CHECK_TICKS,
        )
    }

    @EventHandler
    fun onEntityRemoveFromWorld(event: EntityRemoveFromWorldEvent) {
        val dragon = event.entity as? EnderDragon ?: return
        if (!dragon.isDead) return
        val islandId = dragon.persistentDataContainer.get(SUMMONED_ISLAND_KEY, PersistentDataType.LONG) ?: return
        activeIslands.remove(IslandPosition.fromLong(islandId))
    }

    /** A dragon flying into blocks would tear islands apart. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onEntityExplode(event: EntityExplodeEvent) {
        if (event.entity is EnderDragon && event.entity.world is IslandsWorld) {
            event.isCancelled = true
        }
    }

    private fun maySummon(player: Player, position: IslandPosition): Boolean {
        if (TestIslands.isTest(position)) return player.hasPermission(TestCommand.PERMISSION)
        return cacheMap.lookupCachedPosition(player.uniqueId) == position
    }

    /** The island whose bounds contain [location], or null in the sea between islands. */
    private fun islandAt(location: Location): IslandPosition? {
        val position = IslandPosition.fromPosition(location)
        return position.takeIf {
            location.blockX in it.minBlockX()..it.maxBlockX() && location.blockZ in it.minBlockZ()..it.maxBlockZ()
        }
    }

    companion object {
        /** The island a dragon was summoned on (its [IslandPosition.toLong]). */
        val SUMMONED_ISLAND_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "summoned_island")

        private val CENTER_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "summon_center")
        private val SUMMON_SOUND: Key = Key.key("entity.ender_dragon.growl")
        private const val SPAWN_HEIGHT: Double = 30.0
        private const val NODE_HEIGHT: Int = 20
        private const val ANNOUNCE_RADIUS: Double = 128.0
        private const val LEASH_CHECK_TICKS: Long = 100L
    }
}
