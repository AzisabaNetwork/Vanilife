package net.azisaba.vanilife.island.leveling

import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandPlayerMap
import net.azisaba.vanilife.island.IslandSoundEvents
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.island.leveling.requirements.LevelUpRequirementProvider
import net.azisaba.vanilife.island.testing.TestIslands
import net.azisaba.vanilife.island.wrack.WrackType
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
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

/**
 * Turns the score earned at the max level into stars, so islands keep growing after Lv50.
 * Each new star sends a treasure wrack (up to [StarConfiguration.maxRewardsAtOnce] per check) and is announced to
 * the whole server.
 *
 * @return true if the island got at least one star
 */
internal suspend fun Island.tryAddStars(config: StarConfiguration): Boolean {
    if (level < Island.MAX_LEVEL || score < config.scorePerStar) return false

    val gained = addStars(config.scorePerStar)
    if (gained <= 0) return false

    if (config.rewards.isNotEmpty()) {
        repeat(minOf(gained, config.maxRewardsAtOnce)) {
            spawnWrack(
                WrackType.Item(
                    item = config.rewards.random(),
                    weight = 0,
                    targetLevel = IslandLevelPredicate.Always,
                )
            )
        }
    }

    val starText = Component.text("★$stars", NamedTextColor.GOLD)
    Bukkit.getPlayer(owner)?.let { owner ->
        owner.playSound(Sound.sound(IslandSoundEvents.ISLAND_LEVEL_UP, Sound.Source.PLAYER, 0.35f, 1.2f))
        owner.sendMessage(
            Component.text()
                .appendNewline()
                .append(Component.translatable(IslandTranslations.ISLAND_STAR_UP, NamedTextColor.YELLOW, starText))
                .appendNewline()
                .append(Component.translatable(IslandTranslations.ISLAND_STAR_UP_REWARD, NamedTextColor.GRAY))
                .appendNewline()
                .build()
        )
    }

    // Test islands are not announced
    if (TestIslands.isTest(position)) return true

    val ownerName = Bukkit.getOfflinePlayer(owner).name ?: return true
    Bukkit.getServer().sendMessage(
        Component.translatable(
            IslandTranslations.ISLAND_STAR_UP_BROADCAST,
            NamedTextColor.GRAY,
            Component.text(ownerName, NamedTextColor.WHITE),
            displayName,
            starText,
        )
    )
    return true
}
