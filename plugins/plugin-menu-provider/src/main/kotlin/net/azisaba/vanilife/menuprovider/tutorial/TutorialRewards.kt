package net.azisaba.vanilife.menuprovider.tutorial

import kotlinx.serialization.Serializable
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Vanilife
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import java.util.concurrent.ConcurrentHashMap

/** One reward entry. [item] is a namespaced item ID such as `minecraft:bread`. */
@Serializable
internal data class TutorialReward(val item: String, val count: Int = 1)

/**
 * Hands out the rewards for clearing tutorial steps and finishing the tutorial.
 *
 * Every reward is recorded in the player's PDC (`vanilife:tutorial_rewards`, the step names and [COMPLETE]),
 * so restarting the tutorial never pays out twice. Players who skip the tutorial never clear steps, so they get nothing.
 * Reading or writing the record must happen on the player's owning thread.
 */
internal class TutorialRewards(
    private val plugin: Plugin,
    private val config: ConfigurationHolder<TutorialConfiguration>,
) {
    // Warn only once per broken entry instead of every time a dialog is built
    private val warned: MutableSet<String> = ConcurrentHashMap.newKeySet()

    fun stepItems(step: TutorialStep): List<ItemStack> = resolve(config.value().stepRewards[step].orEmpty())

    fun completionItems(): List<ItemStack> = resolve(config.value().completionRewards)

    fun hasClaimed(player: Player, id: String): Boolean = id in claimed(player)

    fun grantStep(player: Player, step: TutorialStep) = grant(player, step.name, stepItems(step))

    fun grantCompletion(player: Player) = grant(player, COMPLETE, completionItems())

    private fun grant(player: Player, id: String, items: List<ItemStack>) {
        if (items.isEmpty()) return
        val claimed = claimed(player)
        if (id in claimed) return
        player.persistentDataContainer.set(KEY, STRINGS, (claimed + id).toList())

        // Whatever does not fit is dropped at the player's feet
        player.inventory.addItem(*items.map(ItemStack::clone).toTypedArray()).values.forEach { leftover ->
            player.world.dropItemNaturally(player.location, leftover)
        }

        player.sendMessage(
            Component.translatable(
                TutorialTranslations.CHAT_VANILIFE_TUTORIAL_REWARD,
                NamedTextColor.GOLD,
                Component.join(
                    JoinConfiguration.separator(Component.translatable(TutorialTranslations.CHAT_VANILIFE_TUTORIAL_REWARD_SEPARATOR)),
                    items.map { itemLabel(it).color(NamedTextColor.WHITE) },
                ),
            )
        )
    }

    private fun claimed(player: Player): Set<String> = player.persistentDataContainer.get(KEY, STRINGS).orEmpty().toSet()

    private fun resolve(rewards: List<TutorialReward>): List<ItemStack> = rewards.flatMap { reward ->
        val material = Material.matchMaterial(reward.item)
        if (material == null || !material.isItem || material.isAir || reward.count <= 0) {
            if (warned.add("${reward.item}x${reward.count}")) {
                plugin.logger.warning("Skipping invalid tutorial reward: ${reward.item} x${reward.count}")
            }
            return@flatMap emptyList()
        }
        // Split into full stacks so large counts stay valid item stacks
        val maxStack = material.maxStackSize.coerceAtLeast(1)
        (0 until reward.count step maxStack).map { given -> ItemStack.of(material, minOf(maxStack, reward.count - given)) }
    }

    companion object {
        const val COMPLETE: String = "COMPLETE"

        private val KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "tutorial_rewards")
        private val STRINGS = PersistentDataType.LIST.strings()

        /** `Bread ×16`, with the item tooltip on hover. */
        fun itemLabel(item: ItemStack): Component = Component.text()
            .append(Component.translatable(item.type.translationKey()))
            .append(Component.text(" ×${item.amount}"))
            .hoverEvent(item.asHoverEvent())
            .build()
    }
}
