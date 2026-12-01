package net.azisaba.vanilife.portal

import kotlinx.serialization.Serializable

@Serializable
internal data class Configuration(
    // How far (in blocks) around the island's fixed exit point a safe spot on natural ground is searched for
    val exitSearchRadius: Int = 24,
)
