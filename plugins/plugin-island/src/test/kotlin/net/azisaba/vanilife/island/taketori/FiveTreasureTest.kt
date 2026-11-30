package net.azisaba.vanilife.island.taketori

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FiveTreasureTest {
    @Test
    fun encodeAndDecodeRoundTrip() {
        val treasures = setOf(FiveTreasure.JEWELED_BRANCH, FiveTreasure.SWALLOW_COWRY)
        assertEquals(treasures, FiveTreasure.decode(FiveTreasure.encode(treasures)))
        assertEquals(FiveTreasure.entries.toSet(), FiveTreasure.decode(FiveTreasure.encode(FiveTreasure.entries.toSet())))
    }

    @Test
    fun emptyRecordHasNoTreasures() {
        assertTrue(FiveTreasure.decode(0).isEmpty())
        assertEquals(0, FiveTreasure.encode(emptySet()))
    }

    @Test
    fun unknownBitsAreIgnored() {
        assertEquals(setOf(FiveTreasure.STONE_BEGGING_BOWL), FiveTreasure.decode(1 or (1 shl 20)))
    }

    @Test
    fun hintKeysFollowTheTreasureNames() {
        assertEquals("island.five_treasures.hint.fire_rat_robe", FiveTreasure.FIRE_RAT_ROBE.hintKey)
        assertEquals("item.vanilife.dragon_neck_jewel", FiveTreasure.DRAGON_NECK_JEWEL.translationKey)
    }
}
