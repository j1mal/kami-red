package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.item.WrittenBookItem
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.event.listener.listener

/**
 * @author IronException
 * Used with permission from ForgeHax
 * https://github.com/fr1kin/ForgeHax/blob/bb522f8/src/main/java/com/matt/forgehax/mods/AntiBookKick.java
 * Permission (and ForgeHax is MIT licensed):
 * https://discordapp.com/channels/573954110454366214/634010802403409931/693919755647844352
 */
internal object AntiBookKick : Module(
    name = "AntiBookKick",
    category = Category.MISC,
    description = "Prevents being kicked by clicking on books",
    showOnArray = false
) {
    init {
        listener<PacketEvent.PostSend> {
            if (it.packet !is ClickSlotC2SPacket) return@listener
            if (it.packet.stack.item !is WrittenBookItem) return@listener

            it.cancel()
            MessageSendHelper.sendWarningMessage(chatName
                + " Don't click the book \""
                + it.packet.stack.name.string
                + "\", shift click it instead!")
            mc.player!!.currentScreenHandler.onSlotClick(it.packet.slot, it.packet.button, it.packet.actionType, mc.player)
        }
    }
}