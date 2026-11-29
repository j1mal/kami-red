package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.passive.AbstractDonkeyEntity
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.event.listener.listener

internal object MountBypass : Module(
    name = "MountBypass",
    category = Category.MISC,
    description = "Might allow you to mount chested animals on servers that block it"
) {
    init {
        listener<PacketEvent.Send> {
            if (it.packet !is PlayerInteractEntityC2SPacket || it.packet.type != PlayerInteractEntityC2SPacket.InteractionType.INTERACT_AT) return@listener
            if (it.packet.getEntity(mc.world!!) is AbstractDonkeyEntity) it.cancel()
        }
    }
}