package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.minecraft.network.packet.c2s.play.KeepAliveC2SPacket
import net.minecraft.network.packet.s2c.play.KeepAliveS2CPacket
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.defaultScope
import org.kamiblue.client.util.threads.onMainThreadSafe
import org.kamiblue.event.listener.listener

internal object PingSpoof : Module(
    name = "PingSpoof",
    category = Category.MISC,
    description = "Cancels or adds delay to your ping packets"
) {
    private val delay = setting("Delay", 100, 0..2000, 25)

    init {
        listener<PacketEvent.Receive> {
            if (it.packet is KeepAliveS2CPacket) {
                it.cancel()
                defaultScope.launch {
                    delay(delay.value.toLong())
                    onMainThreadSafe {
                        connection.sendPacket(KeepAliveC2SPacket(it.packet.id))
                    }
                }
            }
        }
    }
}
