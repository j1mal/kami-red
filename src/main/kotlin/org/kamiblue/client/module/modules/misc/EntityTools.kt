package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.Entity
import net.minecraft.nbt.NbtCompound
import net.minecraft.util.hit.HitResult
import org.kamiblue.client.event.events.InputEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.event.listener.listener
import org.kamiblue.client.util.input.Mouse

internal object EntityTools : Module(
    name = "EntityTools",
    category = Category.MISC,
    description = "Right click entities to perform actions on them"
) {
    private val mode = setting("Mode", Mode.INFO)

    private enum class Mode {
        DELETE, INFO
    }

    private val timer = TickTimer()
    private var lastEntity: Entity? = null

    init {
        listener<InputEvent.MouseInputEvent> {
            if (Mouse.getEventButton() != 1 || mc.crosshairTarget == null || mc.crosshairTarget!!.type != HitResult.Type.ENTITY) return@listener
            if (timer.tick(5000L) || mc.crosshairTarget!!.entity != lastEntity && timer.tick(500L)) {
                when (mode.value) {
                    Mode.DELETE -> {
                        mc.crosshairTarget!!.entity?.let { mc.world!!.removeEntity(it.entityId) }
                    }
                    Mode.INFO -> {
                        val tag = NbtCompound().apply { mc.crosshairTarget!!.entity?.writeNbt(this) }
                        MessageSendHelper.sendChatMessage("""$chatName &6Entity Tags:$tag""".trimIndent())
                    }
                }
            }
        }
    }
}
