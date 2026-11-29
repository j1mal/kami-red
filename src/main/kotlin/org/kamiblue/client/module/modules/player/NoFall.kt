package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*
import org.kamiblue.client.util.world.rayTrace

import net.minecraft.item.Items
import net.minecraft.item.BlockItem
import net.minecraft.item.ItemStack
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.util.math.Direction
import net.minecraft.util.Hand
import net.minecraft.util.math.BlockPos
import net.minecraft.util.hit.HitResult
import net.minecraft.util.math.Vec3d
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.EntityUtils
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.client.util.world.getGroundPos

internal object NoFall : Module(
    name = "NoFall",
    category = Category.PLAYER,
    description = "Prevents fall damage"
) {
    private val distance = setting("Distance", 3, 1..10, 1)
    private val mode = setting("Mode", Mode.CATCH)
    private val fallModeSetting = setting("Fall", FallMode.PACKET, { mode.value == Mode.FALL })
    private val catchModeSetting = setting("Catch", CatchMode.MOTION, { mode.value == Mode.CATCH })
    private val voidOnly = setting("Void Only", false, { mode.value == Mode.CATCH })

    private enum class Mode {
        FALL, CATCH
    }

    private enum class FallMode {
        BUCKET, PACKET
    }

    private enum class CatchMode {
        BLOCK, MOTION
    }

    private var last: Long = 0

    init {
        safeListener<PacketEvent.Send> {
            if (it.packet !is PlayerMoveC2SPacket || player.isFallFlying) return@safeListener
            if ((mode.value == Mode.FALL && fallModeSetting.value == FallMode.PACKET || mode.value == Mode.CATCH)) {
                it.packet.onGround = true
            }
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (player.isCreative || player.isSpectator || !fallDistCheck()) return@safeListener
            if (mode.value == Mode.FALL) {
                fallMode()
            } else if (mode.value == Mode.CATCH) {
                catchMode()
            }
        }
    }

    private fun SafeClientEvent.fallDistCheck() = (!voidOnly.value && player.fallDistance >= distance.value) || world.getGroundPos(player).y == -69420.0

    // TODO: This really needs a rewrite to spoof placing and the such instead of manual rotations
    private fun SafeClientEvent.fallMode() {
        if (fallModeSetting.value == FallMode.BUCKET && player.dimension != -1 && !EntityUtils.isAboveLiquid(player) && System.currentTimeMillis() - last > 100) {
            val posVec = player.positionVector
            val result = world.rayTrace(posVec, posVec.add(0.0, -5.33, 0.0), true, true, false)

            if (result != null && result.type == HitResult.Type.BLOCK) {
                var hand = Hand.MAIN_HAND
                if (player.offHandStack.item === Items.WATER_BUCKET) hand = Hand.OFF_HAND else if (player.mainHandStack.item !== Items.WATER_BUCKET) {
                    for (i in 0..8) if (player.inventory.getStack(i).item === Items.WATER_BUCKET) {
                        player.inventory.selectedSlot = i
                        player.pitch = 90f
                        last = System.currentTimeMillis()
                        return
                    }
                    return
                }

                player.pitch = 90f
                playerController.interactItem(player, world, hand)
            }
        }
    }

    private fun SafeClientEvent.catchMode() {
        when (catchModeSetting.value) {
            CatchMode.BLOCK -> {
                var slot = -1
                for (i in 0..8) {
                    val stack = player.inventory.getStack(i)
                    if (stack != ItemStack.EMPTY && stack.item is BlockItem) {
                        slot = i
                    }
                }

                if (slot == -1) {
                    MessageSendHelper.sendChatMessage("$chatName Missing blocks for Catch Mode Block!")
                    return
                } else {
                    player.inventory.selectedSlot = slot
                }

                val posVec = player.positionVector
                val result = world.rayTrace(posVec, posVec.add(0.0, -5.33, 0.0), true, true, false)
                if (result != null && result.type == HitResult.Type.BLOCK) {
                    placeBlock(); placeBlock(); placeBlock() // yes
                }
            }
            CatchMode.MOTION -> {
                player.motionY = 10.0
                player.motionY = -1.0
            }
        }
    }

    private fun SafeClientEvent.placeBlock() {
        val hitVec = Vec3d.of(player.blockPos).add(0.0, -1.0, 0.0)
        playerController.interactBlock(player, world, Hand.MAIN_HAND, net.minecraft.util.hit.BlockHitResult(hitVec, Direction.DOWN, BlockPos(hitVec), false))
        player.networkHandler.sendPacket(HandSwingC2SPacket(Hand.MAIN_HAND))
    }
}