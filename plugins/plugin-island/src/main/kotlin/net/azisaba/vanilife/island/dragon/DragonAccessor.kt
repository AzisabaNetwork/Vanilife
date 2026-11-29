package net.azisaba.vanilife.island.dragon

import net.azisaba.vanilife.island.IslandsTable
import net.azisaba.vanilife.world.IslandPosition
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.update

/**
 * Per-island "Dragon-Island" state (ported from PR #7 "ender dragon").
 *
 * An island becomes dragon-installed when the Ender Dragon is defeated on it. The state is reset at the season
 * reset, leaving a legacy ticket that can be redeemed later.
 */
interface DragonAccessor {
    val dragonInstalled: Boolean

    /** Preset key (see [DragonConfiguration.customPresets]) used for the air particles, or null. */
    val dragonPresetAir: String?

    /** Preset key used for the water surface particles, or null. */
    val dragonPresetWater: String?

    val dragonLegacyExists: Boolean

    val dragonLegacyBoostCredit: Int

    val dragonLegacyLastPresetAir: String?

    suspend fun dragonInstalled(installed: Boolean)

    suspend fun dragonPresetAir(preset: String?)

    suspend fun dragonPresetWater(preset: String?)

    suspend fun dragonLegacy(exists: Boolean, boostCredit: Int, lastPresetAir: String?)

    suspend fun bootstrapDragonData()

    companion object {
        fun fromDatabase(position: IslandPosition, database: Database): DragonAccessor =
            DragonAccessorImpl(position, database)
    }
}

private class DragonAccessorImpl(
    position: IslandPosition,
    private val database: Database,
) : DragonAccessor {
    private val positionId: Long = position.toLong()

    @Volatile
    private var cacheData: CacheData? = null

    override val dragonInstalled: Boolean
        get() = requireLoaded().installed

    override val dragonPresetAir: String?
        get() = requireLoaded().presetAir

    override val dragonPresetWater: String?
        get() = requireLoaded().presetWater

    override val dragonLegacyExists: Boolean
        get() = requireLoaded().legacyExists

    override val dragonLegacyBoostCredit: Int
        get() = requireLoaded().legacyBoostCredit

    override val dragonLegacyLastPresetAir: String?
        get() = requireLoaded().legacyLastPresetAir

    override suspend fun dragonInstalled(installed: Boolean) = suspendTransaction(database) {
        IslandsTable.update(where = { IslandsTable.id eq positionId }) {
            it[IslandsTable.dragonInstalled] = installed
        }
        cacheData = requireLoaded().copy(installed = installed)
    }

    override suspend fun dragonPresetAir(preset: String?) = suspendTransaction(database) {
        IslandsTable.update(where = { IslandsTable.id eq positionId }) {
            it[IslandsTable.dragonPresetAir] = preset
        }
        cacheData = requireLoaded().copy(presetAir = preset)
    }

    override suspend fun dragonPresetWater(preset: String?) = suspendTransaction(database) {
        IslandsTable.update(where = { IslandsTable.id eq positionId }) {
            it[IslandsTable.dragonPresetWater] = preset
        }
        cacheData = requireLoaded().copy(presetWater = preset)
    }

    override suspend fun dragonLegacy(exists: Boolean, boostCredit: Int, lastPresetAir: String?) = suspendTransaction(database) {
        IslandsTable.update(where = { IslandsTable.id eq positionId }) {
            it[IslandsTable.dragonLegacyExists] = exists
            it[IslandsTable.dragonLegacyBoostCredit] = boostCredit
            it[IslandsTable.dragonLegacyLastPresetAir] = lastPresetAir
        }
        cacheData = requireLoaded().copy(legacyExists = exists, legacyBoostCredit = boostCredit, legacyLastPresetAir = lastPresetAir)
    }

    override suspend fun bootstrapDragonData() = suspendTransaction(database) {
        val row = IslandsTable.select(
            IslandsTable.dragonInstalled,
            IslandsTable.dragonPresetAir,
            IslandsTable.dragonPresetWater,
            IslandsTable.dragonLegacyExists,
            IslandsTable.dragonLegacyBoostCredit,
            IslandsTable.dragonLegacyLastPresetAir,
        )
            .where { IslandsTable.id eq positionId }
            .single()

        cacheData = CacheData(
            installed = row[IslandsTable.dragonInstalled],
            presetAir = row[IslandsTable.dragonPresetAir],
            presetWater = row[IslandsTable.dragonPresetWater],
            legacyExists = row[IslandsTable.dragonLegacyExists],
            legacyBoostCredit = row[IslandsTable.dragonLegacyBoostCredit],
            legacyLastPresetAir = row[IslandsTable.dragonLegacyLastPresetAir],
        )
    }

    private fun requireLoaded(): CacheData = cacheData
        ?: throw IllegalStateException("Dragon data has not yet been loaded")

    private data class CacheData(
        val installed: Boolean,
        val presetAir: String?,
        val presetWater: String?,
        val legacyExists: Boolean,
        val legacyBoostCredit: Int,
        val legacyLastPresetAir: String?,
    )
}
