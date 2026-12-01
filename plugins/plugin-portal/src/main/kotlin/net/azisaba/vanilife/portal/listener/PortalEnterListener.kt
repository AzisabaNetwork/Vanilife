package net.azisaba.vanilife.portal.listener

import com.github.shynixn.mccoroutine.folia.launch
import com.github.shynixn.mccoroutine.folia.regionDispatcher
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.portal.exits.ExitForcer
import net.azisaba.vanilife.portal.exits.getExitAnchor
import net.azisaba.vanilife.world.IslandsWorld
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityPortalEnterEvent
import org.bukkit.plugin.Plugin
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Level

internal class PortalEnterListener(private val forcer: ExitForcer, private val plugin: Plugin) : Listener {
    // The event fires every tick while a player stands in the portal; send each player only once at a time
    private val travelling: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    @EventHandler
    fun onEntityPortalEnter(event: EntityPortalEnterEvent) {
        event.isCancelled = true

        val player = event.entity as? Player
        if (player == null || event.location.world !is IslandsWorld) {
            return
        }
        if (!travelling.add(player.uniqueId)) return

        plugin.launch {
            try {
                travel(player)
            } catch (e: Exception) {
                plugin.logger.log(Level.WARNING, "Failed to send ${player.name} through the portal", e)
            } finally {
                travelling.remove(player.uniqueId)
            }
        }
    }

    private suspend fun travel(player: Player) {
        val island = player.ownedIsland()
        val exitAnchor = forcer.world.getExitAnchor(player)

        // The anchor block (and a respawn anchor's charge) must be read and changed on the region that owns it
        val anchorLocation = exitAnchor?.let {
            Location(forcer.world, it.position.blockX().toDouble(), it.position.blockY().toDouble(), it.position.blockZ().toDouble())
        }
        val anchorDestination = if (exitAnchor != null && anchorLocation != null) {
            withContext(plugin.regionDispatcher(anchorLocation)) {
                exitAnchor.destinationOrClear(forcer.world, player)
            }
        } else {
            null
        }

        val exit = anchorDestination?.let { ExitForcer.Exit(it, isSafe = true) }
            ?: forcer.findSafeLocation(island.position, plugin)
        if (player.teleportAsync(exit.location).await()) {
            IslandPlayerMap.remove(player)
            if (!exit.isSafe) {
                // No safe ground nearby: let the player float down instead of risking a fall
                player.scheduler.run(plugin, { player.addPotionEffect(SLOW_FALLING) }, null)
            }
        }
    }

    private companion object {
        val SLOW_FALLING: PotionEffect = PotionEffect(PotionEffectType.SLOW_FALLING, 10 * 20, 0)
    }
}
