package net.azisaba.vanilife.island.likes

import net.azisaba.vanilife.island.IslandsTable
import net.azisaba.vanilife.world.IslandPosition
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDate
import java.util.*

interface LikeAccessor {
    /** How many likes the island has received in total. */
    val likes: Int

    /**
     * Records a like from [liker]. Each player can like an island once a day.
     *
     * @return false if [liker] already liked the island [today]
     */
    suspend fun like(liker: UUID, today: LocalDate = LocalDate.now()): Boolean

    /** True if [liker] already liked the island [today]. */
    suspend fun hasLiked(liker: UUID, today: LocalDate = LocalDate.now()): Boolean

    @ApiStatus.Internal
    suspend fun bootstrapLikes()

    companion object {
        fun fromDatabase(position: IslandPosition, database: Database): LikeAccessor = LikeAccessorImpl(position, database)
    }
}

private class LikeAccessorImpl(position: IslandPosition, private val database: Database) : LikeAccessor {
    private val positionId: Long = position.toLong()

    @Volatile
    private var cachedLikes: Int? = null

    override val likes: Int
        get() = cachedLikes ?: throw IllegalStateException("Likes have not yet been loaded")

    override suspend fun like(liker: UUID, today: LocalDate): Boolean = suspendTransaction(database) {
        val day = today.toEpochDay()
        val lastLikedDay = lastLikedDay(liker)
        if (lastLikedDay == day) return@suspendTransaction false

        if (lastLikedDay == null) {
            IslandLikesTable.insert {
                it[IslandLikesTable.position] = positionId
                it[IslandLikesTable.liker] = liker
                it[IslandLikesTable.lastLikedDay] = day
            }
        } else {
            IslandLikesTable.update(where = { (IslandLikesTable.position eq positionId) and (IslandLikesTable.liker eq liker) }) {
                it[IslandLikesTable.lastLikedDay] = day
            }
        }

        // Incremented in SQL so concurrent likes from different players are all counted
        IslandsTable.update(where = { IslandsTable.id eq positionId }) {
            it[IslandsTable.likes] = IslandsTable.likes + 1
        }
        cachedLikes = IslandsTable.select(IslandsTable.likes)
            .where { IslandsTable.id eq positionId }
            .single()[IslandsTable.likes]
        true
    }

    override suspend fun hasLiked(liker: UUID, today: LocalDate): Boolean = suspendTransaction(database) {
        lastLikedDay(liker) == today.toEpochDay()
    }

    override suspend fun bootstrapLikes() = suspendTransaction(database) {
        cachedLikes = IslandsTable.select(IslandsTable.likes)
            .where { IslandsTable.id eq positionId }
            .single()[IslandsTable.likes]
    }

    private fun lastLikedDay(liker: UUID): Long? = IslandLikesTable.select(IslandLikesTable.lastLikedDay)
        .where { (IslandLikesTable.position eq positionId) and (IslandLikesTable.liker eq liker) }
        .singleOrNull()
        ?.get(IslandLikesTable.lastLikedDay)
}
