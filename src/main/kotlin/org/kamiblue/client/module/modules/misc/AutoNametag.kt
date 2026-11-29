package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.Entity
import net.minecraft.entity.boss.WitherEntity
import net.minecraft.entity.mob.HostileEntity
import net.minecraft.entity.passive.AnimalEntity
import net.minecraft.item.BlockItem
import net.minecraft.item.NameTagItem
import net.minecraft.item.ItemStack
import net.minecraft.util.Hand
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.threads.safeListener

internal object AutoNametag : Module(
    name = "AutoNametag",
    description = "Automatically nametags entities",
    category = Category.MISC
) {
    private val modeSetting = setting("Mode", Mode.ANY)
    private val range = setting("Range", 3.5f, 2.0f..8.0f, 0.5f)
    private val debug = setting("Debug", false)

    private enum class Mode {
        WITHER, ANY
    }

    private var currentName = ""
    private var currentSlot = -1

    init {
        safeListener<TickEvent.ClientTickEvent> {
            findNameTags()
            useNameTag()
        }
    }

    private fun SafeClientEvent.useNameTag() {
        val originalSlot = player.inventory.selectedSlot
        for (entity in world.entities) {
            when (modeSetting.value) {
                Mode.WITHER -> {
                    if (entity is WitherEntity
                        && entity.displayName.string != currentName
                        && player.distanceTo(entity) <= range.value
                    ) {
                        nametagEntity(entity)
                    }
                }
                Mode.ANY -> {
                    if ((entity is HostileEntity || entity is AnimalEntity)
                        && entity.displayName.string != currentName
                        && player.distanceTo(entity) <= range.value
                    ) {
                        nametagEntity(entity)
                    }
                }
            }
        }
        player.inventory.selectedSlot = originalSlot
    }

    private fun SafeClientEvent.nametagEntity(entity: Entity) {
        if (debug.value) MessageSendHelper.sendChatMessage("Found unnamed " + entity.displayName.string)

        if (currentSlot == -1 || !isNametag(currentSlot)) {
            MessageSendHelper.sendErrorMessage("$chatName Error: No nametags in hotbar")
            disable()
            return
        }

        player.inventory.selectedSlot = currentSlot
        playerController.interactEntity(player, entity, Hand.MAIN_HAND)
    }

    private fun SafeClientEvent.findNameTags() {
        for (i in 0..8) {
            val stack = player.inventory.getStack(i)
            if (stack == ItemStack.EMPTY || stack.item is BlockItem) continue

            if (isNametag(i)) {
                currentName = stack.name.string
                currentSlot = i
            }
        }
    }

    /* In case they run out of nametags, check again */
    private fun SafeClientEvent.isNametag(i: Int): Boolean {
        val stack = player.inventory.getStack(i)
        val tag = stack.item
        return tag is NameTagItem && stack.name.string != "Name Tag"
    }
}