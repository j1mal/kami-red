package org.kamiblue.client.mixin.extension

import org.kamiblue.client.util.compat.*

import net.minecraft.client.network.ClientPlayerInteractionManager

var ClientPlayerInteractionManager.blockHitDelay: Int
    get() = this.blockBreakingCooldown
    set(value) {
        this.blockBreakingCooldown = value
    }

val ClientPlayerInteractionManager.currentPlayerItem: Int get() = this.lastSelectedSlot

fun ClientPlayerInteractionManager.syncCurrentPlayItem() = this.syncSelectedSlot()
