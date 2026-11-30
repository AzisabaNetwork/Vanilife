package net.azisaba.vanilife.menuprovider.wardrobe

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.menuprovider.MenuProviderTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * The wardrobe screen: change into one of the saved outfits, or wear the held item as a hat.
 * Built each time it is opened, so its click callbacks never outlive it.
 */
internal object WardrobeDialog : KoinComponent {
    private const val BODY_WIDTH: Int = 300
    private const val BUTTON_WIDTH: Int = 280

    val TITLE: Component = Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_WARDROBE)

    private val plugin: Plugin by inject()

    fun create(player: Player): Dialog {
        val buttons = buildList {
            repeat(Wardrobe.OUTFIT_COUNT) { index ->
                add(button(outfitLabel(player, index)) { Wardrobe.changeInto(it, index) })
            }
            add(button(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_WARDROBE_HAT, NamedTextColor.LIGHT_PURPLE)) { Wardrobe.wearHat(it) })
        }

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(TITLE)
                        .pause(false)
                        .body(
                            listOf(
                                DialogBody.plainMessage(
                                    Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_WARDROBE_DESCRIPTION, NamedTextColor.GRAY),
                                    BODY_WIDTH,
                                )
                            )
                        )
                        .build()
                )
                .type(
                    DialogType.multiAction(buttons)
                        .exitAction(button(Component.translatable("gui.done")) { })
                        .columns(1)
                        .build()
                )
        }
    }

    private fun outfitLabel(player: Player, index: Int): Component {
        val items = Wardrobe.outfit(player, index).filterNot { it.isEmpty }
        val contents = if (items.isEmpty()) {
            Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_WARDROBE_EMPTY, NamedTextColor.DARK_GRAY)
        } else {
            Component.join(JoinConfiguration.spaces(), items.map { it.displayName() })
        }
        return Component.translatable(
            MenuProviderTranslations.DIALOG_VANILIFE_WARDROBE_OUTFIT,
            Component.text(index + 1),
            contents,
        )
    }

    /** A button that closes the dialog and runs [action] for the player who clicked it. */
    private fun button(label: Component, action: (Player) -> Unit): ActionButton = ActionButton.builder(label)
        .action(
            DialogAction.customClick(
                { _, audience ->
                    val player = audience as? Player ?: return@customClick
                    player.closeDialog()
                    // Dialog callbacks may run off the player's region thread; inventories must be touched there
                    player.scheduler.run(plugin, { action(player) }, null)
                },
                ClickCallback.Options.builder()
                    .uses(ClickCallback.UNLIMITED_USES)
                    .build()
            )
        )
        .width(BUTTON_WIDTH)
        .build()
}
