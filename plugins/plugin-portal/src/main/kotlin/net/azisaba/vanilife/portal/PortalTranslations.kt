package net.azisaba.vanilife.portal

import net.azisaba.packed.lang.PackLanguage
import net.azisaba.packed.lang.Translation

object PortalTranslations {
    const val CHAT_VANILIFE_SEASONAL_RESTART_MINUTES: String = "chat.vanilife.seasonal_restart.minutes"
    const val CHAT_VANILIFE_SEASONAL_RESTART_SECONDS: String = "chat.vanilife.seasonal_restart.seconds"
    const val DIALOG_VANILIFE_RETURN: String = "dialog.vanilife.return"
    const val DIALOG_VANILIFE_RETURN_CONFIRM: String = "dialog.vanilife.return.confirm"
    const val DIALOG_VANILIFE_RETURN_NO: String = "dialog.vanilife.return.no"
    const val DIALOG_VANILIFE_RETURN_YES: String = "dialog.vanilife.return.yes"

    fun us(): PackLanguage = mapOf(
        CHAT_VANILIFE_SEASONAL_RESTART_MINUTES to Translation.literal("The season has changed! The server restarts in ") +
            Translation.placeholder() + Translation.literal(" min to regenerate the resource world."),
        CHAT_VANILIFE_SEASONAL_RESTART_SECONDS to Translation.literal("The server restarts in ") +
            Translation.placeholder() + Translation.literal(" s."),
        DIALOG_VANILIFE_RETURN to Translation.literal("Return to Island"),
        DIALOG_VANILIFE_RETURN_CONFIRM to Translation.literal("Are you really going back to your island?"),
        DIALOG_VANILIFE_RETURN_NO to Translation.literal("Pass for now"),
        DIALOG_VANILIFE_RETURN_YES to Translation.literal("Okay!"),
    )

    fun jp(): PackLanguage = mapOf(
        CHAT_VANILIFE_SEASONAL_RESTART_MINUTES to Translation.literal("季節が変わりました！資源ワールドを作り直すため、") +
            Translation.placeholder() + Translation.literal("分後にサーバーを再起動します。"),
        CHAT_VANILIFE_SEASONAL_RESTART_SECONDS to Translation.placeholder() +
            Translation.literal("秒後にサーバーを再起動します。"),
        DIALOG_VANILIFE_RETURN to Translation.literal("島に帰りたい"),
        DIALOG_VANILIFE_RETURN_CONFIRM to Translation.literal("本当に島に戻りますか？"),
        DIALOG_VANILIFE_RETURN_NO to Translation.literal("今はやめとく"),
        DIALOG_VANILIFE_RETURN_YES to Translation.literal("オッケー！"),
    )
}
