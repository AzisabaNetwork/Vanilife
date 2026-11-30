package net.azisaba.vanilife.npc.wrapper

import net.azisaba.vanilife.Season
import net.azisaba.vanilife.npc.NpcType
import net.azisaba.vanilife.npc.trading.NpcOffersLoader
import org.bukkit.Bukkit
import org.bukkit.inventory.Merchant
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

interface NpcMerchantAccessor {
    val merchant: Merchant

    fun rollMerchantRecipes()

    /** Re-rolls the trades if the sub-season changed since the last roll, so seasonal offers stay current. */
    fun refreshMerchantRecipesIfSeasonChanged()
}

internal class NpcMerchantAccessorImpl(private val npcType: NpcType) : KoinComponent, NpcMerchantAccessor {
    override val merchant: Merchant = Bukkit.createMerchant()

    private val offersLoader: NpcOffersLoader by inject()

    private var rolledSeason: Season.Sub? = null

    init {
        rollMerchantRecipes()
    }

    override fun rollMerchantRecipes() {
        val offers = offersLoader.get(npcType)
        rolledSeason = Season.Sub.now()
        merchant.recipes = offers.roll()
    }

    override fun refreshMerchantRecipesIfSeasonChanged() {
        if (rolledSeason != Season.Sub.now()) {
            rollMerchantRecipes()
        }
    }
}
