package net.azisaba.vanilife.npc.trading

import org.bukkit.inventory.MerchantRecipe
import kotlin.random.Random

data class NpcOffers(val offers: List<NpcOffer>) {
    // Seasonal requests come first so they are never cut off by maxSize
    fun roll(maxSize: Int = DEFAULT_MAX_SIZE, random: Random = Random.Default): List<MerchantRecipe> = offers.shuffled(random)
        .sortedByDescending { it is NpcOffer.SeasonalRequest }
        .mapNotNull { it.offer(random) }
        .take(maxSize)

    companion object {
        const val DEFAULT_MAX_SIZE: Int = 12
    }
}
