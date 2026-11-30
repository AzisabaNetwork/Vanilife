package net.azisaba.vanilife.mining.listener

import com.github.shynixn.mccoroutine.folia.launch
import net.azisaba.vanilife.mining.miner.Miner
import net.azisaba.vanilife.mining.miner.MinerBlockBreakEvent
import net.azisaba.vanilife.mining.miner.MinerType
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.plugin.Plugin

internal class MinerListener(private val plugin: Plugin) : Listener {
    @EventHandler(ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        if (event is MinerBlockBreakEvent) return
        if (!Miner.isMinable(event.block)) {
            return
        }

        val itemStack = event.player.equipment.itemInMainHand
        val miner = itemStack.enchantments.entries
            .firstNotNullOfOrNull { (enchantment, _) -> MinerType.byEnchantment(enchantment) } ?: return

        val context = Miner.Context(
            event.player,
            event.block,
            if (!event.player.gameMode.isInvulnerable) itemStack else null,
        )

        plugin.launch {
            miner.perform(context, plugin)
        }
    }
}
