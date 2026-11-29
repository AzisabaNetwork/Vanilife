package net.azisaba.vanilife.portal.listener

import com.github.shynixn.mccoroutine.folia.launch
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.island.teleport
import net.azisaba.vanilife.world.ResourceWorld
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerChangedWorldEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.util.logging.Level

/**
 * The resource world is regenerated at startup when the season changes, under the same dimension key.
 * Players who logged out in the previous generation would otherwise appear at their old coordinates in the new
 * terrain (possibly underground or mid-air), so they are sent back to their island instead.
 *
 * Each world generation has its own UID, which is remembered on the player while they are in the resource world.
 */
internal class ResourceWorldGenerationListener(private val plugin: Plugin) : Listener {
    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val player = event.player
        val world = player.world as? ResourceWorld ?: return
        val visited = player.persistentDataContainer.get(GENERATION_KEY, PersistentDataType.STRING)

        if (visited != null && visited != world.uid.toString()) {
            plugin.launch {
                try {
                    player.teleport(player.ownedIsland())
                } catch (e: Exception) {
                    plugin.logger.log(Level.WARNING, "Failed to return ${player.name} from a regenerated resource world", e)
                }
            }
        }
        remember(player)
    }

    @EventHandler
    fun onPlayerChangedWorld(event: PlayerChangedWorldEvent) {
        if (event.player.world is ResourceWorld) {
            remember(event.player)
        }
    }

    private fun remember(player: Player) {
        player.persistentDataContainer.set(GENERATION_KEY, PersistentDataType.STRING, Vanilife.getResourceWorld().uid.toString())
    }

    private companion object {
        val GENERATION_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "resource_world_generation")
    }
}
