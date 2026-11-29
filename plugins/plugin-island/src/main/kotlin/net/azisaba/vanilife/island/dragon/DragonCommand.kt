package net.azisaba.vanilife.island.dragon

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.LongArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.ArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.util.logging.Level

/**
 * `/island dragon <grant|revoke|status|setcolor|redeem-legacy>` from PR #7.
 *
 * Island ids are the numeric island positions shown by `status`. Players may omit the id to target their own
 * island; targeting another island requires the matching admin permission.
 */
internal class DragonCommand(
    private val plugin: Plugin,
    private val cacheMap: IslandCacheMap,
    private val service: DragonService,
) {
    fun create(): LiteralCommandNode<CommandSourceStack> = Commands.literal("island")
        .then(
            Commands.literal("dragon")
                .then(
                    Commands.literal("grant")
                        .requires { it.sender.hasPermission(PERMISSION_GRANT) }
                        .then(islandIdArgument().executes { run(it) { sender -> grant(sender, islandOf(it)) } })
                )
                .then(
                    Commands.literal("revoke")
                        .requires { it.sender.hasPermission(PERMISSION_REVOKE) }
                        .then(islandIdArgument().executes { run(it) { sender -> revoke(sender, islandOf(it)) } })
                )
                .then(
                    Commands.literal("status")
                        .requires { it.sender.hasPermission(PERMISSION_USE) || it.sender.hasPermission(PERMISSION_STATUS) }
                        .executes { run(it) { sender -> status(sender, ownIsland(sender)) } }
                        .then(
                            islandIdArgument()
                                .requires { it.sender.hasPermission(PERMISSION_STATUS) }
                                .executes { run(it) { sender -> status(sender, islandOf(it)) } }
                        )
                )
                .then(
                    Commands.literal("setcolor")
                        .requires { it.sender.hasPermission(PERMISSION_USE) }
                        .withColorFields { ctx -> ownIsland(ctx.source.sender) }
                        .then(
                            islandIdArgument()
                                .requires { it.sender.hasPermission(PERMISSION_GRANT) }
                                .withColorFields { ctx -> islandOf(ctx) }
                        )
                )
                .then(
                    Commands.literal("redeem-legacy")
                        .requires { it.sender.hasPermission(PERMISSION_REDEEM) }
                        .executes { run(it) { sender -> redeem(sender, ownIsland(sender)) } }
                        .then(
                            islandIdArgument()
                                .requires { it.sender.hasPermission(PERMISSION_GRANT) }
                                .executes { run(it) { sender -> redeem(sender, islandOf(it)) } }
                        )
                )
        )
        .build()

    private fun islandIdArgument() = Commands.argument(ISLAND_ID, LongArgumentType.longArg())

    /** Adds `air <preset>` and `water <preset>` below this node. */
    private fun <T : ArgumentBuilder<CommandSourceStack, T>> T.withColorFields(
        target: (CommandContext<CommandSourceStack>) -> (suspend () -> Island?),
    ): T {
        for (field in DragonService.Field.entries) {
            then(
                Commands.literal(field.name.lowercase())
                    .then(
                        Commands.argument(PRESET, StringArgumentType.word())
                            .suggests { _, builder ->
                                service.presets.keys
                                    .filter { it.startsWith(builder.remainingLowerCase) }
                                    .forEach(builder::suggest)
                                builder.buildFuture()
                            }
                            .executes { ctx ->
                                val preset = StringArgumentType.getString(ctx, PRESET)
                                run(ctx) { sender -> setColor(sender, target(ctx), field, preset) }
                            }
                    )
            )
        }
        return this
    }

    private fun islandOf(ctx: CommandContext<CommandSourceStack>): suspend () -> Island? = {
        cacheMap.lookup(IslandPosition.fromLong(LongArgumentType.getLong(ctx, ISLAND_ID)))
    }

    private fun ownIsland(sender: CommandSender): suspend () -> Island? = {
        (sender as? Player)?.let { cacheMap.lookup(it.uniqueId) }
    }

    /** Runs a command body in a coroutine (database access) and reports failures to the sender. */
    private fun run(ctx: CommandContext<CommandSourceStack>, body: suspend (CommandSender) -> Unit): Int {
        val sender = ctx.source.sender
        plugin.launch {
            try {
                body(sender)
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "[Dragon] Command failed", e)
                sender.sendMessage(Component.text(e.message ?: e.javaClass.simpleName, NamedTextColor.RED))
            }
        }
        return Command.SINGLE_SUCCESS
    }

    private suspend fun grant(sender: CommandSender, island: suspend () -> Island?) {
        val target = island() ?: return notFound(sender)
        if (service.install(target, actor = sender.name)) {
            sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_GRANTED, NamedTextColor.GREEN, Component.text(service.islandId(target))))
        } else {
            sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_ALREADY_INSTALLED, NamedTextColor.YELLOW))
        }
    }

    private suspend fun revoke(sender: CommandSender, island: suspend () -> Island?) {
        val target = island() ?: return notFound(sender)
        if (service.revoke(target, reason = "admin_revoke", actor = sender.name)) {
            sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_REVOKED, NamedTextColor.GREEN, Component.text(service.islandId(target))))
        } else {
            sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_NOT_INSTALLED, NamedTextColor.YELLOW))
        }
    }

    private suspend fun status(sender: CommandSender, island: suspend () -> Island?) {
        val target = island() ?: return notFound(sender)
        val none = Component.translatable(DragonTranslations.COMMAND_NONE)
        fun value(text: String?): Component = text?.let(Component::text) ?: none
        fun flag(value: Boolean): Component = Component.translatable(if (value) "options.on" else "options.off")

        sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_STATUS, NamedTextColor.GOLD, Component.text(service.islandId(target))))
        sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_STATUS_INSTALLED, NamedTextColor.GRAY, flag(target.dragonInstalled)))
        sender.sendMessage(
            Component.translatable(
                DragonTranslations.COMMAND_STATUS_PRESETS,
                NamedTextColor.GRAY,
                value(target.dragonPresetAir),
                value(target.dragonPresetWater),
            )
        )
        sender.sendMessage(
            Component.translatable(
                DragonTranslations.COMMAND_STATUS_LEGACY,
                NamedTextColor.GRAY,
                flag(target.dragonLegacyExists),
                Component.text(target.dragonLegacyBoostCredit),
                value(target.dragonLegacyLastPresetAir),
            )
        )
    }

    private suspend fun setColor(sender: CommandSender, island: suspend () -> Island?, field: DragonService.Field, preset: String) {
        val target = island() ?: return notFound(sender)
        if (!target.dragonInstalled) {
            sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_NOT_INSTALLED, NamedTextColor.YELLOW))
            return
        }
        if (preset !in service.presets) {
            sender.sendMessage(
                Component.translatable(DragonTranslations.COMMAND_UNKNOWN_PRESET, NamedTextColor.RED, Component.text(service.presets.keys.joinToString(", ")))
            )
            return
        }
        service.setPreset(target, field, preset, changedBy = (sender as? Player)?.uniqueId ?: target.owner)
        sender.sendMessage(
            Component.translatable(DragonTranslations.COMMAND_COLOR_SET, NamedTextColor.GREEN, Component.translatable(field.translationKey), Component.text(preset))
        )
    }

    private suspend fun redeem(sender: CommandSender, island: suspend () -> Island?) {
        val target = island() ?: return notFound(sender)
        if (!service.redeemLegacy(target, sender as? Player)) {
            sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_NO_LEGACY, NamedTextColor.YELLOW))
        }
    }

    private fun notFound(sender: CommandSender) {
        sender.sendMessage(Component.translatable(DragonTranslations.COMMAND_ISLAND_NOT_FOUND, NamedTextColor.RED))
    }

    companion object {
        const val PERMISSION_GRANT: String = "vanilife.dragon.admin.grant"
        const val PERMISSION_REVOKE: String = "vanilife.dragon.admin.revoke"
        const val PERMISSION_STATUS: String = "vanilife.dragon.admin.status"
        const val PERMISSION_USE: String = "vanilife.dragon.use"
        const val PERMISSION_REDEEM: String = "vanilife.dragon.redeem"

        private const val ISLAND_ID: String = "islandId"
        private const val PRESET: String = "preset"
    }
}
