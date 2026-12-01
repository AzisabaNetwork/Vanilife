package net.azisaba.vanilife.island.seasonal

import io.papermc.paper.datacomponent.DataComponentTypes
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.Island
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BookMeta
import org.bukkit.persistence.PersistentDataType
import java.util.Locale

/**
 * The island album handed out on the first sunrise of the year ([NewYear]): a written book looking back on the
 * player's island and what they did in the past year.
 */
internal object IslandAlbum {
    /** What the album shows of the player themselves, read from their data on their own thread ([memories]). */
    data class Memories(val moonViewings: Int, val treasuresFound: Int, val seasonBook: Map<Season, Int>)

    /** What the album shows of the player's island. */
    data class IslandRecord(
        val name: Component,
        val level: Int,
        val stars: Int,
        val likes: Int,
        val visitors: Int,
        val contestVotes: Int?,
    ) {
        companion object {
            suspend fun of(island: Island): IslandRecord = IslandRecord(
                name = island.displayName,
                level = island.level,
                stars = island.stars,
                likes = island.likes,
                visitors = island.visitors().size,
                contestVotes = SnowSculptureContest.votesOf(island),
            )
        }
    }

    // Must run on the player's thread
    fun memories(player: Player, year: Int): Memories {
        val container = player.persistentDataContainer
        val seasonBook = Season.values().associateWith { season ->
            val page = NamespacedKey(Vanilife.NAMESPACE, "season_book/$year/${season.name.lowercase(Locale.ROOT)}")
            container.get(page, PersistentDataType.LIST.strings())?.size ?: 0
        }
        return Memories(
            moonViewings = container.getOrDefault(MOON_COUNT_KEY, PersistentDataType.INTEGER, 0),
            treasuresFound = Integer.bitCount(container.getOrDefault(TREASURES_KEY, PersistentDataType.INTEGER, 0)),
            seasonBook = seasonBook,
        )
    }

    fun create(playerName: String, year: Int, island: IslandRecord, memories: Memories): ItemStack {
        val item = ItemStack.of(Material.WRITTEN_BOOK)
        item.editMeta(BookMeta::class.java) { meta ->
            meta.title(Component.text("Album $year"))
            meta.author(Component.text(playerName))
            meta.addPages(cover(year, playerName, island), islandPage(island), memoriesPage(memories), closingPage(year))
        }
        item.setData(
            DataComponentTypes.CUSTOM_NAME,
            Component.translatable(SeasonalTranslations.ITEM_ISLAND_ALBUM, COLOR, Component.text(year))
                .decoration(TextDecoration.ITALIC, false),
        )
        item.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
        return item
    }

    private fun cover(year: Int, playerName: String, island: IslandRecord): Component = lines(
        Component.translatable(SeasonalTranslations.ALBUM_COVER_TITLE, COLOR, Component.text(year)).decorate(TextDecoration.BOLD),
        Component.empty(),
        island.name,
        Component.translatable(SeasonalTranslations.ALBUM_COVER_OWNER, NamedTextColor.DARK_GRAY, Component.text(playerName, NamedTextColor.BLACK)),
    )

    private fun islandPage(island: IslandRecord): Component = lines(
        Component.translatable(SeasonalTranslations.ALBUM_ISLAND_TITLE, COLOR).decorate(TextDecoration.BOLD),
        Component.empty(),
        entry(SeasonalTranslations.ALBUM_ISLAND_LEVEL, island.level),
        entry(SeasonalTranslations.ALBUM_ISLAND_STARS, island.stars),
        entry(SeasonalTranslations.ALBUM_ISLAND_LIKES, island.likes),
        entry(SeasonalTranslations.ALBUM_ISLAND_VISITORS, island.visitors),
        island.contestVotes?.let { entry(SeasonalTranslations.ALBUM_ISLAND_CONTEST, it) }
            ?: Component.translatable(SeasonalTranslations.ALBUM_ISLAND_NO_CONTEST, NamedTextColor.DARK_GRAY),
    )

    private fun memoriesPage(memories: Memories): Component = lines(
        listOf(
            Component.translatable(SeasonalTranslations.ALBUM_MEMORIES_TITLE, COLOR).decorate(TextDecoration.BOLD),
            Component.empty(),
            entry(SeasonalTranslations.ALBUM_MEMORIES_MOON, memories.moonViewings),
            entry(SeasonalTranslations.ALBUM_MEMORIES_TREASURES, memories.treasuresFound),
            Component.empty(),
            Component.translatable(SeasonalTranslations.ALBUM_MEMORIES_SEASON_BOOK, NamedTextColor.DARK_GRAY),
        ) + memories.seasonBook.map { (season, count) ->
            Component.text()
                .append(Component.text(" ・", NamedTextColor.DARK_GRAY))
                .append(Component.translatable(season, NamedTextColor.BLACK))
                .append(Component.text(" $count", NamedTextColor.BLACK))
                .build()
        }
    )

    private fun closingPage(year: Int): Component =
        Component.translatable(SeasonalTranslations.ALBUM_CLOSING, NamedTextColor.BLACK, Component.text(year + 1))

    private fun entry(key: String, value: Int): Component =
        Component.translatable(key, NamedTextColor.DARK_GRAY, Component.text(value, NamedTextColor.BLACK))

    private fun lines(vararg lines: Component): Component = lines(lines.toList())

    private fun lines(lines: List<Component>): Component = Component.join(JoinConfiguration.newlines(), lines)

    private val COLOR: TextColor = TextColor.color(0xC0392B)
    private val MOON_COUNT_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "moon_viewing/count")
    private val TREASURES_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "five_treasures/found")
}
