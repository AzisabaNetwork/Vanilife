package net.azisaba.vanilife.island.listener

import com.github.shynixn.mccoroutine.folia.launch
import net.azisaba.vanilife.event.BlockDropLootEvent
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.leveling.score.ScoreSource
import net.azisaba.vanilife.life.PlayerCatchFishEvent
import net.azisaba.vanilife.world.IslandPosition
import net.azisaba.vanilife.world.IslandsWorld
import org.bukkit.Tag
import org.bukkit.block.BlockState
import org.bukkit.block.data.Ageable
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityBreedEvent
import org.bukkit.event.player.PlayerHarvestBlockEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import org.bukkit.plugin.Plugin

internal class ScoreSourceListener(private val cacheMap: IslandCacheMap, private val plugin: Plugin) : Listener {
    @EventHandler(ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        if (event.block.world !is IslandsWorld) return

        val blockState = event.block.state
        val position = IslandPosition.fromPosition(blockState.location)
        val harvestable = isHarvestable(blockState)

        plugin.launch {
            val island = cacheMap.lookup(position) ?: return@launch

            val sources = ScoreSource.byLevel(island.level)
            sources.filterIsInstance<ScoreSource.BreakBlock>()
                .filter { it.containsBlock(blockState) }
                .forEach { source ->
                    island.updateScore(source)
                }

            // Crops are harvested by breaking them; PlayerHarvestBlockEvent only covers right-click harvests
            // such as berries, so it never fires for wheat, carrots, melons and the like
            if (harvestable) {
                sources.filterIsInstance<ScoreSource.Harvest>()
                    .filter { it.containsCrop(blockState) }
                    .forEach { source ->
                        island.updateScore(source)
                    }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        if (event.block.world !is IslandsWorld) return

        val blockState = event.block.state
        val position = IslandPosition.fromPosition(blockState.location)

        plugin.launch {
            val island = cacheMap.lookup(position) ?: return@launch

            ScoreSource.byLevel(island.level)
                .filterIsInstance<ScoreSource.PlaceBlock>()
                .filter { it.containsBlock(blockState) }
                .forEach { source ->
                    island.updateScore(source)
                }
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onEntityBreed(event: EntityBreedEvent) {
        if (event.entity.world !is IslandsWorld) return

        val position = IslandPosition.fromPosition(event.entity.location)

        plugin.launch {
            val island = cacheMap.lookup(position) ?: return@launch

            ScoreSource.byLevel(island.level)
                .filterIsInstance<ScoreSource.Breed>()
                .filter { it.containsEntity(event.entity) }
                .forEach { source ->
                    island.updateScore(source)
                }
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onPlayerHarvestBlock(event: PlayerHarvestBlockEvent) {
        if (event.harvestedBlock.world !is IslandsWorld) return

        val blockState = event.harvestedBlock.state
        val position = IslandPosition.fromPosition(blockState.location)

        plugin.launch {
            val island = cacheMap.lookup(position) ?: return@launch

            ScoreSource.byLevel(island.level)
                .filterIsInstance<ScoreSource.Harvest>()
                .filter { it.containsCrop(blockState) }
                .forEach { source ->
                    island.updateScore(source)
                }
        }
    }

    @EventHandler
    fun onPlayerCatchFish(event: PlayerCatchFishEvent) {
        if (event.location.world !is IslandsWorld) return

        val item = event.item
        val position = IslandPosition.fromPosition(event.location)

        plugin.launch {
            val island = cacheMap.lookup(position) ?: return@launch

            ScoreSource.byLevel(island.level)
                .filterIsInstance<ScoreSource.CatchFish>()
                .forEach { source ->
                    island.updateScore(source, source.bonusMultiplier(item))
                }
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onPlayerItemConsume(event: PlayerItemConsumeEvent) {
        val location = event.player.location
        if (location.world !is IslandsWorld) return

        val item = event.item.clone()
        if (item.serverItem() == null) return
        val position = IslandPosition.fromPosition(location)

        plugin.launch {
            val island = cacheMap.lookup(position) ?: return@launch

            ScoreSource.byLevel(island.level)
                .filterIsInstance<ScoreSource.ConsumeItem>()
                .filter { it.containsItem(item) }
                .forEach { source ->
                    island.updateScore(source, source.bonusMultiplier(item))
                }
        }
    }

    /** Growing crops only count once fully grown; melons, pumpkins, sugar cane and bamboo count whenever broken. */
    private fun isHarvestable(blockState: BlockState): Boolean {
        val ageable = blockState.blockData as? Ageable ?: return true
        if (!Tag.CROPS.isTagged(blockState.type)) return true
        return ageable.age >= ageable.maximumAge
    }

    // MONITOR so that bonus drops added by other plugins (e.g. seasonal ingredients from cooking) are included
    @EventHandler(priority = EventPriority.MONITOR)
    fun onBlockDropLoot(event: BlockDropLootEvent) {
        if (event.block.world !is IslandsWorld) return

        val drops = event.drops.filter { it.serverItem() != null }.map { it.clone() }
        if (drops.isEmpty()) return
        val position = IslandPosition.fromPosition(event.block.location)

        plugin.launch {
            val island = cacheMap.lookup(position) ?: return@launch

            ScoreSource.byLevel(island.level)
                .filterIsInstance<ScoreSource.HarvestSeasonalItem>()
                .filter { source -> drops.any(source::containsItem) }
                .forEach { source ->
                    island.updateScore(source)
                }
        }
    }
}
