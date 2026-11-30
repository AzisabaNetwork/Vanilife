package net.azisaba.vanilife.mining.listener

import net.azisaba.vanilife.mining.combo.ComboCounter
import net.azisaba.vanilife.mining.combo.ComboCounterSource
import net.azisaba.vanilife.mining.miner.MinerBlockBreakEvent
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerQuitEvent

internal object ComboListener : Listener {
    @EventHandler(ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        // Blocks broken by range or vein mining do not add to the combo
        if (event is MinerBlockBreakEvent) return
        if (ComboCounter.shouldIncrementCombo(event.block)) {
            val counter = ComboCounterSource.getOrCreate(event.player)
            counter.increment()
        }
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        ComboCounterSource.remove(event.player)
    }
}
