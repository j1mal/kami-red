package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.inventory.Inventories
import net.minecraft.item.BlockItem
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NbtCompound
import net.minecraft.util.collection.DefaultedList
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.graphics.GlStateUtils
import org.kamiblue.client.util.graphics.RenderUtils2D
import org.kamiblue.client.util.graphics.VertexHelper
import org.kamiblue.client.util.graphics.font.FontRenderAdapter
import org.kamiblue.client.util.math.Vec2d
import org.kamiblue.commons.extension.ceilToInt

/**
 * @see MixinGuiScreen.renderToolTip
 */
internal object ShulkerPreview : Module(
    name = "ShulkerPreview",
    category = Category.RENDER,
    description = "Previews shulkers in the game GUI"
) {

    private val useCustomFont by setting("Use Custom Font", false)
    private val backgroundColorSetting by setting("Background Color", ColorHolder(16, 0, 16, 190))
    private val borderTopColor by setting("Top Border Color", ColorHolder(144, 101, 237, 54))
    private val borderBottomColor by setting("Bottom Border Color", ColorHolder(40, 0, 127, 80))

    fun renderShulkerAndItems(stack: ItemStack, originalX: Int, originalY: Int, tagCompound: NbtCompound) {
        val shulkerInventory = DefaultedList.ofSize(27, ItemStack.EMPTY)
        RenderSystem.pushMatrix()
        glTranslate(0.0, 0.0, 500.0)
        Inventories.readNbt(tagCompound, shulkerInventory)

        renderShulker(stack, originalX, originalY)
        renderShulkerItems(shulkerInventory, originalX, originalY)

        RenderSystem.popMatrix()
    }

    fun getShulkerData(stack: ItemStack): NbtCompound? {
        val tagCompound = if (stack.item is BlockItem) stack.tag else return null

        if (tagCompound != null && tagCompound.contains("BlockEntityTag", 10)) {
            val blockEntityTag = tagCompound.getCompound("BlockEntityTag")
            if (blockEntityTag.contains("Items", 9)) {
                return blockEntityTag
            }
        }

        return null
    }

    private fun renderShulker(stack: ItemStack, originalX: Int, originalY: Int) {
        val width = 144.coerceAtLeast(FontRenderAdapter.getWidth(stack.name.string).ceilToInt() + 3)
        val vertexHelper = VertexHelper(GlStateUtils.useVbo())

        val x = (originalX + 12).toDouble()
        val y = (originalY - 12).toDouble()
        val height = FontRenderAdapter.getFontHeight() + 48

        RenderUtils2D.drawRoundedRectFilled(
            vertexHelper,
            Vec2d(x - 4, y - 4),
            Vec2d(x + width + 4, y + height + 4),
            1.0,
            color = backgroundColorSetting
        )

        val points = arrayOf(
            Vec2d(x - 3, y - 3) to borderTopColor,
            Vec2d(x - 3, y + height + 3) to borderBottomColor,
            Vec2d(x + width + 3, y + height + 3) to borderBottomColor,
            Vec2d(x + width + 3, y - 3) to borderTopColor,
            Vec2d(x - 3, y - 3) to borderTopColor
        )

        RenderUtils2D.drawLineWithColorPoints(vertexHelper, points, 5.0f)

        FontRenderAdapter.draw(stack.name.string, x.toFloat(), y.toFloat() - 2.0f, customFont = useCustomFont)
    }

    private fun renderShulkerItems(shulkerInventory: DefaultedList<ItemStack>, originalX: Int, originalY: Int) {
        for (i in 0 until shulkerInventory.size) {
            val x = originalX + (i % 9) * 16 + 11
            val y = originalY + (i / 9) * 16 - 2
            RenderUtils2D.drawItem(shulkerInventory[i], x, y)
        }
    }
}
