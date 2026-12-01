package net.azisaba.vanilife.island.boost

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.LongArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.azisaba.vanilife.island.IslandTranslations
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.command.CommandSender
import org.bukkit.plugin.Plugin
import java.time.Duration
import java.util.logging.Level

/**
 * `/boost`: shows the current drop rate and the running boosts to everyone.
 *
 * For the console (permission [PERMISSION_ADMIN]), e.g. as commands Tebex runs for a purchase:
 * - `/boost give <player> <minutes> <percent> [count]` gives the player drop boost scrolls ([DropBoostScroll])
 * - `/boost start <minutes> <percent>` starts a boost right away
 */
internal class DropBoostCommand(
    private val plugin: Plugin,
    private val service: DropBoostService,
) {
    fun create(): LiteralCommandNode<CommandSourceStack> = Commands.literal("boost")
        .executes { context ->
            showStatus(context.source.sender)
            Command.SINGLE_SUCCESS
        }
        .then(
            Commands.literal("give")
                .requires { it.sender.hasPermission(PERMISSION_ADMIN) }
                .then(
                    Commands.argument(PLAYER, StringArgumentType.word())
                        .then(
                            Commands.argument(MINUTES, LongArgumentType.longArg(1))
                                .then(
                                    Commands.argument(PERCENT, IntegerArgumentType.integer(1))
                                        .executes { give(it, count = 1) }
                                        .then(
                                            Commands.argument(COUNT, IntegerArgumentType.integer(1, MAX_COUNT))
                                                .executes { give(it, IntegerArgumentType.getInteger(it, COUNT)) }
                                        )
                                )
                        )
                )
        )
        .then(
            Commands.literal("start")
                .requires { it.sender.hasPermission(PERMISSION_ADMIN) }
                .then(
                    Commands.argument(MINUTES, LongArgumentType.longArg(1))
                        .then(Commands.argument(PERCENT, IntegerArgumentType.integer(1)).executes(::start))
                )
        )
        .build()

    private fun give(context: CommandContext<CommandSourceStack>, count: Int): Int {
        val sender = context.source.sender
        val name = StringArgumentType.getString(context, PLAYER)
        val minutes = LongArgumentType.getLong(context, MINUTES)
        val percent = IntegerArgumentType.getInteger(context, PERCENT)
        val player = plugin.server.getPlayerExact(name)
        if (player == null) {
            sender.sendMessage(Component.text("$name is not online", NamedTextColor.RED))
            return 0
        }

        player.scheduler.run(
            plugin,
            {
                repeat(count) {
                    val scroll = DropBoostScroll.create(player.uniqueId, player.name, minutes, percent)
                    player.inventory.addItem(scroll).values.forEach { player.world.dropItem(player.location, it) }
                }
                player.sendMessage(Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_RECEIVED, DropBoostService.COLOR, Component.text(count)))
            },
            null,
        )
        sender.sendMessage(Component.text("Gave $count drop boost scroll(s) of +$percent% for $minutes min to ${player.name}", NamedTextColor.GREEN))
        return Command.SINGLE_SUCCESS
    }

    private fun start(context: CommandContext<CommandSourceStack>): Int {
        val sender = context.source.sender
        val minutes = LongArgumentType.getLong(context, MINUTES)
        val percent = IntegerArgumentType.getInteger(context, PERCENT)
        plugin.launch {
            try {
                when (val result = service.activate(percent, minutes, activatedBy = null, scrollId = null)) {
                    is DropBoostService.Result.Activated ->
                        sender.sendMessage(Component.text("Started a +$percent% drop boost for $minutes min", NamedTextColor.GREEN))
                    is DropBoostService.Result.OverCap ->
                        sender.sendMessage(Component.text("The total boost would exceed +${result.maxPercent}%", NamedTextColor.RED))
                    is DropBoostService.Result.AlreadyUsed -> Unit
                }
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "Failed to start a drop boost from the command", e)
                sender.sendMessage(Component.text("Failed to start the boost; see the server log", NamedTextColor.RED))
            }
        }
        return Command.SINGLE_SUCCESS
    }

    private fun showStatus(sender: CommandSender) {
        val now = System.currentTimeMillis()
        val boosts = service.activeBoosts(now)
        val message = Component.text()
        if (boosts.isEmpty()) {
            message.append(Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_STATUS_NONE, DropBoostService.COLOR))
        } else {
            message.append(
                Component.translatable(
                    IslandTranslations.ISLAND_DROP_BOOST_STATUS,
                    DropBoostService.COLOR,
                    DropBoostService.multiplier(DropBoost.totalPercent(boosts, now)),
                )
            )
            boosts.sortedBy { it.endsAtMillis }.forEach { boost ->
                message.appendNewline().append(
                    Component.translatable(
                        IslandTranslations.ISLAND_DROP_BOOST_ENTRY,
                        NamedTextColor.GRAY,
                        Component.text("+${boost.percent}%", NamedTextColor.WHITE),
                        DropBoostService.formatDuration(Duration.ofMillis(boost.endsAtMillis - now)),
                    )
                )
                boost.activatedBy?.let { message.append(Component.text(" ($it)", NamedTextColor.GRAY)) }
            }
        }
        message.appendNewline().append(Component.translatable(IslandTranslations.ISLAND_DROP_BOOST_DESCRIPTION, NamedTextColor.GRAY))
        sender.sendMessage(message.build())
    }

    companion object {
        const val PERMISSION_ADMIN: String = "vanilife.boost.admin"

        private const val PLAYER: String = "player"
        private const val MINUTES: String = "minutes"
        private const val PERCENT: String = "percent"
        private const val COUNT: String = "count"
        private const val MAX_COUNT: Int = 64
    }
}
