package net.azisaba.vanilife.menuprovider.tutorial

import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.menuprovider.tutorial.dialog.OnboardingDialogs
import net.azisaba.vanilife.menuprovider.tutorial.dialog.TutorialDialogs
import net.azisaba.vanilife.world.IslandsWorld
import net.azisaba.vanilife.world.ResourceWorld
import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.key.Key
import net.kyori.adventure.nbt.api.BinaryTagHolder
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.title.Title
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.time.Duration
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks each player's tutorial progress and drives the boss bar, titles and dialogs.
 *
 * Public methods may be called from any thread: state changes are always hopped onto the player's
 * owning thread through the entity scheduler, because PDC access is region-bound on Folia.
 */
internal class TutorialManager(
    private val plugin: Plugin,
    private val config: ConfigurationHolder<TutorialConfiguration>,
) {
    private val bossBars: MutableMap<UUID, BossBar> = ConcurrentHashMap()

    val rewards: TutorialRewards = TutorialRewards(plugin, config)

    val worldIntroduction: WorldIntroduction = WorldIntroduction(plugin, config)

    val isEnabled: Boolean
        get() = config.value().enabled

    fun handleJoin(player: Player) {
        if (!isEnabled) return

        onPlayerThread(player) {
            when (val status = TutorialStorage.read(player)) {
                TutorialStatus.NotStarted -> {
                    TutorialStorage.write(player, TutorialStatus.Pending)
                    if (player.hasPlayedBefore()) {
                        // Existing players get a gentle announcement instead of a dialog popping up
                        sendReminder(player, TutorialTranslations.CHAT_VANILIFE_TUTORIAL_ADDED)
                    } else {
                        player.scheduler.runDelayed(
                            plugin,
                            {
                                player.showDialog(
                                    if (config.value().showOnboarding) {
                                        OnboardingDialogs.page(OnboardingPage.FIRST, greeted = player)
                                    } else {
                                        TutorialDialogs.welcome(player)
                                    }
                                )
                            },
                            null,
                            config.value().welcomeDelayTicks.coerceAtLeast(1L),
                        )
                    }
                }
                TutorialStatus.Pending -> sendReminder(player, TutorialTranslations.CHAT_VANILIFE_TUTORIAL_REMINDER)
                is TutorialStatus.InProgress -> updateBossBar(player, status)
                TutorialStatus.Completed, TutorialStatus.Skipped -> Unit
            }

            // Periodic check: refreshes the boss bar and detects world-based steps even if a world change event was missed
            player.scheduler.runAtFixedRate(plugin, { tick(player) }, null, 40L, 40L)
        }
    }

    fun handleQuit(player: Player) {
        bossBars.remove(player.uniqueId)?.let(player::hideBossBar)
    }

    fun start(player: Player) {
        onPlayerThread(player) { startNow(player) }
    }

    /**
     * Handles the custom clicks sent by the chat links. They carry a fixed ID instead of a callback so they keep
     * working however long the message has been in the chat, and act on the player's current status.
     */
    fun handleClick(identifier: Key, player: Player): Boolean {
        when (identifier) {
            START_KEY -> onPlayerThread(player) {
                when (val status = TutorialStorage.read(player)) {
                    is TutorialStatus.InProgress -> player.showDialog(TutorialDialogs.step(player, status.step, status.progress))
                    TutorialStatus.Completed -> player.showDialog(TutorialDialogs.status(player, status))
                    else -> startNow(player)
                }
            }
            LATER_KEY -> onPlayerThread(player) {
                when (val status = TutorialStorage.read(player)) {
                    TutorialStatus.NotStarted, TutorialStatus.Pending -> player.showDialog(TutorialDialogs.skipConfirmation())
                    else -> player.showDialog(TutorialDialogs.status(player, status))
                }
            }
            OPEN_STEP_KEY -> openCurrentStep(player)
            OnboardingDialogs.START_KEY -> startFromOnboarding(player)
            OnboardingDialogs.CLOSE_KEY -> closeOnboarding(player)
            else -> {
                val page = OnboardingPage.byClickKey(identifier) ?: return false
                onPlayerThread(player) { player.showDialog(OnboardingDialogs.page(page)) }
            }
        }
        return true
    }

    /** "Start the tutorial" on the last onboarding page: picks up wherever the player currently is. */
    fun startFromOnboarding(player: Player) {
        onPlayerThread(player) {
            if (!isEnabled) {
                player.closeDialog()
                return@onPlayerThread
            }
            when (val status = TutorialStorage.read(player)) {
                TutorialStatus.NotStarted, TutorialStatus.Pending, TutorialStatus.Skipped -> startNow(player)
                is TutorialStatus.InProgress -> player.showDialog(TutorialDialogs.step(player, status.step, status.progress))
                TutorialStatus.Completed -> player.showDialog(TutorialDialogs.status(player, status))
            }
        }
    }

    /** "Close" (or Esc) on the onboarding popup. Players who have not started yet get the usual reminder. */
    fun closeOnboarding(player: Player) {
        onPlayerThread(player) {
            player.closeDialog()
            if (isEnabled && TutorialStorage.read(player) == TutorialStatus.Pending) {
                sendReminder(player, TutorialTranslations.CHAT_VANILIFE_TUTORIAL_REMINDER)
            }
        }
    }

    private fun startNow(player: Player) {
        val status = TutorialStatus.InProgress(TutorialStep.FIRST, 0)
        TutorialStorage.write(player, status)
        updateBossBar(player, status)
        player.playSound(Sound.sound(SoundEventKeys.BLOCK_NOTE_BLOCK_CHIME, Sound.Source.MASTER, 0.6f, 1.4f))
        player.showDialog(TutorialDialogs.step(player, status.step, status.progress))
        checkWorldSteps(player, status)
    }

    /** Opens the current step, or the overview when no step is in progress. */
    fun openCurrentStep(player: Player) {
        onPlayerThread(player) {
            when (val status = TutorialStorage.read(player)) {
                is TutorialStatus.InProgress -> player.showDialog(TutorialDialogs.step(player, status.step, status.progress))
                else -> player.showDialog(TutorialDialogs.status(player, status))
            }
        }
    }

    fun skip(player: Player) {
        onPlayerThread(player) {
            TutorialStorage.write(player, TutorialStatus.Skipped)
            hideBossBar(player)
            player.sendMessage(Component.translatable(TutorialTranslations.CHAT_VANILIFE_TUTORIAL_SKIPPED, NamedTextColor.GRAY))
        }
    }

    fun openStatus(player: Player) {
        onPlayerThread(player) {
            player.showDialog(TutorialDialogs.status(player, TutorialStorage.read(player)))
        }
    }

    /** Adds progress to [step] if it is the player's current step. */
    fun progress(player: Player, step: TutorialStep, amount: Int = 1) {
        if (!isEnabled) return
        onPlayerThread(player) { progressNow(player, step, amount) }
    }

    fun sendReminder(player: Player, messageKey: String) {
        player.sendMessage(
            Component.text()
                .append(Component.translatable(messageKey, NamedTextColor.YELLOW))
                .appendSpace()
                .append(
                    Component.translatable(TutorialTranslations.CHAT_VANILIFE_TUTORIAL_START, NamedTextColor.GREEN, TextDecoration.BOLD)
                        .hoverEvent(HoverEvent.showText(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_START_TOOLTIP)))
                        .clickEvent(ClickEvent.custom(START_KEY, EMPTY_PAYLOAD))
                )
                .appendSpace()
                .append(
                    Component.translatable(TutorialTranslations.CHAT_VANILIFE_TUTORIAL_LATER, NamedTextColor.GRAY)
                        .clickEvent(ClickEvent.custom(LATER_KEY, EMPTY_PAYLOAD))
                )
        )
    }

    private fun tick(player: Player) {
        if (!isEnabled) {
            hideBossBar(player)
            return
        }
        val status = TutorialStorage.read(player) as? TutorialStatus.InProgress
        if (status == null) {
            hideBossBar(player)
            return
        }
        updateBossBar(player, status)
        checkWorldSteps(player, status)
    }

    private fun checkWorldSteps(player: Player, status: TutorialStatus.InProgress) {
        val reached = when (status.step) {
            TutorialStep.VISIT_RESOURCE_WORLD -> player.world is ResourceWorld
            TutorialStep.RETURN_TO_ISLAND -> player.world is IslandsWorld
            else -> false
        }
        if (reached) progressNow(player, status.step, status.step.goal)
    }

    private fun progressNow(player: Player, step: TutorialStep, amount: Int) {
        val status = TutorialStorage.read(player) as? TutorialStatus.InProgress ?: return
        if (status.step != step) return

        val newProgress = (status.progress + amount).coerceAtMost(step.goal)
        if (newProgress >= step.goal) {
            completeStep(player, step)
            return
        }

        val updated = status.copy(progress = newProgress)
        TutorialStorage.write(player, updated)
        updateBossBar(player, updated)
        player.playSound(Sound.sound(SoundEventKeys.ENTITY_EXPERIENCE_ORB_PICKUP, Sound.Source.MASTER, 0.4f, 1.6f))
    }

    private fun completeStep(player: Player, step: TutorialStep) {
        // Hand out the reward before the next step shows up, so it is already in the inventory when needed
        rewards.grantStep(player, step)

        val next = step.next()
        if (next == null) {
            finish(player)
            return
        }

        val status = TutorialStatus.InProgress(next, 0)
        TutorialStorage.write(player, status)
        updateBossBar(player, status)

        player.showTitle(
            Title.title(
                Component.translatable(TutorialTranslations.TUTORIAL_VANILIFE_STEP_CLEAR, NamedTextColor.GOLD, TextDecoration.BOLD),
                Component.translatable(step.objectiveKey, NamedTextColor.WHITE),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1800), Duration.ofMillis(400)),
            )
        )
        player.playSound(Sound.sound(SoundEventKeys.ENTITY_PLAYER_LEVELUP, Sound.Source.MASTER, 0.7f, 1.2f))

        if (config.value().autoOpenStepDialog) {
            // Give the title a moment before the next explanation shows up
            player.scheduler.runDelayed(plugin, { player.showDialog(TutorialDialogs.step(player, next, 0)) }, null, 30L)
        } else {
            sendNextStep(player, next)
        }

        // The player may already be standing where the next step wants them to be
        checkWorldSteps(player, status)
    }

    private fun finish(player: Player) {
        TutorialStorage.write(player, TutorialStatus.Completed)
        hideBossBar(player)
        rewards.grantCompletion(player)

        player.showTitle(
            Title.title(
                Component.translatable(TutorialTranslations.TUTORIAL_VANILIFE_COMPLETE, NamedTextColor.GOLD, TextDecoration.BOLD),
                Component.translatable(TutorialTranslations.TUTORIAL_VANILIFE_COMPLETE_SUBTITLE, NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(3000), Duration.ofMillis(600)),
            )
        )
        player.playSound(Sound.sound(SoundEventKeys.UI_TOAST_CHALLENGE_COMPLETE, Sound.Source.MASTER, 0.8f, 1.0f))
        player.scheduler.runDelayed(plugin, { player.showDialog(TutorialDialogs.complete(player)) }, null, 60L)
    }

    private fun sendNextStep(player: Player, step: TutorialStep) {
        player.sendMessage(
            Component.text()
                .append(sprite(step.sprite))
                .appendSpace()
                .append(
                    Component.translatable(
                        TutorialTranslations.CHAT_VANILIFE_TUTORIAL_NEXT_STEP,
                        NamedTextColor.YELLOW,
                        Component.translatable(step.objectiveKey, NamedTextColor.WHITE),
                    )
                )
                .appendSpace()
                .append(
                    Component.translatable(TutorialTranslations.CHAT_VANILIFE_TUTORIAL_OPEN, NamedTextColor.AQUA)
                        .clickEvent(ClickEvent.custom(OPEN_STEP_KEY, EMPTY_PAYLOAD))
                )
        )
    }

    private fun updateBossBar(player: Player, status: TutorialStatus.InProgress) {
        if (!config.value().showBossBar) {
            hideBossBar(player)
            return
        }

        val name = Component.translatable(
            TutorialTranslations.TUTORIAL_VANILIFE_BOSSBAR,
            NamedTextColor.WHITE,
            Component.text(status.step.number.toString(), NamedTextColor.GOLD),
            Component.text(TutorialStep.COUNT.toString(), NamedTextColor.GOLD),
            Component.translatable(status.step.objectiveKey, NamedTextColor.YELLOW),
            Component.text(status.progress.toString()),
            Component.text(status.step.goal.toString()),
        )
        val progress = (status.progress.toFloat() / status.step.goal).coerceIn(0f, 1f)

        val bossBar = bossBars.computeIfAbsent(player.uniqueId) {
            BossBar.bossBar(name, progress, status.step.barColor, BossBar.Overlay.PROGRESS)
        }
        bossBar.name(name).progress(progress).color(status.step.barColor)
        player.showBossBar(bossBar)
    }

    private fun hideBossBar(player: Player) {
        bossBars.remove(player.uniqueId)?.let(player::hideBossBar)
    }

    private inline fun onPlayerThread(player: Player, crossinline block: () -> Unit) {
        player.scheduler.run(plugin, { block() }, null)
    }

    private companion object {
        val START_KEY: Key = Key.key(Vanilife.NAMESPACE, "tutorial/start")
        val LATER_KEY: Key = Key.key(Vanilife.NAMESPACE, "tutorial/later")
        val OPEN_STEP_KEY: Key = Key.key(Vanilife.NAMESPACE, "tutorial/open_step")
        val EMPTY_PAYLOAD: BinaryTagHolder = BinaryTagHolder.binaryTagHolder("{}")
    }
}
