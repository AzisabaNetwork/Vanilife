package net.azisaba.vanilife.menuprovider.tutorial.listener

import io.papermc.paper.connection.PlayerGameConnection
import io.papermc.paper.event.player.PlayerCustomClickEvent
import net.azisaba.vanilife.island.event.IslandWrackCollectEvent
import net.azisaba.vanilife.menuprovider.tutorial.TutorialManager
import net.azisaba.vanilife.menuprovider.tutorial.TutorialStep
import net.azisaba.vanilife.world.IslandsWorld
import net.azisaba.vanilife.world.ResourceWorld
import org.bukkit.Tag
import org.bukkit.block.data.Ageable
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.player.PlayerChangedWorldEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent

internal class TutorialListener(private val manager: TutorialManager) : Listener {
    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        manager.handleJoin(event.player)
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        manager.handleQuit(event.player)
    }

    // MONITOR + ignoreCancelled: only count breaks that actually happened (e.g. not blocked by island protection)
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        val block = event.block
        when {
            Tag.LOGS.isTagged(block.type) -> manager.progress(event.player, TutorialStep.CHOP_LOGS)
            Tag.CROPS.isTagged(block.type) -> {
                val ageable = block.blockData as? Ageable ?: return
                if (ageable.age >= ageable.maximumAge) {
                    manager.progress(event.player, TutorialStep.HARVEST_CROPS)
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        if (event.block.world !is IslandsWorld) return
        manager.progress(event.player, TutorialStep.BUILD)
    }

    @EventHandler
    fun onPlayerCustomClick(event: PlayerCustomClickEvent) {
        val player = (event.commonConnection as? PlayerGameConnection)?.player ?: return
        manager.handleClick(event.identifier, player)
    }

    @EventHandler
    fun onIslandWrackCollect(event: IslandWrackCollectEvent) {
        manager.progress(event.player, TutorialStep.OPEN_WRACK)
    }

    @EventHandler
    fun onPlayerChangedWorld(event: PlayerChangedWorldEvent) {
        when (event.player.world) {
            is ResourceWorld -> manager.progress(event.player, TutorialStep.VISIT_RESOURCE_WORLD)
            is IslandsWorld -> manager.progress(event.player, TutorialStep.RETURN_TO_ISLAND)
            else -> Unit
        }
        manager.worldIntroduction.handleWorldChange(event.player)
    }
}
