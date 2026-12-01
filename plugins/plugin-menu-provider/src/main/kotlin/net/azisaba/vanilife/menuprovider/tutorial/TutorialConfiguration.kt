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
)
