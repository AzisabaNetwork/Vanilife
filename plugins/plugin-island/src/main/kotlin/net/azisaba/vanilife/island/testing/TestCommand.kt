package net.azisaba.vanilife.island.testing

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.DoubleArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.suggestion.SuggestionsBuilder
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.command.brigadier.argument.ArgumentTypes
import kotlinx.coroutines.future.await
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.island.Configuration
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandSpawnPointFinder
import net.azisaba.vanilife.island.boost.DropBoost
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.festival.FestivalDonation
import net.azisaba.vanilife.island.leveling.LevelUpAnimator
import net.azisaba.vanilife.island.seasonal.NewYear
import net.azisaba.vanilife.island.seasonal.SeasonalCalendarDialog
import net.azisaba.vanilife.island.seasonal.SnowSculptureContest
import net.azisaba.vanilife.island.taketori.FiveTreasure
import net.azisaba.vanilife.island.taketori.FiveTreasures
import net.azisaba.vanilife.island.wrack.WrackType
import net.azisaba.vanilife.life.SeasonalEvent
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.time.Duration
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.logging.Level
import kotlin.random.Random

/**
 * `/vtest`: tools for operators to try out content (permission [PERMISSION], ops by default).
 *
 * - `island [new]`: go to your test island, or generate a fresh one ([TestIslands])
 * - `level <level>`, `levelup`, `score <score>`, `stars <stars>`: change the test island you are on
 * - `wrack [type]`: send a wrack (a random one for the island's level) to the test island you are on
 * - `festival on|off`, `boost <percent>`, `moon off|full|harvest`: try the festival on your test islands, a drop
 *   boost on your own drops, or a full-moon night for yourself only
 * - `season <season> <stage> [minutes]`, `season reset`: pretend it is another sub-season, for every player
 * - `treasure <treasure>`, `treasures reset`: get a treasure item, or forget the treasures you found
 * - `snow on|off`, `snow results`: snow on your test islands whatever the date, or the contest standings for you only
 * - `newyear`, `sunrise on|off`: the New Year countdown for you only, or a first sunrise of your own
 * - `calendar <yyyy-mm-dd>`: the seasonal calendar as of another day
 * - `status`: your test settings
 *
 * Nothing here touches the support gauge, running drop boosts or what players see in the travel list.
 */
internal class TestCommand(
    private val plugin: Plugin,
    private val cacheMap: IslandCacheMap,
    private val config: ConfigurationHolder<Configuration>,
    private val fiveTreasures: FiveTreasures,
    private val newYear: NewYear,
) : Listener {
    fun create(): LiteralCommandNode<CommandSourceStack> = Commands.literal("vtest")
        .requires { it.sender.hasPermission(PERMISSION) }
        .then(
            Commands.literal("island")
                .executes { player(it) { player -> launch(player) { goToTestIsland(player, fresh = false) } } }
                .then(Commands.literal("new").executes { player(it) { player -> launch(player) { goToTestIsland(player, fresh = true) } } })
        )
        .then(
            Commands.literal("level").then(
                Commands.argument(VALUE, IntegerArgumentType.integer(Island.MIN_LEVEL, Island.MAX_LEVEL)).executes { ctx ->
                    val level = IntegerArgumentType.getInteger(ctx, VALUE)
                    onTestIsland(ctx) { player, island -> setLevel(player, island, level) }
                }
            )
        )
        .then(Commands.literal("levelup").executes { ctx -> onTestIsland(ctx) { player, island -> levelUp(player, island) } })
        .then(
            Commands.literal("score").then(
                Commands.argument(VALUE, DoubleArgumentType.doubleArg(0.0)).executes { ctx ->
                    val score = DoubleArgumentType.getDouble(ctx, VALUE)
                    onTestIsland(ctx) { player, island ->
                        island.score(score)
                        player.sendMessage(Component.translatable(TestTranslations.VTEST_SCORE_SET, COLOR, Component.text(score)))
                    }
                }
            )
        )
        .then(
            Commands.literal("stars").then(
                Commands.argument(VALUE, IntegerArgumentType.integer(0)).executes { ctx ->
                    val stars = IntegerArgumentType.getInteger(ctx, VALUE)
                    onTestIsland(ctx) { player, island ->
                        island.stars(stars)
                        player.sendMessage(Component.translatable(TestTranslations.VTEST_STARS_SET, COLOR, Component.text(stars)))
                    }
                }
            )
        )
        .then(
            Commands.literal("wrack")
                .executes { ctx -> onTestIsland(ctx) { player, island -> spawnWrack(player, island, null) } }
                .then(
                    Commands.argument(TYPE, ArgumentTypes.key())
                        .suggests { _, builder ->
                            WrackType.keys().map(Key::asString).sorted()
                                .filter { it.startsWith(builder.remainingLowerCase) }
                                .forEach(builder::suggest)
                            builder.buildFuture()
                        }
                        .executes { ctx ->
                            val key = ctx.getArgument(TYPE, Key::class.java)
                            onTestIsland(ctx) { player, island -> spawnWrack(player, island, key) }
                        }
                )
        )
        .then(
            Commands.literal("festival")
                .then(Commands.literal("on").executes { player(it) { player -> setFestival(player, on = true) } })
                .then(Commands.literal("off").executes { player(it) { player -> setFestival(player, on = false) } })
        )
        .then(
            Commands.literal("boost").then(
                Commands.argument(VALUE, IntegerArgumentType.integer(0, MAX_TEST_BOOST_PERCENT)).executes { ctx ->
                    val percent = IntegerArgumentType.getInteger(ctx, VALUE)
                    player(ctx) { player -> setBoost(player, percent) }
                }
            )
        )
        .then(
            Commands.literal("moon")
                .then(Commands.literal("off").executes { player(it) { player -> setMoon(player, null) } })
                .then(Commands.literal("full").executes { player(it) { player -> setMoon(player, TestIslands.TestMoon.FULL) } })
                .then(Commands.literal("harvest").executes { player(it) { player -> setMoon(player, TestIslands.TestMoon.HARVEST) } })
        )
        .then(
            Commands.literal("season")
                .then(Commands.literal("reset").executes { ctx -> resetSeason(ctx.source.sender) })
                .then(
                    Commands.argument(SEASON, StringArgumentType.word())
                        .suggests { _, builder -> suggest(builder, Season.values().map { it.name.lowercase(Locale.ROOT) }) }
                        .then(
                            Commands.argument(STAGE, StringArgumentType.word())
                                .suggests { _, builder -> suggest(builder, Season.Stage.values().map { it.name.lowercase(Locale.ROOT) }) }
                                .executes { ctx -> setSeason(ctx, DEFAULT_SEASON_MINUTES) }
                                .then(
                                    Commands.argument(MINUTES, IntegerArgumentType.integer(1, MAX_SEASON_MINUTES))
                                        .executes { ctx -> setSeason(ctx, IntegerArgumentType.getInteger(ctx, MINUTES)) }
                                )
                        )
                )
        )
        .then(
            Commands.literal("treasure").then(
                Commands.argument(TYPE, StringArgumentType.word())
                    .suggests { _, builder -> suggest(builder, FiveTreasure.entries.map { it.name.lowercase(Locale.ROOT) }) }
                    .executes { ctx ->
                        val name = StringArgumentType.getString(ctx, TYPE)
                        player(ctx) { player -> giveTreasure(player, name) }
                    }
            )
        )
        .then(
            Commands.literal("treasures").then(
                Commands.literal("reset").executes { player(it) { player -> resetTreasures(player) } }
            )
        )
        .then(
            Commands.literal("snow")
                .then(Commands.literal("on").executes { player(it) { player -> setSnow(player, on = true) } })
                .then(Commands.literal("off").executes { player(it) { player -> setSnow(player, on = false) } })
                .then(Commands.literal("results").executes { player(it) { player -> launch(player) { snowResults(player) } } })
        )
        .then(
            Commands.literal("newyear").executes {
                player(it) { player ->
                    player.sendMessage(Component.translatable(TestTranslations.VTEST_NEW_YEAR, COLOR))
                    newYear.testCountdown(player)
                }
            }
        )
        .then(
            Commands.literal("sunrise")
                .then(Commands.literal("on").executes { player(it) { player -> setSunrise(player, on = true) } })
                .then(Commands.literal("off").executes { player(it) { player -> setSunrise(player, on = false) } })
        )
        .then(
            Commands.literal("calendar").then(
                Commands.argument(DATE, StringArgumentType.word()).executes { ctx ->
                    val date = runCatching { LocalDate.parse(StringArgumentType.getString(ctx, DATE)) }.getOrNull()
                    player(ctx) { player ->
                        if (date == null) {
                            player.sendMessage(Component.translatable(TestTranslations.VTEST_CALENDAR_INVALID, NamedTextColor.RED))
                        } else {
                            launch(player) { player.showDialog(SeasonalCalendarDialog.create(player, date)) }
                        }
                    }
                }
            )
        )
        .then(Commands.literal("status").executes { player(it) { player -> status(player) } })
        .build()

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        TestIslands.endSession(event.player.uniqueId)
    }

    private suspend fun goToTestIsland(player: Player, fresh: Boolean) {
        val existing = if (fresh) null else cacheMap.lookupTestIsland(player.uniqueId)
        val island = existing ?: run {
            player.sendMessage(Component.translatable(TestTranslations.VTEST_ISLAND_CREATING, NamedTextColor.GRAY))
            cacheMap.createTestIsland(player.uniqueId)
        }

        // A new island's default spawn point is only a guess; the island is generated just now
        val spawnPoint = island.spawnPoint
        val target = if (IslandSpawnPointFinder.isSafe(spawnPoint)) {
            spawnPoint
        } else {
            IslandSpawnPointFinder.find(island)?.also { island.spawnPoint(it) } ?: spawnPoint
        }
        player.teleportAsync(target).await()
        IslandPlayerMap.put(player, island)
        player.sendMessage(Component.translatable(TestTranslations.VTEST_ISLAND_ARRIVED, COLOR, island.displayName))
    }

    private suspend fun setLevel(player: Player, island: Island, level: Int) {
        island.level(level)
        applyFeatures(island)
        player.sendMessage(Component.translatable(TestTranslations.VTEST_LEVEL_SET, COLOR, Component.text(level)))
    }

    /** Levels the island up whatever its requirements, with the usual animation. */
    private suspend fun levelUp(player: Player, island: Island) {
        val oldLevel = island.level
        if (oldLevel >= Island.MAX_LEVEL) {
            player.sendMessage(Component.translatable(TestTranslations.VTEST_LEVEL_MAX, NamedTextColor.RED))
            return
        }
        island.level(oldLevel + 1)
        applyFeatures(island)
        LevelUpAnimator.animate(island, player, newLevel = oldLevel + 1, oldLevel = oldLevel, plugin)
    }

    private fun applyFeatures(island: Island) {
        IslandPlayerMap.collect(island).mapNotNull(Bukkit::getPlayer).forEach { player ->
            player.scheduler.run(plugin, { island.applyFeatures(player) }, null)
        }
    }

    private fun spawnWrack(player: Player, island: Island, key: Key?) {
        val wrackType = if (key != null) WrackType.byKey(key) else WrackType.roll(Random, island.level, island)
        if (wrackType == null) {
            val name = key?.asString() ?: "Lv${island.level}"
            player.sendMessage(Component.translatable(TestTranslations.VTEST_WRACK_UNKNOWN, NamedTextColor.RED, Component.text(name)))
            return
        }
        island.spawnWrack(wrackType)
        val name = key?.asString() ?: wrackType.javaClass.simpleName
        player.sendMessage(Component.translatable(TestTranslations.VTEST_WRACK_SPAWNED, COLOR, Component.text(name)))
    }

    private fun setFestival(player: Player, on: Boolean) {
        if (!on) {
            TestIslands.updateSession(player.uniqueId) { it.copy(festival = null) }
            player.sendMessage(Component.translatable(TestTranslations.VTEST_FESTIVAL_OFF, COLOR))
            return
        }
        val settings = config.value().festival
        val festival = TestIslands.TestFestival(
            scoreMultiplier = settings.scoreMultiplier.coerceAtLeast(1.0),
            wrackIntervalMultiplier = settings.wrackIntervalMultiplier.coerceIn(0.05, 1.0),
        )
        TestIslands.updateSession(player.uniqueId) { it.copy(festival = festival) }
        player.sendMessage(
            Component.translatable(
                TestTranslations.VTEST_FESTIVAL_ON,
                COLOR,
                Component.text(FestivalDonation.formatMultiplier(festival.scoreMultiplier)),
                Component.text(FestivalDonation.formatMultiplier(festival.wrackIntervalMultiplier)),
            )
        )
    }

    private fun setBoost(player: Player, percent: Int) {
        TestIslands.updateSession(player.uniqueId) { it.copy(dropBoostPercent = percent) }
        if (percent <= 0) {
            player.sendMessage(Component.translatable(TestTranslations.VTEST_BOOST_OFF, COLOR))
        } else {
            player.sendMessage(Component.translatable(TestTranslations.VTEST_BOOST_ON, COLOR, boostText(percent)))
        }
    }

    // Runs on the player's region thread (commands from players do)
    private fun setMoon(player: Player, moon: TestIslands.TestMoon?) {
        TestIslands.updateSession(player.uniqueId) { it.copy(moon = moon, moonViewed = false) }
        if (moon == null) {
            player.resetPlayerTime()
            player.sendMessage(Component.translatable(TestTranslations.VTEST_MOON_OFF, COLOR))
        } else {
            // The moon is highest at midnight; only this player's time changes
            player.setPlayerTime(MIDNIGHT, false)
            player.sendMessage(Component.translatable(TestTranslations.VTEST_MOON_ON, COLOR, moonText(moon)))
        }
    }

    private fun setSnow(player: Player, on: Boolean) {
        TestIslands.updateSession(player.uniqueId) { it.copy(snow = on) }
        player.sendMessage(Component.translatable(if (on) TestTranslations.VTEST_SNOW_ON else TestTranslations.VTEST_SNOW_OFF, COLOR))
    }

    private suspend fun snowResults(player: Player) {
        val year = SnowSculptureContest.runningFestival()?.year
            ?: SeasonalEvent.SNOW_FESTIVAL.lastOccurrenceBefore(LocalDate.now()).year
        val standings = SnowSculptureContest.standings(year)
        player.sendMessage(Component.translatable(TestTranslations.VTEST_SNOW_RESULTS, COLOR, Component.text(year)))
        if (standings.isEmpty()) {
            player.sendMessage(Component.translatable(TestTranslations.VTEST_SNOW_RESULTS_EMPTY, NamedTextColor.GRAY))
        }
        standings.forEach { player.sendMessage(SnowSculptureContest.rankLine(it)) }
    }

    // Runs on the player's region thread (commands from players do)
    private fun setSunrise(player: Player, on: Boolean) {
        TestIslands.updateSession(player.uniqueId) { it.copy(sunrise = on, sunriseSeen = false) }
        if (on) {
            player.setPlayerTime(DAWN, false)
            player.sendMessage(Component.translatable(TestTranslations.VTEST_SUNRISE_ON, COLOR))
        } else {
            player.resetPlayerTime()
            player.sendMessage(Component.translatable(TestTranslations.VTEST_SUNRISE_OFF, COLOR))
        }
    }

    private fun setSeason(ctx: CommandContext<CommandSourceStack>, minutes: Int): Int {
        val sender = ctx.source.sender
        val season = Season.values().firstOrNull { it.name.equals(StringArgumentType.getString(ctx, SEASON), ignoreCase = true) }
        val stage = Season.Stage.values().firstOrNull { it.name.equals(StringArgumentType.getString(ctx, STAGE), ignoreCase = true) }
        if (season == null || stage == null) {
            sender.sendMessage(Component.translatable(TestTranslations.VTEST_SEASON_UNKNOWN, NamedTextColor.RED))
            return 0
        }
        val sub = season.withStage(stage)
        Season.override(sub, System.currentTimeMillis() + Duration.ofMinutes(minutes.toLong()).toMillis())
        plugin.logger.warning("${sender.name} set the season to $sub for $minutes minutes (/vtest season)")
        sender.sendMessage(
            Component.translatable(TestTranslations.VTEST_SEASON_SET, NamedTextColor.GOLD, Component.translatable(sub), Component.text(minutes))
        )
        return Command.SINGLE_SUCCESS
    }

    private fun resetSeason(sender: CommandSender): Int {
        Season.clearOverride()
        plugin.logger.info("${sender.name} reset the season override (/vtest season reset)")
        sender.sendMessage(Component.translatable(TestTranslations.VTEST_SEASON_RESET, COLOR))
        return Command.SINGLE_SUCCESS
    }

    private fun giveTreasure(player: Player, name: String) {
        val treasure = FiveTreasure.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (treasure == null) {
            player.sendMessage(Component.translatable(TestTranslations.VTEST_TREASURE_UNKNOWN, NamedTextColor.RED))
            return
        }
        player.inventory.addItem(ItemStack.of(treasure.item)).values.forEach { rest ->
            player.world.dropItemNaturally(player.location, rest)
        }
        player.sendMessage(
            Component.translatable(TestTranslations.VTEST_TREASURE_GIVEN, COLOR, Component.translatable(treasure.translationKey, NamedTextColor.WHITE))
        )
    }

    private fun resetTreasures(player: Player) {
        fiveTreasures.resetFound(player)
        player.sendMessage(Component.translatable(TestTranslations.VTEST_TREASURES_RESET, COLOR))
    }

    private fun status(player: Player) {
        val session = TestIslands.session(player.uniqueId)
        val off = Component.translatable(TestTranslations.VTEST_STATUS_OFF, NamedTextColor.DARK_GRAY)
        val festival = session.festival
            ?.let { Component.text("×" + FestivalDonation.formatMultiplier(it.scoreMultiplier), NamedTextColor.WHITE) } ?: off
        val boost = session.dropBoostPercent.takeIf { it > 0 }?.let(::boostText) ?: off
        val moon = session.moon?.let(::moonText) ?: off
        val season = Season.overridden()?.let { sub ->
            val minutesLeft = Duration.ofMillis(Season.overrideEndsAtMillis() - System.currentTimeMillis()).toMinutes() + 1
            Component.text()
                .append(Component.translatable(sub, NamedTextColor.WHITE))
                .append(Component.text(" (${minutesLeft}m)", NamedTextColor.GRAY))
                .build()
        } ?: Component.translatable(TestTranslations.VTEST_STATUS_NONE, NamedTextColor.DARK_GRAY)
        player.sendMessage(Component.translatable(TestTranslations.VTEST_STATUS, COLOR, festival, boost, moon, season))
    }

    private fun boostText(percent: Int): Component =
        Component.text("+$percent% (×${DropBoost.multiplierOf(percent)})", NamedTextColor.WHITE)

    private fun moonText(moon: TestIslands.TestMoon): Component =
        Component.text(if (moon == TestIslands.TestMoon.HARVEST) "harvest moon" else "full moon", NamedTextColor.WHITE)

    /** Runs [body] for a player sender; other senders get an error. */
    private fun player(ctx: CommandContext<CommandSourceStack>, body: (Player) -> Unit): Int {
        val player = ctx.source.sender as? Player
        if (player == null) {
            ctx.source.sender.sendMessage(Component.translatable(TestTranslations.VTEST_PLAYER_ONLY, NamedTextColor.RED))
            return 0
        }
        body(player)
        return Command.SINGLE_SUCCESS
    }

    /** Runs [body] in a coroutine for the test island the player stands on; refuses anywhere else. */
    private fun onTestIsland(ctx: CommandContext<CommandSourceStack>, body: suspend (Player, Island) -> Unit): Int =
        player(ctx) { player ->
            val island = IslandPlayerMap.lookup(player.uniqueId)
            if (island == null || !TestIslands.isTest(island.position)) {
                player.sendMessage(Component.translatable(TestTranslations.VTEST_NOT_ON_TEST_ISLAND, NamedTextColor.RED))
                return@player
            }
            launch(player) { body(player, island) }
        }

    /** Runs [body] in a coroutine (database access) and reports failures to [player]. */
    private fun launch(player: Player, body: suspend () -> Unit) {
        plugin.launch {
            try {
                body()
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "[Test] /vtest failed for ${player.name}", e)
                player.sendMessage(Component.translatable(TestTranslations.VTEST_FAILED, NamedTextColor.RED, Component.text(e.message ?: e.javaClass.simpleName)))
            }
        }
    }

    private fun suggest(builder: SuggestionsBuilder, values: List<String>): CompletableFuture<Suggestions> {
        values.filter { it.startsWith(builder.remainingLowerCase) }.forEach(builder::suggest)
        return builder.buildFuture()
    }

    companion object {
        const val PERMISSION: String = "vanilife.test"

        private const val VALUE: String = "value"
        private const val TYPE: String = "type"
        private const val SEASON: String = "season"
        private const val STAGE: String = "stage"
        private const val MINUTES: String = "minutes"
        private const val DATE: String = "date"

        private const val DEFAULT_SEASON_MINUTES: Int = 30
        private const val MAX_SEASON_MINUTES: Int = 24 * 60
        private const val MAX_TEST_BOOST_PERCENT: Int = 1000
        private const val MIDNIGHT: Long = 18_000L
        private const val DAWN: Long = 23_500L

        private val COLOR = NamedTextColor.AQUA
    }
}
