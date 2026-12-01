package net.azisaba.vanilife.island

import net.azisaba.vanilife.island.boost.DropBoostsTable
import net.azisaba.vanilife.island.enchantment.IslandEnchantmentsTable
import net.azisaba.vanilife.island.festival.FestivalDonationsTable
import net.azisaba.vanilife.island.festival.FestivalStateTable
import net.azisaba.vanilife.island.likes.IslandLikesTable
import net.azisaba.vanilife.island.seasonal.SeasonalMilestonesTable
import net.azisaba.vanilife.island.seasonal.SnowContestEntriesTable
import net.azisaba.vanilife.island.storage.IslandStorageTable
import net.azisaba.vanilife.island.testing.TestIslandsTable
import net.azisaba.vanilife.island.visitors.IslandVisitorsTable
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

internal fun Database.setupTables(): Database = transaction(this) {
    SchemaUtils.create(
        IslandsTable,
        IslandEnchantmentsTable,
        DropBoostsTable,
        IslandStorageTable,
        IslandVisitorsTable,
        IslandLikesTable,
        FestivalDonationsTable,
        FestivalStateTable,
        TestIslandsTable,
        SnowContestEntriesTable,
        SeasonalMilestonesTable,
    )
    SchemaUtils.addMissingColumnsStatements(
        IslandsTable,
        IslandEnchantmentsTable,
        DropBoostsTable,
        IslandStorageTable,
        IslandVisitorsTable,
        IslandLikesTable,
        FestivalDonationsTable,
        FestivalStateTable,
        TestIslandsTable,
        SnowContestEntriesTable,
        SeasonalMilestonesTable,
    ).forEach(::exec)
    this@setupTables
}
