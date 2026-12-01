package net.azisaba.vanilife.island.cache

import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.PrimaryDataAccessor
import net.azisaba.vanilife.island.event.IslandInitEvent
import net.azisaba.vanilife.island.testing.TestIslandRepository
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.island.wrack.WrackConfiguration
import net.azisaba.vanilife.world.IslandPosition
import org.bukkit.plugin.Plugin
import org.jetbrains.exposed.v1.jdbc.Database
import java.util.*

internal class IslandCacheMap(
    private val database: Database,
    private val plugin: Plugin,
    private val wrackConfig: ConfigurationHolder<WrackConfiguration>,
) : Iterable<Island> {
    private val lockRegistry = IslandCacheLockRegistry()
    private val ownerIndex = IslandOwnerIndex()
    private val instanceRegistry = IslandInstanceRegistry()
    private val ownershipRepository = IslandOwnershipRepository(database)
    private val testIslandRepository = TestIslandRepository(database)

    suspend fun lookup(position: IslandPosition): Island? {
        instanceRegistry.lookup(position)?.let { return it }

        return lockRegistry.withIslandInitLock(position) {
            instanceRegistry.lookup(position)?.let { return@withIslandInitLock it }

            val owner = ownershipRepository.lookupOwner(position) ?: return@withIslandInitLock null
            val island = initIsland(position)

            instanceRegistry.cache(position, island)
            ownerIndex.cache(owner, position)
            island
        }
    }

    suspend fun lookup(owner: UUID): Island? {
        val position = lookupPosition(owner) ?: return null
        return lookup(position)
    }

    suspend fun lookupOrInit(owner: UUID): Island {
        lookup(owner)?.let { return it }

        return lockRegistry.withOwnerInitLock(owner) {
            lookup(owner)?.let { return@withOwnerInitLock it }

            val initResult = ownershipRepository.initRecordIfMissing(owner)
            ownerIndex.cache(owner, initResult.position)

            val island = requireNotNull(lookup(initResult.position)) {
                "Island row exists for owner=$owner but lookup returned null"
            }

            if (initResult.initialized) {
                IslandInitEvent(island).callEvent()
            }

            island
        }
    }

    suspend fun lookupPosition(owner: UUID): IslandPosition? {
        ownerIndex.lookupPosition(owner)?.let { return it }
        val position = ownershipRepository.lookupPosition(owner) ?: return null
        ownerIndex.cache(owner, position)
        return position
    }

    suspend fun lookupOwner(position: IslandPosition): UUID? {
        ownerIndex.lookupOwner(position)?.let { return it }
        val owner = ownershipRepository.lookupOwner(position) ?: return null
        ownerIndex.cache(owner, position)
        return owner
    }

    fun lookupCached(owner: UUID): Island? =
        ownerIndex.lookupPosition(owner)?.let(instanceRegistry::lookup)

    fun lookupCached(position: IslandPosition): Island? =
        instanceRegistry.lookup(position)

    fun lookupCachedPosition(owner: UUID): IslandPosition? =
        ownerIndex.lookupPosition(owner)

    /** The islands for the travel list; see [IslandOwnershipRepository.listPositions]. */
    suspend fun listIslands(limit: Int = 30): List<Island> =
        ownershipRepository.listPositions(limit).mapNotNull { lookup(it) }

    suspend fun contains(position: IslandPosition): Boolean = ownershipRepository.contains(position)

    override fun iterator(): Iterator<Island> = instanceRegistry.iterator()

    /**
     * Unloads islands that nobody has used for [idleMillis] and for which [isInUse] is false.
     *
     * The server is not restarted, so without this every island ever loaded (by its owner joining, a visit or the
     * travel list) would stay in memory and keep being ticked. Island data is written to the database as it
     * changes, so an unloaded island is simply loaded again by the next [lookup]; only transient state such as
     * drifting wracks and score decay is dropped.
     *
     * @return the number of unloaded islands
     */
    suspend fun evictIdle(idleMillis: Long, isInUse: (Island) -> Boolean): Int {
        var evicted = 0
        for (island in instanceRegistry.iterator().asSequence().toList()) {
            val position = island.position
            if (instanceRegistry.idleMillis(position) < idleMillis || isInUse(island)) continue

            val removed = lockRegistry.withIslandInitLock(position) {
                // Re-checked under the lock: a lookup may have touched the island in the meantime
                instanceRegistry.idleMillis(position) >= idleMillis && !isInUse(island) &&
                    instanceRegistry.remove(position, island)
            }
            if (removed) {
                island.disposeWracks()
                evicted++
            }
        }
        return evicted
    }

    /**
     * Records a brand-new test island for [tester] and loads it; see [TestIslands].
     *
     * Unlike [lookupOrInit], this does not call [IslandInitEvent]: listeners count islands for statistics players see.
     */
    suspend fun createTestIsland(tester: UUID): Island {
        val position = testIslandRepository.create(tester)
        return requireNotNull(lookup(position)) { "Test island row exists at $position but lookup returned null" }
    }

    /** The test island [tester] made last, or null. */
    suspend fun lookupTestIsland(tester: UUID): Island? =
        testIslandRepository.latestOf(tester)?.let { lookup(it) }

    private suspend fun initIsland(position: IslandPosition): Island {
        // The operator who made a test island acts as its owner (level-ups, wracks); the row's owner is a placeholder
        val tester = if (TestIslands.isTest(position)) testIslandRepository.testerOf(position) else null
        val primaryData = PrimaryDataAccessor.fromDatabase(position, database).let { primaryData ->
            if (tester == null) primaryData else TestIslandPrimaryData(primaryData, tester)
        }
        if (tester != null) {
            TestIslands.registerTester(position, tester)
        }
        return Island(
            position = position,
            wrackSpawnLimit = wrackConfig.map(WrackConfiguration::spawnLimit),
            wrackSpawnIntervalTicks = wrackConfig.map(WrackConfiguration::spawnIntervalTicks),
            database,
            plugin,
            primaryDataAccessor = primaryData,
        ).also { it.bootstrap() }
    }

    private class TestIslandPrimaryData(delegate: PrimaryDataAccessor, override val owner: UUID) : PrimaryDataAccessor by delegate
}
