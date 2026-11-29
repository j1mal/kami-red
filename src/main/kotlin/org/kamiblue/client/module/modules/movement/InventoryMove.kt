package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.screen.ChatScreen
import net.minecraft.client.gui.screen.ingame.AnvilScreen
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.screen.ingame.SignEditScreen
import net.minecraft.client.input.KeyboardInput
import org.kamiblue.client.event.events.InputUpdateEvent
import org.kamiblue.client.KamiMod
import org.kamiblue.client.gui.AbstractKamiGui
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.client.util.input.Keyboard

internal object InventoryMove : Module(
    name = "InventoryMove",
    description = "Allows you to walk around with GUIs opened",
    category = Category.MOVEMENT
) {
    private val rotateSpeed by setting("Rotate Speed", 5, 0..20, 1)
    val sneak by setting("Sneak", false)

    private var hasSent = false

    init {
        safeListener<InputUpdateEvent>(9999) {
            if (it.input !is KeyboardInput || isInvalidGui(mc.currentScreen)) return@safeListener

            if (Keyboard.isPressed(Keyboard.KEY_LEFT)) {
                player.yaw = player.yaw - rotateSpeed
            }
            if (Keyboard.isPressed(Keyboard.KEY_RIGHT)) {
                player.yaw = player.yaw + rotateSpeed
            }

            // pitch can not exceed 90 degrees nor -90 degrees, otherwise AAC servers will flag this and kick you.
            if (Keyboard.isPressed(Keyboard.KEY_UP)) {
                player.pitch = (player.pitch - rotateSpeed).coerceAtLeast(-90.0f)
            }
            if (Keyboard.isPressed(Keyboard.KEY_DOWN)) {
                player.pitch = (player.pitch + rotateSpeed).coerceAtMost(90.0f)
            }

            it.input.movementSideways = 0.0f
            it.input.movementForward = 0.0f

            try {
                if (Keyboard.isPressed(mc.options.keyForward.boundKey.code)) {
                    ++it.input.movementForward
                    it.input.pressingForward = true
                } else {
                    it.input.pressingForward = false
                }

                if (Keyboard.isPressed(mc.options.keyBack.boundKey.code)) {
                    --it.input.movementForward
                    it.input.pressingBack = true
                } else {
                    it.input.pressingBack = false
                }

                if (Keyboard.isPressed(mc.options.keyLeft.boundKey.code)) {
                    ++it.input.movementSideways
                    it.input.pressingLeft = true
                } else {
                    it.input.pressingLeft = false
                }

                if (Keyboard.isPressed(mc.options.keyRight.boundKey.code)) {
                    --it.input.movementSideways
                    it.input.pressingRight = true
                } else {
                    it.input.pressingRight = false
                }

                if (Keyboard.isPressed(mc.options.keyJump.boundKey.code)) {
                    it.input.jump = true
                }

                if (Keyboard.isPressed(mc.options.keySneak.boundKey.code) && sneak) {
                    it.input.sneak = true
                }
            } catch (e: IndexOutOfBoundsException) {
                if (!hasSent) {
                    KamiMod.LOG.error("$chatName Error: Key is bound to a mouse button!", e)
                    hasSent = true
                }
            }
        }
    }

    private fun isInvalidGui(guiScreen: Screen?) = guiScreen == null
        || guiScreen is ChatScreen
        || guiScreen is SignEditScreen
        || guiScreen is AnvilScreen
        || guiScreen.let { it is AbstractKamiGui<*, *> && it.searching }
}