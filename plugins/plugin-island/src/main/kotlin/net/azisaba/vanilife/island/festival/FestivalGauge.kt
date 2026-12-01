package net.azisaba.vanilife.island.festival

/**
 * The support gauge: donations fill it toward [goal], and each time it fills, the festival runs for [durationMillis]
 * more. A festival that is already on is extended; otherwise it starts now. What is left over stays in the gauge.
 */
internal data class FestivalGauge(
    val progress: Long,
    val endsAtMillis: Long,
    /** How many times the gauge has filled so far. */
    val festivals: Int,
) {
    fun isActive(nowMillis: Long): Boolean = endsAtMillis > nowMillis

    /** Fraction of the gauge that is filled, from 0 to 1. */
    fun fraction(goal: Long): Double = if (goal <= 0) 0.0 else (progress.toDouble() / goal).coerceIn(0.0, 1.0)

    fun fill(amount: Long, goal: Long, durationMillis: Long, nowMillis: Long): Filled {
        require(amount > 0) { "amount must be > 0, but was $amount" }
        require(goal > 0) { "goal must be > 0, but was $goal" }

        val total = progress + amount
        val fills = total / goal
        if (fills == 0L) {
            return Filled(copy(progress = total), 0)
        }

        val start = maxOf(endsAtMillis, nowMillis)
        val gauge = FestivalGauge(
            progress = total % goal,
            endsAtMillis = start + fills * durationMillis,
            festivals = festivals + fills.toInt(),
        )
        return Filled(gauge, fills.toInt())
    }

    /** The gauge after a donation, and how many times it filled up. */
    data class Filled(val gauge: FestivalGauge, val fills: Int)

    companion object {
        val EMPTY: FestivalGauge = FestivalGauge(progress = 0, endsAtMillis = 0, festivals = 0)
    }
}
