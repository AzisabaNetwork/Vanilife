package net.azisaba.vanilife.island

import net.azisaba.vanilife.world.IslandPosition
import net.kyori.adventure.text.Component
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.update
import java.util.*

interface PrimaryDataAccessor {
    val position: IslandPosition

    val owner: UUID

    val displayName: Component

    /** Whether the owner found all five impossible treasures, shown as a mark next to the island's level. */
    val fiveTreasures: Boolean

    suspend fun displayName(displayName: Component)

    /** Marks the island's owner as having found all five impossible treasures. */
    suspend fun completeFiveTreasures()

    @ApiStatus.Internal
    suspend fun bootstrapPrimaryData()

    companion object {
        fun fromDatabase(position: IslandPosition, database: Database): PrimaryDataAccessor =
            PrimaryDataAccessorImpl(position, database)
    }
}

private class PrimaryDataAccessorImpl(override val position: IslandPosition, private val database: Database) :
    PrimaryDataAccessor {
    override val owner: UUID
        get() = requireLoaded().owner

    override val displayName: Component
        get() = requireLoaded().displayName

    override val fiveTreasures: Boolean
        get() = requireLoaded().fiveTreasures

    private var cacheData: CacheData? = null

    private val positionId: Long = position.toLong()

    override suspend fun displayName(displayName: Component) = suspendTransaction(database) {
        requireLoaded()
        IslandsTable.update(where = { IslandsTable.id eq positionId }) {
            it[IslandsTable.displayName] = displayName
        }
        cacheData = requireLoaded().copy(displayName = displayName)
    }

    override suspend fun completeFiveTreasures() = suspendTransaction(database) {
        requireLoaded()
        IslandsTable.update(where = { IslandsTable.id eq positionId }) {
            it[IslandsTable.fiveTreasures] = true
        }
        cacheData = requireLoaded().copy(fiveTreasures = true)
    }

    override suspend fun bootstrapPrimaryData() = suspendTransaction(database) {
        val row = IslandsTable.select(IslandsTable.owner, IslandsTable.displayName, IslandsTable.fiveTreasures)
            .where { IslandsTable.id eq positionId }
            .single()
        cacheData = CacheData(
            owner = row[IslandsTable.owner],
            displayName = row[IslandsTable.displayName],
            fiveTreasures = row[IslandsTable.fiveTreasures],
        )
    }

    private fun requireLoaded(): CacheData =
        cacheData ?: throw IllegalStateException("Primary data has not yet been loaded")

    private data class CacheData(val owner: UUID, val displayName: Component, val fiveTreasures: Boolean)
}
