package net.azisaba.vanilife.island.testing

import net.azisaba.vanilife.world.IslandPosition
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

/**
 * Test islands and the test settings of operators (`/vtest`).
 *
 * A test island is an ordinary island in a row reserved for tests ([FIRST_Z] and beyond), far away from player
 * islands. A new one is generated from scratch with the current world generation, so new content can be tried
 * there at any time. The operator who made it acts as its owner (level-ups, wracks), but test islands are left out
 * of everything players can see or compare: the travel list, likes, announcements and enchantment unlock rates.
 *
 * Test settings (a festival, a drop boost, a full moon, snow or a first sunrise) are kept in memory per operator and only change what that
 * operator or their test islands get; they end when the operator leaves.
 */
object TestIslands {
    /** The row (island z) where test islands start. Player islands fill the rows from z = 0 upwards, 4096 per row. */
    const val FIRST_Z: Int = 1000

    /** The island id ([IslandPosition.toLong]) of the first test island; every id from here on is a test island. */
    val FIRST_ID: Long = IslandPosition.of(0, FIRST_Z).toLong()

    private val testers: ConcurrentMap<IslandPosition, UUID> = ConcurrentHashMap()

    private val sessions: ConcurrentMap<UUID, Session> = ConcurrentHashMap()

    fun isTest(position: IslandPosition): Boolean = position.z() >= FIRST_Z

    fun isTestId(id: Long): Boolean = id >= FIRST_ID

    /** The operator who made the test island at [position], if it is loaded. */
    fun testerOf(position: IslandPosition): UUID? = testers[position]

    internal fun registerTester(position: IslandPosition, tester: UUID) {
        testers[position] = tester
    }

    /** The test settings of [tester]; an empty session if they set nothing. */
    fun session(tester: UUID): Session = sessions[tester] ?: Session.NONE

    internal fun updateSession(tester: UUID, update: (Session) -> Session) {
        sessions.compute(tester) { _, current -> update(current ?: Session.NONE).takeUnless { it == Session.NONE } }
    }

    internal fun endSession(tester: UUID): Session? = sessions.remove(tester)

    /** The festival settings that apply to the test island at [position], or null outside a test festival. */
    fun festivalAt(position: IslandPosition): TestFestival? {
        if (!isTest(position)) return null
        val tester = testers[position] ?: return null
        return session(tester).festival
    }

    /** The extra drop boost in percent that [player] tries out. */
    fun dropBoostPercent(player: UUID): Int = session(player).dropBoostPercent

    data class Session(
        val festival: TestFestival? = null,
        val dropBoostPercent: Int = 0,
        val moon: TestMoon? = null,
        /** Whether the operator viewed the test moon; kept here so their real moon-viewing record is untouched. */
        val moonViewed: Boolean = false,
        /** Whether snow falls on the operator's test islands (snow festival). */
        val snow: Boolean = false,
        /** Whether the operator has a first sunrise of their own to watch. */
        val sunrise: Boolean = false,
        /** Whether the operator watched the test sunrise; kept here so their real record is untouched. */
        val sunriseSeen: Boolean = false,
    ) {
        companion object {
            val NONE: Session = Session()
        }
    }

    /** A festival that only runs on the operator's test islands. */
    data class TestFestival(val scoreMultiplier: Double, val wrackIntervalMultiplier: Double)

    enum class TestMoon { FULL, HARVEST }
}
