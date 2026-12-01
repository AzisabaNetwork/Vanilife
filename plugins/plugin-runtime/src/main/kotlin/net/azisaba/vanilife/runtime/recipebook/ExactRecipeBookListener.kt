package net.azisaba.vanilife.runtime.recipebook

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListener
import com.github.retrooper.packetevents.event.PacketSendEvent
import com.github.retrooper.packetevents.protocol.item.type.ItemType
import com.github.retrooper.packetevents.protocol.mapper.MappedEntitySet
import com.github.retrooper.packetevents.protocol.packettype.PacketType
import com.github.retrooper.packetevents.protocol.recipe.RecipeDisplayEntry
import com.github.retrooper.packetevents.protocol.recipe.display.FurnaceRecipeDisplay
import com.github.retrooper.packetevents.protocol.recipe.display.RecipeDisplay
import com.github.retrooper.packetevents.protocol.recipe.display.ShapedCraftingRecipeDisplay
import com.github.retrooper.packetevents.protocol.recipe.display.ShapelessCraftingRecipeDisplay
import com.github.retrooper.packetevents.protocol.recipe.display.slot.ItemStackSlotDisplay
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRecipeBookAdd
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRecipeBookRemove
import io.github.retrooper.packetevents.util.SpigotConversionUtil
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent
import org.bukkit.Bukkit
import org.bukkit.entity.HumanEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.PrepareItemCraftEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.server.ServerLoadEvent
import org.bukkit.inventory.CraftingInventory
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Keeps the recipe book honest about recipes that need exact items.
 *
 * The client marks a recipe as craftable by counting item types in the inventory. Every server item shares the same
 * item type, so any server item satisfied any ingredient of such a recipe, and recipes were shown as craftable while
 * the player lacked the ingredients. For those entries the server now decides: an entry the player cannot craft is
 * sent without its crafting requirements, which the client shows as not craftable, and entries are re-sent when the
 * player's inventory changes the outcome.
 */
internal class ExactRecipeBookListener(private val plugin: Plugin) : PacketListener, Listener {
    @Volatile
    private var index: ExactRecipeIndex? = null

    private val trackedEntries: MutableMap<UUID, MutableMap<Int, TrackedEntry>> = ConcurrentHashMap()
    private val pendingRefreshes: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    override fun onPacketSend(event: PacketSendEvent) {
        when (event.packetType) {
            PacketType.Play.Server.RECIPE_BOOK_ADD -> onRecipeBookAdd(event)
            PacketType.Play.Server.RECIPE_BOOK_REMOVE -> onRecipeBookRemove(event)
        }
    }

    private fun onRecipeBookRemove(event: PacketSendEvent) {
        val player = event.safePlayer() ?: return
        val entries = trackedEntries[player.uniqueId] ?: return
        WrapperPlayServerRecipeBookRemove(event).recipeIds.forEach { id -> entries.remove(id.id) }
    }

    private fun onRecipeBookAdd(event: PacketSendEvent) {
        val player = event.safePlayer() ?: return
        val packet = WrapperPlayServerRecipeBookAdd(event)
        val entries = trackedEntries.computeIfAbsent(player.uniqueId) { ConcurrentHashMap() }
        if (packet.isReplace) {
            entries.clear()
        }

        val index = index()
        var modified = false
        for (entry in packet.entries) {
            val contents = entry.contents
            val requirements = contents.ingredients ?: continue
            val recipe = index.find(requirements, contents.display.resultStack()) ?: continue
            val craftable = canCraft(player, recipe)
            entries[contents.id.id] = TrackedEntry(contents, requirements, recipe, craftable)
            if (!craftable) {
                contents.ingredients = null
                modified = true
            }
        }
        if (modified) {
            event.markForReEncode(true)
        }
    }

    @EventHandler
    fun onServerLoad(event: ServerLoadEvent) {
        // Recipes registered while plugins enable are only complete once the server has loaded
        index = null
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onPlayerInventorySlotChange(event: PlayerInventorySlotChangeEvent) {
        requestRefresh(event.player)
    }

    // Items in the crafting grid count for the client too
    @EventHandler(priority = EventPriority.MONITOR)
    fun onPrepareItemCraft(event: PrepareItemCraftEvent) {
        requestRefresh(event.view.player)
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onInventoryClose(event: InventoryCloseEvent) {
        requestRefresh(event.player)
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        trackedEntries.remove(event.player.uniqueId)
        pendingRefreshes.remove(event.player.uniqueId)
    }

    private fun index(): ExactRecipeIndex {
        index?.let { return it }
        val built = runCatching { ExactRecipeIndex.build(Bukkit.recipeIterator()) }.getOrElse { ExactRecipeIndex.EMPTY }
        index = built
        return built
    }

    private fun requestRefresh(entity: HumanEntity) {
        val player = entity as? Player ?: return
        val playerId = player.uniqueId
        if (trackedEntries[playerId].isNullOrEmpty()) return
        // Several slots usually change at once, so the book is refreshed once on the next tick
        if (!pendingRefreshes.add(playerId)) return
        player.scheduler.run(
            plugin,
            {
                pendingRefreshes.remove(playerId)
                refresh(player)
            },
            { pendingRefreshes.remove(playerId) },
        )
    }

    private fun refresh(player: Player) {
        val entries = trackedEntries[player.uniqueId] ?: return
        val changed = entries.values.mapNotNull { entry ->
            val craftable = canCraft(player, entry.recipe)
            if (craftable == entry.craftable) return@mapNotNull null
            entry.craftable = craftable
            WrapperPlayServerRecipeBookAdd.AddEntry(entry.toDisplayEntry(), false, false)
        }
        if (changed.isEmpty()) return
        val user = PacketEvents.getAPI().playerManager.getUser(player) ?: return
        // Sent silently: these entries are already resolved and must not be judged again on the way out
        user.sendPacketSilently(WrapperPlayServerRecipeBookAdd(changed, false))
    }

    private fun canCraft(player: Player, recipe: ExactRecipeIndex.IndexedRecipe): Boolean {
        val pool = player.craftingStacks().map { stack -> stack to stack.amount }
        val requirements = recipe.choices.map { choice -> { stack: ItemStack -> choice.test(stack) } }
        return IngredientMatcher.canSatisfy(requirements, pool)
    }

    // The stacks the client counts: the main inventory and the open crafting grid
    private fun Player.craftingStacks(): List<ItemStack> {
        val grid = (openInventory.topInventory as? CraftingInventory)?.matrix?.toList().orEmpty()
        return (inventory.storageContents.toList() + grid)
            .filterNotNull()
            .filter { stack -> !stack.isEmpty && stack.isUsableForCrafting() }
    }

    // Mirrors the server's own rule for which stacks the recipe book may take from the inventory
    private fun ItemStack.isUsableForCrafting(): Boolean {
        if ((getData(DataComponentTypes.DAMAGE) ?: 0) > 0) return false
        if (enchantments.isNotEmpty()) return false
        return !hasData(DataComponentTypes.CUSTOM_NAME)
    }

    private fun PacketSendEvent.safePlayer(): Player? = runCatching { getPlayer<Any>() as? Player }.getOrNull()

    private fun RecipeDisplay<*>.resultStack(): ItemStack? {
        val result = when (this) {
            is ShapedCraftingRecipeDisplay -> result
            is ShapelessCraftingRecipeDisplay -> result
            is FurnaceRecipeDisplay -> result
            else -> null
        }
        val stack = (result as? ItemStackSlotDisplay)?.stack ?: return null
        return runCatching { SpigotConversionUtil.toBukkitItemStack(stack) }.getOrNull()
    }

    private class TrackedEntry(
        private val original: RecipeDisplayEntry,
        private val requirements: List<MappedEntitySet<ItemType>>,
        val recipe: ExactRecipeIndex.IndexedRecipe,
        @Volatile var craftable: Boolean,
    ) {
        fun toDisplayEntry(): RecipeDisplayEntry = RecipeDisplayEntry(
            original.id,
            original.display,
            original.group,
            original.category,
            requirements.takeIf { craftable },
        )
    }
}
