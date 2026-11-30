package net.azisaba.vanilife.island.gathering

import io.papermc.paper.registry.keys.SoundEventKeys
import kotlinx.serialization.Serializable
import net.azisaba.vanilife.ReloadableConfiguration
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.Configuration
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.ownedIsland
import net.azisaba.vanilife.island.teleport
import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.key.Key
import net.kyori.adventure.nbt.api.BinaryTagHolder
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

/** Settings of gatherings and meet requests; see [IslandGatherings]. */
@Serializable
internal data class GatheringConfiguration(
    /** How long a gathering stays open. */
    val durationMinutes: Long = 60,
    /** Multiplier on visit and like score for an island while its gathering is open. */
    val scoreMultiplier: Double = 1.5,
    /** How long a meet request can be accepted. */
    val meetRequestSeconds: Long = 120,
)

/**
 * Gatherings and meet requests: ways to bring players together on one island.
 *
 * - An island owner opens a gathering on their island for a while. Everyone is told with a chat link that takes them
 *   there, whatever their island level; visits and likes score more while it is open.
 * - A player asks someone with `/meet <player>` to join them; when that player accepts, the asker is taken to the
 *   island they are on.
 *
 * Chat links use fixed custom click identifiers that carry the island or the asker ([handleClick]), so they keep
 * working without click callbacks. Gatherings live in memory only and end with the owner's session.
 */
object IslandGatherings : KoinComponent {
    private const val JOIN_PREFIX: String = "island/gathering/join/"
    private const val MEET_PREFIX: String = "island/meet/accept/"

    val COLOR: TextColor = TextColor.color(0xFFD27F)

    private val EMPTY_PAYLOAD: BinaryTagHolder = BinaryTagHolder.binaryTagHolder("{}")

    private val config: ReloadableConfiguration<Configuration> by inject()
    private val cacheMap: IslandCacheMap by inject()

    /** End time (epoch millis) of each open gathering. */
    private val gatherings: ConcurrentMap<IslandPosition, Long> = ConcurrentHashMap()

    /** Expiry (epoch millis) of each meet request, keyed by asker and the player asked. */
    private val meetRequests: ConcurrentMap<Pair<UUID, UUID>, Long> = ConcurrentHashMap()

    private val settings: GatheringConfiguration
        get() = config.value().gathering

    fun isOpen(position: IslandPosition, nowMillis: Long = System.currentTimeMillis()): Boolean =
        (gatherings[position] ?: 0L) > nowMillis

    /** Islands with an open gathering, the one ending last first. */
    fun openGatherings(nowMillis: Long = System.currentTimeMillis()): List<IslandPosition> =
        gatherings.entries.filter { it.value > nowMillis }.sortedByDescending { it.value }.map { it.key }

    /** Whole minutes left in the gathering on [position] (at least 1 while it is open). */
    fun remainingMinutes(position: IslandPosition, nowMillis: Long = System.currentTimeMillis()): Long {
        val endsAt = gatherings[position] ?: return 0
        return ((endsAt - nowMillis + 59_999) / 60_000).coerceAtLeast(0)
    }

    /** Multiplier for visit and like score on [position]. */
    fun scoreMultiplier(position: IslandPosition): Double = if (isOpen(position)) settings.scoreMultiplier else 1.0

    /** Opens a gathering on [player]'s island and tells everyone. */
    suspend fun open(player: Player) {
        val island = player.ownedIsland()
        if (isOpen(island.position)) {
            player.sendMessage(
                Component.translatable(
                    IslandTranslations.ISLAND_GATHERING_ALREADY_OPEN,
                    COLOR,
                    Component.text(remainingMinutes(island.position)),
                )
            )
            return
        }

        gatherings[island.position] = System.currentTimeMillis() + settings.durationMinutes * 60_000
        Bukkit.getServer().broadcast(
            Component.translatable(
                IslandTranslations.ISLAND_GATHERING_OPENED_BROADCAST,
                COLOR,
                Component.text(player.name, NamedTextColor.WHITE),
                island.displayName.colorIfAbsent(NamedTextColor.WHITE),
                Component.text(settings.durationMinutes),
                joinLink(island.position),
            )
        )
        Bukkit.getOnlinePlayers().forEach { online ->
            online.playSound(Sound.sound(SoundEventKeys.BLOCK_NOTE_BLOCK_CHIME, Sound.Source.PLAYER, 0.6f, 1.2f))
        }
    }

    /** Closes the gathering on [player]'s island. */
    suspend fun close(player: Player) {
        val island = player.ownedIsland()
        if (gatherings.remove(island.position) != null) {
            island.sendMessage(Component.translatable(IslandTranslations.ISLAND_GATHERING_CLOSED, COLOR, island.displayName))
            if (IslandPlayerMap.lookup(player.uniqueId) !== island) {
                player.sendMessage(Component.translatable(IslandTranslations.ISLAND_GATHERING_CLOSED, COLOR, island.displayName))
            }
        }
    }

    /** Ends gatherings that ran out of time, and the gathering of an owner who left. */
    suspend fun expire(nowMillis: Long = System.currentTimeMillis()) {
        gatherings.entries.toList().forEach { (position, endsAt) ->
            val owner = cacheMap.lookupOwner(position)
            if (endsAt <= nowMillis || owner == null || Bukkit.getPlayer(owner) == null) {
                gatherings.remove(position, endsAt)
                cacheMap.lookupCached(position)?.let { island ->
                    island.sendMessage(Component.translatable(IslandTranslations.ISLAND_GATHERING_CLOSED, COLOR, island.displayName))
                }
            }
        }
        meetRequests.entries.removeIf { it.value <= nowMillis }
    }

    /** Takes [player] to the island of an open gathering. */
    suspend fun join(player: Player, position: IslandPosition) {
        if (!isOpen(position)) {
            player.sendMessage(Component.translatable(IslandTranslations.ISLAND_GATHERING_ENDED, NamedTextColor.GRAY))
            return
        }
        val island = cacheMap.lookup(position) ?: return
        if (IslandPlayerMap.lookup(player.uniqueId) === island) {
            player.sendMessage(Component.translatable(IslandTranslations.ISLAND_GATHERING_ALREADY_HERE, NamedTextColor.GRAY))
            return
        }

        player.teleport(island)
        player.sendMessage(Component.translatable(IslandTranslations.ISLAND_GATHERING_JOINED, COLOR, island.displayName))
        if (player.uniqueId != island.owner) {
            island.sendMessage(
                Component.translatable(
                    IslandTranslations.ISLAND_GATHERING_ARRIVED,
                    COLOR,
                    Component.text(player.name, NamedTextColor.WHITE),
                )
            )
        }
    }

    /** `/meet <target>`: asks [target] to bring [requester] to the island they are on. */
    fun requestMeet(requester: Player, target: Player?) {
        if (target == null) {
            requester.sendMessage(Component.translatable(IslandTranslations.ISLAND_MEET_NOT_FOUND, NamedTextColor.RED))
            return
        }
        if (target.uniqueId == requester.uniqueId) {
            requester.sendMessage(Component.translatable(IslandTranslations.ISLAND_MEET_SELF, NamedTextColor.RED))
            return
        }

        meetRequests[requester.uniqueId to target.uniqueId] = System.currentTimeMillis() + settings.meetRequestSeconds * 1000
        requester.sendMessage(
            Component.translatable(IslandTranslations.ISLAND_MEET_SENT, COLOR, Component.text(target.name, NamedTextColor.WHITE))
        )
        target.playSound(Sound.sound(SoundEventKeys.ENTITY_EXPERIENCE_ORB_PICKUP, Sound.Source.PLAYER, 0.5f, 1.6f))
        target.sendMessage(
            Component.translatable(
                IslandTranslations.ISLAND_MEET_REQUEST,
                COLOR,
                Component.text(requester.name, NamedTextColor.WHITE),
                Component.translatable(IslandTranslations.ISLAND_MEET_LINK, NamedTextColor.GREEN)
                    .clickEvent(ClickEvent.custom(meetKey(requester.uniqueId), EMPTY_PAYLOAD))
                    .hoverEvent(HoverEvent.showText(Component.translatable(IslandTranslations.ISLAND_MEET_LINK_HOVER))),
            )
        )
    }

    /** [target] accepts the meet request from [requesterId]: the requester is taken to the island [target] is on. */
    suspend fun acceptMeet(target: Player, requesterId: UUID) {
        val expiresAt = meetRequests.remove(requesterId to target.uniqueId)
        val requester = Bukkit.getPlayer(requesterId)
        if (expiresAt == null || expiresAt <= System.currentTimeMillis() || requester == null) {
            target.sendMessage(Component.translatable(IslandTranslations.ISLAND_MEET_EXPIRED, NamedTextColor.GRAY))
            return
        }
        val island = IslandPlayerMap.lookup(target.uniqueId)
        if (island == null) {
            target.sendMessage(Component.translatable(IslandTranslations.ISLAND_MEET_NOT_ON_ISLAND, NamedTextColor.RED))
            return
        }

        requester.teleport(island)
        requester.sendMessage(
            Component.translatable(IslandTranslations.ISLAND_MEET_ACCEPTED, COLOR, Component.text(target.name, NamedTextColor.WHITE))
        )
        target.sendMessage(
            Component.translatable(IslandTranslations.ISLAND_MEET_ARRIVED, COLOR, Component.text(requester.name, NamedTextColor.WHITE))
        )
    }

    /** Runs the chat link bound to [identifier]. Returns false if it is not a gathering or meet link. */
    suspend fun handleClick(identifier: Key, player: Player): Boolean {
        if (identifier.namespace() != Vanilife.NAMESPACE) return false
        val value = identifier.value()
        when {
            value.startsWith(JOIN_PREFIX) -> {
                val id = value.removePrefix(JOIN_PREFIX).toLongOrNull() ?: return false
                join(player, IslandPosition.fromLong(id))
            }
            value.startsWith(MEET_PREFIX) -> {
                val requester = runCatching { UUID.fromString(value.removePrefix(MEET_PREFIX)) }.getOrNull() ?: return false
                acceptMeet(player, requester)
            }
            else -> return false
        }
        return true
    }

    /** A "[Join]" chat link to the gathering on [position]. */
    fun joinLink(position: IslandPosition): Component =
        Component.translatable(IslandTranslations.ISLAND_GATHERING_LINK, NamedTextColor.GREEN)
            .clickEvent(ClickEvent.custom(joinKey(position), EMPTY_PAYLOAD))
            .hoverEvent(HoverEvent.showText(Component.translatable(IslandTranslations.ISLAND_GATHERING_LINK_HOVER)))

    internal fun joinKey(position: IslandPosition): Key = Key.key(Vanilife.NAMESPACE, JOIN_PREFIX + position.toLong())

    internal fun meetKey(requester: UUID): Key = Key.key(Vanilife.NAMESPACE, MEET_PREFIX + requester)

    /** Islands for [GatheringDialog]: every island with an open gathering that is loaded. */
    internal fun openIslands(): List<Island> = openGatherings().mapNotNull(cacheMap::lookupCached)
}
