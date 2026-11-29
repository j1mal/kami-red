package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.LivingEntity
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.event.events.PlayerMoveEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.BaritoneUtils
import org.kamiblue.client.util.MovementUtils
import org.kamiblue.client.util.MovementUtils.applySpeedPotionEffects
import org.kamiblue.client.util.MovementUtils.isInputting
import org.kamiblue.client.util.MovementUtils.setSpeed
import org.kamiblue.client.util.MovementUtils.speed
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.threads.runSafeR
import org.kamiblue.client.util.threads.safeListener

/**
 * @see org.kamiblue.client.mixin.client.player.MixinEntityPlayerSP.setSprinting
 */
internal object Sprint : Module(
    name = "Sprint",
    description = "Automatically makes the player sprint",
    category = Category.MOVEMENT
) {
    private val multiDirection by setting("Multi Direction", true, description = "Sprint in any direction")
    private val instant by setting("Instant", false, description = "Speeds up instantly")
    private val checkFlying by setting("Check Flying", true, description = "Cancels while flying")
    private val checkCollide by setting("Check Collide", true, description = "Cancels on colliding with blocks")
    private val checkCriticals by setting("Check Criticals", false, description = "Cancels on attack for criticals")

    private val attackTimer = TickTimer()

    init {
        safeListener<PacketEvent.Send>(-69420) {
            if (checkCriticals(it)) {
                player.isSprinting = false
                attackTimer.reset()
                connection.sendPacket(ClientCommandC2SPacket(player, ClientCommandC2SPacket.Mode.STOP_SPRINTING))
            }
        }

        safeListener<PlayerMoveEvent> {
            if (instant && player.onGround && player.isSprinting && !player.isSneaking && isInputting) {
                val speed = player.speed
                val targetSpeed = applySpeedPotionEffects(0.2805)

                if (speed > 0.0 && speed < targetSpeed) {
                    val multiplier = targetSpeed / speed
                    player.motionX *= multiplier
                    player.motionZ *= multiplier
                }
            }
        }
    }

    private fun SafeClientEvent.checkCriticals(event: PacketEvent) =
        checkCriticals
            && !event.cancelled
            && event.packet is PlayerInteractEntityC2SPacket
            && event.packet.type == PlayerInteractEntityC2SPacket.InteractionType.ATTACK
            && player.getAttackCooldownProgress(0.5f) > 0.9f
            && event.packet.getEntity(world) is LivingEntity

    init {
        safeListener<TickEvent.ClientTickEvent> {
            if (it.phase == TickEvent.Phase.START) {
                player.isSprinting = shouldSprint()
            }
        }
    }

    @JvmStatic
    fun shouldSprint() =
        runSafeR {
            !mc.options.keySneak.isPressed
                && !player.isFallFlying
                && player.hungerManager.foodLevel > 6
                && !BaritoneUtils.isPathing
                && checkMovementInput()
                && (!checkFlying || !player.abilities.flying)
                && (!checkCollide || !player.horizontalCollision)
                && (!checkCriticals || attackTimer.tick(100L, false))
        } ?: false

    private fun SafeClientEvent.checkMovementInput() =
        if (multiDirection) MovementUtils.isInputting else
            player.input.movementForward > 0.0f
}