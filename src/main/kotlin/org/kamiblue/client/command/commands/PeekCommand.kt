package org.kamiblue.client.command.commands

import org.kamiblue.client.util.compat.*

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.minecraft.client.util.Window
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen
import net.minecraft.item.BlockItem
import net.minecraft.block.entity.ShulkerBoxBlockEntity
import org.kamiblue.client.command.ClientCommand
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.threads.defaultScope
import org.kamiblue.client.util.threads.onMainThreadSafe
import java.util.*

object PeekCommand : ClientCommand(
    name = "peek",
    alias = arrayOf("shulkerpeek"),
    description = "Look inside the contents of a shulker box without opening it."
) {
    init {
        executeSafe {
            val itemStack = player.inventory.getMainHandStack()
            val item = itemStack.item

            if (item is BlockItem) {
                val nbtTag = itemStack.tag ?: return@executeSafe
                val items = net.minecraft.util.collection.DefaultedList.ofSize(27, net.minecraft.item.ItemStack.EMPTY)
                net.minecraft.inventory.Inventories.readNbt(nbtTag.getCompound("BlockEntityTag"), items)
                val inventory = net.minecraft.inventory.SimpleInventory(*items.toTypedArray())

                val handler = net.minecraft.screen.ShulkerBoxScreenHandler(0, player.inventory, inventory)
                val gui = ShulkerBoxScreen(handler, player.inventory, itemStack.name)

                defaultScope.launch {
                    delay(50L)
                    onMainThreadSafe {
                        mc.openScreen(gui)
                    }
                }
            } else {
                MessageSendHelper.sendErrorMessage("You aren't holding a shulker box.")
            }
        }
    }
}