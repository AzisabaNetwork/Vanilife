package net.azisaba.vanilife.cooking.listener

import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.cooking.CookingItems
import net.azisaba.vanilife.cooking.MealBuff
import net.azisaba.vanilife.cooking.MealEffectTable
import net.azisaba.vanilife.cooking.MealEffects
import net.azisaba.vanilife.cooking.SeasonalDish
import net.azisaba.vanilife.life.MoonCalendar
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerItemConsumeEvent
import java.time.ZonedDateTime

internal class MealBuffListener : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlayerItemConsume(event: PlayerItemConsumeEvent) {
        val key = event.item.serverItemKey() ?: return
        val meal = MealEffectTable[key] ?: return
        val seasonal = SeasonalDish.isSeasonal(event.item)
        // Tsukimi dango eaten on a real full-moon night lasts longer, on top of the seasonal bonus
        val fullMoon = key == CookingItems.TSUKIMI_DANGO && MoonCalendar.currentFullMoonNight(ZonedDateTime.now()) != null
        var effects = if (seasonal) meal.extended(SeasonalDish.DURATION_MULTIPLIER) else meal
        if (fullMoon) effects = effects.extended(FULL_MOON_DANGO_MULTIPLIER)
        grant(
            event.player,
            effects,
            Sound.sound(SoundEventKeys.ENTITY_PLAYER_BURP, Sound.Source.PLAYER, 0.6f, 1.2f),
            when {
                fullMoon -> MealBuff.FULL_MOON_MESSAGE_KEY
                seasonal -> MealBuff.SEASONAL_MESSAGE_KEY
                else -> MealBuff.MESSAGE_KEY
            },
        )
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    fun onPlayerInteract(event: PlayerInteractEvent) {
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return
        val item = event.item ?: return
        if (!item.isOf(CookingItems.PAPER_FAN)) return

        // Server items share one base item type, so the fan uses its own cooldown group (see CookingItems.paperFan)
        val player = event.player
        if (player.getCooldown(CookingItems.PAPER_FAN_COOLDOWN_GROUP) > 0) return

        player.setCooldown(CookingItems.PAPER_FAN_COOLDOWN_GROUP, PAPER_FAN_COOLDOWN_TICKS)
        player.swingHand(event.hand ?: return)
        grant(player, MealEffectTable.paperFan, Sound.sound(SoundEventKeys.ITEM_BOOK_PAGE_TURN, Sound.Source.PLAYER, 0.8f, 1.6f))
    }

    private fun grant(player: Player, meal: MealEffects, sound: Sound, messageKey: String = MealBuff.MESSAGE_KEY) {
        player.addPotionEffects(meal.effects)
        player.playSound(sound)
        player.sendActionBar(
            Component.translatable(
                messageKey,
                NamedTextColor.YELLOW,
                Component.translatable(meal.buff.translationKey, NamedTextColor.GOLD),
            )
        )
    }

    private companion object {
        const val PAPER_FAN_COOLDOWN_TICKS: Int = 20 * 30
        const val FULL_MOON_DANGO_MULTIPLIER: Double = 2.0
    }
}
