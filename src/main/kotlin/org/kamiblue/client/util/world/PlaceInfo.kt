package org.kamiblue.client.util.world

import org.kamiblue.client.util.compat.*

import net.minecraft.util.math.Direction
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d

class PlaceInfo(
    val pos: BlockPos,
    val side: Direction,
    val dist: Double,
    val hitVecOffset: Vec3d,
    val hitVec: Vec3d,
    val placedPos: BlockPos
)