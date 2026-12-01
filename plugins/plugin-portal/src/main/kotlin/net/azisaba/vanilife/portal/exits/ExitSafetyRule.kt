package net.azisaba.vanilife.portal.exits

import org.bukkit.Bukkit
import org.bukkit.HeightMap
import org.bukkit.Material
import org.bukkit.Tag
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import kotlin.math.abs

fun interface ExitSafetyRule {
    fun test(block: Block): Boolean

    /** Basic rule: two blocks of air above a solid floor. Used for exit anchors (beds and respawn anchors). */
    companion object Default : ExitSafetyRule {
        override fun test(block: Block): Boolean = hasAirSpace(block) && hasSafeFloor(block)

        internal fun hasAirSpace(block: Block): Boolean {
            val above = block.getRelative(BlockFace.UP)
            return block.isEmpty && above.isEmpty
        }

        private fun hasSafeFloor(block: Block): Boolean {
            val below = block.getRelative(BlockFace.DOWN)
            return below.isSolid && below.type != Material.MAGMA_BLOCK
        }
    }

    /**
     * Stricter rule for the searched portal exit, so players land on the ground instead of on trees, structure roofs
     * or peaks: the floor is natural ground, the feet and head blocks are air (no liquid), the four neighbouring
     * columns are at most [maxStep] blocks higher or lower, and the spot is outside every generated structure.
     *
     * [block] is the block the player's feet would be in. Must run on the region that owns it.
     */
    class NaturalGround(private val heightMap: HeightMap, private val maxStep: Int = 2) : ExitSafetyRule {
        override fun test(block: Block): Boolean {
            val floor = block.getRelative(BlockFace.DOWN)
            return Default.hasAirSpace(block) &&
                isNaturalGround(floor.type) &&
                isFlatAround(floor) &&
                !isInsideStructure(block)
        }

        private fun isFlatAround(floor: Block): Boolean = NEIGHBOURS.all { face ->
            val x = floor.x + face.modX
            val z = floor.z + face.modZ
            // A neighbour owned by another region cannot be read from here; treat the spot as unsafe
            if (!Bukkit.isOwnedByCurrentRegion(floor.world, x shr 4, z shr 4)) return@all false
            abs(floor.world.getHighestBlockYAt(x, z, heightMap) - floor.y) <= maxStep
        }

        private fun isInsideStructure(block: Block): Boolean = block.chunk.structures.any { structure ->
            val box = structure.boundingBox
            // Only X/Z: a spot right above a structure's roof is exactly what must be avoided
            block.x >= box.minX && block.x < box.maxX && block.z >= box.minZ && block.z < box.maxZ
        }

        companion object {
            private val NEIGHBOURS: List<BlockFace> = listOf(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)

            private val NATURAL_GROUND: Set<Material> = setOf(
                Material.GRAVEL,
                Material.SNOW_BLOCK,
                Material.MOSS_BLOCK,
                Material.MUD,
                Material.PACKED_MUD,
            )

            fun isNaturalGround(type: Material): Boolean = type in NATURAL_GROUND ||
                Tag.DIRT.isTagged(type) ||
                Tag.SAND.isTagged(type) ||
                Tag.BASE_STONE_OVERWORLD.isTagged(type) ||
                Tag.TERRACOTTA.isTagged(type)
        }
    }
}
