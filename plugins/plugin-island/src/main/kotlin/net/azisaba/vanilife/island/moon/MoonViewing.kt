package net.azisaba.vanilife.island.moon

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.registry.keys.SoundEventKeys
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.leveling.score.ScoreSource
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.life.MoonCalendar
import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

/**
 * Moon-viewing on real-world full-moon nights ([MoonCalendar]).
 *
 * On such a night, a player on an island who looks up at the in-game moon under the open sky for [GAZE_SECONDS]
 * seconds views the moon, once per night. The island they are on gains score ([ScoreSource.MoonViewing]), more for
 * each player who viewed the moon there earlier that night and on the harvest moon.
 */
internal class MoonViewing(private val plugin: Plugin) : Listener, AutoCloseable {
    @Volatile
    private var night: MoonCalendar.FullMoonNight? = null

    /** Seconds each player has been looking at the moon without interruption. */
    private val gazeSeconds: ConcurrentMap<UUID, Int> = ConcurrentHashMap()

    /** Players who viewed the moon on each island tonight. */
    private val gatherings: ConcurrentMap<IslandPosition, MutableSet<UUID>> = ConcurrentHashMap()

    private val task: ScheduledTask = plugin.server.globalRegionScheduler.runAtFixedRate(
        plugin,
        { tick() },
        CHECK_INTERVAL_TICKS,
        CHECK_INTERVAL_TICKS,
    )

    override fun close() {
        task.cancel()
    }

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val current = night ?: return
        if (!hasViewed(event.player, current)) {
            event.player.sendMessage(announcement(current))
        }
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        gazeSeconds.remove(event.player.uniqueId)
    }

    private fun tick() {
        val current = MoonCalendar.currentFullMoonNight(ZonedDateTime.now())
        if (current?.date != night?.date) {
            night = current
            gazeSeconds.clear()
            gatherings.clear()
            if (current != null) {
                plugin.server.broadcast(announcement(current))
            }
        }

        for (player in plugin.server.onlinePlayers) {
            // An operator trying out moon-viewing (/vtest moon) gets a night of their own
            val testNight = TestIslands.session(player.uniqueId).moon?.let { moon ->
                MoonCalendar.FullMoonNight(LocalDate.now(), Instant.now(), harvestMoon = moon == TestIslands.TestMoon.HARVEST)
            }
            val playerNight = testNight ?: current ?: continue
            player.scheduler.run(plugin, { check(player, playerNight, test = testNight != null) }, null)
        }
    }

    // Runs on the player's region thread
    private fun check(player: Player, night: MoonCalendar.FullMoonNight, test: Boolean) {
        if (!player.isOnline || if (test) TestIslands.session(player.uniqueId).moonViewed else hasViewed(player, night)) return

        val island = IslandPlayerMap.lookup(player.uniqueId)
        if (island == null || !isLookingAtMoon(player)) {
            gazeSeconds.remove(player.uniqueId)
            return
        }

        val seconds = gazeSeconds.merge(player.uniqueId, 1) { a, b -> a + b } ?: 1
        if (seconds < GAZE_SECONDS) {
            player.sendActionBar(
                Component.translatable(IslandTranslations.ISLAND_MOON_GAZING, MOON_COLOR, progressBar(seconds))
            )
            return
        }

        gazeSeconds.remove(player.uniqueId)
        val count = if (test) {
            // Leaves the player's real moon-viewing record alone
            TestIslands.updateSession(player.uniqueId) { it.copy(moonViewed = true) }
            1
        } else {
            markViewed(player, night)
        }
        view(player, island, night, count)
    }

    private fun view(player: Player, island: Island, night: MoonCalendar.FullMoonNight, count: Int) {
        val viewers = gatherings.computeIfAbsent(island.position) { ConcurrentHashMap.newKeySet() }
        viewers.add(player.uniqueId)
        val companions = viewers.size - 1

        player.world.spawnParticle(Particle.END_ROD, player.eyeLocation, 24, 0.6, 0.6, 0.6, 0.02)
        player.playSound(Sound.sound(SoundEventKeys.BLOCK_AMETHYST_BLOCK_CHIME, Sound.Source.PLAYER, 1.0f, 0.8f))
        player.sendActionBar(Component.translatable(IslandTranslations.ISLAND_MOON_VIEWED_ACTION_BAR, MOON_COLOR))
        player.sendMessage(Component.translatable(IslandTranslations.ISLAND_MOON_VIEWED, MOON_COLOR, Component.text(count)))
        if (companions > 0) {
            island.sendMessage(
                Component.translatable(
                    IslandTranslations.ISLAND_MOON_GATHERING,
                    MOON_COLOR,
                    Component.text(player.name, NamedTextColor.WHITE),
                    Component.text(viewers.size, NamedTextColor.WHITE),
                )
            )
        }

        plugin.launch {
            ScoreSource.byLevel(island.level)
                .filterIsInstance<ScoreSource.MoonViewing>()
                .forEach { source -> island.updateScore(source, source.bonusMultiplier(companions, night.harvestMoon)) }
        }
    }

    private fun isLookingAtMoon(player: Player): Boolean {
        // The player's own time, which is the world's unless an operator set theirs (/vtest moon)
        val dayTime = Math.floorMod(player.playerTime, 24_000L)
        if (!MoonSky.isMoonUp(dayTime, MIN_MOON_ELEVATION_DEGREES)) return false

        val direction = player.location.direction
        if (MoonSky.angleToMoon(dayTime, direction.x, direction.y, direction.z) > MAX_ANGLE_TO_MOON_DEGREES) return false

        // Open sky (or glass) above the player's head
        return player.eyeLocation.block.lightFromSky >= FULL_SKY_LIGHT
    }

    private fun hasViewed(player: Player, night: MoonCalendar.FullMoonNight): Boolean =
        player.persistentDataContainer.get(LAST_NIGHT_KEY, PersistentDataType.STRING) == night.date.toString()

    /** Records that [player] viewed the moon on [night] and returns how many full moons they have viewed. */
    private fun markViewed(player: Player, night: MoonCalendar.FullMoonNight): Int {
        val container = player.persistentDataContainer
        val count = container.getOrDefault(COUNT_KEY, PersistentDataType.INTEGER, 0) + 1
        container.set(LAST_NIGHT_KEY, PersistentDataType.STRING, night.date.toString())
        container.set(COUNT_KEY, PersistentDataType.INTEGER, count)
        return count
    }

    private fun announcement(night: MoonCalendar.FullMoonNight): Component = Component.translatable(
        if (night.harvestMoon) IslandTranslations.ISLAND_MOON_HARVEST_NIGHT else IslandTranslations.ISLAND_MOON_NIGHT,
        MOON_COLOR,
    )

    private fun progressBar(seconds: Int): Component = Component.text()
        .append(Component.text("●".repeat(seconds), MOON_COLOR))
        .append(Component.text("○".repeat((GAZE_SECONDS - seconds).coerceAtLeast(0)), NamedTextColor.DARK_GRAY))
        .build()

    private companion object {
        const val CHECK_INTERVAL_TICKS: Long = 20L
        const val GAZE_SECONDS: Int = 5
        const val MIN_MOON_ELEVATION_DEGREES: Double = 15.0
        const val MAX_ANGLE_TO_MOON_DEGREES: Double = 20.0
        const val FULL_SKY_LIGHT: Byte = 15

        val MOON_COLOR: TextColor = TextColor.color(0xF5E6A8)
        val LAST_NIGHT_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "moon_viewing/last_night")
        val COUNT_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "moon_viewing/count")
    }
}
