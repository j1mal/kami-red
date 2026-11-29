package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module

internal object Zoom : Module(
    name = "Zoom",
    category = Category.RENDER,
    description = "Configures FOV",
    showOnArray = false
) {
    private var fov = 0.0
    private var sensi = 0.0

    private val fovChange = setting("FOV", 40.0f, 1.0f..180.0f, 0.5f)
    private val modifySensitivity = setting("Modify Sensitivity", true)
    private val sensitivityMultiplier = setting("Sensitivity Multiplier", 1.0f, 0.25f..2.0f, 0.25f, { modifySensitivity.value })
    private val smoothCamera = setting("Cinematic Camera", false)

    init {
        onEnable {
            fov = mc.options.fov
            sensi = mc.options.mouseSensitivity

            mc.options.fov = fovChange.value.toDouble()
            if (modifySensitivity.value) mc.options.mouseSensitivity = sensi * sensitivityMultiplier.value.toDouble()
            mc.options.smoothCameraEnabled = smoothCamera.value
        }

        onDisable {
            mc.options.fov = fov
            mc.options.mouseSensitivity = sensi
            mc.options.smoothCameraEnabled = false
        }

        fovChange.listeners.add {
            if (isEnabled) mc.options.fov = fovChange.value.toDouble()
        }
        modifySensitivity.listeners.add {
            if (isEnabled) if (modifySensitivity.value) mc.options.mouseSensitivity = sensi * sensitivityMultiplier.value.toDouble()
            else mc.options.mouseSensitivity = sensi
        }
        sensitivityMultiplier.listeners.add {
            if (isEnabled) mc.options.mouseSensitivity = sensi * sensitivityMultiplier.value.toDouble()
        }
        smoothCamera.listeners.add {
            if (isEnabled) mc.options.smoothCameraEnabled = smoothCamera.value
        }
    }
}