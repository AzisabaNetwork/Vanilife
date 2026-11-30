package net.azisaba.vanilife.menuprovider

import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation

object MenuProviderTranslations {
    const val DIALOG_VANILIFE_DISCORD: String = "dialog.vanilife.discord"

    const val DIALOG_VANILIFE_SETTINGS: String = "dialog.vanilife.settings"

    const val DIALOG_VANILIFE_IN_SEASON: String = "dialog.vanilife.in_season"
    const val DIALOG_VANILIFE_IN_SEASON_SUMMARY: String = "dialog.vanilife.in_season.summary"
    const val DIALOG_VANILIFE_IN_SEASON_NONE: String = "dialog.vanilife.in_season.none"

    const val DIALOG_VANILIFE_SEASON_BOOK: String = "dialog.vanilife.season_book"
    const val DIALOG_VANILIFE_SEASON_BOOK_SUMMARY: String = "dialog.vanilife.season_book.summary"
    const val DIALOG_VANILIFE_SEASON_BOOK_HINT: String = "dialog.vanilife.season_book.hint"
    const val DIALOG_VANILIFE_SEASON_BOOK_COMPLETED_PAGES: String = "dialog.vanilife.season_book.completed_pages"
    const val DIALOG_VANILIFE_SEASON_BOOK_RECORDED: String = "dialog.vanilife.season_book.recorded"
    const val DIALOG_VANILIFE_SEASON_BOOK_MISSING: String = "dialog.vanilife.season_book.missing"

    const val SEASON_BOOK_PAGE: String = "season_book.vanilife.page"
    const val SEASON_BOOK_RECORDED: String = "season_book.vanilife.recorded"
    const val SEASON_BOOK_COMPLETED: String = "season_book.vanilife.completed"
    const val SEASON_BOOK_COMPLETED_REWARD: String = "season_book.vanilife.completed.reward"
    const val SEASON_BOOK_COMPLETED_BROADCAST: String = "season_book.vanilife.completed.broadcast"

    const val DIALOG_VANILIFE_MENU: String = "dialog.vanilife.menu"
    const val DIALOG_VANILIFE_MENU_DISCORD: String = "dialog.vanilife.menu.discord"
    const val DIALOG_VANILIFE_MENU_RETURN_TO_ISLAND: String = "dialog.vanilife.menu.return_to_island"
    const val DIALOG_VANILIFE_MENU_SETTINGS: String = "dialog.vanilife.menu.settings"
    const val DIALOG_VANILIFE_MENU_STORAGE: String = "dialog.vanilife.menu.storage"
    const val DIALOG_VANILIFE_MENU_TRASH: String = "dialog.vanilife.menu.trash"

    const val DIALOG_VANILIFE_WARDROBE: String = "dialog.vanilife.wardrobe"
    const val DIALOG_VANILIFE_WARDROBE_DESCRIPTION: String = "dialog.vanilife.wardrobe.description"
    const val DIALOG_VANILIFE_WARDROBE_OUTFIT: String = "dialog.vanilife.wardrobe.outfit"
    const val DIALOG_VANILIFE_WARDROBE_EMPTY: String = "dialog.vanilife.wardrobe.empty"
    const val DIALOG_VANILIFE_WARDROBE_HAT: String = "dialog.vanilife.wardrobe.hat"

    const val WARDROBE_CHANGED: String = "wardrobe.vanilife.changed"
    const val WARDROBE_BOUND: String = "wardrobe.vanilife.bound"
    const val WARDROBE_HAT_EMPTY_HAND: String = "wardrobe.vanilife.hat.empty_hand"
    const val WARDROBE_HAT_WORN: String = "wardrobe.vanilife.hat.worn"

    const val INVENTORY_VANILIFE_STORAGE: String = "inventory.vanilife.storage"
    const val INVENTORY_VANILIFE_TRASH: String = "inventory.vanilife.trash"

    fun us(): PackLanguage = mapOf(
        DIALOG_VANILIFE_DISCORD to Translation.literal("Join our Discord"),
        DIALOG_VANILIFE_SETTINGS to Translation.literal("Game Settings"),
        DIALOG_VANILIFE_IN_SEASON to Translation.literal("In Season Now"),
        DIALOG_VANILIFE_IN_SEASON_SUMMARY to Translation.literal("It is ") + Translation.placeholder() +
            Translation.literal(". These are at their best now. Dishes cooked with them glitter and their boosts last longer."),
        DIALOG_VANILIFE_IN_SEASON_NONE to Translation.literal("Nothing is in season right now."),
        DIALOG_VANILIFE_SEASON_BOOK to Translation.literal("Seasonal Book"),
        DIALOG_VANILIFE_SEASON_BOOK_SUMMARY to Translation.literal("Page: ") + Translation.placeholder() +
            Translation.literal("  Recorded: ") + Translation.placeholder(),
        DIALOG_VANILIFE_SEASON_BOOK_HINT to Translation.literal(
            "Get foods that are in season this season, by harvesting, fishing, cooking or trading, to record them. " +
                "Fill the page for a reward. A new page starts every season, so you can fill the same season again next year."
        ),
        DIALOG_VANILIFE_SEASON_BOOK_COMPLETED_PAGES to Translation.literal("Pages completed so far: ") + Translation.placeholder(),
        DIALOG_VANILIFE_SEASON_BOOK_RECORDED to Translation.literal("✔ Recorded"),
        DIALOG_VANILIFE_SEASON_BOOK_MISSING to Translation.literal("Not found yet"),
        SEASON_BOOK_PAGE to Translation.placeholder() + Translation.literal(" ") + Translation.placeholder(),
        SEASON_BOOK_RECORDED to Translation.literal("Recorded ") + Translation.placeholder() +
            Translation.literal(" in the Seasonal Book (") + Translation.placeholder() + Translation.literal(")"),
        SEASON_BOOK_COMPLETED to Translation.literal("You completed the ") + Translation.placeholder() +
            Translation.literal(" page of the Seasonal Book!"),
        SEASON_BOOK_COMPLETED_REWARD to Translation.literal("Your reward has been put in your inventory."),
        SEASON_BOOK_COMPLETED_BROADCAST to Translation.placeholder() + Translation.literal(" completed the ") +
            Translation.placeholder() + Translation.literal(" page of the Seasonal Book!"),
        DIALOG_VANILIFE_MENU to Translation.literal("Vanilife Menu"),
        DIALOG_VANILIFE_MENU_DISCORD to Translation.literal("Discord"),
        DIALOG_VANILIFE_MENU_RETURN_TO_ISLAND to Translation.literal("Return to Island"),
        DIALOG_VANILIFE_MENU_SETTINGS to Translation.literal("Game Settings"),
        DIALOG_VANILIFE_MENU_STORAGE to Translation.literal("Storage"),
        DIALOG_VANILIFE_MENU_TRASH to Translation.literal("Trash"),
        DIALOG_VANILIFE_WARDROBE to Translation.literal("Wardrobe"),
        DIALOG_VANILIFE_WARDROBE_DESCRIPTION to Translation.literal(
            "Pick an outfit to change into it. What you are wearing now is put away in its place, " +
                "so press the same outfit again to change back. Outfits are kept even if you die."
        ),
        DIALOG_VANILIFE_WARDROBE_OUTFIT to Translation.literal("Outfit ") + Translation.placeholder() +
            Translation.literal(": ") + Translation.placeholder(),
        DIALOG_VANILIFE_WARDROBE_EMPTY to Translation.literal("(empty)"),
        DIALOG_VANILIFE_WARDROBE_HAT to Translation.literal("Wear the held item as a hat"),
        WARDROBE_CHANGED to Translation.literal("You changed into outfit ") + Translation.placeholder() + Translation.literal("."),
        WARDROBE_BOUND to Translation.literal("You can't take off an item with Curse of Binding."),
        WARDROBE_HAT_EMPTY_HAND to Translation.literal("Hold the item you want to wear in your main hand."),
        WARDROBE_HAT_WORN to Translation.literal("You put on ") + Translation.placeholder() + Translation.literal(" as a hat."),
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
        DIALOG_VANILIFE_SEASON_BOOK to Translation.literal("旬の食材図鑑"),
        DIALOG_VANILIFE_SEASON_BOOK_SUMMARY to Translation.placeholder() + Translation.literal(" のページ　記録：") +
            Translation.placeholder(),
        DIALOG_VANILIFE_SEASON_BOOK_HINT to Translation.literal(
            "この季節が旬の食材を、収穫・釣り・料理・取引などで手に入れると記録されます。ページを埋めるとごほうびがもらえます。" +
                "季節が変わると新しいページになるので、来年の同じ季節にはまた一から集められます。"
        ),
        DIALOG_VANILIFE_SEASON_BOOK_COMPLETED_PAGES to Translation.literal("これまでに完成したページ：") + Translation.placeholder(),
        DIALOG_VANILIFE_SEASON_BOOK_RECORDED to Translation.literal("✔ 記録済み"),
        DIALOG_VANILIFE_SEASON_BOOK_MISSING to Translation.literal("まだ見つけていません"),
        SEASON_BOOK_PAGE to Translation.placeholder() + Translation.literal("年 ") + Translation.placeholder(),
        SEASON_BOOK_RECORDED to Translation.literal("旬の食材図鑑に ") + Translation.placeholder() +
            Translation.literal(" を記録しました（") + Translation.placeholder() + Translation.literal("）"),
        SEASON_BOOK_COMPLETED to Translation.literal("旬の食材図鑑「") + Translation.placeholder() +
            Translation.literal("」のページが完成しました！"),
        SEASON_BOOK_COMPLETED_REWARD to Translation.literal("ごほうびをインベントリに入れました。"),
        SEASON_BOOK_COMPLETED_BROADCAST to Translation.placeholder() + Translation.literal(" さんが旬の食材図鑑「") +
            Translation.placeholder() + Translation.literal("」のページを完成させました！"),
        DIALOG_VANILIFE_MENU to Translation.literal("ばにらいふメニュー"),
        DIALOG_VANILIFE_MENU_DISCORD to Translation.literal("Discord"),
        DIALOG_VANILIFE_MENU_RETURN_TO_ISLAND to Translation.literal("島に戻る"),
        DIALOG_VANILIFE_MENU_SETTINGS to Translation.literal("ゲーム設定"),
        DIALOG_VANILIFE_MENU_STORAGE to Translation.literal("収納"),
        DIALOG_VANILIFE_MENU_TRASH to Translation.literal("ごみ箱"),
        DIALOG_VANILIFE_WARDROBE to Translation.literal("衣装棚"),
        DIALOG_VANILIFE_WARDROBE_DESCRIPTION to Translation.literal(
            "衣装を選ぶと着替えます。いま着ているものはその衣装棚にしまわれるので、同じ衣装をもう一度押すと元に戻ります。" +
                "衣装棚の中身は死んでもなくなりません。"
        ),
        DIALOG_VANILIFE_WARDROBE_OUTFIT to Translation.literal("衣装") + Translation.placeholder() +
            Translation.literal("：") + Translation.placeholder(),
        DIALOG_VANILIFE_WARDROBE_EMPTY to Translation.literal("（空）"),
        DIALOG_VANILIFE_WARDROBE_HAT to Translation.literal("手に持っているものを帽子にする"),
        WARDROBE_CHANGED to Translation.literal("衣装") + Translation.placeholder() + Translation.literal("に着替えました。"),
        WARDROBE_BOUND to Translation.literal("束縛の呪いがついた装備は外せません。"),
        WARDROBE_HAT_EMPTY_HAND to Translation.literal("帽子にしたいアイテムをメインハンドに持ってください。"),
        WARDROBE_HAT_WORN to Translation.placeholder() + Translation.literal(" を帽子にしました。"),
        INVENTORY_VANILIFE_STORAGE to Translation.literal("収納"),
        INVENTORY_VANILIFE_TRASH to Translation.literal("ここに置いたアイテムは削除されます"),
    )
}
