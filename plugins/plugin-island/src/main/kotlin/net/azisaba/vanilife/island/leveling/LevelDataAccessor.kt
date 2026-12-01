package net.azisaba.vanilife.island.leveling

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.azisaba.vanilife.island.Island
import net.azisaba.vanilife.island.IslandsTable
import net.azisaba.vanilife.island.festival.FestivalEffects
import net.azisaba.vanilife.island.leveling.score.ScoreSource
import net.azisaba.vanilife.island.leveling.score.ScoringManager
import net.azisaba.vanilife.world.IslandPosition
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.update
import kotlin.math.floor

interface LevelDataAccessor {
    val level: Int

    val score: Double

    /** Stars earned after reaching [Island.MAX_LEVEL]: each star takes the configured star score. Never decreases. */
    val stars: Int

    suspend fun level(level: Int)

    suspend fun score(score: Double)

    /** Sets the number of stars directly, e.g. on a test island. Use [addStars] to turn score into stars. */
    suspend fun stars(stars: Int)

    /**
     * Adds the score of [source] to this island.
     *
     * @param bonusMultiplier extra multiplier on top of the source's own rule, e.g. for items in their peak season
     */
    suspend fun updateScore(source: ScoreSource, bonusMultiplier: Double = 1.0)

    /** Adds a fixed [amount] of score, e.g. a prize; it is not scaled by score sources or festivals. */
    suspend fun addScore(amount: Double)

    /**
     * Turns score into stars: adds as many stars as [scorePerStar] fits into the current score and keeps the rest
     * as progress toward the next star.
     *
     * @return the number of stars added
     */
    suspend fun addStars(scorePerStar: Double): Int

    @ApiStatus.Internal
    suspend fun bootstrapLevelData()

    companion object {
        fun fromDatabase(position: IslandPosition, database: Database): LevelDataAccessor =
            LevelDataAccessorImpl(position, database)
    }
}

private class LevelDataAccessorImpl(
    private val position: IslandPosition, private val database: Database,
) : LevelDataAccessor {
    override val level: Int
        get() = requireLoaded().level

    override val score: Double
        get() = requireLoaded().score

    override val stars: Int
        get() = requireLoaded().stars

    private var cacheData: CacheData? = null

    private val scoringManager: ScoringManager = ScoringManager()

    // Serializes the read-modify-write in updateScore so concurrent score events are not lost
    private val scoreMutex: Mutex = Mutex()

    override suspend fun level(level: Int) = suspendTransaction(database) {
        require(level in Island.MIN_LEVEL..Island.MAX_LEVEL) {
            "Island level must be between ${Island.MIN_LEVEL}..${Island.MAX_LEVEL}"
        }
        IslandsTable.update(where = { IslandsTable.id eq position.toLong() }) {
            it[IslandsTable.level] = level
            it[IslandsTable.score] = 0.0
        }
        cacheData = requireLoaded().copy(level = level, score = 0.0)
    }

    override suspend fun score(score: Double) = suspendTransaction(database) {
        IslandsTable.update(where = { IslandsTable.id eq position.toLong() }) {
            it[IslandsTable.score] = score
        }
        cacheData = requireLoaded().copy(score = score)
    }

    override suspend fun stars(stars: Int) = scoreMutex.withLock {
        require(stars >= 0) { "stars must be >= 0, but was $stars" }
        suspendTransaction(database) {
            IslandsTable.update(where = { IslandsTable.id eq position.toLong() }) {
                it[IslandsTable.stars] = stars
            }
        }
        cacheData = requireLoaded().copy(stars = stars)
    }

    override suspend fun updateScore(source: ScoreSource, bonusMultiplier: Double) = scoreMutex.withLock {
        val give = scoringManager.computeScore(source) * bonusMultiplier * FestivalEffects.scoreMultiplierAt(position)
        val newScore = score + give
        score(newScore)
    }

    override suspend fun addScore(amount: Double) = scoreMutex.withLock {
        score(score + amount)
    }

    override suspend fun addStars(scorePerStar: Double): Int = scoreMutex.withLock {
        require(scorePerStar > 0) { "scorePerStar must be > 0, but was $scorePerStar" }

        val current = requireLoaded()
        val gained = floor(current.score / scorePerStar).toInt()
        if (gained <= 0) return@withLock 0

        val newStars = current.stars + gained
        val newScore = current.score - gained * scorePerStar
        suspendTransaction(database) {
            IslandsTable.update(where = { IslandsTable.id eq position.toLong() }) {
                it[IslandsTable.stars] = newStars
                it[IslandsTable.score] = newScore
            }
        }
        cacheData = current.copy(stars = newStars, score = newScore)
        gained
    }

    override suspend fun bootstrapLevelData() = suspendTransaction(database) {
        val row = IslandsTable.select(IslandsTable.level, IslandsTable.score, IslandsTable.stars)
            .where { IslandsTable.id eq position.toLong() }
            .single()
        cacheData = CacheData(
            level = row[IslandsTable.level],
            score = row[IslandsTable.score],
            stars = row[IslandsTable.stars],
        )
    }

    private fun requireLoaded(): CacheData = cacheData
        ?: throw IllegalStateException("Level data has not yet been loaded")

    private data class CacheData(val level: Int, val score: Double, val stars: Int)
}
