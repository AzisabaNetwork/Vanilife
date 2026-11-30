package net.azisaba.vanilife.life

import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import org.bukkit.inventory.ItemStack

/**
 * Called when a player lands a fish in the fishing mini-game, right before the fish item is dropped.
 *
 * Fired from the region thread that owns [location], so listeners may touch the world there.
 * Other life plugins (e.g. island leveling) use it without depending on the fishing plugin.
 *
 * @property player the player who caught the fish
 * @property item a copy of the caught fish item
 * @property location where the fish surfaced
 */
class PlayerCatchFishEvent(
    val player: Player,
    val item: ItemStack,
    val location: Location,
) : Event() {
    override fun getHandlers(): HandlerList = HANDLER_LIST

    companion object {
        private val HANDLER_LIST: HandlerList = HandlerList()

        @JvmStatic
        fun getHandlerList(): HandlerList = HANDLER_LIST
    }
}
