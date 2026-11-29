package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.hud.ClientBossBar
import net.minecraft.client.util.Window
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.entity.LivingEntity
import net.minecraft.util.Identifier
import org.kamiblue.client.event.events.RenderGameOverlayEvent
import org.kamiblue.client.mixin.extension.mapBossInfos
import org.kamiblue.client.mixin.extension.render
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.graphics.GlStateUtils
import org.kamiblue.event.listener.listener
import org.lwjgl.opengl.GL11.*
import kotlin.math.abs
import kotlin.math.roundToInt

internal object BossStack : Module(
    name = "BossStack",
    description = "Modify the boss health GUI to take up less space",
    category = Category.RENDER
) {
    private val mode = setting("Mode", BossStackMode.STACK)
    private val scale = setting("Scale", 1.0f, 0.1f..5.0f, 0.25f)
    private val censor = setting("Censor", false)

    @Suppress("unused")
    private enum class BossStackMode {
        REMOVE, MINIMIZE, STACK
    }

    private val texture = Identifier("textures/gui/bars.png")
    private val bossInfoMap = LinkedHashMap<ClientBossBar, Int>()
    private val timer = TickTimer()

    init {
        listener<RenderGameOverlayEvent.Pre> {
            if (it.type != RenderGameOverlayEvent.ElementType.BOSSHEALTH) return@listener
            if (timer.tick(73L)) updateBossInfoMap()

            it.cancel()
            drawHealthBar()
        }
    }

    private fun updateBossInfoMap() {
        bossInfoMap.clear()
        val bossInfoList = mc.inGameHud.bossBarHud.mapBossInfos?.values ?: return

        when (mode.value) {
            BossStackMode.MINIMIZE -> {
                val closest = getMatchBoss(bossInfoList) ?: return
                bossInfoMap[closest] = -1
            }

            BossStackMode.STACK -> {
                val cacheMap = HashMap<String, ArrayList<ClientBossBar>>()

                for (bossInfo in bossInfoList) {
                    val list = cacheMap.getOrPut(if (censor.value) "Boss" else bossInfo.name.string) { ArrayList() }
                    list.add(bossInfo)
                }

                for ((name, list) in cacheMap) {
                    val closest = getMatchBoss(list, if (censor.value) null else name) ?: continue
                    bossInfoMap[closest] = list.size
                }
            }

            else -> {
                // Do nothing
            }
        }
    }

    private fun getMatchBoss(list: Collection<ClientBossBar>, name: String? = null): ClientBossBar? {
        val closestBossHealth = getClosestBoss(name)?.let {
            it.health / it.maxHealth
        } ?: return null

        return list.minByOrNull {
            abs(it.percent - closestBossHealth)
        }
    }

    private fun getClosestBoss(name: String?) =
        mc.world?.entities?.let {
            var closest = Float.MAX_VALUE
            var closestBoss: LivingEntity? = null

            for (entity in it) {
                if (entity !is LivingEntity) continue
                if ((entity !is net.minecraft.entity.boss.WitherEntity && entity !is net.minecraft.entity.boss.dragon.EnderDragonEntity)) continue
                if (name != null && entity.displayName.string != name) continue

                val dist = entity.distanceTo(mc.player)
                if (dist >= closest) continue

                closest = dist
                closestBoss = entity
            }
            closestBoss
        }

    private fun drawHealthBar() {
        mc.profiler.push("bossHealth")

        val width = mc.window.scaledWidth
        var posY = 12

        GlStateUtils.blend(true)
        RenderSystem.blendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ZERO)
        glColor4f(1.0f, 1.0f, 1.0f, 1.0f)

        if (bossInfoMap.isNotEmpty()) for ((bossInfo, count) in bossInfoMap) {
            val posX = (width / scale.value / 2.0f - 91.0f).roundToInt()
            val text = (if (censor.value) "Boss" else bossInfo.name.string) + if (count != -1) " x$count" else ""
            val textPosX = width / scale.value / 2.0f - mc.textRenderer.getWidth(text) / 2.0f
            val textPosY = posY - 9.0f

            glScalef(scale.value, scale.value, 1.0f)
            mc.textureManager.bindTexture(texture)
            mc.inGameHud.bossBarHud.render(posX, posY, bossInfo)
            mc.textRenderer.drawWithShadow(net.minecraft.client.util.math.MatrixStack(), text, textPosX, textPosY, 0xffffff)
            glScalef(1.0f / scale.value, 1.0f / scale.value, 1.0f)

            posY += 10 + mc.textRenderer.fontHeight
        }

        glColor4f(1.0f, 1.0f, 1.0f, 1.0f)
        mc.profiler.pop()
    }
}