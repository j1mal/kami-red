package org.kamiblue.client.gui.mc

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.text.LiteralText
import org.kamiblue.client.module.modules.player.ChestStealer

class KamiGuiStealButton(x: Int, y: Int) :
    ButtonWidget(x, y, 50, 20, LiteralText("Steal"), { ChestStealer.stealing = !ChestStealer.stealing })
