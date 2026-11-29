package org.kamiblue.client.util.graphics

import org.kamiblue.client.util.compat.*

import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.gl.Framebuffer
import net.minecraft.client.gl.ShaderEffect
import net.minecraft.util.Identifier
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.KamiMod
import org.kamiblue.client.event.KamiEventBus
import org.kamiblue.client.event.events.ResolutionUpdateEvent
import org.kamiblue.client.util.Wrapper
import org.kamiblue.event.listener.listener
import org.lwjgl.opengl.GL11.GL_VENDOR
import org.lwjgl.opengl.GL11.glGetString

class ShaderHelper(shaderIn: Identifier, vararg frameBufferNames: String) {
    private val mc = Wrapper.minecraft

    val shader: ShaderEffect?
    private val frameBufferMap = HashMap<String, Framebuffer>()
    private var frameBuffersInitialized = false

    init {
        shader = when {
            isIntegratedGraphics -> {
                KamiMod.LOG.warn("Running on Intel Integrated Graphics!")
                null
            }

            else -> {
                try {
                    ShaderEffect(mc.textureManager, mc.resourceManager, mc.framebuffer, shaderIn).also {
                        it.setupDimensions(mc.window.framebufferWidth, mc.window.framebufferHeight)
                    }
                } catch (e: Exception) {
                    KamiMod.LOG.warn("Failed to load shaders")
                    e.printStackTrace()

                    null
                }?.also {
                    for (name in frameBufferNames) {
                        frameBufferMap[name] = it.getSecondaryTarget(name)
                    }
                }
            }

        }

        listener<TickEvent.ClientTickEvent> {
            if (!frameBuffersInitialized) {
                shader?.setupDimensions(mc.window.framebufferWidth, mc.window.framebufferHeight)

                frameBuffersInitialized = true
            }
        }

        listener<ResolutionUpdateEvent> {
            shader?.setupDimensions(it.width, it.height) // this will not run if on Intel GPU or unsupported Shaders
        }

        KamiEventBus.subscribe(this)
    }

    fun getFrameBuffer(name: String) = frameBufferMap[name]

    companion object {
        val isIntegratedGraphics by lazy {
            (glGetString(GL_VENDOR) ?: "").contains("Intel")
        }
    }
}