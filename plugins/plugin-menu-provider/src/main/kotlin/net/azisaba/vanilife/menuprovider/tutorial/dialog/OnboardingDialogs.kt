package net.azisaba.vanilife.menuprovider.tutorial.dialog

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.TypedKey
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry
import io.papermc.paper.registry.data.dialog.action.DialogAction
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.menuprovider.tutorial.OnboardingPage
import net.azisaba.vanilife.menuprovider.tutorial.TutorialTranslations
import net.azisaba.vanilife.menuprovider.tutorial.paragraph
import net.azisaba.vanilife.menuprovider.tutorial.playerHead
import net.azisaba.vanilife.menuprovider.tutorial.quickActionsKey
import net.azisaba.vanilife.menuprovider.tutorial.sprite
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.entity.Player

/**
 * The picture-book style popup shown to first-time players.
 *
 * Every button sends a fixed custom click ID (handled by [net.azisaba.vanilife.menuprovider.tutorial.TutorialManager.handleClick])
 * instead of a callback, because the first page is also registered in the dialog registry for the guidebook and
 * callbacks created at bootstrap expire. The dialogs wait for a response, so each of those IDs either opens another
 * dialog or closes the current one.
 */
internal object OnboardingDialogs {
    /** Slightly wider than the 256 px image so its strips never wrap. */
    private const val BODY_WIDTH: Int = 264

    val GUIDE_KEY: TypedKey<Dialog> = RegistryKey.DIALOG.typedKey(Key.key(Vanilife.NAMESPACE, "guide/onboarding"))

    val START_KEY: Key = Key.key(Vanilife.NAMESPACE, "onboarding/start")
    val CLOSE_KEY: Key = Key.key(Vanilife.NAMESPACE, "onboarding/close")

    /** Builds [page] on demand. With [greeted], the first page greets that player by name and face. */
    fun page(page: OnboardingPage, greeted: Player? = null): Dialog = Dialog.create { builder ->
        build(builder.empty(), page, greeted)
    }

    /** The first page without the greeting, listed in the guidebook. Must not use ItemStacks (bootstrap). */
    fun bootstrap(builder: DialogRegistryEntry.Builder) {
        build(builder, OnboardingPage.FIRST, null)
    }

    private fun build(builder: DialogRegistryEntry.Builder, page: OnboardingPage, greeted: Player?) {
        val title = Component.text()
            .append(sprite(page.icon))
            .appendSpace()
            .append(Component.translatable(page.titleKey).decorate(TextDecoration.BOLD))
            .build()

        val body = buildList<DialogBody> {
            if (greeted != null && page.isFirst) {
                add(
                    DialogBody.plainMessage(
                        Component.text()
                            .append(playerHead(greeted))
                            .appendSpace()
                            .append(
                                Component.translatable(
                                    TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_GREETING,
                                    NamedTextColor.WHITE,
                                    Component.text(greeted.name, NamedTextColor.YELLOW),
                                )
                            )
                            .build(),
                        BODY_WIDTH,
                    )
                )
            }
            add(DialogBody.plainMessage(page.image(), BODY_WIDTH))
            add(DialogBody.plainMessage(Component.translatable(page.bodyKey), BODY_WIDTH))
            if (page.isLast) {
                add(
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
                    )
                )
            }
            add(DialogBody.plainMessage(pageIndicator(page), BODY_WIDTH))
        }

        val buttons = buildList {
            page.previous()?.let { previous ->
                add(button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_ONBOARDING_BACK), previous.clickKey))
            }
            val next = page.next()
            if (next != null) {
                add(button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_ONBOARDING_NEXT, NamedTextColor.GREEN), next.clickKey))
            } else {
                add(
                    button(
                        Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_START, NamedTextColor.GREEN),
                        START_KEY,
                        Component.translatable(TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_WELCOME_START_TOOLTIP),
                    )
                )
            }
        }

        builder
            .base(
                DialogBase.builder(title)
                    .externalTitle(
                        Component.text()
                            .append(sprite(OnboardingPage.FIRST.icon))
                            .appendSpace()
                            .append(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_ONBOARDING))
                            .build()
                    )
                    .pause(false)
                    .afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
                    .body(body)
                    .build()
            )
            .type(
                DialogType.multiAction(buttons)
                    // Also sent when the dialog is closed with Esc
                    .exitAction(button(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_ONBOARDING_CLOSE), CLOSE_KEY))
                    .columns(2)
                    .build()
            )
    }

    /** `● ○ ○ ○`: the current page in white, the others in dark gray. */
    private fun pageIndicator(current: OnboardingPage): Component {
        val builder = Component.text()
        OnboardingPage.entries.forEachIndexed { index, page ->
            if (index > 0) builder.appendSpace()
            builder.append(
                if (page == current) Component.text("●", NamedTextColor.WHITE) else Component.text("○", NamedTextColor.DARK_GRAY)
            )
        }
        return builder.build()
    }

    private fun button(label: Component, key: Key, tooltip: Component? = null): ActionButton = ActionButton.builder(label)
        .tooltip(tooltip)
        .action(DialogAction.customClick(key, null))
        .build()
}
