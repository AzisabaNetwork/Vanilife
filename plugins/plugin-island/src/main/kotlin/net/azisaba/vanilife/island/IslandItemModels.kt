package net.azisaba.vanilife.island

import net.azisaba.packed.PackedKey
import net.azisaba.packed.itemModel
import net.azisaba.packed.items.PackItemModel
import net.azisaba.packed.items.properties.PackModelItemModelProperties
import net.azisaba.vanilife.Vanilife

object IslandItemModels {
    val TRAVEL_TICKET: PackedKey<PackItemModel> = PackedKey.itemModel(Vanilife.NAMESPACE, "travel_ticket")

    fun travelTicket(): PackItemModel = PackItemModel(PackModelItemModelProperties(IslandModels.TRAVEL_TICKET))
}
