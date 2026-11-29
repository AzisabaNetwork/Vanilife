package net.azisaba.vanilife.island.dragon

import com.github.shynixn.mccoroutine.folia.launch
import net.azisaba.vanilife.event.DragonBuff
import net.azisaba.vanilife.event.DragonBuffQueryEvent
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.world.IslandPosition
import net.azisaba.vanilife.world.IslandsWorld
import org.bukkit.entity.EnderDragon
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.plugin.Plugin
import org.bukkit.potion.PotionEffectType
import java.util.logging.Level

/** Defeating the Ender Dragon on an island turns it into a dragon island. */
internal class DragonKillListener(
    private val plugin: Plugin,
    private val cacheMap: IslandCacheMap,
    private val service: DragonService,
) : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onEntityDeath(event: EntityDeathEvent) {
        val dragon = event.entity as? EnderDragon ?: return
        if (dragon.world !is IslandsWorld) return

        val location = dragon.location
        val position = IslandPosition.fromBlockXZ(location.blockX, location.blockZ)
        // Only kills inside the island's bounds count
        if (location.blockX !in position.minBlockX()..position.maxBlockX() ||
            location.blockZ !in position.minBlockZ()..position.maxBlockZ()
        ) {
            return
        }

        val killer = dragon.killer?.name ?: "unknown"
        plugin.launch {
            try {
                val island = cacheMap.lookup(position) ?: return@launch
                service.install(island, actor = "kill by $killer")
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "[Dragon] Failed to install a dragon at $position", e)
            }
        }
    }
}

/** Default dragon buffs from PR #7: Resistance II and Haste II. Other plugins can add more to the query. */
internal object DefaultDragonBuffProvider : Listener {
    @EventHandler
    fun onDragonBuffQuery(event: DragonBuffQueryEvent) {
        event.accumulator.add(DragonBuff(PotionEffectType.RESISTANCE, 1))
        event.accumulator.add(DragonBuff(PotionEffectType.HASTE, 1))
    }
}
