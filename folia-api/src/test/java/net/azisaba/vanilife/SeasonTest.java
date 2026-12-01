package net.azisaba.vanilife;

import java.time.LocalDate;
import java.time.Month;
import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeasonTest {

    @ParameterizedTest
    @CsvSource({
        "MARCH, SPRING, EARLY",
        "APRIL, SPRING, MID",
        "MAY, SPRING, LATE",
        "JUNE, SUMMER, EARLY",
        "JULY, SUMMER, MID",
        "AUGUST, SUMMER, LATE",
        "SEPTEMBER, FALL, EARLY",
        "OCTOBER, FALL, MID",
        "NOVEMBER, FALL, LATE",
        "DECEMBER, WINTER, EARLY",
        "JANUARY, WINTER, MID",
        "FEBRUARY, WINTER, LATE",
    })
    void detectsSeasonAndStageFromMonth(final Month month, final Season season, final Season.Stage stage) {
        assertEquals(season, Season.of(month));
        assertEquals(stage, Season.Stage.of(month));
        assertEquals(season.withStage(stage), Season.Sub.of(month));
    }

    @ParameterizedTest
    @CsvSource({
        "2026-03-01, 2026/spring",
        "2026-08-31, 2026/summer",
        "2026-11-30, 2026/fall",
        "2026-12-01, 2026/winter",
        // Winter is attributed to the year it starts in
        "2027-01-15, 2026/winter",
        "2028-02-29, 2027/winter",
        "2027-03-01, 2027/spring",
    })
    void resourceWorldKeyAttributesWinterToItsStartYear(final LocalDate date, final String path) {
        assertEquals(Key.key(Vanilife.NAMESPACE, path), Season.resourceWorldKeyAt(date));
    }

    @Test
    void resourceWorldKeysAreRecognized() {
        for (final Season season : Season.values()) {
            assertTrue(Season.isResourceWorldKey(season.resourceWorldKey(2026)), season.name());
        }
    }

    @Test
    void malformedResourceWorldKeysAreRejected() {
        assertFalse(Season.isResourceWorldKey(Key.key("minecraft", "2026/spring")));
        assertFalse(Season.isResourceWorldKey(Key.key(Vanilife.NAMESPACE, "2026/monsoon")));
        assertFalse(Season.isResourceWorldKey(Key.key(Vanilife.NAMESPACE, "year/spring")));
        assertFalse(Season.isResourceWorldKey(Key.key(Vanilife.NAMESPACE, "2026/")));
        assertFalse(Season.isResourceWorldKey(Key.key(Vanilife.NAMESPACE, "/spring")));
        assertFalse(Season.isResourceWorldKey(Key.key(Vanilife.NAMESPACE, "spring")));
    }

    @ParameterizedTest
    @EnumSource(Season.class)
    void nextAndPreviousAreInverse(final Season season) {
        assertEquals(season, season.next().previous());
        for (final Season.Sub sub : season.subSeasons()) {
            assertEquals(sub, sub.next().previous());
        }
    }

    @Test
    void subSeasonsWrapAroundTheYear() {
        assertEquals(Season.SPRING.withStage(Season.Stage.EARLY), Season.WINTER.withStage(Season.Stage.LATE).next());
        assertEquals(Season.WINTER.withStage(Season.Stage.LATE), Season.SPRING.withStage(Season.Stage.EARLY).previous());
        assertEquals(Season.SUMMER.withStage(Season.Stage.EARLY), Season.SPRING.withStage(Season.Stage.LATE).next());
    }

    @Test
    void subSeasonIndexFollowsChronologicalOrder() {
        Season.Sub sub = Season.SPRING.withStage(Season.Stage.EARLY);
        for (int i = 0; i < Season.values().length * Season.Stage.values().length; i++) {
            assertEquals(i, sub.toIndex());
            sub = sub.next();
        }
    }

    @Test
    void overrideAppliesUntilItEnds() {
        final Season.Sub target = Season.Sub.now().next().next().next();
        try {
            Season.override(target, System.currentTimeMillis() + 60_000L);
            assertEquals(target, Season.Sub.now());
            assertEquals(target.season(), Season.now());
            assertEquals(target.stage(), Season.Stage.now());
            assertEquals(target, Season.overriddenAt(System.currentTimeMillis()));
            // Resource world generations keep following the date
            assertEquals(Season.resourceWorldKeyAt(LocalDate.now()), Season.currentResourceWorldKey());

            assertEquals(null, Season.overriddenAt(System.currentTimeMillis() + 120_000L));
            assertEquals(Season.Sub.of(LocalDate.now().getMonth()), Season.Sub.now());
        } finally {
            Season.clearOverride();
        }
        assertEquals(Season.Sub.of(LocalDate.now().getMonth()), Season.Sub.now());
    }
}
