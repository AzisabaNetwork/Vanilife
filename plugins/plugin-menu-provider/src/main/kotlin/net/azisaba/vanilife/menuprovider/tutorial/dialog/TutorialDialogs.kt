package net.azisaba.vanilife.menuprovider.tutorial.dialog

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.menuprovider.dialog.MenuDialog
import net.azisaba.vanilife.menuprovider.tutorial.TutorialManager
import net.azisaba.vanilife.menuprovider.tutorial.TutorialRewards
import net.azisaba.vanilife.menuprovider.tutorial.TutorialStatus
import net.azisaba.vanilife.menuprovider.tutorial.TutorialStep
import net.azisaba.vanilife.menuprovider.tutorial.TutorialTranslations
import net.azisaba.vanilife.menuprovider.tutorial.paragraph
import net.azisaba.vanilife.menuprovider.tutorial.playerHead
import net.azisaba.vanilife.menuprovider.tutorial.progressBar
import net.azisaba.vanilife.menuprovider.tutorial.quickActionsKey
import net.azisaba.vanilife.menuprovider.tutorial.sprite
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Dialogs that depend on the player (their name, head or tutorial progress), so they are built on demand.
 *
 * Dialogs whose buttons always answer with another dialog use [DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE],
 * so the client shows a short waiting screen instead of flickering back to the game between dialogs.
 * Every button of such a dialog must therefore respond with a dialog or close it explicitly.
 */
internal object TutorialDialogs : KoinComponent {
    private const val BODY_WIDTH: Int = 300

    private val manager: TutorialManager by inject()

    private val callbackOptions: ClickCallback.Options = ClickCallback.Options.builder()
        .uses(ClickCallback.UNLIMITED_USES)
        .lifetime(ClickCallback.DEFAULT_LIFETIME)
        .build()

    val MENU_LABEL: Component = Component.text()
        .append(sprite(Key.key("block/oak_sapling")))
        .appendSpace()
        .append(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_MENU_TUTORIAL))
        .build()

    fun welcome(player: Player): Dialog = Dialog.create { builder ->
        val title = title(Key.key("block/oak_sapling"), Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME))
        builder.empty()
            .base(
                DialogBase.builder(title)
                    .pause(false)
                    .afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
                    .body(
                        listOf(
                            DialogBody.plainMessage(
                                Component.text()
                                    .append(playerHead(player))
                                    .appendSpace()
                                    .append(
                                        Component.translatable(
                                            TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_GREETING,
                                            NamedTextColor.WHITE,
                                            Component.text(player.name, NamedTextColor.YELLOW),
                                        )
                                    )
                                    .build(),
                                BODY_WIDTH,
                            ),
                            DialogBody.plainMessage(
                                Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_BODY),
                                BODY_WIDTH,
                            ),
                            DialogBody.plainMessage(
                                paragraph(
                                    Key.key("block/lantern"),
                                    Component.translatable(
                                        TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_MENU_HINT,
                                        NamedTextColor.GRAY,
                                        quickActionsKey(),
                                    ),
                                ),
                                BODY_WIDTH,
                            ),
                        )
                    )
                    .build()
            )
            .type(
                DialogType.multiAction(
                    listOf(
                        button(
                            Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_START, NamedTextColor.GREEN),
                            Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_START_TOOLTIP),
                        ) { manager.start(it) },
                        guideButton(),
                    )
                )
                    .exitAction(
                        button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_LATER)) {
                            it.closeDialog()
                            manager.sendReminder(it, TutorialTranslations.CHAT_VANILIFE_TUTORIAL_REMINDER)
                        }
                    )
                    .columns(1)
                    .build()
            )
    }

    /** Explains a single step. Closing it simply returns to the game. */
    fun step(player: Player, step: TutorialStep, progress: Int): Dialog = Dialog.create { builder ->
        val title = Component.text()
            .append(sprite(step.sprite))
            .appendSpace()
            .append(
                Component.translatable(
                    TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STEP,
                    NamedTextColor.GOLD,
                    Component.text(step.number.toString()),
                    Component.text(TutorialStep.COUNT.toString()),
                )
            )
            .appendSpace()
            .append(Component.translatable(step.objectiveKey, NamedTextColor.WHITE))
            .build()

        builder.empty()
            .base(
                DialogBase.builder(title)
                    .pause(false)
                    .body(
                        listOf(
                            DialogBody.item(ItemStack.of(step.icon))
                                .description(
                                    DialogBody.plainMessage(
                                        Component.translatable(step.descriptionKey, quickActionsKey()),
                                        BODY_WIDTH - 40,
                                    )
                                )
                                .showDecorations(false)
                                .showTooltip(false)
                                .build(),
                            DialogBody.plainMessage(
                                paragraph(Key.key("block/lantern"), Component.translatable(step.hintKey, NamedTextColor.GRAY)),
                                BODY_WIDTH,
                            ),
                            DialogBody.plainMessage(progressLine(step, progress), BODY_WIDTH),
                        ) + rewardBody(
                            TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STEP_REWARD,
                            manager.rewards.stepItems(step),
                            manager.rewards.hasClaimed(player, step.name),
                        )
                    )
                    .build()
            )
            .type(
                DialogType.notice(
                    ActionButton.builder(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STEP_OK, NamedTextColor.GREEN))
                        .build()
                )
            )
    }

    /** Overview opened from the menu or `/tutorial`; its content depends on the player's status. */
    fun status(player: Player, status: TutorialStatus): Dialog = Dialog.create { builder ->
        val title = title(Key.key("block/oak_sapling"), Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS))

        val body = when (status) {
            is TutorialStatus.InProgress -> listOf(
                DialogBody.plainMessage(
                    Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_CURRENT, NamedTextColor.GRAY),
                    BODY_WIDTH,
                ),
                DialogBody.plainMessage(
                    paragraph(
                        status.step.sprite,
                        Component.text()
                            .append(
                                Component.translatable(
                                    TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STEP,
                                    NamedTextColor.GOLD,
                                    Component.text(status.step.number.toString()),
                                    Component.text(TutorialStep.COUNT.toString()),
                                )
                            )
                            .appendSpace()
                            .append(Component.translatable(status.step.objectiveKey, NamedTextColor.WHITE))
                            .build(),
                    ),
                    BODY_WIDTH,
                ),
                DialogBody.plainMessage(progressLine(status.step, status.progress), BODY_WIDTH),
            )
            TutorialStatus.Completed -> listOf(statusMessage(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_COMPLETED))
            TutorialStatus.Skipped -> listOf(statusMessage(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_SKIPPED))
            TutorialStatus.NotStarted, TutorialStatus.Pending ->
                listOf(statusMessage(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_PENDING))
        } + rewardBody(
            TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_COMPLETION_REWARD,
            manager.rewards.completionItems(),
            manager.rewards.hasClaimed(player, TutorialRewards.COMPLETE),
        )

        val actions = when (status) {
            is TutorialStatus.InProgress -> listOf(
                button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_SHOW_STEP, NamedTextColor.GREEN)) {
                    manager.openCurrentStep(it)
                },
                guideButton(),
                button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_RESTART)) { manager.start(it) },
                button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_SKIP, NamedTextColor.GRAY)) {
                    it.showDialog(skipConfirmation())
                },
            )
            TutorialStatus.Completed, TutorialStatus.Skipped -> listOf(
                button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_RESTART, NamedTextColor.GREEN)) {
                    manager.start(it)
                },
                guideButton(),
            )
            TutorialStatus.NotStarted, TutorialStatus.Pending -> listOf(
                button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_START, NamedTextColor.GREEN)) {
                    manager.start(it)
                },
                guideButton(),
                button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_SKIP, NamedTextColor.GRAY)) {
                    it.showDialog(skipConfirmation())
                },
            )
        }

        builder.empty()
            .base(
                DialogBase.builder(title)
                    .pause(false)
                    .afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
                    .body(body)
                    .build()
            )
            .type(
                DialogType.multiAction(actions)
                    .exitAction(MenuDialog.backToMenuButton())
                    .columns(1)
                    .build()
            )
    }

    fun skipConfirmation(): Dialog = Dialog.create { builder ->
        builder.empty()
            .base(
                DialogBase.builder(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_SKIP))
                    .pause(false)
                    .afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
                    .body(
                        listOf(
                            DialogBody.plainMessage(
                                Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_SKIP_BODY),
                                BODY_WIDTH,
                            )
                        )
                    )
                    .build()
            )
            .type(
                DialogType.confirmation(
                    button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_SKIP_YES, NamedTextColor.RED)) {
                        it.closeDialog()
                        manager.skip(it)
                    },
                    button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_SKIP_NO, NamedTextColor.GREEN)) {
                        manager.openStatus(it)
                    },
                )
            )
    }

    fun complete(player: Player): Dialog = Dialog.create { builder ->
        val title = title(Key.key("block/gold_block"), Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_COMPLETE))
        builder.empty()
            .base(
                DialogBase.builder(title)
                    .pause(false)
                    .afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
                    .body(
                        listOf(
                            DialogBody.plainMessage(
                                Component.text()
                                    .append(playerHead(player))
                                    .appendSpace()
                                    .append(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_COMPLETE_BODY))
                                    .build(),
                                BODY_WIDTH,
                            ),
                            DialogBody.plainMessage(
                                Component.translatable(
                                    TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_COMPLETE_GOALS,
                                    NamedTextColor.GOLD,
                                    TextDecoration.BOLD,
                                ),
                                BODY_WIDTH,
                            ),
                            DialogBody.plainMessage(GuideDialogs.featureList(), BODY_WIDTH),
                        )
                    )
                    .build()
            )
            .type(
                DialogType.multiAction(listOf(guideButton()))
                    .exitAction(
                        button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_COMPLETE_CLOSE, NamedTextColor.GREEN)) {
                            it.closeDialog()
                        }
                    )
                    .columns(1)
                    .build()
            )
    }

    private fun title(icon: Key, text: Component): Component = Component.text()
        .append(sprite(icon))
        .appendSpace()
        .append(text)
        .build()

    /** The items a step (or the whole tutorial) gives, one row each with the item icon; nothing when there is no reward. */
    private fun rewardBody(headerKey: String, items: List<ItemStack>, claimed: Boolean): List<DialogBody> {
        if (items.isEmpty()) return emptyList()
        val header = Component.text()
            .append(sprite(Key.key("block/chest_front")))
            .appendSpace()
            .append(Component.translatable(headerKey, if (claimed) NamedTextColor.GRAY else NamedTextColor.GOLD))
        if (claimed) {
            header.append(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_REWARD_CLAIMED, NamedTextColor.GRAY))
        }
        return listOf(DialogBody.plainMessage(header.build(), BODY_WIDTH)) + items.map { item ->
            DialogBody.item(item)
                .description(
                    DialogBody.plainMessage(
                        TutorialRewards.itemLabel(item).color(if (claimed) NamedTextColor.GRAY else NamedTextColor.WHITE),
                        BODY_WIDTH - 40,
                    )
                )
                .showDecorations(true)
                .showTooltip(true)
                .build()
        }
    }

    private fun statusMessage(key: String): DialogBody = DialogBody.plainMessage(Component.translatable(key), BODY_WIDTH)

    private fun progressLine(step: TutorialStep, progress: Int): Component = Component.translatable(
        TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STEP_PROGRESS,
        NamedTextColor.GRAY,
        progressBar(progress, step.goal),
        Component.text(progress.toString(), NamedTextColor.WHITE),
        Component.text(step.goal.toString(), NamedTextColor.WHITE),
    )

    private fun guideButton(): ActionButton = button(
        Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_STATUS_GUIDE, NamedTextColor.AQUA)
    ) { GuideDialogs.showGuide(it) }

    private fun button(label: Component, tooltip: Component? = null, onClick: (Player) -> Unit): ActionButton =
        ActionButton.builder(label)
            .tooltip(tooltip)
            .action(
                DialogAction.customClick(
                    { _, audience ->
                        val player = audience as? Player ?: return@customClick
                        onClick(player)
                    },
                    callbackOptions,
                )
            )
            .build()
}
