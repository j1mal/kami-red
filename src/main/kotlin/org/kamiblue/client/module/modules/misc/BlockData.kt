package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.nbt.NbtCompound
import net.minecraft.util.math.BlockPos
import net.minecraft.util.hit.HitResult
import org.kamiblue.client.event.events.InputEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.event.listener.listener
import org.kamiblue.client.util.input.Mouse

internal object BlockData : Module(
    name = "BlockData",
    category = Category.MISC,
    description = "Right click blocks to display their data"
) {
    private val timer = TickTimer()
    private var lastPos = BlockPos.ORIGIN

    init {
        listener<InputEvent.MouseInputEvent> {
            if (Mouse.getEventButton() != 1 || mc.crosshairTarget == null || mc.crosshairTarget!!.type != HitResult.Type.BLOCK) return@listener
            if (timer.tick(5000L) || mc.crosshairTarget!!.blockPos != lastPos && timer.tick(500L)) {
                val blockPos = mc.crosshairTarget!!.blockPos
                val blockState = mc.world!!.getBlockState(blockPos)
                lastPos = blockPos

                if (blockState.block.hasBlockEntity()) {
                    val tileEntity = mc.world!!.getBlockEntity(blockPos) ?: return@listener
                    val tag = NbtCompound().apply { tileEntity.writeNbt(this) }
                    MessageSendHelper.sendChatMessage("""$chatName &6Block Tags:$tag""".trimIndent())
                }
            }
        }
    }
}