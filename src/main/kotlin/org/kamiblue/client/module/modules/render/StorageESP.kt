package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*
import org.kamiblue.client.util.world.getSelectedBox

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import net.minecraft.entity.Entity
import net.minecraft.entity.*
import net.minecraft.entity.decoration.*
import net.minecraft.entity.vehicle.*
import net.minecraft.item.BlockItem
import net.minecraft.block.entity.*
import net.minecraft.util.math.Box
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.RenderWorldEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.color.DyeColors
import org.kamiblue.client.util.color.HueCycler
import org.kamiblue.client.util.graphics.ESPRenderer
import org.kamiblue.client.util.graphics.GeometryMasks
import org.kamiblue.client.util.threads.safeAsyncListener
import org.kamiblue.event.listener.listener

internal object StorageESP : Module(
    name = "StorageESP",
    description = "Draws an ESP on top of storage units",
    category = Category.RENDER
) {
    private val page by setting("Page", Page.TYPE)

    /* Type settings */
    private val chest by setting("Chest", true, { page == Page.TYPE })
    private val shulker by setting("Shulker", true, { page == Page.TYPE })
    private val enderChest by setting("Ender Chest", true, { page == Page.TYPE })
    private val frame by setting("Item Frame", true, { page == Page.TYPE })
    private val withShulkerOnly by setting("With Shulker Only", true, { page == Page.TYPE && frame })
    private val furnace by setting("Furnace", false, { page == Page.TYPE })
    private val dispenser by setting("Dispenser", false, { page == Page.TYPE })
    private val hopper by setting("Hopper", false, { page == Page.TYPE })
    private val cart by setting("Minecart", false, { page == Page.TYPE })

    /* Color settings */
    private val colorChest by setting("Chest Color", DyeColors.ORANGE, { page == Page.COLOR })
    private val colorDispenser by setting("Dispenser Color", DyeColors.LIGHT_GRAY, { page == Page.COLOR })
    private val colorShulker by setting("Shulker Color", DyeColors.MAGENTA, { page == Page.COLOR })
    private val colorEnderChest by setting("Ender Chest Color", DyeColors.PURPLE, { page == Page.COLOR })
    private val colorFurnace by setting("Furnace Color", DyeColors.LIGHT_GRAY, { page == Page.COLOR })
    private val colorHopper by setting("Hopper Color", DyeColors.GRAY, { page == Page.COLOR })
    private val colorCart by setting("Cart Color", DyeColors.GREEN, { page == Page.COLOR })
    private val colorFrame by setting("Frame Color", DyeColors.ORANGE, { page == Page.COLOR })

    /* EntityRenderer settings */
    private val filled by setting("Filled", true, { page == Page.RENDER })
    private val outline by setting("Outline", true, { page == Page.RENDER })
    private val tracer by setting("Tracer", true, { page == Page.RENDER })
    private val aFilled by setting("Filled Alpha", 31, 0..255, 1, { page == Page.RENDER && filled })
    private val aOutline by setting("Outline Alpha", 127, 0..255, 1, { page == Page.RENDER && outline })
    private val aTracer by setting("Tracer Alpha", 200, 0..255, 1, { page == Page.RENDER && tracer })
    private val thickness by setting("Line Thickness", 2.0f, 0.25f..5.0f, 0.25f, { page == Page.RENDER })

    private enum class Page {
        TYPE, COLOR, RENDER
    }

    override fun getHudInfo(): String {
        return renderer.size.toString()
    }

    private var cycler = HueCycler(600)
    private val renderer = ESPRenderer()

    init {
        listener<RenderWorldEvent> {
            renderer.render(false)
        }

        safeAsyncListener<TickEvent.ClientTickEvent> {
            if (it.phase != TickEvent.Phase.START) return@safeAsyncListener

            cycler++
            val cached = ArrayList<Triple<Box, ColorHolder, Int>>()

            coroutineScope {
                launch(Dispatchers.Default) {
                    updateRenderer()
                }
                launch(Dispatchers.Default) {
                    updateTileEntities(cached)
                }
                launch(Dispatchers.Default) {
                    updateEntities(cached)
                }
            }

            renderer.replaceAll(cached)
        }
    }

    private fun updateRenderer() {
        renderer.aFilled = if (filled) aFilled else 0
        renderer.aOutline = if (outline) aOutline else 0
        renderer.aTracer = if (tracer) aTracer else 0
        renderer.thickness = thickness
    }

    private fun SafeClientEvent.updateTileEntities(list: MutableList<Triple<Box, ColorHolder, Int>>) {
        for (tileEntity in world.blockEntities.toList()) {
            if (!checkTileEntityType(tileEntity)) continue

            val box = world.getSelectedBox(tileEntity.pos)
            val color = getTileEntityColor(tileEntity) ?: continue
            var side = GeometryMasks.Quad.ALL

            if (tileEntity is ChestBlockEntity) {
                // Leave only the colliding face and then flip the bits (~) to have ALL but that face
                val state = tileEntity.cachedState
                if (state.block is net.minecraft.block.ChestBlock && state.get(net.minecraft.block.ChestBlock.CHEST_TYPE) != net.minecraft.block.enums.ChestType.SINGLE) {
                    when (net.minecraft.block.ChestBlock.getFacing(state)) {
                        net.minecraft.util.math.Direction.NORTH -> side = (side and GeometryMasks.Quad.NORTH).inv()
                        net.minecraft.util.math.Direction.EAST -> side = (side and GeometryMasks.Quad.EAST).inv()
                        net.minecraft.util.math.Direction.SOUTH -> side = (side and GeometryMasks.Quad.SOUTH).inv()
                        net.minecraft.util.math.Direction.WEST -> side = (side and GeometryMasks.Quad.WEST).inv()
                        else -> {}
                    }
                }
            }

            synchronized(list) {
                list.add(Triple(box, color, side))
            }
        }
    }

    private fun checkTileEntityType(tileEntity: BlockEntity) =
        chest && tileEntity is ChestBlockEntity
            || dispenser && tileEntity is DispenserBlockEntity
            || shulker && tileEntity is ShulkerBoxBlockEntity
            || enderChest && tileEntity is EnderChestBlockEntity
            || furnace && tileEntity is FurnaceBlockEntity
            || hopper && tileEntity is HopperBlockEntity

    private fun getTileEntityColor(tileEntity: BlockEntity): ColorHolder? {
        val color = when (tileEntity) {
            is ChestBlockEntity -> colorChest
            is DispenserBlockEntity -> colorDispenser
            is ShulkerBoxBlockEntity -> colorShulker
            is EnderChestBlockEntity -> colorEnderChest
            is FurnaceBlockEntity -> colorFurnace
            is HopperBlockEntity -> colorHopper
            else -> return null
        }.color
        return if (color == DyeColors.RAINBOW.color) {
            cycler.currentRgb()
        } else color
    }

    private fun SafeClientEvent.updateEntities(list: MutableList<Triple<Box, ColorHolder, Int>>) {
        for (entity in world.entities.toList()) {
            if (!checkEntityType(entity)) continue

            val box = entity.boundingBox
            val color = getEntityColor(entity) ?: continue

            synchronized(list) {
                list.add(Triple(box, color, GeometryMasks.Quad.ALL))
            }
        }
    }

    private fun checkEntityType(entity: Entity) =
        entity is ItemFrameEntity && frame && (!withShulkerOnly || entity.heldItemStack.item is BlockItem)
            || (entity is net.minecraft.entity.vehicle.ChestMinecartEntity || entity is net.minecraft.entity.vehicle.HopperMinecartEntity || entity is net.minecraft.entity.vehicle.FurnaceMinecartEntity) && cart

    private fun getEntityColor(entity: Entity): ColorHolder? {
        val color = when (entity) {
            is net.minecraft.entity.vehicle.StorageMinecartEntity, is net.minecraft.entity.vehicle.FurnaceMinecartEntity -> colorCart
            is ItemFrameEntity -> colorFrame
            else -> return null
        }.color
        return if (color == DyeColors.RAINBOW.color) {
            cycler.currentRgb()
        } else color
    }

}
