package net.azisaba.vanilife.fishing.book

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.fishing.FishType
import net.azisaba.vanilife.fishing.FishingTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/** The fish book: every fish type, with the player's catch record and when each fish is in season. */
object FishBookDialog {
    val TITLE: Component = Component.translatable(FishingTranslations.DIALOG_VANILIFE_FISH_BOOK)

    /** Must be called on the player's owning thread, since it reads the player's fishing log. */
    fun create(player: Player): Dialog {
        val now = Season.Sub.now()
        val fishTypes = FishType.allTypes().sortedWith(
            compareByDescending<FishType> { now in it.peakSeason }.thenBy { it.translationKey },
        )
        val entries = fishTypes.associateWith { FishingLog.entry(player, it) }

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(TITLE)
                        .body(
                            buildList {
                                add(summary(caught = entries.values.count { it != null }, total = fishTypes.size))
                                for ((fishType, entry) in entries) {
                                    add(if (entry != null) caught(fishType, entry) else uncaught(fishType))
                                }
                            }
                        )
                        .build()
                )
                .type(DialogType.notice())
        }
    }

    private fun summary(caught: Int, total: Int): DialogBody = DialogBody.plainMessage(
        Component.translatable(
            FishingTranslations.DIALOG_VANILIFE_FISH_BOOK_SUMMARY,
            Component.text()
                .append(Component.text(caught, NamedTextColor.GREEN))
                .append(Component.text("/", NamedTextColor.GRAY))
                .append(Component.text(total))
                .build(),
        )
    )

    private fun caught(fishType: FishType, entry: FishingLog.Entry): DialogBody = DialogBody.item(
        ItemStack.of(fishType.unwrapItem())
    ).description(
        DialogBody.plainMessage(
            Component.text()
                .append(Component.translatable(fishType))
                .append(Component.newline())
                .append(
                    Component.translatable(
                        FishingTranslations.DIALOG_VANILIFE_FISH_BOOK_RECORD,
                        NamedTextColor.GRAY,
                        Component.text(entry.count, NamedTextColor.WHITE),
                        Component.text(entry.firstCaught.toString(), NamedTextColor.WHITE),
                    )
                )
                .append(Component.newline())
                .append(season(fishType))
                .build()
        )
    ).build()

    private fun uncaught(fishType: FishType): DialogBody = DialogBody.item(
        ItemStack.of(Material.COD).apply {
            setData(
                DataComponentTypes.ITEM_NAME,
                Component.text("???", NamedTextColor.DARK_GRAY, TextDecoration.OBFUSCATED),
            )
        }
    ).description(
        DialogBody.plainMessage(
            Component.text()
                .append(Component.text("???", NamedTextColor.GRAY))
                .append(Component.newline())
                .append(season(fishType))
                .build()
        )
    ).build()

    // Reuses the "in season" / "in season in N months" line that item lore shows
    private fun season(fishType: FishType): Component =
        Component.translatable(fishType.unwrapItem().translationKey() + ".season")
}
