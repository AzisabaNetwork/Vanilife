package net.azisaba.vanilife.island.likes

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.connection.PlayerGameConnection
import io.papermc.paper.event.player.PlayerCustomClickEvent
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.plugin.Plugin

internal class IslandLikeListener(private val plugin: Plugin) : Listener {
    @EventHandler
    fun onPlayerCustomClick(event: PlayerCustomClickEvent) {
        if (event.identifier != IslandLikes.LIKE_KEY) return
        val player = (event.commonConnection as? PlayerGameConnection)?.player ?: return
        plugin.launch { IslandLikes.like(player) }
    }
}
