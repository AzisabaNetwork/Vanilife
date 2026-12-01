package net.azisaba.vanilife.portal.exits

import com.github.shynixn.mccoroutine.folia.regionDispatcher
import kotlinx.coroutines.withContext
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.world.IslandPosition
import org.bukkit.Bukkit
import org.bukkit.HeightMap
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.plugin.Plugin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class ExitForcer(
    val world: World,
    private val baseRadius: Int,
    private val radiusVariance: Int,
    private val resourceCellSpacing: Int,
    private val safeSearchRadius: ConfigurationHolder<Int>,
) {
    private val safetyRule = ExitSafetyRule.NaturalGround(SURFACE)

    /** Where a portal exit ends up. [isSafe] is false when no safe spot was found and the player lands on top of the base point. */
    data class Exit(val location: Location, val isSafe: Boolean)

    /**
     * Searches rings of growing radius around the island's fixed exit point, checking only the outline of each ring
     * so no column is checked twice. Each column is checked on the region that owns it.
     */
    suspend fun findSafeLocation(islandPosition: IslandPosition, plugin: Plugin): Exit {
        val (baseX, baseZ) = baseXZOf(islandPosition)

        return withContext(plugin.regionDispatcher(Location(world, baseX.toDouble(), 0.0, baseZ.toDouble()))) {
            for (radius in 0..safeSearchRadius.value().coerceAtLeast(0)) {
                for ((dx, dz) in ExitSearchRing.of(radius)) {
                    val x = baseX + dx
                    val z = baseZ + dz

                    val xzLocation = Location(world, x.toDouble(), 0.0, z.toDouble())

                    val y = if (!Bukkit.isOwnedByCurrentRegion(xzLocation)) {
                        withContext(plugin.regionDispatcher(xzLocation)) {
                            safeYOf(x, z)
                        }
                    } else safeYOf(x, z)

                    if (y != null) {
                        return@withContext Exit(Location(world, x + 0.5, y.toDouble(), z + 0.5), isSafe = true)
                    }
                }
            }

            return@withContext Exit(
                Location(
                    world,
                    baseX + 0.5,
                    world.getHighestBlockYAt(baseX, baseZ, HeightMap.RESOURCE_OVERWORLD_WORLD_SURFACE) + 1.0,
                    baseZ + 0.5,
                ),
                isSafe = false,
            )
        }
    }

    private fun baseXZOf(islandPosition: IslandPosition): Pair<Int, Int> {
        val random = Random(islandPosition.computeSeed(world.seed))
        val radius = baseRadius + random.nextDouble() * radiusVariance
        val angle = random.nextDouble(0.0, PI * 2.0)

        val originalX = islandPosition.x() * resourceCellSpacing
        val originalZ = islandPosition.z() * resourceCellSpacing
        val x = originalX + (cos(angle) * radius).roundToInt()
        val z = originalZ + (sin(angle) * radius).roundToInt()

        return x to z
    }

    private fun safeYOf(x: Int, z: Int): Int? {
        // Leaves are ignored so the exit is on the ground under a tree rather than on its crown
        val surfaceY = world.getHighestBlockYAt(x, z, SURFACE) + 1
        val block = world.getBlockAt(x, surfaceY, z)
        return if (safetyRule.test(block)) surfaceY else null
    }

    companion object {
        private val SURFACE: HeightMap = HeightMap.RESOURCE_OVERWORLD_MOTION_BLOCKING_NO_LEAVES
    }
}
