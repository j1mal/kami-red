package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket
import org.kamiblue.client.event.Phase
import org.kamiblue.client.event.events.OnUpdateWalkingPlayerEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.event.events.PlayerTravelEvent
import org.kamiblue.client.manager.managers.PlayerPacketManager
import org.kamiblue.client.manager.managers.PlayerPacketManager.sendPlayerPacket
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.MovementUtils
import org.kamiblue.client.util.MovementUtils.calcMoveYaw
import org.kamiblue.client.util.threads.runSafe
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener
import kotlin.math.cos
import kotlin.math.sin

internal object Flight : Module(
    name = "Flight",
    category = Category.MOVEMENT,
    description = "Makes the player fly",
    modulePriority = 500
) {
    private val mode by setting("Mode", FlightMode.VANILLA)
    private val speed by setting("Speed", 1.0f, 0.0f..10.0f, 0.1f)
    private val glideSpeed by setting("Glide Speed", 0.05, 0.0..0.3, 0.001)

    private enum class FlightMode {
        VANILLA, STATIC, PACKET
    }

    init {
        onDisable {
            runSafe {
                player.abilities?.apply {
                    flying = false
                    flySpeed = 0.05f
                }
            }
        }

        safeListener<PlayerTravelEvent> {
            when (mode) {
                FlightMode.STATIC -> {
                    player.abilities.flying = true
                    player.abilities.flySpeed = speed

                    player.motionX = 0.0
                    player.motionY = -glideSpeed
                    player.motionZ = 0.0

                    if (mc.options.keyJump.isPressed) player.motionY += speed / 2.0f
                    if (mc.options.keySneak.isPressed) player.motionY -= speed / 2.0f
                }
                FlightMode.VANILLA -> {
                    player.abilities.flying = true
                    player.abilities.flySpeed = speed / 11.11f

                    if (glideSpeed != 0.0
                        && !mc.options.keyJump.isPressed
                        && !mc.options.keySneak.isPressed) player.motionY = -glideSpeed
                }
                FlightMode.PACKET -> {
                    it.cancel()

                    player.motionY = if (mc.options.keyJump.isPressed xor mc.options.keySneak.isPressed) {
                        if (mc.options.keyJump.isPressed) 0.0622
                        else -0.0622
                    } else {
                        if (MovementUtils.isInputting) {
                            val yaw = calcMoveYaw()
                            player.motionX = -sin(yaw) * 0.2f
                            player.motionZ = cos(yaw) * 0.2f
                        }
                        -glideSpeed
                    }

                    val posX = player.x + player.motionX
                    val posY = player.y + player.motionY
                    val posZ = player.z + player.motionZ

                    connection.sendPacket(PlayerMoveC2SPacket.Both(posX, posY, posZ, player.yaw, player.pitch, false))
                    connection.sendPacket(PlayerMoveC2SPacket.PositionOnly(posX, player.y - 42069, posZ, true))
                }
            }
        }

        listener<OnUpdateWalkingPlayerEvent> {
            if (mode != FlightMode.PACKET || it.phase != Phase.PRE) return@listener
            sendPlayerPacket {
                cancelAll()
            }
        }

        listener<PacketEvent.Receive> {
            if (mode == FlightMode.PACKET && it.packet is CloseScreenS2CPacket) it.cancel()
        }
    }
}
