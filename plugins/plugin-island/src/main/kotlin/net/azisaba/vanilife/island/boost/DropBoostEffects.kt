package net.azisaba.vanilife.island.boost

/** The current total drop boost in percent, read by the drop listeners on any thread; set by [DropBoostService]. */
object DropBoostEffects {
    @Volatile
    var percent: Int = 0
        internal set
}
