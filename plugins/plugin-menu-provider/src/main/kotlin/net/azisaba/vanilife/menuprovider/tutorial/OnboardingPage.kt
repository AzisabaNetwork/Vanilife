package net.azisaba.vanilife.menuprovider.tutorial

import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.menuprovider.MenuProviderFonts
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor

/**
 * Pages of the first-join onboarding popup, in display order.
 *
 * Each page shows a large picture drawn with the [MenuProviderFonts.ONBOARDING] bitmap font
 * (`assets/vanilife/textures/onboarding/<id>.png`, 256x144), a title and a short text.
 */
enum class OnboardingPage(val icon: Key) {
    WELCOME(Key.key("block/oak_sapling")),
    GROW(Key.key("block/wheat_stage7")),
    WRACK(Key.key("block/glass")),
    PORTAL(Key.key("block/prismarine")),
    ;

    val id: String = name.lowercase()

    val number: Int
        get() = ordinal + 1

    val titleKey: String = "dialog.vanilife.onboarding.$id"

    val bodyKey: String = "$titleKey.body"

    /** Fixed custom click ID that opens this page, so the buttons never depend on an expiring callback. */
    val clickKey: Key = Key.key(Vanilife.NAMESPACE, "onboarding/page/$id")

    val isFirst: Boolean
        get() = ordinal == 0

    val isLast: Boolean
        get() = ordinal == entries.lastIndex

    fun previous(): OnboardingPage? = entries.getOrNull(ordinal - 1)

    fun next(): OnboardingPage? = entries.getOrNull(ordinal + 1)

    /** The private-use character drawing strip [row] of this page's image. */
    fun imageChar(row: Int): Char = IMAGE_FIRST_CHAR + ordinal * IMAGE_ROWS + row

    /** The whole image: one glyph per line, without shadow (a shadow draws dark lines along the edges). */
    fun image(): Component = Component.text((0 until IMAGE_ROWS).map(::imageChar).joinToString("\n"))
        .font(MenuProviderFonts.ONBOARDING)
        .color(NamedTextColor.WHITE)
        .shadowColor(ShadowColor.none())

    companion object {
        /** Number of 9 px strips a 144 px tall image is cut into. */
        const val IMAGE_ROWS: Int = 16

        private const val IMAGE_FIRST_CHAR: Char = ''

        val FIRST: OnboardingPage = entries.first()

        fun byClickKey(key: Key): OnboardingPage? = entries.firstOrNull { it.clickKey == key }
    }
}
