package org.kamiblue.client.util.graphics

import org.kamiblue.client.util.compat.*

import net.minecraft.client.util.Window
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import org.kamiblue.client.module.modules.client.ClickGUI
import org.kamiblue.client.util.Quad
import org.kamiblue.client.util.Wrapper
import org.lwjgl.opengl.GL11.*

object GlStateUtils {
    private val mc = Wrapper.minecraft
    private var lastScissor: Quad<Int, Int, Int, Int>? = null
    private val scissorList = ArrayList<Quad<Int, Int, Int, Int>>()

    fun scissor(x: Int, y: Int, width: Int, height: Int) {
        lastScissor = Quad(x, y, width, height)
        glScissor(x, y, width, height)
    }

    fun pushScissor() {
        lastScissor?.let {
            scissorList.add(it)
        }
    }

    fun popScissor() {
        scissorList.removeLastOrNull()?.let {
            scissor(it.first, it.second, it.third, it.fourth)
        }
    }

    fun useVbo(): Boolean {
        return true // 1.16 always renders through vertex buffers
    }

    fun alpha(state: Boolean) {
        if (state) {
            RenderSystem.enableAlphaTest()
        } else {
            RenderSystem.disableAlphaTest()
        }
    }

    fun blend(state: Boolean) {
        if (state) {
            RenderSystem.enableBlend()
        } else {
            RenderSystem.disableBlend()
        }
    }

    fun smooth(state: Boolean) {
        if (state) {
            RenderSystem.shadeModel(GL_SMOOTH)
        } else {
            RenderSystem.shadeModel(GL_FLAT)
        }
    }

    fun lineSmooth(state: Boolean) {
        if (state) {
            glEnable(GL_LINE_SMOOTH)
            glHint(GL_LINE_SMOOTH_HINT, GL_NICEST)
        } else {
            glDisable(GL_LINE_SMOOTH)
        }
    }

    fun depth(state: Boolean) {
        if (state) {
            RenderSystem.enableDepthTest()
        } else {
            RenderSystem.disableDepthTest()
        }
    }

    fun texture2d(state: Boolean) {
        if (state) {
            RenderSystem.enableTexture()
        } else {
            RenderSystem.disableTexture()
        }
    }

    fun cull(state: Boolean) {
        if (state) {
            RenderSystem.enableCull()
        } else {
            RenderSystem.disableCull()
        }
    }

    fun lighting(state: Boolean) {
        if (state) {
            RenderSystem.enableLighting()
        } else {
            RenderSystem.disableLighting()
        }
    }

    fun rescaleActual() {
        rescale(Wrapper.minecraft.window.framebufferWidth.toDouble(), Wrapper.minecraft.window.framebufferHeight.toDouble())
    }

    fun rescaleKami() {
        val scale = ClickGUI.getScaleFactor()
        rescale(Wrapper.minecraft.window.framebufferWidth / scale, Wrapper.minecraft.window.framebufferHeight / scale)
    }

    fun rescaleMc() {
        val resolution = Wrapper.minecraft.window
        rescale(resolution.scaledWidth.toDouble(), resolution.scaledHeight.toDouble())
    }

    fun rescale(width: Double, height: Double) {
        RenderSystem.clear(GL_DEPTH_BUFFER_BIT, net.minecraft.client.MinecraftClient.IS_SYSTEM_MAC)
        RenderSystem.viewport(0, 0, mc.window.framebufferWidth, mc.window.framebufferHeight)
        RenderSystem.matrixMode(GL_PROJECTION)
        RenderSystem.loadIdentity()
        RenderSystem.ortho(0.0, width, height, 0.0, 1000.0, 3000.0)
        RenderSystem.matrixMode(GL_MODELVIEW)
        RenderSystem.loadIdentity()
        RenderSystem.translatef(0.0f, 0.0f, -2000.0f)
    }
}