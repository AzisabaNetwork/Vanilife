package net.azisaba.vanilife.island.taketori

import io.papermc.paper.registry.TypedKey
import net.azisaba.vanilife.island.IslandItems
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.item.ServerItem

/**
 * The five impossible treasures from the Tale of the Bamboo Cutter. Each one is found through a different part of
 * island life; see [FiveTreasuresListener].
 */
enum class FiveTreasure {
    /** Mined from natural stone in the resource world. */
    STONE_BEGGING_BOWL,

    /** Found inside a glowing bamboo on an island. */
    JEWELED_BRANCH,

    /** Taken out of a furnace, smoker or blast furnace. */
    FIRE_RAT_ROBE,

    /** Dropped by the Ender Dragon defeated on an island. */
    DRAGON_NECK_JEWEL,

    /** Caught while fishing. */
    SWALLOW_COWRY,
    ;

    private val bit: Int = 1 shl ordinal

    // Getters rather than stored properties, so that the enum can be used without the server registries (unit tests)
    val item: TypedKey<ServerItem>
        get() = when (this) {
            STONE_BEGGING_BOWL -> IslandItems.STONE_BEGGING_BOWL
            JEWELED_BRANCH -> IslandItems.JEWELED_BRANCH
            FIRE_RAT_ROBE -> IslandItems.FIRE_RAT_ROBE
            DRAGON_NECK_JEWEL -> IslandItems.DRAGON_NECK_JEWEL
            SWALLOW_COWRY -> IslandItems.SWALLOW_COWRY
        }

    val translationKey: String
        get() = "item.vanilife.${name.lowercase()}"

    val hintKey: String
        get() = "${IslandTranslations.ISLAND_FIVE_TREASURES_HINT_PREFIX}.${name.lowercase()}"

    companion object {
        /** The treasures recorded in [mask], a bit set of found treasures. */
        fun decode(mask: Int): Set<FiveTreasure> = entries.filterTo(LinkedHashSet()) { mask and it.bit != 0 }

        fun encode(treasures: Set<FiveTreasure>): Int = treasures.fold(0) { mask, treasure -> mask or treasure.bit }
    }
}
