package net.azisaba.vanilife.portal.listener

import io.papermc.paper.connection.PlayerGameConnection
import io.papermc.paper.event.player.PlayerCustomClickEvent
import net.azisaba.vanilife.portal.dialog.ReturnToIslandDialog
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

/** Dispatches the custom click sent by the return-to-island dialog's confirm button. */
internal object ReturnToIslandDialogListener : Listener {
    @EventHandler
    fun onPlayerCustomClick(event: PlayerCustomClickEvent) {
        val player = (event.commonConnection as? PlayerGameConnection)?.player ?: return
        ReturnToIslandDialog.handleClick(event.identifier, player)
    }
}
