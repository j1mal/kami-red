package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*
import net.minecraft.client.option.Perspective

import kotlinx.coroutines.runBlocking
import net.minecraft.client.network.OtherClientPlayerEntity
import net.minecraft.client.network.ClientPlayerEntity
import net.minecraft.client.world.ClientWorld
import net.minecraft.entity.Entity
import net.minecraft.entity.MovementType
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket
import net.minecraft.client.input.Input
import net.minecraft.client.input.KeyboardInput
import net.minecraft.util.math.BlockPos
import net.minecraft.util.hit.HitResult
import net.minecraft.util.math.Vec3d
import org.kamiblue.client.event.events.InputUpdateEvent
import org.kamiblue.client.event.events.InputEvent
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.ConnectionEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.event.events.PlayerAttackEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.*
import org.kamiblue.client.util.MovementUtils.calcMoveYaw
import org.kamiblue.client.util.MovementUtils.resetJumpSneak
import org.kamiblue.client.util.MovementUtils.resetMove
import org.kamiblue.client.util.math.RotationUtils
import org.kamiblue.client.util.math.RotationUtils.getRotationTo
import org.kamiblue.client.util.threads.onMainThreadSafe
import org.kamiblue.client.util.threads.runSafeR
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.commons.extension.floorToInt
import org.kamiblue.commons.extension.toRadian
import org.kamiblue.commons.interfaces.DisplayEnum
import org.kamiblue.event.listener.listener
import org.kamiblue.client.util.input.Keyboard
import org.kamiblue.client.util.input.Mouse
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import kotlin.math.*

internal object Freecam : Module(
    name = "Freecam",
    category = Category.PLAYER,
    description = "Leave your body and transcend into the realm of the gods"
) {
    private val directionMode by setting("Flight Mode", FlightMode.CREATIVE)
    private val horizontalSpeed by setting("Horizontal Speed", 20.0f, 1.0f..50.0f, 1f)
    private val verticalSpeed by setting("Vertical Speed", 20.0f, 1.0f..50.0f, 1f, { directionMode == FlightMode.CREATIVE })
    private val autoRotate by setting("Auto Rotate", true)
    private val arrowKeyMove by setting("Arrow Key Move", true)
    private val disableOnDisconnect by setting("Disconnect Disable", true)
    private val leftClickCome by setting("Left Click Come", false)
    private val relative by setting("Relative", false)

    private enum class FlightMode(override val displayName: String) : DisplayEnum {
        CREATIVE("Creative"),
        THREE_DEE("3D")
    }

    private var prevThirdPersonViewSetting: Perspective? = null
    private val clickTimer = TickTimer(TimeUnit.SECONDS)
    var cameraGuy: PlayerEntity? = null; private set

    private const val ENTITY_ID = -6969420

    @JvmStatic
    fun handleTurn(entity: Entity, yaw: Float, pitch: Float, ci: CallbackInfo): Boolean {
        if (isDisabled) return false
        val player = mc.player ?: return false
        val cameraGuy = cameraGuy ?: return false

        return if (entity == player) {
            cameraGuy.changeLookDirection(yaw.toDouble(), pitch.toDouble())
            ci.cancel()
            true
        } else {
            false
        }
    }

    @JvmStatic
    fun getRenderChunkOffset(playerPos: BlockPos) =
        runSafeR {
            BlockPos(
                (player.x / 16).floorToInt() * 16,
                (player.y / 16).floorToInt() * 16,
                (player.z / 16).floorToInt() * 16
            )
        } ?: playerPos

    @JvmStatic
    fun getRenderViewEntity(renderViewEntity: PlayerEntity): PlayerEntity {
        val player = mc.player
        return if (isEnabled && player != null) {
            player
        } else {
            renderViewEntity
        }
    }

    init {
        onEnable {
            mc.chunkCullingEnabled = false
        }

        onDisable {
            mc.chunkCullingEnabled = true
            resetCameraGuy()
            resetMovementInput(mc.player?.input)
        }

        listener<ConnectionEvent.Disconnect> {
            prevThirdPersonViewSetting = null
            if (disableOnDisconnect) disable()
            else cameraGuy = null
        }

        safeListener<PacketEvent.Send> {
            if (it.packet !is PlayerInteractEntityC2SPacket) return@safeListener
            // Don't interact with self
            if (it.packet.getEntity(world) == player) it.cancel()
        }

        listener<PlayerAttackEvent> {
            if (it.entity == mc.player) it.cancel()
        }

        safeListener<InputEvent.KeyInputEvent> {
            // Force it to stay in first person lol
            if (mc.options.keyTogglePerspective.isPressed) mc.options.perspective = Perspective.THIRD_PERSON_FRONT
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (it.phase != TickEvent.Phase.END) return@safeListener

            if (player.removed || player.health <= 0.0f) {
                if (cameraGuy != null) resetCameraGuy()
                return@safeListener
            }

            if (cameraGuy == null && player.age > 5) spawnCameraGuy()
        }

        safeListener<InputUpdateEvent>(9999) {
            if (it.input !is KeyboardInput || BaritoneUtils.isPathing) return@safeListener

            resetMovementInput(it.input)

            if (BaritoneUtils.isActive) return@safeListener

            if (autoRotate) updatePlayerRotation()
            if (arrowKeyMove) updatePlayerMovement()
        }

        listener<InputEvent.MouseInputEvent> {
            if (leftClickCome && Mouse.getEventButton() == 0 && clickTimer.tick(1L)) {
                val result = mc.crosshairTarget ?: return@listener

                if (result.type == HitResult.Type.BLOCK) {
                    BaritoneUtils.cancelEverything()
                }
            }
        }
    }

    private fun resetMovementInput(movementInput: Input?) {
        if (movementInput is KeyboardInput) {
            movementInput.resetMove()
            movementInput.resetJumpSneak()
        }
    }

    private fun SafeClientEvent.spawnCameraGuy() {
        // Create a cloned player
        cameraGuy = FakeCamera(world, player).also {
            // Add it to the world
            world.addEntity(ENTITY_ID, it)

            // Set the render view entity to our camera guy
            mc.cameraEntity = it

            // Reset player movement input
            resetMovementInput(player.input)

            // Stores prev third person view setting
            prevThirdPersonViewSetting = mc.options.perspective
            mc.options.perspective = Perspective.FIRST_PERSON
        }
    }

    private fun SafeClientEvent.updatePlayerRotation() {
        mc.crosshairTarget?.let {
            val hitVec = it.pos
            if (it.type == HitResult.Type.MISS || hitVec == null) return
            val rotation = getRotationTo(hitVec)
            player.apply {
                rotationYaw = rotation.x
                rotationPitch = rotation.y
            }
        }
    }

    private fun SafeClientEvent.updatePlayerMovement() {
        cameraGuy?.let {
            val forward = Keyboard.isPressed(Keyboard.KEY_UP) to Keyboard.isPressed(Keyboard.KEY_DOWN)
            val strafe = Keyboard.isPressed(Keyboard.KEY_LEFT) to Keyboard.isPressed(Keyboard.KEY_RIGHT)
            val movementInput = calcMovementInput(forward, strafe, false to false)

            val yawDiff = player.yaw - it.yaw
            val yawRad = calcMoveYaw(yawDiff, movementInput.first, movementInput.second).toFloat()
            val inputTotal = min(abs(movementInput.first) + abs(movementInput.second), 1.0f)

            player.input?.apply {
                moveForward = cos(yawRad) * inputTotal
                moveStrafe = sin(yawRad) * inputTotal

                forwardKeyDown = moveForward > 0.0f
                backKeyDown = moveForward < 0.0f
                leftKeyDown = moveStrafe < 0.0f
                rightKeyDown = moveStrafe > 0.0f

                jump = Keyboard.isPressed(Keyboard.KEY_RCONTROL)
            }
        }
    }

    private fun resetCameraGuy() {
        cameraGuy = null
        runBlocking {
            onMainThreadSafe {
                world.removeEntity(ENTITY_ID)
                mc.cameraEntity = player
                prevThirdPersonViewSetting?.let { mc.options.perspective = it }
            }
        }
    }

    private class FakeCamera(world: ClientWorld, val player: ClientPlayerEntity) : OtherClientPlayerEntity(world, mc.session.profile) {
        init {
            copyPositionAndRotation(player)
            abilities.allowFlying = true
            abilities.flying = true
        }

        private var moveVertical = 0.0f

        override fun tickMovement() {
            // Update inventory
            inventory.clone(player.inventory)

            // Update yaw head
            headYaw = yaw

            // We have to update movement input from key binds because mc.player.input is used by Baritone
            val forward = mc.options.keyForward.isPressed to mc.options.keyBack.isPressed
            val strafe = mc.options.keyLeft.isPressed to mc.options.keyRight.isPressed
            val vertical = mc.options.keyJump.isPressed to mc.options.keySneak.isPressed
            val movementInput = calcMovementInput(forward, strafe, vertical)

            moveForward = movementInput.first
            moveStrafing = movementInput.second
            moveVertical = movementInput.third

            // Update sprinting
            isSprinting = mc.options.keySprint.isPressed

            val absYaw = RotationUtils.getRotationFromVec(Vec3d(moveStrafing.toDouble(), 0.0, moveForward.toDouble())).x
            val yawRad = (rotationYaw - absYaw).toDouble().toRadian()
            val speed = (horizontalSpeed / 20.0f) * min(abs(moveForward) + abs(moveStrafing), 1.0f)

            if (directionMode == FlightMode.THREE_DEE) {
                val pitchRad = rotationPitch.toDouble().toRadian() * moveForward
                motionX = -sin(yawRad) * cos(pitchRad) * speed
                motionY = -sin(pitchRad) * speed
                motionZ = cos(yawRad) * cos(pitchRad) * speed
            } else {
                motionX = -sin(yawRad) * speed
                motionY = moveVertical.toDouble() * (verticalSpeed / 20.0f)
                motionZ = cos(yawRad) * speed
            }

            if (isSprinting) {
                motionX *= 1.5
                motionY *= 1.5
                motionZ *= 1.5
            }

            if (relative) {
                motionX += player.x - player.prevX
                motionY += player.y - player.prevY
                motionZ += player.z - player.prevZ
            }

            move(MovementType.SELF, Vec3d(motionX, motionY, motionZ))
        }

        override fun getActiveEyeHeight(pose: net.minecraft.entity.EntityPose, dimensions: net.minecraft.entity.EntityDimensions) = 1.65f

        override fun isSpectator() = true

        override fun isInvisible() = true

        override fun isInvisibleTo(player: PlayerEntity) = true
    }

    /**
     * @param forward <Forward, Backward>
     * @param strafe <Left, Right>
     * @param vertical <Up, Down>
     *
     * @return <Forward, Strafe, Vertical>
     */
    private fun calcMovementInput(forward: Pair<Boolean, Boolean>, strafe: Pair<Boolean, Boolean>, vertical: Pair<Boolean, Boolean>): Triple<Float, Float, Float> {
        // Forward movement input
        val moveForward = if (forward.first xor forward.second) {
            if (forward.first) 1.0f else -1.0f
        } else {
            0.0f
        }

        // Strafe movement input
        val moveStrafing = if (strafe.first xor strafe.second) {
            if (strafe.second) 1.0f else -1.0f
        } else {
            0.0f
        }

        // Vertical movement input
        val moveVertical = if (vertical.first xor vertical.second) {
            if (vertical.first) 1.0f else -1.0f
        } else {
            0.0f
        }

        return Triple(moveForward, moveStrafing, moveVertical)
    }
}