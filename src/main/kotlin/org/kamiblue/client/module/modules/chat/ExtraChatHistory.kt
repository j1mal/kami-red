package org.kamiblue.client.module.modules.chat

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.hud.ChatHudLine
import net.minecraft.text.Text
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

internal object ExtraChatHistory : Module(
    name = "ExtraChatHistory",
    alias = arrayOf("InfiniteChat", "InfiniteChatHistory"),
    category = Category.CHAT,
    description = "Show more messages in the chat history",
    showOnArray = false
) {
    private val maxMessages by setting("Max Message", 1000, 100..5000, 100)

    /** Called from MixinChatHud, replaces the vanilla limit of 100 messages */
    @JvmStatic
    fun getMaxMessages(default: Int) = if (isEnabled) maxMessages else default
}
