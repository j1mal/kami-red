package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import com.mojang.authlib.GameProfile
import kotlinx.coroutines.runBlocking
import net.minecraft.client.network.OtherClientPlayerEntity
import net.minecraft.client.gui.screen.DeathScreen
import net.minecraft.enchantment.Enchantment
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.enchantment.Enchantments
import net.minecraft.item.Items
import net.minecraft.entity.effect.StatusEffects
import net.minecraft.item.ItemStack
import net.minecraft.entity.effect.StatusEffectInstance
import org.kamiblue.client.command.CommandManager
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.ConnectionEvent
import org.kamiblue.client.event.events.GuiEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.text.formatValue
import org.kamiblue.client.util.threads.onMainThread
import org.kamiblue.client.util.threads.onMainThreadSafe
import org.kamiblue.client.util.threads.runSafeR
import org.kamiblue.event.listener.listener
import java.util.*

internal object FakePlayer : Module(
    name = "FakePlayer",
    description = "Spawns a client sided fake player",
    category = Category.MISC
) {
    private val copyInventory by setting("Copy Inventory", true)
    private val copyPotions by setting("Copy Potions", true)
    private val maxArmor by setting("Max Armor", false)
    private val gappleEffects by setting("Gapple Effects", false)
    val playerName by setting("Player Name", "Player")

    private const val ENTITY_ID = -696969420
    private var fakePlayer: OtherClientPlayerEntity? = null

    init {
        onEnable {
            runSafeR {
                if (playerName == "Player") {
                    MessageSendHelper.sendChatMessage("You can use ${formatValue("${CommandManager.prefix}set FakePlayer PlayerName <name>")} to set a custom name")
                }
                spawnFakePlayer()
            } ?: disable()
        }

        onDisable {
            runBlocking {
                onMainThreadSafe {
                    fakePlayer?.remove()
                    world.removeEntity(ENTITY_ID)
                    fakePlayer = null
                }
            }
        }

        listener<ConnectionEvent.Disconnect> {
            disable()
        }

        listener<GuiEvent.Displayed> {
            if (it.screen is DeathScreen) disable()
        }
    }

    private fun SafeClientEvent.spawnFakePlayer() {
        fakePlayer = OtherClientPlayerEntity(world, GameProfile(UUID.randomUUID(), playerName)).apply {
            copyPositionAndRotation(player)
            headYaw = player.headYaw

            if (copyInventory) inventory.clone(player.inventory)
            if (copyPotions) copyPotions(player)
            if (maxArmor) addMaxArmor()
            if (gappleEffects) addGappleEffects()
        }.also {
            runBlocking {
                onMainThread {
                    world.addEntity(ENTITY_ID, it)
                }
            }
        }
    }

    private fun PlayerEntity.copyPotions(otherPlayer: PlayerEntity) {
        for (potionEffect in otherPlayer.statusEffects) {
            addPotionEffectForce(StatusEffectInstance(potionEffect.effectType, Int.MAX_VALUE, potionEffect.amplifier))
        }
    }

    private fun PlayerEntity.addMaxArmor() {
        inventory.armor[3] = ItemStack(Items.DIAMOND_HELMET).apply {
            addMaxEnchantment(Enchantments.PROTECTION)
            addMaxEnchantment(Enchantments.UNBREAKING)
            addMaxEnchantment(Enchantments.RESPIRATION)
            addMaxEnchantment(Enchantments.AQUA_AFFINITY)
            addMaxEnchantment(Enchantments.MENDING)
        }

        inventory.armor[2] = ItemStack(Items.DIAMOND_CHESTPLATE).apply {
            addMaxEnchantment(Enchantments.PROTECTION)
            addMaxEnchantment(Enchantments.UNBREAKING)
            addMaxEnchantment(Enchantments.MENDING)
        }

        inventory.armor[1] = ItemStack(Items.DIAMOND_LEGGINGS).apply {
            addMaxEnchantment(Enchantments.BLAST_PROTECTION)
            addMaxEnchantment(Enchantments.UNBREAKING)
            addMaxEnchantment(Enchantments.MENDING)
        }

        inventory.armor[0] = ItemStack(Items.DIAMOND_BOOTS).apply {
            addMaxEnchantment(Enchantments.PROTECTION)
            addMaxEnchantment(Enchantments.FEATHER_FALLING)
            addMaxEnchantment(Enchantments.DEPTH_STRIDER)
            addMaxEnchantment(Enchantments.UNBREAKING)
            addMaxEnchantment(Enchantments.MENDING)
        }
    }

    private fun ItemStack.addMaxEnchantment(enchantment: Enchantment) {
        addEnchantment(enchantment, enchantment.maxLevel)
    }

    private fun PlayerEntity.addGappleEffects() {
        addPotionEffectForce(StatusEffectInstance(StatusEffects.REGENERATION, Int.MAX_VALUE, 1))
        addPotionEffectForce(StatusEffectInstance(StatusEffects.ABSORPTION, Int.MAX_VALUE, 3))
        addPotionEffectForce(StatusEffectInstance(StatusEffects.RESISTANCE, Int.MAX_VALUE, 0))
        addPotionEffectForce(StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, Int.MAX_VALUE, 0))
    }

    private fun PlayerEntity.addPotionEffectForce(potionEffect: StatusEffectInstance) {
        addStatusEffect(potionEffect)
        potionEffect.effectType.onApplied(this, this.attributes, potionEffect.amplifier)
    }
}