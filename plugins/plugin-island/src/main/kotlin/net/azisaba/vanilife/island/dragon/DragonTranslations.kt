package net.azisaba.vanilife.island.dragon

import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation

object DragonTranslations {
    const val DRAGON_INSTALLED: String = "island.vanilife.dragon.installed"
    const val DRAGON_ACTIVE: String = "island.vanilife.dragon.active"
    const val DRAGON_LEGACY_RECEIVED: String = "island.vanilife.dragon.legacy.received"
    const val DRAGON_LEGACY_REDEEMED: String = "island.vanilife.dragon.legacy.redeemed"
    const val DRAGON_LEGACY_BOOST: String = "island.vanilife.dragon.legacy.boost"
    const val DRAGON_SUMMON_PROGRESS: String = "island.vanilife.dragon.summon.progress"
    const val DRAGON_SUMMON_ALREADY: String = "island.vanilife.dragon.summon.already"
    const val DRAGON_SUMMONED: String = "island.vanilife.dragon.summoned"

    const val COMMAND_GRANTED: String = "commands.vanilife.dragon.granted"
    const val COMMAND_REVOKED: String = "commands.vanilife.dragon.revoked"
    const val COMMAND_ALREADY_INSTALLED: String = "commands.vanilife.dragon.already_installed"
    const val COMMAND_NOT_INSTALLED: String = "commands.vanilife.dragon.not_installed"
    const val COMMAND_ISLAND_NOT_FOUND: String = "commands.vanilife.dragon.island_not_found"
    const val COMMAND_UNKNOWN_PRESET: String = "commands.vanilife.dragon.unknown_preset"
    const val COMMAND_COLOR_SET: String = "commands.vanilife.dragon.color_set"
    const val COMMAND_NO_LEGACY: String = "commands.vanilife.dragon.no_legacy"
    const val COMMAND_STATUS: String = "commands.vanilife.dragon.status"
    const val COMMAND_STATUS_INSTALLED: String = "commands.vanilife.dragon.status.installed"
    const val COMMAND_STATUS_PRESETS: String = "commands.vanilife.dragon.status.presets"
    const val COMMAND_STATUS_LEGACY: String = "commands.vanilife.dragon.status.legacy"
    const val COMMAND_NONE: String = "commands.vanilife.dragon.none"
    const val COMMAND_FIELD_AIR: String = "commands.vanilife.dragon.field.air"
    const val COMMAND_FIELD_WATER: String = "commands.vanilife.dragon.field.water"

    private fun p(): Translation = Translation.placeholder()

    private fun l(text: String): Translation = Translation.literal(text)

    fun us(): PackLanguage = mapOf(
        DRAGON_INSTALLED to p() + l(" has welcomed a dragon to this island!"),
        DRAGON_ACTIVE to l("This island is blessed by a dragon."),
        DRAGON_LEGACY_RECEIVED to l("The season has changed. Your dragon left a legacy token behind (/island dragon redeem-legacy)."),
        DRAGON_LEGACY_REDEEMED to p() + l(" received the dragon legacy token."),
        DRAGON_LEGACY_BOOST to l("The dragon's blessing returns for ") + p() + l(" minutes!"),
        DRAGON_SUMMON_PROGRESS to l("End crystals ") + p() + l(" / ") + p() + l(" - place them close together to summon the Ender Dragon"),
        DRAGON_SUMMON_ALREADY to l("The Ender Dragon is already here. Defeat it first!"),
        DRAGON_SUMMONED to p() + l(" has awakened the Ender Dragon! Defeat it to welcome a dragon to this island."),
        COMMAND_GRANTED to l("Granted a dragon to island ") + p() + l("."),
        COMMAND_REVOKED to l("Revoked the dragon from island ") + p() + l("."),
        COMMAND_ALREADY_INSTALLED to l("A dragon already lives on this island."),
        COMMAND_NOT_INSTALLED to l("No dragon lives on this island."),
        COMMAND_ISLAND_NOT_FOUND to l("Island not found."),
        COMMAND_UNKNOWN_PRESET to l("Unknown preset. Available: ") + p(),
        COMMAND_COLOR_SET to l("Set the ") + p() + l(" color to ") + p() + l("."),
        COMMAND_NO_LEGACY to l("You have no dragon legacy token."),
        COMMAND_STATUS to l("Dragon status of island ") + p(),
        COMMAND_STATUS_INSTALLED to l("- Dragon: ") + p(),
        COMMAND_STATUS_PRESETS to l("- Colors: air ") + p() + l(", water ") + p(),
        COMMAND_STATUS_LEGACY to l("- Legacy token: ") + p() + l(" (boost credit ") + p() + l(", last air color ") + p() + l(")"),
        COMMAND_NONE to l("none"),
        COMMAND_FIELD_AIR to l("air"),
        COMMAND_FIELD_WATER to l("water"),
    )

    fun jp(): PackLanguage = mapOf(
        DRAGON_INSTALLED to p() + l("がこの島にドラゴンを迎え入れました！"),
        DRAGON_ACTIVE to l("この島はドラゴンの加護を受けています。"),
        DRAGON_LEGACY_RECEIVED to l("季節が変わり、ドラゴンは島を去りました。形見のチケットが残っています（/island dragon redeem-legacy）。"),
        DRAGON_LEGACY_REDEEMED to p() + l("はドラゴンの形見を受け取りました。"),
        DRAGON_LEGACY_BOOST to l("ドラゴンの加護が") + p() + l("分間よみがえります！"),
        DRAGON_SUMMON_PROGRESS to l("エンドクリスタル ") + p() + l(" / ") + p() + l("（近くにそろえるとエンダードラゴンが現れます）"),
        DRAGON_SUMMON_ALREADY to l("エンダードラゴンはもう現れています。先に倒しましょう！"),
        DRAGON_SUMMONED to p() + l("がエンダードラゴンを呼び覚ました！倒すとこの島にドラゴンを迎え入れられます。"),
        COMMAND_GRANTED to l("島 ") + p() + l(" にドラゴンを付与しました。"),
        COMMAND_REVOKED to l("島 ") + p() + l(" からドラゴンを外しました。"),
        COMMAND_ALREADY_INSTALLED to l("この島にはすでにドラゴンがいます。"),
        COMMAND_NOT_INSTALLED to l("この島にはドラゴンがいません。"),
        COMMAND_ISLAND_NOT_FOUND to l("島が見つかりません。"),
        COMMAND_UNKNOWN_PRESET to l("不明なプリセットです。使用できるもの: ") + p(),
        COMMAND_COLOR_SET to p() + l("の色を ") + p() + l(" にしました。"),
        COMMAND_NO_LEGACY to l("ドラゴンの形見のチケットを持っていません。"),
        COMMAND_STATUS to l("島 ") + p() + l(" のドラゴンの状態"),
        COMMAND_STATUS_INSTALLED to l("・ドラゴン: ") + p(),
        COMMAND_STATUS_PRESETS to l("・色: 空 ") + p() + l(" / 水 ") + p(),
        COMMAND_STATUS_LEGACY to l("・形見のチケット: ") + p() + l("（ブースト残り ") + p() + l("、前回の空の色 ") + p() + l("）"),
        COMMAND_NONE to l("なし"),
        COMMAND_FIELD_AIR to l("空"),
        COMMAND_FIELD_WATER to l("水"),
    )
}
