package org.kamiblue.client.module.modules.player

import org.kamiblue.client.util.compat.*

import net.minecraft.client.option.KeyBinding
import net.minecraft.item.Items
import net.minecraft.entity.effect.StatusEffects
import net.minecraft.screen.slot.Slot
import net.minecraft.item.*
import net.minecraft.util.Hand
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.process.PauseProcess.pauseBaritone
import org.kamiblue.client.process.PauseProcess.unpauseBaritone
import org.kamiblue.client.util.*
import org.kamiblue.client.util.combat.CombatUtils.scaledHealth
import org.kamiblue.client.util.items.*
import org.kamiblue.client.util.threads.runSafe
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.commons.extension.next
import java.util.function.BiPredicate

internal object AutoEat : Module(
    name = "AutoEat",
    description = "Automatically eat when hungry",
    category = Category.PLAYER
) {
    private val belowHunger by setting("Below Hunger", 15, 1..20, 1)
    private val belowHealth by setting("Below Health", 10, 1..20, 1, description = "When to eat a golden apple")
    private val eGapOnFire by setting("Fire Prot", false, description = "Eats an enchanted golden apple whilst on fire")
    private val eatBadFood by setting("Eat Bad Food", false)
    private val pauseBaritone by setting("Pause Baritone", true)

    private var lastSlot = -1
    private var eating = false

    enum class PreferredFood : BiPredicate<ItemStack, ItemFood> {
        GAP {
            override fun test(itemStack: ItemStack, item: ItemFood): Boolean {
                return item == Items.GOLDEN_APPLE && itemStack.damage == 0
            }
        },
        EGAP {
            override fun test(itemStack: ItemStack, item: ItemFood): Boolean {
                return item == Items.GOLDEN_APPLE && itemStack.damage == 1
            }
        },
        NORMAL {
            override fun test(itemStack: ItemStack, item: ItemFood): Boolean {
                return item != Items.GOLDEN_APPLE
            }
        }
    }

    override fun isActive(): Boolean {
        return isEnabled && eating
    }

    init {
        onDisable {
            stopEating()
            swapBack()
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (it.phase != TickEvent.Phase.START) return@safeListener

            if (!player.isAlive) {
                if (eating) stopEating()
                return@safeListener
            }

            val preferredFood = when {
                needFireProtect() -> PreferredFood.EGAP
                player.scaledHealth < belowHealth -> PreferredFood.GAP
                else -> PreferredFood.NORMAL
            }

            val hand = when {
                !shouldEat(preferredFood) -> {
                    null // Null = stop eating
                }
                isValidAndPreferred(player.offHandStack, preferredFood) -> {
                    Hand.OFF_HAND
                }
                isValidAndPreferred(player.mainHandStack, preferredFood) -> {
                    Hand.MAIN_HAND
                }
                swapToFood(preferredFood) -> { // If we found valid food and moved
                    // Set eating and pause then wait until next tick
                    startEating()
                    return@safeListener
                }
                // If there isn't valid food in inventory or directly valid food in hand, do recursive check on items in hand
                isValidAndPreferredRecursive(player.offHandStack, preferredFood) -> {
                    Hand.OFF_HAND
                }
                isValidAndPreferredRecursive(player.mainHandStack, preferredFood) -> {
                    Hand.MAIN_HAND
                }
                else -> {
                    null // If we can't find any valid food then stop eating
                }
            }

            eatOrStop(hand)
        }
    }

    private fun SafeClientEvent.needFireProtect() =
        eGapOnFire
            && player.isOnFire
            && !player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)
            && player.allSlots.firstItem(Items.GOLDEN_APPLE) { it.damage == 1 } != null

    private fun SafeClientEvent.shouldEat(preferredFood: PreferredFood) =
        player.hungerManager.foodLevel < belowHunger
            || preferredFood != PreferredFood.NORMAL

    private fun SafeClientEvent.eatOrStop(hand: Hand?) {
        if (hand != null) {
            eat(hand)
        } else {
            // Stop eating first and swap back in the next tick
            if (eating) {
                stopEating()
            } else {
                swapBack()
            }
        }
    }

    private fun SafeClientEvent.eat(hand: Hand) {
        if (!eating || !player.isUsingItem || player.activeHand != hand) {
            KeyBinding.setKeyPressed(mc.options.keyUse.boundKey, true)

            // Vanilla MinecraftClient prioritize offhand so we need to force it using the specific hand
            playerController.interactItem(player, world, hand)
        }

        startEating()
    }

    private fun startEating() {
        if (pauseBaritone) pauseBaritone()
        eating = true
    }

    private fun stopEating() {
        unpauseBaritone()

        runSafe {
            KeyBinding.setKeyPressed(mc.options.keyUse.boundKey, false)
        }

        eating = false
    }

    private fun swapBack() {
        val slot = lastSlot
        if (slot == -1) return

        lastSlot = -1
        runSafe {
            swapToSlot(slot)
        }
    }

    /**
     * @return `true` if food found and moved
     */
    private fun SafeClientEvent.swapToFood(preferredFood: PreferredFood): Boolean {
        lastSlot = player.inventory.selectedSlot
        val slotToSwitchTo = getFoodSlot(preferredFood, player.hotbarSlots)?.let {
            swapToSlot(it as HotbarSlot)
            true
        } ?: false

        return if (slotToSwitchTo) {
            true
        } else {
            lastSlot = -1
            moveFoodToHotbar(preferredFood)
        }
    }

    /**
     * @return `true` if food found and moved
     */
    private fun SafeClientEvent.moveFoodToHotbar(preferredFood: PreferredFood): Boolean {
        val slotFrom = getFoodSlot(preferredFood, player.storageSlots) ?: return false

        moveToHotbar(slotFrom) {
            val item = it.item
            item !is MiningToolItem && item !is BlockItem
        }

        return true
    }

    private fun SafeClientEvent.getFoodSlot(preferredFood: PreferredFood, inventory: List<Slot>, attempts: Int = 3): Slot? {
        return inventory.firstItem<Item, Slot> {
            isValidAndPreferred(it, preferredFood)
        } ?: if (attempts > 1) {
            getFoodSlot(preferredFood.next(), inventory, attempts - 1)
        } else {
            null
        }
    }

    private fun SafeClientEvent.isValidAndPreferredRecursive(itemStack: ItemStack, preferredFood: PreferredFood): Boolean {
        val item = itemStack.item

        return item.isFood
            && isValid(itemStack, item)
            && isPreferredRecursive(itemStack, item, preferredFood)
    }

    private fun SafeClientEvent.isPreferredRecursive(itemStack: ItemStack, item: ItemFood, preferredFood: PreferredFood, attempts: Int = 3): Boolean {
        return preferredFood.test(itemStack, item)
            || isPreferredRecursive(itemStack, item, preferredFood.next(), attempts - 1)
    }

    private fun SafeClientEvent.isValidAndPreferred(itemStack: ItemStack, preferredFood: PreferredFood): Boolean {
        val item = itemStack.item

        return item.isFood
            && isValid(itemStack, item)
            && preferredFood.test(itemStack, item)
    }

    private fun SafeClientEvent.isValid(itemStack: ItemStack, item: ItemFood): Boolean {
        return item != Items.CHORUS_FRUIT
            && (eatBadFood || !isBadFood(itemStack, item))
            && player.canConsume(item == Items.GOLDEN_APPLE)
    }

    private fun isBadFood(itemStack: ItemStack, item: ItemFood) =
        item == Items.ROTTEN_FLESH
            || item == Items.SPIDER_EYE
            || item == Items.POISONOUS_POTATO
            || item == Items.PUFFERFISH
}