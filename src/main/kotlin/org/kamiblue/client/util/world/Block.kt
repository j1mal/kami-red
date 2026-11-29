package org.kamiblue.client.util.world

import org.kamiblue.client.util.compat.*

import net.minecraft.block.Block
import net.minecraft.block.BlockState
import net.minecraft.client.world.ClientWorld
import net.minecraft.block.Blocks
import net.minecraft.util.math.Box
import net.minecraft.util.math.BlockPos
import org.kamiblue.client.util.Wrapper
import org.kamiblue.client.util.items.blockBlacklist

val BlockState.isBlacklisted: Boolean
    get() = blockBlacklist.contains(this.block)

val BlockState.isLiquid: Boolean
    get() = this.material.isLiquid

val BlockState.isWater: Boolean
    get() = this.block == Blocks.WATER

val BlockState.isReplaceable: Boolean
    get() = this.material.isReplaceable

val BlockState.isFullBox: Boolean
    get() = Wrapper.world?.let {
        this.getCollisionShape(it, BlockPos.ORIGIN) == net.minecraft.util.shape.VoxelShapes.fullCube()
    } ?: false

fun ClientWorld.getSelectedBox(pos: BlockPos): Box =
    this.getBlockState(pos).getOutlineShape(this, pos).let { if (it.isEmpty) Box(pos) else it.boundingBox.offset(pos) }

fun ClientWorld.getCollisionBox(pos: BlockPos): Box? =
    this.getBlockState(pos).getCollisionShape(this, pos).let { if (it.isEmpty) null else it.boundingBox.offset(pos) }