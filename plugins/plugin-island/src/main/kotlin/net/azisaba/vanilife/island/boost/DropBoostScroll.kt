package net.azisaba.vanilife.island.boost

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ItemLore
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.IslandItemModels
import net.azisaba.vanilife.island.IslandTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import java.util.UUID

/**
 * The drop boost scroll: a support item that starts a server-wide drop boost when its owner uses it.
 *
 * Only the player it was given to can use it, so it cannot be traded, and every scroll has its own id, so a copied
 * scroll cannot be used a second time ([DropBoostsTable.scrollId]). Scrolls do not stack.
 */
internal object DropBoostScroll {
    private val ID_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "drop_boost/id")
    private val MINUTES_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "drop_boost/minutes")
    private val PERCENT_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "drop_boost/percent")
    private val OWNER_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "drop_boost/owner")
    private val OWNER_NAME_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "drop_boost/owner_name")

    data class Info(val id: UUID, val minutes: Long, val percent: Int, val owner: UUID, val ownerName: String)

    fun create(owner: UUID, ownerName: String, minutes: Long, percent: Int): ItemStack = ItemStack.of(Material.PAPER).apply {
        setData(
            DataComponentTypes.ITEM_NAME,
            Component.translatable(IslandTranslations.ITEM_VANILIFE_DROP_BOOST_SCROLL, DropBoostService.COLOR),
        )
        setData(
            DataComponentTypes.LORE,
            ItemLore.lore(
                listOf(
                    Component.translatable(
                        IslandTranslations.ITEM_VANILIFE_DROP_BOOST_SCROLL_EFFECT,
                        NamedTextColor.WHITE,
                        Component.text(DropBoost.multiplierOf(percent)),
                        Component.text("+$percent%"),
                        Component.text(minutes),
                    ),
                    Component.translatable(IslandTranslations.ITEM_VANILIFE_DROP_BOOST_SCROLL_USE, NamedTextColor.GRAY),
                    Component.translatable(IslandTranslations.ITEM_VANILIFE_DROP_BOOST_SCROLL_OWNER, NamedTextColor.LIGHT_PURPLE, Component.text(ownerName)),
                ).map { it.decoration(TextDecoration.ITALIC, false) }
            ),
        )
        setData(DataComponentTypes.ITEM_MODEL, IslandItemModels.DROP_BOOST_SCROLL)
        setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
        setData(DataComponentTypes.MAX_STACK_SIZE, 1)
        editPersistentDataContainer {
            it.set(ID_KEY, PersistentDataType.STRING, UUID.randomUUID().toString())
            it.set(MINUTES_KEY, PersistentDataType.LONG, minutes)
            it.set(PERCENT_KEY, PersistentDataType.INTEGER, percent)
            it.set(OWNER_KEY, PersistentDataType.STRING, owner.toString())
            it.set(OWNER_NAME_KEY, PersistentDataType.STRING, ownerName)
        }
    }

    /** Reads a scroll, or returns null if [item] is not one. */
    fun read(item: ItemStack?): Info? {
        if (item == null || item.isEmpty) return null
        val container = item.persistentDataContainer
        val id = container.get(ID_KEY, PersistentDataType.STRING) ?: return null
        return Info(
            id = runCatching { UUID.fromString(id) }.getOrNull() ?: return null,
            minutes = container.get(MINUTES_KEY, PersistentDataType.LONG) ?: return null,
            percent = container.get(PERCENT_KEY, PersistentDataType.INTEGER) ?: return null,
            owner = container.get(OWNER_KEY, PersistentDataType.STRING)?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: return null,
            ownerName = container.get(OWNER_NAME_KEY, PersistentDataType.STRING).orEmpty(),
        )
    }
}
