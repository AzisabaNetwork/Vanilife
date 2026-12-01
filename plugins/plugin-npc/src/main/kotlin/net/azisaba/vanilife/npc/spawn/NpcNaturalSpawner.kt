package net.azisaba.vanilife.npc.spawn

import com.github.shynixn.mccoroutine.folia.launch
import com.github.shynixn.mccoroutine.folia.regionDispatcher
import io.papermc.paper.math.Position
import kotlinx.serialization.Serializable
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.npc.NpcType
import net.azisaba.vanilife.npc.getNearbyNPCsByType
import net.azisaba.vanilife.npc.spawn
import net.azisaba.vanilife.world.IslandsWorld
import net.azisaba.vanilife.world.ResourceWorld
import net.kyori.adventure.key.Key
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.HeightMap
import org.bukkit.World
import org.bukkit.plugin.Plugin
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * Spawns wild NPCs around the players in the resource world and the islands world.
 *
 * [tick] runs once per server tick on the global region thread (see [NpcNaturalSpawnTicker]); the spawn attempts
 * themselves are dispatched to the region that owns the chosen position.
 */
internal class NpcNaturalSpawner(private val config: Configuration, private val spawnRules: NpcSpawnRuleLoader) {
    private val positionFinder = NpcSpawnPositionFinder(config.positionFinder)
    private val warnedMissingModels: MutableSet<NpcType> = ConcurrentHashMap.newKeySet()

    fun tick(random: Random, plugin: Plugin) {
        if (config.maxSpawnsPerTick <= 0) return

        val playersByWorld = Bukkit.getOnlinePlayers()
            .filter { player -> !player.isDead && player.gameMode != GameMode.SPECTATOR }
            .groupBy({ it.world }, { player -> player.location.let { Position.fine(it.x, it.y, it.z) } })

        for ((world, playerPositions) in playersByWorld) {
            val worldKind = WorldKind.of(world) ?: continue
            for (npcType in NpcType.entries) {
                val spawnRule = spawnRules.get(npcType) ?: continue
                if (!worldKind.canSpawn(spawnRule)) continue
                if (!isModelLoaded(npcType, plugin)) continue

                val npcTypeRandom = Random(random.nextLong() xor npcType.key.asString().hashCode().toLong())
                npcTypeTick(npcType, spawnRule, playerPositions, npcTypeRandom, world, worldKind, plugin)
            }
        }
    }

    private fun npcTypeTick(
        npcType: NpcType,
        spawnRule: NpcSpawnRule,
        playerPositions: List<Position>,
        random: Random,
        world: World,
        worldKind: WorldKind,
        plugin: Plugin,
    ) {
        val prioritizedCells = spawnRule.prioritizedCandidateCells(
            playerPositions, config.activeChunkRadius, config.focusedChunkRadius, config.chunkSize, random,
        )

        for (cell in prioritizedCells.take(config.maxSpawnsPerTick)) {
            val sampledPositions = cell.sampleXZPositions(random, spawnRule.distribution, config.xzSamplesPerCell)
            val position = sampledPositions.first()
            val chunkX = position.blockX() shr config.chunkShift
            val chunkZ = position.blockZ() shr config.chunkShift
            val nearbyPlayerYs = playerPositions
                .filter { cell.isWithinReach(it, spawnRule.distribution, config.activeChunkRadius, config.chunkSize) }
                .map { it.y() }

            plugin.launch(plugin.regionDispatcher(world, chunkX, chunkZ)) {
                trySpawnAt(npcType, spawnRule, sampledPositions, nearbyPlayerYs, world, worldKind)
            }
        }
    }

    private fun trySpawnAt(
        npcType: NpcType,
        spawnRule: NpcSpawnRule,
        sampledPositions: List<Position>,
        nearbyPlayerYs: List<Double>,
        world: World,
        worldKind: WorldKind,
    ) {
        val position = sampledPositions.firstNotNullOfOrNull { xzPosition ->
            val chunkX = xzPosition.blockX() shr config.chunkShift
            val chunkZ = xzPosition.blockZ() shr config.chunkShift
            if (world.isChunkLoaded(chunkX, chunkZ)) {
                positionFinder.find(world, worldKind.surfaces, xzPosition, nearbyPlayerYs, spawnRule)
            } else {
                null
            }
        } ?: return

        val coverageRadius = spawnRule.coverageRadius()
        if (world.getNearbyNPCsByType(npcType, position, coverageRadius, config.searchYRadius).isNotEmpty()) return

        world.spawn(position, npcType)
    }

    /**
     * Without its BetterModel model an NPC cannot be built, and spawning its chicken anyway would leave a plain
     * chicken that is not recognized as an NPC, so another one would be spawned next to it on every tick.
     */
    private fun isModelLoaded(npcType: NpcType, plugin: Plugin): Boolean {
        if (npcType.modelOrNull() != null) {
            warnedMissingModels.remove(npcType)
            return true
        }
        if (warnedMissingModels.add(npcType)) {
            plugin.logger.warning(
                "BetterModel model '${npcType.modelName}' is not loaded; ${npcType.key.asString()} NPCs will not spawn"
            )
        }
        return false
    }

    /** The worlds NPCs spawn in naturally, and the surfaces searched for a spawn position in each of them. */
    internal enum class WorldKind(val surfaces: List<HeightMap>) {
        // The resource world stacks the nether, overworld and end layers, each with its own surface
        RESOURCE(
            listOf(
                HeightMap.RESOURCE_OVERWORLD_WORLD_SURFACE,
                HeightMap.RESOURCE_NETHER_WORLD_SURFACE,
                HeightMap.RESOURCE_END_WORLD_SURFACE,
            ),
        ),

        // Every island shares one biome, so only the NPC types that list it visit the islands
        ISLANDS(listOf(HeightMap.WORLD_SURFACE)) {
            override fun canSpawn(spawnRule: NpcSpawnRule): Boolean = ISLANDS_BIOME in spawnRule.biomes
        };

        open fun canSpawn(spawnRule: NpcSpawnRule): Boolean = true

        companion object {
            val ISLANDS_BIOME: Key = Key.key(Vanilife.NAMESPACE, "islands")

            fun of(world: World): WorldKind? = when (world) {
                is ResourceWorld -> RESOURCE
                is IslandsWorld -> ISLANDS
                else -> null
            }
        }
    }

    @Serializable
    data class Configuration(
        val activeChunkRadius: Int = 8,
        val focusedChunkRadius: Int = 4,
        val chunkShift: Int = 4,
        val chunkSize: Int = 16,
        val maxSpawnsPerTick: Int = 4,
        val searchYRadius: Double = 24.0,
        val xzSamplesPerCell: Int = 8,
        val positionFinder: NpcSpawnPositionFinder.Configuration = NpcSpawnPositionFinder.Configuration(),
    )
}
