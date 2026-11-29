package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*
import org.kamiblue.client.util.world.rayTrace

import net.minecraft.block.Material
import net.minecraft.client.render.Camera
import net.minecraft.item.Items
import net.minecraft.item.ItemStack
import net.minecraft.util.math.Direction
import net.minecraft.util.Arm
import net.minecraft.util.math.Box
import net.minecraft.util.hit.HitResult
import net.minecraft.util.math.Vec3d
import org.kamiblue.client.event.events.LivingEntityUseItemEvent
import org.kamiblue.client.event.events.PlayerTravelEvent
import org.kamiblue.client.event.events.RenderWorldEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.module.modules.player.FastUse
import org.kamiblue.client.util.EntityUtils
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.graphics.ESPRenderer
import org.kamiblue.client.util.graphics.GeometryMasks
import org.kamiblue.client.util.graphics.GlStateUtils
import org.kamiblue.client.util.graphics.KamiTessellator
import org.kamiblue.event.listener.listener
import org.lwjgl.opengl.GL11.GL_LINE_STRIP
import org.lwjgl.opengl.GL11.glLineWidth
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

internal object Trajectories : Module(
    name = "Trajectories",
    category = Category.RENDER,
    description = "Draws lines to where trajectories are going to fall"
) {
    private val showEntity = setting("Show Entity", true)
    private val showBlock = setting("Show Block", false)
    private val r = setting("Red", 255, 0..255, 1)
    private val g = setting("Green", 255, 0..255, 1)
    private val b = setting("Blue", 255, 0..255, 1)
    private val aFilled = setting("Filled Alpha", 127, 0..255, 1)
    private val aOutline = setting("Outline Alpha", 255, 0..255, 1)
    private val thickness = setting("Thickness", 2f, 0.25f..5f, 0.25f)

    private var prevMotion = Vec3d(0.0, 0.0, 0.0)
    private var prevItemUseCount = 0

    init {
        listener<PlayerTravelEvent> {
            val player = mc.player ?: return@listener
            prevMotion = Vec3d(player.motionX, player.motionY, player.motionZ)
        }

        listener<LivingEntityUseItemEvent.Tick> {
            prevItemUseCount = mc.player?.itemUseTimeLeft ?: 0
        }

        listener<RenderWorldEvent> {
            val type = getThrowingType(mc.player?.mainHandStack) ?: getThrowingType(mc.player?.offHandStack)
            ?: return@listener
            val path = ArrayList<Vec3d>()
            val flightPath = FlightPath(type)
            path.add(flightPath.position)
            while (flightPath.collision == null && path.size < 500) {
                flightPath.simulateTick()
                path.add(flightPath.position)
            }

            val offset = getPathOffset()
            val buffer = KamiTessellator.buffer
            glLineWidth(thickness.value)
            GlStateUtils.depth(false)
            KamiTessellator.begin(GL_LINE_STRIP)
            for ((index, pos) in path.withIndex()) {
                val scale = ((path.size - 1) - index) * (1.0 / (path.size - 1))
                val offsetPos = pos.add(offset.multiply(scale))
                buffer.vertex(offsetPos.x, offsetPos.y, offsetPos.z).color(r.value, g.value, b.value, aOutline.value).next()
            }
            KamiTessellator.render()

            flightPath.collision?.let {
                val box = (when (it.side.axis) {
                    Direction.Axis.X -> Box(0.0, -0.25, -0.25, 0.0, 0.25, 0.25)
                    Direction.Axis.Y -> Box(-0.25, 0.0, -0.25, 0.25, 0.0, 0.25)
                    else -> Box(-0.25, -0.25, 0.0, 0.25, 0.25, 0.0)
                }).offset(it.pos)

                val color = ColorHolder(r.value, g.value, b.value)
                val quadSide = GeometryMasks.FACEMAP[it.side]!!
                val renderer = ESPRenderer()
                renderer.aFilled = aFilled.value
                renderer.aOutline = aOutline.value
                renderer.thickness = thickness.value
                renderer.add(box, color, quadSide)
                renderer.render(true)

                renderer.aFilled = 0
                if (showEntity.value && it.entity != null) renderer.add(it.entity!!, color)
                else if (showBlock.value) renderer.add(it.blockPos, color)
                renderer.render(true)
            }

            glLineWidth(1f)
            GlStateUtils.depth(true)
        }
    }

    private fun getPathOffset(): Vec3d {
        if (mc.options.perspective != net.minecraft.client.option.Perspective.FIRST_PERSON) return Vec3d.ZERO
        var multiplier = if (getThrowingType(mc.player!!.mainHandStack) != null) 1.0 else -1.0
        if (mc.options.mainArm != Arm.RIGHT) multiplier *= -1.0
        val eyePos = mc.player!!.getCameraPosVec(KamiTessellator.pTicks())
        val camPos = EntityUtils.getInterpolatedPos(mc.player!!, KamiTessellator.pTicks()).add(0.0, mc.player!!.standingEyeHeight.toDouble(), 0.0)
        val yawRad = Math.toRadians(mc.player!!.yaw.toDouble())
        val pitchRad = Math.toRadians(mc.player!!.pitch.toDouble())
        val offset = Vec3d(cos(yawRad) * 0.2 + sin(pitchRad) * -sin(yawRad) * 0.15, 0.0, sin(yawRad) * 0.2 + sin(pitchRad) * cos(yawRad) * 0.15)
        return camPos.subtract(offset.multiply(multiplier).add(0.0, cos(pitchRad) * 0.1, 0.0)).subtract(eyePos)
    }

    private class FlightPath(val throwingType: ThrowingType) {
        private val halfSize = if (throwingType == ThrowingType.BOW) 0.25 else 0.125

        var position: Vec3d = mc.player!!.getCameraPosVec(KamiTessellator.pTicks())
            private set
        private var motion: Vec3d
        private var boundingBox: Box = Box(position.x - halfSize, position.y - halfSize, position.z - halfSize, position.x + halfSize, position.y + halfSize, position.z + halfSize)
        var collision: HitResult? = null
            private set

        fun simulateTick() {
            if (position.y <= -9.11) { // Sanity check to see if we've gone below the world (if we have we will never collide)
                collision = net.minecraft.util.hit.BlockHitResult.createMissed(position, Direction.UP, net.minecraft.util.math.BlockPos(position))
                return
            }

            val nextPos = position.add(motion) // Get the next positions in the world
            collision = mc.world!!.rayTrace(position, nextPos, false, true, false) // Check if we've collided with a block

            if (collision == null) {
                val resultList = ArrayList<HitResult>()
                for (entity in mc.world!!.entities) {
                    if (!entity.collides()) continue
                    if (entity == mc.player) continue
                    val box = entity.boundingBox.expand(0.30000001192092896) ?: continue
                    val hitPos = box.raycast(position, nextPos).orElse(null) ?: continue
                    resultList.add(net.minecraft.util.hit.EntityHitResult(entity, hitPos))
                }
                collision = resultList.minByOrNull { it.pos.distanceTo(position) }
            }

            collision?.let {
                setPosition(it.pos) // Update position
                return
            }

            val motionModifier = if (mc.player!!.world.containsFluid(boundingBox) && mc.player!!.world.getBlockState(net.minecraft.util.math.BlockPos(position)).fluidState.isIn(net.minecraft.tag.FluidTags.WATER)) if (throwingType == ThrowingType.BOW) 0.6 else 0.8
            else 0.99

            setPosition(nextPos) // Update the position and bounding box

            motion = motion.multiply(motionModifier) // Slowly decay the velocity of the path
            motion = motion.subtract(0.0, throwingType.gravity, 0.0) // Drop the motionY by the constant gravity

        }

        private fun setPosition(posIn: Vec3d) {
            boundingBox = boundingBox.offset(posIn.subtract(position))
            position = posIn
        }

        private fun getInterpolatedCharge() = prevItemUseCount.toDouble() + ((mc.player?.itemUseTimeLeft ?: 0).toDouble() - prevItemUseCount.toDouble()) * KamiTessellator.pTicks().toDouble()

        init {
            var pitch = mc.player!!.pitch.toDouble()
            if (throwingType == ThrowingType.EXPERIENCE || throwingType == ThrowingType.POTION) pitch -= 20.0
            val yawRad = Math.toRadians(mc.player!!.yaw.toDouble())
            val pitchRad = Math.toRadians(pitch)
            val cosPitch = cos(pitchRad)

            val initVelocity = if (throwingType == ThrowingType.BOW) {
                val itemUseCount = FastUse.bowCharge ?: if (mc.player!!.isUsingItem) getInterpolatedCharge() else 0.0
                val useDuration = (72000 - itemUseCount) / 20.0
                val velocity = (useDuration.pow(2) + useDuration * 2.0) / 3.0
                min(velocity, 1.0) * throwingType.velocity
            } else throwingType.velocity

            motion = Vec3d(-sin(yawRad) * cosPitch, -sin(pitchRad), cos(yawRad) * cosPitch).multiply(initVelocity)
        }
    }

    private fun getThrowingType(itemStack: ItemStack?): ThrowingType? = when (itemStack?.item) {
        Items.BOW -> ThrowingType.BOW
        Items.EXPERIENCE_BOTTLE -> ThrowingType.EXPERIENCE
        Items.SPLASH_POTION, Items.LINGERING_POTION -> ThrowingType.POTION
        Items.SNOWBALL, Items.EGG, Items.ENDER_PEARL -> ThrowingType.OTHER
        else -> null
    }

    enum class ThrowingType(val gravity: Double, val velocity: Double) {
        BOW(0.05000000074505806, 3.0),
        EXPERIENCE(0.07, 0.7),
        POTION(0.05, 0.5),
        OTHER(0.03, 1.5)
    }
}