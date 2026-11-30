package net.azisaba.vanilife.portal.dialog

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.island.teleport
import net.azisaba.vanilife.portal.PortalTranslations
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object ReturnToIslandDialog : KoinComponent {
    private val plugin: Plugin by inject()

    private val ACTION_KEY: Key = Key.key(Vanilife.NAMESPACE, "return_to_island/confirm")

    fun bootstrap(builder: DialogRegistryEntry.Builder) {
        builder
            .base(
                DialogBase.builder(Component.translatable(PortalTranslations.DIALOG_VANILIFE_RETURN))
                    .body(
                        listOf(
                            DialogBody.plainMessage(
                                Component.translatable(PortalTranslations.DIALOG_VANILIFE_RETURN_CONFIRM)
                            )
                        )
                    )
                    .build()
            )
            .type(
                DialogType.confirmation(
                    ActionButton.builder(Component.translatable(PortalTranslations.DIALOG_VANILIFE_RETURN_YES))
                        .action(
                            // A fixed identifier instead of a ClickCallback, which would expire on a long-running server
                            DialogAction.customClick(ACTION_KEY, null)
                        )
                        .build(),
                    ActionButton.builder(Component.translatable(PortalTranslations.DIALOG_VANILIFE_RETURN_NO))
                        .build()
                )
            )
    }

    /** Handles the confirm button's custom click. Returns false if [identifier] is not this dialog's button. */
    fun handleClick(identifier: Key, player: Player): Boolean {
        if (identifier != ACTION_KEY) return false
        plugin.launch { returnToIsland(player) }
        return true
    }

    private suspend fun returnToIsland(player: Player) {
        val island = player.ownedIsland()
        player.teleport(island)
    }
}
