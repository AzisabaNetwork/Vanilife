package net.azisaba.vanilife.menuprovider.tutorial

import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.key.Key
import org.bukkit.Material

/**
 * The objectives a new player goes through, in order.
 *
 * Each step has a translatable objective (shown in the boss bar and dialogs), a longer description and a hint.
 */
enum class TutorialStep(
    val goal: Int,
    val icon: Material,
    val sprite: Key,
    val barColor: BossBar.Color,
) {
    CHOP_LOGS(3, Material.OAK_LOG, Key.key("block/oak_log"), BossBar.Color.GREEN),
    HARVEST_CROPS(3, Material.WHEAT, Key.key("block/wheat_stage7"), BossBar.Color.YELLOW),
    BUILD(8, Material.OAK_PLANKS, Key.key("block/oak_planks"), BossBar.Color.WHITE),
    OPEN_WRACK(1, Material.GLASS_BOTTLE, Key.key("block/glass"), BossBar.Color.BLUE),
    VISIT_RESOURCE_WORLD(1, Material.PRISMARINE, Key.key("block/prismarine"), BossBar.Color.PURPLE),
    RETURN_TO_ISLAND(1, Material.RECOVERY_COMPASS, Key.key("block/sand"), BossBar.Color.PINK),
    ;

    val number: Int
        get() = ordinal + 1

    val objectiveKey: String = "tutorial.vanilife.step.${name.lowercase()}"

    val descriptionKey: String = "$objectiveKey.description"

    val hintKey: String = "$objectiveKey.hint"

    fun next(): TutorialStep? = entries.getOrNull(ordinal + 1)

    companion object {
        val FIRST: TutorialStep = entries.first()

        val COUNT: Int = entries.size
    }
}
