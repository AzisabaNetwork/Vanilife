package net.azisaba.vanilife.menuprovider

import net.azisaba.vanilife.ReloadableConfiguration
import net.azisaba.vanilife.menuprovider.listener.MenuDialogListener
import net.azisaba.vanilife.menuprovider.listener.StorageInventoryListener
import net.azisaba.vanilife.menuprovider.listener.TrashInventoryListener
import net.azisaba.vanilife.menuprovider.seasonbook.SeasonBookListener
import net.azisaba.vanilife.menuprovider.tutorial.TutorialManager
import net.azisaba.vanilife.menuprovider.tutorial.listener.TutorialListener

internal fun Main.setupEventListeners(tutorialManager: TutorialManager, config: ReloadableConfiguration<Configuration>) {
    server.pluginManager.registerEvents(MenuDialogListener, this)
    server.pluginManager.registerEvents(StorageInventoryListener, this)
    server.pluginManager.registerEvents(TrashInventoryListener, this)
    server.pluginManager.registerEvents(TutorialListener(tutorialManager), this)
    server.pluginManager.registerEvents(SeasonBookListener(this, config.map(Configuration::seasonBook)), this)
}
