package net.azisaba.vanilife.island.wrack

import kotlinx.coroutines.channels.Channel
import net.azisaba.serialization.IntProvider
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.CoastSide
import net.azisaba.vanilife.island.enchantment.EnchantmentAccessor
import net.azisaba.vanilife.island.festival.FestivalEffects
import net.azisaba.vanilife.world.IslandPosition
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import kotlin.random.Random

interface WrackAccessor {
    fun addWrackViewer(player: Player)

    fun removeWrackViewer(player: Player)

    fun spawnWrack(wrackType: WrackType)

    suspend fun wrackTick(time: Long, level: Int, enchantments: EnchantmentAccessor)

    /** Removes every wrack of this island, e.g. when the island is unloaded from memory. */
    fun disposeWracks()

    /**
     * Applies queued viewer changes, spawns and destructions without advancing the wracks.
     *
     * The action queue is bounded, so it must keep being drained while [wrackTick] is not called (e.g. while only
     * visitors are on the island); otherwise it fills up and later actions, such as the owner becoming a viewer,
     * are dropped.
     */
    suspend fun processWrackActions(time: Long)

    companion object {
        fun create(
            position: IslandPosition,
            spawnLimit: ConfigurationHolder<Int>,
            spawnIntervalTicks: ConfigurationHolder<IntProvider>,
            plugin: Plugin,
        ): WrackAccessor = WrackAccessorImpl(position, spawnLimit, spawnIntervalTicks, plugin)
    }
}

private class WrackAccessorImpl(
    private val position: IslandPosition,
    private val spawnLimit: ConfigurationHolder<Int>,
    private val spawnIntervalTicks: ConfigurationHolder<IntProvider>,
    private val plugin: Plugin,
) : WrackAccessor {
    private val viewers: MutableSet<Player> = mutableSetOf()
    private val wrackEntities: MutableList<WrackEntity> = mutableListOf()
    private val tickingWrackEntities: MutableList<WrackEntity> = mutableListOf()
    private val random = Random(position.computeSeed(Vanilife.getIslandsWorld().seed))

    private val channel: Channel<Action> = Channel(Channel.BUFFERED)

    private var nextSpawnTime: Long = 0L

    override fun addWrackViewer(player: Player) = enqueueAction(Action.AddViewer(player))

    override fun removeWrackViewer(player: Player) = enqueueAction(Action.RemoveViewer(player))

    override fun spawnWrack(wrackType: WrackType) =
        enqueueAction(Action.SpawnWrack(wrackType, CoastSide.entries.random()))

    fun enqueueAction(action: Action) {
        val result = channel.trySend(action)
        if (result.isFailure) {
            plugin.componentLogger.warn("Failed to enqueue action: $action (${result.exceptionOrNull()})")
        }
    }

    override fun disposeWracks() {
        wrackEntities.toList().forEach(WrackEntity::dispose)
        wrackEntities.clear()
        tickingWrackEntities.clear()
        viewers.clear()
    }

    override suspend fun wrackTick(time: Long, level: Int, enchantments: EnchantmentAccessor) {
        tickingWrackEntities.removeIf { !it.tick(time) }

        if (time >= nextSpawnTime && wrackEntities.size < spawnLimit.value()) {
            spawnTick(time, level, enchantments)
        }

        processWrackActions(time)
    }

    override suspend fun processWrackActions(time: Long) {
        while (true) {
            val action = channel.tryReceive().getOrNull() ?: break
            when (action) {
                is Action.AddViewer -> addViewerAction(action)
                is Action.RemoveViewer -> removeViewerAction(action)
                is Action.SpawnWrack -> spawnWrackAction(action, time)
                is Action.DestroyWrack -> destroyWrackAction(action)
            }
        }
    }

    private fun spawnTick(time: Long, level: Int, enchantments: EnchantmentAccessor) {
        viewers.removeIf { !it.isValid }
        if (viewers.isNotEmpty()) {
            WrackType.roll(random, level, enchantments)
                ?.takeIf { rolled ->
                    rolled !is WrackType.Enchantment || wrackEntities.none { wrackEntity ->
                        (wrackEntity.wrackType as? WrackType.Enchantment)?.enchantment == rolled.enchantment
                    }
                }
                ?.let(::spawnWrack)
        }

        val interval = spawnIntervalTicks.value().sample(random) * FestivalEffects.wrackIntervalMultiplierAt(position)
        nextSpawnTime = time + interval.toLong().coerceAtLeast(1)
    }

    private fun addViewerAction(action: Action.AddViewer) {
        val player = action.viewer
        viewers.add(player)
        wrackEntities.forEach { it.addViewer(player) }
    }

    private fun removeViewerAction(action: Action.RemoveViewer) {
        val player = action.viewer
        viewers.remove(player)
        wrackEntities.forEach { it.removeViewer(player) }
    }

    private suspend fun spawnWrackAction(action: Action.SpawnWrack, time: Long) {
        val driftPath = DriftPath.random(position, action.coastSide, Vanilife.getIslandsWorld(), plugin)
        // Destruction is reported from the hit box listener thread, so hand it back to the tick loop
        val wrackEntity = WrackEntity(action.wrackType, position, Vanilife.getIslandsWorld(), driftPath, time) {
            enqueueAction(Action.DestroyWrack(it))
        }
        viewers.forEach(wrackEntity::addViewer)
        tickingWrackEntities.add(wrackEntity)
        wrackEntities.add(wrackEntity)
    }

    private fun destroyWrackAction(action: Action.DestroyWrack) {
        wrackEntities.remove(action.wrackEntity)
        tickingWrackEntities.remove(action.wrackEntity)
    }

    sealed interface Action {
        data class AddViewer(val viewer: Player) : Action

        data class RemoveViewer(val viewer: Player) : Action

        data class SpawnWrack(val wrackType: WrackType, val coastSide: CoastSide) : Action

        data class DestroyWrack(val wrackEntity: WrackEntity) : Action
    }
}
