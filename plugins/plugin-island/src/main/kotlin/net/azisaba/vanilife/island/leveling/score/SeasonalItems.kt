package net.azisaba.vanilife.island.leveling.score

import net.azisaba.vanilife.Season
import org.bukkit.inventory.ItemStack

/** True if this is a server item whose peak season includes [now]. */
internal fun ItemStack.isInPeakSeason(now: Season.Sub = Season.Sub.now()): Boolean =
    serverItem()?.peakSeason()?.contains(now) == true
