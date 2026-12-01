package net.azisaba.vanilife.island.festival

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table

/** Every donation that reached the server. */
internal object FestivalDonationsTable : Table("festival_donations") {
    val id: Column<Long> = long("id").autoIncrement()

    /** Where the donation came from, e.g. `stripe` or `command`. */
    val origin: Column<String> = varchar("source", 16)

    /** Id given by the payment service, so a retried notification is only counted once. */
    val externalId: Column<String?> = varchar("external_id", 128).nullable()

    /** Name the supporter chose to show; null for anonymous supporters. */
    val supporterName: Column<String?> = varchar("supporter_name", FestivalDonation.MAX_NAME_LENGTH).nullable()

    val amount: Column<Long> = long("amount")

    val donatedAtMillis: Column<Long> = long("donated_at_millis")

    override val primaryKey: PrimaryKey = PrimaryKey(id)

    init {
        uniqueIndex(origin, externalId)
    }
}

/** The single row holding the gauge ([FestivalGauge]). */
internal object FestivalStateTable : Table("festival_state") {
    val id: Column<Int> = integer("id")

    val progress: Column<Long> = long("progress")

    val endsAtMillis: Column<Long> = long("ends_at_millis")

    val festivals: Column<Int> = integer("festivals").default(0)

    override val primaryKey: PrimaryKey = PrimaryKey(id)

    const val ROW_ID: Int = 1
}
