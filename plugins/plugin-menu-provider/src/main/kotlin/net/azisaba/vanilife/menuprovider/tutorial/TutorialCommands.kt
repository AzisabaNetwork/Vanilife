package net.azisaba.vanilife.menuprovider.tutorial

import com.mojang.brigadier.Command
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.azisaba.vanilife.menuprovider.tutorial.dialog.GuideDialogs
import org.bukkit.entity.Player

internal object TutorialCommands {
    /** `/tutorial`: opens the tutorial overview (start, continue, restart or skip). */
    fun tutorial(manager: TutorialManager): LiteralCommandNode<CommandSourceStack> = Commands.literal("tutorial")
        .requires { it.executor is Player }
        .executes { ctx ->
            (ctx.source.executor as? Player)?.let(manager::openStatus)
            Command.SINGLE_SUCCESS
        }
        .build()

    /** `/guide`: opens the guidebook. */
    fun guide(): LiteralCommandNode<CommandSourceStack> = Commands.literal("guide")
        .requires { it.executor is Player }
        .executes { ctx ->
            ctx.source.executor?.let(GuideDialogs::showGuide)
            Command.SINGLE_SUCCESS
        }
        .build()
}
