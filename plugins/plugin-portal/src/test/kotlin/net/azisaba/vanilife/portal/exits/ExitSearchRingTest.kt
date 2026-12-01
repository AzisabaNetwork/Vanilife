package net.azisaba.vanilife.portal.exits

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExitSearchRingTest {
    @Test
    fun `ring zero is only the origin`() {
        assertEquals(listOf(0 to 0), ExitSearchRing.of(0).toList())
    }

    @Test
    fun `each ring is the outline of its square without duplicates`() {
        for (radius in 1..5) {
            val ring = ExitSearchRing.of(radius).toList()
            assertEquals(8 * radius, ring.size)
            assertEquals(ring.size, ring.toSet().size)
            assertTrue(ring.all { (dx, dz) -> maxOf(kotlin.math.abs(dx), kotlin.math.abs(dz)) == radius })
        }
    }

    @Test
    fun `rings up to a radius cover the whole square exactly once`() {
        val radius = 6
        val covered = (0..radius).flatMap { ExitSearchRing.of(it).toList() }
        assertEquals((2 * radius + 1) * (2 * radius + 1), covered.size)
        assertEquals(covered.size, covered.toSet().size)
    }
}
