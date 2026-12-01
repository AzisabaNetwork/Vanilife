package net.azisaba.vanilife.portal.exits

internal object ExitSearchRing {
    /** Offsets on the outline of the square of [radius] around the origin (just the origin for 0). */
    fun of(radius: Int): Sequence<Pair<Int, Int>> = sequence {
        if (radius == 0) {
            yield(0 to 0)
            return@sequence
        }
        for (d in -radius..radius) {
            yield(d to -radius)
            yield(d to radius)
        }
        for (d in -radius + 1 until radius) {
            yield(-radius to d)
            yield(radius to d)
        }
    }
}
