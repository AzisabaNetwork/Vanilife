package net.azisaba.vanilife.island

import net.azisaba.packed.PackedKey
import net.azisaba.packed.itemModel
import net.azisaba.packed.items.PackItemModel
import net.azisaba.packed.items.properties.PackModelItemModelProperties
import net.azisaba.vanilife.Vanilife

object IslandItemModels {
    val TRAVEL_TICKET: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "travel_ticket")
    val STONE_BEGGING_BOWL: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "stone_begging_bowl")
    val JEWELED_BRANCH: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "jeweled_branch")
    val FIRE_RAT_ROBE: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "fire_rat_robe")
    val DRAGON_NECK_JEWEL: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "dragon_neck_jewel")
    val SWALLOW_COWRY: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "swallow_cowry")
    val DROP_BOOST_SCROLL: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "drop_boost_scroll")

    fun travelTicket(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.TRAVEL_TICKET))

    fun stoneBeggingBowl(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.STONE_BEGGING_BOWL))

    fun jeweledBranch(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.JEWELED_BRANCH))

    fun fireRatRobe(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.FIRE_RAT_ROBE))

    fun dragonNeckJewel(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.DRAGON_NECK_JEWEL))

    fun swallowCowry(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.SWALLOW_COWRY))

    fun dropBoostScroll(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.DROP_BOOST_SCROLL))
}
