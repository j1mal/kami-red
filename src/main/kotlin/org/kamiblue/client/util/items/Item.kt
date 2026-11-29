package org.kamiblue.client.util.items

import org.kamiblue.client.util.compat.*

import io.netty.buffer.Unpooled
import net.minecraft.block.Block
import net.minecraft.enchantment.EnchantmentHelper
import net.minecraft.enchantment.Enchantments
import net.minecraft.item.*
import net.minecraft.network.PacketByteBuf
import net.minecraft.network.packet.c2s.play.CustomPayloadC2SPacket
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.mixin.extension.attackDamage

val ItemStack.originalName: String get() = item.getItemStackDisplayName(this)

val Item.id get() = Item.getRawId(this)

val Item.block: Block get() = Block.getBlockFromItem(this)

val Item.isWeapon get() = this is SwordItem || this is AxeItem

/** 1.12 had an ItemFood class, 1.16 stores food stats in Item.foodComponent */
typealias ItemFood = Item

val Item.foodValue get() = this.foodComponent?.hunger ?: 0

val Item.saturation get() = foodValue * (this.foodComponent?.saturationModifier ?: 0f) * 2f

val ItemStack.attackDamage
    get() = this.item.baseAttackDamage + EnchantmentHelper.getLevel(Enchantments.SHARPNESS, this).let {
        if (it > 0) it * 0.5f + 0.5f
        else 0.0f
    }

val Item.baseAttackDamage
    get() = when (this) {
        is SwordItem -> this.attackDamage + 4.0f
        is MiningToolItem -> this.attackDamage + 1.0f
        else -> 1.0f
    }

fun SafeClientEvent.itemPayload(item: ItemStack, channelIn: String) {
    val buffer = PacketByteBuf(Unpooled.buffer())
    buffer.writeItemStack(item)
    player.networkHandler.sendPacket(CustomPayloadC2SPacket(net.minecraft.util.Identifier(channelIn), buffer))
}
