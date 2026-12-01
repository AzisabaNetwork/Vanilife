package net.azisaba.vanilife.enchanting

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.TooltipDisplay
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import kotlinx.serialization.Serializable
import net.azisaba.serialization.EnchantmentSerializer
import net.azisaba.serialization.KeySerializer
import net.azisaba.vanilife.DynamicContents
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.item.ServerItem
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.ItemType
import kotlin.collections.buildList

@Serializable
data class EnchantingRecipe(
    @Serializable(with = EnchantmentSerializer::class)
    val enchantment: Enchantment,
    @Serializable(with = KeySerializer::class)
    val ingredient: Key,
) {
    fun targetLevelFor(itemStack: ItemStack): Int? {
        if (itemStack.type == Material.AIR) return null
        if (!enchantment.canEnchantItem(itemStack)) return null

        val currentLevel = itemStack.getEnchantmentLevel(enchantment)
        return when {
            currentLevel == 0 -> 1
            currentLevel < enchantment.maxLevel -> currentLevel + 1
            else -> null
        }
    }

    fun matches(itemStack: ItemStack?, ingredientStack: ItemStack?): Boolean {
        val targetStack = itemStack ?: return false
        val ingredientStackValue = ingredientStack ?: return false
        return targetLevelFor(targetStack) != null && createIngredientItem().isSimilar(ingredientStackValue)
    }

    fun requiredLevel(itemStack: ItemStack): Int? {
        val targetLevel = targetLevelFor(itemStack) ?: return null
        return enchantment.getMinModifiedCost(targetLevel)
    }

    fun createIngredientItem(): ItemStack {
        return resolveIngredientItem().clone().apply {
            amount = 1
        }
    }

    fun createResultItem(itemStack: ItemStack, level: Int): ItemStack {
        return itemStack.clone().apply {
            addUnsafeEnchantment(enchantment, level)
        }
    }

    fun createResultDisplayItem(
        itemStack: ItemStack,
        currentLevel: Int,
        level: Int,
        requiredLevel: Int,
        affordable: Boolean,
    ): ItemStack {
        return createResultItem(itemStack, level).apply {
            val requiredLevelColor = if (affordable) NamedTextColor.GREEN else NamedTextColor.RED
            setData(
                DataComponentTypes.ITEM_NAME,
                Component.text()
                    .color(NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false)
                    .append(
                        Component.text(EnchantingFonts.EnchantingIcons.EXPERIENCE, NamedTextColor.WHITE)
                            .font(EnchantingFonts.ENCHANTING_ICONS),
                    )
                    .appendSpace()
                    .append(
                        Component.translatable(
                            EnchantingTranslations.ENCHANTING_REQUIRED_LEVEL,
                            Component.text(requiredLevel, requiredLevelColor),
                        ),
                    )
                    .build(),
            )
            setData(
                DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay()
                    .addHiddenComponents(DataComponentTypes.ENCHANTMENTS, DataComponentTypes.STORED_ENCHANTMENTS)
                    .build(),
            )
            lore(
                buildList {
                    add(
                        Component.text()
                            .color(if (currentLevel > 0) NamedTextColor.AQUA else NamedTextColor.GREEN)
                            .decoration(TextDecoration.ITALIC, false)
                            .append(Component.text(if (currentLevel > 0) "^" else "+"))
                            .append(Component.text(" "))
                            .append(Component.translatable(enchantment))
                            .append(
                                if (currentLevel > 0) {
                                    Component.text(" ")
                                        .append(Component.text("("))
                                        .append(levelComponent(currentLevel))
                                        .append(Component.text(" -> "))
                                        .append(levelComponent(level))
                                        .append(Component.text(")"))
                                } else {
                                    Component.empty()
                                },
                            )
                            .build(),
                    )
                    itemStack.enchantments.entries
                        .asSequence()
                        .filter { (currentEnchantment, _) -> currentEnchantment != enchantment }
                        .sortedBy { (currentEnchantment, _) -> currentEnchantment.key().asString() }
                        .forEach { (currentEnchantment, currentEnchantmentLevel) ->
                            add(
                                Component.text()
                                    .color(NamedTextColor.GRAY)
                                    .decoration(TextDecoration.ITALIC, false)
                                    .append(Component.translatable(currentEnchantment))
                                    .append(Component.text(" "))
                                    .append(levelComponent(currentEnchantmentLevel))
                                    .build(),
                            )
                        }
                },
            )
        }
    }

    private fun resolveIngredientItem(): ItemStack {
        val registryAccess = RegistryAccess.registryAccess()
        val itemRegistry = registryAccess.getRegistry(RegistryKey.ITEM)
        val serverItemRegistry = registryAccess.getRegistry(RegistryKey.SERVER_ITEM)

        return when (val resolved = itemRegistry.get(ingredient) ?: serverItemRegistry.get(ingredient)) {
            is ItemType -> resolved.createItemStack(1)
            is ServerItem -> ItemStack.of(resolved, 1)
            else -> error("Cannot resolve ingredient item id: $ingredient")
        }
    }

    private fun levelComponent(level: Int): Component {
        val translationKey = when (level) {
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10 -> "enchantment.level.$level"
            else -> null
        } ?: return Component.text(level)
        return Component.translatable(translationKey)
    }

    companion object : DynamicContents<EnchantingRecipe>("enchanting_recipe", lazy { EnchantingRecipe.serializer() }) {
        // Without defaults the recipe folder starts empty and the enchanting screen has nothing to offer
        override fun defaultEntries(): Map<Key, EnchantingRecipe> = buildMap {
            val enchantmentRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)
            fun putRecipe(name: String, ingredient: String) {
                val key = Key.key(Vanilife.NAMESPACE, name)
                val enchantment = enchantmentRegistry.get(key) ?: return
                put(key, EnchantingRecipe(enchantment, Key.key("minecraft", ingredient)))
            }

            putRecipe("wheat_auto_replant", "wheat_seeds")
            putRecipe("carrot_auto_replant", "carrot")
            putRecipe("potato_auto_replant", "potato")
            putRecipe("beetroot_auto_replant", "beetroot_seeds")
            putRecipe("baked_potato_harvest", "baked_potato")
            putRecipe("no_crop_trample", "hay_block")
            putRecipe("auto_sapling", "oak_sapling")
            putRecipe("oak_timber", "oak_log")
            putRecipe("birch_timber", "birch_log")
            putRecipe("spruce_timber", "spruce_log")
            putRecipe("jungle_timber", "jungle_log")
            putRecipe("acacia_timber", "acacia_log")
            putRecipe("dark_oak_timber", "dark_oak_log")
            putRecipe("pale_oak_timber", "pale_oak_log")
            putRecipe("auto_smelt", "coal")
            putRecipe("vertical_mining_down_1", "pointed_dripstone")
            putRecipe("vertical_mining_up_1", "ladder")
            putRecipe("vertical_mining_up_down_1", "redstone")
            putRecipe("vein_mining", "raw_iron")
            putRecipe("range_mining_3x3x3", "gold_ingot")
            putRecipe("range_mining_5x5x5", "diamond")
        }
    }
}
