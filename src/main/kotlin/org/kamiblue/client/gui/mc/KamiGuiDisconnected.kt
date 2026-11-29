package org.kamiblue.client.gui.mc

import org.kamiblue.client.util.compat.*

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.text.LiteralText
import org.kamiblue.client.module.modules.combat.AutoLog
import org.kamiblue.client.util.threads.mainScope
import java.time.LocalTime

class KamiGuiDisconnected(private val reason: Array<String>, private val screen: Screen, private val disable: Boolean, private val logoutTime: LocalTime) : Screen(LiteralText("Disconnected")) {

    override fun init() {
        super.init()

        addButton(ButtonWidget(width / 2 - 100, 200, 200, 20, LiteralText("Okay")) {
            client?.openScreen(screen)
        })
        if (!disable) {
            addButton(ButtonWidget(width / 2 - 100, 222, 200, 20, LiteralText("Disable AutoLog")) {
                disable()
                it.visible = false
            })
        } else {
            disable()
        }
    }

    override fun render(matrices: MatrixStack, mouseX: Int, mouseY: Int, delta: Float) {
        renderBackground(matrices)
        drawCenteredText(matrices, textRenderer, "[AutoLog] Logged because:", width / 2, 80, 0x9B90FF)
        for ((index, reason) in reason.withIndex()) {
            drawCenteredText(matrices, textRenderer, reason, width / 2, 94 + (14 * index), 0xFFFFFF)
        }

        drawCenteredText(matrices, textRenderer, "Logged out at: $logoutTime", width / 2, 140, 0xFFFFFF)

        if (!disable) drawCenteredText(matrices, textRenderer, "Disabled AutoLog", width / 2, 250, 0xDE413C)
        super.render(matrices, mouseX, mouseY, delta)
    }

    override fun shouldCloseOnEsc() = false

    private fun disable() {
        mainScope.launch {
            delay(250L)
            AutoLog.disable()
        }
    }
}
