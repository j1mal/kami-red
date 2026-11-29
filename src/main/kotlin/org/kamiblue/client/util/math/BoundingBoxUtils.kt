package org.kamiblue.client.util.math

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.util.math.VectorUtils.plus
import org.kamiblue.client.util.math.VectorUtils.times
import org.kamiblue.client.util.math.VectorUtils.toVec3d
import org.kamiblue.client.util.math.VectorUtils.toViewVec
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Box
import net.minecraft.util.hit.HitResult
import net.minecraft.util.math.Vec3d
import org.kamiblue.client.util.Wrapper

val Box.xLength get() = maxX - minX

val Box.yLength get() = maxY - minY

val Box.zLength get() = maxY - minY

val Box.lengths get() = Vec3d(xLength, yLength, zLength)

fun Box.corners(scale: Double): Array<Vec3d> {
    val growSizes = lengths * (scale - 1.0)
    return grow(growSizes.x, growSizes.y, growSizes.z).corners()
}

fun Box.corners() = arrayOf(
    Vec3d(minX, minY, minZ),
    Vec3d(minX, minY, maxZ),
    Vec3d(minX, maxY, minZ),
    Vec3d(minX, maxY, maxZ),
    Vec3d(maxX, minY, minZ),
    Vec3d(maxX, minY, maxZ),
    Vec3d(maxX, maxY, minZ),
    Vec3d(maxX, maxY, maxZ),
)

fun Box.side(side: Direction, scale: Double = 0.5): Vec3d {
    val lengths = lengths
    val sideDirectionVec = side.vector.toVec3d()
    return lengths * sideDirectionVec * scale + center
}

/**
 * Check if a box is in sight
 */
fun Box.isInSight(
    posFrom: Vec3d = Wrapper.player?.getCameraPosVec(1.0f) ?: Vec3d.ZERO,
    rotation: Vec2f = Wrapper.player?.let { Vec2f(it) } ?: Vec2f.ZERO,
    range: Double = 4.25,
    tolerance: Double = 1.05
) = isInSight(posFrom, rotation.toViewVec(), range, tolerance)

/**
 * Check if a box is in sight
 */
fun Box.isInSight(
    posFrom: Vec3d,
    viewVec: Vec3d,
    range: Double = 4.25,
    tolerance: Double = 1.05
): HitResult? {
    val sightEnd = posFrom.add(viewVec.multiply(range))

    return grow(tolerance - 1.0).raycast(posFrom, sightEnd).map {
        net.minecraft.util.hit.BlockHitResult(it, net.minecraft.util.math.Direction.UP, net.minecraft.util.math.BlockPos(it), false) as HitResult
    }.orElse(null)
}