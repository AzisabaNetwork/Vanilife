package net.azisaba.vanilife.island.festival

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FestivalDonationTest {
    @Test
    fun namesAreTrimmedAndCleaned() {
        assertEquals("Steve", FestivalDonation.sanitizeName("  Steve \n"))
        assertEquals("acb", FestivalDonation.sanitizeName("a\u00A7cb"))
        assertEquals("ab", FestivalDonation.sanitizeName("a\u202Eb"))
        assertEquals("ばにら", FestivalDonation.sanitizeName("ばにら"))
    }

    @Test
    fun longNamesAreCut() {
        assertEquals("a".repeat(FestivalDonation.MAX_NAME_LENGTH), FestivalDonation.sanitizeName("a".repeat(100)))
    }

    @Test
    fun blankOrDashNamesAreAnonymous() {
        assertNull(FestivalDonation.sanitizeName(null))
        assertNull(FestivalDonation.sanitizeName("   "))
        assertNull(FestivalDonation.sanitizeName("-"))
    }

    @Test
    fun multipliersDropTrailingZeros() {
        assertEquals("1.5", FestivalDonation.formatMultiplier(1.5))
        assertEquals("2", FestivalDonation.formatMultiplier(2.0))
        assertEquals("1.25", FestivalDonation.formatMultiplier(1.25))
    }
}
