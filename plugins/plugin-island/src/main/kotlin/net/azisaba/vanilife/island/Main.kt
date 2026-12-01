package net.azisaba.vanilife.island

import com.github.retrooper.packetevents.PacketEvents
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import net.azisaba.vanilife.ReloadableConfiguration
import net.azisaba.vanilife.island.boost.DropBoostCommand
import net.azisaba.vanilife.island.boost.DropBoostListener
import net.azisaba.vanilife.island.boost.DropBoostService
import net.azisaba.vanilife.island.cache.IslandCacheMap
import net.azisaba.vanilife.island.dragon.DragonCommand
import net.azisaba.vanilife.island.dragon.DragonService
import net.azisaba.vanilife.island.dragon.DragonSummonListener
import net.azisaba.vanilife.island.festival.FestivalCommand
import net.azisaba.vanilife.island.festival.FestivalConfiguration
import net.azisaba.vanilife.island.festival.IslandFestival
import net.azisaba.vanilife.island.festival.StripeWebhook
import net.azisaba.vanilife.island.gathering.GatheringListener
import net.azisaba.vanilife.island.hunger.IslandHungerListener
import net.azisaba.vanilife.island.leveling.LevelingConfiguration
import net.azisaba.vanilife.island.leveling.score.ScoreSource
import net.azisaba.vanilife.island.likes.IslandLikes
import net.azisaba.vanilife.island.moon.MoonViewing
import net.azisaba.vanilife.island.seasonal.NewYear
import net.azisaba.vanilife.island.seasonal.SeasonalCommands
import net.azisaba.vanilife.island.seasonal.SeasonalConfiguration
import net.azisaba.vanilife.island.seasonal.SnowFestival
import net.azisaba.vanilife.island.seasonal.SnowSculptureContest
import net.azisaba.vanilife.island.taketori.FiveTreasures
import net.azisaba.vanilife.island.taketori.FiveTreasuresListener
import net.azisaba.vanilife.island.testing.TestCommand
import net.azisaba.vanilife.island.wrack.WrackType
import net.azisaba.vanilife.reloadableConfig
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.dsl.onClose

internal class Main : JavaPlugin() {
    private lateinit var koinApp: KoinApplication

    private var stripeWebhook: StripeWebhook? = null

    override fun onLoad() {
        if (PacketEvents.getAPI()?.isLoaded != true) {
            PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this))
            PacketEvents.getAPI().load()
        }
    }

    override fun onEnable() {
        val config = reloadableConfig(Configuration(), Configuration.serializer())
        val database = config.value().database.createConnection().setupTables()

        if (!PacketEvents.getAPI().isInitialized) {
            PacketEvents.getAPI().init()
        }

        ScoreSource.bootstrap(this)
        WrackType.bootstrap(this)

        val cacheMap = IslandCacheMap(database, plugin = this, wrackConfig = config.map(Configuration::wrack))
        val seasonalConfig = config.map(Configuration::seasonal)
        SnowSculptureContest.init(this, database, cacheMap, seasonalConfig.map(SeasonalConfiguration::contest))
        val newYear = NewYear(this, seasonalConfig.map(SeasonalConfiguration::newYear))
        val snowFestival = SnowFestival(this, seasonalConfig.map(SeasonalConfiguration::snow))
        val dragonService = DragonService(this, cacheMap, database, config.map(Configuration::dragon))
        val dropBoostService = DropBoostService(this, database, config.map(Configuration::dropBoost))
        val fiveTreasures = FiveTreasures(this, cacheMap)
        val festivalConfig = config.map(Configuration::festival)
        val festival = IslandFestival(this, database, festivalConfig)
        val ticker = IslandTicker(
            this,
            cacheMap,
            levelUpRequirements = config.map(Configuration::leveling)
                .map(LevelingConfiguration::levelUpRequirements),
            levelUpCheckIntervalTicks = config.map(Configuration::leveling)
                .map(LevelingConfiguration::levelUpCheckIntervalTicks),
            starConfig = config.map(Configuration::leveling).map(LevelingConfiguration::stars),
            dragonService = dragonService,
        )

        koinApp = startKoin {
            modules(
                module {
                    single<Plugin> { this@Main }
                    single<ReloadableConfiguration<Configuration>> { config }
                    single<Database> { database }
                    single<IslandTicker> { ticker } onClose { it?.close() }
                    single<IslandCacheMap> { cacheMap }
                    single<DragonService> { dragonService }
                    single<DropBoostService> { dropBoostService } onClose { it?.close() }
                    single<MoonViewing> { MoonViewing(this@Main) } onClose { it?.close() }
                    single<GatheringListener> { GatheringListener(this@Main) } onClose { it?.close() }
                    single<IslandFestival> { festival } onClose { it?.close() }
                    single<NewYear> { newYear } onClose { it?.close() }
                    single<SnowFestival> { snowFestival } onClose { it?.close() }
                },
            )
        }

        setupEventListeners(koinApp.koin)
        server.pluginManager.registerEvents(dropBoostService, this)
        server.pluginManager.registerEvents(DropBoostListener(this, dropBoostService, config.map(Configuration::dropBoost)), this)
        server.pluginManager.registerEvents(FiveTreasuresListener(fiveTreasures, config.map(Configuration::fiveTreasures)), this)
        server.pluginManager.registerEvents(festival, this)
        server.pluginManager.registerEvents(IslandHungerListener(config.map(Configuration::hunger)), this)
        server.pluginManager.registerEvents(DragonSummonListener(this, cacheMap, config.map(Configuration::dragon)), this)
        server.pluginManager.registerEvents(newYear, this)
        server.pluginManager.registerEvents(snowFestival, this)
        val testCommand = TestCommand(this, cacheMap, config, fiveTreasures, newYear)
        server.pluginManager.registerEvents(testCommand, this)
        stripeWebhook = StripeWebhook.start(this, festival, festivalConfig.map(FestivalConfiguration::stripe))
        setupIslandBetterHudPlaceholders()

        dragonService.resetIfSeasonChanged()
        lifecycleManager.registerEventHandler(
            LifecycleEvents.COMMANDS.newHandler { event ->
                event.registrar().register(DragonCommand(this, cacheMap, dragonService).create(), "Dragon-Island commands")
                event.registrar().register(DropBoostCommand(this, dropBoostService).create(), "Show or start server-wide drop boosts")
                event.registrar().register(IslandLikes.command(this), "Like the island you are visiting")
                event.registrar().register(testCommand.create(), "Operator tools for trying out content on test islands")
                event.registrar().register(fiveTreasures.command(), "Show the five impossible treasures you found")
                event.registrar().register(SeasonalCommands.calendar(this), "Open the seasonal calendar", listOf("koyomi"))
                event.registrar().register(
                    SeasonalCommands.snowFestival(this),
                    "Open the snow sculpture contest of the snow festival",
                    listOf("yukimatsuri"),
                )
                event.registrar().register(koinApp.koin.get<GatheringListener>().gatheringCommand(), "Open or join gatherings")
                event.registrar().register(koinApp.koin.get<GatheringListener>().meetCommand(), "Ask a player to bring you to their island")
                event.registrar().register(
                    FestivalCommand(this, festival, festivalConfig).create(),
                    "Show the support gauge and the island festival",
                    listOf("matsuri"),
                )
            }
        )
    }

    override fun onDisable() {
        stripeWebhook?.close()
        stripeWebhook = null
        if (::koinApp.isInitialized) {
            koinApp.close()
        }
        if (PacketEvents.getAPI()?.isInitialized == true && server.pluginManager.getPlugin("packetevents") == null) {
            PacketEvents.getAPI().terminate()
        }
    }
}
