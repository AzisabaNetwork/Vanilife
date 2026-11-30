package net.azisaba.vanilife.cooking

import io.papermc.paper.datacomponent.DataComponentTypes
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.Vanilife
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

/**
 * A dish cooked from at least one ingredient in its peak season.
 *
 * Such dishes carry a marker in their persistent data and an enchantment glint, and their meal buff lasts
 * [DURATION_MULTIPLIER] times longer.
 */
object SeasonalDish {
    const val DURATION_MULTIPLIER: Double = 1.5

    private val MARKER_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "seasonal_dish")

    fun isSeasonal(item: ItemStack): Boolean = item.persistentDataContainer.has(MARKER_KEY, PersistentDataType.BYTE)

    /** Returns a copy of [dish] marked as a seasonal dish. */
    fun mark(dish: ItemStack): ItemStack = dish.clone().apply {
        editPersistentDataContainer { it.set(MARKER_KEY, PersistentDataType.BYTE, 1) }
        setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
    }

    fun isDish(item: ItemStack): Boolean = item.serverItemKey()?.let { MealEffectTable[it] } != null

    fun anyInPeakSeason(ingredients: Iterable<ItemStack?>, now: Season.Sub = Season.Sub.now()): Boolean =
        ingredients.any { ingredient -> ingredient?.serverItem()?.peakSeason()?.contains(now) == true }
}
