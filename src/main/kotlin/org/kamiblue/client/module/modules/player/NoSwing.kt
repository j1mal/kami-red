package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener

internal object NoSwing : Module(
    name = "NoSwing",
    category = Category.PLAYER,
    description = "Cancels server or client swing animation"
) {
    private val mode = setting("Mode", Mode.CLIENT)

    private enum class Mode {
        CLIENT, SERVER
    }

    init {
        listener<PacketEvent.Send> {
            if (mode.value == Mode.SERVER && it.packet is HandSwingC2SPacket) it.cancel()
        }

        safeListener<TickEvent.ClientTickEvent> {
            player.handSwinging = false
            player.handSwingTicks = 0
            player.handSwingProgress = 0.0f
            player.lastHandSwingProgress = 0.0f
        }
    }
}