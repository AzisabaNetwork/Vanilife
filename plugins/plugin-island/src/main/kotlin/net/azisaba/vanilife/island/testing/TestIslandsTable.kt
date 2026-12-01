package net.azisaba.vanilife.island.testing

import net.azisaba.vanilife.island.IslandsTable
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.java.javaUUID
import java.util.UUID

/** Who made each test island; see [TestIslands]. */
object TestIslandsTable : Table("test_islands") {
    val position: Column<EntityID<Long>> = reference("position", IslandsTable)

    val tester: Column<UUID> = javaUUID("tester").index()

    val createdAtMillis: Column<Long> = long("created_at_millis")

    override val primaryKey: PrimaryKey = PrimaryKey(position)
}
