package net.azisaba.vanilife.menuprovider

import net.azisaba.packed.PackedKey
import net.azisaba.packed.font
import net.azisaba.packed.font.CharCodeFactory
import net.azisaba.packed.font.PackFont
import net.azisaba.packed.font.provider.PackBitmapFontProvider
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.menuprovider.tutorial.OnboardingPage
import net.kyori.adventure.key.Key

object MenuProviderFonts {
    val MENU_ICONS: PackedKey<PackFont> = PackedKey.font(Vanilife.NAMESPACE, "menu_icons")
    val ONBOARDING: PackedKey<PackFont> = PackedKey.font(Vanilife.NAMESPACE, "onboarding")

    /**
     * One bitmap provider per onboarding image. Each 256x144 image is cut into [OnboardingPage.IMAGE_ROWS] strips
     * of 9 px (one glyph per strip), so the image is drawn as that many lines of text whose line height matches
     * the strip height and leaves no seams. A glyph must stay within 256 px wide: the client packs glyphs into
     * 256x256 atlases, so wider images may not render at all.
     */
    fun onboarding(): PackFont = PackFont(
        OnboardingPage.entries.map { page ->
            PackBitmapFontProvider(
                file = Key.key(Vanilife.NAMESPACE, "onboarding/${page.id}.png"),
                chars = (0 until OnboardingPage.IMAGE_ROWS).map { row -> page.imageChar(row).toString() },
                ascent = 8,
                height = 9,
            )
        }
    )

    fun menuIcons(): PackFont = PackFont(
        listOf(
            PackBitmapFontProvider(
                file = Key.key(Vanilife.NAMESPACE, "icon/menu/discord.png"),
                chars = listOf(MenuIcons.DISCORD.toString()),
                ascent = 7,
                height = 8,
            ),
            PackBitmapFontProvider(
                file = Key.key(Vanilife.NAMESPACE, "icon/menu/menu.png"),
                chars = listOf(MenuIcons.MENU.toString()),
                ascent = 7,
                height = 8,
            ),
            PackBitmapFontProvider(
                file = Key.key(Vanilife.NAMESPACE, "icon/menu/return_to_island.png"),
                chars = listOf(MenuIcons.RETURN_TO_ISLAND.toString()),
                ascent = 7,
                height = 8,
            ),
            PackBitmapFontProvider(
                file = Key.key(Vanilife.NAMESPACE, "icon/menu/settings.png"),
                chars = listOf(MenuIcons.SETTINGS.toString()),
                ascent = 7,
                height = 8,
            ),
            PackBitmapFontProvider(
                file = Key.key(Vanilife.NAMESPACE, "icon/menu/storage.png"),
                chars = listOf(MenuIcons.STORAGE.toString()),
                ascent = 7,
                height = 8,
            ),
            PackBitmapFontProvider(
                file = Key.key(Vanilife.NAMESPACE, "icon/menu/trash.png"),
                chars = listOf(MenuIcons.TRASH.toString()),
                ascent = 7,
                height = 8,
            ),
        )
    )

    object MenuIcons : CharCodeFactory() {
        val MENU: Char = nextChar()
        val DISCORD: Char = nextChar()
        val RETURN_TO_ISLAND: Char = nextChar()
        val SETTINGS: Char = nextChar()
        val STORAGE: Char = nextChar()
        val TRASH: Char = nextChar()
    }
}
