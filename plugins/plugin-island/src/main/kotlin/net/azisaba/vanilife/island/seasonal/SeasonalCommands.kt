package net.azisaba.vanilife.island.seasonal

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin

/** `/calendar` opens the seasonal calendar; `/snowfestival` opens the snow sculpture contest (`entry` enters). */
internal object SeasonalCommands {
    fun calendar(plugin: Plugin): LiteralCommandNode<CommandSourceStack> = Commands.literal("calendar")
        .requires { it.sender is Player }
        .executes { context ->
            val player = context.source.sender as Player
            plugin.launch { player.showDialog(SeasonalCalendarDialog.create(player)) }
            Command.SINGLE_SUCCESS
        }
        .build()

    fun snowFestival(plugin: Plugin): LiteralCommandNode<CommandSourceStack> = Commands.literal("snowfestival")
        .requires { it.sender is Player }
        .executes { context ->
            val player = context.source.sender as Player
            plugin.launch { player.showDialog(SeasonalCalendarDialog.contest(player)) }
            Command.SINGLE_SUCCESS
        }
        .then(
            Commands.literal("entry").executes { context ->
                val player = context.source.sender as Player
                plugin.launch { SeasonalCalendarDialog.enter(player) }
                Command.SINGLE_SUCCESS
            }
        )
        .build()
}
