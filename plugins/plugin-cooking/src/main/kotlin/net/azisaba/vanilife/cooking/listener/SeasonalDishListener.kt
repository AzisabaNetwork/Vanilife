package net.azisaba.vanilife.cooking.listener

import net.azisaba.vanilife.cooking.SeasonalDish
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockCookEvent
import org.bukkit.event.inventory.PrepareItemCraftEvent

/** Marks dishes cooked from in-season ingredients as seasonal dishes. */
internal class SeasonalDishListener : Listener {
    @EventHandler(priority = EventPriority.HIGH)
    fun onPrepareItemCraft(event: PrepareItemCraftEvent) {
        val inventory = event.inventory
        val result = inventory.result ?: return
        if (!SeasonalDish.isDish(result) || SeasonalDish.isSeasonal(result)) return
        if (!SeasonalDish.anyInPeakSeason(inventory.matrix.asIterable())) return

        inventory.result = SeasonalDish.mark(result)
    }

    // Covers furnaces, smokers and campfires
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onBlockCook(event: BlockCookEvent) {
        val result = event.result
        if (!SeasonalDish.isDish(result) || SeasonalDish.isSeasonal(result)) return
        if (!SeasonalDish.anyInPeakSeason(listOf(event.source))) return

        event.result = SeasonalDish.mark(result)
    }
}
