package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.item.BlockItem
import net.minecraft.item.PickaxeItem
import net.minecraft.util.hit.HitResult
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module

/**
 * @see MixinBlockLiquid Liquid Interact
 * @see MixinMinecraft Multi Task
 * @see MixinEntityRenderer No Entity Trace
 */
internal object BlockInteraction : Module(
    name = "BlockInteraction",
    alias = arrayOf("LiquidInteract", "MultiTask", "NoEntityTrace", "NoMiningTrace"),
    category = Category.PLAYER,
    description = "Modifies block interaction"
) {
    private val liquidInteract by setting("Liquid Interact", false, description = "Place block on liquid")
    private val multiTask by setting("Multi Task", true, description = "Breaks block and uses item at the same time")
    private val noEntityTrace by setting("No Entity Trace", true, description = "Interact with blocks through entity")
    private val blockOnly by setting("Interact Block Only", true, { liquidInteract }, description = "Only activate liquid interact when holding a block")
    private val checkBlocks by setting("Check Blocks", true, { noEntityTrace }, description = "Only ignores entity when there is block behind")
    private val checkPickaxe by setting("Check Pickaxe", true, { noEntityTrace }, description = "Only ignores entity when holding pickaxe")
    private val sneakOverrides by setting("Sneak Override", true, { noEntityTrace && checkPickaxe }, description = "Overrides pickaxe check if sneaking")

    @JvmStatic
    val isLiquidInteractEnabled
        get() = isEnabled && liquidInteract && (!blockOnly || mc.player?.mainHandStack?.item is BlockItem)

    @JvmStatic
    val isMultiTaskEnabled
        get() = isEnabled && multiTask

    @JvmStatic
    fun isNoEntityTraceEnabled(): Boolean {
        if (isDisabled || !noEntityTrace) return false

        val objectMouseOver = mc.crosshairTarget
        val holdingPickAxe = mc.player?.mainHandStack?.item is PickaxeItem
        val sneaking = mc.options.keySneak.isPressed

        return (!checkBlocks || objectMouseOver != null && objectMouseOver.type == HitResult.Type.BLOCK) // Blocks
            && (!checkPickaxe || holdingPickAxe // Pickaxe
            || sneakOverrides && sneaking) // Override
    }
}
