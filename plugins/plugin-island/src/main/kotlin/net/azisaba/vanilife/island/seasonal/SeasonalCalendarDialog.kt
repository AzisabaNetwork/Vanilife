package net.azisaba.vanilife.island.seasonal

import com.github.shynixn.mccoroutine.folia.launch
import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.Season
import net.azisaba.vanilife.island.IslandFeature
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.dialog.IslandInfoDialog
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.island.teleport
import net.azisaba.vanilife.life.MoonCalendar
import net.azisaba.vanilife.life.SeasonalCalendar
import net.azisaba.vanilife.life.SeasonalEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The seasonal calendar: the events running now and the ones opening next, with the days left. Seasonal events open
 * and close by themselves on their dates ([SeasonalEvent]); the calendar only shows them.
 *
 * Built each time it is opened, so its click callbacks never outlive it.
 */
object SeasonalCalendarDialog : KoinComponent {
    private const val BODY_WIDTH: Int = 300
    private const val BUTTON_WIDTH: Int = 250

    val TITLE: Component = Component.text()
        .append(Component.text("❀ ", TextColor.color(0xE8A0BF)))
        .append(Component.translatable(SeasonalTranslations.DIALOG_CALENDAR))
        .build()

    val CONTEST_TITLE: Component = Component.text()
        .append(Component.text("❄ ", SnowSculptureContest.COLOR))
        .append(Component.translatable(SeasonalTranslations.DIALOG_SNOW_CONTEST))
        .build()

    private val plugin: Plugin by inject()

    /** The calendar as of [today]; operators can look at another day (`/vtest calendar`). */
    suspend fun create(player: Player, today: LocalDate = LocalDate.now()): Dialog {
        val zone = ZoneId.systemDefault()
        val moonNight = SeasonalCalendar.nextFullMoonNight(today, zone)
        val body = buildList {
            add(
                message(
                    Component.translatable(
                        SeasonalTranslations.DIALOG_CALENDAR_TODAY,
                        NamedTextColor.GRAY,
                        date(today),
                        Component.translatable(Season.Sub.of(today.month), Season.of(today.month).color()),
                    )
                )
            )

            add(message(Component.translatable(SeasonalTranslations.DIALOG_CALENDAR_ACTIVE, NamedTextColor.GOLD)))
            val active = SeasonalCalendar.active(today)
            active.forEach { occurrence ->
                add(message(activeLine(occurrence, today)))
                add(message(Component.translatable(descriptionKey(occurrence.event), NamedTextColor.GRAY)))
            }
            if (moonNight?.date == today) {
                add(message(moonLine(moonNight, today)))
            }
            if (active.isEmpty() && moonNight?.date != today) {
                add(message(Component.translatable(SeasonalTranslations.DIALOG_CALENDAR_NONE, NamedTextColor.DARK_GRAY)))
            }

            add(message(Component.translatable(SeasonalTranslations.DIALOG_CALENDAR_UPCOMING, NamedTextColor.GOLD)))
            val upcoming = SeasonalCalendar.upcoming(today).map { it.start to message(upcomingLine(it, today)) } +
                listOfNotNull(moonNight?.takeIf { it.date != today }?.let { it.date to message(moonLine(it, today)) })
            upcoming.sortedBy { it.first }.forEach { add(it.second) }

            SnowSculptureContest.runningFestival(today)?.let {
                val votes = SnowSculptureContest.votesOf(player.ownedIsland())
                add(message(contestStatus(votes)))
            }
        }

        val buttons = listOf(
            button(CONTEST_TITLE) { clicker -> clicker.showDialog(contest(clicker)) },
        )

        return Dialog.create { builder ->
            builder.empty()
                .base(DialogBase.builder(TITLE).pause(false).body(body).build())
                .type(
                    DialogType.multiAction(buttons)
                        .exitAction(button(Component.translatable("gui.done")) { it.closeDialog() })
                        .columns(1)
                        .build()
                )
        }
    }

    /** The snow sculpture contest: entering one's island, and the islands to visit (or the last results). */
    suspend fun contest(player: Player): Dialog {
        val festival = SnowSculptureContest.runningFestival()
        val ownIsland = player.ownedIsland()
        val year = festival?.year ?: SeasonalEvent.SNOW_FESTIVAL.lastOccurrenceBefore(LocalDate.now()).year
        val standings = SnowSculptureContest.standings(year)
        val ownVotes = if (festival != null) SnowSculptureContest.votesOf(ownIsland) else null

        val body = buildList {
            add(message(Component.translatable(SeasonalTranslations.DIALOG_SNOW_CONTEST_DESCRIPTION, NamedTextColor.GRAY)))
            if (festival != null) {
                add(
                    message(
                        Component.translatable(SeasonalTranslations.DIALOG_SNOW_CONTEST_PERIOD, NamedTextColor.GRAY, date(festival.end))
                    )
                )
                add(message(contestStatus(ownVotes)))
            } else {
                add(
                    message(
                        Component.translatable(
                            SeasonalTranslations.DIALOG_SNOW_CONTEST_CLOSED,
                            NamedTextColor.GRAY,
                            Component.text(year),
                            date(SeasonalEvent.SNOW_FESTIVAL.nextOccurrenceAfter(LocalDate.now()).start),
                        )
                    )
                )
            }
            if (standings.isEmpty()) {
                add(message(Component.translatable(SeasonalTranslations.DIALOG_SNOW_CONTEST_EMPTY, NamedTextColor.DARK_GRAY)))
            }
        }

        val canTravel = ownIsland.isEnabled(IslandFeature.VISIT_OTHER_ISLANDS)
        val buttons = buildList {
            if (festival != null && ownVotes == null) {
                add(
                    button(Component.translatable(SeasonalTranslations.DIALOG_SNOW_CONTEST_ENTER, SnowSculptureContest.COLOR)) { clicker ->
                        clicker.closeDialog()
                        plugin.launch { enter(clicker) }
                    }
                )
            }
            standings.forEach { standing ->
                val label = Component.text()
                    .append(SnowSculptureContest.rankLine(standing))
                    .appendSpace()
                    .append(IslandInfoDialog.level(standing.island))
                    .build()
                add(
                    button(label) { clicker ->
                        when {
                            standing.island.owner == clicker.uniqueId -> clicker.sendMessage(
                                Component.translatable(SeasonalTranslations.SNOW_CONTEST_OWN_ISLAND, NamedTextColor.GRAY)
                            )
                            !canTravel -> clicker.sendMessage(
                                Component.translatable(
                                    SeasonalTranslations.SNOW_CONTEST_TRAVEL_LOCKED,
                                    NamedTextColor.RED,
                                    Component.translatable(IslandTranslations.ISLAND_FEATURE_VISIT_OTHER_ISLANDS),
                                )
                            )
                            else -> {
                                clicker.closeDialog()
                                plugin.launch { clicker.teleport(standing.island) }
                            }
                        }
                    }
                )
            }
        }

        return Dialog.create { builder ->
            builder.empty()
                .base(DialogBase.builder(CONTEST_TITLE).pause(false).body(body).build())
                .type(
                    DialogType.multiAction(buttons)
                        .exitAction(button(Component.translatable("gui.back")) { clicker -> clicker.showDialog(create(clicker)) })
                        .columns(1)
                        .build()
                )
        }
    }

    /** Enters the player's own island in the running contest and tells them how it went. */
    suspend fun enter(player: Player) {
        val result = SnowSculptureContest.enter(player.ownedIsland())
        val key = when (result) {
            SnowSculptureContest.EnterResult.ENTERED -> SeasonalTranslations.SNOW_CONTEST_ENTERED
            SnowSculptureContest.EnterResult.ALREADY_ENTERED -> SeasonalTranslations.SNOW_CONTEST_ALREADY_ENTERED
            SnowSculptureContest.EnterResult.NOT_RUNNING -> SeasonalTranslations.SNOW_CONTEST_NOT_RUNNING
            SnowSculptureContest.EnterResult.TEST_ISLAND -> SeasonalTranslations.SNOW_CONTEST_TEST_ISLAND
        }
        val color = if (result == SnowSculptureContest.EnterResult.ENTERED) SnowSculptureContest.COLOR else NamedTextColor.GRAY
        player.sendMessage(Component.translatable(key, color))
    }

    private fun activeLine(occurrence: SeasonalEvent.Occurrence, today: LocalDate): Component = Component.text()
        .append(Component.text(" ${iconOf(occurrence.event)} ", colorOf(occurrence.event)))
        .append(Component.translatable(occurrence.event.translationKey, NamedTextColor.WHITE))
        .appendSpace()
        .append(
            Component.translatable(
                SeasonalTranslations.DIALOG_CALENDAR_UNTIL,
                NamedTextColor.GRAY,
                date(occurrence.end),
                Component.text(occurrence.daysLeft(today), NamedTextColor.WHITE),
            )
        )
        .build()

    private fun upcomingLine(occurrence: SeasonalEvent.Occurrence, today: LocalDate): Component = Component.text()
        .append(Component.text(" ${iconOf(occurrence.event)} ", colorOf(occurrence.event)))
        .append(Component.translatable(occurrence.event.translationKey, NamedTextColor.WHITE))
        .appendSpace()
        .append(
            Component.translatable(
                SeasonalTranslations.DIALOG_CALENDAR_FROM,
                NamedTextColor.GRAY,
                date(occurrence.start),
                Component.text(occurrence.daysUntilStart(today), NamedTextColor.WHITE),
            )
        )
        .build()

    private fun moonLine(night: MoonCalendar.FullMoonNight, today: LocalDate): Component = Component.text()
        .append(Component.text(" ☽ ", MOON_COLOR))
        .append(
            Component.translatable(
                if (night.harvestMoon) SeasonalTranslations.DIALOG_CALENDAR_HARVEST_MOON else SeasonalTranslations.DIALOG_CALENDAR_MOON,
                NamedTextColor.WHITE,
            )
        )
        .appendSpace()
        .append(
            if (night.date == today) {
                Component.translatable(SeasonalTranslations.DIALOG_CALENDAR_TONIGHT, NamedTextColor.GRAY)
            } else {
                Component.translatable(
                    SeasonalTranslations.DIALOG_CALENDAR_NIGHT_OF,
                    NamedTextColor.GRAY,
                    date(night.date),
                    Component.text(ChronoUnit.DAYS.between(today, night.date), NamedTextColor.WHITE),
                )
            }
        )
        .build()

    private fun contestStatus(votes: Int?): Component = if (votes == null) {
        Component.translatable(SeasonalTranslations.DIALOG_SNOW_CONTEST_NOT_ENTERED, NamedTextColor.GRAY)
    } else {
        Component.translatable(SeasonalTranslations.DIALOG_SNOW_CONTEST_ENTERED, SnowSculptureContest.COLOR, SnowSculptureContest.votesText(votes))
    }

    private fun descriptionKey(event: SeasonalEvent): String = event.translationKey + ".description"

    private fun iconOf(event: SeasonalEvent): String = when (event) {
        SeasonalEvent.SNOW_FESTIVAL -> "❄"
        SeasonalEvent.NEW_YEARS_EVE -> "✦"
        SeasonalEvent.FIRST_SUNRISE -> "☀"
    }

    private fun colorOf(event: SeasonalEvent): TextColor = when (event) {
        SeasonalEvent.SNOW_FESTIVAL -> SnowSculptureContest.COLOR
        SeasonalEvent.NEW_YEARS_EVE -> NewYear.COLOR
        SeasonalEvent.FIRST_SUNRISE -> NewYear.SUNRISE_COLOR
    }

    private fun date(date: LocalDate): Component = SeasonalTranslations.date(date)

    private fun message(component: Component): DialogBody = DialogBody.plainMessage(component, BODY_WIDTH)

    /** A button that runs [action] for the player who clicked it. */
    private fun button(label: Component, action: suspend (Player) -> Unit): ActionButton = ActionButton.builder(label)
        .action(
            DialogAction.customClick(
                { _, audience ->
                    val player = audience as? Player ?: return@customClick
                    plugin.launch { action(player) }
                },
                ClickCallback.Options.builder()
                    .uses(ClickCallback.UNLIMITED_USES)
                    .build()
            )
        )
        .width(BUTTON_WIDTH)
        .build()

    private val MOON_COLOR: TextColor = TextColor.color(0xF5E6A8)
}
