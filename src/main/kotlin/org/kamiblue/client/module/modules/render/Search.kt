package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*
import org.kamiblue.client.util.world.getSelectedBox

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.minecraft.block.BlockState
import net.minecraft.block.Blocks
import net.minecraft.util.math.Box
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkPos
import net.minecraft.util.math.Vec3d
import net.minecraft.world.chunk.WorldChunk
import org.kamiblue.client.command.CommandManager
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.RenderWorldEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.setting.settings.impl.collection.CollectionSetting
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.graphics.ESPRenderer
import org.kamiblue.client.util.graphics.GeometryMasks
import org.kamiblue.client.util.graphics.ShaderHelper
import org.kamiblue.client.util.math.VectorUtils.distanceTo
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.text.formatValue
import org.kamiblue.client.util.threads.defaultScope
import org.kamiblue.client.util.threads.safeListener
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.set

internal object Search : Module(
    name = "Search",
    description = "Highlights blocks in the world",
    category = Category.RENDER
) {
    private val defaultSearchList = linkedSetOf("minecraft:portal", "minecraft:end_portal_frame", "minecraft:bed")

    private val updateDelay by setting("Update Delay", 1000, 500..3000, 50)
    private val range by setting("Search Range", 128, 0..256, 8)
    private val maximumBlocks by setting("Maximum Blocks", 256, 16..4096, 128)
    private val filled by setting("Filled", true)
    private val outline by setting("Outline", true)
    private val tracer by setting("Tracer", true)
    private val customColors by setting("Custom Colors", false)
    private val r by setting("Red", 155, 0..255, 1, { customColors })
    private val g by setting("Green", 144, 0..255, 1, { customColors })
    private val b by setting("Blue", 255, 0..255, 1, { customColors })
    private val aFilled by setting("Filled Alpha", 31, 0..255, 1, { filled })
    private val aOutline by setting("Outline Alpha", 127, 0..255, 1, { outline })
    private val aTracer by setting("Tracer Alpha", 200, 0..255, 1, { tracer })
    private val thickness by setting("Line Thickness", 2.0f, 0.25f..5.0f, 0.25f)

    var overrideWarning by setting("Override Warning", false, { false })
    val searchList = setting(CollectionSetting("Search List", defaultSearchList, { false }))

    private val renderer = ESPRenderer()
    private val updateTimer = TickTimer()

    override fun getHudInfo(): String {
        return renderer.size.toString()
    }

    init {
        onEnable {
            if (!overrideWarning && ShaderHelper.isIntegratedGraphics) {
                MessageSendHelper.sendErrorMessage("$chatName Warning: Running Search with an Intel Integrated GPU is not recommended, as it has a &llarge&r impact on performance.")
                MessageSendHelper.sendWarningMessage("$chatName If you're sure you want to try, run the ${formatValue("${CommandManager.prefix}search override")} command")
                disable()
                return@onEnable
            }
        }

        safeListener<RenderWorldEvent> {
            renderer.render(false)

            if (updateTimer.tick(updateDelay.toLong())) {
                updateRenderer()
            }
        }
    }

    private fun SafeClientEvent.updateRenderer() {
        defaultScope.launch {
            val posMap = TreeMap<Double, Pair<BlockPos, BlockState>>()

            coroutineScope {
                launch {
                    updateAlpha()
                }
                launch {
                    val eyePos = player.getCameraPosVec(1f)
                    getBlockPosList(eyePos, posMap)
                }
            }

            val renderList = ArrayList<Triple<Box, ColorHolder, Int>>()
            val sides = GeometryMasks.Quad.ALL

            for ((index, pair) in posMap.values.withIndex()) {
                if (index >= maximumBlocks) break
                val bb = world.getSelectedBox(pair.first)
                val color = getBlockColor(pair.first, pair.second)

                renderList.add(Triple(bb, color, sides))
            }

            renderer.replaceAll(renderList)
        }
    }

    private fun updateAlpha() {
        renderer.aFilled = if (filled) aFilled else 0
        renderer.aOutline = if (outline) aOutline else 0
        renderer.aTracer = if (tracer) aTracer else 0
        renderer.thickness = thickness
    }

    private suspend fun SafeClientEvent.getBlockPosList(eyePos: Vec3d, map: MutableMap<Double, Pair<BlockPos, BlockState>>) {
        val renderDist = mc.options.viewDistance
        val playerChunkPos = ChunkPos(player.blockPos)
        val chunkPos1 = ChunkPos(playerChunkPos.x - renderDist, playerChunkPos.z - renderDist)
        val chunkPos2 = ChunkPos(playerChunkPos.x + renderDist, playerChunkPos.z + renderDist)

        coroutineScope {
            for (x in chunkPos1.x..chunkPos2.x) for (z in chunkPos1.z..chunkPos2.z) {
                val chunk = world.getChunk(x, z)
                if (chunk.isEmpty) continue
                if (player.distanceTo(chunk.pos) > range + 16) continue

                launch {
                    findBlocksInChunk(chunk, eyePos, map)
                }
                delay(1L)
            }
        }
    }

    private fun findBlocksInChunk(chunk: WorldChunk, eyePos: Vec3d, map: MutableMap<Double, Pair<BlockPos, BlockState>>) {
        val yRange = 0..256
        val xRange = (chunk.pos.x shl 4)..(chunk.pos.x shl 4) + 15
        val zRange = (chunk.pos.z shl 4)..(chunk.pos.z shl 4) + 15

        for (y in yRange) for (x in xRange) for (z in zRange) {
            val pos = BlockPos(x, y, z)
            val blockState = chunk.getBlockState(pos)
            val block = blockState.block

            if (block == Blocks.AIR) continue
            if (!searchList.contains(block.registryName.toString())) continue

            val dist = eyePos.distanceTo(pos)
            if (dist > range) continue

            synchronized(map) {
                map[dist] = (pos to blockState)
            }
        }
    }

    private fun SafeClientEvent.getBlockColor(pos: BlockPos, blockState: BlockState): ColorHolder {
        val block = blockState.block

        return if (!customColors) {
            if (block == Blocks.NETHER_PORTAL) {
                ColorHolder(82, 49, 153)
            } else {
                val colorInt = blockState.getTopMaterialColor(world, pos).color
                ColorHolder((colorInt shr 16), (colorInt shr 8 and 255), (colorInt and 255))
            }
        } else {
            ColorHolder(r, g, b)
        }
    }

}