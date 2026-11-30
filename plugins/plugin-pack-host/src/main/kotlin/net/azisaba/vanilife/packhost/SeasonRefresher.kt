package net.azisaba.vanilife.packhost

import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.plugin.Plugin
import java.time.YearMonth
import java.util.concurrent.TimeUnit
import java.util.logging.Level

/**
 * Rebuilds the resource pack when the month changes, so the "in season" lore of items stays correct on a server
 * that is not restarted, and sends the new pack to players who are online.
 */
internal class SeasonRefresher(
    private val plugin: Plugin,
    private val translations: SeasonTranslations,
    private val service: ResourcePackService,
) {
    private var task: ScheduledTask? = null

    fun start() {
        task = plugin.server.asyncScheduler.runAtFixedRate(
            plugin,
            { check() },
            CHECK_INTERVAL_MINUTES,
            CHECK_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
    }

    fun stop() {
        task?.cancel()
        task = null
    }

    private fun check() {
        // Wait for the first complete pack (with the HUD resources) before rebuilding it
        if (!service.isReady) return
        if (translations.exportedMonth == YearMonth.now()) return

        try {
            if (service.rebuild()) {
                plugin.logger.info("Rebuilt the resource pack for the new month")
                service.resendToOnlinePlayers()
            }
        } catch (e: Exception) {
            plugin.logger.log(Level.SEVERE, "Failed to rebuild the resource pack for the new month", e)
        }
    }

    private companion object {
        const val CHECK_INTERVAL_MINUTES: Long = 10L
    }
}
