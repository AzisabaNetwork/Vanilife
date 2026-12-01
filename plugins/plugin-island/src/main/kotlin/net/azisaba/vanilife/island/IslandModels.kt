package net.azisaba.vanilife.island

import net.azisaba.packed.PackedKey
import net.azisaba.packed.model
import net.azisaba.packed.models.PackModel
import net.azisaba.vanilife.Vanilife
import net.kyori.adventure.key.Key

object IslandModels {
    val TRAVEL_TICKET: PackedKey<PackModel> = PackedKey.model(Vanilife.NAMESPACE, "item/travel_ticket")
    val STONE_BEGGING_BOWL: PackedKey<PackModel> = PackedKey.model(Vanilife.NAMESPACE, "item/stone_begging_bowl")
    val JEWELED_BRANCH: PackedKey<PackModel> = PackedKey.model(Vanilife.NAMESPACE, "item/jeweled_branch")
    val FIRE_RAT_ROBE: PackedKey<PackModel> = PackedKey.model(Vanilife.NAMESPACE, "item/fire_rat_robe")
    val DRAGON_NECK_JEWEL: PackedKey<PackModel> = PackedKey.model(Vanilife.NAMESPACE, "item/dragon_neck_jewel")
    val SWALLOW_COWRY: PackedKey<PackModel> = PackedKey.model(Vanilife.NAMESPACE, "item/swallow_cowry")
    val DROP_BOOST_SCROLL: PackedKey<PackModel> = PackedKey.model(Vanilife.NAMESPACE, "item/drop_boost_scroll")

    fun travelTicket(): PackModel = PackModel.item(Key.key(Vanilife.NAMESPACE, "item/travel_ticket"))

    fun stoneBeggingBowl(): PackModel = PackModel.item(Key.key(Vanilife.NAMESPACE, "item/stone_begging_bowl"))

    fun jeweledBranch(): PackModel = PackModel.item(Key.key(Vanilife.NAMESPACE, "item/jeweled_branch"))

    fun fireRatRobe(): PackModel = PackModel.item(Key.key(Vanilife.NAMESPACE, "item/fire_rat_robe"))

    fun dragonNeckJewel(): PackModel = PackModel.item(Key.key(Vanilife.NAMESPACE, "item/dragon_neck_jewel"))

    fun swallowCowry(): PackModel = PackModel.item(Key.key(Vanilife.NAMESPACE, "item/swallow_cowry"))

    fun dropBoostScroll(): PackModel = PackModel.item(Key.key(Vanilife.NAMESPACE, "item/drop_boost_scroll"))
}
