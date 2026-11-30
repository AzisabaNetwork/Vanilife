package net.azisaba.vanilife.island.dialog

import com.github.shynixn.mccoroutine.folia.entityDispatcher
import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandFonts
import net.azisaba.vanilife.island.IslandItems
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.teleport
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Asks the player to confirm spending one travel ticket to visit [Island]. */
internal object TravelTicketUseDialog : KoinComponent {
    val TITLE: Component = Component.text()
        .append(
            Component.text(IslandFonts.IslandIcons.TRAVEL_TICKET, NamedTextColor.WHITE)
                .shadowColor(ShadowColor.none())
                .font(IslandFonts.ISLAND_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_USE))
        .build()

    private val plugin: Plugin by inject()

    fun create(island: Island): Dialog = Dialog.create { builder ->
        builder.empty()
            .base(
                DialogBase.builder(TITLE)
                    .body(
                        listOf(
                            DialogBody.plainMessage(
                                Component.translatable(
                                    IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_USE_MESSAGE,
                                    island.displayName,
                                )
                            )
                        )
                    )
                    .build()
            )
            .type(DialogType.confirmation(yesButton(island), noButton()))
    }

    private fun yesButton(island: Island): ActionButton = ActionButton.builder(
        Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_USE_YES)
    ).action(
        DialogAction.customClick(
            { _, audience ->
                val player = audience as? Player ?: return@customClick
                plugin.launch(plugin.entityDispatcher(player)) {
                    // The ticket is looked up again here: the player may have dropped or moved it while the dialog was open
                    if (!player.gameMode.isInvulnerable && !consumeTicket(player)) {
                        player.sendMessage(
                            Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_USE_MISSING, NamedTextColor.RED)
                        )
                        return@launch
                    }
                    player.teleport(island)
                }
            },
            ClickCallback.Options.builder().build()
        )
    ).build()

    private fun noButton(): ActionButton = ActionButton.builder(
        Component.translatable(IslandTranslations.DIALOG_VANILIFE_TRAVEL_TICKET_USE_NO)
    ).build()

    /** Removes one travel ticket from the player's inventory, preferring the main hand. */
    private fun consumeTicket(player: Player): Boolean {
        val inventory = player.inventory
        val slots = listOf(inventory.heldItemSlot) + (0 until inventory.size).filter { it != inventory.heldItemSlot }
        for (slot in slots) {
            val item = inventory.getItem(slot) ?: continue
            if (!item.isOf(IslandItems.TRAVEL_TICKET)) continue

            inventory.setItem(slot, if (item.amount > 1) item.subtract() else null)
            return true
        }
        return false
    }
}
