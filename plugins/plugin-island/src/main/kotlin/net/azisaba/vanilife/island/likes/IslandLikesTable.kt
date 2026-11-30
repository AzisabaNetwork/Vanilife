package net.azisaba.vanilife.island.likes

import net.azisaba.vanilife.island.IslandsTable
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.java.javaUUID
import java.util.*

/** The last day each player liked each island, to allow one like per island per day. */
object IslandLikesTable : Table("island_likes") {
    val position: Column<EntityID<Long>> = reference("position", IslandsTable)

    val liker: Column<UUID> = javaUUID("liker")

    // Epoch day in the server's time zone
    val lastLikedDay: Column<Long> = long("last_liked_day")

    override val primaryKey: PrimaryKey = PrimaryKey(position, liker)
}
