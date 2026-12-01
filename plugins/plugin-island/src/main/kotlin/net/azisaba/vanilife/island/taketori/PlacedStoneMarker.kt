package net.azisaba.vanilife.island.taketori

import net.azisaba.vanilife.Vanilife
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.persistence.PersistentDataType

/**
 * Remembers stone in the resource world that did not generate with the world: placed by a player, formed by lava
 * and water, or pushed by a piston. Only stone that generated with the world can hold the stone begging bowl, so
 * that placing and breaking stone again and again is not a way to find it.
 *
 * Stored in the chunk's persistent data, which goes away with the resource world every season.
 * Must be accessed on the thread that owns the block's region.
 */
internal object PlacedStoneMarker {
    fun mark(block: Block) {
        block.chunk.persistentDataContainer.set(keyOf(block), PersistentDataType.BYTE, 1)
    }

    /** Whether [block] is marked; the mark is removed, since the block is about to be broken. */
    fun consume(block: Block): Boolean {
        val container = block.chunk.persistentDataContainer
        val key = keyOf(block)
        if (!container.has(key, PersistentDataType.BYTE)) return false
        container.remove(key)
        return true
    }

    private fun keyOf(block: Block): NamespacedKey =
        NamespacedKey(Vanilife.NAMESPACE, "placed_stone/${block.x}/${block.y}/${block.z}")
}
