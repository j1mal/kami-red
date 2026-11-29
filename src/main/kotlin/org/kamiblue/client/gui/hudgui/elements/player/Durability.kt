package org.kamiblue.client.gui.hudgui.elements.player

import org.kamiblue.client.util.compat.*

import net.minecraft.util.Hand
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.gui.hudgui.LabelHud
import org.kamiblue.commons.utils.MathUtils

internal object Durability : LabelHud(
    name = "Durability",
    category = Category.PLAYER,
    description = "Durability of holding items"
) {

    private val showItemName = setting("Show Item Name", true)
    private val showOffhand = setting("Show Offhand", false)
    private val showPercentage = setting("Show Percentage", true)

    override fun SafeClientEvent.updateText() {
        if (player.mainHandStack.isDamageable) {
            if (showOffhand.value) displayText.add("MainHand:", secondaryColor)
            addDurabilityText(Hand.MAIN_HAND)
        }

        if (showOffhand.value && player.offHandStack.isDamageable) {
            displayText.add("OffHand:", secondaryColor)
            addDurabilityText(Hand.OFF_HAND)
        }
    }

    private fun SafeClientEvent.addDurabilityText(hand: Hand) {
        val itemStack = player.getStackInHand(hand)
        if (showItemName.value) displayText.add(itemStack.name.string, primaryColor)

        val durability = itemStack.maxDamage - itemStack.damage
        val text = if (showPercentage.value) {
            "${MathUtils.round((durability / itemStack.maxDamage.toFloat()) * 100.0f, 1)}%"
        } else {
            "$durability/${itemStack.maxDamage}"
        }

        displayText.addLine(text, primaryColor)
    }

}