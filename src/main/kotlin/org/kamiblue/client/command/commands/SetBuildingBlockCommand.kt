package org.kamiblue.client.command.commands

import org.kamiblue.client.util.compat.*

import net.minecraft.block.AirBlock
import org.kamiblue.client.command.ClientCommand
import org.kamiblue.client.module.modules.player.InventoryManager
import org.kamiblue.client.util.items.block
import org.kamiblue.client.util.items.id
import org.kamiblue.client.util.text.MessageSendHelper

// TODO: Remove once GUI has Block settings
object SetBuildingBlockCommand : ClientCommand(
    name = "setbuildingblock",
    description = "Set the default building block"
) {
    init {
        executeSafe {
            val heldItem = player.inventory.getMainHandStack()
            when {
                heldItem.isEmpty -> {
                    InventoryManager.buildingBlockID = 0
                    MessageSendHelper.sendChatMessage("Building block has been reset")
                }
                heldItem.item.block !is AirBlock -> {
                    InventoryManager.buildingBlockID = heldItem.item.id
                    MessageSendHelper.sendChatMessage("Building block has been set to ${heldItem.name.string}")
                }
                else -> {
                    MessageSendHelper.sendChatMessage("You are not holding a valid block")
                }
            }
        }
    }
}