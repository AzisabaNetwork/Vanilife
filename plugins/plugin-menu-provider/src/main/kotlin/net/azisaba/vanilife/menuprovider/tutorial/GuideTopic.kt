package net.azisaba.vanilife.menuprovider.tutorial

import io.papermc.paper.dialog.Dialog
import io.papermc.paper.registry.RegistryKey
import io.papermc.paper.registry.TypedKey
import net.azisaba.vanilife.Vanilife
import net.kyori.adventure.key.Key

/**
 * Topics of the guidebook. Each topic is a registry dialog made of paragraphs, each prefixed with a sprite icon.
 * Paragraph texts live in [TutorialTranslations] under `dialog.vanilife.guide.<topic>.p<n>`.
 */
enum class GuideTopic(val icon: Key, val paragraphIcons: List<Key>) {
    // First, so a new player reads what the two worlds are for before the details of each
    WORLDS(
        Key.key("block/grass_block_side"),
        listOf(
            Key.key("block/oak_sapling"),
            Key.key("block/prismarine"),
            Key.key("block/barrel_top"),
            Key.key("block/red_wool"),
            Key.key("block/netherrack"),
        ),
    ),
    ISLAND(
        Key.key("block/oak_sapling"),
        listOf(
            Key.key("block/oak_sapling"),
            Key.key("block/wheat_stage7"),
            Key.key("block/melon_side"),
            Key.key("block/hay_block_side"),
            Key.key("block/lantern"),
        ),
    ),
    WRACK(
        Key.key("block/glass"),
        listOf(
            Key.key("block/glass"),
            Key.key("block/bookshelf"),
            Key.key("block/enchanting_table_top"),
            Key.key("block/lectern_top"),
        ),
    ),
    RESOURCE_WORLD(
        Key.key("block/prismarine"),
        listOf(
            Key.key("block/prismarine"),
            Key.key("block/diamond_ore"),
            Key.key("block/blue_ice"),
            Key.key("block/sand"),
            Key.key("block/red_wool"),
            Key.key("block/barrel_top"),
        ),
    ),
    ENCHANTMENTS(
        Key.key("block/enchanting_table_top"),
        listOf(
            Key.key("block/oak_log"),
            Key.key("block/farmland_moist"),
            Key.key("block/iron_ore"),
            Key.key("block/crafting_table_front"),
        ),
    ),
    FOOD(
        Key.key("block/smoker_front"),
        listOf(
            Key.key("block/barrel_top"),
            Key.key("block/smoker_front"),
            Key.key("block/pumpkin_side"),
        ),
    ),
    NPC(
        Key.key("block/emerald_block"),
        listOf(
            Key.key("block/note_block"),
            Key.key("block/emerald_block"),
            Key.key("block/target_top"),
        ),
    ),
    MENU(
        Key.key("block/lantern"),
        listOf(
            Key.key("block/lantern"),
            Key.key("block/barrel_top"),
            Key.key("block/bookshelf"),
        ),
    ),
    ;

    val id: String = name.lowercase()

    val titleKey: String = "dialog.vanilife.guide.$id"

    val dialogKey: TypedKey<Dialog> = RegistryKey.DIALOG.typedKey(Key.key(Vanilife.NAMESPACE, "guide/$id"))

    fun paragraphKey(index: Int): String = "$titleKey.p${index + 1}"

    companion object {
        /** The guidebook index dialog listing every topic. */
        val GUIDE: TypedKey<Dialog> = RegistryKey.DIALOG.typedKey(Key.key(Vanilife.NAMESPACE, "guide"))
    }
}
