package net.azisaba.vanilife.island.dialog

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.ReloadableConfiguration
import net.azisaba.vanilife.island.Configuration
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandFeature
import net.azisaba.vanilife.island.IslandFonts
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.likes.IslandLikes
import net.azisaba.vanilife.island.taketori.FiveTreasures
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.math.floor
import kotlin.time.Duration

/**
 * Shows an island's progress: its level and stars, how much score the next level (or star) needs, the next feature
 * to unlock and its visitors. Built each time it is opened, so it always shows the current values.
 */
object IslandInfoDialog : KoinComponent {
    private const val BODY_WIDTH: Int = 300
    private const val BAR_LENGTH: Int = 20

    val TITLE: Component = Component.text()
        .append(
            Component.text(IslandFonts.IslandIcons.ISLAND_INFO, NamedTextColor.WHITE)
                .shadowColor(ShadowColor.none())
                .font(IslandFonts.ISLAND_ICONS)
        )
        .appendSpace()
        .append(Component.translatable(IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO))
        .build()

    private val config: ReloadableConfiguration<Configuration> by inject()

    suspend fun create(island: Island): Dialog {
        val leveling = config.value().leveling
        val body = buildList {
            add(message(island.displayName))
            add(message(Component.translatable(IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_LEVEL, NamedTextColor.GRAY, level(island))))

            if (island.level < Island.MAX_LEVEL) {
                val nextLevel = island.level + 1
                val requirement = leveling.levelUpRequirements.requirementAt(nextLevel)
                add(
                    message(
                        Component.translatable(
                            IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_NEXT_LEVEL,
                            NamedTextColor.GRAY,
                            Component.text(nextLevel, NamedTextColor.WHITE),
                            progress(island.score, requirement.minScore),
                        )
                    )
                )
                if (requirement.minVisitors > 0) {
                    add(
                        message(
                            Component.translatable(
                                IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_REQUIRED_VISITORS,
                                NamedTextColor.GRAY,
                                count(island.visitors().size.toDouble(), requirement.minVisitors.toDouble()),
                            )
                        )
                    )
                }
                if (requirement.minTotalStayTime > Duration.ZERO) {
                    val stayTime = island.totalStayTime()
                    add(
                        message(
                            Component.translatable(
                                IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_REQUIRED_STAY_TIME,
                                NamedTextColor.GRAY,
                                Component.text()
                                    .append(duration(stayTime, if (stayTime >= requirement.minTotalStayTime) NamedTextColor.GREEN else NamedTextColor.WHITE))
                                    .append(Component.text(" / ", NamedTextColor.GRAY))
                                    .append(duration(requirement.minTotalStayTime, NamedTextColor.WHITE))
                                    .build(),
                            )
                        )
                    )
                }
                IslandFeature.entries.firstOrNull { it.requiredLevel > island.level }?.let { feature ->
                    add(
                        message(
                            Component.translatable(
                                IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_NEXT_FEATURE,
                                NamedTextColor.GRAY,
                                Component.translatable(feature, NamedTextColor.YELLOW),
                                Component.text(feature.requiredLevel, NamedTextColor.WHITE),
                            )
                        )
                    )
                }
            } else {
                add(
                    message(
                        Component.translatable(
                            IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_NEXT_STAR,
                            NamedTextColor.GRAY,
                            stars(island.stars + 1),
                            progress(island.score, leveling.stars.scorePerStar),
                        )
                    )
                )
                add(message(Component.translatable(IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_STARS_HINT, NamedTextColor.GOLD)))
            }

            add(
                message(
                    Component.text()
                        .append(
                            Component.translatable(
                                IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_VISITORS,
                                NamedTextColor.GRAY,
                                Component.text(island.visitors().size, NamedTextColor.WHITE),
                            )
                        )
                        .appendNewline()
                        .append(
                            Component.translatable(
                                IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_LIKES,
                                NamedTextColor.GRAY,
                                IslandLikes.likes(island.likes),
                            )
                        )
                        .appendNewline()
                        .append(
                            Component.translatable(
                                IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_STAY_TIME,
                                NamedTextColor.GRAY,
                                duration(island.totalStayTime(), NamedTextColor.WHITE),
                            )
                        )
                        .build()
                )
            )
            if (island.fiveTreasures) {
                add(message(Component.translatable(IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_FIVE_TREASURES, FiveTreasures.COLOR)))
            }
            add(message(Component.translatable(IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_SCORE_HINT, NamedTextColor.GRAY)))
        }

        return Dialog.create { builder ->
            builder.empty()
                .base(
                    DialogBase.builder(TITLE)
                        .pause(false)
                        .body(body)
                        .build()
                )
                .type(DialogType.notice())
        }
    }

    /** The island's level with its level icon, followed by its stars and the five-treasures mark once it has them. */
    fun level(island: Island): Component = Component.text()
        .color(NamedTextColor.WHITE)
        .append(
            Component.text(IslandFonts.LevelIcons.levelOf(island.level))
                .font(IslandFonts.LEVEL_ICONS)
                .shadowColor(ShadowColor.none())
        )
        .append(Component.text(island.level))
        .also { builder ->
            if (island.stars > 0) {
                builder.appendSpace().append(stars(island.stars))
            }
            if (island.fiveTreasures) {
                builder.appendSpace().append(Component.text("✦", FiveTreasures.COLOR))
            }
        }
        .build()

    /** A star count, e.g. "★3". */
    fun stars(stars: Int): Component = Component.text()
        .append(
            Component.text(IslandFonts.IslandIcons.STAR, NamedTextColor.WHITE)
                .font(IslandFonts.ISLAND_ICONS)
                .shadowColor(ShadowColor.none())
        )
        .append(Component.text(stars, NamedTextColor.GOLD))
        .build()

    private fun message(component: Component): DialogBody = DialogBody.plainMessage(component, BODY_WIDTH)

    /** "■■■□□□ 1,234 / 3,000" */
    private fun progress(current: Double, required: Double): Component {
        val ratio = if (required <= 0) 1.0 else (current / required).coerceIn(0.0, 1.0)
        val filled = floor(ratio * BAR_LENGTH).toInt()
        return Component.text()
            .appendNewline()
            .append(Component.text("■".repeat(filled), NamedTextColor.GREEN))
            .append(Component.text("■".repeat(BAR_LENGTH - filled), NamedTextColor.DARK_GRAY))
            .appendSpace()
            .append(count(current, required))
            .build()
    }

    private fun count(current: Double, required: Double): Component = Component.text()
        .append(Component.text(format(current), if (current >= required) NamedTextColor.GREEN else NamedTextColor.WHITE))
        .append(Component.text(" / ", NamedTextColor.GRAY))
        .append(Component.text(format(required), NamedTextColor.WHITE))
        .build()

    private fun format(value: Double): String = "%,d".format(floor(value).toLong())

    private fun duration(duration: Duration, color: NamedTextColor): Component = Component.translatable(
        IslandTranslations.DIALOG_VANILIFE_ISLAND_INFO_DURATION,
        color,
        Component.text(duration.inWholeHours),
        Component.text(duration.inWholeMinutes % 60),
    )
}
