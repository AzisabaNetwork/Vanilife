package net.azisaba.vanilife.island

import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation

object IslandTranslations {
    const val DIALOG_VANILIFE_DISPLAY_NAME: String = "dialog.vanilife.display_name"
    const val DIALOG_VANILIFE_DISPLAY_NAME_NEW_NAME: String = "dialog.vanilife.display_name.new_name"
    const val DIALOG_VANILIFE_SKY_COLOR: String = "dialog.vanilife.sky_color"
    const val DIALOG_VANILIFE_SKY_COLOR_RAIN_LEVEL: String = "dialog.vanilife.sky_color.rain_level"
    const val DIALOG_VANILIFE_SKY_COLOR_THUNDER_LEVEL: String = "dialog.vanilife.sky_color.thunder_level"
    const val DIALOG_VANILIFE_SPAWN_LOCATION: String = "dialog.vanilife.spawn_location"
    const val DIALOG_VANILIFE_SPAWN_LOCATION_DESCRIPTION: String = "dialog.vanilife.spawn_location.description"
    const val DIALOG_VANILIFE_SPAWN_LOCATION_CHANGED: String = "dialog.vanilife.spawn_location.changed"
    const val DIALOG_VANILIFE_SPAWN_LOCATION_INVALID: String = "dialog.vanilife.spawn_location.invalid"
    const val DIALOG_VANILIFE_TRAVEL: String = "dialog.vanilife.travel"
    const val DIALOG_VANILIFE_TRAVEL_DESCRIPTION: String = "dialog.vanilife.travel.description"
    const val DIALOG_VANILIFE_TRAVEL_EMPTY: String = "dialog.vanilife.travel.empty"
    const val DIALOG_VANILIFE_TRAVEL_LOCKED: String = "dialog.vanilife.travel.locked"
    const val DIALOG_VANILIFE_TRAVEL_LOCKED_TICKET_HINT: String = "dialog.vanilife.travel.locked.ticket_hint"

    const val DIALOG_VANILIFE_TRAVEL_TICKET: String = "dialog.vanilife.travel_ticket"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_APPLY_FILTER: String = "dialog.vanilife.travel_ticket.apply_filter"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_BOX: String = "dialog.vanilife.travel_ticket.search_box"

    const val DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH: String = "dialog.vanilife.travel_ticket_search"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_LEVEL: String = "dialog.vanilife.travel_ticket_search.level"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_OWNER: String = "dialog.vanilife.travel_ticket_search.owner"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_VISITORS: String = "dialog.vanilife.travel_ticket_search.visitors"

    const val DIALOG_VANILIFE_TRAVEL_TICKET_USE: String = "dialog.vanilife.travel_ticket_use"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_USE_MESSAGE: String = "dialog.vanilife.travel_ticket_use.message"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_USE_MISSING: String = "dialog.vanilife.travel_ticket_use.missing"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_USE_NO: String = "dialog.vanilife.travel_ticket_use.no"
    const val DIALOG_VANILIFE_TRAVEL_TICKET_USE_YES: String = "dialog.vanilife.travel_ticket_use.yes"

    const val ITEM_VANILIFE_TRAVEL_TICKET: String = "item.vanilife.travel_ticket"

    const val ISLAND_FEATURE_VISIT_OTHER_ISLANDS: String = "island.feature.visit_other_islands"
    const val ISLAND_FEATURE_CUSTOM_SPAWN_POINT: String = "island.feature.custom_spawn_point"
    const val ISLAND_FEATURE_EXPAND_STORAGE: String = "island.feature.expand_storage"
    const val ISLAND_FEATURE_CUSTOM_SKY_COLOR: String = "island.feature.custom_sky_color"
    const val ISLAND_FEATURE_FLIGHT: String = "island.feature.flight"

    const val ISLAND_LEVEL_UP: String = "island.level_up"
    const val ISLAND_LEVEL_UP_UNLOCKED_FEATURE: String = "island.level_up.unlocked.feature"
    const val ISLAND_LEVEL_UP_UNLOCKED_WRACK_TYPES: String = "island.level_up.unlocked.wrack_types"

    fun us(): PackLanguage = mapOf(
        DIALOG_VANILIFE_DISPLAY_NAME to Translation.literal("Change island's name"),
        DIALOG_VANILIFE_DISPLAY_NAME_NEW_NAME to Translation.literal("New Name"),
        DIALOG_VANILIFE_SKY_COLOR to Translation.literal("Change island's sky color"),
        DIALOG_VANILIFE_SKY_COLOR_RAIN_LEVEL to Translation.literal("Rain Level"),
        DIALOG_VANILIFE_SKY_COLOR_THUNDER_LEVEL to Translation.literal("Thunder Level"),
        DIALOG_VANILIFE_SPAWN_LOCATION to Translation.literal("Change island's spawn point"),
        DIALOG_VANILIFE_SPAWN_LOCATION_DESCRIPTION to Translation.literal("Do you want to change your island spawn point to your current location?"),
        DIALOG_VANILIFE_SPAWN_LOCATION_CHANGED to Translation.literal("Your island spawn point has been changed."),
        DIALOG_VANILIFE_SPAWN_LOCATION_INVALID to Translation.literal("Stand on solid ground on your own island to set the spawn point there."),
        DIALOG_VANILIFE_TRAVEL to Translation.literal("Travel to Another Island"),
        DIALOG_VANILIFE_TRAVEL_DESCRIPTION to Translation.literal("Select an island to visit."),
        DIALOG_VANILIFE_TRAVEL_EMPTY to Translation.literal("No other islands are available to visit."),
        DIALOG_VANILIFE_TRAVEL_LOCKED to Translation.literal("Unlocks at Island Level ") + Translation.placeholder(),
        DIALOG_VANILIFE_TRAVEL_LOCKED_TICKET_HINT to Translation.literal("With a Travel Ticket, you can visit another island at any level."),
        DIALOG_VANILIFE_TRAVEL_TICKET to Translation.literal("Choose a travel destination"),
        DIALOG_VANILIFE_TRAVEL_TICKET_APPLY_FILTER to Translation.literal("Search..."),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_BOX to Translation.literal("Filter by keywords such as island name or MCID"),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH to Translation.literal("Search results for \"") + Translation.placeholder() +
            Translation.literal("\" (") + Translation.placeholder() + Translation.literal(" results)"),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_LEVEL to Translation.literal("Level: ") + Translation.placeholder(),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_OWNER to Translation.literal("Owner: ") + Translation.placeholder(),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_VISITORS to Translation.literal("Number of Visitors: ") + Translation.placeholder(),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE to Translation.literal("Confirmation of travel destination"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_MESSAGE to Translation.literal("Will you use a Travel Ticket to visit \"") + Translation.placeholder() +
            Translation.literal("\"?"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_MISSING to Translation.literal("You don't have a Travel Ticket."),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_YES to Translation.literal("Okay!"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_NO to Translation.literal("Pass for now"),
        ITEM_VANILIFE_TRAVEL_TICKET to Translation.literal("Travel Ticket"),
        ISLAND_FEATURE_VISIT_OTHER_ISLANDS to Translation.literal("Travel"),
        ISLAND_FEATURE_CUSTOM_SPAWN_POINT to Translation.literal("Change Spawn Point"),
        ISLAND_FEATURE_EXPAND_STORAGE to Translation.literal("Expanded Storage"),
        ISLAND_FEATURE_CUSTOM_SKY_COLOR to Translation.literal("Sky Color"),
        ISLAND_FEATURE_FLIGHT to Translation.literal("Flight Mode"),
        ISLAND_LEVEL_UP to Translation.literal("Level Up!"),
        ISLAND_LEVEL_UP_UNLOCKED_FEATURE to Translation.placeholder() + Translation.literal(" is now available!"),
        ISLAND_LEVEL_UP_UNLOCKED_WRACK_TYPES to Translation.placeholder() + Translation.literal(" new types of wrack can now appear!"),
    )

    fun jp(): PackLanguage = mapOf(
        DIALOG_VANILIFE_DISPLAY_NAME to Translation.literal("島の名前を変更"),
        DIALOG_VANILIFE_DISPLAY_NAME_NEW_NAME to Translation.literal("新しい名前"),
        DIALOG_VANILIFE_SKY_COLOR to Translation.literal("島の空の着色を変更"),
        DIALOG_VANILIFE_SKY_COLOR_RAIN_LEVEL to Translation.literal("雨レベル"),
        DIALOG_VANILIFE_SKY_COLOR_THUNDER_LEVEL to Translation.literal("雷レベル"),
        DIALOG_VANILIFE_SPAWN_LOCATION to Translation.literal("島のスポーン地点を変更"),
        DIALOG_VANILIFE_SPAWN_LOCATION_DESCRIPTION to Translation.literal("島のスポーン地点を現在の位置に変更しますか？"),
        DIALOG_VANILIFE_SPAWN_LOCATION_CHANGED to Translation.literal("島のスポーン地点を変更しました。"),
        DIALOG_VANILIFE_SPAWN_LOCATION_INVALID to Translation.literal("スポーン地点は、自分の島の足場がある場所でしか設定できません。"),
        DIALOG_VANILIFE_TRAVEL to Translation.literal("他の島へ旅行する"),
        DIALOG_VANILIFE_TRAVEL_DESCRIPTION to Translation.literal("訪問する島を選択してください。"),
        DIALOG_VANILIFE_TRAVEL_EMPTY to Translation.literal("現在訪問できる他の島がありません。"),
        DIALOG_VANILIFE_TRAVEL_LOCKED to Translation.literal("島レベル ") + Translation.placeholder() + Translation.literal(" で解放されます。"),
        DIALOG_VANILIFE_TRAVEL_LOCKED_TICKET_HINT to Translation.literal("旅行券があれば、レベルに関係なく他の島へ旅行できます。"),
        DIALOG_VANILIFE_TRAVEL_TICKET to Translation.literal("旅行先をえらぶ"),
        DIALOG_VANILIFE_TRAVEL_TICKET_APPLY_FILTER to Translation.literal("検索..."),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_BOX to Translation.literal("島名、MCIDなどで絞り込む"),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH to Translation.literal("「") + Translation.placeholder() +
            Translation.literal("」の検索結果（") + Translation.placeholder() + Translation.literal("件）"),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_LEVEL to Translation.literal("レベル：") + Translation.placeholder(),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_OWNER to Translation.literal("島主：") + Translation.placeholder(),
        DIALOG_VANILIFE_TRAVEL_TICKET_SEARCH_VISITORS to Translation.literal("訪れた人：") + Translation.placeholder() +
            Translation.literal("人"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE to Translation.literal("旅行先の確認"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_MESSAGE to Translation.literal("旅行券を1枚使って「") + Translation.placeholder() +
            Translation.literal("」を訪問しますか？"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_MISSING to Translation.literal("旅行券を持っていません。"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_YES to Translation.literal("オッケー！"),
        DIALOG_VANILIFE_TRAVEL_TICKET_USE_NO to Translation.literal("今はやめとく"),
        ITEM_VANILIFE_TRAVEL_TICKET to Translation.literal("旅行券"),
        ISLAND_FEATURE_VISIT_OTHER_ISLANDS to Translation.literal("旅行"),
        ISLAND_FEATURE_CUSTOM_SPAWN_POINT to Translation.literal("スポーン地点の変更"),
        ISLAND_FEATURE_EXPAND_STORAGE to Translation.literal("おおきな収納"),
        ISLAND_FEATURE_CUSTOM_SKY_COLOR to Translation.literal("そらの着色"),
        ISLAND_FEATURE_FLIGHT to Translation.literal("飛行モード"),
        ISLAND_LEVEL_UP to Translation.literal("レベルアップ！"),
        ISLAND_LEVEL_UP_UNLOCKED_FEATURE to Translation.placeholder() + Translation.literal("を利用できるようになりました！"),
        ISLAND_LEVEL_UP_UNLOCKED_WRACK_TYPES to Translation.placeholder() + Translation.literal("種類の新しい漂流物を解放しました！"),
    )
}
