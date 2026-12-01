package net.azisaba.vanilife.island.seasonal

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.life.SeasonalEvent
import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.key.Key
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap
import java.util.logging.Level

/**
 * The snow sculpture contest of the snow festival ([SeasonalEvent.SNOW_FESTIVAL]).
 *
 * While the festival runs, an owner enters their island ([enter]); from then on every like the island receives
 * ([net.azisaba.vanilife.island.likes.IslandLikes.like], once per visitor and day) is also a vote for its sculpture ([vote]). After the festival the
 * results are announced once ([finishEndedContest]): the top islands get prize score and a trophy, every other island
 * with a vote gets participation score and a memento, both put in the island storage.
 */
internal object SnowSculptureContest {
    private lateinit var plugin: Plugin
    private lateinit var database: Database
    private lateinit var cacheMap: IslandCacheMap
    private lateinit var config: ConfigurationHolder<ContestConfiguration>

    /** Votes of the islands entered in one festival, by island id; only the running festival is kept. */
    private data class Entries(val year: Int, val votes: ConcurrentMap<Long, Int>)

    @Volatile
    private var entries: Entries? = null

    val COLOR: NamedTextColor = NamedTextColor.AQUA

    fun init(plugin: Plugin, database: Database, cacheMap: IslandCacheMap, config: ConfigurationHolder<ContestConfiguration>) {
        this.plugin = plugin
        this.database = database
        this.cacheMap = cacheMap
        this.config = config
    }

    /** The snow festival running on [today], if any. */
    fun runningFestival(today: LocalDate = LocalDate.now()): SeasonalEvent.Occurrence? =
        SeasonalEvent.SNOW_FESTIVAL.occurrenceAt(today)

    enum class EnterResult { ENTERED, ALREADY_ENTERED, NOT_RUNNING, TEST_ISLAND }

    /** Enters [island] in the contest of the running festival. */
    suspend fun enter(island: Island): EnterResult {
        val festival = runningFestival() ?: return EnterResult.NOT_RUNNING
        if (TestIslands.isTest(island.position)) return EnterResult.TEST_ISLAND

        val votes = votesOf(festival.year)
        val id = island.position.toLong()
        if (votes.containsKey(id)) return EnterResult.ALREADY_ENTERED

        val inserted = suspendTransaction(database) {
            val exists = SnowContestEntriesTable.select(SnowContestEntriesTable.votes)
                .where { (SnowContestEntriesTable.festivalYear eq festival.year) and (SnowContestEntriesTable.island eq id) }
                .any()
            if (!exists) {
                SnowContestEntriesTable.insert {
                    it[SnowContestEntriesTable.festivalYear] = festival.year
                    it[SnowContestEntriesTable.island] = id
                    it[SnowContestEntriesTable.votes] = 0
                    it[SnowContestEntriesTable.enteredAtMillis] = System.currentTimeMillis()
                }
            }
            !exists
        }
        votes.putIfAbsent(id, 0)
        if (!inserted) return EnterResult.ALREADY_ENTERED

        island.sendMessage(Component.translatable(SeasonalTranslations.SNOW_CONTEST_ENTERED_ISLAND, COLOR))
        return EnterResult.ENTERED
    }

    /** Votes of [island] in the running festival, or null if it is not entered (or no festival is running). */
    suspend fun votesOf(island: Island): Int? {
        val festival = runningFestival() ?: return null
        return votesOf(festival.year)[island.position.toLong()]
    }

    /**
     * Counts a like on [island] as a vote, if it is entered in the running festival.
     *
     * @return the island's votes after this one, or null if the like is not a vote
     */
    suspend fun vote(island: Island): Int? {
        val festival = runningFestival() ?: return null
        val votes = votesOf(festival.year)
        val id = island.position.toLong()
        if (!votes.containsKey(id)) return null

        val updated = suspendTransaction(database) {
            val entry = (SnowContestEntriesTable.festivalYear eq festival.year) and (SnowContestEntriesTable.island eq id)
            // Incremented in SQL so votes from different players at once are all counted
            SnowContestEntriesTable.update(where = { entry }) {
                it[SnowContestEntriesTable.votes] = SnowContestEntriesTable.votes + 1
            }
            SnowContestEntriesTable.select(SnowContestEntriesTable.votes).where { entry }.single()[SnowContestEntriesTable.votes]
        }
        votes[id] = updated
        return updated
    }

    /** Tells a visitor arriving on [island] that it is in the contest and their like is a vote. */
    suspend fun invite(player: Player, island: Island) {
        if (player.uniqueId == island.owner) return
        val votes = votesOf(island) ?: return
        player.sendMessage(Component.translatable(SeasonalTranslations.SNOW_CONTEST_VISITING, COLOR, votesText(votes)))
    }

    /** One island in the standings of a contest. */
    data class Standing(val rank: Int, val island: Island, val votes: Int)

    /** The islands entered in the festival of [year], most votes first; ties go to the earlier entry. */
    suspend fun standings(year: Int, limit: Int = config.value().listedEntries): List<Standing> {
        val rows = suspendTransaction(database) {
            SnowContestEntriesTable.selectAll()
                .where { SnowContestEntriesTable.festivalYear eq year }
                .orderBy(
                    SnowContestEntriesTable.votes to SortOrder.DESC,
                    SnowContestEntriesTable.enteredAtMillis to SortOrder.ASC,
                )
                .limit(limit.coerceAtLeast(1))
                .map { IslandPosition.fromLong(it[SnowContestEntriesTable.island].value) to it[SnowContestEntriesTable.votes] }
        }
        val islands = rows.mapNotNull { (position, votes) -> cacheMap.lookup(position)?.let { island -> island to votes } }
        return islands.mapIndexed { index, (island, votes) -> Standing(index + 1, island, votes) }
    }

    /**
     * Announces the results of the last snow festival and hands out the prizes, once per festival. Does nothing while
     * a festival runs or when the results of the last one were already announced.
     */
    suspend fun finishEndedContest(today: LocalDate = LocalDate.now()) {
        if (runningFestival(today) != null) return
        val festival = SeasonalEvent.SNOW_FESTIVAL.lastOccurrenceBefore(today)
        val milestone = "snow_contest/${festival.year}/results"

        val firstTime = suspendTransaction(database) {
            val done = SeasonalMilestonesTable.select(SeasonalMilestonesTable.id)
                .where { SeasonalMilestonesTable.id eq milestone }
                .any()
            if (!done) {
                SeasonalMilestonesTable.insert {
                    it[SeasonalMilestonesTable.id] = milestone
                    it[SeasonalMilestonesTable.doneAtMillis] = System.currentTimeMillis()
                }
            }
            !done
        }
        if (!firstTime) return

        val settings = config.value()
        val standings = standings(festival.year, limit = Int.MAX_VALUE).filter { it.votes > 0 }
        plugin.logger.info("[Seasonal] Snow sculpture contest ${festival.year}: ${standings.size} islands got votes")
        if (standings.isEmpty()) return

        plugin.server.broadcast(Component.translatable(SeasonalTranslations.SNOW_CONTEST_RESULTS, COLOR, Component.text(festival.year)))
        standings.take(settings.prizeScores.size).forEach { standing ->
            plugin.server.broadcast(rankLine(standing))
        }

        for (standing in standings) {
            val prize = settings.prizeScores.getOrNull(standing.rank - 1)
            try {
                standing.island.addScore(prize ?: settings.participationScore)
                val memento = if (prize != null) trophy(festival.year, standing.rank) else memento(festival.year)
                val stored = store(standing.island, memento)
                Bukkit.getPlayer(standing.island.owner)?.let { owner ->
                    owner.playSound(Sound.sound(SoundEventKeys.UI_TOAST_CHALLENGE_COMPLETE, Sound.Source.PLAYER, 0.6f, 1.0f))
                    owner.sendMessage(
                        Component.translatable(
                            if (stored) SeasonalTranslations.SNOW_CONTEST_PRIZE_STORED else SeasonalTranslations.SNOW_CONTEST_PRIZE_FULL,
                            COLOR,
                            Component.text(standing.rank),
                            votesText(standing.votes),
                        )
                    )
                }
            } catch (e: Exception) {
                plugin.logger.log(Level.WARNING, "[Seasonal] Failed to give the contest prize to island ${standing.island.position}", e)
            }
        }
    }

    /** A line of the standings, e.g. "1. Snowy Island ♥12". */
    fun rankLine(standing: Standing): Component = Component.text()
        .append(Component.text("${standing.rank}. ", if (standing.rank <= 3) NamedTextColor.GOLD else NamedTextColor.GRAY))
        .append(standing.island.displayName)
        .appendSpace()
        .append(votesText(standing.votes))
        .build()

    fun votesText(votes: Int): Component = Component.translatable(SeasonalTranslations.SNOW_CONTEST_VOTES, NamedTextColor.WHITE, Component.text(votes))

    private suspend fun votesOf(year: Int): ConcurrentMap<Long, Int> {
        entries?.takeIf { it.year == year }?.let { return it.votes }
        val loaded = suspendTransaction(database) {
            SnowContestEntriesTable.select(SnowContestEntriesTable.island, SnowContestEntriesTable.votes)
                .where { SnowContestEntriesTable.festivalYear eq year }
                .associate { it[SnowContestEntriesTable.island].value to it[SnowContestEntriesTable.votes] }
        }
        val votes: ConcurrentMap<Long, Int> = ConcurrentHashMap(loaded)
        entries = Entries(year, votes)
        return votes
    }

    /** Puts [item] in the first empty slot of the island storage; false if the storage is full. */
    private suspend fun store(island: Island, item: ItemStack): Boolean {
        val slot = (0 until island.storageSize).firstOrNull { island.getItem(it).let { stored -> stored == null || stored.isEmpty } }
            ?: return false
        island.setItem(slot, item)
        return true
    }

    private fun trophy(year: Int, rank: Int): ItemStack = ItemStack.of(Material.HEART_OF_THE_SEA).apply {
        setData(
            DataComponentTypes.CUSTOM_NAME,
            Component.translatable(SeasonalTranslations.ITEM_SNOW_CONTEST_TROPHY, NamedTextColor.AQUA, Component.text(year), Component.text(rank))
                .decoration(TextDecoration.ITALIC, false),
        )
        setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
        setData(DataComponentTypes.MAX_STACK_SIZE, 1)
    }

    // Paper that looks like a snowball, so it cannot be thrown away by accident
    private fun memento(year: Int): ItemStack = ItemStack.of(Material.PAPER).apply {
        setData(DataComponentTypes.ITEM_MODEL, Key.key("snowball"))
        setData(
            DataComponentTypes.CUSTOM_NAME,
            Component.translatable(SeasonalTranslations.ITEM_SNOW_CONTEST_MEMENTO, NamedTextColor.WHITE, Component.text(year))
                .decoration(TextDecoration.ITALIC, false),
        )
        setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
        setData(DataComponentTypes.MAX_STACK_SIZE, 1)
    }
}
