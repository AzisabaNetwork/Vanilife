package net.azisaba.vanilife.island.seasonal

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.registry.keys.SoundEventKeys
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.moon.MoonSky
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.life.SeasonalEvent
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.title.Title
import org.bukkit.Bukkit
import org.bukkit.Color
import org.bukkit.FireworkEffect
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.entity.Firework
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap
import java.util.logging.Level
import kotlin.random.Random

/**
 * New Year's Eve and the first sunrise ([SeasonalEvent.NEW_YEARS_EVE], [SeasonalEvent.FIRST_SUNRISE]).
 *
 * On New Year's Eve everyone online is reminded an hour and five minutes before midnight, the last seconds are
 * counted down in titles, and the new year is greeted with fireworks. From January 1 to 3, a player on an island who
 * looks at the rising sun (the in-game sunrise) for a few seconds sees the first sunrise, once a year, and receives
 * the album of their island's past year ([IslandAlbum]).
 */
internal class NewYear(
    private val plugin: Plugin,
    private val config: ConfigurationHolder<NewYearConfiguration>,
) : Listener, AutoCloseable {
    /** Reminders already sent, so each goes out once even if the clock is checked twice in the same second. */
    private val sentReminders: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Volatile
    private var lastCountdownSecond: Long = -1

    @Volatile
    private var celebratedYear: Int = -1

    /** Seconds each player has been looking at the rising sun without interruption. */
    private val gazeSeconds: ConcurrentMap<UUID, Int> = ConcurrentHashMap()

    private var ticks: Long = 0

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
        val player = event.player
        val today = LocalDate.now()
        if (SeasonalEvent.NEW_YEARS_EVE.isActive(today)) {
            player.sendMessage(Component.translatable(SeasonalTranslations.NEW_YEAR_EVE_JOIN, COLOR))
        }
        if (SeasonalEvent.FIRST_SUNRISE.isActive(today) && !hasSeenSunrise(player, today.year)) {
            player.sendMessage(Component.translatable(SeasonalTranslations.FIRST_SUNRISE_INVITE, SUNRISE_COLOR))
        }
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        gazeSeconds.remove(event.player.uniqueId)
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun onEntityDamageByEntity(event: EntityDamageByEntityEvent) {
        // Celebration fireworks never hurt anyone
        if (event.damager.persistentDataContainer.has(FIREWORK_KEY, PersistentDataType.BYTE)) {
            event.isCancelled = true
        }
    }

    private fun tick() {
        val now = LocalDateTime.now()
        countdown(now)

        ticks++
        if (ticks % TICKS_PER_SECOND_CHECK == 0L) {
            sunrise(now.toLocalDate())
        }
    }

    private fun countdown(now: LocalDateTime) {
        val today = now.toLocalDate()
        if (today.month == Month.JANUARY && today.dayOfMonth == 1 && now.toLocalTime() < CELEBRATION_WINDOW_END) {
            if (celebratedYear != today.year) {
                celebratedYear = today.year
                plugin.logger.info("[Seasonal] Happy new year ${today.year}")
                plugin.server.onlinePlayers.forEach { player -> player.scheduler.run(plugin, { celebrate(player, today.year) }, null) }
                plugin.server.broadcast(Component.translatable(SeasonalTranslations.NEW_YEAR_GREETING, COLOR, Component.text(today.year)))
                plugin.server.broadcast(Component.translatable(SeasonalTranslations.FIRST_SUNRISE_INVITE, SUNRISE_COLOR))
            }
            return
        }
        if (!SeasonalEvent.NEW_YEARS_EVE.isActive(today)) return

        val midnight = today.plusDays(1).atStartOfDay()
        val secondsLeft = ChronoUnit.SECONDS.between(now, midnight) + 1
        REMINDERS.forEach { (minutes, key) ->
            if (secondsLeft <= minutes * 60L && secondsLeft > (minutes - 1) * 60L && sentReminders.add("$today/$minutes")) {
                plugin.server.broadcast(Component.translatable(key, COLOR))
            }
        }

        val countdownSeconds = config.value().countdownSeconds.coerceIn(0, MAX_COUNTDOWN_SECONDS)
        if (secondsLeft in 1..countdownSeconds.toLong() && secondsLeft != lastCountdownSecond) {
            lastCountdownSecond = secondsLeft
            plugin.server.onlinePlayers.forEach { player -> player.scheduler.run(plugin, { showCount(player, secondsLeft) }, null) }
        }
    }

    // Runs on the player's region thread
    private fun showCount(player: Player, seconds: Long) {
        if (!player.isOnline) return
        player.showTitle(
            Title.title(
                Component.text(seconds, COLOR),
                Component.translatable(SeasonalTranslations.NEW_YEAR_COUNTDOWN_SUBTITLE, NamedTextColor.GRAY),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(100)),
            )
        )
        player.playSound(Sound.sound(SoundEventKeys.BLOCK_NOTE_BLOCK_BELL, Sound.Source.MASTER, 0.8f, 0.8f))
    }

    // Runs on the player's region thread
    private fun celebrate(player: Player, year: Int) {
        if (!player.isOnline) return
        player.showTitle(
            Title.title(
                Component.translatable(SeasonalTranslations.NEW_YEAR_TITLE, COLOR),
                Component.text(year, NamedTextColor.GOLD),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(4), Duration.ofSeconds(1)),
            )
        )
        player.playSound(Sound.sound(SoundEventKeys.UI_TOAST_CHALLENGE_COMPLETE, Sound.Source.MASTER, 0.8f, 1.0f))
        if (config.value().fireworks) {
            repeat(FIREWORKS_PER_PLAYER) { index ->
                player.scheduler.runDelayed(plugin, { launchFirework(player) }, null, 1L + index * FIREWORK_SPACING_TICKS)
            }
        }
    }

    /** Plays the countdown and greeting for [player] only (`/vtest newyear`). */
    fun testCountdown(player: Player) {
        val countdownSeconds = config.value().countdownSeconds.coerceIn(1, MAX_COUNTDOWN_SECONDS)
        for (second in countdownSeconds downTo 1) {
            player.scheduler.runDelayed(plugin, { showCount(player, second.toLong()) }, null, 1L + (countdownSeconds - second) * 20L)
        }
        player.scheduler.runDelayed(plugin, { celebrate(player, LocalDate.now().year + 1) }, null, 1L + countdownSeconds * 20L)
    }

    private fun sunrise(today: LocalDate) {
        val season = SeasonalEvent.FIRST_SUNRISE.isActive(today)
        for (player in plugin.server.onlinePlayers) {
            // An operator trying out the first sunrise (/vtest sunrise) gets one of their own
            val test = TestIslands.session(player.uniqueId).sunrise
            if (!season && !test) continue
            player.scheduler.run(plugin, { checkSunrise(player, today, test) }, null)
        }
    }

    // Runs on the player's region thread
    private fun checkSunrise(player: Player, today: LocalDate, test: Boolean) {
        if (!player.isOnline) return
        val seen = if (test) TestIslands.session(player.uniqueId).sunriseSeen else hasSeenSunrise(player, today.year)
        if (seen) return

        if (IslandPlayerMap.lookup(player.uniqueId) == null || !isLookingAtSunrise(player)) {
            gazeSeconds.remove(player.uniqueId)
            return
        }

        val gaze = config.value().sunriseGazeSeconds.coerceAtLeast(1)
        val seconds = gazeSeconds.merge(player.uniqueId, 1) { a, b -> a + b } ?: 1
        if (seconds < gaze) {
            player.sendActionBar(Component.translatable(SeasonalTranslations.FIRST_SUNRISE_GAZING, SUNRISE_COLOR, progressBar(seconds, gaze)))
            return
        }

        gazeSeconds.remove(player.uniqueId)
        if (test) {
            // Leaves the player's real record alone
            TestIslands.updateSession(player.uniqueId) { it.copy(sunriseSeen = true) }
        } else {
            player.persistentDataContainer.set(SUNRISE_KEY, PersistentDataType.INTEGER, today.year)
        }

        player.world.spawnParticle(Particle.END_ROD, player.eyeLocation, 24, 0.6, 0.6, 0.6, 0.02)
        player.playSound(Sound.sound(SoundEventKeys.BLOCK_BELL_USE, Sound.Source.PLAYER, 0.8f, 1.2f))
        player.sendActionBar(Component.translatable(SeasonalTranslations.FIRST_SUNRISE_SEEN_ACTION_BAR, SUNRISE_COLOR))
        giveAlbum(player, albumYear(today))
    }

    private fun giveAlbum(player: Player, year: Int) {
        val memories = IslandAlbum.memories(player, year)
        val name = player.name
        plugin.launch {
            try {
                val island = IslandAlbum.IslandRecord.of(player.ownedIsland())
                val album = IslandAlbum.create(name, year, island, memories)
                player.scheduler.run(
                    plugin,
                    {
                        player.inventory.addItem(album).values.forEach { rest -> player.world.dropItemNaturally(player.location, rest) }
                        player.sendMessage(Component.translatable(SeasonalTranslations.FIRST_SUNRISE_ALBUM, SUNRISE_COLOR, Component.text(year)))
                    },
                    null,
                )
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "[Seasonal] Failed to make the island album of ${player.name}", e)
            }
        }
    }

    private fun isLookingAtSunrise(player: Player): Boolean {
        // The player's own time, which is the world's unless an operator set theirs (/vtest sunrise)
        val dayTime = Math.floorMod(player.playerTime, 24_000L)
        if (!MoonSky.isSunInEast(dayTime) || MoonSky.sunElevationDegrees(dayTime) !in SUNRISE_ELEVATION_DEGREES) return false

        val direction = player.location.direction
        if (MoonSky.angleToSun(dayTime, direction.x, direction.y, direction.z) > MAX_ANGLE_TO_SUN_DEGREES) return false

        // Open sky (or glass) above the player's head
        return player.eyeLocation.block.lightFromSky >= FULL_SKY_LIGHT
    }

    private fun hasSeenSunrise(player: Player, year: Int): Boolean =
        player.persistentDataContainer.get(SUNRISE_KEY, PersistentDataType.INTEGER) == year

    private fun progressBar(seconds: Int, total: Int): Component = Component.text()
        .append(Component.text("●".repeat(seconds), SUNRISE_COLOR))
        .append(Component.text("○".repeat((total - seconds).coerceAtLeast(0)), NamedTextColor.DARK_GRAY))
        .build()

    // Runs on the player's region thread
    private fun launchFirework(player: Player) {
        if (!player.isOnline) return
        val location = player.location.add(
            Random.nextDouble(-FIREWORK_SPREAD, FIREWORK_SPREAD),
            Random.nextDouble(FIREWORK_MIN_HEIGHT, FIREWORK_MAX_HEIGHT),
            Random.nextDouble(-FIREWORK_SPREAD, FIREWORK_SPREAD),
        )
        if (!Bukkit.isOwnedByCurrentRegion(location)) return

        player.world.spawn(location, Firework::class.java) { firework ->
            firework.fireworkMeta = firework.fireworkMeta.apply {
                addEffect(
                    FireworkEffect.builder()
                        .with(FIREWORK_TYPES.random())
                        .withColor(FIREWORK_COLORS.shuffled().take(2))
                        .withFade(Color.WHITE)
                        .trail(true)
                        .flicker(Random.nextBoolean())
                        .build()
                )
                power = 0
            }
            firework.ticksToDetonate = Random.nextInt(8, 20)
            firework.persistentDataContainer.set(FIREWORK_KEY, PersistentDataType.BYTE, 1)
        }
    }

    companion object {
        /** The year an album looks back on: the past year in January, the current one otherwise (tests). */
        fun albumYear(today: LocalDate): Int = if (today.month == Month.JANUARY) today.year - 1 else today.year

        private const val CHECK_INTERVAL_TICKS: Long = 5L
        private const val TICKS_PER_SECOND_CHECK: Long = 4L
        private const val MAX_COUNTDOWN_SECONDS: Int = 60
        private const val FIREWORKS_PER_PLAYER: Int = 6
        private const val FIREWORK_SPACING_TICKS: Long = 15L
        private const val FIREWORK_SPREAD: Double = 12.0
        private const val FIREWORK_MIN_HEIGHT: Double = 6.0
        private const val FIREWORK_MAX_HEIGHT: Double = 14.0
        private const val MAX_ANGLE_TO_SUN_DEGREES: Double = 25.0
        private const val FULL_SKY_LIGHT: Byte = 15

        private val SUNRISE_ELEVATION_DEGREES: ClosedFloatingPointRange<Double> = -4.0..25.0
        private val CELEBRATION_WINDOW_END: LocalTime = LocalTime.of(0, 1)

        /** Minutes before midnight and the reminder sent then. */
        private val REMINDERS: List<Pair<Int, String>> = listOf(
            60 to SeasonalTranslations.NEW_YEAR_REMINDER_HOUR,
            5 to SeasonalTranslations.NEW_YEAR_REMINDER_MINUTES,
        )

        val COLOR: TextColor = TextColor.color(0xE74C3C)
        val SUNRISE_COLOR: TextColor = TextColor.color(0xF39C12)

        private val SUNRISE_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "new_year/first_sunrise")
        private val FIREWORK_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "new_year/firework")
        private val FIREWORK_TYPES: List<FireworkEffect.Type> = listOf(
            FireworkEffect.Type.BALL_LARGE,
            FireworkEffect.Type.STAR,
            FireworkEffect.Type.BURST,
        )
        private val FIREWORK_COLORS: List<Color> = listOf(
            Color.fromRGB(0xE74C3C),
            Color.fromRGB(0xF1C40F),
            Color.fromRGB(0xFFFFFF),
            Color.fromRGB(0xF39C12),
            Color.fromRGB(0xFF8FB1),
        )
    }
}
