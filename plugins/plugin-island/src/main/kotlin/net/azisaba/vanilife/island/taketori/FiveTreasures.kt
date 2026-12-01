package net.azisaba.vanilife.island.taketori

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ItemLore
import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin

/**
 * The five impossible treasures: who found which, and what happens when a player finds one.
 *
 * Found treasures are recorded per player (a bit set in their persistent data), so trading a treasure does not count.
 * Finding all five marks the finder's island (✦ next to its level) and grants the feather robe of heaven.
 */
internal class FiveTreasures(private val plugin: Plugin, private val cacheMap: IslandCacheMap) {
    /** Drops [treasure] at [location] for [player] and records it. Call from the region thread owning [location]. */
    fun award(player: Player, treasure: FiveTreasure, location: Location) {
        location.world.dropItemNaturally(location, ItemStack.of(treasure.item))
        player.scheduler.run(plugin, { record(player, treasure) }, null)
    }

    /**
     * Gives [treasure] straight to [player] and records it, for finds that are not at a block next to the player
     * (a fish surfaces far out on the water). Safe to call from any thread: it runs on the player's region thread.
     */
    fun give(player: Player, treasure: FiveTreasure) {
        player.scheduler.run(
            plugin,
            {
                player.inventory.addItem(ItemStack.of(treasure.item)).values.forEach { rest ->
                    player.world.dropItemNaturally(player.location, rest)
                }
                record(player, treasure)
            },
            null,
        )
    }

    /** Shows the legend of the five treasures once, the first time [player] meets a glowing bamboo. */
    fun introduce(player: Player) {
        if (player.persistentDataContainer.has(INTRODUCED_KEY, PersistentDataType.BYTE)) return
        player.persistentDataContainer.set(INTRODUCED_KEY, PersistentDataType.BYTE, 1)
        player.sendMessage(Component.translatable(IslandTranslations.ISLAND_FIVE_TREASURES_INTRO, COLOR))
    }

    /** Forgets which treasures [player] found, so the finds can be tried again (`/vtest treasures reset`). */
    fun resetFound(player: Player) {
        player.persistentDataContainer.remove(FOUND_KEY)
        player.persistentDataContainer.remove(INTRODUCED_KEY)
    }

    fun found(player: Player): Set<FiveTreasure> =
        FiveTreasure.decode(player.persistentDataContainer.getOrDefault(FOUND_KEY, PersistentDataType.INTEGER, 0))

    // Runs on the player's region thread
    private fun record(player: Player, treasure: FiveTreasure) {
        val name = Component.translatable(treasure.translationKey, NamedTextColor.WHITE)
        val found = found(player)
        if (treasure in found) {
            player.sendMessage(Component.translatable(IslandTranslations.ISLAND_FIVE_TREASURES_FOUND_AGAIN, COLOR, name))
            return
        }

        val updated = found + treasure
        player.persistentDataContainer.set(FOUND_KEY, PersistentDataType.INTEGER, FiveTreasure.encode(updated))
        player.playSound(Sound.sound(SoundEventKeys.UI_TOAST_CHALLENGE_COMPLETE, Sound.Source.PLAYER, 0.6f, 1.2f))
        player.sendMessage(
            Component.translatable(
                IslandTranslations.ISLAND_FIVE_TREASURES_FOUND,
                COLOR,
                name,
                Component.text(updated.size, NamedTextColor.WHITE),
                Component.text(FiveTreasure.entries.size, NamedTextColor.WHITE),
            )
        )
        plugin.server.broadcast(
            Component.translatable(
                IslandTranslations.ISLAND_FIVE_TREASURES_FOUND_BROADCAST,
                COLOR,
                Component.text(player.name, NamedTextColor.WHITE),
                name,
            )
        )

        if (updated.size == FiveTreasure.entries.size) {
            complete(player)
        }
    }

    private fun complete(player: Player) {
        plugin.server.broadcast(
            Component.translatable(
                IslandTranslations.ISLAND_FIVE_TREASURES_COMPLETE_BROADCAST,
                NamedTextColor.GOLD,
                Component.text(player.name, NamedTextColor.WHITE),
            )
        )
        player.inventory.addItem(featherRobe()).values.forEach { rest ->
            player.world.dropItemNaturally(player.location, rest)
        }

        plugin.launch {
            val island = cacheMap.lookup(player.uniqueId) ?: return@launch
            if (!island.fiveTreasures) {
                island.completeFiveTreasures()
            }
            player.sendMessage(Component.translatable(IslandTranslations.ISLAND_FIVE_TREASURES_COMPLETE, NamedTextColor.GOLD))
        }
    }

    /** `/treasures`: lists the treasures the player found and hints for the others. */
    fun command(): LiteralCommandNode<CommandSourceStack> = Commands.literal("treasures")
        .requires { it.sender is Player }
        .executes { context ->
            val player = context.source.sender as Player
            showProgress(player)
            Command.SINGLE_SUCCESS
        }
        .build()

    private fun showProgress(player: Player) {
        val found = found(player)
        val message = Component.text()
            .append(
                Component.translatable(
                    IslandTranslations.ISLAND_FIVE_TREASURES_TITLE,
                    COLOR,
                    Component.text(found.size),
                    Component.text(FiveTreasure.entries.size),
                )
            )
        FiveTreasure.entries.forEach { treasure ->
            message.appendNewline()
            if (treasure in found) {
                message.append(Component.text(" ✔ ", NamedTextColor.GREEN))
                    .append(Component.translatable(treasure.translationKey, NamedTextColor.WHITE))
            } else {
                message.append(Component.text(" ？ ", NamedTextColor.DARK_GRAY))
                    .append(Component.translatable(treasure.hintKey, NamedTextColor.GRAY))
            }
        }
        player.sendMessage(message.build())
    }

    private fun featherRobe(): ItemStack = ItemStack.of(Material.ELYTRA).apply {
        setData(DataComponentTypes.ITEM_NAME, Component.translatable(IslandTranslations.ITEM_VANILIFE_FEATHER_ROBE, COLOR))
        setData(
            DataComponentTypes.LORE,
            ItemLore.lore(
                listOf(
                    Component.translatable(IslandTranslations.ITEM_VANILIFE_FEATHER_ROBE_LORE, NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                )
            ),
        )
        setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
    }

    companion object {
        val COLOR: TextColor = TextColor.color(0xC9F2C0)

        private val FOUND_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "five_treasures/found")
        private val INTRODUCED_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "five_treasures/introduced")
    }
}
