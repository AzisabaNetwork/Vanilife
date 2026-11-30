package net.azisaba.vanilife.portal.reset

import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.portal.PortalTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.plugin.Plugin
import java.time.LocalDateTime

/**
 * Restarts the server once the season has changed, so that the resource world is regenerated on startup
 * (see ResourceWorldReset in the server) without anyone restarting it by hand.
 *
 * The restart happens at [restartHour] or later on the first day of the new season, after a countdown announced in
 * chat. The server is expected to be started again by its supervisor (Docker restart policy, Kubernetes, ...).
 */
class SeasonalRestart(
    private val plugin: Plugin,
    private val restartHour: Int,
    private val countdownSeconds: Int,
) {
    private val generatedIn: String = Season.currentResourceWorldPath()
    private var checkTask: ScheduledTask? = null
    private var countdownTask: ScheduledTask? = null

    fun start() {
        checkTask = plugin.server.globalRegionScheduler.runAtFixedRate(
            plugin,
            { check() },
            CHECK_INTERVAL_TICKS,
            CHECK_INTERVAL_TICKS,
        )
    }

    fun stop() {
        checkTask?.cancel()
        countdownTask?.cancel()
    }

    private fun check() {
        if (countdownTask != null || !isDue(generatedIn, LocalDateTime.now(), restartHour)) return

        plugin.logger.info(
            "Season changed ($generatedIn -> ${Season.currentResourceWorldPath()}): " +
                "restarting in $countdownSeconds seconds to regenerate the resource world"
        )
        checkTask?.cancel()
        var remaining = countdownSeconds
        countdownTask = plugin.server.globalRegionScheduler.runAtFixedRate(plugin, { _ ->
            if (remaining <= 0) {
                countdownTask?.cancel()
                plugin.server.shutdown()
                return@runAtFixedRate
            }
            announce(remaining)
            remaining--
        }, 1L, 20L)
    }

    private fun announce(remaining: Int) {
        val message = when {
            remaining % 60 == 0 && remaining / 60 in ANNOUNCED_MINUTES -> Component.translatable(
                PortalTranslations.CHAT_VANILIFE_SEASONAL_RESTART_MINUTES,
                Component.text(remaining / 60),
            )
            remaining in ANNOUNCED_SECONDS -> Component.translatable(
                PortalTranslations.CHAT_VANILIFE_SEASONAL_RESTART_SECONDS,
                Component.text(remaining),
            )
            else -> return
        }
        plugin.server.broadcast(message.color(NamedTextColor.GOLD))
    }

    companion object {
        private const val CHECK_INTERVAL_TICKS: Long = 20L * 60
        private val ANNOUNCED_MINUTES: Set<Int> = setOf(30, 15, 10, 5, 3, 2, 1)
        private val ANNOUNCED_SECONDS: Set<Int> = setOf(30, 10, 5, 4, 3, 2, 1)

        /**
         * Whether a server whose resource world was generated in [generatedIn] (e.g. `2026/fall`) should restart at
         * [now]: the season has changed and, on the first day of the new season, it is [restartHour] o'clock or later.
         */
        fun isDue(generatedIn: String, now: LocalDateTime, restartHour: Int): Boolean {
            val today = now.toLocalDate()
            if (Season.resourceWorldKeyAt(today).value() == generatedIn) return false
            val firstDayOfSeason = Season.Stage.of(today.month) == Season.Stage.EARLY && today.dayOfMonth == 1
            return !firstDayOfSeason || now.hour >= restartHour
        }

        /**
         * Creates the restart from the JVM system properties, or returns null when it is disabled:
         * - `vanilife.resourceWorld.reset` (`true`): `false` disables the reset and therefore the restart
         * - `vanilife.resourceWorld.restartHour` (`5`): hour of the day to restart at, `-1` disables the restart
         * - `vanilife.resourceWorld.restartCountdown` (`600`): seconds announced before the restart
         */
        fun fromSystemProperties(plugin: Plugin): SeasonalRestart? {
            if (!System.getProperty("vanilife.resourceWorld.reset", "true").toBoolean()) return null
            val hour = Integer.getInteger("vanilife.resourceWorld.restartHour", 5)
            if (hour !in 0..23) return null
            val countdown = Integer.getInteger("vanilife.resourceWorld.restartCountdown", 600).coerceAtLeast(0)
            return SeasonalRestart(plugin, hour, countdown)
        }
    }
}
