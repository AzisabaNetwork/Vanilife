package net.azisaba.vanilife.portal

import net.azisaba.vanilife.Vanilife
import net.azisaba.vanilife.portal.exits.ExitForcer
import net.azisaba.vanilife.portal.finder.PortalFinder
import net.azisaba.vanilife.portal.reset.SeasonalRestart
import net.azisaba.vanilife.reloadableConfig
import org.bukkit.Material
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.module

class Main : JavaPlugin() {
    private lateinit var koinApp: KoinApplication
    private var seasonalRestart: SeasonalRestart? = null

    override fun onEnable() {
        val config = reloadableConfig(Configuration(), Configuration.serializer())

        koinApp = startKoin {
            modules(
                module {
                    single<Plugin> { this@Main }
                    single {
                        PortalFinder(
                            frame = Material.PRISMARINE,
                            allowedInnerWidth = 2..21,
                            allowedInnerHeight = 3..21
                        )
                    }
                    single {
                        ExitForcer(
                            world = Vanilife.getResourceWorld(),
                            baseRadius = 8,
                            radiusVariance = 56,
                            resourceCellSpacing = 128,
                            safeSearchRadius = config.map(Configuration::exitSearchRadius),
                        )
                    }
                }
            )
        }

        setupEventListeners(koinApp.koin)

        seasonalRestart = SeasonalRestart.fromSystemProperties(this)?.also(SeasonalRestart::start)
    }

    override fun onDisable() {
        seasonalRestart?.stop()
        koinApp.close()
    }
}
