package net.azisaba.vanilife.runtime

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListenerPriority
import me.tofaa.entitylib.APIConfig
import me.tofaa.entitylib.EntityLib
import net.azisaba.vanilife.runtime.recipebook.ExactRecipeBookListener
import org.bukkit.plugin.java.JavaPlugin

internal class Main : JavaPlugin() {
    override fun onEnable() {
        // EntityLib keeps a single global instance, so it is initialized here once for every Vanilife plugin
        EntityLib.init(APIConfig(PacketEvents.getAPI(), VanilifeEntityLibPlatform(this)))

        val recipeBookListener = ExactRecipeBookListener(this)
        server.pluginManager.registerEvents(recipeBookListener, this)
        PacketEvents.getAPI().eventManager.registerListener(recipeBookListener, PacketListenerPriority.NORMAL)
    }

    override fun onDisable() {
        EntityLib.shutdown()
    }
}
