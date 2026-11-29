package org.kamiblue.client.module.modules.combat

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.screen.DeathScreen
import org.kamiblue.client.event.events.GuiEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.event.listener.listener

internal object AntiDeathScreen : Module(
    name = "AntiDeathScreen",
    description = "Fixes random death screen glitches",
    category = Category.COMBAT
) {
    init {
        listener<GuiEvent.Displayed> {
            if (it.screen !is DeathScreen) return@listener
            if (mc.player!!.health > 0) {
                mc.player?.requestRespawn()
                mc.openScreen(null)
            }
        }
    }
}