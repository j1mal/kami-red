package org.kamiblue.client.command.commands

import org.kamiblue.client.util.compat.*

import net.minecraft.text.LiteralText
import net.minecraft.text.ClickEvent
import net.minecraft.text.HoverEvent
import org.kamiblue.client.command.ClientCommand
import org.kamiblue.client.command.CommandManager
import org.kamiblue.client.module.modules.client.CommandConfig
import org.kamiblue.client.util.text.MessageSendHelper.sendChatMessage

object ModifiedCommand: ClientCommand(
    name = "modified",
    description = "View modified settings in a module"
) {
    init {
        module("module") { module ->
            execute("List modified settings") {
                var anyChanged = false

                for (setting in module.value.settingList) {
                    if (!setting.isModified) continue
                    anyChanged = true

                    val component = LiteralText("${setting.name} has been changed to ${setting.value}").styled {
                        it.withClickEvent(ClickEvent(ClickEvent.Action.RUN_COMMAND, "${CommandManager.prefix}set ${module.value.name} ${setting.name.replace(" ", "")} ${setting.defaultValue}"))
                            .withHoverEvent(HoverEvent(HoverEvent.Action.SHOW_TEXT, LiteralText("Click to reset to default settings")))
                    }

                    sendChatMessage(component)
                }

                if (!anyChanged) {
                    sendChatMessage("${module.value.name}'s settings are not modified from default")
                }
            }
        }
    }
}