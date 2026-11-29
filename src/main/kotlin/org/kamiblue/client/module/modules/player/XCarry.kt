package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.mixin.extension.windowID
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.event.listener.listener

internal object XCarry : Module(
    name = "XCarry",
    category = Category.PLAYER,
    description = "Store items in crafting slots"
) {
    init {
        listener<PacketEvent.Send> {
            if (it.packet is CloseHandledScreenC2SPacket && it.packet.windowID == 0) {
                it.cancel()
            }
        }
    }
}