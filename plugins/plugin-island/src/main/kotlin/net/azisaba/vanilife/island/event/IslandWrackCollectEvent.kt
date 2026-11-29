package net.azisaba.vanilife.island.event

import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.wrack.WrackType
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called after a player has opened a drifting wrack (bottle) that washed up on an island
 * and its contents have been dropped.
 */
data class IslandWrackCollectEvent(
    val player: Player,
    val island: Island,
    val wrackType: WrackType,
) : Event() {
    override fun getHandlers(): HandlerList = HANDLER_LIST

    companion object {
        private val HANDLER_LIST: HandlerList = HandlerList()

        @JvmStatic
        fun getHandlerList(): HandlerList = HANDLER_LIST
    }
}
