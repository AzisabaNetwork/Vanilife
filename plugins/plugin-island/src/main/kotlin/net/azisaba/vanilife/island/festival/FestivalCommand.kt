package net.azisaba.vanilife.island.festival

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.LongArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.IslandTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.command.CommandSender
import org.bukkit.plugin.Plugin
import java.util.logging.Level

/**
 * `/festival` (alias `/matsuri`): shows the support gauge, the festival and recent supporters to everyone.
 *
 * `/festival donate <amount> <name> [id]` records a donation; it is meant for the console, e.g. as the command
 * Tebex runs for a purchase (`festival donate 500 {username}`) or over RCON. `-` as the name keeps the supporter
 * anonymous. With an id, the same id is only counted once.
 */
internal class FestivalCommand(
    private val plugin: Plugin,
    private val festival: IslandFestival,
    private val config: ConfigurationHolder<FestivalConfiguration>,
) {
    fun create(): LiteralCommandNode<CommandSourceStack> = Commands.literal("festival")
        .executes { context ->
            show(context.source.sender)
            Command.SINGLE_SUCCESS
        }
        .then(
            Commands.literal("donate")
                .requires { it.sender.hasPermission(PERMISSION_DONATE) }
                .then(
                    Commands.argument(AMOUNT, LongArgumentType.longArg(1))
                        .then(
                            Commands.argument(NAME, StringArgumentType.string())
                                .executes { donate(it, externalId = null) }
                                .then(
                                    Commands.argument(ID, StringArgumentType.word())
                                        .executes { donate(it, StringArgumentType.getString(it, ID)) }
                                )
                        )
                )
        )
        .build()

    private fun donate(context: CommandContext<CommandSourceStack>, externalId: String?): Int {
        val sender = context.source.sender
        val donation = FestivalDonation(
            source = FestivalDonation.SOURCE_COMMAND,
            externalId = externalId?.take(MAX_ID_LENGTH),
            supporterName = FestivalDonation.sanitizeName(StringArgumentType.getString(context, NAME)),
            amount = LongArgumentType.getLong(context, AMOUNT),
        )
        plugin.launch {
            try {
                if (festival.donate(donation)) {
                    val gauge = festival.gauge()
                    sender.sendMessage(
                        Component.text(
                            "Recorded ${donation.amount} from ${donation.supporterName ?: "an anonymous supporter"}. " +
                                "Gauge: ${gauge.progress}/${config.value().goal}, festivals so far: ${gauge.festivals}",
                            NamedTextColor.GREEN,
                        )
                    )
                } else {
                    sender.sendMessage(Component.text("Donation $externalId was already recorded", NamedTextColor.YELLOW))
                }
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "Failed to record a donation from the command", e)
                sender.sendMessage(Component.text("Failed to record the donation; see the server log", NamedTextColor.RED))
            }
        }
        return Command.SINGLE_SUCCESS
    }

    private fun show(sender: CommandSender) {
        plugin.launch {
            val settings = config.value()
            val gauge = festival.gauge()
            val supporters = try {
                festival.recentSupporters(settings.recentSupporters)
            } catch (e: Exception) {
                plugin.logger.log(Level.WARNING, "Failed to load recent supporters", e)
                emptyList()
            }

            val color = IslandFestival.COLOR
            val message = Component.text()
                .append(Component.translatable(IslandTranslations.ISLAND_FESTIVAL_INFO_TITLE, color, Component.text(gauge.festivals)))
                .appendNewline()
                .append(
                    Component.translatable(
                        IslandTranslations.ISLAND_FESTIVAL_INFO_DESCRIPTION,
                        NamedTextColor.GRAY,
                        Component.text(settings.durationHours),
                        Component.text(FestivalDonation.formatMultiplier(settings.scoreMultiplier)),
                    )
                )
                .appendNewline()
                .append(
                    Component.translatable(
                        IslandTranslations.ISLAND_FESTIVAL_INFO_GAUGE,
                        NamedTextColor.WHITE,
                        IslandFestival.gaugeBar(gauge.fraction(settings.goal)),
                    )
                )

            festival.remaining()?.let { remaining ->
                message.appendNewline().append(
                    Component.translatable(IslandTranslations.ISLAND_FESTIVAL_INFO_ACTIVE, color, IslandFestival.formatDuration(remaining))
                )
            }

            message.appendNewline()
            if (supporters.isEmpty()) {
                message.append(Component.translatable(IslandTranslations.ISLAND_FESTIVAL_INFO_NO_SUPPORTERS, NamedTextColor.GRAY))
            } else {
                message.append(
                    Component.translatable(
                        IslandTranslations.ISLAND_FESTIVAL_INFO_SUPPORTERS,
                        NamedTextColor.GRAY,
                        Component.join(
                            JoinConfiguration.separator(Component.text(", ", NamedTextColor.GRAY)),
                            supporters.map { Component.text(it, NamedTextColor.WHITE) },
                        ),
                    )
                )
            }

            if (settings.supportUrl.isNotBlank()) {
                message.appendNewline().append(
                    Component.translatable(IslandTranslations.ISLAND_FESTIVAL_INFO_LINK, color, TextDecoration.UNDERLINED)
                        .clickEvent(ClickEvent.openUrl(settings.supportUrl))
                        .hoverEvent(HoverEvent.showText(Component.translatable(IslandTranslations.ISLAND_FESTIVAL_INFO_LINK_HOVER)))
                )
            }

            sender.sendMessage(message.build())
        }
    }

    companion object {
        const val PERMISSION_DONATE: String = "vanilife.festival.donate"

        private const val AMOUNT: String = "amount"
        private const val NAME: String = "name"
        private const val ID: String = "id"
        private const val MAX_ID_LENGTH: Int = 128
    }
}
