package org.kamiblue.client.module.modules.chat

import org.kamiblue.client.util.compat.*

import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.render.Tessellator
import net.minecraft.client.render.VertexFormats
import org.kamiblue.client.manager.managers.KamiMojiManager
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.graphics.GlStateUtils
import org.kamiblue.client.util.graphics.texture.MipmapTexture
import org.kamiblue.commons.extension.ceilToInt
import org.lwjgl.opengl.GL11.*

internal object KamiMoji : Module(
    name = "KamiMoji",
    description = "Add emojis to chat using KamiMoji, courtesy of the EmojiAPI.",
    category = Category.CHAT
) {
    @JvmStatic
    fun renderText(inputText: String, fontHeight: Int, shadow: Boolean, posX: Float, posY: Float, alpha: Float): String {
        var text = inputText
        val blend = glGetBoolean(GL_BLEND)

        RenderSystem.color4f(1.0f, 1.0f, 1.0f, alpha)
        GlStateUtils.blend(true)
        RenderSystem.blendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE)

        for (possible in text.split(":")) {
            val texture = KamiMojiManager.getEmoji(possible) ?: continue
            val emojiText = ":$possible:"

            if (!shadow) {
                val index = text.indexOf(emojiText)
                if (index == -1) continue

                val x = mc.textRenderer.getWidth(text.substring(0, index)) + fontHeight / 4
                drawEmoji(texture, (posX + x).toDouble(), posY.toDouble(), fontHeight.toFloat())
            }

            text = text.replaceFirst(emojiText, getReplacement(fontHeight))
        }

        GlStateUtils.blend(blend)
        RenderSystem.blendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

        return text
    }

    @JvmStatic
    fun getStringWidth(inputWidth: Int, inputText: String, fontHeight: Int): Int {
        var text = inputText
        var reducedWidth = inputWidth

        for (possible in text.split(":")) {
            if (KamiMojiManager.isEmoji(possible)) {
                val emojiText = ":$possible:"
                val emojiTextWidth = emojiText.sumBy { mc.textRenderer.getWidth(it.toString()) }
                reducedWidth -= emojiTextWidth
                text = text.replaceFirst(emojiText, getReplacement(fontHeight))
            }
        }

        return reducedWidth
    }

    private fun getReplacement(fontHeight: Int): String {
        val emojiWidth = (fontHeight / mc.textRenderer.getWidth(" ").toDouble()).ceilToInt()
        val spaces = CharArray(emojiWidth) { ' ' }
        return String(spaces)
    }

    /* This is created because vanilla one doesn't take double position input */
    private fun drawEmoji(texture: MipmapTexture, x: Double, y: Double, size: Float) {
        val tessellator = Tessellator.getInstance()
        val bufBuilder = tessellator.buffer

        texture.bindTexture()

        bufBuilder.begin(GL_TRIANGLE_STRIP, VertexFormats.POSITION_TEXTURE)
        bufBuilder.vertex(x, y + size, 0.0).texture(0.0, 1.0).next()
        bufBuilder.vertex(x + size, y + size, 0.0).texture(1.0, 1.0).next()
        bufBuilder.vertex(x, y, 0.0).texture(0.0, 0.0).next()
        bufBuilder.vertex(x + size, y, 0.0).texture(1.0, 0.0).next()
        tessellator.draw()
    }
}
