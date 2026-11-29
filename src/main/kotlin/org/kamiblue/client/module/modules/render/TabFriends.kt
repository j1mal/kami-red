package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import net.minecraft.client.network.PlayerListEntry
import net.minecraft.scoreboard.Team
import org.kamiblue.client.manager.managers.FriendManager
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.color.EnumTextColor
import org.kamiblue.client.util.text.format

internal object TabFriends : Module(
    name = "TabFriends",
    description = "Highlights friends in the tab menu",
    category = Category.RENDER,
    showOnArray = false
) {
    private val color = setting("Color", EnumTextColor.GREEN)

    @JvmStatic
    fun getPlayerName(info: PlayerListEntry): String {
        val name = info.displayName?.string
            ?: Team.decorateName(info.scoreboardTeam, net.minecraft.text.LiteralText(info.profile.name)).string

        return if (FriendManager.isFriend(name)) {
            color.value format name
        } else {
            name
        }
    }
}