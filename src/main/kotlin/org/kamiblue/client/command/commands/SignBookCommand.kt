package org.kamiblue.client.command.commands

import org.kamiblue.client.util.compat.*

import net.minecraft.item.WritableBookItem
import net.minecraft.nbt.NbtList
import net.minecraft.nbt.NbtString
import org.kamiblue.client.command.ClientCommand
import org.kamiblue.client.util.items.itemPayload
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.text.MessageSendHelper.sendChatMessage
import org.kamiblue.client.util.text.formatValue
import org.kamiblue.commons.extension.max

object SignBookCommand : ClientCommand(
    name = "signbook",
    alias = arrayOf("sign"),
    description = "Colored book names. &f#n&7 for a new line and &f&&7 for color codes"
) {
    init {
        greedy("title") { titleArg ->
            executeSafe {
                val item = player.inventory.getMainHandStack()

                if (item.item is WritableBookItem) {
                    val title = titleArg.value
                        .replace("&", "\u00A7")
                        .replace("#n", "\n")
                        .replace("null", "")
                        .max(31)

                    val pages = NbtList()
                    val bookData = item.tag // have to save this
                    pages.add(NbtString.of(""))

                    if (item.hasTag()) {
                        bookData?.let { item.tag = it }
                        item.tag!!.put("title", NbtString.of(title))
                        item.tag!!.put("author", NbtString.of(player.entityName))
                    } else {
                        item.putSubTag("pages", pages)
                        item.putSubTag("title", NbtString.of(title))
                        item.putSubTag("author", NbtString.of(player.entityName))
                    }

                    connection.sendPacket(net.minecraft.network.packet.c2s.play.BookUpdateC2SPacket(item, true, player.inventory.selectedSlot))
                    sendChatMessage("Signed book with title: ${formatValue(title)}")
                } else {
                    MessageSendHelper.sendErrorMessage("You're not holding a writable book!")
                }
            }
        }
    }
}
