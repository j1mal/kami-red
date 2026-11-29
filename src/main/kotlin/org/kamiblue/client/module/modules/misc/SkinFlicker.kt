package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.client.render.entity.PlayerModelPart
import org.kamiblue.client.event.events.RunGameLoopEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.threads.safeListener

internal object SkinFlicker : Module(
    name = "SkinFlicker",
    description = "Toggle your skin layers rapidly for a cool skin effect",
    category = Category.MISC
) {
    private val mode by setting("Mode", FlickerMode.HORIZONTAL)
    private val delay by setting("Delay", 10, 0..500, 5, description = "Skin layer toggle delay, in milliseconds")

    private enum class FlickerMode {
        HORIZONTAL, VERTICAL, RANDOM
    }

    private val timer = TickTimer()
    private var lastIndex = 0

    init {
        safeListener<RunGameLoopEvent.Tick> {
            if (!timer.tick(delay.toLong())) return@safeListener

            val part = when (mode) {
                FlickerMode.RANDOM -> PlayerModelPart.values().random()
                FlickerMode.VERTICAL -> verticalParts[lastIndex]
                FlickerMode.HORIZONTAL -> horizontalParts[lastIndex]
            }
            mc.options.togglePlayerModelPart(part)
            lastIndex = (lastIndex + 1) % 7
        }

        onDisable {
            for (model in PlayerModelPart.values()) {
                mc.options.setPlayerModelPart(model, true)
            }
        }
    }

    private val horizontalParts = arrayOf(
        PlayerModelPart.LEFT_SLEEVE,
        PlayerModelPart.LEFT_PANTS_LEG,
        PlayerModelPart.JACKET,
        PlayerModelPart.HAT,
        PlayerModelPart.CAPE,
        PlayerModelPart.RIGHT_PANTS_LEG,
        PlayerModelPart.RIGHT_SLEEVE
    )

    private val verticalParts = arrayOf(
        PlayerModelPart.HAT,
        PlayerModelPart.JACKET,
        PlayerModelPart.CAPE,
        PlayerModelPart.LEFT_SLEEVE,
        PlayerModelPart.RIGHT_SLEEVE,
        PlayerModelPart.LEFT_PANTS_LEG,
        PlayerModelPart.RIGHT_PANTS_LEG
    )
}