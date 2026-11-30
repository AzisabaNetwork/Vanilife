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
import net.azisaba.vanilife.island.IslandSpawnPointFinder
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.world.IslandsWorld
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object SpawnLocationDialog : KoinComponent {
    val TITLE: Component = Component.text()
        .append(
            Component.text(IslandFonts.IslandIcons.SPAWN_LOCATION)
                .shadowColor(ShadowColor.none())
                .font(IslandFonts.ISLAND_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(IslandTranslations.DIALOG_VANILIFE_SPAWN_LOCATION))
        .build()

    private val plugin: Plugin by inject()

    fun create(island: Island): Dialog = Dialog.create { builder ->
        builder.empty()
            .base(
                DialogBase.builder(TITLE)
                    .body(
                        listOf(
                            DialogBody.plainMessage(Component.translatable(IslandTranslations.DIALOG_VANILIFE_SPAWN_LOCATION_DESCRIPTION))
                        )
                    )
                    .build()
            )
            .type(
                DialogType.confirmation(
                    yesButton(island),
                    ActionButton.builder(Component.translatable("gui.no")).build(),
                )
            )
    }

    private fun isOnIsland(island: Island, location: Location): Boolean {
        if (location.world !is IslandsWorld) return false
        val position = island.position
        return location.blockX in position.minBlockX()..position.maxBlockX() &&
            location.blockZ in position.minBlockZ()..position.maxBlockZ()
    }

    private fun yesButton(island: Island): ActionButton = ActionButton.builder(Component.translatable("gui.yes"))
        .action(
            DialogAction.customClick(
                { _, audience ->
                    val player = audience as? Player ?: return@customClick
                    player.closeDialog()
                    // The location must be read on the player's own thread
                    plugin.launch(plugin.entityDispatcher(player)) {
                        val location = player.location
                        // The spawn point is stored relative to the island, so it must be on the island itself and
                        // somewhere players can stand; otherwise logins and "Return to Island" end up elsewhere
                        if (!isOnIsland(island, location) || !IslandSpawnPointFinder.isSafe(location)) {
                            player.sendMessage(
                                Component.translatable(IslandTranslations.DIALOG_VANILIFE_SPAWN_LOCATION_INVALID, NamedTextColor.RED)
                            )
                            return@launch
                        }
                        island.spawnPoint(location)
                        player.sendMessage(
                            Component.translatable(IslandTranslations.DIALOG_VANILIFE_SPAWN_LOCATION_CHANGED, NamedTextColor.GREEN)
                        )
                    }
                },
                ClickCallback.Options.builder()
                    .uses(ClickCallback.UNLIMITED_USES)
                    .build()
            )
        )
        .build()
}
