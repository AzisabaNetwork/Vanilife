package net.azisaba.vanilife.mining.miner

import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.block.BlockBreakEvent

/**
 * Fired for each extra block a [Miner] is about to break, so that protection, logging and other break listeners
 * see it like a block the player broke by hand. Cancelling it keeps the block.
 *
 * Listeners that start a miner or count manual breaks ignore this subclass.
 */
class MinerBlockBreakEvent(block: Block, player: Player) : BlockBreakEvent(block, player)
