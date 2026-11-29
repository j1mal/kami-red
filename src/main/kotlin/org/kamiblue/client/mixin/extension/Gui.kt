package org.kamiblue.client.mixin.extension

import org.kamiblue.client.util.compat.*

import net.minecraft.block.entity.SignBlockEntity
import net.minecraft.client.gui.hud.BossBarHud
import net.minecraft.client.gui.hud.ClientBossBar
import net.minecraft.client.gui.screen.ChatScreen
import net.minecraft.client.gui.screen.DisconnectedScreen
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.gui.screen.ingame.SignEditScreen
import net.minecraft.text.Text
import java.util.*

@Suppress("UNCHECKED_CAST")
val BossBarHud.mapBossInfos: Map<UUID, ClientBossBar>? get() = this.bossBars as Map<UUID, ClientBossBar>?

var ChatScreen.historyBuffer: String
    get() = this.originalChatText
    set(value) {
        this.originalChatText = value
    }

var ChatScreen.sentHistoryCursor: Int
    get() = this.messageHistorySize
    set(value) {
        this.messageHistorySize = value
    }

val DisconnectedScreen.parentScreen: Screen get() = this.parent
val DisconnectedScreen.message: Text get() = this.reason

val SignEditScreen.tileSign: SignBlockEntity get() = this.sign
val SignEditScreen.editLine: Int get() = this.currentRow

fun BossBarHud.render(x: Int, y: Int, info: net.minecraft.entity.boss.BossBar) =
    this.renderBossBar(net.minecraft.client.util.math.MatrixStack(), x, y, info)
