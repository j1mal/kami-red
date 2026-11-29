package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.client.util.math.MatrixStack
import net.minecraft.client.gui.screen.DisconnectedScreen
import net.minecraft.client.gui.screen.ConnectScreen
import net.minecraft.client.network.ServerInfo
import org.kamiblue.client.event.events.GuiEvent
import org.kamiblue.client.mixin.extension.message
import org.kamiblue.client.mixin.extension.parentScreen
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.StopTimer
import org.kamiblue.event.listener.listener
import kotlin.math.max

internal object AutoReconnect : Module(
    name = "AutoReconnect",
    description = "Automatically reconnects after being disconnected",
    category = Category.MISC,
    alwaysListening = true
) {
    private val delay = setting("Delay", 5.0f, 0.5f..100.0f, 0.5f)

    private var prevServerDate: ServerInfo? = null

    init {
        listener<GuiEvent.Closed> {
            if (it.screen is ConnectScreen) prevServerDate = mc.currentServerEntry
        }

        listener<GuiEvent.Displayed> {
            if (isDisabled || (prevServerDate == null && mc.currentServerEntry == null)) return@listener
            (it.screen as? DisconnectedScreen)?.let { gui ->
                it.screen = KamiGuiDisconnected(gui)
            }
        }
    }

    private class KamiGuiDisconnected(disconnected: DisconnectedScreen) : DisconnectedScreen(disconnected.parentScreen, disconnected.title, disconnected.message) {
        private val timer = StopTimer()
        private val parentScreen = disconnected.parentScreen

        override fun tick() {
            if (timer.stop() >= (delay.value * 1000.0f)) {
                val mc = client ?: return
                mc.openScreen(ConnectScreen(parentScreen, mc, mc.currentServerEntry ?: prevServerDate ?: return))
            }
        }

        override fun render(matrices: MatrixStack, mouseX: Int, mouseY: Int, partialTicks: Float) {
            super.render(matrices, mouseX, mouseY, partialTicks)
            val ms = max(delay.value * 1000.0f - timer.stop(), 0.0f).toInt()
            val text = "Reconnecting in ${ms}ms"
            textRenderer.drawWithShadow(matrices, text, width / 2f - textRenderer.getWidth(text) / 2f, height - 32f, 0xffffff)
        }
    }
}
