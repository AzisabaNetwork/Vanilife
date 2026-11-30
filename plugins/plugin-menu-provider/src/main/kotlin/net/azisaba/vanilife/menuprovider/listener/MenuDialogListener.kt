package net.azisaba.vanilife.menuprovider.listener

import io.papermc.paper.connection.PlayerGameConnection
import io.papermc.paper.event.player.PlayerCustomClickEvent
import net.azisaba.vanilife.menuprovider.dialog.MenuDialog
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

/** Dispatches the custom clicks sent by the menu dialog's buttons. */
internal object MenuDialogListener : Listener {
    @EventHandler
    fun onPlayerCustomClick(event: PlayerCustomClickEvent) {
        val player = (event.commonConnection as? PlayerGameConnection)?.player ?: return
        MenuDialog.handleClick(event.identifier, player)
    }
}
