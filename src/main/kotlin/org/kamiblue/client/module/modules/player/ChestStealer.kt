package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.gui.screen.ingame.EnchantmentScreen
import net.minecraft.client.gui.screen.ingame.MerchantScreen
import net.minecraft.client.gui.screen.ingame.AnvilScreen
import net.minecraft.client.gui.screen.ingame.*
import net.minecraft.text.LiteralText
import org.kamiblue.client.gui.mc.KamiGuiStealButton
import org.kamiblue.client.gui.mc.KamiGuiStoreButton
import net.minecraft.item.Items
import net.minecraft.item.BlockItem
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.items.*
import org.kamiblue.client.util.threads.runSafe
import org.kamiblue.client.util.threads.safeListener

internal object ChestStealer : Module(
    name = "ChestStealer",
    category = Category.PLAYER,
    description = "Automatically steal or store items from containers"
) {
    val mode = setting("Mode", Mode.TOGGLE)
    private val movingMode = setting("Moving Mode", MovingMode.QUICK_MOVE)
    private val ignoreEjectItem = setting("Ignores Eject Item", false, description = "Ignore AutoEject items in InventoryManager")
    private val delay = setting("Delay", 250, 0..1000, 25, description = "Move stack delay in ms")
    private val onlyShulkers = setting("Only Shulkers", false, description = "Only move shulker boxes")

    enum class Mode {
        ALWAYS, TOGGLE, MANUAL
    }

    private enum class MovingMode {
        QUICK_MOVE, PICKUP, THROW
    }

    private enum class ContainerMode(val offset: Int) {
        STEAL(36), STORE(0)
    }

    var stealing = false
    var storing = false
    val timer = TickTimer()

    init {
        safeListener<TickEvent.ClientTickEvent> {
            stealing = if (isContainerOpen() && (stealing || mode.value == Mode.ALWAYS)) {
                stealOrStore(getStealingSlot(), ContainerMode.STEAL)
            } else {
                false
            }

            storing = if (isContainerOpen() && (storing || mode.value == Mode.ALWAYS)) {
                stealOrStore(getStoringSlot(), ContainerMode.STORE)
            } else {
                false
            }
        }
    }

    private fun SafeClientEvent.canSteal(): Boolean {
        return getStealingSlot() != null
    }

    private fun SafeClientEvent.canStore(): Boolean {
        return getStoringSlot() != null
    }

    private fun SafeClientEvent.isContainerOpen(): Boolean {
        return player.currentScreenHandler != null
            && isValidGui()
    }

    fun isValidGui(): Boolean {
        return mc.currentScreen !is EnchantmentScreen
            && mc.currentScreen !is MerchantScreen
            && mc.currentScreen !is AnvilScreen
            && mc.currentScreen !is BeaconScreen
            && mc.currentScreen !is CraftingScreen
            && mc.currentScreen !is CreativeInventoryScreen
            && mc.currentScreen !is InventoryScreen
    }

    @JvmStatic
    fun updateButton(button: ButtonWidget, left: Int, size: Int, top: Int) {
        runSafe {
            if (isEnabled && isContainerOpen()) {
                if (button is KamiGuiStealButton) {
                    val str = if (stealing) {
                        "Stop"
                    } else {
                        "Steal"
                    }

                    button.x = left + size + 2
                    button.y = top + 2
                    button.active = canSteal() and !storing
                    button.visible = true
                    button.message = LiteralText(str)
                } else if (button is KamiGuiStoreButton) {
                    val str = if (storing) {
                        "Stop"
                    } else {
                        "Store"
                    }

                    button.x = left + size + 2
                    button.y = top + 24
                    button.active = canStore() and !stealing
                    button.visible = true
                    button.message = LiteralText(str)
                }
            } else {
                button.visible = false
            }
        }
    }

    private fun SafeClientEvent.stealOrStore(slot: Int?, containerMode: ContainerMode): Boolean {
        if (slot == null) return false

        val size = getContainerSlotSize()
        val rangeStart = if (containerMode == ContainerMode.STEAL) size else 0
        val slotTo = player.currentScreenHandler.getSlots(rangeStart until size + containerMode.offset).firstEmpty()
            ?: return false
        val windowID = player.currentScreenHandler.syncId

        if (timer.tick(delay.value.toLong())) {
            when (movingMode.value) {
                MovingMode.QUICK_MOVE -> quickMoveSlot(windowID, slot)
                MovingMode.PICKUP -> moveToSlot(windowID, slot, slotTo.id)
                MovingMode.THROW -> throwAllInSlot(windowID, slot)
            }
        }

        return true
    }

    private fun SafeClientEvent.getStealingSlot(): Int? {
        val container = player.currentScreenHandler.inventory

        for (slot in 0 until getContainerSlotSize()) {
            val item = container[slot].item
            if (item == Items.AIR) continue
            if (ignoreEjectItem.value && InventoryManager.ejectList.contains(item.registryName.toString())) continue
            if (!onlyShulkers.value || item is BlockItem) {
                return slot
            }
        }

        return null
    }

    private fun SafeClientEvent.getStoringSlot(): Int? {
        val container = player.currentScreenHandler.inventory
        val size = getContainerSlotSize()

        for (slot in size until size + 36) {
            val item = container[slot].item
            if (item == Items.AIR) continue
            if (!onlyShulkers.value || item is BlockItem) {
                return slot
            }
        }

        return null
    }

    private fun SafeClientEvent.getContainerSlotSize(): Int {
        if (mc.currentScreen !is HandledScreen<*>) return 0
        return player.currentScreenHandler.slots.size - 36
    }
}
