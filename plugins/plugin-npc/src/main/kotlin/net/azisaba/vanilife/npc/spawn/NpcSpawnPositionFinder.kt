package net.azisaba.vanilife.npc.spawn

import io.papermc.paper.math.Position
import kotlinx.serialization.Serializable
import org.bukkit.HeightMap
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.BlockFace

internal class NpcSpawnPositionFinder(private val config: Configuration) {
    /**
     * Finds where to spawn an NPC in the column at [xzPosition].
     *
     * Each of [surfaces] (one per layer of the world) gives a range from [Configuration.surfaceScanUp] above to
     * [Configuration.surfaceScanDown] below it, and each player nearby gives a range of
     * [Configuration.playerScanRadius] around their own height, so cave NPCs also appear next to players exploring
     * caves. Ranges further than [Configuration.maxDistanceFromPlayerY] from every nearby player are skipped: NPCs
     * spawned in a layer no one is in would only take up the spot. Within a range the highest safe position wins.
     */
    fun find(
        world: World,
        surfaces: List<HeightMap>,
        xzPosition: Position,
        nearbyPlayerYs: List<Double>,
        spawnRule: NpcSpawnRule,
    ): Position? {
        val x = xzPosition.blockX()
        val z = xzPosition.blockZ()

        for (range in candidateRanges(world, surfaces, x, z, nearbyPlayerYs)) {
            for (y in range) {
                if (isPossibleBiomeAt(world, x, y, z, spawnRule) && isSafeSpawnSpaceAt(world, x, y, z)) {
                    return Position.fine(xzPosition.x(), y.toDouble(), xzPosition.z())
                }
            }
        }
        return null
    }

    private fun candidateRanges(
        world: World, surfaces: List<HeightMap>, x: Int, z: Int, nearbyPlayerYs: List<Double>,
    ): List<IntProgression> {
        val surfaceRanges = surfaces.map { heightMap ->
            val surfaceY = world.getHighestBlockYAt(x, z, heightMap) + 1
            (surfaceY - config.surfaceScanDown)..(surfaceY + config.surfaceScanUp)
        }
        val playerRanges = nearbyPlayerYs.map { playerY ->
            val y = playerY.toInt()
            (y - config.playerScanRadius)..(y + config.playerScanRadius)
        }
        return (surfaceRanges + playerRanges)
            .filter { range -> nearbyPlayerYs.any { range.distanceTo(it) <= config.maxDistanceFromPlayerY } }
            .map { range ->
                val top = range.last.coerceAtMost(world.maxHeight - 2)
                val bottom = range.first.coerceAtLeast(world.minHeight + 1)
                top downTo bottom
            }
    }

    private fun IntRange.distanceTo(y: Double): Double = when {
        y < first -> first - y
        y > last -> y - last
        else -> 0.0
    }

    private fun isPossibleBiomeAt(world: World, x: Int, y: Int, z: Int, spawnRule: NpcSpawnRule): Boolean {
        val biome = world.getBiome(x, y, z)
        return spawnRule.supportsBiome(biome)
    }

    private fun isSafeSpawnSpaceAt(world: World, x: Int, y: Int, z: Int): Boolean {
        if (y <= world.minHeight || y + 1 >= world.maxHeight) return false

        val block = world.getBlockAt(x, y, z)
        val aboveBlock = block.getRelative(BlockFace.UP)
        val belowBlock = block.getRelative(BlockFace.DOWN)

        if (!block.isPassable || !aboveBlock.isPassable) return false
        if (!belowBlock.isSolid) return false
        if (belowBlock.isLiquid || block.isLiquid || aboveBlock.isLiquid) return false
        if (belowBlock.type in DANGEROUS_FLOOR_MATERIALS) return false
        if (block.type in DANGEROUS_BODY_MATERIALS || aboveBlock.type in DANGEROUS_BODY_MATERIALS) return false

        return true
    }

    private companion object {
        val DANGEROUS_BODY_MATERIALS: Set<Material> = setOf(
            Material.LAVA,
            Material.FIRE,
            Material.SOUL_FIRE,
            Material.CACTUS,
            Material.SWEET_BERRY_BUSH,
        )

        val DANGEROUS_FLOOR_MATERIALS: Set<Material> = setOf(
            Material.LAVA,
            Material.MAGMA_BLOCK,
            Material.CACTUS,
            Material.CAMPFIRE,
            Material.SOUL_CAMPFIRE,
            Material.FIRE,
            Material.SOUL_FIRE,
        )
    }

    @Serializable
    data class Configuration(
        val surfaceScanUp: Int = 8,
        val surfaceScanDown: Int = 96,
        val playerScanRadius: Int = 16,
        val maxDistanceFromPlayerY: Int = 32,
    )
}
