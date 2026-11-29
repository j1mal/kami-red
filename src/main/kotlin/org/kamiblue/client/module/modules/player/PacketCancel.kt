package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.network.packet.c2s.play.*
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.event.listener.listener

internal object PacketCancel : Module(
    name = "PacketCancel",
    description = "Cancels specific packets used for various actions",
    category = Category.PLAYER
) {
    private val all by setting("All", false)
    private val packetInput by setting("CPacket Input", true, { !all })
    private val packetPlayer by setting("CPacket Player", true, { !all })
    private val packetEntityAction by setting("CPacket Entity Action", true, { !all })
    private val packetUseEntity by setting("CPacket Use Entity", true, { !all })
    private val packetVehicleMove by setting("CPacket Vehicle Move", true, { !all })

    private var numPackets = 0

    override fun getHudInfo(): String {
        return numPackets.toString()
    }

    init {
        listener<PacketEvent.Send> {
            if (all
                || it.packet is PlayerInputC2SPacket && packetInput
                || it.packet is PlayerMoveC2SPacket && packetPlayer
                || it.packet is ClientCommandC2SPacket && packetEntityAction
                || it.packet is PlayerInteractEntityC2SPacket && packetUseEntity
                || it.packet is VehicleMoveC2SPacket && packetVehicleMove
            ) {
                it.cancel()
                numPackets++
            }
        }

        onDisable {
            numPackets = 0
        }
    }
}