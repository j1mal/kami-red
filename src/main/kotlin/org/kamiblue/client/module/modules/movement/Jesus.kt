package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.block.Block
import net.minecraft.block.FluidBlock
import net.minecraft.entity.Entity
import net.minecraft.entity.vehicle.BoatEntity
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.util.math.Box
import net.minecraft.util.math.BlockPos
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.event.events.PlayerTravelEvent
import org.kamiblue.client.mixin.extension.moving
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.BaritoneUtils
import org.kamiblue.client.util.EntityUtils
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.commons.extension.ceilToInt
import org.kamiblue.commons.extension.floorToInt

internal object Jesus : Module(
    name = "Jesus",
    description = "Allows you to walk on water",
    category = Category.MOVEMENT
) {
    private val mode by setting("Mode", Mode.SOLID)

    private enum class Mode {
        SOLID, DOLPHIN
    }

    private val waterWalkBox = Box(0.0, 0.0, 0.0, 1.0, 0.99, 1.0)

    init {
        onToggle {
        }

        safeListener<PlayerTravelEvent> {
            if (mc.options.keySneak.isPressed || player.fallDistance > 3.0f || !isInWater(player)) return@safeListener

            if (mode == Mode.DOLPHIN) {
                player.motionY += 0.03999999910593033 // regular jump speed
            } else {
                player.motionY = 0.1

                player.vehicle?.let {
                    if (it !is BoatEntity) it.motionY = 0.3
                }
            }
        }

        safeListener<PacketEvent.Send> {
            if (it.packet !is PlayerMoveC2SPacket || !it.packet.moving) return@safeListener
            if (mc.options.keySneak.isPressed || player.age % 2 != 0) return@safeListener

            val entity = player.vehicle ?: player

            if (EntityUtils.isAboveLiquid(entity, true) && !isInWater(entity)) {
                it.packet.y += 0.02
            }
        }
    }

    private val waterWalkShape = net.minecraft.util.shape.VoxelShapes.cuboid(0.0, 0.0, 0.0, 1.0, 0.99, 1.0)

    /**
     * Returns a solid collision shape for liquids below the player (1.12: addCollisionBoxToList).
     * Called from MixinAbstractBlockState.getCollisionShape. On the client only the player (and its vehicle)
     * moves with collisions, so the player state is used for the checks.
     */
    @JvmStatic
    fun getCollisionShape(state: net.minecraft.block.BlockState, pos: BlockPos, context: net.minecraft.block.ShapeContext): net.minecraft.util.shape.VoxelShape? {
        if (isDisabled || mode == Mode.DOLPHIN) return null
        if (context === net.minecraft.block.ShapeContext.absent()) return null
        if (state.block !is FluidBlock) return null
        if (mc.options.keySneak.isPressed) return null

        val player = mc.player ?: return null
        if (player.fallDistance > 3.0f) return null

        val entity = player.vehicle ?: player
        if (entity is BoatEntity) return null
        if (isInWater(entity) || entity.y < pos.y) return null
        if (!EntityUtils.isAboveLiquid(entity)) return null

        return waterWalkShape
    }

    private fun isInWater(entity: Entity): Boolean {
        mc.world?.let {
            val y = (entity.y + 0.01).floorToInt()

            for (x in entity.x.floorToInt() until entity.x.ceilToInt()) {
                for (z in entity.z.floorToInt() until entity.z.ceilToInt()) {
                    val pos = BlockPos(x, y, z)
                    if (it.getBlockState(pos).block is FluidBlock) return true
                }
            }
        }

        return false
    }

}