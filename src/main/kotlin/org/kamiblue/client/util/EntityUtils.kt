package org.kamiblue.client.util

import org.kamiblue.client.util.compat.*

import net.minecraft.block.FluidBlock
import net.minecraft.client.MinecraftClient
import net.minecraft.entity.Entity
import net.minecraft.entity.passive.PassiveEntity
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.SpawnGroup
import net.minecraft.entity.ItemEntity
import net.minecraft.entity.mob.EndermanEntity
import net.minecraft.entity.passive.IronGolemEntity
import net.minecraft.entity.mob.ZombifiedPiglinEntity
import net.minecraft.entity.passive.*
import net.minecraft.entity.mob.*
import net.minecraft.entity.mob.*
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import net.minecraft.world.chunk.EmptyChunk
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.manager.managers.FriendManager
import org.kamiblue.client.util.MovementUtils.calcMoveYaw
import org.kamiblue.client.util.items.id
import org.kamiblue.client.util.world.rayTrace
import org.kamiblue.client.util.math.VectorUtils.toBlockPos
import org.kamiblue.commons.extension.ceilToInt
import org.kamiblue.commons.extension.floorToInt
import kotlin.math.cos
import kotlin.math.sin

object EntityUtils {
    private val mc = MinecraftClient.getInstance()

    val Entity.flooredPosition get() = BlockPos(posX.floorToInt(), posY.floorToInt(), posZ.floorToInt())
    val Entity.prevPosVector get() = Vec3d(this.prevX, this.prevY, this.prevZ)

    val Entity.isPassive
        get() = this is AnimalEntity
            || this is PassiveEntity
            || this is TameableEntity
            || this is net.minecraft.entity.mob.AmbientEntity
            || this is net.minecraft.entity.passive.SquidEntity

    val Entity.isNeutral get() = isNeutralMob(this) && !isMobAggressive(this)

    val Entity.isHostile get() = isMobAggressive(this)

    val Entity.isInOrAboveLiquid get() = world.containsFluid(boundingBox.stretch(0.0, -1.0, 0.0).contract(0.001))

    val PlayerEntity.isFakeOrSelf get() = this == mc.player || this == mc.cameraEntity || this.entityId < 0

    private fun isNeutralMob(entity: Entity) = entity is ZombifiedPiglinEntity
        || entity is WolfEntity
        || entity is EndermanEntity
        || entity is IronGolemEntity

    private fun isMobAggressive(entity: Entity) = when (entity) {
        is ZombifiedPiglinEntity -> {
            // arms raised = aggressive, angry = either game or we have set the anger cooldown
            entity.isAttacking || entity.hasAngerTime()
        }
        is WolfEntity -> {
            entity.hasAngerTime() && mc.player != entity.owner
        }
        is EndermanEntity -> {
            entity.isAngry
        }
        is IronGolemEntity -> {
            entity.attacker != null
        }
        else -> {
            entity.type.spawnGroup == SpawnGroup.MONSTER
        }
    }

    fun mobTypeSettings(entity: Entity, mobs: Boolean, passive: Boolean, neutral: Boolean, hostile: Boolean): Boolean {
        return mobs && (passive && entity.isPassive || neutral && entity.isNeutral || hostile && entity.isHostile)
    }

    /**
     * Find the entities interpolated position
     */
    fun getInterpolatedPos(entity: Entity, ticks: Float): Vec3d = entity.prevPosVector.add(getInterpolatedAmount(entity, ticks))

    /**
     * Find the entities interpolated amount
     */
    fun getInterpolatedAmount(entity: Entity, ticks: Float): Vec3d = entity.positionVector.subtract(entity.prevPosVector).multiply(ticks.toDouble())

    fun isAboveLiquid(entity: Entity) = isAboveLiquid(entity, false)

    fun isAboveLiquid(entity: Entity, packet: Boolean): Boolean {
        mc.world?.let {
            val y = entity.y -
                // increasing this seems to flag more in NCP but needs to be increased so the player lands on solid water
                when {
                    packet -> 0.03
                    entity is PlayerEntity -> 0.2
                    else -> 0.5
                }

            val flooredY = y.toInt()

            for (x in entity.x.floorToInt() until entity.x.ceilToInt()) {
                for (z in entity.z.floorToInt() until entity.z.ceilToInt()) {
                    if (it.getBlockState(BlockPos(x, flooredY, z)).block is FluidBlock) return true
                }
            }
        }

        return false
    }

    fun getTargetList(player: Array<Boolean>, mobs: Array<Boolean>, invisible: Boolean, range: Float, ignoreSelf: Boolean = true): ArrayList<LivingEntity> {
        val world = mc.world ?: return ArrayList()
        val self = mc.player ?: return ArrayList()
        val entityList = ArrayList<LivingEntity>()
        val clonedList = world.entities.toList()
        for (entity in clonedList) {
            /* Entity type check */
            if (entity !is LivingEntity) continue
            if (ignoreSelf && entity.entityName == self.entityName) continue
            if (entity == mc.cameraEntity) continue
            if (entity is PlayerEntity) {
                if (!player[0]) continue
                if (!playerTypeCheck(entity, player[1], player[2])) continue
            } else if (!mobTypeSettings(entity, mobs[0], mobs[1], mobs[2], mobs[3])) continue

            if (self.hasVehicle() && entity == self.vehicle) continue // Riding entity check
            if (self.distanceTo(entity) > range) continue // Distance check
            if (entity.health <= 0) continue // HP check
            if (!invisible && entity.isInvisible) continue
            entityList.add(entity)
        }
        return entityList
    }

    fun playerTypeCheck(player: PlayerEntity, friend: Boolean, sleeping: Boolean) = (friend || !FriendManager.isFriend(player.entityName))
        && (sleeping || !player.isSleeping)

    /**
     * Ray tracing the 8 vertex of the entity bounding box
     *
     * @return [Vec3d] of the visible vertex, null if none
     */
    fun canEntityHitboxBeSeen(entity: Entity): Vec3d? {
        val self = mc.player ?: return null
        val world = mc.world ?: return null
        val playerPos = self.positionVector.add(0.0, self.standingEyeHeight.toDouble(), 0.0)
        val box = entity.boundingBox
        val xArray = arrayOf(box.minX + 0.1, box.maxX - 0.1)
        val yArray = arrayOf(box.minY + 0.1, box.maxY - 0.1)
        val zArray = arrayOf(box.minZ + 0.1, box.maxZ - 0.1)

        for (x in xArray) for (y in yArray) for (z in zArray) {
            val vertex = Vec3d(x, y, z)
            if (world.rayTrace(vertex, playerPos, false, true, false) == null) return vertex
        }
        return null
    }

    fun canEntityFeetBeSeen(entityIn: Entity): Boolean {
        val self = mc.player ?: return false
        return mc.world?.rayTrace(self.getCameraPosVec(1f), entityIn.positionVector, false, true, false) == null
    }

    fun SafeClientEvent.getDroppedItems(itemId: Int, range: Float): ArrayList<ItemEntity> {
        val entityList = ArrayList<ItemEntity>()
        for (entity in world.entities) {
            if (entity !is ItemEntity) continue /* Entites that are dropped item */
            if (entity.stack.item.id != itemId) continue /* Dropped items that are has give item id */
            if (entity.distanceTo(player) > range) continue /* Entities within specified  blocks radius */

            entityList.add(entity)
        }
        return entityList
    }

    fun SafeClientEvent.getDroppedItem(itemId: Int, range: Float) =
        getDroppedItems(itemId, range)
            .minByOrNull { player.distanceTo(it) }
            ?.positionVector
            ?.toBlockPos()

    fun SafeClientEvent.steerEntity(entity: Entity, speed: Float, antiStuck: Boolean) {
        val yawRad = calcMoveYaw()

        val motionX = -sin(yawRad) * speed
        val motionZ = cos(yawRad) * speed

        if (MovementUtils.isInputting && !isBorderingChunk(entity, motionX, motionZ, antiStuck)) {
            entity.motionX = motionX
            entity.motionZ = motionZ
        } else {
            entity.motionX = 0.0
            entity.motionZ = 0.0
        }
    }

    private fun SafeClientEvent.isBorderingChunk(entity: Entity, motionX: Double, motionZ: Double, antiStuck: Boolean): Boolean {
        return antiStuck && world.getChunk((entity.x + motionX).toInt() shr 4, (entity.z + motionZ).toInt() shr 4) is EmptyChunk
    }
}