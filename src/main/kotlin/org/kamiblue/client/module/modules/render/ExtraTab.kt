package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import net.minecraft.client.network.PlayerListEntry
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module

internal object ExtraTab : Module(
    name = "ExtraTab",
    description = "Expands the player tab menu",
    category = Category.RENDER
) {
    private val tabSize by setting("Max Players", 265, 80..400, 5)

    @JvmStatic
    fun subList(list: List<PlayerListEntry>, newList: List<PlayerListEntry>): List<PlayerListEntry> {
        return if (isDisabled) newList else list.subList(0, tabSize.coerceAtMost(list.size))
    }
}