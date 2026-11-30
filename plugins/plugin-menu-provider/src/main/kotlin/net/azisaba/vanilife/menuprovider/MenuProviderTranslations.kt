package net.azisaba.vanilife.menuprovider

import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation

object MenuProviderTranslations {
    const val DIALOG_VANILIFE_DISCORD: String = "dialog.vanilife.discord"

    const val DIALOG_VANILIFE_SETTINGS: String = "dialog.vanilife.settings"

    const val DIALOG_VANILIFE_IN_SEASON: String = "dialog.vanilife.in_season"
    const val DIALOG_VANILIFE_IN_SEASON_SUMMARY: String = "dialog.vanilife.in_season.summary"
    const val DIALOG_VANILIFE_IN_SEASON_NONE: String = "dialog.vanilife.in_season.none"

    const val DIALOG_VANILIFE_MENU: String = "dialog.vanilife.menu"
    const val DIALOG_VANILIFE_MENU_DISCORD: String = "dialog.vanilife.menu.discord"
    const val DIALOG_VANILIFE_MENU_RETURN_TO_ISLAND: String = "dialog.vanilife.menu.return_to_island"
    const val DIALOG_VANILIFE_MENU_SETTINGS: String = "dialog.vanilife.menu.settings"
    const val DIALOG_VANILIFE_MENU_STORAGE: String = "dialog.vanilife.menu.storage"
    const val DIALOG_VANILIFE_MENU_TRASH: String = "dialog.vanilife.menu.trash"

    const val INVENTORY_VANILIFE_STORAGE: String = "inventory.vanilife.storage"
    const val INVENTORY_VANILIFE_TRASH: String = "inventory.vanilife.trash"

    fun us(): PackLanguage = mapOf(
        DIALOG_VANILIFE_DISCORD to Translation.literal("Join our Discord"),
        DIALOG_VANILIFE_SETTINGS to Translation.literal("Game Settings"),
        DIALOG_VANILIFE_IN_SEASON to Translation.literal("In Season Now"),
        DIALOG_VANILIFE_IN_SEASON_SUMMARY to Translation.literal("It is ") + Translation.placeholder() +
            Translation.literal(". These are at their best now. Dishes cooked with them glitter and their boosts last longer."),
        DIALOG_VANILIFE_IN_SEASON_NONE to Translation.literal("Nothing is in season right now."),
        DIALOG_VANILIFE_MENU to Translation.literal("Vanilife Menu"),
        DIALOG_VANILIFE_MENU_DISCORD to Translation.literal("Discord"),
        DIALOG_VANILIFE_MENU_RETURN_TO_ISLAND to Translation.literal("Return to Island"),
        DIALOG_VANILIFE_MENU_SETTINGS to Translation.literal("Game Settings"),
        DIALOG_VANILIFE_MENU_STORAGE to Translation.literal("Storage"),
        DIALOG_VANILIFE_MENU_TRASH to Translation.literal("Trash"),
        INVENTORY_VANILIFE_STORAGE to Translation.literal("Storage"),
        INVENTORY_VANILIFE_TRASH to Translation.literal("To delete items, place them here"),
    )

    fun jp(): PackLanguage = mapOf(
        DIALOG_VANILIFE_DISCORD to Translation.literal("Discordに参加する"),
        DIALOG_VANILIFE_SETTINGS to Translation.literal("ゲーム設定"),
        DIALOG_VANILIFE_IN_SEASON to Translation.literal("いまが旬"),
        DIALOG_VANILIFE_IN_SEASON_SUMMARY to Translation.literal("いまは") + Translation.placeholder() +
            Translation.literal("。旬の食材を使った料理はキラキラ光り、食べたときの効果が長持ちします。"),
        DIALOG_VANILIFE_IN_SEASON_NONE to Translation.literal("いまが旬のものはありません。"),
        DIALOG_VANILIFE_MENU to Translation.literal("ばにらいふメニュー"),
        DIALOG_VANILIFE_MENU_DISCORD to Translation.literal("Discord"),
        DIALOG_VANILIFE_MENU_RETURN_TO_ISLAND to Translation.literal("島に戻る"),
        DIALOG_VANILIFE_MENU_SETTINGS to Translation.literal("ゲーム設定"),
        DIALOG_VANILIFE_MENU_STORAGE to Translation.literal("収納"),
        DIALOG_VANILIFE_MENU_TRASH to Translation.literal("ごみ箱"),
        INVENTORY_VANILIFE_STORAGE to Translation.literal("収納"),
        INVENTORY_VANILIFE_TRASH to Translation.literal("ここに置いたアイテムは削除されます"),
    )
}
