package net.azisaba.vanilife.island.testing

import net.azisaba.vanilife.world.IslandPosition
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TestIslandsTest {
    @Test
    fun testRowsStartAtFirstZ() {
        val first = IslandPosition.fromLong(TestIslands.FIRST_ID)
        assertEquals(0, first.x())
        assertEquals(TestIslands.FIRST_Z, first.z())
        assertTrue(TestIslands.isTest(first))
        assertTrue(TestIslands.isTestId(TestIslands.FIRST_ID))
        assertTrue(TestIslands.isTest(IslandPosition.fromLong(TestIslands.FIRST_ID + 5000)))
    }

    @Test
    fun playerIslandsAreNotTestIslands() {
        assertFalse(TestIslands.isTest(IslandPosition.fromLong(1)))
        assertFalse(TestIslands.isTestId(TestIslands.FIRST_ID - 1))
        assertFalse(TestIslands.isTest(IslandPosition.of(4095, TestIslands.FIRST_Z - 1)))
    }

    @Test
    fun festivalOnlyAppliesToTheTestersTestIslands() {
        val tester = UUID.randomUUID()
        val testIsland = IslandPosition.of(1, TestIslands.FIRST_Z)
        val playerIsland = IslandPosition.of(1, 0)
        TestIslands.registerTester(testIsland, tester)
        TestIslands.updateSession(tester) { it.copy(festival = TestIslands.TestFestival(1.5, 0.5)) }
        try {
            assertEquals(1.5, TestIslands.festivalAt(testIsland)?.scoreMultiplier)
            assertNull(TestIslands.festivalAt(playerIsland))
            assertNull(TestIslands.festivalAt(IslandPosition.of(2, TestIslands.FIRST_Z)))
        } finally {
            TestIslands.endSession(tester)
        }
        assertNull(TestIslands.festivalAt(testIsland))
    }

    @Test
    fun emptySessionsAreDropped() {
        val tester = UUID.randomUUID()
        TestIslands.updateSession(tester) { it.copy(dropBoostPercent = 50) }
        assertEquals(50, TestIslands.dropBoostPercent(tester))
        TestIslands.updateSession(tester) { it.copy(dropBoostPercent = 0) }
        assertNull(TestIslands.endSession(tester))
    }
}
