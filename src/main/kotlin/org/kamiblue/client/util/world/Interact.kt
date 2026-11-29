package org.kamiblue.client.util.world

import org.kamiblue.client.util.compat.*

import kotlinx.coroutines.delay
import net.minecraft.block.Blocks
import net.minecraft.item.BlockItem
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket
import net.minecraft.util.math.Direction
import net.minecraft.util.Hand
import net.minecraft.sound.SoundCategory
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.manager.managers.HotbarManager.serverSideItem
import org.kamiblue.client.manager.managers.PlayerPacketManager
import org.kamiblue.client.util.math.RotationUtils.getRotationTo
import org.kamiblue.client.util.math.VectorUtils.toVec3dCenter
import org.kamiblue.client.util.threads.runSafeSuspend
import java.util.*
import java.util.function.BooleanSupplier
import kotlin.collections.ArrayList

fun SafeClientEvent.getNeighbourSequence(
    pos: BlockPos,
    attempts: Int = 3,
    range: Float = 4.25f,
    visibleSideCheck: Boolean = false,
    sides: Array<Direction> = Direction.values()
) =
    getNeighbourSequence(player.getCameraPosVec(1.0f), pos, attempts, range, visibleSideCheck, sides, ArrayList(), HashSet())

private fun SafeClientEvent.getNeighbourSequence(
    eyePos: Vec3d,
    pos: BlockPos,
    attempts: Int,
    range: Float,
    visibleSideCheck: Boolean,
    sides: Array<Direction>,
    sequence: ArrayList<PlaceInfo>,
    toIgnore: HashSet<Pair<BlockPos, Direction>>
): List<PlaceInfo>? {
    for (side in sides) {
        checkNeighbour(eyePos, pos, side, range, visibleSideCheck, true, toIgnore)?.let {
            sequence.add(it)
            sequence.reverse()
            return sequence
        }
    }

    if (attempts > 1) {
        for (side in sides) {
            val newPos = pos.offset(side)

            val placeInfo = checkNeighbour(eyePos, pos, side, range, visibleSideCheck, false, toIgnore) ?: continue
            val newSequence = ArrayList(sequence)
            newSequence.add(placeInfo)

            return getNeighbourSequence(eyePos, newPos, attempts - 1, range, visibleSideCheck, sides, newSequence, toIgnore)
                ?: continue
        }
    }

    return null
}

fun SafeClientEvent.getNeighbour(
    pos: BlockPos,
    attempts: Int = 3,
    range: Float = 4.25f,
    visibleSideCheck: Boolean = false,
    sides: Array<Direction> = Direction.values()
) =
    getNeighbour(player.getCameraPosVec(1.0f), pos, attempts, range, visibleSideCheck, sides, HashSet())

private fun SafeClientEvent.getNeighbour(
    eyePos: Vec3d,
    pos: BlockPos,
    attempts: Int,
    range: Float,
    visibleSideCheck: Boolean,
    sides: Array<Direction>,
    toIgnore: HashSet<Pair<BlockPos, Direction>>
): PlaceInfo? {
    for (side in sides) {
        val result = checkNeighbour(eyePos, pos, side, range, visibleSideCheck, true, toIgnore)
        if (result != null) return result
    }

    if (attempts > 1) {
        for (side in sides) {
            val newPos = pos.offset(side)
            if (!world.isPlaceable(newPos)) continue

            return getNeighbour(eyePos, newPos, attempts - 1, range, visibleSideCheck, sides, toIgnore)
                ?: continue
        }
    }

    return null
}

private fun SafeClientEvent.checkNeighbour(
    eyePos: Vec3d,
    pos: BlockPos,
    side: Direction,
    range: Float,
    visibleSideCheck: Boolean,
    checkReplaceable: Boolean,
    toIgnore: HashSet<Pair<BlockPos, Direction>>?
): PlaceInfo? {
    val offsetPos = pos.offset(side)
    val oppositeSide = side.opposite
    
    if (toIgnore?.add(offsetPos to oppositeSide) == false) return null
    
    val hitVec = getHitVec(offsetPos, oppositeSide)
    val dist = eyePos.distanceTo(hitVec)

    if (dist > range) return null
    if (visibleSideCheck && !getVisibleSides(offsetPos, true).contains(oppositeSide)) return null
    if (checkReplaceable && world.getBlockState(offsetPos).isReplaceable) return null
    if (!world.isPlaceable(pos)) return null
    
    val hitVecOffset = getHitVecOffset(oppositeSide)
    return PlaceInfo(offsetPos, oppositeSide, dist, hitVecOffset, hitVec, pos)
}

fun SafeClientEvent.getMiningSide(pos: BlockPos): Direction? {
    val eyePos = player.getCameraPosVec(1.0f)

    return getVisibleSides(pos)
        .filter { !world.getBlockState(pos.offset(it)).isFullBox }
        .minByOrNull { eyePos.squaredDistanceTo(getHitVec(pos, it)) }
}

fun SafeClientEvent.getClosestVisibleSide(pos: BlockPos): Direction? {
    val eyePos = player.getCameraPosVec(1.0f)

    return getVisibleSides(pos)
        .minByOrNull { eyePos.squaredDistanceTo(getHitVec(pos, it)) }
}

/**
 * Get the "visible" sides related to player's eye position
 */
fun SafeClientEvent.getVisibleSides(pos: BlockPos, assumeAirAsFullBox: Boolean = false): Set<Direction> {
    val visibleSides = EnumSet.noneOf(Direction::class.java)

    val eyePos = player.getCameraPosVec(1.0f)
    val blockCenter = pos.toVec3dCenter()
    val blockState = world.getBlockState(pos)
    val isFullBox = assumeAirAsFullBox && blockState.block == Blocks.AIR || blockState.isFullBox

    return visibleSides
        .checkAxis(eyePos.x - blockCenter.x, Direction.WEST, Direction.EAST, !isFullBox)
        .checkAxis(eyePos.y - blockCenter.y, Direction.DOWN, Direction.UP, true)
        .checkAxis(eyePos.z - blockCenter.z, Direction.NORTH, Direction.SOUTH, !isFullBox)
}

private fun EnumSet<Direction>.checkAxis(diff: Double, negativeSide: Direction, positiveSide: Direction, bothIfInRange: Boolean) =
    this.apply {
        when {
            diff < -0.5 -> {
                add(negativeSide)
            }
            diff > 0.5 -> {
                add(positiveSide)
            }
            else -> {
                if (bothIfInRange) {
                    add(negativeSide)
                    add(positiveSide)
                }
            }
        }
    }

fun getHitVec(pos: BlockPos, facing: Direction): Vec3d {
    val vec = facing.vector
    return Vec3d(vec.x * 0.5 + 0.5 + pos.x, vec.y * 0.5 + 0.5 + pos.y, vec.z * 0.5 + 0.5 + pos.z)
}

fun getHitVecOffset(facing: Direction): Vec3d {
    val vec = facing.vector
    return Vec3d(vec.x * 0.5 + 0.5, vec.y * 0.5 + 0.5, vec.z * 0.5 + 0.5)
}

suspend fun SafeClientEvent.buildStructure(
    center: BlockPos,
    structureOffset: Array<BlockPos>,
    placeSpeed: Float,
    attempts: Int,
    range: Float,
    visibleSideCheck: Boolean,
    block: BooleanSupplier
) {
    val emptySet = emptySet<BlockPos>()
    val placed = HashSet<BlockPos>()

    var placeCount = 0
    var lastInfo = getStructurePlaceInfo(center, structureOffset, emptySet, attempts, range, visibleSideCheck)

    while (lastInfo != null) {
        if (!block.asBoolean) return

        val placingInfo = getStructurePlaceInfo(center, structureOffset, placed, attempts, range, visibleSideCheck)
            ?: lastInfo

        placeCount++
        placed.add(placingInfo.placedPos)

        runSafeSuspend {
            doPlace(placingInfo, placeSpeed)
        }

        if (placeCount >= 4) {
            delay(100L)
            placeCount = 0
            placed.clear()
        }

        lastInfo = getStructurePlaceInfo(center, structureOffset, emptySet, attempts, range, visibleSideCheck)
    }
}

private fun SafeClientEvent.getStructurePlaceInfo(
    center: BlockPos,
    structureOffset: Array<BlockPos>,
    toIgnore: Set<BlockPos>,
    attempts: Int,
    range: Float,
    visibleSideCheck: Boolean
): PlaceInfo? {
    for (offset in structureOffset) {
        val pos = center.add(offset)
        if (toIgnore.contains(pos)) continue
        if (!world.isPlaceable(pos)) continue

        return getNeighbour(pos, attempts, range, visibleSideCheck) ?: continue
    }

    if (attempts > 1) return getStructurePlaceInfo(center, structureOffset, toIgnore, attempts - 1, range, visibleSideCheck)

    return null
}

/**
 * Placing function for multithreading only
 */
private suspend fun SafeClientEvent.doPlace(
    placeInfo: PlaceInfo,
    placeSpeed: Float
) {
    val rotation = getRotationTo(placeInfo.hitVec)
    val rotationPacket = PlayerMoveC2SPacket.Both(player.x, player.y, player.z, rotation.x, rotation.y, player.onGround)
    val placePacket = placeInfo.toPlacePacket(Hand.MAIN_HAND)

    connection.sendPacket(rotationPacket)
    delay((40.0f / placeSpeed).toLong())

    connection.sendPacket(placePacket)
    player.swingHand(Hand.MAIN_HAND)
    delay((10.0f / placeSpeed).toLong())
}

/**
 * Placing block without desync
 */
fun SafeClientEvent.placeBlock(
    placeInfo: PlaceInfo,
    hand: Hand = Hand.MAIN_HAND
) {
    if (!world.isPlaceable(placeInfo.placedPos)) return

    connection.sendPacket(placeInfo.toPlacePacket(hand))
    player.swingHand(hand)

    val itemStack = player.serverSideItem
    val block = (itemStack.item as? BlockItem?)?.block ?: return
    val hitResult = net.minecraft.util.hit.BlockHitResult(placeInfo.hitVec, placeInfo.side, placeInfo.pos, false)
    val blockState = block.getPlacementState(net.minecraft.item.ItemPlacementContext(player, hand, itemStack, hitResult)) ?: block.defaultState
    val soundType = blockState.soundGroup
    world.playSound(player, placeInfo.pos, soundType.placeSound, SoundCategory.BLOCKS, (soundType.volume + 1.0f) / 2.0f, soundType.pitch * 0.8f)
}

private fun PlaceInfo.toPlacePacket(hand: Hand) =
    PlayerInteractBlockC2SPacket(hand, net.minecraft.util.hit.BlockHitResult(this.hitVec, this.side, this.pos, false))
