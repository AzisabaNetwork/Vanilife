package net.azisaba.vanilife.packhost

import io.papermc.paper.event.connection.configuration.AsyncPlayerConnectionConfigureEvent
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

internal class PlayerListener(private val service: ResourcePackService) : Listener {
    @EventHandler
    fun onAsyncPlayerConnectionConfigured(event: AsyncPlayerConnectionConfigureEvent) {
        // This event runs off the main threads and may block, so wait until the HUD resources are merged
        service.awaitReady(READY_TIMEOUT_SECONDS)
        event.connection.audience.sendResourcePacks(service.request())
    }

    private companion object {
        const val READY_TIMEOUT_SECONDS: Long = 30L
    }
}
