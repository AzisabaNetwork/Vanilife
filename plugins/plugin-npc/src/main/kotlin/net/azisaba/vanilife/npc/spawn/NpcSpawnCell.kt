package net.azisaba.vanilife.npc.spawn

import io.papermc.paper.math.Position
import kotlin.random.Random

internal data class NpcSpawnCell(val x: Int, val z: Int) {
    fun sampleXZPositions(random: Random, distribution: NpcSpawnDistribution, sampleCount: Int): List<Position> {
        return buildList(sampleCount.coerceAtLeast(1)) {
            repeat(sampleCount.coerceAtLeast(1)) {
                add(nextXZPosition(distribution, random))
            }
        }
    }

    fun isWithinFocus(
        players: List<Position>, distribution: NpcSpawnDistribution, focusedChunkRadius: Int, chunkSize: Int,
    ): Boolean {
        val focusRadiusBlocks = distribution.focusRadiusBlocks(focusedChunkRadius, chunkSize)
        return players.any { player -> isWithin(player, distribution, focusRadiusBlocks) }
    }

    /** Whether this cell is one of the candidate cells around [player] (see [NpcSpawnRule.prioritizedCandidateCells]). */
    fun isWithinReach(
        player: Position, distribution: NpcSpawnDistribution, activeChunkRadius: Int, chunkSize: Int,
    ): Boolean {
        val reachBlocks = distribution.searchRadiusBlocks(activeChunkRadius, chunkSize) + distribution.spacing
        return isWithin(player, distribution, reachBlocks)
    }

    private fun isWithin(player: Position, distribution: NpcSpawnDistribution, radiusBlocks: Double): Boolean {
        val dx = player.x() - (x + 0.5) * distribution.spacing
        val dz = player.z() - (z + 0.5) * distribution.spacing
        return dx * dx + dz * dz <= radiusBlocks * radiusBlocks
    }

    private fun nextXZPosition(distribution: NpcSpawnDistribution, random: Random): Position {
        val centerX = (x + 0.5) * distribution.spacing
        val centerZ = (z + 0.5) * distribution.spacing
        val candidateX = centerX + random.nextDouble(-distribution.jitter, distribution.jitter)
        val candidateZ = centerZ + random.nextDouble(-distribution.jitter, distribution.jitter)
        return Position.fine(candidateX, 0.0, candidateZ)
    }
}
