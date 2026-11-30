package net.azisaba.vanilife.fishing.book

import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.fishing.FishType
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.time.LocalDate

/**
 * Per-player record of caught fish, shown in the fish book.
 *
 * Stored in the player's persistent data container as `vanilife:fishing_log`, holding one container per fish
 * (keyed by the fish's server item key) with the catch count and the day of the first catch.
 * Must be accessed on the player's owning thread.
 */
object FishingLog {
    private val LOG_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "fishing_log")
    private val COUNT_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "count")
    private val FIRST_CAUGHT_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "first_caught")

    data class Entry(val count: Int, val firstCaught: LocalDate)

    /**
     * Records a catch of [fishType].
     *
     * @return true if this is the first time the player caught this fish
     */
    fun record(player: Player, fishType: FishType, today: LocalDate = LocalDate.now()): Boolean {
        val root = player.persistentDataContainer
        val log = root.get(LOG_KEY, PersistentDataType.TAG_CONTAINER) ?: root.adapterContext.newPersistentDataContainer()
        val fishKey = fishType.logKey()
        val previous = log.get(fishKey, PersistentDataType.TAG_CONTAINER)?.toEntry()

        val entry = log.adapterContext.newPersistentDataContainer().apply {
            set(COUNT_KEY, PersistentDataType.INTEGER, (previous?.count ?: 0) + 1)
            set(FIRST_CAUGHT_KEY, PersistentDataType.LONG, (previous?.firstCaught ?: today).toEpochDay())
        }
        log.set(fishKey, PersistentDataType.TAG_CONTAINER, entry)
        root.set(LOG_KEY, PersistentDataType.TAG_CONTAINER, log)
        return previous == null
    }

    fun entry(player: Player, fishType: FishType): Entry? = player.persistentDataContainer
        .get(LOG_KEY, PersistentDataType.TAG_CONTAINER)
        ?.get(fishType.logKey(), PersistentDataType.TAG_CONTAINER)
        ?.toEntry()

    private fun FishType.logKey(): NamespacedKey = NamespacedKey(item.key().namespace(), item.key().value())

    private fun PersistentDataContainer.toEntry(): Entry? {
        val count = get(COUNT_KEY, PersistentDataType.INTEGER) ?: return null
        val firstCaught = get(FIRST_CAUGHT_KEY, PersistentDataType.LONG) ?: return null
        return Entry(count, LocalDate.ofEpochDay(firstCaught))
    }
}
