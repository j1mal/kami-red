package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.render.DiffuseLighting
import net.minecraft.client.render.Tessellator
import net.minecraft.client.render.VertexFormats
import net.minecraft.item.FilledMapItem
import net.minecraft.item.ItemStack
import net.minecraft.util.Identifier
import net.minecraft.item.map.MapState
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.module.modules.client.GuiColors
import org.kamiblue.client.util.graphics.GlStateUtils.useVbo
import org.kamiblue.client.util.graphics.RenderUtils2D.drawRectFilled
import org.kamiblue.client.util.graphics.RenderUtils2D.drawRectOutline
import org.kamiblue.client.util.graphics.VertexHelper
import org.kamiblue.client.util.graphics.font.FontRenderAdapter.getFontHeight
import org.kamiblue.client.util.graphics.font.FontRenderAdapter.getWidth
import org.kamiblue.client.util.math.Vec2d
import java.awt.Color

/**
 * @see MixinGuiScreen.renderToolTip
 */
internal object MapPreview : Module(
    name = "MapPreview",
    category = Category.RENDER,
    description = "Previews maps when hovering over them"
) {
    private val mapBackground = Identifier("textures/map/map_background.png")

    private val showName = setting("Show Name", true)
    private val frame = setting("Show Frame", true)
    val scale = setting("Scale", 5.0, 0.0..10.0, 0.1)

    @JvmStatic
    fun getMapData(itemStack: ItemStack): MapState? {
        return if (itemStack.item is FilledMapItem) FilledMapItem.getMapState(itemStack, mc.world) else null
    }

    @JvmStatic
    fun drawMap(stack: ItemStack, mapData: MapState, originalX: Int, originalY: Int) {
        val x = originalX + 6.0
        val y = originalY + 6.0
        val scale = scale.value / 5.0

        RenderSystem.pushMatrix()
        RenderSystem.color4f(1f, 1f, 1f, 1f)
        DiffuseLighting.enableGuiDepthLighting()
        RenderSystem.disableDepthTest()

        glTranslate(x, y, 0.0)
        glScale(scale, scale, 1.0)

        drawMapFrame()
        val immediate = net.minecraft.client.render.VertexConsumerProvider.immediate(Tessellator.getInstance().buffer)
        mc.gameRenderer.mapRenderer.draw(net.minecraft.client.util.math.MatrixStack(), immediate, mapData, false, 15728880)
        immediate.draw()
        drawMapName(stack)

        RenderSystem.enableDepthTest()
        DiffuseLighting.disable()
        RenderSystem.popMatrix()
    }

    private fun drawMapFrame() {
        if (!frame.value) return

        val tessellator = Tessellator.getInstance()
        val bufBuilder = tessellator.buffer
        mc.textureManager.bindTexture(mapBackground)

        // Magic numbers taken from MinecraftClient code
        bufBuilder.begin(7, VertexFormats.POSITION_TEXTURE)
        bufBuilder.vertex(-7.0, 135.0, 0.0).texture(0.0, 1.0).next()
        bufBuilder.vertex(135.0, 135.0, 0.0).texture(1.0, 1.0).next()
        bufBuilder.vertex(135.0, -7.0, 0.0).texture(1.0, 0.0).next()
        bufBuilder.vertex(-7.0, -7.0, 0.0).texture(0.0, 0.0).next()
        tessellator.draw()
    }

    private fun drawMapName(stack: ItemStack) {
        if (!showName.value) return

        val vertexHelper = VertexHelper(useVbo())
        val backgroundX = Vec2d(-2.0, -18.0)
        val backgroundY = Vec2d(
            (getWidth(stack.name.string, 1f, false) + 4).toDouble(),
            (getFontHeight(1f, false) - 14).toDouble()
        )

        // Draw the background
        drawRectFilled(vertexHelper, backgroundX, backgroundY, GuiColors.backGround)
        drawRectOutline(vertexHelper, backgroundX, backgroundY, 1.5f, GuiColors.outline)

        // Draw the name
        mc.textRenderer.drawWithShadow(net.minecraft.client.util.math.MatrixStack(), stack.name.string, 2f, -15f, Color.WHITE.rgb)
    }
}