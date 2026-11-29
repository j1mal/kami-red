package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.runSafe
import org.kamiblue.client.util.threads.runSafeR
import org.kamiblue.client.util.threads.safeListener

internal object FakeGameMode : Module(
    name = "FakeGameMode",
    description = "Fakes your current gamemode client side",
    category = Category.MISC
) {
    private val gamemode by setting("Mode", GameMode.CREATIVE)

    @Suppress("UNUSED")
    private enum class GameMode(val gameType: net.minecraft.world.GameMode) {
        SURVIVAL(net.minecraft.world.GameMode.SURVIVAL),
        CREATIVE(net.minecraft.world.GameMode.CREATIVE),
        ADVENTURE(net.minecraft.world.GameMode.ADVENTURE),
        SPECTATOR(net.minecraft.world.GameMode.SPECTATOR)
    }

    private var prevGameMode: net.minecraft.world.GameMode? = null

    init {
        safeListener<TickEvent.ClientTickEvent> {
            playerController.setGameMode(gamemode.gameType)
        }

        onEnable {
            runSafeR {
                prevGameMode = playerController.currentGameMode
            } ?: disable()
        }

        onDisable {
            runSafe {
                prevGameMode?.let { playerController.setGameMode(it) }
            }
        }
    }
}