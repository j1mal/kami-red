package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.block.DeadBushBlock
import net.minecraft.block.SoulSandBlock
import net.minecraft.block.TallPlantBlock
import net.minecraft.block.Blocks
import net.minecraft.item.BlockItem
import net.minecraft.item.SkullItem
import net.minecraft.item.ItemStack
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket
import net.minecraft.util.math.Direction
import net.minecraft.util.Hand
import net.minecraft.util.math.Box
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Vec3d
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.*
import org.kamiblue.client.util.items.swapToSlot
import org.kamiblue.client.util.math.VectorUtils
import org.kamiblue.client.util.text.MessageSendHelper.sendChatMessage
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.client.util.world.isBlacklisted
import org.kamiblue.client.util.world.isReplaceable

/**
 * TODO: Rewrite
 */
internal object AutoSpawner : Module(
    name = "AutoSpawner",
    category = Category.MISC,
    description = "Automatically spawns Withers, Iron Golems and Snowmen"
) {
    private val useMode by setting("Use Mode", UseMode.SPAM)
    private val party by setting("Party", false)
    private val partyWithers by setting("Withers", false, { party })
    private var entityMode by setting("Entity Mode", EntityMode.SNOW, { !party })
    private val placeRange by setting("Place Range", 3.5f, 2f..10f, 0.5f)
    private val delay by setting("Delay", 20, 10..100, 5, { useMode == UseMode.SPAM })
    private val rotate by setting("Rotate", true)
    private val debug by setting("Info", true)

    private enum class UseMode {
        SINGLE, SPAM
    }

    private enum class EntityMode {
        SNOW, IRON, WITHER
    }

    private var timer = TickTimer(TimeUnit.TICKS)
    private var placeTarget: BlockPos? = null
    private var rotationPlaceableX = false
    private var rotationPlaceableZ = false
    private var bodySlot = -1
    private var headSlot = -1
    private var isSneaking = false
    private var buildStage = Stage.PRE

    private enum class Stage {
        PRE, BODY, HEAD, DELAY
    }

    override fun getHudInfo(): String {
        return if (party) {
            if (partyWithers) "PARTY WITHER"
            else "PARTY"
        } else entityMode.toString()
    }

    init {
        onEnable {
            if (mc.player == null) disable()
        }

        onDisable {
            placeTarget = null
            rotationPlaceableX = false
            rotationPlaceableZ = false
            bodySlot = -1
            isSneaking = false
            buildStage = Stage.PRE
        }

        safeListener<TickEvent.ClientTickEvent> {
            when (buildStage) {
                Stage.PRE -> {
                    isSneaking = false
                    rotationPlaceableX = false
                    rotationPlaceableZ = false

                    if (party) randomizeEntity()

                    if (!checkBlocksInHotbar()) {
                        if (!party) {
                            if (debug) sendChatMessage("$chatName &c Blocks missing for: &c${entityMode}, disabling.")
                            disable()
                        }
                        return@safeListener
                    }
                    val blockPosList = VectorUtils.getBlockPosInSphere(player.positionVector, placeRange)
                    var noPositionInArea = true

                    for (pos in blockPosList) {
                        placeTarget = pos
                        if (testStructure()) {
                            noPositionInArea = false
                            break
                        }
                    }

                    if (noPositionInArea) {
                        if (useMode == UseMode.SINGLE) {
                            if (debug) sendChatMessage("$chatName No valid position, disabling.")
                            disable()
                            return@safeListener
                        }
                    }

                    buildStage = Stage.BODY
                }
                Stage.BODY -> {
                    swapToSlot(bodySlot)

                    for (pos in BodyParts.bodyBase) placeBlock(placeTarget!!.add(pos))
                    if (entityMode == EntityMode.WITHER || entityMode == EntityMode.IRON) {
                        if (rotationPlaceableX) {
                            for (pos in BodyParts.ArmsX) {
                                placeBlock(placeTarget!!.add(pos))
                            }
                        } else if (rotationPlaceableZ) {
                            for (pos in BodyParts.ArmsZ) {
                                placeBlock(placeTarget!!.add(pos))
                            }
                        }
                    }

                    buildStage = Stage.HEAD
                }
                Stage.HEAD -> {
                    swapToSlot(headSlot)

                    if (entityMode == EntityMode.IRON || entityMode == EntityMode.SNOW) {
                        for (pos in BodyParts.head) placeBlock(placeTarget!!.add(pos))
                    }

                    if (entityMode == EntityMode.WITHER) {
                        if (rotationPlaceableX) {
                            for (pos in BodyParts.headsX) {
                                placeBlock(placeTarget!!.add(pos))
                            }
                        } else if (rotationPlaceableZ) {
                            for (pos in BodyParts.headsZ) {
                                placeBlock(placeTarget!!.add(pos))
                            }
                        }
                    }

                    if (isSneaking) {
                        player.networkHandler.sendPacket(ClientCommandC2SPacket(player, ClientCommandC2SPacket.Mode.RELEASE_SHIFT_KEY))
                        isSneaking = false
                    }

                    if (useMode == UseMode.SINGLE) disable()

                    buildStage = Stage.DELAY
                    timer.reset()
                }
                Stage.DELAY -> {
                    if (timer.tick(delay.toLong())) buildStage = Stage.PRE
                }
            }
        }
    }

    private fun randomizeEntity() {
        entityMode = EntityMode.values().random()
        if (!partyWithers && entityMode == EntityMode.WITHER) randomizeEntity()
    }

    private fun SafeClientEvent.checkBlocksInHotbar(): Boolean {
        headSlot = -1
        bodySlot = -1
        for (slotIndex in 0..8) {
            val stack = player.inventory.getStack(slotIndex) ?: continue
            if (stack.isEmpty) continue

            val item = stack.item

            when (entityMode) {
                EntityMode.SNOW -> {
                    if (item is BlockItem) {
                        val block = item.block
                        if (block == Blocks.JACK_O_LANTERN || block == Blocks.CARVED_PUMPKIN) {
                            if (checkItemStackSize(stack, 1)) headSlot = slotIndex
                        }
                        if (block == Blocks.SNOW) {
                            if (checkItemStackSize(stack, 2)) bodySlot = slotIndex
                        }
                    }
                }
                EntityMode.IRON -> {
                    if (item is BlockItem) {
                        val block = item.block
                        if (block == Blocks.JACK_O_LANTERN || block == Blocks.CARVED_PUMPKIN) {
                            if (checkItemStackSize(stack, 1)) headSlot = slotIndex
                        }
                        if (block == Blocks.IRON_BLOCK) {
                            if (checkItemStackSize(stack, 4)) bodySlot = slotIndex
                        }
                    }
                }
                EntityMode.WITHER -> {
                    if (item is SkullItem && stack.damage == 1) {
                        if (checkItemStackSize(stack, 3)) headSlot = slotIndex
                    } else if (item is BlockItem) {
                        val block = item.block
                        if (block is SoulSandBlock) {
                            if (checkItemStackSize(stack, 4)) bodySlot = slotIndex
                        }
                    }
                }
            }
        }
        return bodySlot != -1 && headSlot != -1
    }

    private fun SafeClientEvent.checkItemStackSize(stack: ItemStack, target: Int): Boolean {
        return player.isCreative && stack.count >= 1 || stack.count >= target
    }

    private fun SafeClientEvent.testStructure(): Boolean {
        placeTarget?.let {
            rotationPlaceableX = true
            rotationPlaceableZ = true

            // dont place on grass
            val block = world.getBlockState(it).block
            if (block is TallPlantBlock || block is DeadBushBlock) return false
            if (getPlaceableSide(it) == null) return false

            for (pos in BodyParts.bodyBase) {
                if (placingIsBlocked(it.add(pos))) return false
            }

            if (entityMode == EntityMode.SNOW || entityMode == EntityMode.IRON) {
                for (pos in BodyParts.head) {
                    if (placingIsBlocked(it.add(pos))) return false
                }
            }

            if (entityMode == EntityMode.IRON || entityMode == EntityMode.WITHER) {
                for (pos in BodyParts.ArmsX) {
                    if (placingIsBlocked(it.add(pos))) rotationPlaceableX = false
                }
                for (pos in BodyParts.ArmsZ) {
                    if (placingIsBlocked(it.add(pos))) rotationPlaceableZ = false
                }
            }

            if (entityMode == EntityMode.WITHER) {
                for (pos in BodyParts.headsX) {
                    if (placingIsBlocked(it.add(pos))) rotationPlaceableX = false
                }
                for (pos in BodyParts.headsZ) {
                    if (placingIsBlocked(it.add(pos))) rotationPlaceableZ = false
                }
            }

            return rotationPlaceableX || rotationPlaceableZ
        } ?: return false
    }

    private object BodyParts {
        val bodyBase = arrayOf(
            BlockPos(0, 1, 0),
            BlockPos(0, 2, 0))
        val ArmsX = arrayOf(
            BlockPos(-1, 2, 0),
            BlockPos(1, 2, 0)
        )
        val ArmsZ = arrayOf(
            BlockPos(0, 2, -1),
            BlockPos(0, 2, 1)
        )
        val headsX = arrayOf(
            BlockPos(0, 3, 0),
            BlockPos(-1, 3, 0),
            BlockPos(1, 3, 0)
        )
        val headsZ = arrayOf(
            BlockPos(0, 3, 0),
            BlockPos(0, 3, -1),
            BlockPos(0, 3, 1)
        )
        val head = arrayOf(
            BlockPos(0, 3, 0)
        )
    }

    private fun SafeClientEvent.placingIsBlocked(pos: BlockPos): Boolean {
        return !world.isAir(pos) || !world.checkNoEntityCollision(Box(pos))
    }

    private fun SafeClientEvent.placeBlock(pos: BlockPos) {
        val side = getPlaceableSide(pos) ?: return
        val neighbour = pos.offset(side)
        val opposite = side.opposite
        val hitVec = Vec3d.of(neighbour).add(0.5, 0.5, 0.5).add(Vec3d.of(opposite.vector).multiply(0.5))
        val blockState = world.getBlockState(neighbour)

        if (!isSneaking && blockState.isBlacklisted) {
            connection.sendPacket(ClientCommandC2SPacket(player, ClientCommandC2SPacket.Mode.PRESS_SHIFT_KEY))
            isSneaking = true
        }
        playerController.interactBlock(player, world, Hand.MAIN_HAND, net.minecraft.util.hit.BlockHitResult(hitVec, opposite, neighbour, false))
        player.swingHand(Hand.MAIN_HAND)
    }

    private fun SafeClientEvent.getPlaceableSide(pos: BlockPos): Direction? {
        for (side in Direction.values()) {
            val neighbour = pos.offset(side)
            if (world.getBlockState(neighbour).let { it.isAir || !it.fluidState.isEmpty }) {
                continue
            }
            val blockState = world.getBlockState(neighbour)
            if (!blockState.isReplaceable && blockState.block !is TallPlantBlock && blockState.block !is DeadBushBlock) {
                return side
            }
        }
        return null
    }
}