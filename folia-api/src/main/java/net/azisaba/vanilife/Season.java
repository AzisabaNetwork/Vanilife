package net.azisaba.vanilife;

import java.time.LocalDate;
import java.time.Month;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.translation.Translatable;
import org.jspecify.annotations.Nullable;

public enum Season implements Translatable {
    SPRING(TextColor.color(242, 163, 179), Month.MARCH, Month.APRIL, Month.MAY),
    SUMMER(TextColor.color(126, 215, 193), Month.JUNE, Month.JULY, Month.AUGUST),
    FALL(TextColor.color(230, 126, 34), Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER),
    WINTER(TextColor.color(143, 163, 191), Month.DECEMBER, Month.JANUARY, Month.FEBRUARY);

    public static Season now() {
        return of(LocalDate.now().getMonth());
    }

    /**
     * Returns the season that contains the given month.
     *
     * @param month the month to look up
     * @return the season containing that month
     */
    public static Season of(final Month month) {
        return Arrays.stream(Season.values())
                .filter(season -> season.months().contains(month))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No season for month: " + month));
    }

    private final TextColor color;
    private final List<Month> months;

    Season(final TextColor color, final Month... months) {
        this.color = color;
        this.months = Arrays.asList(months);
    }

    public TextColor color() {
        return this.color;
    }

    public List<Month> months() {
        return this.months;
    }

    /**
     * Identifies the resource world generation of this season in the given year, e.g. {@code vanilife:2026/spring}.
     *
     * @param year the year in which this season starts
     * @return the resource world key for that season
     */
    public Key resourceWorldKey(final int year) {
        return Key.key(Vanilife.NAMESPACE, year + "/" + this.name().toLowerCase(Locale.ROOT));
    }

    /**
     * Returns the resource world key for the current season. Winter is attributed to the year it starts in,
     * so January 2027 belongs to {@code vanilife:2026/winter}.
     *
     * @return the resource world key for the current date
     */
    public static Key currentResourceWorldKey() {
        return resourceWorldKeyAt(LocalDate.now());
    }

    /**
     * Returns the resource world key for the season containing the given date. Winter is attributed to the year it
     * starts in, so January 2027 belongs to {@code vanilife:2026/winter}.
     *
     * @param date the date to look up
     * @return the resource world key for that date
     */
    public static Key resourceWorldKeyAt(final LocalDate date) {
        final Season season = of(date.getMonth());
        final boolean winterCarryover = season == WINTER && date.getMonth() != Month.DECEMBER;
        return season.resourceWorldKey(winterCarryover ? date.getYear() - 1 : date.getYear());
    }

    /**
     * Returns the path of {@link #currentResourceWorldKey()}, e.g. {@code 2026/spring}.
     *
     * @return the current resource world generation id
     */
    public static String currentResourceWorldPath() {
        return currentResourceWorldKey().value();
    }

    /**
     * Checks whether a key has the {@code vanilife:<year>/<season>} form produced by {@link #resourceWorldKey(int)}.
     *
     * @param key the key to check
     * @return true if the key identifies a seasonal resource world generation
     */
    public static boolean isResourceWorldKey(final Key key) {
        if (!Vanilife.NAMESPACE.equals(key.namespace())) {
            return false;
        }
        final String value = key.value();
        final int slash = value.indexOf('/');
        if (slash <= 0 || slash == value.length() - 1) {
            return false;
        }
        try {
            Integer.parseInt(value.substring(0, slash));
        } catch (final NumberFormatException e) {
            return false;
        }
        final String seasonPart = value.substring(slash + 1);
        return Arrays.stream(Season.values()).anyMatch(s -> s.name().toLowerCase(Locale.ROOT).equals(seasonPart));
    }

    public Season next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public Season previous() {
        return values()[(this.ordinal() - 1 + values().length) % values().length];
    }

    public Sub withStage(final Stage stage) {
        return new Sub(this, stage);
    }

    public Sub[] subSeasons() {
        return new Sub[]{withStage(Stage.EARLY), withStage(Stage.MID), withStage(Stage.LATE)};
    }

    @Override
    public String translationKey() {
        return "season." + this.name().toLowerCase(Locale.ROOT);
    }

    public record Sub(Season season, Stage stage) implements Comparable<Sub>, Translatable {
        public static Sub now() {
            return of(LocalDate.now().getMonth());
        }

        /**
         * Returns the sub-season that contains the given month.
         *
         * @param month the month to look up
         * @return the sub-season containing that month
         */
        public static Sub of(final Month month) {
            return new Sub(Season.of(month), Stage.of(month));
        }

        public Sub next() {
            final Stage nextStage = this.stage.next();
            if (nextStage != null) {
                return this.season.withStage(nextStage);
            } else {
                return this.season.next().withStage(Stage.EARLY);
            }
        }

        public Sub previous() {
            final Stage previousStage = this.stage.previous();
            if (previousStage != null) {
                return this.season.withStage(previousStage);
            }
            return this.season.previous().withStage(Stage.LATE);
        }

        public int toIndex() {
            return this.season.ordinal() * Stage.values().length + stage.ordinal();
        }

        @Override
        public String translationKey() {
            return this.season.translationKey() + "." + this.stage.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public int compareTo(final Season.Sub other) {
            int seasonCompare = Integer.compare(this.season.ordinal(), other.season().ordinal());
            if (seasonCompare != 0) {
                return seasonCompare;
            } else {
                return Integer.compare(this.stage.ordinal(), other.stage().ordinal());
            }
        }
    }

    public enum Stage {
        EARLY, MID, LATE;

        public static Stage now() {
            return of(LocalDate.now().getMonth());
        }

        /**
         * Returns the stage of the given month within its season.
         *
         * @param month the month to look up
         * @return the stage of that month
         */
        public static Stage of(final Month month) {
            final Season season = Season.of(month);
            if (season.months().getFirst() == month) {
                return EARLY;
            } else if (season.months().get(1) == month) {
                return MID;
            } else {
                return LATE;
            }
        }

        public @Nullable Stage next() {
            final int nextOrdinal = this.ordinal() + 1;
            return nextOrdinal < values().length ? values()[nextOrdinal] : null;
        }

        public @Nullable Stage previous() {
            final int previousOrdinal = this.ordinal() - 1;
            return previousOrdinal >= 0 ? values()[previousOrdinal] : null;
        }
    }
}
