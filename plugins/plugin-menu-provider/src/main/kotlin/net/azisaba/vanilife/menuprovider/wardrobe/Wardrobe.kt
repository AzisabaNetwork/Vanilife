package net.azisaba.vanilife.menuprovider.wardrobe

import com.mojang.brigadier.Command
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.menuprovider.MenuProviderTranslations
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.NamespacedKey
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

/**
 * The wardrobe: outfits a player keeps and changes into, and wearing any item as a hat.
 *
 * Changing into an outfit swaps what the player wears (head, chest, legs and feet) with the outfit in the wardrobe,
 * so items are moved, never copied. Outfits are stored in the player's persistent data and survive death.
 * Call everything from the player's region thread.
 */
internal object Wardrobe {
    const val OUTFIT_COUNT: Int = 3

    /** The slots an outfit covers, in storage order. */
    val SLOTS: List<EquipmentSlot> = listOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)

    /** The items of outfit [index], one per [SLOTS] entry (empty items for empty slots). */
    fun outfit(player: Player, index: Int): List<ItemStack> {
        val stored = player.persistentDataContainer.get(outfitKey(index), PersistentDataType.LIST.byteArrays())
        return SLOTS.indices.map { i ->
            val bytes = stored?.getOrNull(i)
            if (bytes == null || bytes.isEmpty()) ItemStack.empty() else ItemStack.deserializeBytes(bytes)
        }
    }

    /** Swaps what [player] wears with outfit [index]. */
    fun changeInto(player: Player, index: Int) {
        val inventory = player.inventory
        val worn = SLOTS.map { slot -> inventory.getItem(slot).clone() }
        if (worn.any(::isBound)) {
            player.sendMessage(Component.translatable(MenuProviderTranslations.WARDROBE_BOUND, NamedTextColor.RED))
            return
        }

        val outfit = outfit(player, index)
        SLOTS.forEachIndexed { i, slot -> inventory.setItem(slot, outfit[i]) }
        player.persistentDataContainer.set(
            outfitKey(index),
            PersistentDataType.LIST.byteArrays(),
            worn.map { if (it.isEmpty) ByteArray(0) else it.serializeAsBytes() },
        )

        player.playSound(Sound.sound(SoundEventKeys.ITEM_ARMOR_EQUIP_LEATHER, Sound.Source.PLAYER, 1.0f, 1.0f))
        player.sendMessage(
            Component.translatable(MenuProviderTranslations.WARDROBE_CHANGED, NamedTextColor.LIGHT_PURPLE, Component.text(index + 1))
        )
    }

    /** Puts one of the item in [player]'s main hand on their head; the previous headwear goes to their inventory. */
    fun wearHat(player: Player) {
        val inventory = player.inventory
        val hand = inventory.itemInMainHand
        if (hand.isEmpty) {
            player.sendMessage(Component.translatable(MenuProviderTranslations.WARDROBE_HAT_EMPTY_HAND, NamedTextColor.RED))
            return
        }
        val previous = inventory.getItem(EquipmentSlot.HEAD)
        if (isBound(previous)) {
            player.sendMessage(Component.translatable(MenuProviderTranslations.WARDROBE_BOUND, NamedTextColor.RED))
            return
        }

        val hat = hand.asOne()
        inventory.setItemInMainHand(if (hand.amount > 1) hand.clone().apply { amount -= 1 } else ItemStack.empty())
        inventory.setItem(EquipmentSlot.HEAD, hat)
        if (!previous.isEmpty) {
            inventory.addItem(previous).values.forEach { rest -> player.world.dropItemNaturally(player.location, rest) }
        }

        player.playSound(Sound.sound(SoundEventKeys.ITEM_ARMOR_EQUIP_GENERIC, Sound.Source.PLAYER, 1.0f, 1.0f))
        player.sendMessage(Component.translatable(MenuProviderTranslations.WARDROBE_HAT_WORN, NamedTextColor.LIGHT_PURPLE, hat.displayName()))
    }

    /** `/hat`: wears the item in your main hand as a hat. */
    fun hatCommand(): LiteralCommandNode<CommandSourceStack> = Commands.literal("hat")
        .requires { it.executor is Player }
        .executes { ctx ->
            (ctx.source.executor as? Player)?.let(::wearHat)
            Command.SINGLE_SUCCESS
        }
        .build()

    /** `/wardrobe`: opens the wardrobe. */
    fun wardrobeCommand(): LiteralCommandNode<CommandSourceStack> = Commands.literal("wardrobe")
        .requires { it.executor is Player }
        .executes { ctx ->
            (ctx.source.executor as? Player)?.let { it.showDialog(WardrobeDialog.create(it)) }
            Command.SINGLE_SUCCESS
        }
        .build()

    // Curse of binding keeps an item on until it breaks or its wearer dies, so the wardrobe must not take it off
    private fun isBound(item: ItemStack): Boolean = !item.isEmpty && item.containsEnchantment(Enchantment.BINDING_CURSE)

    private fun outfitKey(index: Int): NamespacedKey {
        require(index in 0 until OUTFIT_COUNT) { "Outfit index out of range: $index" }
        return NamespacedKey(Vanilife.NAMESPACE, "wardrobe/outfit_$index")
    }
}
