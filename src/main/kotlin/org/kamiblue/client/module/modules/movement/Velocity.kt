package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.client.network.ClientPlayerEntity
import net.minecraft.entity.Entity
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.mixin.extension.packetMotionX
import org.kamiblue.client.mixin.extension.packetMotionY
import org.kamiblue.client.mixin.extension.packetMotionZ
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.safeListener
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.sqrt

/**
 * @see MixinEntity.applyEntityCollisionHead
 * @see MixinBlockLiquid.modifyAcceleration
 */
internal object Velocity : Module(
    name = "Velocity",
    alias = arrayOf("Knockback", "AntiKnockBack", "NoPush"),
    category = Category.MOVEMENT,
    description = "Modify player knockback by altering velocity",
) {
    private val horizontal by setting("Horizontal", 0f, -5f..5f, 0.05f)
    private val vertical by setting("Vertical", 0f, -5f..5f, 0.05f)
    private val noPush by setting("No Push", true)
    private val entity by setting("Entity", true, { noPush })
    private val liquid by setting("Liquid", true, { noPush })

    init {
        safeListener<PacketEvent.Receive> {
            if (it.packet is EntityVelocityUpdateS2CPacket) {
                with(it.packet) {
                    if (id != player.entityId) return@safeListener
                    if (isZero) {
                        it.cancel()
                    } else {
                        packetMotionX = (packetMotionX * horizontal).toInt()
                        packetMotionY = (packetMotionY * vertical).toInt()
                        packetMotionZ = (packetMotionZ * horizontal).toInt()
                    }
                }
            } else if (it.packet is ExplosionS2CPacket) {
                with(it.packet) {
                    if (isZero) {
                        it.cancel()
                    } else {
                        packetMotionX *= horizontal
                        packetMotionY *= vertical
                        packetMotionZ *= horizontal
                    }
                }
            }
        }
    }

    private val isZero get() = horizontal == 0.0f && vertical == 0.0f

    // Junky but not no compatibility issues
    @JvmStatic
    fun handleApplyEntityCollision(entity1: Entity, entity2: Entity, ci: CallbackInfo) {
        if (isDisabled || !noPush || !entity) return
        if (entity1.isConnectedThroughVehicle(entity2) || entity1.noClip || entity2.noClip) return

        val player = mc.player ?: return
        if (entity1 != player && entity2 != player) return

        var x = entity2.x - entity1.x
        var z = entity2.z - entity1.z
        var dist = max(x.absoluteValue, z.absoluteValue)

        if (dist < 0.01) return

        dist = sqrt(dist)
        x /= dist
        z /= dist

        val multiplier = (1.0 / dist).coerceAtMost(1.0)
        val collisionReduction = 1.0f - entity1.pushSpeedReduction

        x *= multiplier * 0.05 * collisionReduction
        z *= multiplier * 0.05 * collisionReduction

        entity1.addCollisionVelocity(player, -x, -z)
        entity2.addCollisionVelocity(player, x, z)

        ci.cancel()
    }

    private fun Entity.addCollisionVelocity(player: ClientPlayerEntity, x: Double, z: Double) {
        if (this != player && !hasPassengers()) {
            motionX += x
            motionZ += z
            velocityDirty = true
        }
    }

    @JvmStatic
    val cancelLiquidVelocity: Boolean
        get() = isEnabled && noPush && liquid
}
