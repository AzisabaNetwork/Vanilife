package net.azisaba.vanilife.cooking

import io.papermc.paper.registry.TypedKey
import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation
import net.azisaba.vanilife.item.ServerItem
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

/**
 * Bonus effects granted when eating a cooked dish (ported from PR #5 "more better cooking recipes").
 *
 * Effects are applied from [net.azisaba.vanilife.cooking.listener.MealBuffListener] rather than through the
 * item's consumable component, because server items are registered during bootstrap, before the potion effect
 * registry is available.
 */
enum class MealBuff(private val english: String, private val japanese: String) {
    SATIATED("Satiated", "満腹"),
    CAFFEINATED("Caffeinated", "カフェインチャージ"),
    SUGAR_RUSH("Sugar Rush", "シュガーラッシュ"),
    SPICY_POWER("Spicy Power", "スパイスパワー"),
    HEARTY("Hearty", "がっつり"),
    CRUNCHY("Crunchy", "サクサク"),
    GRILLED("Grilled", "香ばしい"),
    SEA_FRESH("Sea Fresh", "磯の香り"),
    ENERGIZED("Energized", "元気いっぱい"),
    PRESERVED("Preserved", "染みる味"),
    COMFORT("Comfort", "ほっこり"),
    WARMTH("Warmth", "ぽかぽか"),
    HOME_COOKED("Home Cooked", "おふくろの味"),
    HEARTY_STEW("Hearty Stew", "煮込みの力"),
    COOL_BREEZE("Cool Breeze", "そよ風"),
    DELIGHT("Delight", "しあわせ"),
    FRESH("Fresh", "新鮮"),
    LUXURIOUS("Luxurious", "贅沢"),
    UMAMI("Umami", "旨味"),
    SEA_FEAST("Sea Feast", "海の幸"),
    CHILLED("Chilled", "ひんやり"),
    SWEET("Sweet", "あまあま"),
    FRESH_CATCH("Fresh Catch", "獲れたて"),
    PLAIN("Plain", "素朴な味"),
    STREET_FOOD("Street Food", "屋台の味"),
    TERIYAKI_BOOST("Teriyaki Boost", "照り焼きブースト"),
    POWER_MEAL("Power Meal", "パワーごはん"),
    WARM_BOWL("Warm Bowl", "あったか麺"),
    STIR_FRIED("Stir-Fried", "鉄板の味"),
    MOONLIT("Moonlit", "月明かり"),
    ;

    val translationKey: String = "cooking.vanilife.buff.${name.lowercase()}"

    companion object {
        /** Action bar shown after eating: "<buff>: effect granted!" */
        const val MESSAGE_KEY: String = "cooking.vanilife.buff_granted"

        /** Action bar shown after eating a dish cooked from in-season ingredients. */
        const val SEASONAL_MESSAGE_KEY: String = "cooking.vanilife.buff_granted.seasonal"

        /** Action bar shown after eating tsukimi dango on a full-moon night. */
        const val FULL_MOON_MESSAGE_KEY: String = "cooking.vanilife.buff_granted.full_moon"

        fun us(): PackLanguage = entries.associate { it.translationKey to Translation.literal(it.english) } +
            (MESSAGE_KEY to Translation.placeholder() + Translation.literal(" boost!")) +
            (SEASONAL_MESSAGE_KEY to Translation.literal("Seasonal flavor! ") + Translation.placeholder() + Translation.literal(" boost lasts longer!")) +
            (FULL_MOON_MESSAGE_KEY to Translation.literal("Dango under the full moon! ") + Translation.placeholder() + Translation.literal(" boost lasts longer!"))

        fun jp(): PackLanguage = entries.associate { it.translationKey to Translation.literal(it.japanese) } +
            (MESSAGE_KEY to Translation.literal("「") + Translation.placeholder() + Translation.literal("」の効果がついた！")) +
            (SEASONAL_MESSAGE_KEY to Translation.literal("旬の味！「") + Translation.placeholder() + Translation.literal("」の効果が長持ち！")) +
            (FULL_MOON_MESSAGE_KEY to Translation.literal("満月の夜の月見団子！「") + Translation.placeholder() + Translation.literal("」の効果が長持ち！"))
    }
}

/** A dish's buff and the potion effects it grants. Effect values are taken from PR #5 as-is. */
class MealEffects(val buff: MealBuff, val effects: List<PotionEffect>) {
    /** The same buff with every effect lasting [multiplier] times longer. */
    fun extended(multiplier: Double): MealEffects =
        MealEffects(buff, effects.map { it.withDuration((it.duration * multiplier).toInt()) })
}

object MealEffectTable {
    private fun meal(buff: MealBuff, vararg effects: Triple<PotionEffectType, Int, Int>) =
        MealEffects(buff, effects.map { (type, seconds, amplifier) -> PotionEffect(type, seconds * 20, amplifier) })

    private fun effect(type: PotionEffectType, seconds: Int, amplifier: Int = 0) = Triple(type, seconds, amplifier)

    // Built lazily on first use: potion effect types are only available once the server is running
    private val table: Map<TypedKey<ServerItem>, MealEffects> by lazy {
        mapOf(
            CookingItems.BAMBOO_SHOOT_RICE to meal(MealBuff.SATIATED, effect(PotionEffectType.SATURATION, 8, 1)),
            CookingItems.COFFEE to meal(MealBuff.CAFFEINATED, effect(PotionEffectType.SPEED, 60), effect(PotionEffectType.HASTE, 30)),
            CookingItems.COTTON_CANDY to meal(MealBuff.SUGAR_RUSH, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.SPEED, 20)),
            CookingItems.CURRY_RICE to meal(MealBuff.SPICY_POWER, effect(PotionEffectType.FIRE_RESISTANCE, 90), effect(PotionEffectType.STRENGTH, 30)),
            CookingItems.EEL_RICE_BOWL to meal(MealBuff.HEARTY, effect(PotionEffectType.SATURATION, 10, 1), effect(PotionEffectType.REGENERATION, 8)),
            CookingItems.FRIED_HORSE_MACKEREL to meal(MealBuff.CRUNCHY, effect(PotionEffectType.SATURATION, 10, 1), effect(PotionEffectType.ABSORPTION, 12)),
            CookingItems.GRILLED_AYU to meal(MealBuff.GRILLED, effect(PotionEffectType.SATURATION, 8, 1), effect(PotionEffectType.REGENERATION, 6)),
            CookingItems.GRILLED_MACKEREL to meal(MealBuff.GRILLED, effect(PotionEffectType.SATURATION, 8, 1), effect(PotionEffectType.REGENERATION, 6)),
            CookingItems.GRILLED_PACIFIC_SAURY to meal(MealBuff.GRILLED, effect(PotionEffectType.SATURATION, 8, 1), effect(PotionEffectType.REGENERATION, 6)),
            CookingItems.GRILLED_SQUID to meal(MealBuff.SEA_FRESH, effect(PotionEffectType.SATURATION, 8, 1), effect(PotionEffectType.WATER_BREATHING, 20)),
            CookingItems.HAMBURG_STEAK to meal(MealBuff.ENERGIZED, effect(PotionEffectType.STRENGTH, 40), effect(PotionEffectType.SATURATION, 10, 1)),
            CookingItems.MARINATED_EGGPLANT to meal(MealBuff.PRESERVED, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.RESISTANCE, 20)),
            CookingItems.MISO_MACKEREL to meal(MealBuff.COMFORT, effect(PotionEffectType.SATURATION, 9, 1), effect(PotionEffectType.REGENERATION, 6)),
            CookingItems.MISO_SOUP to meal(MealBuff.WARMTH, effect(PotionEffectType.FIRE_RESISTANCE, 60), effect(PotionEffectType.SATURATION, 6, 1)),
            CookingItems.NIKUJAGA to meal(MealBuff.HOME_COOKED, effect(PotionEffectType.SATURATION, 10, 1), effect(PotionEffectType.REGENERATION, 8)),
            CookingItems.ODEN to meal(MealBuff.HEARTY_STEW, effect(PotionEffectType.SATURATION, 10, 1), effect(PotionEffectType.RESISTANCE, 30)),
            CookingItems.PARFAIT to meal(MealBuff.DELIGHT, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.SPEED, 15)),
            CookingItems.SALAD to meal(MealBuff.FRESH, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.REGENERATION, 5)),
            CookingItems.SALMON_ROE_SUSHI to meal(MealBuff.LUXURIOUS, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.ABSORPTION, 10)),
            CookingItems.SAUSAGE to meal(MealBuff.HEARTY, effect(PotionEffectType.STRENGTH, 30), effect(PotionEffectType.SATURATION, 8, 1)),
            CookingItems.SEA_URCHIN_SUSHI to meal(MealBuff.UMAMI, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.NIGHT_VISION, 20)),
            CookingItems.SEAFOOD_RICE_FOWL to meal(MealBuff.SEA_FEAST, effect(PotionEffectType.SATURATION, 10, 1), effect(PotionEffectType.REGENERATION, 8)),
            CookingItems.SHAVED_ICE to meal(MealBuff.CHILLED, effect(PotionEffectType.SLOWNESS, 10)),
            CookingItems.SOBA to meal(MealBuff.COMFORT, effect(PotionEffectType.SATURATION, 8, 1), effect(PotionEffectType.REGENERATION, 6)),
            CookingItems.SOFT_SERVE_ICE_CREAM to meal(MealBuff.SWEET, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.SPEED, 10)),
            CookingItems.SQUID_SUSHI to meal(MealBuff.FRESH_CATCH, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.ABSORPTION, 8)),
            CookingItems.STEAMED_RICE to meal(MealBuff.PLAIN, effect(PotionEffectType.SATURATION, 6, 1)),
            CookingItems.TAKOYAKI to meal(MealBuff.STREET_FOOD, effect(PotionEffectType.SATURATION, 8, 1), effect(PotionEffectType.SPEED, 10)),
            CookingItems.TAMAGO_SUSHI to meal(MealBuff.COMFORT, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.REGENERATION, 5)),
            CookingItems.TERIYAKI_YELLOWTAIL to meal(MealBuff.TERIYAKI_BOOST, effect(PotionEffectType.SATURATION, 9, 1), effect(PotionEffectType.STRENGTH, 20)),
            CookingItems.TSUKIMI_DANGO to meal(MealBuff.MOONLIT, effect(PotionEffectType.NIGHT_VISION, 180), effect(PotionEffectType.SLOW_FALLING, 30)),
            CookingItems.TONKATSU to meal(MealBuff.POWER_MEAL, effect(PotionEffectType.STRENGTH, 40), effect(PotionEffectType.SATURATION, 12, 1)),
            CookingItems.TUNA_SUSHI to meal(MealBuff.FRESH, effect(PotionEffectType.SATURATION, 6, 1), effect(PotionEffectType.ABSORPTION, 8)),
            CookingItems.UDON to meal(MealBuff.WARM_BOWL, effect(PotionEffectType.SATURATION, 10, 1), effect(PotionEffectType.REGENERATION, 8)),
            CookingItems.YAKISOBA to meal(MealBuff.STIR_FRIED, effect(PotionEffectType.SATURATION, 10, 1), effect(PotionEffectType.SPEED, 15)),
        )
    }

    /** The paper fan is a tool, so its "Cool Breeze" is granted on use instead of on consumption. */
    val paperFan: MealEffects by lazy { meal(MealBuff.COOL_BREEZE, effect(PotionEffectType.SLOW_FALLING, 10)) }

    operator fun get(item: TypedKey<ServerItem>): MealEffects? = table[item]
}
