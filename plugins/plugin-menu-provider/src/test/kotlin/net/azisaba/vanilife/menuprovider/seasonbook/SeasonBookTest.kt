package net.azisaba.vanilife.menuprovider.seasonbook

import net.azisaba.vanilife.Season
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SeasonBookTest {
    @Test
    fun pageFollowsTheSeasonOfTheDate() {
        val page = SeasonBook.currentPage(LocalDate.of(2026, 11, 30))
        assertEquals("2026/fall", page.id)
        assertEquals(Season.FALL, page.season)
        assertEquals(2026, page.year)
    }

    @Test
    fun winterPageBelongsToTheYearItStarts() {
        val december = SeasonBook.currentPage(LocalDate.of(2026, 12, 1))
        val february = SeasonBook.currentPage(LocalDate.of(2027, 2, 28))
        assertEquals(december, february)
        assertEquals("2026/winter", february.id)
        assertEquals(2026, february.year)
    }

    @Test
    fun sameSeasonNextYearIsANewPage() {
        assertNotEquals(
            SeasonBook.currentPage(LocalDate.of(2026, 4, 1)),
            SeasonBook.currentPage(LocalDate.of(2027, 4, 1)),
        )
    }
}
