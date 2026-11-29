package org.kamiblue.client.event.events

import org.kamiblue.client.util.compat.*

import net.minecraft.client.util.math.MatrixStack
import org.kamiblue.client.event.Event
import org.kamiblue.client.event.ProfilerEvent

/**
 * Posted at the end of world rendering. GL state is set up by KamiTessellator.prepareGL so vertices can be
 * given in absolute world coordinates.
 */
class RenderWorldEvent(val matrices: MatrixStack, val partialTicks: Float) : Event, ProfilerEvent {
    override val profilerName: String = "kbRender3D"
}
