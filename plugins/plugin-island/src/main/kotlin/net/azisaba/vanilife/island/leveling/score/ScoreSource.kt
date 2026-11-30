package net.azisaba.vanilife.island.leveling.score

import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.set.RegistrySet
import io.papermc.paper.registry.set.RegistryValueSet
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.azisaba.serialization.BlockTypeSetSerializer
import net.azisaba.serialization.EntityTypeSetSerializer
import net.azisaba.vanilife.DynamicContents
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.leveling.IslandLevelPredicate
import net.azisaba.vanilife.registry.data.ServerItemCategory
import net.kyori.adventure.key.Key
import org.bukkit.block.BlockState
import org.bukkit.block.BlockType
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.inventory.ItemStack
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Serializable
sealed interface ScoreSource {
    val rule: ScoringRule

    val targetLevel: IslandLevelPredicate

    fun score(context: ScoringContext, nowMillis: Long): ScoringRule.Result = rule.calculate(context, nowMillis)

    companion object : DynamicContents<ScoreSource>("score_source", lazy { ScoreSource.serializer() }) {
        fun byLevel(level: Int): Set<ScoreSource> = filter {
            it.targetLevel.matches(level)
        }.toSet()

        override fun defaultEntries(): Map<Key, ScoreSource> = mapOf(
            Key.key(Vanilife.NAMESPACE, "harvest_crops") to Harvest(
                crops = RegistrySet.valueSet(
                    RegistryKey.BLOCK,
                    listOf(
                        BlockType.WHEAT,
                        BlockType.CARROTS,
                        BlockType.POTATOES,
                        BlockType.BEETROOTS,
                        BlockType.MELON,
                        BlockType.PUMPKIN,
                        BlockType.SUGAR_CANE,
                        BlockType.BAMBOO,
                    ),
                ),
                rule = ScoringRule(
                    baseScore = 15.0,
                    minMultiplier = 0.2,
                    decayCount = 32,
                    recoveryDuration = 3.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
            Key.key(Vanilife.NAMESPACE, "break_logs") to BreakBlock(
                blocks = RegistrySet.valueSet(
                    RegistryKey.BLOCK,
                    listOf(
                        BlockType.OAK_LOG,
                        BlockType.BIRCH_LOG,
                        BlockType.SPRUCE_LOG,
                        BlockType.JUNGLE_LOG,
                        BlockType.ACACIA_LOG,
                        BlockType.DARK_OAK_LOG,
                        BlockType.CHERRY_LOG,
                        BlockType.MANGROVE_LOG,
                        BlockType.PALE_OAK_LOG,
                    ),
                ),
                rule = ScoringRule(
                    baseScore = 12.0,
                    minMultiplier = 0.2,
                    decayCount = 40,
                    recoveryDuration = 3.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
            Key.key(Vanilife.NAMESPACE, "place_building_blocks") to PlaceBlock(
                blocks = RegistrySet.valueSet(
                    RegistryKey.BLOCK,
                    listOf(
                        BlockType.OAK_PLANKS,
                        BlockType.BIRCH_PLANKS,
                        BlockType.SPRUCE_PLANKS,
                        BlockType.JUNGLE_PLANKS,
                        BlockType.ACACIA_PLANKS,
                        BlockType.DARK_OAK_PLANKS,
                        BlockType.CHERRY_PLANKS,
                        BlockType.MANGROVE_PLANKS,
                        BlockType.BAMBOO_PLANKS,
                        BlockType.PALE_OAK_PLANKS,
                        BlockType.COBBLESTONE,
                        BlockType.STONE_BRICKS,
                        BlockType.BRICKS,
                        BlockType.GLASS,
                        BlockType.TORCH,
                        BlockType.LANTERN,
                    ),
                ),
                rule = ScoringRule(
                    baseScore = 8.0,
                    minMultiplier = 0.25,
                    decayCount = 64,
                    recoveryDuration = 2.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
            Key.key(Vanilife.NAMESPACE, "breed_animals") to Breed(
                entities = RegistrySet.valueSet(
                    RegistryKey.ENTITY_TYPE,
                    listOf(
                        EntityType.COW,
                        EntityType.SHEEP,
                        EntityType.PIG,
                        EntityType.CHICKEN,
                        EntityType.RABBIT,
                    ),
                ),
                rule = ScoringRule(
                    baseScore = 45.0,
                    minMultiplier = 0.2,
                    decayCount = 10,
                    recoveryDuration = 5.minutes,
                ),
                targetLevel = IslandLevelPredicate.AtLeast(5),
            ),
            Key.key(Vanilife.NAMESPACE, "visit_player") to VisitPlayer(
                firstVisitOnly = false,
                rule = ScoringRule(
                    baseScore = 60.0,
                    minMultiplier = 0.1,
                    decayCount = 5,
                    recoveryDuration = 300.seconds,
                ),
                targetLevel = IslandLevelPredicate.AtLeast(10),
            ),
            Key.key(Vanilife.NAMESPACE, "receive_like") to ReceiveLike(
                // Each player can like an island once a day, so this mostly limits likes from many alts
                rule = ScoringRule(
                    baseScore = 80.0,
                    minMultiplier = 0.1,
                    decayCount = 10,
                    recoveryDuration = 10.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
            Key.key(Vanilife.NAMESPACE, "catch_fish") to CatchFish(
                peakSeasonMultiplier = 1.5,
                rule = ScoringRule(
                    baseScore = 25.0,
                    minMultiplier = 0.2,
                    decayCount = 16,
                    recoveryDuration = 4.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
            Key.key(Vanilife.NAMESPACE, "eat_meals") to ConsumeItem(
                categories = setOf(ServerItemCategory.FOOD, ServerItemCategory.DRINK, ServerItemCategory.DESSERT),
                peakSeasonMultiplier = 1.5,
                rule = ScoringRule(
                    baseScore = 30.0,
                    minMultiplier = 0.1,
                    decayCount = 6,
                    recoveryDuration = 10.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
            Key.key(Vanilife.NAMESPACE, "harvest_seasonal_ingredients") to HarvestSeasonalItem(
                categories = setOf(ServerItemCategory.VEGETABLE, ServerItemCategory.FRUIT),
                rule = ScoringRule(
                    baseScore = 20.0,
                    minMultiplier = 0.2,
                    decayCount = 16,
                    recoveryDuration = 4.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
            Key.key(Vanilife.NAMESPACE, "moon_viewing") to MoonViewing(
                // Each player can view the moon once per full-moon night, so this only damps very large gatherings
                rule = ScoringRule(
                    baseScore = 300.0,
                    minMultiplier = 0.3,
                    decayCount = 20,
                    recoveryDuration = 30.minutes,
                ),
                targetLevel = IslandLevelPredicate.Always,
            ),
        )
    }

    @Serializable
    @SerialName("BreakBlock")
    data class BreakBlock(
        val blocks: @Serializable(with = BlockTypeSetSerializer::class) RegistryValueSet<BlockType>,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun containsBlock(blockState: BlockState): Boolean = blocks.contains(blockState.type.asBlockType()!!)
    }

    @Serializable
    @SerialName("PlaceBlock")
    data class PlaceBlock(
        val blocks: @Serializable(with = BlockTypeSetSerializer::class) RegistryValueSet<BlockType>,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun containsBlock(blockState: BlockState): Boolean = blocks.contains(blockState.type.asBlockType()!!)
    }

    @Serializable
    @SerialName("Breed")
    data class Breed(
        val entities: @Serializable(with = EntityTypeSetSerializer::class) RegistryValueSet<EntityType>,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun containsEntity(entity: Entity): Boolean = entities.contains(entity.type)
    }

    @Serializable
    @SerialName("Harvest")
    data class Harvest(
        val crops: @Serializable(with = BlockTypeSetSerializer::class) RegistryValueSet<BlockType>,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun containsCrop(blockState: BlockState): Boolean = crops.contains(blockState.type.asBlockType()!!)
    }

    @Serializable
    @SerialName("VisitPlayer")
    data class VisitPlayer(
        val firstVisitOnly: Boolean = false,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource

    /** Another player liking the island. */
    @Serializable
    @SerialName("ReceiveLike")
    data class ReceiveLike(
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource

    /**
     * Landing a fish in the fishing mini-game on the island.
     * Fish in their peak season give [peakSeasonMultiplier] times the score.
     */
    @Serializable
    @SerialName("CatchFish")
    data class CatchFish(
        val peakSeasonMultiplier: Double = 1.0,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun bonusMultiplier(item: ItemStack): Double = if (item.isInPeakSeason()) peakSeasonMultiplier else 1.0
    }

    /**
     * Eating or drinking a server item of one of [categories] (dishes, drinks, desserts) on the island.
     * Items in their peak season give [peakSeasonMultiplier] times the score.
     */
    @Serializable
    @SerialName("ConsumeItem")
    data class ConsumeItem(
        val categories: Set<@Serializable(with = ServerItemCategorySerializer::class) ServerItemCategory>,
        val peakSeasonMultiplier: Double = 1.0,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun containsItem(item: ItemStack): Boolean = item.serverItem()?.category()?.let { it in categories } == true

        fun bonusMultiplier(item: ItemStack): Double = if (item.isInPeakSeason()) peakSeasonMultiplier else 1.0
    }

    /**
     * A block on the island dropping a server item of one of [categories] that is in its peak season,
     * e.g. seasonal vegetables from crops or fruits from leaves.
     */
    @Serializable
    @SerialName("HarvestSeasonalItem")
    data class HarvestSeasonalItem(
        val categories: Set<@Serializable(with = ServerItemCategorySerializer::class) ServerItemCategory>,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun containsItem(item: ItemStack): Boolean =
            item.serverItem()?.category()?.let { it in categories } == true && item.isInPeakSeason()
    }

    /**
     * Viewing the moon from the island on a real-world full-moon night, once per player and night.
     * Each player who already viewed the moon on the same island that night adds [companionBonus] to the multiplier,
     * up to [maxCompanionBonus], and the harvest moon multiplies the score by [harvestMoonMultiplier].
     */
    @Serializable
    @SerialName("MoonViewing")
    data class MoonViewing(
        val companionBonus: Double = 0.5,
        val maxCompanionBonus: Double = 2.0,
        val harvestMoonMultiplier: Double = 2.0,
        override val rule: ScoringRule,
        override val targetLevel: IslandLevelPredicate,
    ) : ScoreSource {
        fun bonusMultiplier(companions: Int, harvestMoon: Boolean): Double {
            val gathering = 1.0 + (companionBonus * companions).coerceIn(0.0, maxCompanionBonus)
            return if (harvestMoon) gathering * harvestMoonMultiplier else gathering
        }
    }
}
