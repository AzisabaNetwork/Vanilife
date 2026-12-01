package net.azisaba.vanilife.island.taketori

import io.papermc.paper.registry.keys.SoundEventKeys
import net.azisaba.vanilife.ConfigurationHolder
import net.azisaba.vanilife.island.IslandTranslations
import net.azisaba.vanilife.life.PlayerCatchFishEvent
import net.azisaba.vanilife.world.IslandsWorld
import net.azisaba.vanilife.world.ResourceWorld
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.Particle
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.entity.EnderDragon
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockFormEvent
import org.bukkit.event.block.BlockPistonExtendEvent
import org.bukkit.event.block.BlockPistonRetractEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.inventory.FurnaceExtractEvent
import org.bukkit.inventory.ItemStack
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap
import kotlin.math.pow
import kotlin.random.Random

/**
 * Where the five impossible treasures come from, each from a different part of island life:
 * bamboo (glowing bamboo), mining, cooking fires, the Ender Dragon and fishing.
 */
internal class FiveTreasuresListener(
    private val treasures: FiveTreasures,
    private val config: ConfigurationHolder<FiveTreasuresConfiguration>,
) : Listener {
    /** When each player last found a glowing bamboo (epoch millis). */
    private val lastGlowingBamboo: ConcurrentMap<UUID, Long> = ConcurrentHashMap()

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        val block = event.block
        val world = block.world
        val location = block.location.toCenterLocation()

        if (world is IslandsWorld && block.type == Material.BAMBOO) {
            tryGlowingBamboo(event.player, location)
        } else if (world is ResourceWorld && block.type in NATURAL_STONE) {
            // Consumed whatever the roll, so that the mark does not outlive the block
            val placed = PlacedStoneMarker.consume(block)
            if (!placed && roll(config.value().stoneBeggingBowlChance)) {
                treasures.award(event.player, FiveTreasure.STONE_BEGGING_BOWL, location)
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        val block = event.blockPlaced
        if (block.world is ResourceWorld && block.type in NATURAL_STONE) {
            PlacedStoneMarker.mark(block)
        }
    }

    // Lava meeting water makes stone, which would otherwise be an endless supply of "natural" stone
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockForm(event: BlockFormEvent) {
        if (event.block.world is ResourceWorld && event.newState.type in NATURAL_STONE) {
            PlacedStoneMarker.mark(event.block)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockPistonExtend(event: BlockPistonExtendEvent) {
        markMovedStone(event.blocks, event.direction)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockPistonRetract(event: BlockPistonRetractEvent) {
        markMovedStone(event.blocks, event.direction)
    }

    // Stone a piston moved is no longer where the world generated it; it lands next to where it was
    private fun markMovedStone(blocks: List<Block>, direction: BlockFace) {
        blocks.filter { it.world is ResourceWorld && it.type in NATURAL_STONE }
            .forEach { PlacedStoneMarker.mark(it.getRelative(direction)) }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onFurnaceExtract(event: FurnaceExtractEvent) {
        if (event.itemAmount <= 0) return
        // At least one robe among everything taken out at once
        val chance = 1.0 - (1.0 - config.value().fireRatRobeChance).pow(event.itemAmount)
        if (roll(chance)) {
            treasures.award(event.player, FiveTreasure.FIRE_RAT_ROBE, event.block.location.toCenterLocation().add(0.0, 0.6, 0.0))
        }
    }

    @EventHandler
    fun onPlayerCatchFish(event: PlayerCatchFishEvent) {
        if (roll(config.value().swallowCowryChance)) {
            // The event runs on the region of the spot where the fish surfaced, not necessarily the player's, and
            // an item dropped there would float far out on the water
            treasures.give(event.player, FiveTreasure.SWALLOW_COWRY)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onEntityDeath(event: EntityDeathEvent) {
        val dragon = event.entity as? EnderDragon ?: return
        if (dragon.world !is IslandsWorld) return
        val killer = dragon.killer ?: return
        treasures.award(killer, FiveTreasure.DRAGON_NECK_JEWEL, dragon.location)
    }

    private fun tryGlowingBamboo(player: Player, location: Location) {
        val config = config.value()
        if (!roll(config.glowingBambooChance)) return

        val now = System.currentTimeMillis()
        val last = lastGlowingBamboo[player.uniqueId]
        if (last != null && now - last < config.glowingBambooCooldownSeconds * 1000) return
        lastGlowingBamboo[player.uniqueId] = now

        location.world.spawnParticle(Particle.END_ROD, location, 40, 0.3, 0.8, 0.3, 0.05)
        location.world.playSound(
            Sound.sound(SoundEventKeys.BLOCK_AMETHYST_BLOCK_RESONATE, Sound.Source.BLOCK, 1.0f, 1.2f),
            location.x,
            location.y,
            location.z,
        )
        location.world.dropItemNaturally(location, ItemStack.of(Material.GOLD_NUGGET, Random.nextInt(3, 9)))
        location.world.dropItemNaturally(location, ItemStack.of(Material.EMERALD, Random.nextInt(1, 3)))
        player.sendMessage(Component.translatable(IslandTranslations.ISLAND_GLOWING_BAMBOO, FiveTreasures.COLOR))
        treasures.introduce(player)

        if (roll(config.jeweledBranchChance)) {
            treasures.award(player, FiveTreasure.JEWELED_BRANCH, location)
        }
    }

    private fun roll(chance: Double): Boolean = Random.nextDouble() < chance

    private companion object {
        val NATURAL_STONE: Set<Material> = setOf(
            Material.STONE,
            Material.DEEPSLATE,
            Material.ANDESITE,
            Material.DIORITE,
            Material.GRANITE,
            Material.TUFF,
        )
    }
}
