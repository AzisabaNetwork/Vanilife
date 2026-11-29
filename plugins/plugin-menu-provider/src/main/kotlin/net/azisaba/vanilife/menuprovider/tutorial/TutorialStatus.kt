package net.azisaba.vanilife.menuprovider.tutorial

import net.azisaba.vanilife.Vanilife
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType

internal sealed interface TutorialStatus {
    /** The player has never been offered the tutorial. */
    data object NotStarted : TutorialStatus

    /** The tutorial was offered (welcome dialog / announcement) but not started yet. */
    data object Pending : TutorialStatus

    data class InProgress(val step: TutorialStep, val progress: Int) : TutorialStatus

    data object Completed : TutorialStatus

    data object Skipped : TutorialStatus
}

/**
 * Persists the tutorial status in the player's PDC so it survives restarts without a database table.
 *
 * Must only be used from the player's owning thread.
 */
internal object TutorialStorage {
    private val STATE_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "tutorial_state")
    private val PROGRESS_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "tutorial_progress")

    private const val PENDING: String = "pending"
    private const val COMPLETED: String = "completed"
    private const val SKIPPED: String = "skipped"

    fun read(player: Player): TutorialStatus {
        val container = player.persistentDataContainer
        val state = container.get(STATE_KEY, PersistentDataType.STRING) ?: return TutorialStatus.NotStarted
        return when (state) {
            PENDING -> TutorialStatus.Pending
            COMPLETED -> TutorialStatus.Completed
            SKIPPED -> TutorialStatus.Skipped
            else -> TutorialStep.entries.firstOrNull { it.name == state }
                ?.let { step ->
                    TutorialStatus.InProgress(
                        step,
                        container.getOrDefault(PROGRESS_KEY, PersistentDataType.INTEGER, 0).coerceIn(0, step.goal),
                    )
                }
                ?: TutorialStatus.NotStarted
        }
    }

    fun write(player: Player, status: TutorialStatus) {
        val container = player.persistentDataContainer
        when (status) {
            TutorialStatus.NotStarted -> {
                container.remove(STATE_KEY)
                container.remove(PROGRESS_KEY)
            }
            TutorialStatus.Pending -> setState(player, PENDING)
            TutorialStatus.Completed -> setState(player, COMPLETED)
            TutorialStatus.Skipped -> setState(player, SKIPPED)
            is TutorialStatus.InProgress -> {
                container.set(STATE_KEY, PersistentDataType.STRING, status.step.name)
                container.set(PROGRESS_KEY, PersistentDataType.INTEGER, status.progress)
            }
        }
    }

    private fun setState(player: Player, state: String) {
        player.persistentDataContainer.set(STATE_KEY, PersistentDataType.STRING, state)
        player.persistentDataContainer.remove(PROGRESS_KEY)
    }
}
