package net.azisaba.vanilife.menuprovider.tutorial.dialog

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.data.dialog.ActionButton
import io.papermc.paper.registry.data.dialog.DialogBase
import io.papermc.paper.registry.data.dialog.DialogRegistryEntry
import io.papermc.paper.registry.data.dialog.body.DialogBody
import io.papermc.paper.registry.data.dialog.type.DialogType
import io.papermc.paper.registry.event.RegistryComposeEvent
import io.papermc.paper.registry.set.RegistrySet
import net.azisaba.vanilife.island.IslandFeature
import net.azisaba.vanilife.menuprovider.tutorial.GuideTopic
import net.azisaba.vanilife.menuprovider.tutorial.TutorialTranslations
import net.azisaba.vanilife.menuprovider.tutorial.paragraph
import net.azisaba.vanilife.menuprovider.tutorial.quickActionsKey
import net.azisaba.vanilife.menuprovider.tutorial.sprite
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.JoinConfiguration
import net.kyori.adventure.text.format.NamedTextColor

/**
 * The guidebook: a static set of dialogs registered in the dialog registry at bootstrap.
 *
 * Because they are registry entries, they can be put into the `#minecraft:quick_actions` and
 * `#minecraft:pause_screen_additions` dialog tags and are opened entirely client-side.
 * Note: ItemStacks cannot be created during bootstrap, so these dialogs use sprite object components for icons.
 */
internal object GuideDialogs {
    private const val BODY_WIDTH: Int = 300
    private val STARS_ICON: Key = Key.key("block/beacon")
    private val LIKES_ICON: Key = Key.key("block/pink_tulip")
    private val MOON_ICON: Key = Key.key("block/pearlescent_froglight_top")
    private val TREASURES_ICON: Key = Key.key("block/bamboo_stalk")
    private val GATHERING_ICON: Key = Key.key("block/campfire_log_lit")

    val TITLE: Component = Component.text()
        .append(sprite(Key.key("block/bookshelf")))
        .appendSpace()
        .append(Component.translatable(TutorialTranslations.DIALOG_VANILIFE_GUIDE))
        .build()

    fun bootstrap(event: RegistryComposeEvent<Dialog, DialogRegistryEntry.Builder>) {
        GuideTopic.entries.forEach { topic ->
            event.registry().register(topic.dialogKey) { builder -> topic(builder, topic) }
        }
        event.registry().register(OnboardingDialogs.GUIDE_KEY, OnboardingDialogs::bootstrap)
        event.registry().register(GuideTopic.GUIDE) { builder -> guide(builder) }
    }

    fun showGuide(audience: Audience) {
        audience.showDialog(RegistryAccess.registryAccess().getRegistry(RegistryKey.DIALOG).getOrThrow(GuideTopic.GUIDE))
    }

    private fun guide(builder: DialogRegistryEntry.Builder) {
        builder
            .base(
                DialogBase.builder(TITLE)
                    .externalTitle(TITLE.color(NamedTextColor.AQUA))
                    .pause(false)
                    // Keep the guide as the previous screen of the topic dialogs so their Back button returns here
                    .afterAction(DialogBase.DialogAfterAction.NONE)
                    .body(
                        listOf(
                            DialogBody.plainMessage(
                                Component.translatable(TutorialTranslations.DIALOG_VANILIFE_GUIDE_DESCRIPTION),
                                BODY_WIDTH,
                            )
                        )
                    )
                    .build()
            )
            .type(
                DialogType.dialogList(
                    // The onboarding popup comes first ("Getting started") so it can be read again at any time
                    RegistrySet.keySet(RegistryKey.DIALOG, listOf(OnboardingDialogs.GUIDE_KEY) + GuideTopic.entries.map(GuideTopic::dialogKey)),
                )
                    .columns(2)
                    .buttonWidth(150)
                    // No action: the client simply returns to the screen the guide was opened from
                    .exitAction(ActionButton.builder(Component.translatable("gui.done")).build())
                    .build()
            )
    }

    private fun topic(builder: DialogRegistryEntry.Builder, topic: GuideTopic) {
        val title = Component.text()
            .append(sprite(topic.icon))
            .appendSpace()
            .append(Component.translatable(topic.titleKey))
            .build()

        val body = buildList<DialogBody> {
            topic.paragraphIcons.forEachIndexed { index, icon ->
                // Every paragraph receives the quick actions key binding; only the ones that reference it use it
                add(
                    DialogBody.plainMessage(
                        paragraph(icon, Component.translatable(topic.paragraphKey(index), quickActionsKey())),
                        BODY_WIDTH,
                    )
                )
            }

            if (topic == GuideTopic.ISLAND) {
                add(DialogBody.plainMessage(featureList(), BODY_WIDTH))
                add(
                    DialogBody.plainMessage(
                        paragraph(STARS_ICON, Component.translatable(TutorialTranslations.DIALOG_VANILIFE_GUIDE_ISLAND_STARS)),
                        BODY_WIDTH,
                    )
                )
                add(
                    DialogBody.plainMessage(
                        paragraph(LIKES_ICON, Component.translatable(TutorialTranslations.DIALOG_VANILIFE_GUIDE_ISLAND_LIKES)),
                        BODY_WIDTH,
                    )
                )
                add(
                    DialogBody.plainMessage(
                        paragraph(MOON_ICON, Component.translatable(TutorialTranslations.DIALOG_VANILIFE_GUIDE_ISLAND_MOON)),
                        BODY_WIDTH,
                    )
                )
                add(
                    DialogBody.plainMessage(
                        paragraph(TREASURES_ICON, Component.translatable(TutorialTranslations.DIALOG_VANILIFE_GUIDE_ISLAND_FIVE_TREASURES)),
                        BODY_WIDTH,
                    )
                )
                add(
                    DialogBody.plainMessage(
                        paragraph(GATHERING_ICON, Component.translatable(TutorialTranslations.DIALOG_VANILIFE_GUIDE_ISLAND_GATHERING)),
                        BODY_WIDTH,
                    )
                )
            }
        }

        builder
            .base(
                DialogBase.builder(title)
                    .externalTitle(title)
                    .pause(false)
                    .body(body)
                    .build()
            )
            .type(
                // No action: the client returns to the previous screen (the guide) without a server round trip.
                // A server callback registered at bootstrap expires after a while, which used to drop players
                // back to the pause screen instead.
                DialogType.notice(ActionButton.builder(Component.translatable("gui.back")).build())
            )
    }

    /** One line per unlockable island feature, generated from [IslandFeature] so it never goes stale. */
    fun featureList(): Component = Component.join(
        JoinConfiguration.newlines(),
        IslandFeature.entries.map { feature ->
            Component.translatable(
                TutorialTranslations.DIALOG_VANILIFE_TUTORIAL_COMPLETE_FEATURE,
                NamedTextColor.GRAY,
                Component.text(feature.requiredLevel.toString(), NamedTextColor.GREEN),
                Component.translatable(feature, NamedTextColor.WHITE),
            )
        },
    )
}
