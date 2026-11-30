package net.azisaba.vanilife.cooking.listener

import net.azisaba.vanilife.cooking.PlacedBlockMarker
import org.bukkit.Material
import org.bukkit.block.BlockFace
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockFertilizeEvent
import org.bukkit.event.block.BlockGrowEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.block.BlockSpreadEvent

/** Keeps [PlacedBlockMarker] up to date: marks blocks players place, and unmarks positions where something grows. */
internal class PlacedBlockListener : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        val block = event.blockPlaced
        if (block.type !in PlacedBlockMarker.TRACKED) return

        PlacedBlockMarker.mark(block)
        if (block.type == Material.TALL_GRASS) {
            PlacedBlockMarker.mark(block.getRelative(BlockFace.UP))
        }
    }

    // Natural growth at a position replaces whatever was placed there before
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockGrow(event: BlockGrowEvent) {
        PlacedBlockMarker.clear(event.block)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockSpread(event: BlockSpreadEvent) {
        PlacedBlockMarker.clear(event.block)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockFertilize(event: BlockFertilizeEvent) {
        event.blocks.forEach { PlacedBlockMarker.clear(it.block) }
    }
}
