package net.azisaba.vanilife.menuprovider.dialog

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.item.ServerItem
import net.azisaba.vanilife.menuprovider.MenuProviderTranslations
import net.azisaba.vanilife.registry.data.ServerItemCategory
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.inventory.ItemStack

/** Lists every server item that is in its peak season right now, grouped by category. */
internal object InSeasonDialog {
    val TITLE: Component = Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_IN_SEASON)

    private val CATEGORY_ORDER: List<ServerItemCategory> = listOf(
        ServerItemCategory.FISH,
        ServerItemCategory.VEGETABLE,
        ServerItemCategory.FRUIT,
    )

    fun create(now: Season.Sub = Season.Sub.now()): Dialog {
        val inSeason = RegistryAccess.registryAccess()
            .getRegistry(RegistryKey.SERVER_ITEM)
            .filter { now in it.peakSeason() }
            .groupBy(ServerItem::category)
        val categories = CATEGORY_ORDER.filter(inSeason::containsKey) +
            inSeason.keys.filterNot(CATEGORY_ORDER::contains).sortedBy(ServerItemCategory::ordinal)

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(TITLE)
                        .body(
                            buildList {
                                add(
                                    DialogBody.plainMessage(
                                        Component.translatable(
                                            MenuProviderTranslations.DIALOG_VANILIFE_IN_SEASON_SUMMARY,
                                            Component.translatable(now, now.season().color()),
                                        )
                                    )
                                )
                                if (categories.isEmpty()) {
                                    add(
                                        DialogBody.plainMessage(
                                            Component.translatable(
                                                MenuProviderTranslations.DIALOG_VANILIFE_IN_SEASON_NONE,
                                                NamedTextColor.GRAY,
                                            )
                                        )
                                    )
                                }
                                for (category in categories) {
                                    add(
                                        DialogBody.plainMessage(
                                            Component.translatable(category, category.color(), TextDecoration.BOLD)
                                        )
                                    )
                                    inSeason.getValue(category)
                                        .sortedBy { it.key().asString() }
                                        .forEach { item ->
                                            add(
                                                DialogBody.item(ItemStack.of(item))
                                                    .description(DialogBody.plainMessage(Component.translatable(item)))
                                                    .build()
                                            )
                                        }
                                }
                            }
                        )
                        .build()
                )
                .type(DialogType.notice())
        }
    }
}
