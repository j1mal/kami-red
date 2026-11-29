package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket
import net.minecraft.util.math.Direction
import net.minecraft.util.math.BlockPos
import org.kamiblue.client.event.events.PlayerInteractEvent
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.mixin.extension.blockHitDelay
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.TimeUnit
import org.kamiblue.client.util.threads.safeListener
import java.util.*

internal object FastBreak : Module(
    name = "FastBreak",
    category = Category.PLAYER,
    description = "Breaks block faster and nullifies the break delay"
) {
    private val breakDelay by setting("Break Delay", 0, 0..5, 1)
    private val packetMine by setting("Packet Mine", true)
    private val sneakTrigger by setting("Sneak Trigger", true, { packetMine })
    private val morePackets by setting("More Packets", false, { packetMine })
    private val spamDelay by setting("Spam Delay", 4, 1..10, 1, { packetMine })

    private val spamTimer = TickTimer(TimeUnit.TICKS)
    private var miningInfo: Triple<Long, BlockPos, Direction>? = null

    init {
        onDisable {
            miningInfo = null
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (it.phase != TickEvent.Phase.END) return@safeListener

            if (breakDelay != 5 && playerController.blockHitDelay == 5) {
                playerController.blockHitDelay = breakDelay
            }

            if (packetMine) {
                doPacketMine(miningInfo)
            } else {
                miningInfo = null
            }
        }

        safeListener<PlayerInteractEvent.LeftClickBlock> { event ->
            if (!packetMine || sneakTrigger && !player.isSneaking) return@safeListener

            event.face?.let {
                miningInfo = Triple(System.currentTimeMillis(), event.pos, it)
            }
        }

        safeListener<PacketEvent.Send> {
            if (it.packet is PlayerActionC2SPacket
                && it.packet.action == PlayerActionC2SPacket.Action.ABORT_DESTROY_BLOCK
                && it.packet.pos == miningInfo?.second) {
                it.cancel()
            }
        }
    }

    private fun SafeClientEvent.doPacketMine(triple: Triple<Long, BlockPos, Direction>?) {
        if (triple == null) return

        if (spamTimer.tick(spamDelay.toLong())) {
            val (startTime, pos, facing) = triple

            if (System.currentTimeMillis() - startTime > 10000L || world.isAir(pos)) {
                miningInfo = null
            } else {
                if (morePackets) connection.sendPacket(PlayerActionC2SPacket(PlayerActionC2SPacket.Action.START_DESTROY_BLOCK, pos, facing))
                connection.sendPacket(PlayerActionC2SPacket(PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, pos, facing))
            }
        }
    }
}