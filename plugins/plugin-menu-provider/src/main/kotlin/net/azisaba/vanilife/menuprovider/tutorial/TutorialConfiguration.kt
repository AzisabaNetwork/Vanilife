package net.azisaba.vanilife.menuprovider.tutorial

import kotlinx.serialization.Serializable

@Serializable
internal data class TutorialConfiguration(
    // Master switch: when false, no welcome dialog, boss bar or progress tracking happens
    val enabled: Boolean = true,
    // Show the current objective in a boss bar while the tutorial is in progress
    val showBossBar: Boolean = true,
    // Open the next step's dialog automatically when a step is cleared (otherwise a clickable chat message is sent)
    val autoOpenStepDialog: Boolean = true,
    // Delay before the welcome dialog is shown to a first-time player, so it does not appear during world loading
    val welcomeDelayTicks: Long = 40L,
    // Show the picture-book onboarding popup to first-time players (otherwise the plain welcome dialog is shown)
    val showOnboarding: Boolean = true,
    // Explain the resource world in chat when a player enters it for the first time, and again after it is rebuilt.
    // Works on its own, even while the tutorial is disabled
    val worldIntroduction: Boolean = true,
    // Items handed out when a step is cleared (each player receives every reward at most once)
    val stepRewards: Map<TutorialStep, List<TutorialReward>> = mapOf(
        // Makes the crops grow faster
        TutorialStep.HARVEST_CROPS to listOf(TutorialReward("minecraft:bone_meal", 8)),
        // Needed for the next step: lighting the prismarine portal (islands have no iron)
        TutorialStep.OPEN_WRACK to listOf(TutorialReward("minecraft:flint_and_steel")),
        // Tools for gathering in the resource world
        TutorialStep.VISIT_RESOURCE_WORLD to listOf(
            TutorialReward("minecraft:stone_sword"),
            TutorialReward("minecraft:stone_pickaxe"),
            TutorialReward("minecraft:stone_axe"),
            TutorialReward("minecraft:stone_shovel"),
        ),
    ),
    // Items handed out when the whole tutorial is finished: food, and a bed to set the resource world exit
    val completionRewards: List<TutorialReward> = listOf(
        TutorialReward("minecraft:bread", 16),
        TutorialReward("minecraft:fishing_rod"),
        TutorialReward("minecraft:white_bed"),
    ),
)
