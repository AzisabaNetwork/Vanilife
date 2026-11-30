package net.azisaba.vanilife.menuprovider.inventory

import com.github.shynixn.mccoroutine.folia.launch
import kotlinx.coroutines.CoroutineStart
import net.azisaba.vanilife.island.storage.StorageAccessor
import net.azisaba.vanilife.menuprovider.MenuProviderFonts
import net.azisaba.vanilife.menuprovider.MenuProviderTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.plugin.Plugin

internal class StorageInventory(
    private val storage: StorageAccessor, val size: Int, private val plugin: Plugin,
) : InventoryHolder {
    private val inventory: Inventory = Bukkit.createInventory(this, size, TITLE)

    override fun getInventory(): Inventory = inventory

    init {
        // Filled before the inventory is opened, so nothing the player puts in can be overwritten afterwards
        storage.applyToInventory(inventory)
    }

    /**
     * Saves the contents when the inventory is closed.
     *
     * Started undispatched so the stored copy is updated on the closing thread right away: reopening the storage
     * before the save is dispatched would otherwise show the old contents and duplicate the items taken out.
     */
    fun update() {
        plugin.launch(start = CoroutineStart.UNDISPATCHED) {
            storage.updateFromInventory(inventory)
        }
    }

    companion object {
        val TITLE: Component = Component.text()
            .append(
                Component.text(MenuProviderFonts.MenuIcons.STORAGE, NamedTextColor.WHITE)
                    .font(MenuProviderFonts.MENU_ICONS)
            )
            .appendSpace()
            .append(Component.translatable(MenuProviderTranslations.INVENTORY_VANILIFE_STORAGE))
            .build()
    }
}
