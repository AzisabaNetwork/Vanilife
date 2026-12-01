package net.azisaba.vanilife.island.boost

import kotlinx.serialization.Serializable

/** Settings of server-wide drop boosts; see [DropBoostService]. */
@Serializable
internal data class DropBoostConfiguration(
    /** Highest total boost in percent (200 = drops ×3). A scroll that would go over it cannot be used until a boost ends. */
    val maxPercent: Int = 200,
    /** Boost drops of mobs killed by players. */
    val mobs: Boolean = true,
    /** Boost drops of ores mined by players. */
    val ores: Boolean = true,
    /** Boost drops of fully grown crops harvested by players. */
    val crops: Boolean = true,
)
