package org.kamiblue.client.util.graphics.font

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.module.modules.client.CustomFont
import net.minecraft.client.util.math.MatrixStack
import org.kamiblue.client.util.Wrapper
import org.kamiblue.client.util.color.ColorHolder
import org.lwjgl.opengl.GL11.*
import kotlin.math.round

/**
 * For the sake of dumb Minecraftia simps
 */
object FontRenderAdapter {
    private val dumbMcFontRenderer get() = Wrapper.minecraft.textRenderer
    val useCustomFont get() = CustomFont.isEnabled

    fun draw(text: String, posXIn: Float = 0f, posYIn: Float = 0f, drawShadow: Boolean = true, color: ColorHolder = ColorHolder(255, 255, 255), scale: Float = 1f, customFont: Boolean = useCustomFont) {
        if (customFont) {
            KamiFontRenderer.draw(text, posXIn, posYIn, drawShadow, color, scale)
        } else {
            glPushMatrix()
            glTranslatef(round(posXIn), round(posYIn), 0f)
            glScalef(scale, scale, 1f)
            val matrices = MatrixStack()
            if (drawShadow) {
                dumbMcFontRenderer.drawWithShadow(matrices, text, 0f, 2.0f, color.toHex())
            } else {
                dumbMcFontRenderer.draw(matrices, text, 0f, 2.0f, color.toHex())
            }
            glPopMatrix()
        }
    }

    fun getFontHeight(scale: Float = 1f, customFont: Boolean = useCustomFont) = if (customFont) {
        KamiFontRenderer.getFontHeight(scale)
    } else {
        dumbMcFontRenderer.fontHeight * scale
    }

    fun getWidth(text: String, scale: Float = 1f, customFont: Boolean = useCustomFont) = if (customFont) {
        KamiFontRenderer.getWidth(text, scale)
    } else {
        dumbMcFontRenderer.getWidth(text) * scale
    }
}