package net.azisaba.vanilife.npc.wrapper

import net.azisaba.vanilife.npc.NpcType
import net.azisaba.vanilife.npc.trading.NpcOffersLoader
import org.bukkit.Bukkit
import org.bukkit.inventory.Merchant
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate

interface NpcMerchantAccessor {
    val merchant: Merchant

    fun rollMerchantRecipes()

    /**
     * Re-rolls the trades if they were rolled on an earlier day.
     *
     * Merchant trades are never restocked otherwise, and the server is not restarted, so an NPC whose chunk stays
     * loaded would keep its used-up trades (including the one-time seasonal request) indefinitely. Re-rolling daily
     * also keeps seasonal offers current, since the sub-season can only change with the date.
     */
    fun refreshMerchantRecipesIfStale()
}

internal class NpcMerchantAccessorImpl(private val npcType: NpcType) : KoinComponent, NpcMerchantAccessor {
    override val merchant: Merchant = Bukkit.createMerchant()

    private val offersLoader: NpcOffersLoader by inject()

    private var rolledOn: LocalDate? = null

    init {
        rollMerchantRecipes()
    }

    override fun rollMerchantRecipes() {
        val offers = offersLoader.get(npcType)
        rolledOn = LocalDate.now()
        merchant.recipes = offers.roll()
    }

    override fun refreshMerchantRecipesIfStale() {
        if (rolledOn != LocalDate.now()) {
            rollMerchantRecipes()
        }
    }
}
