package net.azisaba.vanilife.island.dragon

import kotlinx.serialization.Serializable

@Serializable
internal data class DragonConfiguration(
    val legacy: Legacy = Legacy(),
    val buff: Buff = Buff(),
    // Preset key -> color ("#RRGGBB"), selectable with /island dragon setcolor <air|water> <preset>
    val customPresets: Map<String, String> = mapOf(
        "sky_blue" to "#87CEEB",
        "aqua" to "#00FFFF",
        "purple" to "#800080",
        "pink" to "#FF9EC8",
        "gold" to "#FFD700",
        "white" to "#FFFFFF",
    ),
    // When false only the island owner receives the dragon buffs
    val applyToVisitors: Boolean = false,
    val summon: Summon = Summon(),
) {
    @Serializable
    data class Summon(
        // Placing end crystals on your own island summons an Ender Dragon above them
        val enabled: Boolean = true,
        // How many end crystals close together it takes
        val crystals: Int = 4,
        // How far apart (in blocks) the crystals may be from the one placed last
        val radius: Double = 12.0,
        // A summoned dragon that strays farther than this from where it was summoned is brought back
        val leashRadius: Double = 160.0,
    )

    @Serializable
    data class Legacy(
        // Grant a legacy ticket to dragon islands when the season resets
        val enabled: Boolean = true,
        // Length of the buff boost granted when redeeming a legacy ticket with boost credit
        val boostDurationSeconds: Long = 600L,
    )

    @Serializable
    data class Buff(
        val tickIntervalSeconds: Long = 30L,
    )
}
