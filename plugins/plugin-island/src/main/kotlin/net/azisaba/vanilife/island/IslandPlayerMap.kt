package net.azisaba.vanilife.island

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.azisaba.vanilife.island.cache.IslandCacheMap
import org.bukkit.entity.Player
import org.koin.core.context.GlobalContext
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

object IslandPlayerMap {
    private const val LOCK_STRIPES: Int = 64

    private val map: ConcurrentMap<UUID, Island> = ConcurrentHashMap()

    /**
     * Serializes [put] and [remove] for the same player.
     *
     * Both suspend (database access) before updating the map, so without this a quick quit and rejoin could
     * interleave: the join sees the island still registered and returns early, then the quit removes the entry,
     * leaving the player unregistered (no flight, sky color, waves or wracks) until they change islands.
     * Mutexes are fair, so operations run in the order they were requested.
     */
    private val locks: Array<Mutex> = Array(LOCK_STRIPES) { Mutex() }

    fun lookup(uuid: UUID): Island? = map[uuid]

    fun collect(island: Island): Set<UUID> = map.filterValues { it == island }.keys

    suspend fun put(player: Player, island: Island) = lockOf(player.uniqueId).withLock {
        // The caller may hold an instance that was unloaded since (e.g. from a dialog opened earlier); register the
        // player on the instance that is cached now, which is the one being ticked
        val target = GlobalContext.get().get<IslandCacheMap>().lookup(island.position) ?: island
        val previousIsland = lookup(player.uniqueId)
        if (previousIsland === target) return@withLock

        previousIsland?.removePlayer(player)
        target.addPlayer(player)

        map[player.uniqueId] = target
    }

    suspend fun remove(player: Player) = lockOf(player.uniqueId).withLock {
        val island = lookup(player.uniqueId) ?: return@withLock
        island.removePlayer(player)
        map.remove(player.uniqueId)
    }

    private fun lockOf(uuid: UUID): Mutex = locks[Math.floorMod(uuid.hashCode(), LOCK_STRIPES)]
}
