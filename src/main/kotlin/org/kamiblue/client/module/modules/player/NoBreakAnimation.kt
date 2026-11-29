package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.LivingEntity
import net.minecraft.entity.decoration.EndCrystalEntity
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Box
import net.minecraft.util.math.BlockPos
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener

internal object NoBreakAnimation : Module(
    name = "NoBreakAnimation",
    category = Category.PLAYER,
    description = "Prevents block break animation server side"
) {
    private var isMining = false
    private var lastPos: BlockPos? = null
    private var lastFacing: Direction? = null

    init {
        // Lower priority so we process the packet at the last
        listener<PacketEvent.Send>(500) {
            if (it.packet !is PlayerActionC2SPacket) return@listener
            // skip crystals and living entities
            for (entity in mc.world!!.getEntitiesWithinAABBExcludingEntity(null, Box(it.packet.pos))) {
                if (entity is EndCrystalEntity || entity is LivingEntity) {
                    resetMining()
                    return@listener
                }
            }
            if (it.packet.action == PlayerActionC2SPacket.Action.START_DESTROY_BLOCK) {
                isMining = true
                lastPos = it.packet.pos
                lastFacing = it.packet.direction
            }
            if (it.packet.action == PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK) {
                resetMining()
            }
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (!mc.options.keyAttack.isPressed) {
                resetMining()
                return@safeListener
            }
            if (isMining) {
                lastPos?.let { lastPos ->
                    lastFacing?.let { lastFacing ->
                        connection.sendPacket(PlayerActionC2SPacket(PlayerActionC2SPacket.Action.ABORT_DESTROY_BLOCK, lastPos, lastFacing))
                    }
                }
            }
        }
    }

    private fun resetMining() {
        isMining = false
        lastPos = null
        lastFacing = null
    }
}