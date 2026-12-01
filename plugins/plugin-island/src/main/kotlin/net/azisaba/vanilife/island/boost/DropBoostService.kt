package net.azisaba.vanilife.island.boost

import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.IslandTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.plugin.Plugin
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.Duration
import java.util.UUID

/**
 * Server-wide drop boosts, like the luck boosts of the Life server: a supporter uses a [DropBoostScroll] (or the
 * console runs `/boost start`), and for a while drops of mobs, ores and crops increase for everyone
 * ([DropBoostListener]). Boosts add up to [DropBoostConfiguration.maxPercent].
 *
 * Boosts are kept in the database, so a restart does not cut them short.
 */
internal class DropBoostService(
    private val plugin: Plugin,
    private val database: Database,
    private val config: ConfigurationHolder<DropBoostConfiguration>,
) : Listener, AutoCloseable {
    @Volatile
    private var boosts: List<DropBoost> = loadActive()

    // Serializes the cap check and the insert in activate
    private val mutex: Mutex = Mutex()

    private val task: ScheduledTask = plugin.server.globalRegionScheduler.runAtFixedRate(
        plugin,
        { tick() },
        TICK_INTERVAL,
        TICK_INTERVAL,
    )

    init {
        DropBoostEffects.percent = DropBoost.totalPercent(boosts, System.currentTimeMillis())
    }

    override fun close() {
        task.cancel()
        DropBoostEffects.percent = 0
    }

    /** Boosts that are still running. */
    fun activeBoosts(nowMillis: Long = System.currentTimeMillis()): List<DropBoost> = boosts.filter { it.isActive(nowMillis) }

    /**
     * Starts a boost of [percent] for [minutes] and announces it.
     *
     * @param activatedBy name of the player who used a scroll, or null for the console
     * @param scrollId id of the used scroll; a scroll id that was already used is refused
     */
    suspend fun activate(percent: Int, minutes: Long, activatedBy: String?, scrollId: UUID?): Result {
        require(percent > 0) { "percent must be > 0, but was $percent" }
        require(minutes > 0) { "minutes must be > 0, but was $minutes" }

        val maxPercent = config.value().maxPercent
        val result: Result = mutex.withLock {
            val now = System.currentTimeMillis()
            val current = DropBoost.totalPercent(boosts, now)
            if (current + percent > maxPercent) return@withLock Result.OverCap(maxPercent)

            suspendTransaction<Result>(database) {
                if (scrollId != null && isUsed(scrollId)) return@suspendTransaction Result.AlreadyUsed

                val endsAt = now + Duration.ofMinutes(minutes).toMillis()
                val id = DropBoostsTable.insert {
                    it[DropBoostsTable.scrollId] = scrollId?.toString()
                    it[DropBoostsTable.activatedBy] = activatedBy
                    it[DropBoostsTable.percent] = percent
                    it[DropBoostsTable.startsAtMillis] = now
                    it[DropBoostsTable.endsAtMillis] = endsAt
                }[DropBoostsTable.id]
                Result.Activated(DropBoost(id, percent, now, endsAt, activatedBy), current + percent)
            }.also { result ->
                if (result is Result.Activated) {
                    boosts = activeBoosts(now) + result.boost
                    DropBoostEffects.percent = result.totalPercent
                }
            }
        }

        if (result is Result.Activated) announce(result, minutes)
        return result
    }

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val percent = DropBoostEffects.percent
        if (percent > 0) {
            event.player.sendMessage(
                Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_ONGOING, COLOR, multiplier(percent))
            )
        }
    }

    private fun isUsed(scrollId: UUID): Boolean = DropBoostsTable
        .select(DropBoostsTable.id)
        .where { DropBoostsTable.scrollId eq scrollId.toString() }
        .any()

    private fun announce(result: Result.Activated, minutes: Long) {
        val boost = result.boost
        val name = boost.activatedBy
        val percent = Component.text("+${boost.percent}%", NamedTextColor.WHITE)
        val duration = Component.text(minutes, NamedTextColor.WHITE)
        plugin.server.broadcast(
            if (name != null) {
                Component.translatable(
                    IslandTranslations.ISLAND_DROP_BOOST_USED,
                    COLOR,
                    Component.text(name, NamedTextColor.WHITE),
                    percent,
                    duration,
                    multiplier(result.totalPercent),
                )
            } else {
                Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_STARTED, COLOR, percent, duration, multiplier(result.totalPercent))
            }
        )
    }

    private fun tick() {
        val now = System.currentTimeMillis()
        val current = boosts
        val expired = current.filterNot { it.isActive(now) }
        if (expired.isEmpty()) return

        boosts = current - expired.toSet()
        val total = DropBoost.totalPercent(boosts, now)
        DropBoostEffects.percent = total
        for (boost in expired) {
            plugin.server.broadcast(
                Component.translatable(
                    IslandTranslations.ISLAND_DROP_BOOST_EXPIRED,
                    COLOR,
                    Component.text("+${boost.percent}%", NamedTextColor.WHITE),
                    multiplier(total),
                )
            )
        }
    }

    private fun loadActive(): List<DropBoost> = transaction(database) {
        DropBoostsTable.selectAll()
            .where { DropBoostsTable.endsAtMillis greater System.currentTimeMillis() }
            .map { row ->
                DropBoost(
                    id = row[DropBoostsTable.id],
                    percent = row[DropBoostsTable.percent],
                    startsAtMillis = row[DropBoostsTable.startsAtMillis],
                    endsAtMillis = row[DropBoostsTable.endsAtMillis],
                    activatedBy = row[DropBoostsTable.activatedBy],
                )
            }
    }

    sealed interface Result {
        data class Activated(val boost: DropBoost, val totalPercent: Int) : Result

        /** The boost would raise the total above [maxPercent]. */
        data class OverCap(val maxPercent: Int) : Result

        /** The scroll was already used (it is a copy). */
        data object AlreadyUsed : Result
    }

    companion object {
        val COLOR: TextColor = TextColor.color(0xB98CFF)

        private const val TICK_INTERVAL: Long = 20L

        fun multiplier(percent: Int): Component = Component.text(DropBoost.multiplierOf(percent), NamedTextColor.WHITE)

        fun formatDuration(duration: Duration): Component {
            val minutes = duration.toMinutes().coerceAtLeast(0) + if (duration.toSecondsPart() > 0) 1 else 0
            return Component.translatable(
                IslandTranslations.ISLAND_DROP_BOOST_TIME,
                Component.text(minutes / 60),
                Component.text(minutes % 60),
            )
        }
    }
}
