package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import net.minecraft.client.tutorial.TutorialStep
import net.minecraft.entity.effect.StatusEffects
import org.kamiblue.client.event.events.RenderBlockOverlayEvent
import org.kamiblue.client.event.events.RenderBlockOverlayEvent.OverlayType
import org.kamiblue.client.event.events.RenderGameOverlayEvent
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener

internal object AntiOverlay : Module(
    name = "AntiOverlay",
    description = "Prevents rendering of fire, water and block texture overlays.",
    category = Category.RENDER
) {
    val hurtCamera = setting("Hurt Camera", true)
    private val fire = setting("Fire", true)
    private val water = setting("Water", true)
    private val blocks = setting("Blocks", true)
    private val portals = setting("Portals", true)
    private val blindness = setting("Blindness", true)
    private val nausea = setting("Nausea", true)
    val totems = setting("Totems", true)
    private val vignette = setting("Vignette", false)
    private val helmet = setting("Helmet", true)
    private val tutorial = setting("Tutorial", true)
    private val potionIcons = setting("StatusEffect Icons", false)

    init {
        listener<RenderBlockOverlayEvent> {
            it.cancelled = when (it.overlayType) {
                OverlayType.FIRE -> fire.value
                OverlayType.WATER -> water.value
                OverlayType.BLOCK -> blocks.value
                else -> it.cancelled
            }
        }

        listener<RenderGameOverlayEvent.Pre> {
            it.cancelled = when (it.type) {
                RenderGameOverlayEvent.ElementType.VIGNETTE -> vignette.value
                RenderGameOverlayEvent.ElementType.PORTAL -> portals.value
                RenderGameOverlayEvent.ElementType.HELMET -> helmet.value
                RenderGameOverlayEvent.ElementType.POTION_ICONS -> potionIcons.value
                else -> it.cancelled
            }
        }

        safeListener<TickEvent.ClientTickEvent> {
            if (blindness.value) player.removeStatusEffect(StatusEffects.BLINDNESS)
            if (nausea.value) player.removeStatusEffect(StatusEffects.NAUSEA)
            if (tutorial.value) mc.options.tutorialStep = TutorialStep.NONE
        }
    }
}