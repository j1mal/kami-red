package org.kamiblue.client.util.text

import org.kamiblue.client.util.compat.*

import net.minecraft.text.Text
import net.minecraft.text.BaseText
import net.minecraft.text.LiteralText
import org.kamiblue.client.KamiMod
import org.kamiblue.client.command.CommandManager
import org.kamiblue.client.manager.managers.MessageManager
import org.kamiblue.client.module.AbstractModule
import org.kamiblue.client.util.BaritoneUtils
import org.kamiblue.client.util.TaskState
import org.kamiblue.client.util.Wrapper
import java.util.regex.Pattern

object MessageSendHelper {
    private val mc = Wrapper.minecraft

    fun sendChatMessage(message: Text) {
        val component = LiteralText("")
        component.append(ChatMessage(coloredName('9')))
        component.append(message)
        sendRawChatMessage(component)
    }

    fun sendChatMessage(message: String) {
        sendRawChatMessage(coloredName('9') + message)
    }

    fun sendWarningMessage(message: String) {
        sendRawChatMessage(coloredName('6') + message)
    }

    fun sendErrorMessage(message: String) {
        sendRawChatMessage(coloredName('4') + message)
    }

    fun sendKamiCommand(command: String) {
        CommandManager.runCommand(command.removePrefix(CommandManager.prefix))
    }

    fun sendBaritoneMessage(message: String) {
        sendRawChatMessage("[Baritone] $message")
    }

    @Suppress("UNUSED_PARAMETER")
    fun sendBaritoneCommand(vararg args: String?) {
        sendErrorMessage("Baritone is not available in the Fabric 1.16.5 port of KAMI Blue")
    }

    fun sendRawChatMessage(message: String?) {
        if (message == null) return
        mc.player?.sendMessage(ChatMessage(message), false)
    }

    fun sendRawChatMessage(message: Text?) {
        if (message == null) return
        mc.inGameHud.chatHud.addMessage(message)
    }

    fun Any.sendServerMessage(message: String?): TaskState {
        if (message.isNullOrBlank()) return TaskState(true)
        val priority = if (this is AbstractModule) modulePriority else 0
        return MessageManager.addMessageToQueue(message, this, priority)
    }

    /** Chat text that understands & color codes */
    class ChatMessage internal constructor(text: String) : LiteralText(translateColorCodes(text))

    private fun translateColorCodes(text: String): String {
        val p = Pattern.compile("&[0123456789abcdefrlonmk]")
        val m = p.matcher(text)
        val sb = StringBuffer()
        while (m.find()) {
            val replacement = "\u00A7" + m.group().substring(1)
            m.appendReplacement(sb, replacement)
        }
        m.appendTail(sb)
        return sb.toString()
    }

    private fun coloredName(colorCode: Char) = "&7[&$colorCode" + KamiMod.KAMI_KATAKANA + "&7] &r"

}