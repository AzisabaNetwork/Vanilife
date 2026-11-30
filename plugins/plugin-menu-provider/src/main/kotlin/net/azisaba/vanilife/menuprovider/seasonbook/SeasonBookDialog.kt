package net.azisaba.vanilife.menuprovider.seasonbook

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.body.PlainMessageDialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.item.ServerItem
import net.azisaba.vanilife.menuprovider.MenuProviderTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/** The current page of the [SeasonBook]: what is recorded, what is still missing, and past completed pages. */
internal object SeasonBookDialog {
    private const val BODY_WIDTH: Int = 300

    val TITLE: Component = Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_SEASON_BOOK)

    /** Must be called on the player's owning thread, since it reads the player's book. */
    fun create(player: Player): Dialog {
        val page = SeasonBook.currentPage()
        val items = page.items()
        val recorded = SeasonBook.recorded(player, page)
        val isRecorded = { item: ServerItem -> item.key().asString() in recorded }
        // Missing items first, so what is left to find is at the top
        val sorted = items.sortedBy(isRecorded)
        val count = items.count(isRecorded)
        val completedPages = SeasonBook.completedPages(player)

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(TITLE)
                        .pause(false)
                        .body(
                            buildList {
                                add(
                                    message(
                                        Component.translatable(
                                            MenuProviderTranslations.DIALOG_VANILIFE_SEASON_BOOK_SUMMARY,
                                            NamedTextColor.GRAY,
                                            pageName(page),
                                            Component.text()
                                                .append(Component.text(count, if (count >= items.size) NamedTextColor.GREEN else NamedTextColor.WHITE))
                                                .append(Component.text("/", NamedTextColor.GRAY))
                                                .append(Component.text(items.size, NamedTextColor.WHITE))
                                                .build(),
                                        )
                                    )
                                )
                                add(message(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_SEASON_BOOK_HINT, NamedTextColor.GRAY)))
                                add(
                                    message(
                                        Component.translatable(
                                            MenuProviderTranslations.DIALOG_VANILIFE_SEASON_BOOK_COMPLETED_PAGES,
                                            NamedTextColor.GRAY,
                                            Component.text(completedPages.size, NamedTextColor.GOLD),
                                        )
                                    )
                                )
                                sorted.forEach { item -> add(entry(item, isRecorded(item))) }
                            }
                        )
                        .build()
                )
                .type(DialogType.notice())
        }
    }

    /** e.g. "2026年 秋" */
    fun pageName(page: SeasonBook.Page): Component = Component.translatable(
        MenuProviderTranslations.SEASON_BOOK_PAGE,
        page.season.color(),
        Component.text(page.year),
        Component.translatable(page.season),
    )

    private fun entry(item: ServerItem, recorded: Boolean): DialogBody = DialogBody.item(ItemStack.of(item)).description(
        message(
            Component.text()
                .append(Component.translatable(item, if (recorded) NamedTextColor.WHITE else NamedTextColor.GRAY))
                .appendNewline()
                .append(
                    if (recorded) {
                        Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_SEASON_BOOK_RECORDED, NamedTextColor.GREEN)
                    } else {
                        Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_SEASON_BOOK_MISSING, NamedTextColor.DARK_GRAY)
                    }
                )
                .build()
        )
    ).build()

    private fun message(component: Component): PlainMessageDialogBody = DialogBody.plainMessage(component, BODY_WIDTH)
}
