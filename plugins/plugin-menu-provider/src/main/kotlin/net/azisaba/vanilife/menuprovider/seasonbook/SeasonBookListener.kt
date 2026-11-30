package net.azisaba.vanilife.menuprovider.seasonbook

import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent
import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.menuprovider.MenuProviderTranslations
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.plugin.Plugin
import kotlin.random.Random

/**
 * Records seasonal items on the current page of the [SeasonBook] as soon as they reach a player's inventory,
 * however they were obtained (harvest, fishing, cooking, trading), and rewards the player for completing a page.
 */
internal class SeasonBookListener(
    private val plugin: Plugin,
    private val config: ConfigurationHolder<SeasonBookConfiguration>,
) : Listener {
    @EventHandler(priority = EventPriority.MONITOR)
    fun onPlayerInventorySlotChange(event: PlayerInventorySlotChangeEvent) {
        val item = event.newItemStack.takeUnless { it.isEmpty }?.serverItem() ?: return
        if (!item.hasPeakSeason()) return

        val player = event.player
        val page = SeasonBook.currentPage()
        val record = SeasonBook.record(player, page, item) ?: return

        player.sendActionBar(
            Component.translatable(
                MenuProviderTranslations.SEASON_BOOK_RECORDED,
                NamedTextColor.GREEN,
                Component.translatable(item, NamedTextColor.WHITE),
                Component.text("${record.recorded}/${record.total}", NamedTextColor.WHITE),
            )
        )
        if (record.completed) {
            complete(player, page)
        }
    }

    private fun complete(player: Player, page: SeasonBook.Page) {
        val pageName = SeasonBookDialog.pageName(page)
        player.playSound(Sound.sound(SoundEventKeys.UI_TOAST_CHALLENGE_COMPLETE, Sound.Source.PLAYER, 0.6f, 1f))
        player.sendMessage(
            Component.text()
                .appendNewline()
                .append(Component.translatable(MenuProviderTranslations.SEASON_BOOK_COMPLETED, NamedTextColor.YELLOW, pageName))
                .appendNewline()
                .append(Component.translatable(MenuProviderTranslations.SEASON_BOOK_COMPLETED_REWARD, NamedTextColor.GRAY))
                .appendNewline()
                .build()
        )
        Bukkit.getServer().sendMessage(
            Component.translatable(
                MenuProviderTranslations.SEASON_BOOK_COMPLETED_BROADCAST,
                NamedTextColor.GRAY,
                Component.text(player.name, NamedTextColor.WHITE),
                pageName,
            )
        )

        val rewards = config.value().completionRewards.map { it.sample(Random) }
        // Given on the next tick: adding items here would change the inventory while this event is being handled
        player.scheduler.run(
            plugin,
            {
                player.inventory.addItem(*rewards.toTypedArray()).values.forEach { leftover ->
                    player.world.dropItemNaturally(player.location, leftover)
                }
            },
            null,
        )
    }
}
