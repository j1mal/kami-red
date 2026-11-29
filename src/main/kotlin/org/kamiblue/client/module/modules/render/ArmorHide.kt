package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.LivingEntity
import net.minecraft.entity.decoration.ArmorStandEntity
import net.minecraft.entity.mob.HostileEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.entity.EquipmentSlot
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module

internal object ArmorHide : Module(
    name = "ArmorHide",
    category = Category.RENDER,
    description = "Hides the armor on selected entities",
    showOnArray = false
) {
    private val player by setting("Players", false)
    private val armorStands by setting("Armour Stands", true)
    private val mobs by setting("Mobs", true)
    private val helmet by setting("Helmet", false)
    private val chestplate by setting("Chestplate", false)
    private val leggings by setting("Leggings", false)
    private val boots by setting("Boots", false)

    @JvmStatic
    fun shouldHide(slotIn: EquipmentSlot, entity: LivingEntity): Boolean {
        return when (entity) {
            is PlayerEntity -> player && shouldHidePiece(slotIn)
            is ArmorStandEntity -> armorStands && shouldHidePiece(slotIn)
            is HostileEntity -> mobs && shouldHidePiece(slotIn)
            else -> false
        }
    }

    private fun shouldHidePiece(slotIn: EquipmentSlot): Boolean {
        return helmet && slotIn == EquipmentSlot.HEAD
            || chestplate && slotIn == EquipmentSlot.CHEST
            || leggings && slotIn == EquipmentSlot.LEGS
            || boots && slotIn == EquipmentSlot.FEET
    }
}