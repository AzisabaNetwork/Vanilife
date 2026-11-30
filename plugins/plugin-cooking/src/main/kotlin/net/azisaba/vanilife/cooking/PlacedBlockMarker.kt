package net.azisaba.vanilife.cooking

import net.azisaba.vanilife.Vanilife
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.persistence.PersistentDataType

/**
 * Remembers blocks that players placed themselves, in the chunk's persistent data.
 *
 * Bonus ingredients are meant for harvesting what grew in the world. Blocks in [TRACKED] can be placed and broken
 * again and again (bamboo on top of a stalk, silk-touched melons, sheared grass), which would otherwise make the
 * bonus drops (and the island score for seasonal harvests) unlimited.
 *
 * Must be accessed on the thread that owns the block's region.
 */
internal object PlacedBlockMarker {
    val TRACKED: Set<Material> = setOf(
        Material.BAMBOO,
        Material.MELON,
        Material.SHORT_GRASS,
        Material.TALL_GRASS,
    )

    fun mark(block: Block) {
        block.chunk.persistentDataContainer.set(keyOf(block), PersistentDataType.BYTE, 1)
    }

    fun isMarked(block: Block): Boolean = block.chunk.persistentDataContainer.has(keyOf(block), PersistentDataType.BYTE)

    fun clear(block: Block) {
        val container = block.chunk.persistentDataContainer
        val key = keyOf(block)
        if (container.has(key)) container.remove(key)
    }

    private fun keyOf(block: Block): NamespacedKey =
        NamespacedKey(Vanilife.NAMESPACE, "placed/${block.x}/${block.y}/${block.z}")
}
