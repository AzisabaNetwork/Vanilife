package net.azisaba.vanilife.island.festival

/** A donation that reached the server; see [IslandFestival.donate]. */
data class FestivalDonation(
    /** Where it came from, e.g. [SOURCE_STRIPE] or [SOURCE_COMMAND]. */
    val source: String,
    /** Id given by the payment service; donations with the same source and id are counted once. */
    val externalId: String?,
    /** Name to thank, already passed through [sanitizeName]; null for anonymous supporters. */
    val supporterName: String?,
    val amount: Long,
) {
    companion object {
        const val MAX_NAME_LENGTH: Int = 32
        const val SOURCE_COMMAND: String = "command"
        const val SOURCE_STRIPE: String = "stripe"

        /**
         * Cleans a name given by a payment service or a command: drops control and formatting characters, trims it
         * and cuts it to [MAX_NAME_LENGTH]. Blank names and `-` mean the supporter stays anonymous (null).
         */
        fun sanitizeName(raw: String?): String? {
            val cleaned = raw.orEmpty()
                .filterNot { it.isISOControl() || it == '\u00A7' || Character.getType(it) == Character.FORMAT.toInt() }
                .trim()
                .take(MAX_NAME_LENGTH)
                .trim()
            return cleaned.takeUnless { it.isEmpty() || it == "-" }
        }

        /** `1.5` stays `1.5`, `2.0` becomes `2`. */
        fun formatMultiplier(multiplier: Double): String {
            val rounded = Math.round(multiplier * 100) / 100.0
            return if (rounded == Math.floor(rounded)) rounded.toLong().toString() else rounded.toString()
        }
    }
}
