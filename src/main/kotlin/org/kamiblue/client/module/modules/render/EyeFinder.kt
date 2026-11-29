package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import net.minecraft.client.MinecraftClient
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.entity.Entity
import net.minecraft.util.math.Box
import net.minecraft.util.hit.HitResult
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.events.RenderWorldEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.EntityUtils.getInterpolatedAmount
import org.kamiblue.client.util.EntityUtils.getTargetList
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.graphics.ESPRenderer
import org.kamiblue.client.util.graphics.KamiTessellator
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener
import org.lwjgl.opengl.GL11.GL_LINES
import kotlin.math.min

internal object EyeFinder : Module(
    name = "EyeFinder",
    description = "Draw lines from entity's heads to where they are looking",
    category = Category.RENDER
) {
    private val page = setting("Page", Page.ENTITY_TYPE)

    /* Entity type settings */
    private val players = setting("Players", true, { page.value == Page.ENTITY_TYPE })
    private val friends = setting("Friends", false, { page.value == Page.ENTITY_TYPE && players.value })
    private val sleeping = setting("Sleeping", false, { page.value == Page.ENTITY_TYPE && players.value })
    private val mobs = setting("Mobs", true, { page.value == Page.ENTITY_TYPE })
    private val passive = setting("Passive Mobs", false, { page.value == Page.ENTITY_TYPE && mobs.value })
    private val neutral = setting("Neutral Mobs", true, { page.value == Page.ENTITY_TYPE && mobs.value })
    private val hostile = setting("Hostile Mobs", true, { page.value == Page.ENTITY_TYPE && mobs.value })
    private val invisible = setting("Invisible", true, { page.value == Page.ENTITY_TYPE })
    private val range = setting("Range", 64, 8..128, 8, { page.value == Page.ENTITY_TYPE })

    /* Rendering settings */
    private val color by setting("Color", ColorHolder(155, 144, 255, 200), visibility = { page.value == Page.RENDERING })
    private val thickness = setting("Thickness", 2.0f, 0.25f..5.0f, 0.25f, { page.value == Page.RENDERING })


    private enum class Page {
        ENTITY_TYPE, RENDERING
    }

    private val resultMap = HashMap<Entity, Pair<HitResult, Float>>()

    init {
        listener<RenderWorldEvent> {
            if (resultMap.isEmpty()) return@listener
            for ((entity, pair) in resultMap) {
                drawLine(entity, pair)
            }
        }

        safeListener<TickEvent.ClientTickEvent> {
            alwaysListening = resultMap.isNotEmpty()

            val player = arrayOf(players.value, friends.value, sleeping.value)
            val mob = arrayOf(mobs.value, passive.value, neutral.value, hostile.value)
            val entityList = if (isEnabled) {
                getTargetList(player, mob, invisible.value, range.value.toFloat(), ignoreSelf = false)
            } else {
                ArrayList()
            }
            val cacheMap = HashMap<Entity, Pair<HitResult, Float>>()
            for (entity in entityList) {
                val result = getRaytraceResult(entity) ?: continue
                cacheMap[entity] = Pair(result, 0.0f)
            }
            for ((entity, pair) in resultMap) {
                val result = getRaytraceResult(entity) ?: continue
                cacheMap.computeIfPresent(entity) { _, cachePair -> Pair(cachePair.first, min(pair.second + 0.07f, 1f)) }
                cacheMap.computeIfAbsent(entity) { Pair(result, pair.second - 0.05f) }
                if (pair.second < 0f) cacheMap.remove(entity)
            }
            resultMap.clear()
            resultMap.putAll(cacheMap)
        }
    }

    private fun getRaytraceResult(entity: Entity): HitResult? {
        var result: HitResult = entity.raycast(5.0, MinecraftClient.getInstance().tickDelta, false) /* Raytrace for block */
        if (result.type == HitResult.Type.MISS) { /* Raytrace for entity */
            val eyePos = entity.getCameraPosVec(mc.renderPartialTicks)
            val entityLookVec = entity.getRotationVec(mc.tickDelta).multiply(5.0)
            val entityLookEnd = eyePos.add(entityLookVec)
            for (otherEntity in mc.world!!.entities) {
                if (otherEntity.distanceTo(entity) > 10.0) continue /* Some entity has bigger bounding box */
                if (otherEntity == entity || otherEntity == mc.player) continue
                val box = otherEntity.boundingBox
                val hitPos = box.raycast(eyePos, entityLookEnd).orElse(null) ?: continue
                result = net.minecraft.util.hit.EntityHitResult(otherEntity, hitPos)
            }
        }
        return result
    }

    private fun drawLine(entity: Entity, pair: Pair<HitResult, Float>) {
        val eyePos = entity.getCameraPosVec(mc.renderPartialTicks)
        val result = pair.first
        val alpha = (color.a * pair.second).toInt()

        /* EntityRenderer line */
        val buffer = KamiTessellator.buffer
        RenderSystem.lineWidth(thickness.value)
        KamiTessellator.begin(GL_LINES)
        buffer.vertex(eyePos.x, eyePos.y, eyePos.z).color(color.r, color.g, color.b, alpha).next()
        buffer.vertex(result.pos.x, result.pos.y, result.pos.z).color(color.r, color.g, color.b, alpha).next()
        KamiTessellator.render()

        /* EntityRenderer hit position */
        if (result.type != HitResult.Type.MISS) {
            val box = if (result.type == HitResult.Type.BLOCK) {
                Box(result.blockPos).expand(0.002)
            } else {
                val offset = getInterpolatedAmount(result.entity!!, KamiTessellator.pTicks())
                result.entity!!.boundingBox.offset(offset)
            }
            val renderer = ESPRenderer()
            renderer.aFilled = (alpha / 3)
            renderer.aOutline = alpha
            renderer.thickness = (thickness.value)
            renderer.through = false
            renderer.add(box, color)
            renderer.render(true)
        }
    }
}