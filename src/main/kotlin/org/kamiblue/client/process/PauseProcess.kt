package org.kamiblue.client.process

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.module.AbstractModule

/**
 * Keeps track of which modules asked to pause Baritone.
 * Baritone is not bundled in the Fabric 1.16.5 port, so this only records the requests,
 * which other modules (e.g. CombatSetting) still read.
 */
object PauseProcess {
    private val pauseModules = HashMap<AbstractModule, Long>()

    fun isActive(): Boolean {
        pauseModules.entries.removeIf { it.key.isDisabled || System.currentTimeMillis() - it.value > 3000L }
        return pauseModules.isNotEmpty()
    }

    fun AbstractModule.pauseBaritone() {
        pauseModules[this] = System.currentTimeMillis()
    }

    fun AbstractModule.unpauseBaritone() {
        pauseModules.remove(this)
    }

    fun isPausing(module: AbstractModule) =
        pauseModules.containsKey(module)
}
