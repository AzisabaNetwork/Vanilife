package net.azisaba.vanilife.enchanting.listener

import net.azisaba.vanilife.enchanting.UnlockRateSource
import net.azisaba.vanilife.island.event.IslandEnchantmentAddEvent
import net.azisaba.vanilife.island.event.IslandEnchantmentRemoveEvent
import net.azisaba.vanilife.island.event.IslandInitEvent
import net.azisaba.vanilife.island.testing.TestIslands
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

internal object UnlockRateSourceListener : Listener {
    @EventHandler
    fun onIslandInit(event: IslandInitEvent) {
        UnlockRateSource.handleIslandInit()
    }

    @EventHandler
    fun onIslandEnchantmentAdd(event: IslandEnchantmentAddEvent) {
        if (TestIslands.isTest(event.island.position)) return
        UnlockRateSource.handleEnchantmentAdd(event.enchantment)
    }

    @EventHandler
    fun onIslandEnchantmentRemove(event: IslandEnchantmentRemoveEvent) {
        if (TestIslands.isTest(event.island.position)) return
        UnlockRateSource.handleEnchantmentRemove(event.enchantment)
    }
}
