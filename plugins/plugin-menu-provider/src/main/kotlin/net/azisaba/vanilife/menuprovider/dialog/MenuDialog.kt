package net.azisaba.vanilife.menuprovider.dialog

import com.github.shynixn.mccoroutine.folia.entityDispatcher
import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.enchanting.dialog.EnchantmentsDialog
import net.azisaba.vanilife.fishing.book.FishBookDialog
import net.azisaba.vanilife.island.dialog.IslandInfoDialog
import net.azisaba.vanilife.island.dialog.TravelDialog
import net.azisaba.vanilife.island.gathering.GatheringDialog
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.island.seasonal.SeasonalCalendarDialog
import net.azisaba.vanilife.menuprovider.MenuProviderDialogs
import net.azisaba.vanilife.menuprovider.MenuProviderFonts
import net.azisaba.vanilife.menuprovider.MenuProviderTranslations
import net.azisaba.vanilife.menuprovider.inventory.StorageInventory
import net.azisaba.vanilife.menuprovider.inventory.TrashInventory
import net.azisaba.vanilife.menuprovider.seasonbook.SeasonBookDialog
import net.azisaba.vanilife.menuprovider.tutorial.TutorialManager
import net.azisaba.vanilife.menuprovider.tutorial.dialog.TutorialDialogs
import net.azisaba.vanilife.menuprovider.wardrobe.WardrobeDialog
import net.azisaba.vanilife.portal.PortalDialogs
import net.azisaba.vanilife.portal.dialog.ReturnToIslandDialog
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal object MenuDialog : KoinComponent {
    val TITLE: Component = Component.text()
        .append(
            Component.text(MenuProviderFonts.MenuIcons.MENU, NamedTextColor.WHITE)
                .font(MenuProviderFonts.MENU_ICONS)
                .shadowColor(ShadowColor.none())
        )
        .appendSpace()
        .append(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_MENU))
        .build()

    val RETURN_TO_ISLAND: Component = Component.text()
        .append(
            Component.text(MenuProviderFonts.MenuIcons.RETURN_TO_ISLAND)
                .shadowColor(ShadowColor.none())
                .font(MenuProviderFonts.MENU_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_MENU_RETURN_TO_ISLAND))
        .build()

    val SETTINGS: Component = Component.text()
        .append(
            Component.text(MenuProviderFonts.MenuIcons.SETTINGS)
                .shadowColor(ShadowColor.none())
                .font(MenuProviderFonts.MENU_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_MENU_SETTINGS))
        .build()

    val STORAGE: Component = Component.text()
        .append(
            Component.text(MenuProviderFonts.MenuIcons.STORAGE)
                .shadowColor(ShadowColor.none())
                .font(MenuProviderFonts.MENU_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_MENU_STORAGE))
        .build()

    val TRASH: Component = Component.text()
        .append(
            Component.text(MenuProviderFonts.MenuIcons.TRASH)
                .shadowColor(ShadowColor.none())
                .font(MenuProviderFonts.MENU_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_MENU_TRASH))
        .build()

    val DISCORD: Component = Component.text()
        .append(
            Component.text(MenuProviderFonts.MenuIcons.DISCORD)
                .shadowColor(ShadowColor.none())
                .font(MenuProviderFonts.MENU_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(MenuProviderTranslations.DIALOG_VANILIFE_MENU_DISCORD))
        .build()

    private val plugin: Plugin by inject()

    private val tutorialManager: TutorialManager by inject()

    /**
     * Handlers of the menu buttons, keyed by their custom click identifier.
     *
     * The menu is a registry dialog built once at bootstrap, so its buttons must not use [ClickCallback]s:
     * those expire after a fixed lifetime and the buttons would silently stop working on a long-running server.
     * Instead each button sends a custom click with a fixed identifier, handled in [handleClick].
     */
    private val actions: Map<Key, (Player) -> Unit> = mapOf(
        actionKey("close") to { player -> player.closeDialog() },
        actionKey("tutorial") to { player -> tutorialManager.openStatus(player) },
        actionKey("return_to_island") to { player ->
            player.showDialog(RegistryAccess.registryAccess().getRegistry(RegistryKey.DIALOG).getOrThrow(PortalDialogs.RETURN))
        },
        actionKey("island_info") to { player ->
            plugin.launch { player.showDialog(IslandInfoDialog.create(player.ownedIsland())) }
        },
        actionKey("travel") to { player -> plugin.launch { player.showDialog(TravelDialog.create(player)) } },
        actionKey("gathering") to { player -> plugin.launch { player.showDialog(GatheringDialog.create(player)) } },
        actionKey("in_season") to { player -> player.showDialog(InSeasonDialog.create()) },
        actionKey("seasonal_calendar") to { player -> plugin.launch { player.showDialog(SeasonalCalendarDialog.create(player)) } },
        actionKey("season_book") to { player ->
            plugin.launch(plugin.entityDispatcher(player)) { player.showDialog(SeasonBookDialog.create(player)) }
        },
        actionKey("trash") to { player -> player.openInventory(TrashInventory(plugin).inventory) },
        actionKey("storage") to { player ->
            plugin.launch(plugin.entityDispatcher(player)) {
                val island = player.ownedIsland()
                player.openInventory(StorageInventory(island, island.storageSize, plugin).inventory)
            }
        },
        actionKey("enchantments") to { player ->
            plugin.launch { player.showDialog(EnchantmentsDialog.create(player.ownedIsland())) }
        },
        actionKey("fish_book") to { player ->
            plugin.launch(plugin.entityDispatcher(player)) { player.showDialog(FishBookDialog.create(player)) }
        },
        actionKey("wardrobe") to { player ->
            plugin.launch(plugin.entityDispatcher(player)) { player.showDialog(WardrobeDialog.create(player)) }
        },
        actionKey("settings") to { player -> plugin.launch { player.showDialog(SettingsDialog.create(player)) } },
        actionKey("discord") to { player -> player.showDialog(DiscordDialog.create()) },
    )

    fun bootstrap(builder: DialogRegistryEntry.Builder) {
        builder
            .base(
                DialogBase.builder(TITLE)
                    .externalTitle(TITLE.color(NamedTextColor.YELLOW))
                    .pause(false)
                    .afterAction(DialogBase.DialogAfterAction.NONE)
                    .build()
            )
            .type(
                DialogType.multiAction(
                    listOf(
                        button(TutorialDialogs.MENU_LABEL, "tutorial"),
                        button(RETURN_TO_ISLAND, "return_to_island"),
                        button(IslandInfoDialog.TITLE, "island_info"),
                        button(TravelDialog.TITLE, "travel"),
                        button(GatheringDialog.TITLE, "gathering"),
                        button(InSeasonDialog.TITLE, "in_season"),
                        button(SeasonalCalendarDialog.TITLE, "seasonal_calendar"),
                        button(SeasonBookDialog.TITLE, "season_book"),
                        button(TRASH, "trash"),
                        button(STORAGE, "storage"),
                        button(EnchantmentsDialog.TITLE, "enchantments"),
                        button(FishBookDialog.TITLE, "fish_book"),
                        button(WardrobeDialog.TITLE, "wardrobe"),
                        button(SETTINGS, "settings"),
                        button(DISCORD, "discord"),
                    )
                ).exitAction(button(Component.translatable("gui.done"), "close")).columns(1).build()
            )
    }

    /** Runs the menu button bound to [identifier]. Returns false if the identifier is not a menu button. */
    fun handleClick(identifier: Key, player: Player): Boolean {
        val action = actions[identifier] ?: return false
        action(player)
        return true
    }

    fun backToMenuButton(): ActionButton = ActionButton.builder(Component.translatable("gui.back"))
        .action(
            DialogAction.staticAction(
                ClickEvent.showDialog(
                    RegistryAccess.registryAccess()
                        .getRegistry(RegistryKey.DIALOG)
                        .getOrThrow(MenuProviderDialogs.MENU)
                )
            )
        )
        .build()

    private fun actionKey(name: String): Key = Key.key(Vanilife.NAMESPACE, "menu/$name")

    private fun button(label: Component, action: String): ActionButton = ActionButton.builder(label)
        .action(DialogAction.customClick(actionKey(action), null))
        .build()
}
