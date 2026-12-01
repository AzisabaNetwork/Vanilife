package net.azisaba.vanilife.npc.spawn

import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.plugin.Plugin
import java.util.concurrent.atomic.AtomicReference
import kotlin.random.Random

/**
 * Runs [NpcNaturalSpawner.tick] once per tick on the global region.
 *
 * Folia fires ServerTickStartEvent once for every ticking region, so spawning from that event repeated the same
 * attempts as many times as there were regions in any world.
 */
internal class NpcNaturalSpawnTicker(
    private val spawnerReference: AtomicReference<NpcNaturalSpawner>,
    private val plugin: Plugin,
) {
    private var task: ScheduledTask? = null

    fun start() {
        task?.cancel()
        task = plugin.server.globalRegionScheduler.runAtFixedRate(
            plugin,
            { spawnerReference.get().tick(Random.Default, plugin) },
            1L,
            1L,
        )
    }

    fun stop() {
        task?.cancel()
        task = null
    }
}
