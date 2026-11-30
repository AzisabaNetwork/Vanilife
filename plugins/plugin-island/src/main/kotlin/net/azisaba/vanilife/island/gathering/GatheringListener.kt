package net.azisaba.vanilife.island.gathering

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.connection.PlayerGameConnection
import io.papermc.paper.event.player.PlayerCustomClickEvent
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import net.azisaba.vanilife.Vanilife
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.plugin.Plugin

/** Chat links and commands of [IslandGatherings], and the timer that ends gatherings. */
internal class GatheringListener(private val plugin: Plugin) : Listener, AutoCloseable {
    private val task: ScheduledTask = plugin.server.globalRegionScheduler.runAtFixedRate(
        plugin,
        { plugin.launch { IslandGatherings.expire() } },
        EXPIRE_INTERVAL_TICKS,
        EXPIRE_INTERVAL_TICKS,
    )

    override fun close() {
        task.cancel()
    }

    @EventHandler
    fun onPlayerCustomClick(event: PlayerCustomClickEvent) {
        val identifier = event.identifier
        if (identifier.namespace() != Vanilife.NAMESPACE || !identifier.value().startsWith("island/")) return
        val player = (event.commonConnection as? PlayerGameConnection)?.player ?: return
        plugin.launch { IslandGatherings.handleClick(identifier, player) }
    }

    /** `/gathering`: opens the gathering dialog. */
    fun gatheringCommand(): LiteralCommandNode<CommandSourceStack> = Commands.literal("gathering")
        .requires { it.sender is Player }
        .executes { context ->
            val player = context.source.sender as Player
            plugin.launch { player.showDialog(GatheringDialog.create(player)) }
            Command.SINGLE_SUCCESS
        }
        .build()

    /** `/meet <player>`: asks a player to bring you to the island they are on. */
    fun meetCommand(): LiteralCommandNode<CommandSourceStack> = Commands.literal("meet")
        .requires { it.sender is Player }
        .then(
            Commands.argument(TARGET, StringArgumentType.word())
                .suggests { context, builder ->
                    plugin.server.onlinePlayers
                        .map(Player::getName)
                        .filter { it != context.source.sender.name && it.startsWith(builder.remainingLowerCase, ignoreCase = true) }
                        .forEach(builder::suggest)
                    builder.buildFuture()
                }
                .executes { context ->
                    val player = context.source.sender as Player
                    val target = plugin.server.getPlayerExact(StringArgumentType.getString(context, TARGET))
                    IslandGatherings.requestMeet(player, target)
                    Command.SINGLE_SUCCESS
                }
        )
        .build()

    private companion object {
        const val EXPIRE_INTERVAL_TICKS: Long = 20L * 15
        const val TARGET: String = "player"
    }
}
