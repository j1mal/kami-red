package org.kamiblue.client.util.graphics

import org.kamiblue.client.util.compat.*

import net.minecraft.client.MinecraftClient
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.render.Tessellator
import net.minecraft.client.render.VertexFormats
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Box
import net.minecraft.util.math.Vec3d
import org.kamiblue.client.util.color.ColorHolder
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL32

import net.minecraft.client.util.math.MatrixStack

/**
 * THE FOLLOWING CODE IS LICENSED UNDER MIT, AS PER the fr1kin/forgehax license
 * You can view the original code here:
 *
 *
 * https://github.com/fr1kin/ForgeHax/blob/master/src/main/java/com/matt/forgehax/util/tesselation/GeometryTessellator.java
 *
 *
 * Some is created by 086 on 9/07/2017.
 * Updated by l1ving on 18/02/20
 * Updated by on Afel 08/06/20
 * Updated by Xiaro on 06/08/20
 */
object KamiTessellator : Tessellator(0x200000) {
    private val mc = MinecraftClient.getInstance()

    /** Camera rotation of the world render pass, set by [org.kamiblue.client.event.FabricEventProcessor] */
    var worldMatrix: MatrixStack? = null

    /**
     * Setup Gl states.
     *
     * When called inside the world render pass, the camera rotation and translation are applied,
     * so vertices can be given in absolute world coordinates (like 1.12.2's buffer translation).
     */
    fun prepareGL() {
        RenderSystem.pushMatrix()
        worldMatrix?.let {
            RenderSystem.multMatrix(it.peek().model)
            val cam = camPos
            glTranslate(-cam.x, -cam.y, -cam.z)
        }
        glLineWidth(1f)
        glEnable(GL_LINE_SMOOTH)
        glEnable(GL32.GL_DEPTH_CLAMP)
        glHint(GL_LINE_SMOOTH_HINT, GL_NICEST)
        RenderSystem.disableAlphaTest()
        RenderSystem.shadeModel(GL_SMOOTH)
        RenderSystem.disableCull()
        RenderSystem.enableBlend()
        RenderSystem.defaultBlendFunc()
        RenderSystem.depthMask(false)
        RenderSystem.disableTexture()
        RenderSystem.disableLighting()
    }

    /**
     * Reverts Gl states
     */
    fun releaseGL() {
        RenderSystem.enableTexture()
        RenderSystem.enableDepthTest()
        RenderSystem.disableBlend()
        RenderSystem.enableCull()
        RenderSystem.shadeModel(GL_FLAT)
        RenderSystem.enableAlphaTest()
        RenderSystem.depthMask(true)
        glDisable(GL32.GL_DEPTH_CLAMP)
        glDisable(GL_LINE_SMOOTH)
        RenderSystem.color4f(1f, 1f, 1f, 1f)
        glLineWidth(1f)
        RenderSystem.popMatrix()
    }

    /**
     * Begins VBO buffer with [mode]
     */
    fun begin(mode: Int) {
        buffer.begin(mode, VertexFormats.POSITION_COLOR)
    }

    /**
     * Draws vertexes in the buffer
     */
    fun render() {
        draw()
    }

    /**
     * @return Partial ticks of the current frame
     */
    @JvmStatic
    fun pTicks(): Float {
        return mc.tickDelta
    }

    /** Position of the render camera in world coordinates */
    val camPos: Vec3d
        get() = mc.gameRenderer.camera.pos

    /**
     * @author Xiaro
     *
     * Draws rectangles around [sides] of [box]
     *
     * @param box Box to be drawn rectangles around
     * @param color RGB
     * @param a Alpha
     * @param sides Sides to be drawn
     */
    fun drawBox(box: Box, color: ColorHolder, a: Int, sides: Int) {
        val vertexList = ArrayList<Vec3d>()

        if (sides and GeometryMasks.Quad.DOWN != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minZ, box.maxZ, box.minY, Direction.DOWN).toQuad())
        }
        if (sides and GeometryMasks.Quad.UP != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minZ, box.maxZ, box.maxY, Direction.UP).toQuad())
        }
        if (sides and GeometryMasks.Quad.NORTH != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minY, box.maxY, box.minZ, Direction.NORTH).toQuad())
        }
        if (sides and GeometryMasks.Quad.SOUTH != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minY, box.maxY, box.maxZ, Direction.SOUTH).toQuad())
        }
        if (sides and GeometryMasks.Quad.WEST != 0) {
            vertexList.addAll(SquareVec(box.minY, box.maxY, box.minZ, box.maxZ, box.minX, Direction.WEST).toQuad())
        }
        if (sides and GeometryMasks.Quad.EAST != 0) {
            vertexList.addAll(SquareVec(box.minY, box.maxY, box.minZ, box.maxZ, box.maxX, Direction.EAST).toQuad())
        }

        for (pos in vertexList) {
            buffer.vertex(pos.x, pos.y, pos.z).color(color.r, color.g, color.b, a).next()
        }
    }

    /**
     * @author Xiaro
     *
     * Draws a line from player crosshair to [position]
     *
     * @param position Position to be drawn line to
     * @param color RGB
     * @param a Alpha
     * @param thickness Thickness of the line
     */
    fun drawLineTo(position: Vec3d, color: ColorHolder, a: Int, thickness: Float) {
        RenderSystem.lineWidth(thickness)
        buffer.vertex(camPos.x, camPos.y, camPos.z).color(color.r, color.g, color.b, a).next()
        buffer.vertex(position.x, position.y, position.z).color(color.r, color.g, color.b, a).next()
    }

    /**
     * @author Xiaro
     *
     * Draws outline for [sides] of [box]
     *
     * @param box Box to be drawn outline
     * @param color RGB
     * @param a Alpha
     * @param sides Sides to draw outline
     * @param thickness Thickness of the outline
     */
    fun drawOutline(box: Box, color: ColorHolder, a: Int, sides: Int, thickness: Float) {
        val vertexList = LinkedHashSet<Pair<Vec3d, Vec3d>>()
        RenderSystem.lineWidth(thickness)

        if (sides and GeometryMasks.Quad.DOWN != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minZ, box.maxZ, box.minY, Direction.DOWN).toLines())
        }
        if (sides and GeometryMasks.Quad.UP != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minZ, box.maxZ, box.maxY, Direction.UP).toLines())
        }
        if (sides and GeometryMasks.Quad.NORTH != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minY, box.maxY, box.minZ, Direction.NORTH).toLines())
        }
        if (sides and GeometryMasks.Quad.SOUTH != 0) {
            vertexList.addAll(SquareVec(box.minX, box.maxX, box.minY, box.maxY, box.maxZ, Direction.SOUTH).toLines())
        }
        if (sides and GeometryMasks.Quad.WEST != 0) {
            vertexList.addAll(SquareVec(box.minY, box.maxY, box.minZ, box.maxZ, box.minX, Direction.WEST).toLines())
        }
        if (sides and GeometryMasks.Quad.EAST != 0) {
            vertexList.addAll(SquareVec(box.minY, box.maxY, box.minZ, box.maxZ, box.maxX, Direction.EAST).toLines())
        }

        for ((p1, p2) in vertexList) {
            buffer.vertex(p1.x, p1.y, p1.z).color(color.r, color.g, color.b, a).next()
            buffer.vertex(p2.x, p2.y, p2.z).color(color.r, color.g, color.b, a).next()
        }
    }

    private data class SquareVec(val minX: Double, val maxX: Double, val minZ: Double, val maxZ: Double, val y: Double, val facing: Direction) {
        fun toLines(): Array<Pair<Vec3d, Vec3d>> {
            val quad = this.toQuad()
            return arrayOf(
                Pair(quad[0], quad[1]),
                Pair(quad[1], quad[2]),
                Pair(quad[2], quad[3]),
                Pair(quad[3], quad[0])
            )
        }

        fun toQuad(): Array<Vec3d> {
            return if (this.facing.horizontal != -1) {
                val quad = this.to2DQuad()
                Array(4) { i ->
                    val vec = quad[i]
                    if (facing.axis == Direction.Axis.X) {
                        Vec3d(vec.y, vec.x, vec.z)
                    } else {
                        Vec3d(vec.x, vec.z, vec.y)
                    }
                }
            } else this.to2DQuad()
        }

        fun to2DQuad(): Array<Vec3d> {
            return arrayOf(
                Vec3d(this.minX, this.y, this.minZ),
                Vec3d(this.minX, this.y, this.maxZ),
                Vec3d(this.maxX, this.y, this.maxZ),
                Vec3d(this.maxX, this.y, this.minZ)
            )
        }
    }
}