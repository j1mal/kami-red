package org.kamiblue.client.util

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.manager.managers.TimerManager
import org.kamiblue.client.util.MovementUtils.realSpeed

object InfoCalculator {
    private val mc = Wrapper.minecraft

    fun getServerType() = if (mc.isIntegratedServerRunning) "Singleplayer" else mc.currentServerEntry?.address
        ?: "Main Menu"

    fun ping() = mc.player?.let { mc.networkHandler?.getPlayerListEntry(it.uuid)?.responseTime ?: 1 } ?: -1

    fun SafeClientEvent.speed(): Double {
        val tps = 1000.0 / TimerManager.tickLength
        return player.realSpeed * tps
    }

    fun dimension() = when (mc.player?.dimension) {
        -1 -> "Nether"
        0 -> "Overworld"
        1 -> "End"
        else -> "No Dimension"
    }
}
