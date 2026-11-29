package org.kamiblue.client.util

import org.kamiblue.client.util.compat.*

import net.minecraft.block.Block
import net.minecraft.block.Blocks

/**
 * Baritone integration is not available in the Fabric 1.16.5 port (no Baritone dependency is bundled).
 * This keeps the original API so modules with optional Baritone features keep working without it:
 * nothing is ever pathing and all control calls are no-ops.
 */
object BaritoneUtils {
    val initialized = false

    val settings: Nothing? get() = null
    val primary: Nothing? get() = null
    val prefix get() = "#"

    val isPathing get() = false
    val isActive get() = false

    fun cancelEverything() {}

    val baritoneCachedBlocks: Set<Block> = setOf(
        Blocks.DIAMOND_BLOCK, Blocks.COAL_BLOCK, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK,
        Blocks.EMERALD_ORE, Blocks.EMERALD_BLOCK, Blocks.ENDER_CHEST, Blocks.FURNACE,
        Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.END_PORTAL, Blocks.END_PORTAL_FRAME,
        Blocks.SPAWNER, Blocks.BARRIER, Blocks.OBSERVER, Blocks.SHULKER_BOX,
        Blocks.WHITE_SHULKER_BOX, Blocks.ORANGE_SHULKER_BOX, Blocks.MAGENTA_SHULKER_BOX,
        Blocks.LIGHT_BLUE_SHULKER_BOX, Blocks.YELLOW_SHULKER_BOX, Blocks.LIME_SHULKER_BOX,
        Blocks.PINK_SHULKER_BOX, Blocks.GRAY_SHULKER_BOX, Blocks.LIGHT_GRAY_SHULKER_BOX,
        Blocks.CYAN_SHULKER_BOX, Blocks.PURPLE_SHULKER_BOX, Blocks.BLUE_SHULKER_BOX,
        Blocks.BROWN_SHULKER_BOX, Blocks.GREEN_SHULKER_BOX, Blocks.RED_SHULKER_BOX,
        Blocks.BLACK_SHULKER_BOX, Blocks.NETHER_PORTAL, Blocks.HOPPER, Blocks.BEACON,
        Blocks.BREWING_STAND, Blocks.SKELETON_SKULL, Blocks.ENCHANTING_TABLE, Blocks.ANVIL,
        Blocks.RED_BED, Blocks.DRAGON_EGG, Blocks.JUKEBOX, Blocks.END_GATEWAY, Blocks.COBWEB,
        Blocks.NETHER_WART, Blocks.LADDER, Blocks.VINE
    )
}
