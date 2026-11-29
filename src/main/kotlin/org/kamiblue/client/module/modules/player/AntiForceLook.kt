package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.event.listener.listener

internal object AntiForceLook : Module(
    name = "AntiForceLook",
    category = Category.PLAYER,
    description = "Stops server packets from turning your head"
) {
    init {
        listener<PacketEvent.Receive> {
            if (it.packet !is PlayerPositionLookS2CPacket || mc.player == null) return@listener
            it.packet.yaw = mc.player!!.yaw
            it.packet.pitch = mc.player!!.pitch
        }
    }
}