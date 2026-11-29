package org.kamiblue.client.mixin.extension

import org.kamiblue.client.util.compat.*

import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderTickCounter
import net.minecraft.item.MiningToolItem

val MiningToolItem.attackDamage: Float get() = this.attackDamage

val MinecraftClient.timer: RenderTickCounter get() = this.renderTickCounter
val MinecraftClient.renderPartialTicksPaused: Float get() = this.pausedTickDelta

var MinecraftClient.rightClickDelayTimer: Int
    get() = this.itemUseCooldown
    set(value) {
        this.itemUseCooldown = value
    }

fun MinecraftClient.rightClickMouse() = this.doItemUse()

fun MinecraftClient.sendClickBlockToController(leftClick: Boolean) = this.handleBlockBreaking(leftClick)

/** Milliseconds per tick (50 by default) */
var RenderTickCounter.tickLength: Float
    get() = this.tickTime
    set(value) {
        this.tickTime = value
    }
