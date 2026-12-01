package net.azisaba.vanilife.island.seasonal

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.life.SeasonalEvent
import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.HeightMap
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.Tag
import org.bukkit.block.Block
import org.bukkit.block.data.type.Snow
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.Plugin
import java.time.LocalDate
import java.time.Month
import java.util.logging.Level
import kotlin.random.Random

/**
 * The snow festival ([SeasonalEvent.SNOW_FESTIVAL], December to February).
 *
 * While it runs, snow falls on the islands: around each player on an island, a few random columns of natural ground
 * get a thin layer of snow, up to [SnowConfiguration.maxLayers], so snow piles up where people are and can be dug
 * for snow sculptures ([SnowSculptureContest]). In March the snow melts the same way, one layer at a time; snow
 * blocks of sculptures are left alone. The results of the contest are announced once the festival is over.
 */
internal class SnowFestival(
    private val plugin: Plugin,
    private val config: ConfigurationHolder<SnowConfiguration>,
) : Listener, AutoCloseable {
    private var seconds: Long = 0

    @Volatile
    private var running: Boolean = SnowSculptureContest.runningFestival() != null

    private val task: ScheduledTask = plugin.server.globalRegionScheduler.runAtFixedRate(plugin, { tick() }, 20L, 20L)

    init {
        plugin.launch { finishContest() }
    }

    override fun close() {
        task.cancel()
    }

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val festival = SnowSculptureContest.runningFestival() ?: return
        event.player.sendMessage(
            Component.translatable(
                SeasonalTranslations.SNOW_FESTIVAL_RUNNING,
                SnowSculptureContest.COLOR,
                SeasonalTranslations.date(festival.end),
            )
        )
    }

    private fun tick() {
        val today = LocalDate.now()
        val festival = SnowSculptureContest.runningFestival(today)
        if ((festival != null) != running) {
            running = festival != null
            if (festival != null) {
                plugin.server.broadcast(
                    Component.translatable(
                        SeasonalTranslations.SNOW_FESTIVAL_STARTED,
                        SnowSculptureContest.COLOR,
                        SeasonalTranslations.date(festival.end),
                    )
                )
            } else {
                plugin.server.broadcast(Component.translatable(SeasonalTranslations.SNOW_FESTIVAL_ENDED, SnowSculptureContest.COLOR))
                plugin.launch { finishContest() }
            }
        }

        val settings = config.value()
        seconds++
        if (!settings.snowfall || seconds % settings.intervalSeconds.coerceAtLeast(1) != 0L) return

        val thawing = festival == null && today.month == Month.MARCH
        for (player in plugin.server.onlinePlayers) {
            val island = IslandPlayerMap.lookup(player.uniqueId) ?: continue
            val snowing = if (TestIslands.isTest(island.position)) {
                // Test islands get snow only when their operator tries it out (/vtest snow)
                TestIslands.testerOf(island.position)?.let { TestIslands.session(it).snow } == true
            } else {
                festival != null
            }
            if (!snowing && (!thawing || TestIslands.isTest(island.position))) continue
            player.scheduler.run(plugin, { weather(player, island, snowing, settings) }, null)
        }
    }

    // Runs on the player's region thread
    private fun weather(player: Player, island: Island, snowing: Boolean, settings: SnowConfiguration) {
        if (!player.isOnline || IslandPlayerMap.lookup(player.uniqueId) != island) return

        val radius = settings.radius.coerceIn(1, MAX_RADIUS)
        repeat(settings.columnsPerFall.coerceIn(0, MAX_COLUMNS)) {
            val x = player.location.blockX + Random.nextInt(-radius, radius + 1)
            val z = player.location.blockZ + Random.nextInt(-radius, radius + 1)
            if (IslandPosition.fromBlockXZ(x, z) != island.position) return@repeat
            val location = player.world.getBlockAt(x, player.location.blockY, z).location
            if (!Bukkit.isOwnedByCurrentRegion(location) || !player.world.isChunkLoaded(x shr 4, z shr 4)) return@repeat

            val ground = player.world.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING)
            try {
                if (snowing) snowOn(ground, settings.maxLayers.coerceIn(1, MAX_LAYERS)) else thaw(ground)
            } catch (e: Exception) {
                plugin.logger.log(Level.WARNING, "[Seasonal] Snowfall failed at $x, $z", e)
            }
        }

        if (snowing && settings.particles) {
            player.spawnParticle(Particle.SNOWFLAKE, player.location.add(0.0, 6.0, 0.0), 24, 8.0, 3.0, 8.0, 0.0)
        }
    }

    /**
     * Adds a layer of snow on [ground], the highest motion-blocking block of its column. Thin snow does not block
     * motion, so any snow already there is the block above it.
     */
    private fun snowOn(ground: Block, maxLayers: Int) {
        if (!isNaturalGround(ground)) return
        val above = ground.getRelative(0, 1, 0)
        if (above.type == Material.SNOW) {
            val snow = above.blockData as Snow
            if (snow.layers < maxLayers) {
                snow.layers += 1
                above.setBlockData(snow, false)
            }
        } else if (above.type.isAir && above.lightFromSky >= FULL_SKY_LIGHT) {
            // With physics, so grass and podzol below turn snowy
            above.setType(Material.SNOW, true)
        }
    }

    /** Takes a layer of snow off the column, if it lies on natural ground. */
    private fun thaw(ground: Block) {
        val above = ground.getRelative(0, 1, 0)
        if (above.type != Material.SNOW || !isNaturalGround(ground)) return
        val snow = above.blockData as Snow
        if (snow.layers > 1) {
            snow.layers -= 1
            above.setBlockData(snow, false)
        } else {
            // With physics, so the ground below stops looking snowy
            above.setType(Material.AIR, true)
        }
    }

    private fun isNaturalGround(block: Block): Boolean = block.type in NATURAL_GROUND || Tag.LEAVES.isTagged(block.type)

    private suspend fun finishContest() {
        try {
            SnowSculptureContest.finishEndedContest()
        } catch (e: Exception) {
            plugin.logger.log(Level.SEVERE, "[Seasonal] Failed to announce the snow sculpture contest results", e)
        }
    }

    private companion object {
        const val MAX_RADIUS: Int = 64
        const val MAX_COLUMNS: Int = 64
        const val MAX_LAYERS: Int = 7
        const val FULL_SKY_LIGHT: Byte = 15

        val NATURAL_GROUND: Set<Material> = setOf(
            Material.GRASS_BLOCK,
            Material.DIRT,
            Material.COARSE_DIRT,
            Material.PODZOL,
            Material.MYCELIUM,
            Material.MOSS_BLOCK,
            Material.STONE,
            Material.ANDESITE,
            Material.DIORITE,
            Material.GRANITE,
            Material.SAND,
            Material.GRAVEL,
        )
    }
}
