package org.kamiblue.client.event.events

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.screen.Screen
import org.kamiblue.client.event.Event

abstract class GuiEvent(var screen: Screen?) : Event {
    class Displayed(screen: Screen?) : GuiEvent(screen)
    class Closed(screen: Screen?) : GuiEvent(screen)
}