package net.azisaba.vanilife.island.hunger

import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.world.IslandsWorld
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityExhaustionEvent

/** Islands have no animals and little food early on, so hunger drains slower while players are on the islands world. */
internal class IslandHungerListener(private val config: ConfigurationHolder<HungerConfiguration>) : Listener {
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onEntityExhaustion(event: EntityExhaustionEvent) {
        if (event.entity !is Player || event.entity.world !is IslandsWorld) return
        val multiplier = config.value().islandExhaustionMultiplier.coerceAtLeast(0.0)
        if (multiplier == 1.0) return
        event.exhaustion = (event.exhaustion * multiplier).toFloat()
    }
}
