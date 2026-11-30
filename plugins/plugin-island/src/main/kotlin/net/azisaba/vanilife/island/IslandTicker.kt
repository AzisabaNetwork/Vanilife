package net.azisaba.vanilife.island

import com.github.shynixn.mccoroutine.folia.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.dragon.DragonService
import net.azisaba.vanilife.island.leveling.StarConfiguration
import net.azisaba.vanilife.island.leveling.requirements.LevelUpRequirementProvider
import net.azisaba.vanilife.island.leveling.tryAddStars
import net.azisaba.vanilife.island.leveling.tryLevelUp
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import java.util.logging.Level
import kotlin.time.Duration.Companion.milliseconds

internal class IslandTicker(
    private val plugin: Plugin,
    private val cacheMap: IslandCacheMap,
    private val levelUpRequirements: ConfigurationHolder<LevelUpRequirementProvider>,
    private val levelUpCheckIntervalTicks: ConfigurationHolder<Long>,
    private val starConfig: ConfigurationHolder<StarConfiguration>,
    private val dragonService: DragonService,
) : AutoCloseable {
    private val job: Job = plugin.launch {
        var time = 0L
        while (isActive) {
            for (island in cacheMap) {
                // Guard each island so a single failure does not stop ticking for every island
                try {
                    island.tick(time)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    plugin.logger.log(Level.SEVERE, "Failed to tick island at ${island.position}", e)
                }
            }
            if (time % EVICTION_INTERVAL_TICKS == 0L) {
                evictIdleIslands()
            }
            time++
            delay(50L.milliseconds)
        }
    }

    private suspend fun evictIdleIslands() {
        try {
            val evicted = cacheMap.evictIdle(EVICTION_IDLE_MILLIS) { island ->
                IslandPlayerMap.collect(island).isNotEmpty() || Bukkit.getPlayer(island.owner) != null
            }
            if (evicted > 0) {
                plugin.logger.fine("Unloaded $evicted idle island(s)")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            plugin.logger.log(Level.SEVERE, "Failed to unload idle islands", e)
        }
    }

    override fun close() {
        job.cancel()
    }

    private suspend fun Island.tick(time: Long) {
        val tickLevel = tickLevel()
        if (time % tickLevel.tickInterval == 0L) {
            tickLevel.tick(this, time)
        }

        if (tickLevel == TickLevel.ACTIVE) {
            dragonService.tick(this, time)
        }

        val levelUpCheckInterval = levelUpCheckIntervalTicks.value().coerceAtLeast(1L)
        if (time % levelUpCheckInterval == 0L && IslandPlayerMap.lookup(owner) === this) {
            if (!tryLevelUp(levelUpRequirements.value(), plugin)) {
                tryAddStars(starConfig.value())
            }
        }
    }

    private fun Island.tickLevel(): TickLevel = when {
        IslandPlayerMap.collect(this).isNotEmpty() -> TickLevel.ACTIVE
        Bukkit.getPlayer(owner) != null -> TickLevel.OWNER_ONLINE
        else -> TickLevel.IDLE
    }

    private companion object {
        const val EVICTION_INTERVAL_TICKS: Long = 20L * 60

        // Islands without players whose owner is offline are unloaded after this long without being looked up
        const val EVICTION_IDLE_MILLIS: Long = 30L * 60 * 1000
    }

    private enum class TickLevel(val tickInterval: Long) {
        ACTIVE(1L) {
            override suspend fun tick(island: Island, time: Long) {
                if (IslandPlayerMap.lookup(island.owner) === island) {
                    island.wrackTick(time, island.level, enchantments = island)
                } else {
                    island.processWrackActions(time)
                }
                island.waveTick(time)
            }
        },
        OWNER_ONLINE(3L) {
            override suspend fun tick(island: Island, time: Long) {
                island.wrackTick(time, island.level, enchantments = island)
            }
        },
        IDLE(20L * 5) {
            override suspend fun tick(island: Island, time: Long) {
                island.wrackTick(time, island.level, enchantments = island)
            }
        };

        abstract suspend fun tick(island: Island, time: Long)
    }
}
