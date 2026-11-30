package net.azisaba.vanilife.menuprovider

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import net.azisaba.vanilife.ReloadableConfiguration
import net.azisaba.vanilife.menuprovider.tutorial.TutorialCommands
import net.azisaba.vanilife.menuprovider.tutorial.TutorialManager
import net.azisaba.vanilife.menuprovider.wardrobe.Wardrobe
import net.azisaba.vanilife.reloadableConfig
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.module

internal class Main : JavaPlugin() {
    private lateinit var koinApp: KoinApplication

    override fun onEnable() {
        val config = reloadableConfig(Configuration(), Configuration.serializer())
        val tutorialManager = TutorialManager(this, config.map(Configuration::tutorial))

        koinApp = startKoin {
            modules(
                module {
                    single<Plugin> { this@Main }
                    single<ReloadableConfiguration<Configuration>> { config }
                    single<TutorialManager> { tutorialManager }
                },
            )
        }

        setupEventListeners(tutorialManager, config)

        lifecycleManager.registerEventHandler(
            LifecycleEvents.COMMANDS.newHandler { event ->
                event.registrar().register(TutorialCommands.tutorial(tutorialManager), "Open the tutorial")
                event.registrar().register(TutorialCommands.guide(), "Open the guidebook")
                event.registrar().register(Wardrobe.wardrobeCommand(), "Open the wardrobe")
                event.registrar().register(Wardrobe.hatCommand(), "Wear the item in your main hand as a hat")
            }
        )
    }

    override fun onDisable() {
        koinApp.close()
    }
}
