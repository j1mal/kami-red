package org.kamiblue.client.util.combat

import org.kamiblue.client.util.compat.*

import net.minecraft.enchantment.Enchantment
import net.minecraft.enchantment.EnchantmentHelper
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.entity.mob.HostileEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.entity.effect.StatusEffects
import net.minecraft.item.AxeItem
import net.minecraft.item.SwordItem
import net.minecraft.item.MiningToolItem
import net.minecraft.entity.DamageUtil
import net.minecraft.entity.damage.DamageSource
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.KamiEventBus
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.ConnectionEvent
import org.kamiblue.client.util.items.attackDamage
import org.kamiblue.client.util.items.filterByStack
import org.kamiblue.client.util.items.hotbarSlots
import org.kamiblue.client.util.items.swapToSlot
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener
import java.util.*
import kotlin.math.max
import kotlin.math.round

object CombatUtils {
    private val cachedArmorValues = WeakHashMap<LivingEntity, Pair<Float, Float>>()

    fun SafeClientEvent.calcDamageFromPlayer(entity: PlayerEntity, assumeCritical: Boolean = false): Float {
        val itemStack = entity.mainHandStack
        var damage = itemStack.attackDamage
        if (assumeCritical) damage *= 1.5f

        return calcDamage(player, damage)
    }

    fun SafeClientEvent.calcDamageFromMob(entity: HostileEntity): Float {
        var damage = entity.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE).toFloat()
        damage += EnchantmentHelper.getAttackDamage(entity.mainHandStack, entity.group)

        return calcDamage(player, damage)
    }

    fun calcDamage(entity: LivingEntity, damageIn: Float = 100f, source: DamageSource = DamageSource.GENERIC, roundDamage: Boolean = false): Float {
        if (entity is PlayerEntity && entity.isCreative) return 0.0f // Return 0 directly if entity is a player and in creative mode

        val pair = cachedArmorValues[entity] ?: return 0.0f
        var damage = DamageUtil.getDamageLeft(damageIn, pair.first, pair.second)

        if (source != DamageSource.OUT_OF_WORLD) {
            entity.getStatusEffect(StatusEffects.RESISTANCE)?.let {
                damage *= max(1.0f - (it.amplifier + 1) * 0.2f, 0.0f)
            }
        }

        damage *= getProtectionModifier(entity, source)

        return if (roundDamage) round(damage) else damage
    }

    private fun getProtectionModifier(entity: LivingEntity, damageSource: DamageSource): Float {
        val modifier = EnchantmentHelper.getProtectionAmount(entity.armorItems, damageSource).coerceIn(0, 20)
        return 1.0f - modifier / 25.0f
    }

    fun SafeClientEvent.equipBestWeapon(preferWeapon: PreferWeapon = PreferWeapon.NONE, allowTool: Boolean = false) {
        player.hotbarSlots.filterByStack {
            val item = it.item
            item is SwordItem || item is AxeItem || allowTool && item is MiningToolItem
        }.maxByOrNull {
            val itemStack = it.stack
            val item = itemStack.item
            val damage = itemStack.attackDamage

            when {
                preferWeapon == PreferWeapon.SWORD && item is SwordItem -> damage * 10.0f
                preferWeapon == PreferWeapon.AXE && item is AxeItem -> damage * 10.0f
                else -> damage
            }
        }?.let {
            swapToSlot(it)
        }
    }

    val LivingEntity.scaledHealth: Float
        get() = this.health + this.absorptionAmount * (this.health / this.maxHealth)

    init {
        safeListener<TickEvent.ClientTickEvent> {
            for (entity in world.entities) {
                if (entity !is LivingEntity) continue
                val armorValue = entity.armor.toFloat()
                val toughness = entity.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS).toFloat()

                cachedArmorValues[entity] = armorValue to toughness
            }
        }

        listener<ConnectionEvent.Disconnect> {
            cachedArmorValues.clear()
        }

        KamiEventBus.subscribe(this)
    }

    enum class PreferWeapon {
        SWORD, AXE, NONE
    }
}