package net.azisaba.vanilife.island.hunger

import kotlinx.serialization.Serializable

@Serializable
internal data class HungerConfiguration(
    // Exhaustion is multiplied by this on the islands world, so hunger drains slower there (1.0 = vanilla).
    // The resource world is left as it is to keep exploring tense.
    val islandExhaustionMultiplier: Double = 0.5,
)
