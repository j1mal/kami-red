package org.kamiblue.client.gui.mc

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.screen.SaveLevelScreen
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.screen.TitleScreen
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen
import net.minecraft.client.gui.screen.world.SelectWorldScreen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.realms.gui.screen.RealmsMainScreen
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.text.LiteralText
import net.minecraft.text.TranslatableText
import net.minecraft.util.Formatting
import org.kamiblue.client.module.modules.misc.AntiDisconnect
import org.kamiblue.client.util.color.ColorConverter
import org.kamiblue.client.util.text.format

class KamiGuiAntiDisconnect : Screen(LiteralText("Disconnect Confirmation")) {

    private var disconnectCount = AntiDisconnect.presses.value
    private val buttonText get() = Formatting.RED format "Press me $disconnectCount time(s) to disconnect."

    override fun init() {
        super.init()
        addButton(ButtonWidget(width / 2 - 100, 200, 200, 20, LiteralText("Back to Game")) {
            client?.openScreen(null)
        })
        addButton(ButtonWidget(width / 2 - 100, 230, 200, 20, LiteralText(buttonText)) { button ->
            if (disconnectCount > 1) {
                disconnectCount--
                button.message = LiteralText(buttonText)
            } else {
                button.active = false
                disconnect()
            }
        })
    }

    private fun disconnect() {
        val mc = client ?: return
        val singlePlayer = mc.isInSingleplayer
        val realms = mc.isConnectedToRealms

        mc.world?.disconnect()
        if (singlePlayer) {
            mc.disconnect(SaveLevelScreen(TranslatableText("menu.savingLevel")))
        } else {
            mc.disconnect()
        }

        when {
            singlePlayer -> mc.openScreen(SelectWorldScreen(TitleScreen()))
            realms -> mc.openScreen(RealmsMainScreen(TitleScreen()))
            else -> mc.openScreen(MultiplayerScreen(TitleScreen()))
        }
    }

    override fun render(matrices: MatrixStack, mouseX: Int, mouseY: Int, delta: Float) {
        renderBackground(matrices)
        drawCenteredText(matrices, textRenderer, "Disconnect Confirmation", width / 2, 40, ColorConverter.rgbToHex(155, 144, 255))
        super.render(matrices, mouseX, mouseY, delta)
    }
}
