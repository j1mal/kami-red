package org.kamiblue.client.util

import org.kamiblue.client.util.compat.*

import net.minecraft.client.MinecraftClient
import net.minecraft.client.network.ClientPlayerEntity
import net.minecraft.client.world.ClientWorld
import org.kamiblue.client.KamiMod
import org.kamiblue.client.event.events.ShutdownEvent
import org.kamiblue.client.util.ConfigUtils.saveAll

object Wrapper {
    @JvmStatic
    val minecraft: MinecraftClient
        get() = MinecraftClient.getInstance()

    @JvmStatic
    val player: ClientPlayerEntity?
        get() = minecraft.player

    @JvmStatic
    val world: ClientWorld?
        get() = minecraft.world

    @JvmStatic
    fun saveAndShutdown() {
        if (!KamiMod.ready) return

        ShutdownEvent.post()
        saveAll()
    }
}
