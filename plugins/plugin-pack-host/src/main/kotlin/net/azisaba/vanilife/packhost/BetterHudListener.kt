package net.azisaba.vanilife.packhost

import kr.toxicity.hud.api.bukkit.event.PluginReloadedEvent
import kr.toxicity.hud.api.plugin.ReloadState
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Rebuilds our pack whenever BetterHud finishes (re)generating its resources:
 * once after the server has loaded, and again after every `/hud reload`.
 */
internal class BetterHudListener(
    private val resources: BetterHudResources,
    private val service: ResourcePackService,
    private val logger: Logger,
) : Listener {
    // Called asynchronously by BetterHud, so the pack can be rebuilt here without blocking a tick thread
    @EventHandler
    fun onPluginReloaded(event: PluginReloadedEvent) {
        when (val state = event.state) {
            is ReloadState.Success -> {
                resources.update(state.resourcePack())
                try {
                    val changed = service.rebuild()
                    logger.info("Merged BetterHud resources into the resource pack (${state.resourcePack().size} files)")
                    if (changed) service.resendToOnlinePlayers()
                } catch (e: Exception) {
                    logger.log(Level.SEVERE, "Failed to rebuild the resource pack with BetterHud resources", e)
                } finally {
                    service.markReady()
                }
            }
            is ReloadState.Failure -> {
                logger.log(Level.WARNING, "BetterHud failed to reload; its HUD resources were not updated", state.throwable())
                service.markReady()
            }
            else -> Unit
        }
    }
}
