package net.azisaba.vanilife.island.boost

import java.math.BigDecimal
import kotlin.random.Random

/** One drop boost: everyone's drops are increased by [percent] until [endsAtMillis]. */
internal data class DropBoost(
    val id: Long,
    val percent: Int,
    val startsAtMillis: Long,
    val endsAtMillis: Long,
    /** Name of the player who used the scroll; null for boosts started by the console. */
    val activatedBy: String?,
) {
    fun isActive(nowMillis: Long): Boolean = endsAtMillis > nowMillis

    companion object {
        /** Sum of the boosts that are still running. Boosts add up: +50% and +100% make +150% (drops ×2.5). */
        fun totalPercent(boosts: Collection<DropBoost>, nowMillis: Long): Int =
            boosts.filter { it.isActive(nowMillis) }.sumOf { it.percent }

        /**
         * How many items a drop of [amount] becomes under a [percent] boost: each item is multiplied by the whole part
         * of the multiplier, and gets one more with the chance of the fractional part. +50% gives each item a 50%
         * chance to double; +150% doubles every item and gives each a 50% chance to triple.
         */
        fun boostedAmount(amount: Int, percent: Int, random: Random): Int {
            if (amount <= 0 || percent <= 0) return amount

            val whole = 1 + percent / 100
            val chance = (percent % 100) / 100.0
            var result = amount * whole
            if (chance > 0) {
                repeat(amount) {
                    if (random.nextDouble() < chance) result++
                }
            }
            return result
        }

        /** The multiplier for [percent], e.g. 50 -> "1.5", 200 -> "3". */
        fun multiplierOf(percent: Int): String =
            BigDecimal.valueOf(percent + 100L).movePointLeft(2).stripTrailingZeros().toPlainString()
    }
}
