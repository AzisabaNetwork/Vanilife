package net.azisaba.vanilife.island.dialog

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.input.DialogInput
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandFeature
import net.azisaba.vanilife.island.IslandFonts
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.gathering.IslandGatherings
import net.azisaba.vanilife.island.likes.IslandLikes
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.island.teleport
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor
import net.kyori.adventure.text.`object`.ObjectContents
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Lists other islands and teleports the player to the one they pick.
 *
 * Opened in two ways:
 * - from the menu ([create]), which requires [IslandFeature.VISIT_OTHER_ISLANDS] on the player's own island;
 * - by using a travel ticket ([createWithTicket]), which skips the level requirement and consumes one ticket
 *   after the player confirms the destination in [TravelTicketUseDialog].
 */
object TravelDialog : KoinComponent {
    private const val QUERY_INPUT: String = "query"
    private const val BUTTON_WIDTH: Int = 200

    val TITLE: Component = Component.text()
        .append(
            Component.text(IslandFonts.IslandIcons.TRAVEL, NamedTextColor.WHITE)
                .shadowColor(ShadowColor.none())
                .font(IslandFonts.ISLAND_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(IslandTranslations.ISLAND_FEATURE_VISIT_OTHER_ISLANDS))
        .build()

    val TICKET_TITLE: Component = Component.text()
        .append(
            Component.text(IslandFonts.IslandIcons.TRAVEL_TICKET, NamedTextColor.WHITE)
                .shadowColor(ShadowColor.none())
                .font(IslandFonts.ISLAND_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET))
        .build()

    private val cacheMap: IslandCacheMap by inject()
    private val plugin: Plugin by inject()

    /** The travel dialog opened from the menu. Locked until the player's island reaches the required level. */
    suspend fun create(player: Player): Dialog = create(player, useTicket = false, query = null)

    /** The travel dialog opened with a travel ticket. Available at any island level. */
    suspend fun createWithTicket(player: Player): Dialog = create(player, useTicket = true, query = null)

    private suspend fun create(player: Player, useTicket: Boolean, query: String?): Dialog {
        val ownIsland = player.ownedIsland()
        if (!useTicket && !ownIsland.isEnabled(IslandFeature.VISIT_OTHER_ISLANDS)) {
            return createLockedDialog()
        }

        val candidates = candidates(ownIsland)
        if (candidates.isEmpty()) {
            return createEmptyDialog(useTicket)
        }

        val results = if (query == null) candidates else searchResults(candidates, ownIsland, query)

        val header = if (query == null) {
            Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_DESCRIPTION)
        } else {
            Component.translatable(
                IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH,
                Component.text(query, NamedTextColor.AQUA),
                Component.text(results.size, if (results.isNotEmpty()) NamedTextColor.GRAY else NamedTextColor.RED),
            )
        }

        val buttons = buildList {
            add(searchButton(player, useTicket))
            results.forEach { add(islandButton(it, useTicket)) }
        }

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(if (useTicket) TICKET_TITLE else TITLE)
                        .body(listOf(DialogBody.plainMessage(header)))
                        .inputs(
                            listOf(
                                DialogInput.text(
                                    QUERY_INPUT,
                                    Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_BOX)
                                ).initial(query ?: "").build()
                            )
                        )
                        .build()
                )
                .type(
                    DialogType.multiAction(buttons)
                        .exitAction(if (query == null) doneButton() else backButton(player, useTicket))
                        .columns(1)
                        .build()
                )
        }
    }

    /** Other islands: those with an open gathering first, then the most crowded, then the most liked. */
    private suspend fun candidates(ownIsland: Island): List<Island> {
        val islands = LinkedHashMap<IslandPosition, Island>()
        cacheMap.listIslands().forEach { islands[it.position] = it }
        cacheMap.forEach { islands.putIfAbsent(it.position, it) }

        return islands.values
            .filter { it.position != ownIsland.position && !TestIslands.isTest(it.position) }
            .sortedWith(
                compareByDescending<Island> { IslandGatherings.isOpen(it.position) }
                    .thenByDescending { IslandPlayerMap.collect(it).size }
                    .thenByDescending(Island::likes)
                    .thenByDescending(Island::level)
                    .thenByDescending(Island::stars)
                    .thenByDescending(Island::score)
            )
    }

    /**
     * Candidates matching [query], plus the island of the player named exactly [query]: the list only holds the most
     * advanced, most liked and loaded islands, and a friend's island is often none of them.
     */
    private suspend fun searchResults(candidates: List<Island>, ownIsland: Island, query: String): List<Island> {
        val named = Bukkit.getOfflinePlayerIfCached(query)
            ?.let { cacheMap.lookup(it.uniqueId) }
            ?.takeIf { island -> island.position != ownIsland.position && candidates.none { it.position == island.position } }
        return listOfNotNull(named) + candidates.filter { it.matches(query) }
    }

    private fun Island.matches(query: String): Boolean {
        val ownerName = Bukkit.getOfflinePlayer(owner).name.orEmpty()
        val displayName = PlainTextComponentSerializer.plainText().serialize(displayName)
        return ownerName.contains(query, ignoreCase = true) || displayName.contains(query, ignoreCase = true)
    }

    private fun createLockedDialog(): Dialog {
        val requiredLevel = IslandFeature.VISIT_OTHER_ISLANDS.requiredLevel
        val levelComponent = Component.text()
            .color(NamedTextColor.WHITE)
            .append(
                Component.text(IslandFonts.LevelIcons.levelOf(requiredLevel))
                    .font(IslandFonts.LEVEL_ICONS)
                    .shadowColor(ShadowColor.none())
            )
            .append(Component.text(requiredLevel))
            .build()

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(TITLE)
                        .body(
                            listOf(
                                DialogBody.plainMessage(
                                    Component.translatable(
                                        IslandTranslations.DIALOG_VANILIFE_TRAVEL_LOCKED,
                                        NamedTextColor.GRAY,
                                        levelComponent,
                                    )
                                ),
                                DialogBody.plainMessage(
                                    Component.translatable(
                                        IslandTranslations.DIALOG_VANILIFE_TRAVEL_LOCKED_TICKET_HINT,
                                        NamedTextColor.GRAY,
                                    )
                                ),
                            )
                        )
                        .build()
                )
                .type(DialogType.notice())
        }
    }

    private fun createEmptyDialog(useTicket: Boolean): Dialog = Dialog.create { builder ->
        builder.empty()
            .base(
                DialogBase.builder(if (useTicket) TICKET_TITLE else TITLE)
                    .body(
                        listOf(
                            DialogBody.plainMessage(
                                Component.translatable(
                                    IslandTranslations.DIALOG_VANILIFE_TRAVEL_EMPTY,
                                    NamedTextColor.GRAY,
                                )
                            )
                        )
                    )
                    .build()
            )
            .type(DialogType.notice())
    }

    private suspend fun islandButton(island: Island, useTicket: Boolean): ActionButton {
        val ownerName = Bukkit.getOfflinePlayer(island.owner).name ?: island.owner.toString().take(8)
        val label = Component.text()
            .append(IslandInfoDialog.level(island))
            .appendSpace()
            .append(island.displayName)
            .appendSpace()
            .append(Component.text("($ownerName)", NamedTextColor.GRAY))
            .also { builder ->
                if (island.likes > 0) {
                    builder.appendSpace().append(IslandLikes.likes(island.likes))
                }
                if (IslandGatherings.isOpen(island.position)) {
                    builder.appendSpace().append(
                        Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_GATHERING, IslandGatherings.COLOR)
                    )
                }
            }
            .build()

        return ActionButton.builder(label)
            .tooltip(islandTooltip(island, ownerName))
            .action(
                DialogAction.customClick(
                    { _, audience ->
                        val visitor = audience as? Player ?: return@customClick
                        if (useTicket) {
                            visitor.showDialog(TravelTicketUseDialog.create(island))
                            return@customClick
                        }

                        visitor.closeDialog()
                        plugin.launch {
                            visitor.teleport(island)
                        }
                    },
                    ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
                )
            )
            .width(BUTTON_WIDTH)
            .build()
    }

    private suspend fun islandTooltip(island: Island, ownerName: String): Component = Component.text()
        .append(
            Component.translatable(
                IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_LEVEL,
                NamedTextColor.GRAY,
                IslandInfoDialog.level(island),
            )
        )
        .appendNewline()
        .append(
            Component.translatable(
                IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_VISITORS,
                NamedTextColor.GRAY,
                Component.text()
                    .color(NamedTextColor.WHITE)
                    .append(
                        Component.text(IslandFonts.IslandIcons.VISITORS)
                            .font(IslandFonts.ISLAND_ICONS)
                            .shadowColor(ShadowColor.none())
                    )
                    .append(Component.text(island.visitors().size))
                    .build(),
            )
        )
        .appendNewline()
        .append(
            Component.translatable(
                IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_LIKES,
                NamedTextColor.GRAY,
                IslandLikes.likes(island.likes),
            )
        )
        .appendNewline()
        .append(
            Component.translatable(
                IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_OWNER,
                NamedTextColor.GRAY,
                Component.text()
                    .color(NamedTextColor.WHITE)
                    .append(
                        Component.`object`(ObjectContents.playerHead(island.owner))
                            .shadowColor(ShadowColor.none())
                    )
                    .appendSpace()
                    .append(Component.text(ownerName))
                    .build(),
            )
        )
        .build()

    private fun searchButton(player: Player, useTicket: Boolean): ActionButton = ActionButton.builder(
        Component.text()
            .append(
                Component.text(IslandFonts.IslandIcons.SEARCH, NamedTextColor.WHITE)
                    .font(IslandFonts.ISLAND_ICONS)
                    .shadowColor(ShadowColor.none())
            )
            .appendSpace()
            .append(Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_APPLY_FILTER))
            .build()
    ).action(
        DialogAction.customClick(
            { response, audience ->
                val query = response.getText(QUERY_INPUT)?.trim()?.takeIf(String::isNotEmpty)
                plugin.launch {
                    audience.showDialog(create(player, useTicket, query))
                }
            },
            ClickCallback.Options.builder()
                .uses(ClickCallback.UNLIMITED_USES)
                .build()
        )
    ).width(BUTTON_WIDTH).build()

    private fun backButton(player: Player, useTicket: Boolean): ActionButton =
        ActionButton.builder(Component.translatable("gui.back"))
            .action(
                DialogAction.customClick(
                    { _, _ ->
                        plugin.launch {
                            player.showDialog(create(player, useTicket, query = null))
                        }
                    },
                    ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
                )
            )
            .width(BUTTON_WIDTH)
            .build()

    private fun doneButton(): ActionButton = ActionButton.builder(Component.translatable("gui.done"))
        .action(
            DialogAction.customClick(
                { _, audience -> audience.closeDialog() },
                ClickCallback.Options.builder()
                    .uses(ClickCallback.UNLIMITED_USES)
                    .build()
            )
        )
        .width(BUTTON_WIDTH)
        .build()
}
