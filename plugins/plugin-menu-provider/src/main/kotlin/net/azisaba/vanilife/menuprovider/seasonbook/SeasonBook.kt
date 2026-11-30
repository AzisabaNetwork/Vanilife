package net.azisaba.vanilife.menuprovider.seasonbook

import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.item.ServerItem
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType
import java.time.LocalDate

/**
 * The seasonal book: one page per season and year, listing every server item whose peak season falls in that
 * season. A player fills the page by getting each item while the season lasts; a new page starts every season,
 * so the same season can be filled again the next year.
 *
 * Progress is stored in the player's persistent data container: `vanilife:season_book/<year>/<season>` holds the
 * recorded item keys of that page, and `vanilife:season_book_completed` the ids of completed pages.
 * Must be accessed on the player's owning thread.
 */
object SeasonBook {
    private val COMPLETED_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "season_book_completed")
    private val STRINGS = PersistentDataType.LIST.strings()

    /**
     * A page of the book.
     *
     * @property id the page id, e.g. `2026/fall`; winter belongs to the year it starts in
     */
    data class Page(val id: String, val season: Season, val year: Int) {
        /** Every item to collect on this page, sorted by category and key. */
        fun items(): List<ServerItem> = RegistryAccess.registryAccess()
            .getRegistry(RegistryKey.SERVER_ITEM)
            .filter(::contains)
            .sortedWith(compareBy<ServerItem>({ it.category().ordinal }, { it.key().asString() }))

        fun contains(item: ServerItem): Boolean = item.peakSeason().any { it.season() == season }

        internal val dataKey: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "season_book/$id")
    }

    /** The result of [record] when an item was newly recorded. */
    data class Record(val recorded: Int, val total: Int, val completed: Boolean)

    fun currentPage(date: LocalDate = LocalDate.now()): Page {
        val id = Season.resourceWorldKeyAt(date).value()
        return Page(id = id, season = Season.of(date.month), year = id.substringBefore('/').toInt())
    }

    /** Keys (as strings) of the items recorded on [page]. */
    fun recorded(player: Player, page: Page): Set<String> = player.persistentDataContainer
        .get(page.dataKey, STRINGS)
        .orEmpty()
        .toSet()

    /**
     * Records [item] on [page] for [player].
     *
     * @return the new progress, or null if the item is not on the page or was already recorded
     */
    fun record(player: Player, page: Page, item: ServerItem): Record? {
        if (!page.contains(item)) return null

        val container = player.persistentDataContainer
        val recorded = container.get(page.dataKey, STRINGS).orEmpty()
        val itemKey = item.key().asString()
        if (itemKey in recorded) return null

        val newRecorded = recorded + itemKey
        container.set(page.dataKey, STRINGS, newRecorded)

        val items = page.items()
        val recordedKeys = newRecorded.toSet()
        val count = items.count { it.key().asString() in recordedKeys }
        val completed = count >= items.size && page.id !in completedPages(player)
        if (completed) {
            container.set(COMPLETED_KEY, STRINGS, completedPages(player) + page.id)
        }
        return Record(recorded = count, total = items.size, completed = completed)
    }

    /** Ids of every page the player has completed, oldest first. */
    fun completedPages(player: Player): List<String> = player.persistentDataContainer.get(COMPLETED_KEY, STRINGS).orEmpty()
}
