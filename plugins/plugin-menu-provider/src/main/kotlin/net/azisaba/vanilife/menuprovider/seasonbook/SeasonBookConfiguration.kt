package net.azisaba.vanilife.menuprovider.seasonbook

import kotlinx.serialization.Serializable
import net.azisaba.serialization.IntProvider
import net.azisaba.vanilife.ItemStackProvider
import net.azisaba.vanilife.Vanilife
import net.kyori.adventure.key.Key

/** Rewards for completing a page of the [SeasonBook]; every entry is given. */
@Serializable
internal data class SeasonBookConfiguration(
    val completionRewards: List<ItemStackProvider> = listOf(
        reward("minecraft", "emerald", 24, 32),
        reward("minecraft", "diamond", 3, 5),
        reward("minecraft", "experience_bottle", 16, 24),
        reward(Vanilife.NAMESPACE, "travel_ticket", 2, 2),
    ),
)

private fun reward(namespace: String, name: String, min: Int, max: Int): ItemStackProvider = ItemStackProvider(
    id = Key.key(namespace, name),
    count = if (min == max) IntProvider.Constant(min) else IntProvider.Uniform(min, max),
)
