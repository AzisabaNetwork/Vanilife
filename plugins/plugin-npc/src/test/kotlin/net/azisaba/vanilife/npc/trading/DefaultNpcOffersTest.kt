package net.azisaba.vanilife.npc.trading

import net.azisaba.vanilife.ItemStackProvider
import net.azisaba.vanilife.npc.NpcType
import org.bukkit.Material
import kotlin.test.Test
import kotlin.test.assertTrue

class DefaultNpcOffersTest {
    // A typo in a default item id would only show up as a broken trade on the live server
    @Test
    fun everyVanillaItemInTheDefaultOffersExists() {
        val unknown = NpcType.entries
            .flatMap { DefaultNpcOffers.forType(it).values }
            .flatMap(::itemsOf)
            .map(ItemStackProvider::id)
            .filter { it.namespace() == "minecraft" }
            .filter { Material.getMaterial(it.value().uppercase()) == null }

        assertTrue(unknown.isEmpty(), "Unknown items: $unknown")
    }

    private fun itemsOf(offer: NpcOffer): List<ItemStackProvider> = when (offer) {
        is NpcOffer.Item -> listOfNotNull(offer.result, offer.cost, offer.secondaryCost)
        is NpcOffer.RandomChoice -> offer.entries.flatMap(::itemsOf)
        is NpcOffer.WeightedRandomChoice -> offer.entries.flatMap { itemsOf(it.offer) }
        is NpcOffer.WithProbability -> itemsOf(offer.offer)
        is NpcOffer.WithSeasons -> itemsOf(offer.offer)
        is NpcOffer.WithSeasonalDiscount -> itemsOf(offer.offer)
        is NpcOffer.SeasonalRequest -> listOf(offer.reward)
    }
}
