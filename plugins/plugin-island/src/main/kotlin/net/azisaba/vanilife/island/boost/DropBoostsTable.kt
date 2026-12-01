package net.azisaba.vanilife.island.boost

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table

/** Every drop boost that was started, kept after it ends. */
internal object DropBoostsTable : Table("drop_boosts") {
    val id: Column<Long> = long("id").autoIncrement()

    /** Id of the scroll that started the boost, so a copied scroll cannot be used again; null for console boosts. */
    val scrollId: Column<String?> = varchar("scroll_id", 36).nullable().uniqueIndex()

    val activatedBy: Column<String?> = varchar("activated_by", 32).nullable()

    val percent: Column<Int> = integer("percent")

    val startsAtMillis: Column<Long> = long("starts_at_millis")

    val endsAtMillis: Column<Long> = long("ends_at_millis")

    override val primaryKey: PrimaryKey = PrimaryKey(id)
}
