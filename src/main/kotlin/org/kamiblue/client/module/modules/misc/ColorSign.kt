package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.gui.screen.ingame.SignEditScreen
import net.minecraft.block.entity.SignBlockEntity
import net.minecraft.text.LiteralText
import org.kamiblue.client.event.events.GuiEvent
import org.kamiblue.client.mixin.extension.editLine
import org.kamiblue.client.mixin.extension.tileSign
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.event.listener.listener
import java.io.IOException

internal object ColorSign : Module(
    name = "ColorSign",
    description = "Allows ingame coloring of text on signs",
    category = Category.MISC
) {
    init {
        listener<GuiEvent.Displayed> { event ->
            if (event.screen !is SignEditScreen) return@listener
            (event.screen as? SignEditScreen?)?.tileSign?.let { event.screen = KamiGuiEditSign(it) }
        }
    }

    private class KamiGuiEditSign(private val teSign: SignBlockEntity) : SignEditScreen(teSign) {
        override fun charTyped(chr: Char, keyCode: Int): Boolean {
            val result = super.charTyped(chr, keyCode)
            val row = editLine
            val line = text[row].replace('&', '\u00A7')
            text[row] = line
            teSign.setTextOnRow(row, LiteralText(line))
            return result
        }
    }
}
