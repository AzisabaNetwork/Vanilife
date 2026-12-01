package net.azisaba.vanilife.island.festival

import io.papermc.paper.registry.keys.SoundEventKeys
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandTranslations
import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.title.Title
import org.bukkit.Bukkit
import org.bukkit.Color
import org.bukkit.FireworkEffect
import org.bukkit.NamespacedKey
import org.bukkit.entity.Firework
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.Duration
import kotlin.random.Random

/**
 * The island festival: support from players fills one gauge for the whole server ([FestivalGauge]), and each time
 * it fills, everyone enjoys the festival for a while ([FestivalEffects]: more island score and wracks, fireworks at
 * night). Nobody gets a personal advantage for supporting; supporters are thanked by name unless they stay anonymous.
 *
 * Donations come in through [donate], from the `/festival donate` command (Tebex, RCON) or [StripeWebhook].
 * The gauge and every donation are kept in the database, so a restart keeps the festival going.
 */
internal class IslandFestival(
    private val plugin: Plugin,
    private val database: Database,
    private val config: ConfigurationHolder<FestivalConfiguration>,
) : Listener, AutoCloseable {
    @Volatile
    private var gauge: FestivalGauge = loadGauge()

    // Serializes the read-modify-write of the gauge in donate
    private val mutex: Mutex = Mutex()

    @Volatile
    private var wasActive: Boolean = gauge.isActive(System.currentTimeMillis())

    private val bossBar: BossBar = BossBar.bossBar(Component.empty(), 1f, BossBar.Color.PINK, BossBar.Overlay.PROGRESS)

    private var ticks: Long = 0

    private val task: ScheduledTask = plugin.server.globalRegionScheduler.runAtFixedRate(
        plugin,
        { tick() },
        TICK_INTERVAL,
        TICK_INTERVAL,
    )

    init {
        FestivalEffects.apply(wasActive, config.value())
    }

    override fun close() {
        task.cancel()
        FestivalEffects.apply(false, config.value())
        plugin.server.onlinePlayers.forEach { it.hideBossBar(bossBar) }
    }

    /** The gauge as it is now. */
    fun gauge(): FestivalGauge = gauge

    /**
     * Records [donation], fills the gauge and announces it. Starts or extends the festival when the gauge fills.
     *
     * @return false if a donation with the same source and external id was already recorded (a retried notification)
     */
    suspend fun donate(donation: FestivalDonation): Boolean {
        val settings = config.value()
        val durationMillis = Duration.ofHours(settings.durationHours.coerceAtLeast(1)).toMillis()
        val filled: FestivalGauge.Filled = mutex.withLock {
            suspendTransaction(database) {
                if (donation.externalId != null && isRecorded(donation)) return@suspendTransaction null

                val now = System.currentTimeMillis()
                FestivalDonationsTable.insert {
                    it[FestivalDonationsTable.origin] = donation.source
                    it[FestivalDonationsTable.externalId] = donation.externalId
                    it[FestivalDonationsTable.supporterName] = donation.supporterName
                    it[FestivalDonationsTable.amount] = donation.amount
                    it[FestivalDonationsTable.donatedAtMillis] = now
                }
                val result = gauge.fill(donation.amount, settings.goal.coerceAtLeast(1), durationMillis, now)
                FestivalStateTable.update(where = { FestivalStateTable.id eq FestivalStateTable.ROW_ID }) {
                    it[FestivalStateTable.progress] = result.gauge.progress
                    it[FestivalStateTable.endsAtMillis] = result.gauge.endsAtMillis
                    it[FestivalStateTable.festivals] = result.gauge.festivals
                }
                result
            }?.also { gauge = it.gauge }
        } ?: return false

        announce(donation, filled, settings)
        return true
    }

    /** Names of the latest supporters who chose to be shown, newest first and without repeats. */
    suspend fun recentSupporters(limit: Int): List<String> = suspendTransaction(database) {
        FestivalDonationsTable.select(FestivalDonationsTable.supporterName)
            .where { FestivalDonationsTable.supporterName.isNotNull() }
            .orderBy(FestivalDonationsTable.id, SortOrder.DESC)
            .limit(limit.coerceAtLeast(0) * 4)
            .mapNotNull { it[FestivalDonationsTable.supporterName] }
            .distinct()
            .take(limit)
    }

    /** Remaining festival time, or null if the festival is not on. */
    fun remaining(nowMillis: Long = System.currentTimeMillis()): Duration? =
        gauge.takeIf { it.isActive(nowMillis) }?.let { Duration.ofMillis(it.endsAtMillis - nowMillis) }

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val remaining = remaining() ?: return
        val player = event.player
        player.showBossBar(bossBar)
        player.sendMessage(
            Component.translatable(
                IslandTranslations.ISLAND_FESTIVAL_ONGOING,
                COLOR,
                formatDuration(remaining),
                Component.text(FestivalDonation.formatMultiplier(config.value().scoreMultiplier)),
            )
        )
    }

    // Our fireworks are only for show
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun onEntityDamageByEntity(event: EntityDamageByEntityEvent) {
        val firework = event.damager as? Firework ?: return
        if (firework.persistentDataContainer.has(FIREWORK_KEY, PersistentDataType.BYTE)) {
            event.isCancelled = true
        }
    }

    private fun isRecorded(donation: FestivalDonation): Boolean = FestivalDonationsTable
        .select(FestivalDonationsTable.id)
        .where { (FestivalDonationsTable.origin eq donation.source) and (FestivalDonationsTable.externalId eq donation.externalId) }
        .any()

    private fun announce(donation: FestivalDonation, filled: FestivalGauge.Filled, config: FestivalConfiguration) {
        val gaugeText = gaugeBar(filled.gauge.fraction(config.goal))
        val name = donation.supporterName
        plugin.server.broadcast(
            if (name != null) {
                Component.translatable(
                    IslandTranslations.ISLAND_FESTIVAL_SUPPORT_RECEIVED,
                    COLOR,
                    Component.text(name, NamedTextColor.WHITE),
                    gaugeText,
                )
            } else {
                Component.translatable(IslandTranslations.ISLAND_FESTIVAL_SUPPORT_RECEIVED_ANONYMOUS, COLOR, gaugeText)
            }
        )
        if (filled.fills == 0) return

        val hours = Component.text(config.durationHours * filled.fills)
        if (wasActive) {
            plugin.server.broadcast(Component.translatable(IslandTranslations.ISLAND_FESTIVAL_EXTENDED, COLOR, hours))
            return
        }

        // Started; tick() takes it from here
        wasActive = true
        FestivalEffects.apply(true, config)
        plugin.server.broadcast(
            Component.translatable(
                IslandTranslations.ISLAND_FESTIVAL_STARTED,
                COLOR,
                hours,
                Component.text(FestivalDonation.formatMultiplier(config.scoreMultiplier)),
            )
        )
        val title = Title.title(
            Component.translatable(IslandTranslations.ISLAND_FESTIVAL_TITLE, COLOR),
            Component.translatable(IslandTranslations.ISLAND_FESTIVAL_TITLE_SUBTITLE, NamedTextColor.WHITE),
        )
        for (player in plugin.server.onlinePlayers) {
            player.scheduler.run(
                plugin,
                {
                    player.showTitle(title)
                    player.playSound(Sound.sound(SoundEventKeys.UI_TOAST_CHALLENGE_COMPLETE, Sound.Source.MASTER, 1f, 1f))
                    player.showBossBar(bossBar)
                },
                null,
            )
        }
    }

    private fun tick() {
        val settings = config.value()
        val now = System.currentTimeMillis()
        val active = gauge.isActive(now)
        FestivalEffects.apply(active, settings)

        if (!active) {
            if (wasActive) {
                wasActive = false
                plugin.server.broadcast(Component.translatable(IslandTranslations.ISLAND_FESTIVAL_ENDED, COLOR))
                plugin.server.onlinePlayers.forEach { player ->
                    player.scheduler.run(plugin, { player.hideBossBar(bossBar) }, null)
                }
            }
            return
        }

        wasActive = true
        val remaining = Duration.ofMillis(gauge.endsAtMillis - now)
        val total = Duration.ofHours(settings.durationHours.coerceAtLeast(1))
        bossBar.name(Component.translatable(IslandTranslations.ISLAND_FESTIVAL_BOSS_BAR, COLOR, formatDuration(remaining)))
        bossBar.progress((remaining.toMillis().toDouble() / total.toMillis()).coerceIn(0.0, 1.0).toFloat())

        ticks++
        if (settings.fireworks && ticks % FIREWORK_INTERVAL_SECONDS == 0L) {
            for (player in plugin.server.onlinePlayers) {
                player.scheduler.run(plugin, { launchFirework(player) }, null)
            }
        }
    }

    // Runs on the player's region thread
    private fun launchFirework(player: Player) {
        if (!player.isOnline || IslandPlayerMap.lookup(player.uniqueId) == null) return
        if (player.world.time !in NIGHT_START..NIGHT_END || Random.nextDouble() > FIREWORK_CHANCE) return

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
                        .trail(Random.nextBoolean())
                        .flicker(Random.nextBoolean())
                        .build()
                )
                power = 0
            }
            firework.ticksToDetonate = Random.nextInt(8, 20)
            firework.persistentDataContainer.set(FIREWORK_KEY, PersistentDataType.BYTE, 1)
        }
    }

    private fun loadGauge(): FestivalGauge = transaction(database) {
        val row = FestivalStateTable.selectAll().where { FestivalStateTable.id eq FestivalStateTable.ROW_ID }.singleOrNull()
        if (row == null) {
            FestivalStateTable.insert {
                it[FestivalStateTable.id] = FestivalStateTable.ROW_ID
                it[FestivalStateTable.progress] = 0
                it[FestivalStateTable.endsAtMillis] = 0
                it[FestivalStateTable.festivals] = 0
            }
            FestivalGauge.EMPTY
        } else {
            FestivalGauge(row[FestivalStateTable.progress], row[FestivalStateTable.endsAtMillis], row[FestivalStateTable.festivals])
        }
    }

    companion object {
        val COLOR: TextColor = TextColor.color(0xFF9E7A)

        private const val TICK_INTERVAL: Long = 20L
        private const val GAUGE_LENGTH: Int = 10
        private const val FIREWORK_INTERVAL_SECONDS: Long = 6
        private const val FIREWORK_CHANCE: Double = 0.6
        private const val FIREWORK_SPREAD: Double = 14.0
        private const val FIREWORK_MIN_HEIGHT: Double = 12.0
        private const val FIREWORK_MAX_HEIGHT: Double = 22.0
        private const val NIGHT_START: Long = 13_000
        private const val NIGHT_END: Long = 23_000

        private val FIREWORK_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "festival/firework")
        private val FIREWORK_TYPES: List<FireworkEffect.Type> =
            listOf(FireworkEffect.Type.BALL, FireworkEffect.Type.BALL_LARGE, FireworkEffect.Type.BURST, FireworkEffect.Type.STAR)
        private val FIREWORK_COLORS: List<Color> = listOf(
            Color.fromRGB(0xFF5E5E),
            Color.fromRGB(0xFFB347),
            Color.fromRGB(0xFFE066),
            Color.fromRGB(0x7AE582),
            Color.fromRGB(0x6EC6FF),
            Color.fromRGB(0xC792EA),
            Color.fromRGB(0xFF9ECD),
        )

        fun gaugeBar(fraction: Double): Component {
            val lit = (fraction * GAUGE_LENGTH).toInt().coerceIn(0, GAUGE_LENGTH)
            return Component.text()
                .append(Component.text("■".repeat(lit), COLOR))
                .append(Component.text("□".repeat(GAUGE_LENGTH - lit), NamedTextColor.DARK_GRAY))
                .append(Component.text(" ${(fraction * 100).toInt()}%", NamedTextColor.WHITE))
                .build()
        }

        fun formatDuration(duration: Duration): Component {
            val minutes = duration.toMinutes().coerceAtLeast(0) + if (duration.toSecondsPart() > 0) 1 else 0
            return Component.translatable(
                IslandTranslations.ISLAND_FESTIVAL_TIME,
                Component.text(minutes / 60),
                Component.text(minutes % 60),
            )
        }
    }
}
