package net.azisaba.vanilife.island

import net.azisaba.vanilife.island.dragon.DefaultDragonBuffProvider
import net.azisaba.vanilife.island.dragon.DragonKillListener
import net.azisaba.vanilife.island.gathering.GatheringListener
import net.azisaba.vanilife.island.likes.IslandLikeListener
import net.azisaba.vanilife.island.listener.FlightListener
import net.azisaba.vanilife.island.listener.PlayerListener
import net.azisaba.vanilife.island.listener.ProtectionListener
import net.azisaba.vanilife.island.listener.ScoreSourceListener
import net.azisaba.vanilife.island.listener.SpawnLocationListener
import net.azisaba.vanilife.island.listener.TravelTicketListener
import net.azisaba.vanilife.island.moon.MoonViewing
import org.koin.core.Koin

internal fun Main.setupEventListeners(koin: Koin) {
    server.pluginManager.registerEvents(FlightListener(koin.get()), this)
    server.pluginManager.registerEvents(PlayerListener(koin.get(), koin.get()), this)
    server.pluginManager.registerEvents(ProtectionListener(koin.get()), this)
    server.pluginManager.registerEvents(ScoreSourceListener(koin.get(), koin.get()), this)
    server.pluginManager.registerEvents(SpawnLocationListener(koin.get(), koin.get()), this)
    server.pluginManager.registerEvents(TravelTicketListener(this), this)
    server.pluginManager.registerEvents(DragonKillListener(koin.get(), koin.get(), koin.get()), this)
    server.pluginManager.registerEvents(DefaultDragonBuffProvider, this)
    server.pluginManager.registerEvents(IslandLikeListener(this), this)
    server.pluginManager.registerEvents(koin.get<MoonViewing>(), this)
    server.pluginManager.registerEvents(koin.get<GatheringListener>(), this)
}
