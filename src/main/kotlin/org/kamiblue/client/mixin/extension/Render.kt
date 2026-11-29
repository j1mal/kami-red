package org.kamiblue.client.mixin.extension

import org.kamiblue.client.util.compat.*

import net.minecraft.client.MinecraftClient
import net.minecraft.client.gl.Framebuffer
import net.minecraft.client.gl.PostProcessShader
import net.minecraft.client.gl.ShaderEffect
import net.minecraft.client.render.WorldRenderer
import net.minecraft.client.render.entity.EntityRenderDispatcher

val WorldRenderer.entityOutlineShader: ShaderEffect? get() = this.entityOutlineShader

/** Camera position, 1.12: RenderManager.renderPosX/Y/Z */
val EntityRenderDispatcher.renderPosX: Double get() = MinecraftClient.getInstance().gameRenderer.camera.pos.x
val EntityRenderDispatcher.renderPosY: Double get() = MinecraftClient.getInstance().gameRenderer.camera.pos.y
val EntityRenderDispatcher.renderPosZ: Double get() = MinecraftClient.getInstance().gameRenderer.camera.pos.z

@Suppress("UNCHECKED_CAST")
val ShaderEffect.listShaders: List<PostProcessShader> get() = this.passes as List<PostProcessShader>

@Suppress("UNCHECKED_CAST")
val ShaderEffect.listFrameBuffers: List<Framebuffer> get() = this.defaultSizedTargets as List<Framebuffer>
