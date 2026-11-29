package org.kamiblue.client.util.combat

import org.kamiblue.client.util.compat.*

import net.minecraft.block.Material
import net.minecraft.entity.Entity
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.decoration.EndCrystalEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.block.Blocks
import net.minecraft.entity.damage.DamageSource
import net.minecraft.util.math.Box
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import net.minecraft.world.explosion.Explosion
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.util.Wrapper
import org.kamiblue.client.util.math.VectorUtils
import org.kamiblue.client.util.math.VectorUtils.distanceTo
import kotlin.math.max

object CrystalUtils {
    private val mc = Wrapper.minecraft

    /* Position Finding */
    fun SafeClientEvent.getPlacePos(target: LivingEntity?, center: Entity?, radius: Float): List<BlockPos> {
        if (center == null) return emptyList()
        val centerPos = if (center == player) center.getCameraPosVec(1f) else center.positionVector
        return VectorUtils.getBlockPosInSphere(centerPos, radius).filter { canPlace(it, target) }
    }

    fun SafeClientEvent.getCrystalList(center: Vec3d, range: Float): List<EndCrystalEntity> =
        world.entities.toList()
            .filterIsInstance<EndCrystalEntity>()
            .filter { entity -> entity.isAlive && entity.distanceTo(center) <= range }

    /** Checks colliding with blocks and given entity */
    fun SafeClientEvent.canPlace(pos: BlockPos, entity: LivingEntity? = null): Boolean {
        val posUp1 = pos.up()
        val posUp2 = posUp1.up()

        return canPlaceOn(pos)
            && (entity == null || !getCrystalPlacingBB(posUp1).intersects(entity.boundingBox))
            && mc.world?.let {
            isValidMaterial(it.getBlockState(posUp1).material)
                    && isValidMaterial(it.getBlockState(posUp2).material)
        } ?: false
    }

    /** Checks if the block is valid for placing crystal */
    fun SafeClientEvent.canPlaceOn(pos: BlockPos): Boolean {
        val block = mc.world?.getBlockState(pos)?.block
        return block == Blocks.BEDROCK || block == Blocks.OBSIDIAN
    }

    private fun isValidMaterial(material: Material) =
        !material.isLiquid && material.isReplaceable

    private fun getCrystalPlacingBB(pos: BlockPos) =
        Box(
            pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble(),
            pos.x + 1.0, pos.y + 2.0, pos.z + 1.0
        )

    fun getCrystalBB(pos: BlockPos): Box =
        Box(
            pos.x - 0.5, pos.y - 0.5, pos.z - 0.5,
            pos.x + 1.5, pos.y + 2.0, pos.z + 1.5
        )

    /** Checks colliding with All Entities */
    fun SafeClientEvent.canPlaceCollide(pos: BlockPos): Boolean {
        val placingBB = getCrystalPlacingBB(pos.up())
        return mc.world?.let { world ->
            world.getEntitiesWithinAABBExcludingEntity(null, placingBB).all {
                it.removed || it is LivingEntity && it.health <= 0.0f
            }
        } ?: false
    }
    /* End of position finding */

    /* Damage calculation */
    fun SafeClientEvent.calcCrystalDamage(crystal: EndCrystalEntity, entity: LivingEntity, entityPos: Vec3d? = entity.positionVector, entityBB: Box? = entity.boundingBox) =
        calcCrystalDamage(crystal.positionVector, entity, entityPos, entityBB)

    fun SafeClientEvent.calcCrystalDamage(pos: BlockPos, entity: LivingEntity, entityPos: Vec3d? = entity.positionVector, entityBB: Box? = entity.boundingBox) =
        calcCrystalDamage(Vec3d.of(pos).add(0.5, 1.0, 0.5), entity, entityPos, entityBB)

    fun SafeClientEvent.calcCrystalDamage(pos: Vec3d, entity: LivingEntity, entityPos: Vec3d? = entity.positionVector, entityBB: Box? = entity.boundingBox): Float {
        // Return 0 directly if entity is a player and in creative mode
        if (entity is PlayerEntity && entity.isCreative) return 0.0f

        // Calculate raw damage (based on blocks and distance)
        var damage = calcRawDamage(pos, entityPos ?: entity.positionVector, entityBB ?: entity.boundingBox)

        // Calculate damage after armor, enchantment, resistance effect absorption
        damage = CombatUtils.calcDamage(entity, damage, getDamageSource(pos))

        // Multiply the damage based on difficulty if the entity is player
        if (entity is PlayerEntity) damage *= world.difficulty.id * 0.5f

        // The damage cannot be less than 0 lol
        return max(damage, 0.0f)
    }

    private fun SafeClientEvent.calcRawDamage(pos: Vec3d, entityPos: Vec3d, entityBB: Box): Float {
        val distance = pos.distanceTo(entityPos)
        val v = (1.0 - (distance / 12.0)) * getExposure(pos, entityBB)
        return ((v * v + v) / 2.0 * 84.0 + 1.0).toFloat()
    }

    private fun SafeClientEvent.getDamageSource(damagePos: Vec3d) =
        DamageSource.explosion(Explosion(world, player, damagePos.x, damagePos.y, damagePos.z, 6F, false, Explosion.DestructionType.DESTROY))

    /** Same as Explosion.getExposure, but takes a bounding box instead of an entity */
    private fun SafeClientEvent.getExposure(source: Vec3d, box: Box): Float {
        val stepX = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0)
        val stepY = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0)
        val stepZ = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0)
        val offsetX = (1.0 - kotlin.math.floor(1.0 / stepX) * stepX) / 2.0
        val offsetZ = (1.0 - kotlin.math.floor(1.0 / stepZ) * stepZ) / 2.0
        if (stepX < 0.0 || stepY < 0.0 || stepZ < 0.0) return 0.0f

        var visible = 0
        var total = 0
        var x = 0.0
        while (x <= 1.0) {
            var y = 0.0
            while (y <= 1.0) {
                var z = 0.0
                while (z <= 1.0) {
                    val point = Vec3d(
                        net.minecraft.util.math.MathHelper.lerp(x, box.minX, box.maxX) + offsetX,
                        net.minecraft.util.math.MathHelper.lerp(y, box.minY, box.maxY),
                        net.minecraft.util.math.MathHelper.lerp(z, box.minZ, box.maxZ) + offsetZ
                    )
                    val context = net.minecraft.world.RaycastContext(point, source, net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, player)
                    if (world.raycast(context).type == net.minecraft.util.hit.HitResult.Type.MISS) visible++
                    total++
                    z += stepZ
                }
                y += stepY
            }
            x += stepX
        }
        return visible.toFloat() / total.toFloat()
    }
    /* End of damage calculation */
}