package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.client.option.KeyBinding
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.PlayerTravelEvent
import org.kamiblue.client.manager.managers.TimerManager.modifyTimer
import org.kamiblue.client.manager.managers.TimerManager.resetTimer
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.BaritoneUtils
import org.kamiblue.client.util.EntityUtils.isInOrAboveLiquid
import org.kamiblue.client.util.MovementUtils
import org.kamiblue.client.util.MovementUtils.applySpeedPotionEffects
import org.kamiblue.client.util.MovementUtils.calcMoveYaw
import org.kamiblue.client.util.MovementUtils.setSpeed
import org.kamiblue.client.util.MovementUtils.speed
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.TimeUnit
import org.kamiblue.client.util.threads.safeListener
import kotlin.math.cos
import kotlin.math.sin

internal object Strafe : Module(
    name = "Strafe",
    category = Category.MOVEMENT,
    description = "Improves control in air",
    modulePriority = 100
) {
    private val mode by setting("Mode", SpeedBoost.NCP)
    private val page by setting("Page", Page.GENERIC_SETTINGS)

    /* Generic Settings */
    private val airSpeedBoost by setting("Air Speed Boost", true, { page == Page.GENERIC_SETTINGS })
    private val groundSpeedBoost by setting("Ground Speed Boost", true, { page == Page.GENERIC_SETTINGS })
    private val timerBoost by setting("Timer Boost", true, { page == Page.GENERIC_SETTINGS })
    private val autoJump by setting("Auto Jump", true, { page == Page.GENERIC_SETTINGS })
    private val onHoldingSprint by setting("On Holding Sprint", false, { page == Page.GENERIC_SETTINGS })
    private val cancelInertia by setting("Cancel Inertia", false, { page == Page.GENERIC_SETTINGS })

    /* NCP Mode */
    private val ncpStrict by setting("NCP Strict", false, { mode == SpeedBoost.NCP && page == Page.MODE_SETTINGS })

    /* Custom Mode */
    private val settingSpeed by setting("Speed", 0.28, 0.0..1.0, 0.01, { mode == SpeedBoost.CUSTOM && page == Page.MODE_SETTINGS })
    private val constantSpeed by setting("Constant Speed", false, { mode == SpeedBoost.CUSTOM && page == Page.MODE_SETTINGS })

    private enum class SpeedBoost {
        NCP, CUSTOM
    }

    private enum class Page {
        GENERIC_SETTINGS, MODE_SETTINGS
    }

    private var jumpTicks = 0
    private val strafeTimer = TickTimer(TimeUnit.TICKS)

    init {
        onDisable {
            reset()
        }

        safeListener<PlayerTravelEvent> {
            if (!shouldStrafe) {
                reset()
                if (cancelInertia && !strafeTimer.tick(2L, false)) {
                    player.motionX = 0.0
                    player.motionZ = 0.0
                }
                return@safeListener
            }


            if (airSpeedBoost) player.flyingSpeed = 0.029f
            if (timerBoost) modifyTimer(45.87155914306640625f)
            if (!player.horizontalCollision) {
                if (autoJump) jump()
                setSpeed(getSpeed())
            }

            strafeTimer.reset()
        }
    }

    private fun reset() {
        mc.player?.flyingSpeed = 0.02f
        resetTimer()
        jumpTicks = 0
    }

    private val SafeClientEvent.shouldStrafe: Boolean
        get() = !player.abilities.flying
            && !player.isFallFlying
            && !mc.options.keySneak.isPressed
            && (!onHoldingSprint || mc.options.keySprint.isPressed)
            && !BaritoneUtils.isPathing
            && MovementUtils.isInputting
            && !(player.isInOrAboveLiquid || player.isInWeb)

    private fun SafeClientEvent.jump() {
        if (player.onGround && jumpTicks <= 0) {
            if (player.isSprinting) {
                val yaw = calcMoveYaw()
                player.motionX -= sin(yaw) * 0.2
                player.motionZ += cos(yaw) * 0.2
            }

            KeyBinding.setKeyPressed(mc.options.keyJump.boundKey, false)
            player.motionY = 0.41
            player.velocityDirty = true
            jumpTicks = 5
        }

        jumpTicks--
    }

    private fun SafeClientEvent.getSpeed(): Double = when (mode) {
        SpeedBoost.NCP -> {
            if (shouldBoostGroundSpeed) {
                val speed = if (ncpStrict) 0.26 else 0.28
                applySpeedPotionEffects(speed).toDouble()
            } else {
                player.speed.toDouble()
            }
        }
        SpeedBoost.CUSTOM -> {
            when {
                constantSpeed -> {
                    settingSpeed.toDouble()
                }
                shouldBoostGroundSpeed -> {
                    applySpeedPotionEffects(settingSpeed.toDouble())
                }
                else -> {
                    player.speed.toDouble()
                }
            }
        }
    }

    private val SafeClientEvent.shouldBoostGroundSpeed
        get() = groundSpeedBoost && player.onGround
}
