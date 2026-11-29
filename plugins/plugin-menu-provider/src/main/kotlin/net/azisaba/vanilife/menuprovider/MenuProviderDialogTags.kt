package net.azisaba.vanilife.menuprovider

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent
import io.papermc.paper.registry.keys.tags.DialogTagKeys
import io.papermc.paper.tag.PostFlattenTagRegistrar
import net.azisaba.vanilife.menuprovider.tutorial.GuideTopic

object MenuProviderDialogTags {
    internal fun bootstrap(event: ReloadableRegistrarEvent<PostFlattenTagRegistrar<Dialog>>) {
        event.registrar().addToTag(DialogTagKeys.PAUSE_SCREEN_ADDITIONS, listOf(MenuProviderDialogs.MENU, GuideTopic.GUIDE))
        // Keep Quick Actions pointing straight at the menu (a second entry would turn the hotkey into a picker)
        event.registrar().addToTag(DialogTagKeys.QUICK_ACTIONS, listOf(MenuProviderDialogs.MENU))
    }
}
