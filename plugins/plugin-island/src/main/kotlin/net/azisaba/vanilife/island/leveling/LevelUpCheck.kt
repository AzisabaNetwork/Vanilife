package net.azisaba.vanilife.island.leveling

import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.leveling.requirements.LevelUpRequirementProvider
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin

internal suspend fun Island.tryLevelUp(requirements: LevelUpRequirementProvider, plugin: Plugin): Boolean {
    val currentLevel = level
    val nextLevel = currentLevel + 1
    if (nextLevel > Island.MAX_LEVEL) return false

    val requirement = requirements.requirementAt(nextLevel)

    return if (requirement.test(this)) {
        level(nextLevel)
        // Players already on the island get newly unlocked features (e.g. flight at Lv50) right away,
        // not only the next time they enter the island
        IslandPlayerMap.collect(this).mapNotNull(Bukkit::getPlayer).forEach { player ->
            player.scheduler.run(plugin, { applyFeatures(player) }, null)
        }
        Bukkit.getPlayer(owner)?.let { owner ->
            LevelUpAnimator.animate(
                island = this,
                player = owner,
                newLevel = nextLevel,
                oldLevel = currentLevel,
                plugin,
            )
        }
        true
    } else false
}
