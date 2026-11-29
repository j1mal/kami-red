package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.Entity
import net.minecraft.entity.passive.HorseBaseEntity
import net.minecraft.entity.passive.HorseEntity
import net.minecraft.entity.passive.PigEntity
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket
import net.minecraft.network.packet.s2c.play.VehicleMoveS2CPacket
import net.minecraft.util.Hand
import net.minecraft.world.chunk.EmptyChunk
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.event.events.PlayerTravelEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.EntityUtils.steerEntity
import org.kamiblue.client.util.MovementUtils
import org.kamiblue.client.util.MovementUtils.calcMoveYaw
import org.kamiblue.client.util.threads.safeListener
import kotlin.math.cos
import kotlin.math.sin

internal object EntitySpeed : Module(
    name = "EntitySpeed",
    category = Category.MOVEMENT,
    description = "Abuse client-sided movement to shape sound barrier breaking rideables"
) {
    private val speed by setting("Speed", 1.0f, 0.1f..25.0f, 0.1f)
    private val antiStuck by setting("Anti Stuck", true)
    private val flight by setting("Flight", false)
    private val glideSpeed by setting("Glide Speed", 0.1f, 0.0f..1.0f, 0.01f, { flight })
    private val upSpeed by setting("Up Speed", 1.0f, 0.0f..5.0f, 0.1f, { flight })

    init {
        safeListener<PlayerTravelEvent> {
            player.vehicle?.let { entity ->
                if (entity is PigEntity || entity is HorseBaseEntity && entity.primaryPassenger == player) {
                    steerEntity(entity, speed, antiStuck)

                    if (entity is HorseEntity) {
                        entity.yaw = player.yaw
                    }

                    if (flight) fly(entity)
                }
            }
        }
    }

    private fun fly(entity: Entity) {
        if (!entity.isTouchingWater) entity.motionY = -glideSpeed.toDouble()
        if (mc.options.keyJump.isPressed) entity.motionY += upSpeed / 2.0
    }
}
