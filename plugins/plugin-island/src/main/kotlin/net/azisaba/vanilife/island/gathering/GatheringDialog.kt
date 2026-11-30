package net.azisaba.vanilife.island.gathering

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.dialog.IslandInfoDialog
import net.azisaba.vanilife.island.ownedIsland
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Lists open gatherings to join, and opens or closes the gathering on the player's own island.
 * Built each time it is opened, so its click callbacks never outlive it.
 */
object GatheringDialog : KoinComponent {
    private const val BODY_WIDTH: Int = 300
    private const val BUTTON_WIDTH: Int = 250

    val TITLE: Component = Component.text()
        .append(Component.text("☆ ", IslandGatherings.COLOR))
        .append(Component.translatable(IslandTranslations.DIALOG_VANILIFE_GATHERING))
        .build()

    private val plugin: Plugin by inject()

    suspend fun create(player: Player): Dialog {
        val ownIsland = player.ownedIsland()
        val gatherings = IslandGatherings.openIslands()

        val body = buildList {
            add(message(Component.translatable(IslandTranslations.DIALOG_VANILIFE_GATHERING_DESCRIPTION, NamedTextColor.GRAY)))
            if (gatherings.isEmpty()) {
                add(message(Component.translatable(IslandTranslations.DIALOG_VANILIFE_GATHERING_EMPTY, NamedTextColor.GRAY)))
            }
        }

        val buttons = buildList {
            add(
                if (IslandGatherings.isOpen(ownIsland.position)) {
                    button(Component.translatable(IslandTranslations.DIALOG_VANILIFE_GATHERING_CLOSE)) { IslandGatherings.close(it) }
                } else {
                    button(Component.translatable(IslandTranslations.DIALOG_VANILIFE_GATHERING_OPEN, IslandGatherings.COLOR)) {
                        IslandGatherings.open(it)
                    }
                }
            )
            gatherings.forEach { island ->
                add(button(entryLabel(island)) { IslandGatherings.join(it, island.position) })
            }
        }

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(TITLE)
                        .pause(false)
                        .body(body)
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

    private fun entryLabel(island: Island): Component {
        val ownerName = Bukkit.getOfflinePlayer(island.owner).name ?: island.owner.toString().take(8)
        return Component.text()
            .append(Component.text("☆ ", IslandGatherings.COLOR))
            .append(IslandInfoDialog.level(island))
            .appendSpace()
            .append(island.displayName)
            .appendSpace()
            .append(Component.text("($ownerName)", NamedTextColor.GRAY))
            .appendSpace()
            .append(
                Component.translatable(
                    IslandTranslations.DIALOG_VANILIFE_GATHERING_ENTRY,
                    NamedTextColor.GRAY,
                    Component.text(IslandPlayerMap.collect(island).size, NamedTextColor.WHITE),
                    Component.text(IslandGatherings.remainingMinutes(island.position), NamedTextColor.WHITE),
                )
            )
            .build()
    }

    private fun message(component: Component): DialogBody = DialogBody.plainMessage(component, BODY_WIDTH)

    /** A button that closes the dialog and runs [action] for the player who clicked it. */
    private fun button(label: Component, action: suspend (Player) -> Unit): ActionButton = ActionButton.builder(label)
        .action(
            DialogAction.customClick(
                { _, audience ->
                    val player = audience as? Player ?: return@customClick
                    player.closeDialog()
                    plugin.launch { action(player) }
                },
                ClickCallback.Options.builder()
                    .uses(ClickCallback.UNLIMITED_USES)
                    .build()
            )
        )
        .width(BUTTON_WIDTH)
        .build()
}
