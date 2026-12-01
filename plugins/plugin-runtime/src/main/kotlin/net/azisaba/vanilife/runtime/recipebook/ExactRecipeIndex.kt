package net.azisaba.vanilife.runtime.recipebook

import com.github.retrooper.packetevents.protocol.item.type.ItemType
import com.github.retrooper.packetevents.protocol.mapper.MappedEntitySet
import net.azisaba.vanilife.item.ServerItem
import org.bukkit.Material
import org.bukkit.inventory.CookingRecipe
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.Recipe
import org.bukkit.inventory.RecipeChoice
import org.bukkit.inventory.ShapedRecipe
import org.bukkit.inventory.ShapelessRecipe
import org.bukkit.persistence.PersistentDataType

/**
 * The registered recipes that take an exact item (a [RecipeChoice.ExactChoice]), looked up the way they appear in a
 * recipe book entry.
 *
 * The client only knows item types, and every server item is a [ServerItem.NATIVE_ITEM], so it would judge such
 * recipes by item type alone. Indexing them by their per-slot item types lets the entries be matched back to the
 * real recipe so the server can judge them instead.
 */
internal class ExactRecipeIndex private constructor(private val recipes: Map<String, List<IndexedRecipe>>) {
    fun find(requirements: List<MappedEntitySet<ItemType>>, result: ItemStack?): IndexedRecipe? {
        if (recipes.isEmpty()) return null
        val key = requirements.map { set ->
            val entities = set.entities ?: return null
            entities.map { it.name.toString() }
        }.let { slots -> keyOf(slots) }
        val candidates = recipes[key] ?: return null
        if (result == null) {
            return candidates.singleOrNull()
        }
        return candidates.firstOrNull { it.hasSameResult(result) }
    }

    class IndexedRecipe(val choices: List<RecipeChoice>, private val result: ItemStack) {
        fun hasSameResult(other: ItemStack): Boolean = result.type == other.type && result.serverItemKey() == other.serverItemKey()
    }

    companion object {
        val EMPTY: ExactRecipeIndex = ExactRecipeIndex(emptyMap())

        fun build(recipes: Iterator<Recipe>): ExactRecipeIndex {
            val indexed = mutableMapOf<String, MutableList<IndexedRecipe>>()
            recipes.forEach { recipe ->
                val choices = recipe.choices() ?: return@forEach
                if (choices.none { it is RecipeChoice.ExactChoice }) return@forEach
                val materials = choices.map { choice -> choice.materials() ?: return@forEach }
                val key = keyOf(materials.map { list -> list.map { it.key.toString() } })
                indexed.getOrPut(key) { mutableListOf() }.add(IndexedRecipe(choices, recipe.result))
            }
            return ExactRecipeIndex(indexed)
        }

        private fun keyOf(slots: List<List<String>>): String = slots
            .map { names -> names.distinct().sorted().joinToString(",") }
            .sorted()
            .joinToString("|")

        // One choice per item the recipe consumes, in the same shape as the requirements sent to the client
        private fun Recipe.choices(): List<RecipeChoice>? = when (this) {
            is ShapedRecipe -> shape.flatMap { row -> row.toList() }.mapNotNull { symbol -> choiceMap[symbol] }
            is ShapelessRecipe -> choiceList
            is CookingRecipe<*> -> listOf(inputChoice)
            else -> null
        }

        private fun RecipeChoice.materials(): List<Material>? = when (this) {
            is RecipeChoice.ExactChoice -> choices.map { it.type }
            is RecipeChoice.MaterialChoice -> choices
            else -> null
        }

        private fun ItemStack.serverItemKey(): String? =
            persistentDataContainer.get(ServerItem.TYPE_KEY, PersistentDataType.STRING)
    }
}
