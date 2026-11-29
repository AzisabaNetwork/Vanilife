package net.azisaba.vanilife.menuprovider.tutorial

import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.`object`.ObjectContents
import org.bukkit.entity.Player

/** Key of the vanilla "Quick Actions" key binding (added together with dialogs). */
internal const val QUICK_ACTIONS_KEYBIND: String = "key.quickActions"

/**
 * An inline atlas sprite (object text component), e.g. `block/oak_log`.
 * Rendered by the client from its own texture atlas, so no resource pack glyphs are needed.
 */
internal fun sprite(sprite: Key): Component = Component.`object`(ObjectContents.sprite(sprite))
    .shadowColor(ShadowColor.none())

/** The player's own face rendered inline in text (object text component). */
internal fun playerHead(player: Player): Component = Component.`object`(ObjectContents.playerHead(player.uniqueId))
    .shadowColor(ShadowColor.none())

/** The key currently bound to Quick Actions, as configured on the client (e.g. "G"). */
internal fun quickActionsKey(): Component = Component.text()
    .append(Component.text("["))
    .append(Component.keybind(QUICK_ACTIONS_KEYBIND))
    .append(Component.text("]"))
    .color(NamedTextColor.YELLOW)
    .decorate(TextDecoration.BOLD)
    .build()

/** A paragraph prefixed with a sprite icon. */
internal fun paragraph(icon: Key, text: Component): Component = Component.text()
    .append(sprite(icon))
    .appendSpace()
    .append(text)
    .build()

/** A textual progress bar such as `■■■□□`. */
internal fun progressBar(progress: Int, goal: Int): Component {
    val filled = progress.coerceIn(0, goal)
    return Component.text()
        .append(Component.text("■".repeat(filled), NamedTextColor.GREEN))
        .append(Component.text("■".repeat(goal - filled), NamedTextColor.DARK_GRAY))
        .build()
}
