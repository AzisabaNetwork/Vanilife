package net.azisaba.vanilife.island.testing

import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation

/** Messages of `/vtest`, which only operators see. */
object TestTranslations {
    const val VTEST_PLAYER_ONLY: String = "commands.vanilife.vtest.player_only"
    const val VTEST_FAILED: String = "commands.vanilife.vtest.failed"
    const val VTEST_ISLAND_CREATING: String = "commands.vanilife.vtest.island.creating"
    const val VTEST_ISLAND_ARRIVED: String = "commands.vanilife.vtest.island.arrived"
    const val VTEST_NOT_ON_TEST_ISLAND: String = "commands.vanilife.vtest.not_on_test_island"
    const val VTEST_LEVEL_SET: String = "commands.vanilife.vtest.level.set"
    const val VTEST_LEVEL_MAX: String = "commands.vanilife.vtest.level.max"
    const val VTEST_SCORE_SET: String = "commands.vanilife.vtest.score.set"
    const val VTEST_STARS_SET: String = "commands.vanilife.vtest.stars.set"
    const val VTEST_WRACK_SPAWNED: String = "commands.vanilife.vtest.wrack.spawned"
    const val VTEST_WRACK_UNKNOWN: String = "commands.vanilife.vtest.wrack.unknown"
    const val VTEST_FESTIVAL_ON: String = "commands.vanilife.vtest.festival.on"
    const val VTEST_FESTIVAL_OFF: String = "commands.vanilife.vtest.festival.off"
    const val VTEST_BOOST_ON: String = "commands.vanilife.vtest.boost.on"
    const val VTEST_BOOST_OFF: String = "commands.vanilife.vtest.boost.off"
    const val VTEST_MOON_ON: String = "commands.vanilife.vtest.moon.on"
    const val VTEST_MOON_OFF: String = "commands.vanilife.vtest.moon.off"
    const val VTEST_SEASON_SET: String = "commands.vanilife.vtest.season.set"
    const val VTEST_SEASON_RESET: String = "commands.vanilife.vtest.season.reset"
    const val VTEST_SEASON_UNKNOWN: String = "commands.vanilife.vtest.season.unknown"
    const val VTEST_TREASURE_GIVEN: String = "commands.vanilife.vtest.treasure.given"
    const val VTEST_TREASURE_UNKNOWN: String = "commands.vanilife.vtest.treasure.unknown"
    const val VTEST_TREASURES_RESET: String = "commands.vanilife.vtest.treasures.reset"
    const val VTEST_SNOW_ON: String = "commands.vanilife.vtest.snow.on"
    const val VTEST_SNOW_OFF: String = "commands.vanilife.vtest.snow.off"
    const val VTEST_SNOW_RESULTS: String = "commands.vanilife.vtest.snow.results"
    const val VTEST_SNOW_RESULTS_EMPTY: String = "commands.vanilife.vtest.snow.results.empty"
    const val VTEST_NEW_YEAR: String = "commands.vanilife.vtest.newyear"
    const val VTEST_SUNRISE_ON: String = "commands.vanilife.vtest.sunrise.on"
    const val VTEST_SUNRISE_OFF: String = "commands.vanilife.vtest.sunrise.off"
    const val VTEST_CALENDAR_INVALID: String = "commands.vanilife.vtest.calendar.invalid"
    const val VTEST_STATUS: String = "commands.vanilife.vtest.status"
    const val VTEST_STATUS_OFF: String = "commands.vanilife.vtest.status.off"
    const val VTEST_STATUS_NONE: String = "commands.vanilife.vtest.status.none"

    fun us(): PackLanguage = mapOf(
        VTEST_PLAYER_ONLY to Translation.literal("[Test] Run this as a player."),
        VTEST_FAILED to Translation.literal("[Test] Failed: ") + Translation.placeholder(),
        VTEST_ISLAND_CREATING to Translation.literal("[Test] Generating a new test island..."),
        VTEST_ISLAND_ARRIVED to Translation.literal("[Test] You are on test island ") + Translation.placeholder() +
            Translation.literal(". It is not listed, liked or announced. /vtest island new makes a fresh one."),
        VTEST_NOT_ON_TEST_ISLAND to Translation.literal("[Test] Stand on a test island first (/vtest island)."),
        VTEST_LEVEL_SET to Translation.literal("[Test] Island level set to ") + Translation.placeholder(),
        VTEST_LEVEL_MAX to Translation.literal("[Test] The island is already at the max level."),
        VTEST_SCORE_SET to Translation.literal("[Test] Island score set to ") + Translation.placeholder(),
        VTEST_STARS_SET to Translation.literal("[Test] Island stars set to ") + Translation.placeholder(),
        VTEST_WRACK_SPAWNED to Translation.literal("[Test] A wrack is drifting in: ") + Translation.placeholder(),
        VTEST_WRACK_UNKNOWN to Translation.literal("[Test] No such wrack, or none for this level: ") + Translation.placeholder(),
        VTEST_FESTIVAL_ON to Translation.literal("[Test] Festival on your test islands only: score ×") + Translation.placeholder() +
            Translation.literal(", wrack interval ×") + Translation.placeholder(),
        VTEST_FESTIVAL_OFF to Translation.literal("[Test] Test festival ended."),
        VTEST_BOOST_ON to Translation.literal("[Test] Drop boost for your own drops only: ") + Translation.placeholder(),
        VTEST_BOOST_OFF to Translation.literal("[Test] Test drop boost ended."),
        VTEST_MOON_ON to Translation.literal("[Test] A full-moon night for you only (") + Translation.placeholder() +
            Translation.literal("). Your time is set to midnight; look up at the moon on an island."),
        VTEST_MOON_OFF to Translation.literal("[Test] Test full moon ended."),
        VTEST_SEASON_SET to Translation.literal("[Test] It is now ") + Translation.placeholder() + Translation.literal(" for ") +
            Translation.placeholder() + Translation.literal(" minutes, for EVERY player. /vtest season reset ends it."),
        VTEST_SEASON_RESET to Translation.literal("[Test] The season follows the date again."),
        VTEST_SEASON_UNKNOWN to Translation.literal("[Test] Unknown season or stage."),
        VTEST_TREASURE_GIVEN to Translation.literal("[Test] Gave ") + Translation.placeholder() +
            Translation.literal(" (not recorded as found)."),
        VTEST_TREASURE_UNKNOWN to Translation.literal("[Test] Unknown treasure."),
        VTEST_TREASURES_RESET to Translation.literal("[Test] Forgot the treasures you found."),
        VTEST_SNOW_ON to Translation.literal("[Test] Snow now falls on your test islands, whatever the date. /vtest snow off stops it."),
        VTEST_SNOW_OFF to Translation.literal("[Test] Snow on your test islands stopped."),
        VTEST_SNOW_RESULTS to Translation.literal("[Test] Snow sculpture contest ") + Translation.placeholder() +
            Translation.literal(" standings (only you see this; nothing is given):"),
        VTEST_SNOW_RESULTS_EMPTY to Translation.literal("[Test] No island has entered yet."),
        VTEST_NEW_YEAR to Translation.literal("[Test] Playing the New Year countdown for you only."),
        VTEST_SUNRISE_ON to Translation.literal("[Test] You have a first sunrise of your own. Your time is set to dawn: look east from an island."),
        VTEST_SUNRISE_OFF to Translation.literal("[Test] Test sunrise ended."),
        VTEST_CALENDAR_INVALID to Translation.literal("[Test] Give the date as yyyy-mm-dd, e.g. 2026-12-31."),
        VTEST_STATUS to Translation.literal("[Test] Festival: ") + Translation.placeholder() + Translation.literal(" / Drop boost: ") +
            Translation.placeholder() + Translation.literal(" / Moon: ") + Translation.placeholder() +
            Translation.literal(" / Season: ") + Translation.placeholder(),
        VTEST_STATUS_OFF to Translation.literal("off"),
        VTEST_STATUS_NONE to Translation.literal("by date"),
    )

    fun jp(): PackLanguage = mapOf(
        VTEST_PLAYER_ONLY to Translation.literal("[テスト] プレイヤーとして実行してください"),
        VTEST_FAILED to Translation.literal("[テスト] 失敗しました: ") + Translation.placeholder(),
        VTEST_ISLAND_CREATING to Translation.literal("[テスト] 新しいテスト島を生成しています…"),
        VTEST_ISLAND_ARRIVED to Translation.literal("[テスト] テスト島 ") + Translation.placeholder() +
            Translation.literal(" に来ました。旅行先一覧・いいね・全体告知には出ません。/vtest island new で作り直せます"),
        VTEST_NOT_ON_TEST_ISLAND to Translation.literal("[テスト] テスト島の上で実行してください（/vtest island）"),
        VTEST_LEVEL_SET to Translation.literal("[テスト] 島のレベルを ") + Translation.placeholder() + Translation.literal(" にしました"),
        VTEST_LEVEL_MAX to Translation.literal("[テスト] すでに最大レベルです"),
        VTEST_SCORE_SET to Translation.literal("[テスト] 島のスコアを ") + Translation.placeholder() + Translation.literal(" にしました"),
        VTEST_STARS_SET to Translation.literal("[テスト] 島の星を ") + Translation.placeholder() + Translation.literal(" にしました"),
        VTEST_WRACK_SPAWNED to Translation.literal("[テスト] 漂着物を流しました: ") + Translation.placeholder(),
        VTEST_WRACK_UNKNOWN to Translation.literal("[テスト] その漂着物はないか、このレベルで流れるものがありません: ") + Translation.placeholder(),
        VTEST_FESTIVAL_ON to Translation.literal("[テスト] 自分のテスト島だけで島まつり中: スコア ×") + Translation.placeholder() +
            Translation.literal("、漂着間隔 ×") + Translation.placeholder(),
        VTEST_FESTIVAL_OFF to Translation.literal("[テスト] テスト用の島まつりを終えました"),
        VTEST_BOOST_ON to Translation.literal("[テスト] 自分のドロップだけブースト中: ") + Translation.placeholder(),
        VTEST_BOOST_OFF to Translation.literal("[テスト] テスト用のドロップブーストを終えました"),
        VTEST_MOON_ON to Translation.literal("[テスト] 自分だけ満月の夜にしました（") + Translation.placeholder() +
            Translation.literal("）。時刻を真夜中にしたので、島で月を見上げてください"),
        VTEST_MOON_OFF to Translation.literal("[テスト] テスト用の満月を終えました"),
        VTEST_SEASON_SET to Translation.literal("[テスト] 季節を ") + Translation.placeholder() + Translation.literal(" にしました（") +
            Translation.placeholder() + Translation.literal(" 分間・全プレイヤーに影響）。/vtest season reset で戻せます"),
        VTEST_SEASON_RESET to Translation.literal("[テスト] 季節を日付どおりに戻しました"),
        VTEST_SEASON_UNKNOWN to Translation.literal("[テスト] 季節または時期の指定が正しくありません"),
        VTEST_TREASURE_GIVEN to Translation.literal("[テスト] ") + Translation.placeholder() +
            Translation.literal(" を渡しました（見つけた記録には残りません）"),
        VTEST_TREASURE_UNKNOWN to Translation.literal("[テスト] その宝物はありません"),
        VTEST_TREASURES_RESET to Translation.literal("[テスト] 見つけた宝物の記録を消しました"),
        VTEST_SNOW_ON to Translation.literal("[テスト] 日付に関係なく、自分のテスト島に雪が降るようにしました。/vtest snow off で止まります"),
        VTEST_SNOW_OFF to Translation.literal("[テスト] テスト島の雪を止めました"),
        VTEST_SNOW_RESULTS to Translation.literal("[テスト] ") + Translation.placeholder() + Translation.literal(" 年の雪像コンテストの順位（自分だけに表示・賞品は配りません）："),
        VTEST_SNOW_RESULTS_EMPTY to Translation.literal("[テスト] まだ参加している島はありません"),
        VTEST_NEW_YEAR to Translation.literal("[テスト] 自分だけに年越しのカウントダウンを流します"),
        VTEST_SUNRISE_ON to Translation.literal("[テスト] 自分だけ初日の出の日にしました。時刻を夜明けにしたので、島で東の空を見てください"),
        VTEST_SUNRISE_OFF to Translation.literal("[テスト] テスト用の初日の出を終えました"),
        VTEST_CALENDAR_INVALID to Translation.literal("[テスト] 日付は 2026-12-31 のように yyyy-mm-dd で指定してください"),
        VTEST_STATUS to Translation.literal("[テスト] 島まつり: ") + Translation.placeholder() + Translation.literal(" / ドロップ: ") +
            Translation.placeholder() + Translation.literal(" / 月: ") + Translation.placeholder() +
            Translation.literal(" / 季節: ") + Translation.placeholder(),
        VTEST_STATUS_OFF to Translation.literal("なし"),
        VTEST_STATUS_NONE to Translation.literal("日付どおり"),
    )
}
