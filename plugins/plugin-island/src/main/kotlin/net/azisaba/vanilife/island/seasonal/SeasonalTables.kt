package net.azisaba.vanilife.island.seasonal

import net.azisaba.vanilife.island.IslandsTable
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID

/** Islands entered in the snow sculpture contest of each snow festival, with the votes (likes) they received. */
internal object SnowContestEntriesTable : Table("snow_contest_entries") {
    /** The year the snow festival started in, e.g. 2026 for December 2026 to February 2027. */
    val festivalYear: Column<Int> = integer("festival_year")

    val island: Column<EntityID<Long>> = reference("island", IslandsTable)

    val votes: Column<Int> = integer("votes").default(0)

    val enteredAtMillis: Column<Long> = long("entered_at_millis")

    override val primaryKey: PrimaryKey = PrimaryKey(festivalYear, island)
}

/** Seasonal things done once and for all, e.g. the results of a contest, so a restart does not repeat them. */
internal object SeasonalMilestonesTable : Table("seasonal_milestones") {
    val id: Column<String> = varchar("id", 64)

    val doneAtMillis: Column<Long> = long("done_at_millis")

    override val primaryKey: PrimaryKey = PrimaryKey(id)
}
