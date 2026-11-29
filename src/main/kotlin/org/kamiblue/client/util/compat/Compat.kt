@file:Suppress("NOTHING_TO_INLINE", "unused")

package org.kamiblue.client.util.compat

import net.minecraft.client.MinecraftClient
import net.minecraft.entity.Entity
import net.minecraft.util.math.Vec3d

/*
 * Small 1.12.2 style helpers on top of the 1.16.5 API.
 *
 * 1.16 stores entity motion as an immutable Vec3d (velocity), these keep the per-axis
 * read / write access the original module code was written against.
 */

var Entity.motionX: Double
    get() = velocity.x
    set(value) {
        val v = velocity
        setVelocity(value, v.y, v.z)
    }

var Entity.motionY: Double
    get() = velocity.y
    set(value) {
        val v = velocity
        setVelocity(v.x, value, v.z)
    }

var Entity.motionZ: Double
    get() = velocity.z
    set(value) {
        val v = velocity
        setVelocity(v.x, v.y, value)
    }

/** Entity position as a vector (1.12: Entity.getPositionVector) */
inline val Entity.positionVector: Vec3d get() = pos

/** Partial ticks of the current frame */
inline val MinecraftClient.renderPartialTicks: Float get() = tickDelta

// ---- Entity position / rotation (1.12 field names) ----

var Entity.posX: Double
    get() = x
    set(value) = setPos(value, y, z)

var Entity.posY: Double
    get() = y
    set(value) = setPos(x, value, z)

var Entity.posZ: Double
    get() = z
    set(value) = setPos(x, y, value)

var Entity.prevPosX: Double
    get() = prevX
    set(value) {
        prevX = value
    }

var Entity.prevPosY: Double
    get() = prevY
    set(value) {
        prevY = value
    }

var Entity.prevPosZ: Double
    get() = prevZ
    set(value) {
        prevZ = value
    }

var Entity.rotationYaw: Float
    get() = yaw
    set(value) {
        yaw = value
    }

var Entity.rotationPitch: Float
    get() = pitch
    set(value) {
        pitch = value
    }

var Entity.prevRotationYaw: Float
    get() = prevYaw
    set(value) {
        prevYaw = value
    }

var Entity.prevRotationPitch: Float
    get() = prevPitch
    set(value) {
        prevPitch = value
    }

val Entity.entityBoundingBox: net.minecraft.util.math.Box get() = boundingBox

val Entity.isInWeb: Boolean get() = movementMultiplier != Vec3d.ZERO

// ---- Movement input (1.12 MovementInput field names) ----

var net.minecraft.client.input.Input.moveForward: Float
    get() = movementForward
    set(value) {
        movementForward = value
    }

var net.minecraft.client.input.Input.moveStrafe: Float
    get() = movementSideways
    set(value) {
        movementSideways = value
    }

var net.minecraft.client.input.Input.forwardKeyDown: Boolean
    get() = pressingForward
    set(value) {
        pressingForward = value
    }

var net.minecraft.client.input.Input.backKeyDown: Boolean
    get() = pressingBack
    set(value) {
        pressingBack = value
    }

var net.minecraft.client.input.Input.leftKeyDown: Boolean
    get() = pressingLeft
    set(value) {
        pressingLeft = value
    }

var net.minecraft.client.input.Input.rightKeyDown: Boolean
    get() = pressingRight
    set(value) {
        pressingRight = value
    }

var net.minecraft.client.input.Input.jump: Boolean
    get() = jumping
    set(value) {
        jumping = value
    }

var net.minecraft.client.input.Input.sneak: Boolean
    get() = sneaking
    set(value) {
        sneaking = value
    }

// ---- Living entity movement fields ----

var net.minecraft.entity.LivingEntity.moveForward: Float
    get() = forwardSpeed
    set(value) {
        forwardSpeed = value
    }

var net.minecraft.entity.LivingEntity.moveStrafing: Float
    get() = sidewaysSpeed
    set(value) {
        sidewaysSpeed = value
    }

// ---- Hit results ----

val net.minecraft.util.hit.HitResult.blockPos: net.minecraft.util.math.BlockPos
    get() = (this as? net.minecraft.util.hit.BlockHitResult)?.blockPos ?: net.minecraft.util.math.BlockPos(pos)

val net.minecraft.util.hit.HitResult.side: net.minecraft.util.math.Direction
    get() = (this as? net.minecraft.util.hit.BlockHitResult)?.side ?: net.minecraft.util.math.Direction.UP

val net.minecraft.util.hit.HitResult.entity: Entity?
    get() = (this as? net.minecraft.util.hit.EntityHitResult)?.entity

val net.minecraft.util.hit.HitResult.typeOfHit: net.minecraft.util.hit.HitResult.Type get() = type
val net.minecraft.util.hit.HitResult.hitVec: Vec3d get() = pos

// ---- Network / player list ----

val net.minecraft.client.network.ClientPlayNetworkHandler.playerInfoMap: Collection<net.minecraft.client.network.PlayerListEntry>
    get() = playerList

val net.minecraft.client.network.PlayerListEntry.gameProfile: com.mojang.authlib.GameProfile get() = profile
val net.minecraft.client.network.PlayerListEntry.responseTime: Int get() = latency

// ---- Inventory ----

val net.minecraft.screen.ScreenHandler.inventorySlots: List<net.minecraft.screen.slot.Slot> get() = slots
val net.minecraft.screen.slot.Slot.slotNumber: Int get() = id
val net.minecraft.screen.slot.Slot.xPos: Int get() = x
val net.minecraft.screen.slot.Slot.yPos: Int get() = y

// ---- Math ----

fun net.minecraft.util.math.Box.grow(value: Double): net.minecraft.util.math.Box = expand(value)
fun net.minecraft.util.math.Box.grow(x: Double, y: Double, z: Double): net.minecraft.util.math.Box = expand(x, y, z)

fun net.minecraft.util.math.BlockPos.distanceSqToCenter(x: Double, y: Double, z: Double): Double =
    getSquaredDistance(x, y, z, true)

// ---- World ----

fun net.minecraft.world.World.collidesWithAnyBlock(box: net.minecraft.util.math.Box): Boolean =
    getBlockCollisions(null, box).findAny().isPresent

fun net.minecraft.world.World.checkNoEntityCollision(box: net.minecraft.util.math.Box): Boolean =
    getOtherEntities(null, box) { !it.removed && it.inanimate.not() }.isEmpty()

fun <T : Entity> net.minecraft.world.World.getEntitiesWithinAABB(clazz: Class<T>, box: net.minecraft.util.math.Box): List<T> =
    getEntitiesByClass(clazz, box) { true }

fun net.minecraft.world.World.getEntitiesWithinAABBExcludingEntity(entity: Entity?, box: net.minecraft.util.math.Box): List<Entity> =
    getOtherEntities(entity, box) { true }

// ---- Client ----

val MinecraftClient.isCallingFromMinecraftThread: Boolean get() = isOnThread

// ---- Registries (1.12: Block.REGISTRY / Item.REGISTRY) ----

val net.minecraft.block.Block.registryName: net.minecraft.util.Identifier
    get() = net.minecraft.util.registry.Registry.BLOCK.getId(this)

val net.minecraft.item.Item.registryName: net.minecraft.util.Identifier
    get() = net.minecraft.util.registry.Registry.ITEM.getId(this)

fun blockFromName(name: String): net.minecraft.block.Block? {
    val id = net.minecraft.util.Identifier.tryParse(name.lowercase()) ?: return null
    return net.minecraft.util.registry.Registry.BLOCK.getOrEmpty(id).orElse(null)
}

fun itemFromName(name: String): net.minecraft.item.Item? {
    val id = net.minecraft.util.Identifier.tryParse(name.lowercase()) ?: return null
    return net.minecraft.util.registry.Registry.ITEM.getOrEmpty(id).orElse(null)
}

val allBlockIds: Set<net.minecraft.util.Identifier> get() = net.minecraft.util.registry.Registry.BLOCK.ids
val allItemIds: Set<net.minecraft.util.Identifier> get() = net.minecraft.util.registry.Registry.ITEM.ids

fun net.minecraft.item.Item.getItemStackDisplayName(stack: net.minecraft.item.ItemStack): String = getName(stack).string

fun net.minecraft.block.Block.toItem(): net.minecraft.item.Item = asItem()

// ---- Dimensions (1.12 used integer ids: -1 nether, 0 overworld, 1 end) ----

val net.minecraft.world.World.dimensionId: Int
    get() = when (registryKey) {
        net.minecraft.world.World.NETHER -> -1
        net.minecraft.world.World.END -> 1
        else -> 0
    }

val Entity.dimension: Int get() = world.dimensionId

// ---- GlStateManager.translate/scale took floats or doubles in 1.12 ----

fun glTranslate(x: Number, y: Number, z: Number) =
    com.mojang.blaze3d.systems.RenderSystem.translated(x.toDouble(), y.toDouble(), z.toDouble())

fun glScale(x: Number, y: Number, z: Number) =
    com.mojang.blaze3d.systems.RenderSystem.scaled(x.toDouble(), y.toDouble(), z.toDouble())

fun glRotate(angle: Number, x: Number, y: Number, z: Number) =
    com.mojang.blaze3d.systems.RenderSystem.rotatef(angle.toFloat(), x.toFloat(), y.toFloat(), z.toFloat())

// ---- Vertex helpers taking doubles like 1.12's BufferBuilder.tex ----

fun net.minecraft.client.render.VertexConsumer.texture(u: Double, v: Double): net.minecraft.client.render.VertexConsumer =
    texture(u.toFloat(), v.toFloat())

val Entity.chunkPos: net.minecraft.util.math.ChunkPos get() = net.minecraft.util.math.ChunkPos(blockPos)

/** 1.12: Container.inventory (list of stacks) */
val net.minecraft.screen.ScreenHandler.inventory: List<net.minecraft.item.ItemStack> get() = stacks

/** 1.12: EntityEquipmentSlot.index (armor slot index 0..3) */
val net.minecraft.entity.EquipmentSlot.index: Int get() = entitySlotId
