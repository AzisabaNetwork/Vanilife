package net.azisaba.vanilife.packhost

import net.azisaba.packed.PackedComponent
import net.azisaba.packed.PackedExportContext
import net.azisaba.packed.PackedKey
import net.azisaba.packed.PackedSource
import net.azisaba.packed.lang
import net.azisaba.packed.language
import net.azisaba.vanilife.Vanilife
import java.time.YearMonth
import java.util.Locale

/**
 * Exports the month-dependent item lore lines ([GeneralTranslations.seasonUs], [GeneralTranslations.seasonJp]).
 *
 * Unlike the rest of the pack, these are evaluated on every export, so rebuilding the pack after the month changes
 * brings them up to date without a restart. They live in their own namespace because the client merges the
 * language files of every namespace, while a second file in our namespace would replace the main one.
 */
internal class SeasonTranslations : PackedSource {
    @Volatile
    var exportedMonth: YearMonth? = null
        private set

    override fun export(context: PackedExportContext) {
        val month = YearMonth.now()
        PackedComponent.language(
            mapOf(
                PackedKey.lang(NAMESPACE, Locale.US) to GeneralTranslations.seasonUs(),
                PackedKey.lang(NAMESPACE, Locale.JAPAN) to GeneralTranslations.seasonJp(),
            )
        ).export(context)
        exportedMonth = month
    }

    private companion object {
        const val NAMESPACE: String = Vanilife.NAMESPACE + "_season"
    }
}
