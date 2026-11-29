package org.kamiblue.client.util.graphics

import org.kamiblue.client.util.compat.*

import net.minecraft.client.render.Frustum
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.math.Matrix4f
import net.minecraft.util.math.Vec3d
import net.minecraft.util.math.Vector4f
import org.kamiblue.client.util.Wrapper

/**
 * Projects world positions to screen positions.
 *
 * Originally adapted from forgehax/util/math/VectorUtils.java (MIT), rewritten for 1.16.5's matrix stacks.
 * The model matrix is the camera rotation of the world render pass and the projection matrix is captured
 * from GameRenderer.loadProjectionMatrix by MixinGameRenderer.
 */
object ProjectionUtils {
    private val mc = Wrapper.minecraft
    private var modelMatrix = Matrix4f().apply { loadIdentity() }
    private var projectionMatrix = Matrix4f().apply { loadIdentity() }
    var camPos = Vec3d(0.0, 0.0, 0.0)

    @JvmStatic
    fun setProjection(matrix: Matrix4f) {
        projectionMatrix = matrix.copy()
    }

    fun updateMatrix(matrices: MatrixStack) {
        modelMatrix = matrices.peek().model.copy()
        camPos = mc.gameRenderer.camera.pos
    }

    /** Frustum of the last rendered frame, positioned at the camera */
    fun createFrustum(): Frustum = Frustum(modelMatrix, projectionMatrix).also {
        it.setPosition(camPos.x, camPos.y, camPos.z)
    }

    fun toScaledScreenPos(posIn: Vec3d): Vec3d {
        return project(posIn, mc.window.scaledWidth, mc.window.scaledHeight)
    }

    fun toScreenPos(posIn: Vec3d): Vec3d {
        return project(posIn, mc.window.framebufferWidth, mc.window.framebufferHeight)
    }

    /**
     * @return screen x, screen y, and z = 0.0 if the position is on screen or -1.0 if not
     */
    private fun project(posIn: Vec3d, width: Int, height: Int): Vec3d {
        val relative = posIn.subtract(camPos)
        val vec = Vector4f(relative.x.toFloat(), relative.y.toFloat(), relative.z.toFloat(), 1f)
        vec.transform(modelMatrix)
        vec.transform(projectionMatrix)

        if (vec.w <= 0f) {
            // Behind the camera, push it far off screen in the right direction
            return Vec3d(-100000.0, -100000.0, -1.0)
        }

        val invW = 1f / vec.w
        val x = (vec.x * invW + 1f) * 0.5f * width
        val y = (1f - vec.y * invW) * 0.5f * height
        val z = if (x in 0f..width.toFloat() && y in 0f..height.toFloat()) 0.0 else -1.0
        return Vec3d(x.toDouble(), y.toDouble(), z)
    }
}
