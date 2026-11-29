package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import kotlinx.coroutines.runBlocking
import net.minecraft.client.render.VertexFormats
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket
import net.minecraft.util.math.ChunkPos
import org.kamiblue.client.event.events.ChunkEvent
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.event.events.RenderRadarEvent
import org.kamiblue.client.event.events.RenderWorldEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.BaritoneUtils
import org.kamiblue.client.util.EntityUtils.getInterpolatedPos
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.TimeUnit
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.graphics.GlStateUtils
import org.kamiblue.client.util.graphics.KamiTessellator
import org.kamiblue.client.util.graphics.RenderUtils2D
import org.kamiblue.client.util.math.Vec2d
import org.kamiblue.client.util.math.VectorUtils.distanceTo
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.threads.onMainThread
import org.kamiblue.client.util.threads.safeAsyncListener
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.asyncListener
import org.lwjgl.opengl.GL11.*
import java.io.*
import java.util.*
import kotlin.collections.LinkedHashSet

internal object NewChunks : Module(
    name = "NewChunks",
    description = "Highlights newly generated chunks",
    category = Category.RENDER
) {
    private val relative by setting("Relative", false, description = "Renders the chunks at relative Y level to player")
    private val renderMode = setting("EntityRenderer Mode", RenderMode.BOTH)
    private val chunkGridColor by setting("Grid Color", ColorHolder(255, 0, 0, 100), true, { renderMode.value != RenderMode.WORLD })
    private val distantChunkColor by setting("Distant WorldChunk Color", ColorHolder(100, 100, 100, 100), true, { renderMode.value != RenderMode.WORLD }, "Chunks that are not in render distance and not in baritone cache")
    private val newChunkColor by setting("New WorldChunk Color", ColorHolder(255, 0, 0, 100), true, { renderMode.value != RenderMode.WORLD })
    private val yOffset by setting("Y Offset", 0, -256..256, 4, fineStep = 1, description = "EntityRenderer offset in Y axis")
    private val color by setting("Color", ColorHolder(255, 64, 64, 200), description = "Highlighting color")
    private val thickness by setting("Thickness", 1.5f, 0.1f..4.0f, 0.1f, description = "Thickness of the highlighting square")
    private val range by setting("EntityRenderer Range", 512, 64..2048, 32, description = "Maximum range for chunks to be highlighted")
    private val autoClear by setting("Auto Clear", false, description = "Clears the new chunks every 10 minutes")
    private val removeMode by setting("Remove Mode", RemoveMode.MAX_NUMBER, description = "Mode to use for removing chunks")
    private val maxNumber by setting("Max Number", 5000, 1000..10000, 500, { removeMode == RemoveMode.MAX_NUMBER }, description = "Maximum number of chunks to keep")

    @Suppress("unused")
    private enum class RemoveMode {
        NEVER, UNLOAD, MAX_NUMBER
    }

    enum class RenderMode {
        WORLD, RADAR, BOTH
    }

    private val timer = TickTimer(TimeUnit.MINUTES)
    private val chunks = LinkedHashSet<ChunkPos>()

    init {
        onEnable {
            timer.reset()
        }

        onDisable {
            runBlocking {
                onMainThread {
                    chunks.clear()
                }
            }
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (it.phase == TickEvent.Phase.END && autoClear && timer.tick(10L)) {
                chunks.clear()
                MessageSendHelper.sendChatMessage("$chatName Cleared chunks!")
            }
        }

        safeListener<RenderWorldEvent> {
            if (renderMode.value == RenderMode.RADAR) return@safeListener

            val y = yOffset.toDouble() + if (relative) getInterpolatedPos(player, KamiTessellator.pTicks()).y else 0.0

            glLineWidth(thickness)
            GlStateUtils.depth(false)

            val buffer = KamiTessellator.buffer

            for (chunkPos in chunks) {
                if (player.distanceTo(chunkPos) > range) continue

                buffer.begin(GL_LINE_LOOP, VertexFormats.POSITION_COLOR)
                buffer.vertex(chunkPos.startX.toDouble(), y, chunkPos.startZ.toDouble()).color(color.r, color.g, color.b, color.a).next()
                buffer.vertex(chunkPos.endX + 1.0, y, chunkPos.startZ.toDouble()).color(color.r, color.g, color.b, color.a).next()
                buffer.vertex(chunkPos.endX + 1.0, y, chunkPos.endZ + 1.0).color(color.r, color.g, color.b, color.a).next()
                buffer.vertex(chunkPos.startX.toDouble(), y, chunkPos.endZ + 1.0).color(color.r, color.g, color.b, color.a).next()
                KamiTessellator.render()
            }

            glLineWidth(1.0f)
            GlStateUtils.depth(true)
        }

        safeListener<RenderRadarEvent> {
            if (renderMode.value == RenderMode.WORLD) return@safeListener

            val playerOffset = Vec2d((player.x - (player.chunkPos.x shl 4).toDouble()), (player.z - (player.chunkPos.z shl 4).toDouble()))
            val chunkDist = (it.radius * it.scale).toInt() shr 4

            for (chunkX in -chunkDist..chunkDist) {
                for (chunkZ in -chunkDist..chunkDist) {
                    val pos0 = getChunkPos(chunkX, chunkZ, playerOffset, it.scale)
                    val pos1 = getChunkPos(chunkX + 1, chunkZ + 1, playerOffset, it.scale)

                    if (isSquareInRadius(pos0, pos1, it.radius)) {
                        val chunk = world.getChunk(player.chunkPos.x + chunkX, player.chunkPos.z + chunkZ)
                        if (chunk.isEmpty) {
                            RenderUtils2D.drawRectFilled(it.vertexHelper, pos0, pos1, distantChunkColor)
                        }
                        RenderUtils2D.drawRectOutline(it.vertexHelper, pos0, pos1, 0.3f, chunkGridColor)
                    }
                }
            }

            for (chunk in chunks) {
                val pos0 = getChunkPos(chunk.x - player.chunkPos.x, chunk.z - player.chunkPos.z, playerOffset, it.scale)
                val pos1 = getChunkPos(chunk.x - player.chunkPos.x + 1, chunk.z - player.chunkPos.z + 1, playerOffset, it.scale)

                if (isSquareInRadius(pos0, pos1, it.radius)) {
                    RenderUtils2D.drawRectFilled(it.vertexHelper, pos0, pos1, newChunkColor)
                }
            }
        }

        safeAsyncListener<PacketEvent.PostReceive> { event ->
            if (event.packet !is ChunkDataS2CPacket || event.packet.isFullChunk) return@safeAsyncListener
            val chunk = world.getChunk(event.packet.chunkX, event.packet.chunkZ)
            if (chunk.isEmpty) return@safeAsyncListener

            onMainThread {
                if (chunks.add(chunk.pos)) {
                    if (removeMode == RemoveMode.MAX_NUMBER && chunks.size > maxNumber) {
                        chunks.maxByOrNull { player.distanceTo(it) }?.let {
                            chunks.remove(it)
                        }
                    }
                }
            }
        }

        asyncListener<ChunkEvent.Unload> {
            onMainThread {
                if (removeMode == RemoveMode.UNLOAD) {
                    chunks.remove(it.chunk.pos)
                }
            }
        }
    }

    // p2.x > p1.x and p2.y > p1.y is assumed
    private fun isSquareInRadius(p1: Vec2d, p2: Vec2d, radius: Float): Boolean {
        val x = if (p1.x + p2.x > 0) p2.x else p1.x
        val y = if (p1.y + p2.y > 0) p2.y else p1.y
        return Vec2d(x, y).length() < radius
    }

    private fun getChunkPos(x: Int, z: Int, playerOffset: Vec2d, scale: Float): Vec2d {
        return Vec2d((x shl 4).toDouble(), (z shl 4).toDouble()).minus(playerOffset).div(scale.toDouble())
    }
}