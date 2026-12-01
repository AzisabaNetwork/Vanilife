package net.azisaba.vanilife.island.boost

import com.github.shynixn.mccoroutine.folia.launch
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.event.BlockDropLootEvent
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.testing.TestIslands
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Material
import org.bukkit.block.BlockState
import org.bukkit.block.data.Ageable
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.util.logging.Level
import kotlin.random.Random

/**
 * Uses [DropBoostScroll]s, and increases drops while a boost is running ([DropBoostEffects]):
 *
 * - mobs killed by a player, except what the mob was wearing or holding (it may have picked it up)
 * - ores and fully grown crops broken by a player, except drops of the block itself (e.g. silk touch), so placing
 *   and breaking a block again and again does not multiply it
 *
 * Unstackable items (tools, armor) are never multiplied.
 */
internal class DropBoostListener(
    private val plugin: Plugin,
    private val service: DropBoostService,
    private val config: ConfigurationHolder<DropBoostConfiguration>,
) : Listener {
    @EventHandler
    fun onPlayerInteract(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return
        val hand = event.hand ?: return
        val player = event.player
        val scroll = DropBoostScroll.read(player.inventory.getItem(hand)) ?: return
        event.isCancelled = true

        if (scroll.owner != player.uniqueId) {
            player.sendMessage(Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_NOT_OWNER, NamedTextColor.RED, Component.text(scroll.ownerName)))
            return
        }
        val maxPercent = config.value().maxPercent
        if (DropBoostEffects.percent + scroll.percent > maxPercent) {
            player.sendMessage(overCap(maxPercent))
            return
        }

        // The scroll stays in the inventory until the boost is recorded. Its id can only start one boost, so using it
        // twice meanwhile (or using a copy) is refused by the service.
        plugin.launch {
            val result = try {
                service.activate(scroll.percent, scroll.minutes, player.name, scroll.id)
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "Failed to start the drop boost of ${player.name}'s scroll ${scroll.id}", e)
                player.sendMessage(Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_FAILED, NamedTextColor.RED))
                return@launch
            }
            when (result) {
                is DropBoostService.Result.Activated -> removeScroll(player, scroll)
                is DropBoostService.Result.AlreadyUsed -> {
                    plugin.logger.warning("${player.name} tried to use drop boost scroll ${scroll.id}, which was already used")
                    player.sendMessage(Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_ALREADY_USED, NamedTextColor.RED))
                    removeScroll(player, scroll)
                }
                is DropBoostService.Result.OverCap -> player.sendMessage(overCap(result.maxPercent))
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityDeath(event: EntityDeathEvent) {
        val entity = event.entity
        val killer = entity.killer ?: return
        val percent = percentFor(killer)
        if (percent <= 0 || !config.value().mobs) return
        if (entity is Player) return

        val equipment = entity.equipment?.let { equipment ->
            EquipmentSlot.entries.mapNotNull { slot ->
                runCatching { equipment.getItem(slot) }.getOrNull()?.takeUnless(ItemStack::isEmpty)
            }
        }.orEmpty()
        val boosted = event.drops.flatMap { drop ->
            if (equipment.any { it.isSimilar(drop) }) listOf(drop) else boost(drop, percent)
        }
        event.drops.clear()
        event.drops.addAll(boosted)
    }

    @EventHandler(priority = EventPriority.HIGH)
    fun onBlockDropLoot(event: BlockDropLootEvent) {
        val player = event.entity as? Player ?: return
        val percent = percentFor(player)
        if (percent <= 0) return
        val state = event.blockState
        if (!isBoosted(state)) return

        event.setDrops(
            event.drops.flatMap { drop -> if (drop.type == state.type) listOf(drop) else boost(drop, percent) }
        )
    }

    /** The running boost, plus the boost [player] tries out with `/vtest boost` (only for their own drops). */
    private fun percentFor(player: Player): Int {
        val test = TestIslands.dropBoostPercent(player.uniqueId)
        return if (test > 0) (DropBoostEffects.percent + test).coerceAtMost(config.value().maxPercent) else DropBoostEffects.percent
    }

    private fun isBoosted(state: BlockState): Boolean {
        val settings = config.value()
        if (settings.ores && state.type.name.endsWith("_ORE")) return true
        if (settings.crops && state.type in CROPS) {
            val data = state.blockData as? Ageable ?: return false
            return data.age >= data.maximumAge
        }
        return false
    }

    /** [drop] multiplied by the boost, split into full stacks. */
    private fun boost(drop: ItemStack, percent: Int): List<ItemStack> {
        if (drop.isEmpty || drop.maxStackSize <= 1) return listOf(drop)

        var remaining = DropBoost.boostedAmount(drop.amount, percent, Random)
        val stacks = mutableListOf<ItemStack>()
        while (remaining > 0) {
            val size = minOf(remaining, drop.maxStackSize)
            stacks += drop.asQuantity(size)
            remaining -= size
        }
        return stacks
    }

    /** Removes the used scroll; if the player already left, it stays but cannot be used again. */
    private fun removeScroll(player: Player, scroll: DropBoostScroll.Info) {
        player.scheduler.run(
            plugin,
            {
                val inventory = player.inventory
                for (slot in 0 until inventory.size) {
                    if (DropBoostScroll.read(inventory.getItem(slot))?.id == scroll.id) {
                        inventory.setItem(slot, null)
                    }
                }
            },
            null,
        )
    }

    private fun overCap(maxPercent: Int): Component = Component.translatable(
        IslandTranslations.ISLAND_DROP_BOOST_OVER_CAP,
        NamedTextColor.RED,
        Component.text(DropBoost.multiplierOf(maxPercent)),
    )

    private companion object {
        val CROPS: Set<Material> = setOf(
            Material.WHEAT,
            Material.CARROTS,
            Material.POTATOES,
            Material.BEETROOTS,
            Material.NETHER_WART,
            Material.COCOA,
        )
    }
}
