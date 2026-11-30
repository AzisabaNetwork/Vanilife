package net.azisaba.vanilife.island

import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.TypedKey
import io.papermc.paper.registry.event.RegistryComposeEvent
import net.azisaba.packed.PackedKey
import net.azisaba.packed.items.PackItemModel
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.item.ServerItem
import net.azisaba.vanilife.registry.data.ServerItemCategory
import net.azisaba.vanilife.registry.data.ServerItemRegistryEntry
import net.kyori.adventure.key.Key

object IslandItems {
    /** Consumed to visit another island through [net.azisaba.vanilife.island.dialog.TravelDialog] without the level requirement. */
    val TRAVEL_TICKET: TypedKey<ServerItem> = RegistryKey.SERVER_ITEM.typedKey(Key.key(Vanilife.NAMESPACE, "travel_ticket"))

    // The five impossible treasures; see net.azisaba.vanilife.island.taketori.FiveTreasure
    val STONE_BEGGING_BOWL: TypedKey<ServerItem> = RegistryKey.SERVER_ITEM.typedKey(Key.key(Vanilife.NAMESPACE, "stone_begging_bowl"))
    val JEWELED_BRANCH: TypedKey<ServerItem> = RegistryKey.SERVER_ITEM.typedKey(Key.key(Vanilife.NAMESPACE, "jeweled_branch"))
    val FIRE_RAT_ROBE: TypedKey<ServerItem> = RegistryKey.SERVER_ITEM.typedKey(Key.key(Vanilife.NAMESPACE, "fire_rat_robe"))
    val DRAGON_NECK_JEWEL: TypedKey<ServerItem> = RegistryKey.SERVER_ITEM.typedKey(Key.key(Vanilife.NAMESPACE, "dragon_neck_jewel"))
    val SWALLOW_COWRY: TypedKey<ServerItem> = RegistryKey.SERVER_ITEM.typedKey(Key.key(Vanilife.NAMESPACE, "swallow_cowry"))

    internal fun bootstrap(event: RegistryComposeEvent<ServerItem, ServerItemRegistryEntry.Builder>) {
        event.registry().register(TRAVEL_TICKET, ::travelTicket)
        event.registry().register(STONE_BEGGING_BOWL) { treasure(it, IslandTranslations.ITEM_VANILIFE_STONE_BEGGING_BOWL, IslandItemModels.STONE_BEGGING_BOWL) }
        event.registry().register(JEWELED_BRANCH) { treasure(it, IslandTranslations.ITEM_VANILIFE_JEWELED_BRANCH, IslandItemModels.JEWELED_BRANCH) }
        event.registry().register(FIRE_RAT_ROBE) { treasure(it, IslandTranslations.ITEM_VANILIFE_FIRE_RAT_ROBE, IslandItemModels.FIRE_RAT_ROBE) }
        event.registry().register(DRAGON_NECK_JEWEL) { treasure(it, IslandTranslations.ITEM_VANILIFE_DRAGON_NECK_JEWEL, IslandItemModels.DRAGON_NECK_JEWEL) }
        event.registry().register(SWALLOW_COWRY) { treasure(it, IslandTranslations.ITEM_VANILIFE_SWALLOW_COWRY, IslandItemModels.SWALLOW_COWRY) }
    }

    private fun travelTicket(builder: ServerItemRegistryEntry.Builder) {
        builder.translationKey(IslandTranslations.ITEM_VANILIFE_TRAVEL_TICKET)
            .category(ServerItemCategory.TOOL)
            .itemModel(IslandItemModels.TRAVEL_TICKET)
    }

    private fun treasure(builder: ServerItemRegistryEntry.Builder, translationKey: String, itemModel: PackedKey<PackItemModel>) {
        builder.translationKey(translationKey)
            .category(ServerItemCategory.MATERIAL)
            .itemModel(itemModel)
    }
}
