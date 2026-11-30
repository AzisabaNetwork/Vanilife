package net.azisaba.vanilife.island.listener

import com.github.shynixn.mccoroutine.folia.entityDispatcher
import com.github.shynixn.mccoroutine.folia.launch
import net.azisaba.vanilife.island.IslandItems
import net.azisaba.vanilife.island.dialog.TravelDialog
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.plugin.Plugin

/** Opens [TravelDialog] in ticket mode when a player right-clicks with a travel ticket. */
internal class TravelTicketListener(private val plugin: Plugin) : Listener {
    @EventHandler
    fun onPlayerInteract(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return
        val item = event.item ?: return
        if (!item.isOf(IslandItems.TRAVEL_TICKET)) return

        event.isCancelled = true

        val player = event.player
        plugin.launch(plugin.entityDispatcher(player)) {
            player.showDialog(TravelDialog.createWithTicket(player))
        }
    }
}
