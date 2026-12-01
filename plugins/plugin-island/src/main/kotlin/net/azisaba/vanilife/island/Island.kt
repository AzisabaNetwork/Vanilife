package net.azisaba.vanilife.island

import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.TypedKey
import net.azisaba.serialization.IntProvider
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.dragon.DragonAccessor
import net.azisaba.vanilife.island.dragon.DragonTranslations
import net.azisaba.vanilife.island.enchantment.EnchantmentAccessor
import net.azisaba.vanilife.island.event.IslandEnchantmentAddEvent
import net.azisaba.vanilife.island.event.IslandEnchantmentRemoveEvent
import net.azisaba.vanilife.island.gathering.IslandGatherings
import net.azisaba.vanilife.island.leveling.LevelDataAccessor
import net.azisaba.vanilife.island.leveling.score.ScoreSource
import net.azisaba.vanilife.island.likes.IslandLikes
import net.azisaba.vanilife.island.likes.LikeAccessor
import net.azisaba.vanilife.island.seasonal.SnowSculptureContest
import net.azisaba.vanilife.island.storage.StorageAccessor
import net.azisaba.vanilife.island.visitors.VisitorsAccessor
import net.azisaba.vanilife.island.waves.WaveAccessor
import net.azisaba.vanilife.island.wrack.WrackAccessor
import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.audience.ForwardingAudience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.jetbrains.exposed.v1.jdbc.Database
import java.util.UUID
import kotlin.time.Duration

class Island internal constructor(
    position: IslandPosition,
    private val wrackSpawnLimit: ConfigurationHolder<Int>,
    private val wrackSpawnIntervalTicks: ConfigurationHolder<IntProvider>,
    private val database: Database,
    private val plugin: Plugin,
    private val primaryDataAccessor: PrimaryDataAccessor = PrimaryDataAccessor.fromDatabase(position, database),
    private val spawnDataAccessor: SpawnDataAccessor = SpawnDataAccessor.fromDatabase(position, database),
    private val skyColorAccessor: SkyColorAccessor = SkyColorAccessor.fromDatabase(position, database),
    private val dragonAccessor: DragonAccessor = DragonAccessor.fromDatabase(position, database),
    private val levelDataAccessor: LevelDataAccessor = LevelDataAccessor.fromDatabase(position, database),
    private val enchantmentAccessor: EnchantmentAccessor = EnchantmentAccessor.fromDatabase(position, database),
    private val storageAccessor: StorageAccessor = StorageAccessor.fromDatabase(position, database),
    private val visitorsAccessor: VisitorsAccessor = VisitorsAccessor.fromDatabase(position, database),
    private val likeAccessor: LikeAccessor = LikeAccessor.fromDatabase(position, database),
    private val waveAccessor: WaveAccessor = WaveAccessor.create(position),
    private val wrackAccessor: WrackAccessor = WrackAccessor.create(position, wrackSpawnLimit, wrackSpawnIntervalTicks, plugin),
) :
    ForwardingAudience, IslandFeatureHolder,
    PrimaryDataAccessor by primaryDataAccessor,
    SpawnDataAccessor by spawnDataAccessor,
    SkyColorAccessor by skyColorAccessor,
    DragonAccessor by dragonAccessor,
    LevelDataAccessor by levelDataAccessor,
    EnchantmentAccessor by enchantmentAccessor,
    StorageAccessor by storageAccessor,
    VisitorsAccessor by visitorsAccessor,
    LikeAccessor by likeAccessor,
    WaveAccessor by waveAccessor,
    WrackAccessor by wrackAccessor {
    override fun audiences(): Iterable<Audience> = IslandPlayerMap.collect(this).mapNotNull(Bukkit::getPlayer)

    override suspend fun skyColor(rainLevel: Float, thunderLevel: Float) {
        skyColorAccessor.skyColor(rainLevel, thunderLevel)
        if (isEnabled(IslandFeature.CUSTOM_SKY_COLOR)) {
            IslandPlayerMap.collect(this)
                .mapNotNull(Bukkit::getPlayer)
                .forEach(::sendSkyColor)
        }
    }

    override suspend fun addEnchantment(enchantment: TypedKey<Enchantment>): Boolean {
        if (!IslandEnchantmentAddEvent(this, enchantment).callEvent()) return false
        return enchantmentAccessor.addEnchantment(enchantment)
    }

    override suspend fun addEnchantment(enchantment: Enchantment): Boolean =
        addEnchantment(RegistryKey.ENCHANTMENT.typedKey(enchantment.key()))

    override suspend fun removeEnchantment(enchantment: TypedKey<Enchantment>): Boolean {
        if (!IslandEnchantmentRemoveEvent(this, enchantment).callEvent()) return false
        return enchantmentAccessor.removeEnchantment(enchantment)
    }

    override suspend fun removeEnchantment(enchantment: Enchantment): Boolean =
        removeEnchantment(RegistryKey.ENCHANTMENT.typedKey(enchantment.key()))

    // The owner's own time on the island is recorded too, but they are not one of its visitors
    override suspend fun visitors(): Set<UUID> = visitorsAccessor.visitors() - owner

    override suspend fun totalStayTime(): Duration = visitorsAccessor.totalStayTime() - visitorsAccessor.stayTimeOf(owner)

    /** Applies the unlocked features that act on players standing on this island (flight, sky color). */
    internal fun applyFeatures(player: Player) {
        if (isEnabled(IslandFeature.FLIGHT)) {
            player.allowFlight = true
        }

        if (isEnabled(IslandFeature.CUSTOM_SKY_COLOR)) {
            sendSkyColor(player)
        }
    }

    internal suspend fun addPlayer(player: Player) {
        applyFeatures(player)

        if (dragonInstalled) {
            player.sendActionBar(Component.translatable(DragonTranslations.DRAGON_ACTIVE, NamedTextColor.LIGHT_PURPLE))
        }

        // Only other players visiting count; the owner coming home must not farm the visit score
        if (player.uniqueId != owner && ScoreSource.any { it is ScoreSource.VisitPlayer }) {
            val isFirstVisit = !hasVisited(player)

            ScoreSource.byLevel(level)
                .filterIsInstance<ScoreSource.VisitPlayer>()
                .filter { !it.firstVisitOnly || isFirstVisit }
                .forEach { source ->
                    updateScore(source, IslandGatherings.scoreMultiplier(position))
                }
        }

        beginVisit(player)
        IslandLikes.invite(player, this)
        SnowSculptureContest.invite(player, this)
        addWaveViewer(player.uniqueId)
        addWrackViewer(player)
    }

    internal suspend fun removePlayer(player: Player) {
        endVisit(player)
        removeWaveViewer(player.uniqueId)
        removeWrackViewer(player)
        resetSkyColor(player)

        if (!player.gameMode.isInvulnerable) {
            player.allowFlight = false
        }
    }

    internal suspend fun bootstrap() {
        bootstrapPrimaryData()
        bootstrapSpawnData()
        bootstrapSkyColorData()
        bootstrapDragonData()
        bootstrapLevelData()
        bootstrapEnchantments()
        bootstrapStorage()
        bootstrapLikes()
    }

    companion object {
        const val MIN_LEVEL: Int = 1
        const val MAX_LEVEL: Int = 50
    }
}
