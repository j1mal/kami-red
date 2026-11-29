package org.kamiblue.client.gui.hudgui.elements.world

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.gui.hudgui.LabelHud

internal object Biome : LabelHud(
    name = "Biome",
    category = Category.WORLD,
    description = "Display the current biome you are in"
) {

    override fun SafeClientEvent.updateText() {
        val biome = world.registryManager.get(net.minecraft.util.registry.Registry.BIOME_KEY).getId(world.getBiome(player.blockPos))?.path
            ?.split('_')?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) } ?: "Unknown"

        displayText.add(biome, primaryColor)
        displayText.add("Biome", secondaryColor)
    }

}