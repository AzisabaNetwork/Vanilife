package net.azisaba.vanilife.menuprovider.tutorial

import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.world.ResourceWorld
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin

/**
 * Tells players what the resource world is for when they arrive there, since the tutorial alone does not make
 * the difference between the island world and the resource world clear.
 *
 * The player's PDC remembers the UID of the resource world generation they were last told about: the first visit
 * gets the full explanation, and the first visit after the world was rebuilt for a new season gets a short notice.
 */
internal class WorldIntroduction(
    private val plugin: Plugin,
    private val config: ConfigurationHolder<TutorialConfiguration>,
) {
    fun handleWorldChange(player: Player) {
        if (!config.value().worldIntroduction) return
        // PDC access is region-bound on Folia: run on the player's owning thread
        player.scheduler.run(plugin, { introduce(player) }, null)
    }

    private fun introduce(player: Player) {
        val world = player.world as? ResourceWorld ?: return
        val generation = world.uid.toString()
        val container = player.persistentDataContainer
        val introduced = container.get(INTRODUCED_KEY, PersistentDataType.STRING)
        if (introduced == generation) return
        container.set(INTRODUCED_KEY, PersistentDataType.STRING, generation)

        val messageKey = if (introduced == null) {
            TutorialTranslations.CHAT_VANILIFE_WORLD_INTRO_RESOURCE
        } else {
            TutorialTranslations.CHAT_VANILIFE_WORLD_INTRO_RESOURCE_RENEWED
        }
        player.sendMessage(
            Component.text()
                .append(sprite(GuideTopic.RESOURCE_WORLD.icon))
                .appendSpace()
                .append(Component.translatable(messageKey, NamedTextColor.YELLOW))
                .appendSpace()
                .append(
                    Component.translatable(TutorialTranslations.CHAT_VANILIFE_WORLD_INTRO_OPEN, NamedTextColor.AQUA)
                        // A registry dialog opened by the client itself, so the link never expires
                        .clickEvent(
                            ClickEvent.showDialog(
                                RegistryAccess.registryAccess().getRegistry(RegistryKey.DIALOG).getOrThrow(GuideTopic.WORLDS.dialogKey)
                            )
                        )
                )
        )
    }

    private companion object {
        val INTRODUCED_KEY: NamespacedKey = NamespacedKey(Vanilife.NAMESPACE, "world_intro_resource")
    }
}
