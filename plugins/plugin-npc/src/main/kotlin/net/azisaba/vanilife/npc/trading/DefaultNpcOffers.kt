package net.azisaba.vanilife.npc.trading

import net.azisaba.serialization.IntProvider
import net.azisaba.vanilife.ItemStackProvider
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.npc.NpcType
import net.azisaba.vanilife.registry.data.ServerItemCategory
import net.kyori.adventure.key.Key

/**
 * The default trades of each NPC type, written to `offers/<type>/` by [NpcOffersLoader] and kept in sync with
 * this code while unedited.
 */
internal object DefaultNpcOffers {
    val ARMOR_TRIMS: List<String> = listOf(
        "coast", "dune", "wild", "sentry", "vex", "tide", "ward", "eye", "rib", "snout", "spire", "wayfinder",
        "shaper", "raiser", "host", "silence", "bolt", "flow",
    )

    val POTTERY_SHERDS: List<String> = listOf(
        "angler", "archer", "arms_up", "blade", "brewer", "burn", "danger", "explorer", "flow", "friend", "guster",
        "heart", "heartbreak", "howl", "miner", "mourner", "plenty", "prize", "scrape", "sheaf", "shelter", "skull",
        "snort",
    )

    val MUSIC_DISCS: List<String> = listOf(
        "13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward", "11", "wait", "otherside",
        "pigstep", "relic", "creator", "creator_music_box", "precipice",
    )

    fun forType(type: NpcType): Map<String, NpcOffer> = when (type) {
        NpcType.NEKO -> mapOf(
            "00_seasonal_request" to NpcOffer.SeasonalRequest(
                categories = setOf(ServerItemCategory.FISH),
                amount = 3,
                reward = mc("emerald", 6),
            ),
            "01_buy_fish" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("emerald", 1), vanilife("mackerel", 2)),
                    trade(mc("emerald", 1), vanilife("horse_mackerel", 2)),
                    trade(mc("emerald", 1), vanilife("sweetfish", 2)),
                    trade(mc("emerald", 1), vanilife("squid", 2)),
                    trade(mc("emerald", 2), vanilife("salmon", 2)),
                    trade(mc("emerald", 3), vanilife("tuna", 1)),
                    trade(mc("emerald", 2), vanilife("yellowtail", 1)),
                    trade(mc("emerald", 3), vanilife("eel", 1)),
                )
            ),
            "02_sell_seafood" to NpcOffer.RandomChoice(
                entries = listOf(
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("salmon_roe", 2), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("sardine", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("firefly_squid", 2), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("pike_conger", 1), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("skipjack_tuna", 1), mc("emerald", 2))),
                )
            ),
            "03_buy_cooked_dishes" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("emerald", 2), vanilife("grilled_mackerel", 1)),
                    trade(mc("emerald", 2), vanilife("grilled_ayu", 1)),
                    trade(mc("emerald", 3), vanilife("tuna_sushi", 1)),
                    trade(mc("emerald", 4), vanilife("eel_rice_bowl", 1)),
                    trade(mc("emerald", 4), vanilife("seafood_rice_fowl", 1)),
                )
            ),
            // Lets players below the travel level visit other islands, and gives emeralds a use
            "04_travel_ticket" to trade(vanilife("travel_ticket", 1), mc("emerald", 6), maxUses = 4),
            "05_sea_treasures" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("nautilus_shell", 2), mc("emerald", 12), maxUses = 2),
                    trade(mc("heart_of_the_sea", 1), mc("emerald", 48), mc("diamond", 2), maxUses = 1),
                    trade(mc("tropical_fish_bucket", 1), mc("emerald", 10), maxUses = 2),
                    trade(mc("axolotl_bucket", 1), mc("emerald", 16), maxUses = 1),
                    trade(mc("prismarine_shard", 16), mc("emerald", 8), maxUses = 2),
                )
            ),
        )
        NpcType.CREEPER -> mapOf(
            "00_seasonal_request" to NpcOffer.SeasonalRequest(
                categories = setOf(ServerItemCategory.VEGETABLE, ServerItemCategory.FRUIT),
                amount = 8,
                reward = mc("emerald", 5),
            ),
            "01_sell_fertilizer" to trade(vanilife("fertilizer", 4), mc("emerald", 1), maxUses = 16),
            "02_sell_grains" to NpcOffer.RandomChoice(
                entries = listOf(
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("rice", 4), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("soybeans", 4), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("buckwheat", 4), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("coffee_beans", 3), mc("emerald", 2))),
                )
            ),
            "03_sell_produce" to NpcOffer.RandomChoice(
                entries = listOf(
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("tomato", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("cucumber", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("eggplant", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("onion", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("lettuce", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("nappa_cabbage", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("strawberry", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("banana", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("peach", 2), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("persimmon", 2), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("orange", 3), mc("emerald", 2))),
                )
            ),
            "04_buy_crops" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("emerald", 1), mc("wheat", 16)),
                    trade(mc("emerald", 1), mc("carrot", 16)),
                    trade(mc("emerald", 1), mc("potato", 16)),
                    trade(mc("emerald", 1), mc("beetroot", 12)),
                )
            ),
        )
        NpcType.CAVEMAN -> mapOf(
            "01_buy_minerals" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("emerald", 1), mc("coal", 12)),
                    trade(mc("emerald", 1), mc("copper_ingot", 10)),
                    trade(mc("emerald", 1), mc("iron_ingot", 4)),
                    trade(mc("emerald", 2), mc("gold_ingot", 4)),
                )
            ),
            "02_sell_mining_supplies" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("torch", 16), mc("emerald", 1)),
                    trade(mc("lantern", 4), mc("emerald", 2)),
                    trade(mc("iron_pickaxe", 1), mc("emerald", 3)),
                    trade(mc("diamond", 1), mc("emerald", 6)),
                )
            ),
            "03_sell_root_vegetables" to NpcOffer.RandomChoice(
                entries = listOf(
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("bamboo_shoot", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("lotus_root", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("japanese_radish", 3), mc("emerald", 2))),
                    NpcOffer.WithSeasonalDiscount(trade(vanilife("sweet_potato", 3), mc("emerald", 2))),
                )
            ),
            // Long-term emerald sinks: rare finds that cannot be grown or caught
            "04_armor_trims" to NpcOffer.RandomChoice(
                entries = ARMOR_TRIMS.map { trade(mc("${it}_armor_trim_smithing_template", 1), mc("emerald", 32), maxUses = 1) }
            ),
            "05_pottery_sherds" to NpcOffer.RandomChoice(
                entries = POTTERY_SHERDS.map { trade(mc("${it}_pottery_sherd", 1), mc("emerald", 12), maxUses = 2) }
            ),
        )
        NpcType.ENDER -> mapOf(
            "01_buy_rare_drops" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("emerald", 2), mc("ender_pearl", 2)),
                    trade(mc("emerald", 1), mc("amethyst_shard", 4)),
                    trade(mc("emerald", 1), mc("quartz", 8)),
                )
            ),
            "02_sell_rare_materials" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(mc("experience_bottle", 4), mc("emerald", 3)),
                    trade(mc("chorus_fruit", 4), mc("emerald", 2)),
                    trade(mc("glowstone_dust", 8), mc("emerald", 2)),
                    trade(mc("end_stone", 16), mc("emerald", 2)),
                )
            ),
            "03_sell_desserts" to NpcOffer.RandomChoice(
                entries = listOf(
                    trade(vanilife("parfait", 1), mc("emerald", 3)),
                    trade(vanilife("soft_serve_ice_cream", 2), mc("emerald", 2)),
                    trade(vanilife("cotton_candy", 2), mc("emerald", 1)),
                    trade(vanilife("shaved_ice", 2), mc("emerald", 1)),
                )
            ),
            "04_music_discs" to NpcOffer.RandomChoice(
                entries = MUSIC_DISCS.map { trade(mc("music_disc_$it", 1), mc("emerald", 24), maxUses = 1) }
            ),
            // Seasonal curios: each file only offers something during its own season
            "05_spring_curios" to seasonal(
                Season.SPRING,
                trade(mc("cherry_sapling", 1), mc("emerald", 12), maxUses = 2),
                trade(mc("pink_petals", 16), mc("emerald", 8), maxUses = 2),
                trade(mc("flowering_azalea", 4), mc("emerald", 8), maxUses = 2),
                trade(mc("lilac", 4), mc("emerald", 6), maxUses = 2),
            ),
            "05_summer_curios" to seasonal(
                Season.SUMMER,
                trade(mc("sea_lantern", 8), mc("emerald", 12), maxUses = 2),
                trade(mc("sunflower", 4), mc("emerald", 6), maxUses = 2),
                trade(mc("peony", 4), mc("emerald", 6), maxUses = 2),
                trade(mc("glowstone", 8), mc("emerald", 10), maxUses = 2),
            ),
            "05_fall_curios" to seasonal(
                Season.FALL,
                trade(mc("pale_oak_sapling", 1), mc("emerald", 12), maxUses = 2),
                trade(mc("jack_o_lantern", 8), mc("emerald", 8), maxUses = 2),
                trade(mc("rose_bush", 4), mc("emerald", 6), maxUses = 2),
                trade(mc("dark_oak_sapling", 4), mc("emerald", 6), maxUses = 2),
            ),
            "05_winter_curios" to seasonal(
                Season.WINTER,
                trade(mc("blue_ice", 16), mc("emerald", 12), maxUses = 2),
                trade(mc("packed_ice", 32), mc("emerald", 8), maxUses = 2),
                trade(mc("snow_block", 32), mc("emerald", 4), maxUses = 2),
                trade(mc("spruce_sapling", 4), mc("emerald", 4), maxUses = 2),
            ),
        )
    }

    private fun seasonal(season: Season, vararg entries: NpcOffer): NpcOffer =
        NpcOffer.WithSeasons(NpcOffer.RandomChoice(entries.toList()), season.subSeasons().toSet())

    private fun trade(
        result: ItemStackProvider,
        cost: ItemStackProvider,
        secondaryCost: ItemStackProvider? = null,
        maxUses: Int = 8,
    ): NpcOffer.Item = NpcOffer.Item(
        result = result,
        cost = cost,
        secondaryCost = secondaryCost,
        maxUses = maxUses,
    )

    private fun mc(name: String, count: Int): ItemStackProvider =
        ItemStackProvider(Key.key("minecraft", name), IntProvider.Constant(count))

    private fun vanilife(name: String, count: Int): ItemStackProvider =
        ItemStackProvider(Key.key(Vanilife.NAMESPACE, name), IntProvider.Constant(count))
}
