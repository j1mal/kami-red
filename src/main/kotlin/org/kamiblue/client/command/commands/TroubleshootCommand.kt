package org.kamiblue.client.command.commands

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.KamiMod
import org.kamiblue.client.command.ClientCommand
import org.kamiblue.client.module.ModuleManager
import org.kamiblue.client.util.text.MessageSendHelper
import org.lwjgl.opengl.GL11

object TroubleshootCommand : ClientCommand(
    name = "troubleshoot",
    alias = arrayOf("tsc"),
    description = "Prints troubleshooting information"
) {
    init {
        execute("Print troubleshooting information") {
            MessageSendHelper.sendErrorMessage("&l&cSend a screenshot of all information below this line!")
            MessageSendHelper.sendChatMessage("Enabled Modules:\n" + ModuleManager.modules.filter { it.isEnabled }.joinToString { it.name })
            MessageSendHelper.sendChatMessage("Fabric Loader ${net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("fabricloader").map { it.metadata.version.friendlyString }.orElse("?")}, Minecraft ${net.minecraft.SharedConstants.getGameVersion().name}")
            MessageSendHelper.sendChatMessage("${KamiMod.NAME} ${KamiMod.KAMI_KATAKANA} ${KamiMod.VERSION}")
            MessageSendHelper.sendChatMessage("CPU: ${com.mojang.blaze3d.platform.GlDebugInfo.getCpuInfo()} GPU: ${com.mojang.blaze3d.platform.GlDebugInfo.getVendor()} ${com.mojang.blaze3d.platform.GlDebugInfo.getRenderer()}")
            MessageSendHelper.sendErrorMessage("&l&cPlease send a screenshot of the full output to the developer or moderator who's helping you!")
        }
    }
}
