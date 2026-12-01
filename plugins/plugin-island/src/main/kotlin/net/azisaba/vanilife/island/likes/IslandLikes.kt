package net.azisaba.vanilife.island.likes

import com.github.shynixn.mccoroutine.folia.launch
import com.mojang.brigadier.Command
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.gathering.IslandGatherings
import net.azisaba.vanilife.island.leveling.score.ScoreSource
import net.azisaba.vanilife.island.seasonal.SeasonalTranslations
import net.azisaba.vanilife.island.seasonal.SnowSculptureContest
import net.azisaba.vanilife.island.testing.TestIslands
import net.kyori.adventure.key.Key
import net.kyori.adventure.nbt.api.BinaryTagHolder
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin

/**
 * Likes: a visitor can like the island they are on once a day, from the chat link shown on arrival or with
 * `/like`. A like gives the owner score ([ScoreSource.ReceiveLike]) and ranks the island higher in the travel list.
 */
internal object IslandLikes {
    /** Custom click identifier of the chat link. A fixed id keeps old links working, unlike a click callback. */
    val LIKE_KEY: Key = Key.key(Vanilife.NAMESPACE, "island/like")

    private val EMPTY_PAYLOAD: BinaryTagHolder = BinaryTagHolder.binaryTagHolder("{}")

    /** Likes the island [player] is standing on, if it is someone else's and they have not liked it today. */
    suspend fun like(player: Player) {
        val island = IslandPlayerMap.lookup(player.uniqueId)
        if (island == null || island.owner == player.uniqueId || TestIslands.isTest(island.position)) {
            player.sendMessage(Component.translatable(IslandTranslations.ISLAND_LIKE_NOT_VISITING, NamedTextColor.RED))
            return
        }
        if (!island.like(player.uniqueId)) {
            player.sendMessage(Component.translatable(IslandTranslations.ISLAND_LIKE_ALREADY, NamedTextColor.GRAY))
            return
        }

        ScoreSource.byLevel(island.level)
            .filterIsInstance<ScoreSource.ReceiveLike>()
            .forEach { source -> island.updateScore(source, IslandGatherings.scoreMultiplier(island.position)) }
        val contestVotes = SnowSculptureContest.vote(island)

        player.playSound(Sound.sound(SoundEventKeys.ENTITY_EXPERIENCE_ORB_PICKUP, Sound.Source.PLAYER, 0.5f, 1.4f))
        player.sendMessage(Component.translatable(IslandTranslations.ISLAND_LIKE_SENT, NamedTextColor.LIGHT_PURPLE, island.displayName))
        if (contestVotes != null) {
            player.sendMessage(
                Component.translatable(
                    SeasonalTranslations.SNOW_CONTEST_VOTED,
                    SnowSculptureContest.COLOR,
                    SnowSculptureContest.votesText(contestVotes),
                )
            )
        }
        Bukkit.getPlayer(island.owner)?.let { owner ->
            owner.playSound(Sound.sound(SoundEventKeys.ENTITY_EXPERIENCE_ORB_PICKUP, Sound.Source.PLAYER, 0.5f, 1.4f))
            owner.sendMessage(
                Component.translatable(
                    IslandTranslations.ISLAND_LIKE_RECEIVED,
                    NamedTextColor.LIGHT_PURPLE,
                    Component.text(player.name, NamedTextColor.WHITE),
                    likes(island.likes),
                )
            )
        }
    }

    /** Invites a visitor who has not liked [island] today to like it. */
    suspend fun invite(player: Player, island: Island) {
        if (player.uniqueId == island.owner || TestIslands.isTest(island.position) || island.hasLiked(player.uniqueId)) return

        player.sendMessage(
            Component.translatable(
                IslandTranslations.ISLAND_LIKE_INVITE,
                NamedTextColor.GRAY,
                island.displayName,
                Component.translatable(IslandTranslations.ISLAND_LIKE_LINK, NamedTextColor.LIGHT_PURPLE)
                    .clickEvent(ClickEvent.custom(LIKE_KEY, EMPTY_PAYLOAD))
                    .hoverEvent(HoverEvent.showText(Component.translatable(IslandTranslations.ISLAND_LIKE_LINK_HOVER))),
            )
        )
    }

    /** `/like`: likes the island the player is visiting. */
    fun command(plugin: Plugin): LiteralCommandNode<CommandSourceStack> = Commands.literal("like")
        .requires { it.sender is Player }
        .executes { context ->
            val player = context.source.sender as Player
            plugin.launch { like(player) }
            Command.SINGLE_SUCCESS
        }
        .build()

    /** A like count, e.g. "♥12". */
    fun likes(likes: Int): Component = Component.text("♥$likes", NamedTextColor.LIGHT_PURPLE)
}
