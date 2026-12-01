package net.azisaba.vanilife.island.seasonal

import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation
import net.azisaba.vanilife.life.SeasonalEvent
import net.kyori.adventure.text.Component
import java.time.LocalDate

/** Messages of the seasonal events, the seasonal calendar and the snow sculpture contest. */
object SeasonalTranslations {
    const val DATE: String = "seasonal.vanilife.date"

    private val SNOW_FESTIVAL: String = SeasonalEvent.SNOW_FESTIVAL.translationKey
    private val NEW_YEARS_EVE: String = SeasonalEvent.NEW_YEARS_EVE.translationKey
    private val FIRST_SUNRISE: String = SeasonalEvent.FIRST_SUNRISE.translationKey

    const val DIALOG_CALENDAR: String = "dialog.vanilife.seasonal_calendar"
    const val DIALOG_CALENDAR_TODAY: String = "dialog.vanilife.seasonal_calendar.today"
    const val DIALOG_CALENDAR_ACTIVE: String = "dialog.vanilife.seasonal_calendar.active"
    const val DIALOG_CALENDAR_NONE: String = "dialog.vanilife.seasonal_calendar.none"
    const val DIALOG_CALENDAR_UPCOMING: String = "dialog.vanilife.seasonal_calendar.upcoming"
    const val DIALOG_CALENDAR_UNTIL: String = "dialog.vanilife.seasonal_calendar.until"
    const val DIALOG_CALENDAR_FROM: String = "dialog.vanilife.seasonal_calendar.from"
    const val DIALOG_CALENDAR_MOON: String = "dialog.vanilife.seasonal_calendar.moon"
    const val DIALOG_CALENDAR_HARVEST_MOON: String = "dialog.vanilife.seasonal_calendar.harvest_moon"
    const val DIALOG_CALENDAR_TONIGHT: String = "dialog.vanilife.seasonal_calendar.tonight"
    const val DIALOG_CALENDAR_NIGHT_OF: String = "dialog.vanilife.seasonal_calendar.night_of"

    const val DIALOG_SNOW_CONTEST: String = "dialog.vanilife.snow_contest"
    const val DIALOG_SNOW_CONTEST_DESCRIPTION: String = "dialog.vanilife.snow_contest.description"
    const val DIALOG_SNOW_CONTEST_PERIOD: String = "dialog.vanilife.snow_contest.period"
    const val DIALOG_SNOW_CONTEST_CLOSED: String = "dialog.vanilife.snow_contest.closed"
    const val DIALOG_SNOW_CONTEST_EMPTY: String = "dialog.vanilife.snow_contest.empty"
    const val DIALOG_SNOW_CONTEST_ENTER: String = "dialog.vanilife.snow_contest.enter"
    const val DIALOG_SNOW_CONTEST_ENTERED: String = "dialog.vanilife.snow_contest.entered"
    const val DIALOG_SNOW_CONTEST_NOT_ENTERED: String = "dialog.vanilife.snow_contest.not_entered"

    const val SNOW_FESTIVAL_STARTED: String = "seasonal.vanilife.snow_festival.started"
    const val SNOW_FESTIVAL_RUNNING: String = "seasonal.vanilife.snow_festival.running"
    const val SNOW_FESTIVAL_ENDED: String = "seasonal.vanilife.snow_festival.ended"
    const val SNOW_CONTEST_VOTES: String = "seasonal.vanilife.snow_contest.votes"
    const val SNOW_CONTEST_ENTERED: String = "seasonal.vanilife.snow_contest.entered"
    const val SNOW_CONTEST_ENTERED_ISLAND: String = "seasonal.vanilife.snow_contest.entered_island"
    const val SNOW_CONTEST_ALREADY_ENTERED: String = "seasonal.vanilife.snow_contest.already_entered"
    const val SNOW_CONTEST_NOT_RUNNING: String = "seasonal.vanilife.snow_contest.not_running"
    const val SNOW_CONTEST_TEST_ISLAND: String = "seasonal.vanilife.snow_contest.test_island"
    const val SNOW_CONTEST_VISITING: String = "seasonal.vanilife.snow_contest.visiting"
    const val SNOW_CONTEST_VOTED: String = "seasonal.vanilife.snow_contest.voted"
    const val SNOW_CONTEST_OWN_ISLAND: String = "seasonal.vanilife.snow_contest.own_island"
    const val SNOW_CONTEST_TRAVEL_LOCKED: String = "seasonal.vanilife.snow_contest.travel_locked"
    const val SNOW_CONTEST_RESULTS: String = "seasonal.vanilife.snow_contest.results"
    const val SNOW_CONTEST_PRIZE_STORED: String = "seasonal.vanilife.snow_contest.prize_stored"
    const val SNOW_CONTEST_PRIZE_FULL: String = "seasonal.vanilife.snow_contest.prize_full"
    const val ITEM_SNOW_CONTEST_TROPHY: String = "item.vanilife.snow_contest_trophy"
    const val ITEM_SNOW_CONTEST_MEMENTO: String = "item.vanilife.snow_contest_memento"

    const val NEW_YEAR_EVE_JOIN: String = "seasonal.vanilife.new_year.eve_join"
    const val NEW_YEAR_REMINDER_HOUR: String = "seasonal.vanilife.new_year.reminder_hour"
    const val NEW_YEAR_REMINDER_MINUTES: String = "seasonal.vanilife.new_year.reminder_minutes"
    const val NEW_YEAR_COUNTDOWN_SUBTITLE: String = "seasonal.vanilife.new_year.countdown_subtitle"
    const val NEW_YEAR_TITLE: String = "seasonal.vanilife.new_year.title"
    const val NEW_YEAR_GREETING: String = "seasonal.vanilife.new_year.greeting"
    const val FIRST_SUNRISE_INVITE: String = "seasonal.vanilife.first_sunrise.invite"
    const val FIRST_SUNRISE_GAZING: String = "seasonal.vanilife.first_sunrise.gazing"
    const val FIRST_SUNRISE_SEEN_ACTION_BAR: String = "seasonal.vanilife.first_sunrise.seen.action_bar"
    const val FIRST_SUNRISE_ALBUM: String = "seasonal.vanilife.first_sunrise.album"

    const val ITEM_ISLAND_ALBUM: String = "item.vanilife.island_album"
    const val ALBUM_COVER_TITLE: String = "book.vanilife.island_album.cover"
    const val ALBUM_COVER_OWNER: String = "book.vanilife.island_album.owner"
    const val ALBUM_ISLAND_TITLE: String = "book.vanilife.island_album.island"
    const val ALBUM_ISLAND_LEVEL: String = "book.vanilife.island_album.island.level"
    const val ALBUM_ISLAND_STARS: String = "book.vanilife.island_album.island.stars"
    const val ALBUM_ISLAND_LIKES: String = "book.vanilife.island_album.island.likes"
    const val ALBUM_ISLAND_VISITORS: String = "book.vanilife.island_album.island.visitors"
    const val ALBUM_ISLAND_CONTEST: String = "book.vanilife.island_album.island.contest"
    const val ALBUM_ISLAND_NO_CONTEST: String = "book.vanilife.island_album.island.no_contest"
    const val ALBUM_MEMORIES_TITLE: String = "book.vanilife.island_album.memories"
    const val ALBUM_MEMORIES_MOON: String = "book.vanilife.island_album.memories.moon"
    const val ALBUM_MEMORIES_TREASURES: String = "book.vanilife.island_album.memories.treasures"
    const val ALBUM_MEMORIES_SEASON_BOOK: String = "book.vanilife.island_album.memories.season_book"
    const val ALBUM_CLOSING: String = "book.vanilife.island_album.closing"

    /** A date without the year, e.g. "12月31日". */
    fun date(date: LocalDate): Component =
        Component.translatable(DATE, Component.text(date.monthValue), Component.text(date.dayOfMonth))

    fun us(): PackLanguage = mapOf(
        DATE to Translation.placeholder() + Translation.literal("/") + Translation.placeholder(),
        SNOW_FESTIVAL to Translation.literal("Snow Festival"),
        "$SNOW_FESTIVAL.description" to Translation.literal(
            "Snow piles up around you on the islands. Build a snow sculpture, enter the contest, and likes become votes."
        ),
        NEW_YEARS_EVE to Translation.literal("New Year's Eve"),
        "$NEW_YEARS_EVE.description" to Translation.literal("Count down to midnight together and greet the new year with fireworks."),
        FIRST_SUNRISE to Translation.literal("First Sunrise"),
        "$FIRST_SUNRISE.description" to Translation.literal(
            "Watch the sun rise from an island to receive the album of your island's past year."
        ),
        DIALOG_CALENDAR to Translation.literal("Seasonal Calendar"),
        DIALOG_CALENDAR_TODAY to Translation.literal("Today is ") + Translation.placeholder() + Translation.literal(" (") +
            Translation.placeholder() + Translation.literal(")"),
        DIALOG_CALENDAR_ACTIVE to Translation.literal("- Happening now -"),
        DIALOG_CALENDAR_NONE to Translation.literal(" Nothing right now."),
        DIALOG_CALENDAR_UPCOMING to Translation.literal("- Coming up -"),
        DIALOG_CALENDAR_UNTIL to Translation.literal("until ") + Translation.placeholder() + Translation.literal(" (") +
            Translation.placeholder() + Translation.literal(" days left)"),
        DIALOG_CALENDAR_FROM to Translation.literal("from ") + Translation.placeholder() + Translation.literal(" (in ") +
            Translation.placeholder() + Translation.literal(" days)"),
        DIALOG_CALENDAR_MOON to Translation.literal("Full-moon viewing"),
        DIALOG_CALENDAR_HARVEST_MOON to Translation.literal("Harvest moon viewing"),
        DIALOG_CALENDAR_TONIGHT to Translation.literal("tonight"),
        DIALOG_CALENDAR_NIGHT_OF to Translation.literal("the night of ") + Translation.placeholder() + Translation.literal(" (in ") +
            Translation.placeholder() + Translation.literal(" days)"),
        DIALOG_SNOW_CONTEST to Translation.literal("Snow Sculpture Contest"),
        DIALOG_SNOW_CONTEST_DESCRIPTION to Translation.literal(
            "Build a snow sculpture on your island and enter it. Every like your island receives during the festival " +
                "is a vote. The results come out when the festival is over: the top islands win prizes, and every " +
                "island with a vote gets a memento."
        ),
        DIALOG_SNOW_CONTEST_PERIOD to Translation.literal("Voting runs until ") + Translation.placeholder() + Translation.literal("."),
        DIALOG_SNOW_CONTEST_CLOSED to Translation.literal("Results of the ") + Translation.placeholder() +
            Translation.literal(" contest. The next snow festival starts on ") + Translation.placeholder() + Translation.literal("."),
        DIALOG_SNOW_CONTEST_EMPTY to Translation.literal("No island has entered yet."),
        DIALOG_SNOW_CONTEST_ENTER to Translation.literal("❄ Enter my island"),
        DIALOG_SNOW_CONTEST_ENTERED to Translation.literal("❄ Your island is in the contest: ") + Translation.placeholder(),
        DIALOG_SNOW_CONTEST_NOT_ENTERED to Translation.literal("❄ Your island has not entered the snow sculpture contest yet."),
        SNOW_FESTIVAL_STARTED to Translation.literal("❄ The snow festival has begun! Snow piles up on the islands until ") +
            Translation.placeholder() + Translation.literal(". Build a snow sculpture and enter the contest (/snowfestival)."),
        SNOW_FESTIVAL_RUNNING to Translation.literal("❄ The snow festival is on until ") + Translation.placeholder() +
            Translation.literal(". Build a snow sculpture and enter the contest (/snowfestival)."),
        SNOW_FESTIVAL_ENDED to Translation.literal("❄ The snow festival is over. The snow on the islands will melt during March."),
        SNOW_CONTEST_VOTES to Translation.literal("♥") + Translation.placeholder() + Translation.literal(" votes"),
        SNOW_CONTEST_ENTERED to Translation.literal("❄ Your island entered the snow sculpture contest. Likes from visitors count as votes!"),
        SNOW_CONTEST_ENTERED_ISLAND to Translation.literal("❄ This island entered the snow sculpture contest!"),
        SNOW_CONTEST_ALREADY_ENTERED to Translation.literal("Your island is already in the contest."),
        SNOW_CONTEST_NOT_RUNNING to Translation.literal("The snow festival is not on now. Entries open in December."),
        SNOW_CONTEST_TEST_ISLAND to Translation.literal("Test islands cannot enter the contest."),
        SNOW_CONTEST_VISITING to Translation.literal("❄ This island is in the snow sculpture contest (") + Translation.placeholder() +
            Translation.literal("). A like is a vote."),
        SNOW_CONTEST_VOTED to Translation.literal("❄ Your like was also a vote for the snow sculpture: ") + Translation.placeholder(),
        SNOW_CONTEST_OWN_ISLAND to Translation.literal("That is your own island."),
        SNOW_CONTEST_TRAVEL_LOCKED to Translation.literal("You can visit other islands once your island unlocks \"") +
            Translation.placeholder() + Translation.literal("\"."),
        SNOW_CONTEST_RESULTS to Translation.literal("❄ Results of the ") + Translation.placeholder() +
            Translation.literal(" snow sculpture contest!"),
        SNOW_CONTEST_PRIZE_STORED to Translation.literal("❄ Your island placed ") + Translation.placeholder() +
            Translation.literal(" in the snow sculpture contest (") + Translation.placeholder() +
            Translation.literal(")! Your island grew, and a memento is in your island storage."),
        SNOW_CONTEST_PRIZE_FULL to Translation.literal("❄ Your island placed ") + Translation.placeholder() +
            Translation.literal(" in the snow sculpture contest (") + Translation.placeholder() +
            Translation.literal(")! Your island grew, but the storage was full, so there was no room for the memento."),
        ITEM_SNOW_CONTEST_TROPHY to Translation.literal("Snow Sculpture Contest ") + Translation.placeholder() +
            Translation.literal(" - Place ") + Translation.placeholder(),
        ITEM_SNOW_CONTEST_MEMENTO to Translation.literal("Snow Festival ") + Translation.placeholder() + Translation.literal(" Memento"),
        NEW_YEAR_EVE_JOIN to Translation.literal("✦ It is New Year's Eve! At midnight we count down together."),
        NEW_YEAR_REMINDER_HOUR to Translation.literal("✦ One hour to go until the new year. Let's count down together at midnight!"),
        NEW_YEAR_REMINDER_MINUTES to Translation.literal("✦ Five minutes to go until the new year!"),
        NEW_YEAR_COUNTDOWN_SUBTITLE to Translation.literal("Until the new year"),
        NEW_YEAR_TITLE to Translation.literal("Happy New Year!"),
        NEW_YEAR_GREETING to Translation.literal("✦ Happy New Year! Welcome to ") + Translation.placeholder() + Translation.literal("."),
        FIRST_SUNRISE_INVITE to Translation.literal(
            "☀ Until January 3, watch the sun rise from an island (look east at dawn) to receive the album of your island's past year."
        ),
        FIRST_SUNRISE_GAZING to Translation.literal("☀ Watching the first sunrise ") + Translation.placeholder(),
        FIRST_SUNRISE_SEEN_ACTION_BAR to Translation.literal("☀ The first sunrise of the year..."),
        FIRST_SUNRISE_ALBUM to Translation.literal("☀ You saw the first sunrise. Here is the album of your island's ") +
            Translation.placeholder() + Translation.literal("."),
        ITEM_ISLAND_ALBUM to Translation.literal("Island Album ") + Translation.placeholder(),
        ALBUM_COVER_TITLE to Translation.literal("Island Album ") + Translation.placeholder(),
        ALBUM_COVER_OWNER to Translation.literal("Owner: ") + Translation.placeholder(),
        ALBUM_ISLAND_TITLE to Translation.literal("The Island"),
        ALBUM_ISLAND_LEVEL to Translation.literal("Level: ") + Translation.placeholder(),
        ALBUM_ISLAND_STARS to Translation.literal("Stars: ") + Translation.placeholder(),
        ALBUM_ISLAND_LIKES to Translation.literal("Likes: ") + Translation.placeholder(),
        ALBUM_ISLAND_VISITORS to Translation.literal("Visitors: ") + Translation.placeholder(),
        ALBUM_ISLAND_CONTEST to Translation.literal("Snow sculpture votes: ") + Translation.placeholder(),
        ALBUM_ISLAND_NO_CONTEST to Translation.literal("Not in the snow sculpture contest"),
        ALBUM_MEMORIES_TITLE to Translation.literal("Your Memories"),
        ALBUM_MEMORIES_MOON to Translation.literal("Full moons viewed: ") + Translation.placeholder(),
        ALBUM_MEMORIES_TREASURES to Translation.literal("Treasures found: ") + Translation.placeholder() + Translation.literal("/5"),
        ALBUM_MEMORIES_SEASON_BOOK to Translation.literal("Seasonal food book:"),
        ALBUM_CLOSING to Translation.literal("Thank you for this year on the islands. Let's make ") + Translation.placeholder() +
            Translation.literal(" a good one too!"),
    )

    fun jp(): PackLanguage = mapOf(
        DATE to Translation.placeholder() + Translation.literal("月") + Translation.placeholder() + Translation.literal("日"),
        SNOW_FESTIVAL to Translation.literal("雪まつり"),
        "$SNOW_FESTIVAL.description" to Translation.literal(
            "島にいると、まわりに雪が積もります。雪像を作って雪像コンテストに参加すると、もらったいいねが投票になります。"
        ),
        NEW_YEARS_EVE to Translation.literal("年越し"),
        "$NEW_YEARS_EVE.description" to Translation.literal("0時にみんなでカウントダウンして、花火で新年を迎えます。"),
        FIRST_SUNRISE to Translation.literal("初日の出"),
        "$FIRST_SUNRISE.description" to Translation.literal("島で朝日が昇るのを見ると、去年1年分の島のアルバムが届きます。"),
        DIALOG_CALENDAR to Translation.literal("季節の暦"),
        DIALOG_CALENDAR_TODAY to Translation.literal("今日は ") + Translation.placeholder() + Translation.literal("（") +
            Translation.placeholder() + Translation.literal("）"),
        DIALOG_CALENDAR_ACTIVE to Translation.literal("― いま開かれている行事 ―"),
        DIALOG_CALENDAR_NONE to Translation.literal(" いまはありません"),
        DIALOG_CALENDAR_UPCOMING to Translation.literal("― これからの行事 ―"),
        DIALOG_CALENDAR_UNTIL to Translation.placeholder() + Translation.literal(" まで（あと ") + Translation.placeholder() +
            Translation.literal(" 日）"),
        DIALOG_CALENDAR_FROM to Translation.placeholder() + Translation.literal(" から（あと ") + Translation.placeholder() +
            Translation.literal(" 日）"),
        DIALOG_CALENDAR_MOON to Translation.literal("満月のお月見"),
        DIALOG_CALENDAR_HARVEST_MOON to Translation.literal("名月のお月見"),
        DIALOG_CALENDAR_TONIGHT to Translation.literal("今夜"),
        DIALOG_CALENDAR_NIGHT_OF to Translation.placeholder() + Translation.literal(" の夜（あと ") + Translation.placeholder() +
            Translation.literal(" 日）"),
        DIALOG_SNOW_CONTEST to Translation.literal("雪像コンテスト"),
        DIALOG_SNOW_CONTEST_DESCRIPTION to Translation.literal(
            "島に雪像を作って参加しよう。雪まつりのあいだに島がもらったいいねが、そのまま投票になります。" +
                "結果は雪まつりが終わると発表され、上位の島には賞品、1票でももらった島には記念品が届きます。"
        ),
        DIALOG_SNOW_CONTEST_PERIOD to Translation.literal("投票は ") + Translation.placeholder() + Translation.literal(" まで"),
        DIALOG_SNOW_CONTEST_CLOSED to Translation.placeholder() + Translation.literal(" 年の雪像コンテストの結果です。次の雪まつりは ") +
            Translation.placeholder() + Translation.literal(" からです。"),
        DIALOG_SNOW_CONTEST_EMPTY to Translation.literal("まだ参加している島はありません"),
        DIALOG_SNOW_CONTEST_ENTER to Translation.literal("❄ 自分の島で参加する"),
        DIALOG_SNOW_CONTEST_ENTERED to Translation.literal("❄ あなたの島は参加中：") + Translation.placeholder(),
        DIALOG_SNOW_CONTEST_NOT_ENTERED to Translation.literal("❄ あなたの島はまだ雪像コンテストに参加していません"),
        SNOW_FESTIVAL_STARTED to Translation.literal("❄ 雪まつりが始まりました！") + Translation.placeholder() +
            Translation.literal(" まで島に雪が積もります。雪像を作ってコンテストに参加しよう（/snowfestival）"),
        SNOW_FESTIVAL_RUNNING to Translation.literal("❄ ") + Translation.placeholder() +
            Translation.literal(" まで雪まつり開催中！雪像を作ってコンテストに参加しよう（/snowfestival）"),
        SNOW_FESTIVAL_ENDED to Translation.literal("❄ 雪まつりが終わりました。島の雪は3月のあいだに少しずつ溶けていきます。"),
        SNOW_CONTEST_VOTES to Translation.literal("♥") + Translation.placeholder() + Translation.literal(" 票"),
        SNOW_CONTEST_ENTERED to Translation.literal("❄ 雪像コンテストに参加しました！訪れた人のいいねが投票になります"),
        SNOW_CONTEST_ENTERED_ISLAND to Translation.literal("❄ この島が雪像コンテストに参加しました！"),
        SNOW_CONTEST_ALREADY_ENTERED to Translation.literal("あなたの島はもう参加しています"),
        SNOW_CONTEST_NOT_RUNNING to Translation.literal("いまは雪まつりの時期ではありません。参加は12月からです"),
        SNOW_CONTEST_TEST_ISLAND to Translation.literal("テスト島はコンテストに参加できません"),
        SNOW_CONTEST_VISITING to Translation.literal("❄ この島は雪像コンテストに参加中です（") + Translation.placeholder() +
            Translation.literal("）。いいねがそのまま投票になります"),
        SNOW_CONTEST_VOTED to Translation.literal("❄ 雪像にも1票入りました：") + Translation.placeholder(),
        SNOW_CONTEST_OWN_ISLAND to Translation.literal("自分の島です"),
        SNOW_CONTEST_TRAVEL_LOCKED to Translation.literal("ほかの島へは、島の機能「") + Translation.placeholder() +
            Translation.literal("」が解放されると行けるようになります"),
        SNOW_CONTEST_RESULTS to Translation.literal("❄ ") + Translation.placeholder() + Translation.literal(" 年の雪像コンテストの結果発表！"),
        SNOW_CONTEST_PRIZE_STORED to Translation.literal("❄ あなたの島は雪像コンテストで ") + Translation.placeholder() +
            Translation.literal(" 位でした（") + Translation.placeholder() +
            Translation.literal("）。島が育ち、島の倉庫に記念品が届きました！"),
        SNOW_CONTEST_PRIZE_FULL to Translation.literal("❄ あなたの島は雪像コンテストで ") + Translation.placeholder() +
            Translation.literal(" 位でした（") + Translation.placeholder() +
            Translation.literal("）。島が育ちました。倉庫がいっぱいで記念品は入りませんでした"),
        ITEM_SNOW_CONTEST_TROPHY to Translation.placeholder() + Translation.literal(" 年 雪像コンテスト ") + Translation.placeholder() +
            Translation.literal(" 位の盾"),
        ITEM_SNOW_CONTEST_MEMENTO to Translation.placeholder() + Translation.literal(" 年 雪まつり参加記念の雪玉"),
        NEW_YEAR_EVE_JOIN to Translation.literal("✦ 今日は大晦日！0時にみんなでカウントダウンしよう"),
        NEW_YEAR_REMINDER_HOUR to Translation.literal("✦ 年越しまであと1時間！0時にみんなでカウントダウンしよう"),
        NEW_YEAR_REMINDER_MINUTES to Translation.literal("✦ 年越しまであと5分！"),
        NEW_YEAR_COUNTDOWN_SUBTITLE to Translation.literal("新しい年まで"),
        NEW_YEAR_TITLE to Translation.literal("あけましておめでとう！"),
        NEW_YEAR_GREETING to Translation.literal("✦ あけましておめでとうございます！") + Translation.placeholder() +
            Translation.literal(" 年もよろしくお願いします"),
        FIRST_SUNRISE_INVITE to Translation.literal(
            "☀ 1月3日まで、島で朝日が昇るのを見ると（夜明けに東の空を見よう）、去年1年分の島のアルバムが届きます"
        ),
        FIRST_SUNRISE_GAZING to Translation.literal("☀ 初日の出を見ています ") + Translation.placeholder(),
        FIRST_SUNRISE_SEEN_ACTION_BAR to Translation.literal("☀ きれいな初日の出…"),
        FIRST_SUNRISE_ALBUM to Translation.literal("☀ 初日の出を見ました。") + Translation.placeholder() +
            Translation.literal(" 年の島のアルバムが届きました"),
        ITEM_ISLAND_ALBUM to Translation.placeholder() + Translation.literal(" 年の島のアルバム"),
        ALBUM_COVER_TITLE to Translation.placeholder() + Translation.literal(" 年の島のアルバム"),
        ALBUM_COVER_OWNER to Translation.literal("島主：") + Translation.placeholder(),
        ALBUM_ISLAND_TITLE to Translation.literal("島のようす"),
        ALBUM_ISLAND_LEVEL to Translation.literal("レベル：") + Translation.placeholder(),
        ALBUM_ISLAND_STARS to Translation.literal("星：") + Translation.placeholder(),
        ALBUM_ISLAND_LIKES to Translation.literal("いいね：") + Translation.placeholder(),
        ALBUM_ISLAND_VISITORS to Translation.literal("訪れた人：") + Translation.placeholder(),
        ALBUM_ISLAND_CONTEST to Translation.literal("雪像への投票：") + Translation.placeholder(),
        ALBUM_ISLAND_NO_CONTEST to Translation.literal("雪像コンテストには不参加"),
        ALBUM_MEMORIES_TITLE to Translation.literal("あなたの思い出"),
        ALBUM_MEMORIES_MOON to Translation.literal("お月見：") + Translation.placeholder() + Translation.literal(" 回"),
        ALBUM_MEMORIES_TREASURES to Translation.literal("五つの難題：") + Translation.placeholder() + Translation.literal("/5"),
        ALBUM_MEMORIES_SEASON_BOOK to Translation.literal("旬の食材図鑑："),
        ALBUM_CLOSING to Translation.literal("今年も島で過ごしてくれてありがとう。") + Translation.placeholder() +
            Translation.literal(" 年もよろしくお願いします！"),
    )
}
