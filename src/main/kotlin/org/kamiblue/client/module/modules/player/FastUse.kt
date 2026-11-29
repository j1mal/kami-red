package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.item.Items
import net.minecraft.item.*
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket
import net.minecraft.util.Hand
import net.minecraft.util.math.BlockPos
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener

/**
 * Bowspam code from https://github.com/seppukudevelopment/seppuku/blob/5586365/src/main/java/me/rigamortis/seppuku/impl/module/combat/FastBowModule.java
 */
internal object FastUse : Module(
    name = "FastUse",
    category = Category.PLAYER,
    description = "Use items faster"
) {
    private val delay = setting("Delay", 0, 0..10, 1)
    private val blocks = setting("Blocks", false)
    private val allItems = setting("All Items", false)
    private val expBottles = setting("Exp Bottles", true, { !allItems.value })
    private val endCrystals = setting("End Crystals", true, { !allItems.value })
    private val fireworks = setting("Fireworks", false, { !allItems.value })
    private val bow = setting("Bow", true, { !allItems.value })
    private val chargeSetting = setting("Bow Charge", 3, 0..20, 1, { allItems.value || bow.value })
    private val chargeVariation = setting("Charge Variation", 5, 0..20, 1, { allItems.value || bow.value })

    private var lastUsedHand = Hand.MAIN_HAND
    private var randomVariation = 0
    private var tickCount = 0

    val bowCharge get() = if (isEnabled && (allItems.value || bow.value)) 72000.0 - (chargeSetting.value.toDouble() + chargeVariation.value / 2.0) else null

    init {
        safeListener<TickEvent.ClientTickEvent> {
            if (it.phase != TickEvent.Phase.END || player.isSpectator) return@safeListener

            if ((allItems.value || bow.value) && player.isUsingItem && (player.activeItem.item == Items.BOW) && player.itemUseTime >= getBowCharge()) {
                randomVariation = 0
                connection.sendPacket(PlayerActionC2SPacket(PlayerActionC2SPacket.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, player.horizontalFacing))
                connection.sendPacket(PlayerInteractItemC2SPacket(player.activeHand))
                player.stopUsingItem()
            }

            if (delay.value > 0) {
                if (tickCount <= 0) {
                    tickCount = delay.value
                } else {
                    tickCount--
                    return@safeListener
                }
            }

            if (passItemCheck(player.getStackInHand(lastUsedHand).item)) {
                mc.itemUseCooldown = 0
            }
        }

        listener<PacketEvent.PostSend> {
            if (it.packet is PlayerInteractItemC2SPacket) lastUsedHand = it.packet.hand
            if (it.packet is PlayerInteractBlockC2SPacket) lastUsedHand = it.packet.hand
        }
    }

    private fun getBowCharge(): Int {
        if (randomVariation == 0) {
            randomVariation = if (chargeVariation.value == 0) 0 else (0..chargeVariation.value).random()
        }
        return chargeSetting.value + randomVariation
    }

    private fun passItemCheck(item: Item): Boolean {
        return item != net.minecraft.item.Items.AIR
            && (allItems.value && item !is BlockItem
            || blocks.value && item is BlockItem
            || expBottles.value && item is ExperienceBottleItem
            || endCrystals.value && item is EndCrystalItem
            || fireworks.value && item is net.minecraft.item.FireworkItem)
    }
}