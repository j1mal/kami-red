package org.kamiblue.client.module.modules.combat

import org.kamiblue.client.util.compat.*

import net.minecraft.item.Items
import net.minecraft.util.Hand
import net.minecraft.util.hit.HitResult.Type
import org.kamiblue.client.event.events.InputEvent
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.items.firstItem
import org.kamiblue.client.util.items.hotbarSlots
import org.kamiblue.client.util.items.swapToSlot
import org.kamiblue.client.util.text.MessageSendHelper.sendChatMessage
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.client.util.input.Mouse

internal object MidClickPearl : Module(
    name = "MidClickPearl",
    category = Category.COMBAT,
    description = "Throws a pearl automatically when you middle click in air"
) {
    private var prevSlot = -1
    private var startTime = -1L

    init {
        safeListener<InputEvent.MouseInputEvent> {
            val objectMouseOver = mc.crosshairTarget ?: return@safeListener
            if (objectMouseOver.type == Type.BLOCK) return@safeListener

            if (startTime == -1L && Mouse.getEventButton() == 2 && Mouse.getEventButtonState()) {
                val pearlSlot = player.hotbarSlots.firstItem(Items.ENDER_PEARL)

                if (pearlSlot != null) {
                    prevSlot = player.inventory.selectedSlot
                    swapToSlot(pearlSlot)
                    startTime = 0L
                } else {
                    sendChatMessage("No Ender Pearl was found in hotbar!")
                    startTime = System.currentTimeMillis() + 1000L
                }
            }
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (startTime == 0L && player.getAttackCooldownProgress(0f) >= 1f) {
                playerController.interactItem(player, world, Hand.MAIN_HAND)
                startTime = System.currentTimeMillis()
            } else if (startTime > 0L) {
                if (prevSlot != -1) {
                    swapToSlot(prevSlot)
                    prevSlot = -1
                }
                if (System.currentTimeMillis() - startTime > 2000L) startTime = -1L
            }
        }
    }
}