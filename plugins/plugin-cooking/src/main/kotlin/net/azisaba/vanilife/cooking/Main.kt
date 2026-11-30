package net.azisaba.vanilife.cooking

import net.azisaba.vanilife.cooking.listener.IngredientHarvestListener
import net.azisaba.vanilife.cooking.listener.MealBuffListener
import net.azisaba.vanilife.cooking.listener.PlacedBlockListener
import net.azisaba.vanilife.cooking.listener.SeasonalDishListener
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.module

class Main : JavaPlugin() {
    private lateinit var koinApp: KoinApplication

    override fun onEnable() {
        koinApp = startKoin {
            modules(module {
                single<Plugin> { this@Main }
            })
        }

        CookingRecipes.bootstrap(server)
        server.pluginManager.registerEvents(IngredientHarvestListener(), this)
        server.pluginManager.registerEvents(MealBuffListener(), this)
        server.pluginManager.registerEvents(SeasonalDishListener(), this)
        server.pluginManager.registerEvents(PlacedBlockListener(), this)
    }

    override fun onDisable() {
        koinApp.close()
    }
}
