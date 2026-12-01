package net.azisaba.vanilife.island.testing

import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.island.IslandsTable
import net.azisaba.vanilife.world.IslandPosition
import net.azisaba.vanilife.world.IslandsWorld
import net.kyori.adventure.text.Component
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.longLiteral
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import java.util.UUID

internal class TestIslandRepository(private val database: Database) {
    suspend fun testerOf(position: IslandPosition): UUID? = suspendTransaction(database) {
        TestIslandsTable.select(TestIslandsTable.tester)
            .where { TestIslandsTable.position eq position.toLong() }
            .singleOrNull()
            ?.get(TestIslandsTable.tester)
    }

    /** The test island [tester] made last, or null. */
    suspend fun latestOf(tester: UUID): IslandPosition? = suspendTransaction(database) {
        TestIslandsTable.select(TestIslandsTable.position)
            .where { TestIslandsTable.tester eq tester }
            .orderBy(TestIslandsTable.createdAtMillis to SortOrder.DESC)
            .limit(1)
            .singleOrNull()
            ?.get(TestIslandsTable.position)
            ?.value
            ?.let(IslandPosition::fromLong)
    }

    /**
     * Records a new test island for [tester] at the next position in the test rows, one that was never used, so its
     * chunks are generated from scratch.
     *
     * The island row gets an id chosen here instead of one from the id sequence, so player islands keep being
     * numbered (and placed) as before. Its owner is a placeholder: [tester] owns a player island already, and an
     * owner has only one island.
     */
    suspend fun create(tester: UUID): IslandPosition = suspendTransaction(database) {
        val first = longLiteral(TestIslands.FIRST_ID)
        val last = IslandsTable.select(IslandsTable.id)
            .where { IslandsTable.id greaterEq first }
            .orderBy(IslandsTable.id to SortOrder.DESC)
            .limit(1)
            .singleOrNull()
            ?.get(IslandsTable.id)
            ?.value
        val id = if (last == null) TestIslands.FIRST_ID else last + 1
        val position = IslandPosition.fromLong(id)

        val seed = Vanilife.getIslandsWorld().seed
        val spawn = position.defaultSpawnPosition(seed)
        IslandsTable.insert {
            it[IslandsTable.id] = EntityID(id, IslandsTable)
            it[IslandsTable.owner] = UUID.nameUUIDFromBytes("vanilife:test_island/$id".toByteArray())
            it[IslandsTable.displayName] = Component.text("Test #${id - TestIslands.FIRST_ID + 1}")
            // Spawn offsets are relative to the island center (see SpawnDataAccessor)
            it[IslandsTable.spawnOffsetX] = spawn.blockX() - position.centerBlockX() + 0.5
            it[IslandsTable.spawnOffsetY] = (IslandsWorld.SEA_LEVEL + 2).toDouble()
            it[IslandsTable.spawnOffsetZ] = spawn.blockZ() - position.centerBlockZ() + 0.5
            it[IslandsTable.spawnYaw] = position.defaultSpawnYaw(seed)
        }
        TestIslandsTable.insert {
            it[TestIslandsTable.position] = EntityID(id, IslandsTable)
            it[TestIslandsTable.tester] = tester
            it[TestIslandsTable.createdAtMillis] = System.currentTimeMillis()
        }
        position
    }
}
