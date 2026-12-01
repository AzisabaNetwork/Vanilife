package net.azisaba.vanilife.island.dragon

import org.bukkit.entity.EnderDragon
import java.lang.reflect.Field
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Moves the 24 path nodes an Ender Dragon flies between so they surround the place it was summoned.
 *
 * Vanilla lays the nodes out around the world origin (the exit portal of the End) the first time it needs them,
 * and there is no API to move them. A dragon summoned on an island would otherwise fly off towards x=0, z=0.
 * The nodes are filled in before vanilla does, with the same three rings and the same connections, but centered
 * on the summoning spot. They are not saved, so this has to be done again every time the dragon is loaded.
 */
internal object DragonPathNodes {
    private const val NODE_COUNT: Int = 24

    /** Which nodes each node connects to, as bit sets (the same graph as vanilla). */
    private val ADJACENCY: IntArray = intArrayOf(
        6146, 8197, 8202, 16404, 32808, 32848, 65696, 131392, 131712, 263424, 526848, 525313,
        1581057, 3166214, 2138120, 6373424, 4358208, 12910976, 9044480, 9706496,
        15216640, 13688832, 11763712, 8257536,
    )

    /** Returns false if the server internals could not be reached; the dragon then keeps the vanilla nodes. */
    fun centerOn(dragon: EnderDragon, centerX: Int, baseY: Int, centerZ: Int): Boolean = try {
        val handle = dragon.javaClass.getMethod("getHandle").invoke(dragon)
        val nodesField = findField(handle.javaClass, "nodes")
        val adjacencyField = findField(handle.javaClass, "nodeAdjacency")

        @Suppress("UNCHECKED_CAST")
        val nodes = nodesField.get(handle) as Array<Any?>
        val adjacency = adjacencyField.get(handle) as IntArray
        val constructor = nodesField.type.componentType.getConstructor(Int::class.java, Int::class.java, Int::class.java)

        // The adjacency first: vanilla skips its own setup (nodes and adjacency) once the first node is set
        ADJACENCY.copyInto(adjacency)
        for (index in NODE_COUNT - 1 downTo 0) {
            val (x, y, z) = offsetOf(index)
            nodes[index] = constructor.newInstance(centerX + x, baseY + y, centerZ + z)
        }
        true
    } catch (e: ReflectiveOperationException) {
        false
    } catch (e: RuntimeException) {
        false
    }

    /** The vanilla layout: 12 nodes 60 blocks out, 8 nodes 40 blocks out and 4 nodes 20 blocks out, higher inwards. */
    private fun offsetOf(index: Int): Triple<Int, Int, Int> {
        val (radius, angle, height) = when {
            index < 12 -> Triple(60.0, 2.0 * (-PI + PI / 12.0 * index), 5)
            index < 20 -> Triple(40.0, 2.0 * (-PI + PI / 8.0 * (index - 12)), 15)
            else -> Triple(20.0, 2.0 * (-PI + PI / 4.0 * (index - 20)), 25)
        }
        return Triple(floor(radius * cos(angle)).toInt(), height, floor(radius * sin(angle)).toInt())
    }

    private fun findField(type: Class<*>, name: String): Field {
        var current: Class<*>? = type
        while (current != null) {
            current.declaredFields.firstOrNull { it.name == name }?.let {
                it.isAccessible = true
                return it
            }
            current = current.superclass
        }
        throw NoSuchFieldException(name)
    }
}
