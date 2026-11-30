package net.azisaba.vanilife.cooking.listener

import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.cooking.SeasonalDish
import org.bukkit.NamespacedKey
import org.bukkit.block.Furnace
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockCookEvent
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.PrepareItemCraftEvent
import org.bukkit.inventory.FurnaceInventory
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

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

        // A furnace only keeps cooking while its output slot stacks with the plain recipe result, so a marked
        // stack there would stop it after one item. Furnace output stays unmarked and is marked when taken out.
        val furnace = event.block.getState(false) as? Furnace
        if (furnace != null) {
            if (furnace.inventory.result?.isEmpty != false) {
                furnace.persistentDataContainer.set(
                    SEASONAL_OUTPUT_KEY,
                    PersistentDataType.BOOLEAN,
                    SeasonalDish.anyInPeakSeason(listOf(event.source)),
                )
            }
            return
        }

        if (!SeasonalDish.anyInPeakSeason(listOf(event.source))) return
        event.result = SeasonalDish.mark(result)
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun onInventoryClick(event: InventoryClickEvent) {
        val inventory = event.clickedInventory as? FurnaceInventory ?: return
        if (event.slot != RESULT_SLOT) return
        val item = event.currentItem ?: return
        if (!isSeasonalOutput(inventory, item)) return

        event.currentItem = SeasonalDish.mark(item)
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun onInventoryMoveItem(event: InventoryMoveItemEvent) {
        val inventory = event.source as? FurnaceInventory ?: return
        if (!isSeasonalOutput(inventory, event.item)) return

        event.item = SeasonalDish.mark(event.item)
    }

    private fun isSeasonalOutput(inventory: FurnaceInventory, item: ItemStack): Boolean {
        if (item.isEmpty || !SeasonalDish.isDish(item) || SeasonalDish.isSeasonal(item)) return false
        val result = inventory.result ?: return false
        if (!result.isSimilar(item)) return false
        val furnace = inventory.holder ?: return false
        return furnace.persistentDataContainer.get(SEASONAL_OUTPUT_KEY, PersistentDataType.BOOLEAN) == true
    }

    private companion object {
        const val RESULT_SLOT: Int = 2

        val SEASONAL_OUTPUT_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "seasonal_output")
    }
}
