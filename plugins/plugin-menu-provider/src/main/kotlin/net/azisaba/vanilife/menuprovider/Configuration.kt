package net.azisaba.vanilife.menuprovider

import kotlinx.serialization.Serializable
import net.azisaba.vanilife.menuprovider.tutorial.TutorialConfiguration

@Serializable
internal data class Configuration(
    val discordUrl: String = "https://discord.com/invite/azisaba/",
    val tutorial: TutorialConfiguration = TutorialConfiguration(),
)
