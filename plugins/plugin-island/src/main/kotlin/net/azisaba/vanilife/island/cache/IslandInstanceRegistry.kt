package net.azisaba.vanilife.island.cache

import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.world.IslandPosition
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

internal class IslandInstanceRegistry {
    private val islandByPosition: ConcurrentMap<IslandPosition, Island> = ConcurrentHashMap()

    private val lastAccessByPosition: ConcurrentMap<IslandPosition, Long> = ConcurrentHashMap()

    fun lookup(position: IslandPosition): Island? = islandByPosition[position]?.also { touch(position) }

    fun cache(position: IslandPosition, island: Island) {
        touch(position)
        islandByPosition[position] = island
    }

    /** Removes [island] if it is still the cached instance at [position]. */
    fun remove(position: IslandPosition, island: Island): Boolean {
        if (!islandByPosition.remove(position, island)) return false
        lastAccessByPosition.remove(position)
        return true
    }

    /** Milliseconds since the island at [position] was last looked up or cached. */
    fun idleMillis(position: IslandPosition, now: Long = System.currentTimeMillis()): Long =
        now - (lastAccessByPosition[position] ?: now)

    fun iterator(): Iterator<Island> = islandByPosition.values.iterator()

    private fun touch(position: IslandPosition) {
        lastAccessByPosition[position] = System.currentTimeMillis()
    }
}
