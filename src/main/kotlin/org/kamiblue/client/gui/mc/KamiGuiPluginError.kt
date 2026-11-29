package org.kamiblue.client.gui.mc

import org.kamiblue.client.util.compat.*

import net.minecraft.client.gui.widget.ButtonWidget
import net.minecraft.client.gui.screen.Screen
import org.kamiblue.client.plugin.PluginError
import org.kamiblue.client.plugin.PluginLoader
import org.kamiblue.client.plugin.PluginManager
import java.io.File
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.text.LiteralText
import net.minecraft.util.Util
import java.util.*

internal class KamiGuiPluginError(
    private val prevScreen: Screen?,
    pluginErrors: List<Pair<PluginLoader, PluginError>>
) : Screen(LiteralText("Plugin Error")) {

    private val errorPlugins: String
    private val hotReload = TreeSet<String>()
    private val duplicate = TreeSet<String>()
    private val unsupported = TreeSet<String>()
    private val missing = TreeSet<String>()

    init {
        val builder = StringBuilder()
        for ((index, pair) in pluginErrors.withIndex()) {
            builder.append(pair.first.toString())
            if (index != pluginErrors.size - 1) builder.append(", ")

            when (pair.second) {
                PluginError.HOT_RELOAD -> {
                    hotReload.add(pair.first.toString())
                }
                PluginError.DUPLICATE -> {
                    duplicate.add(pair.first.toString())
                }
                PluginError.UNSUPPORTED -> {
                    unsupported.add("${pair.first} (${pair.first.info.minApiVersion})")
                }
                PluginError.REQUIRED_PLUGIN -> {
                    missing.addAll(pair.first.info.requiredPlugins.filter { !PluginManager.loadedPlugins.containsName(it) })
                }
            }
        }

        errorPlugins = builder.toString()
    }

    override fun init() {
        super.init()
        addButton(ButtonWidget(width / 2 - 210, height - 40, 200, 20, LiteralText("Open Plugins Folder")) {
            Util.getOperatingSystem().open(File(PluginManager.pluginPath))
        })
        addButton(ButtonWidget(width / 2 + 10, height - 40, 200, 20, LiteralText("Continue")) {
            client?.openScreen(prevScreen)
        })
    }

    override fun render(matrices: MatrixStack, mouseX: Int, mouseY: Int, partialTicks: Float) {
        renderBackground(matrices)
        super.render(matrices, mouseX, mouseY, partialTicks)

        matrices.push()
        matrices.translate(width / 2.0, 50.0, 0.0)

        drawCenteredText(matrices, textRenderer, warning, 0, 0, 0x909BFF) // 155, 144, 255
        matrices.translate(0.0, textRenderer.fontHeight + 5.0, 0.0)

        drawCenteredText(matrices, textRenderer, errorPlugins, 0, 0, 0xFF5555) // 255, 85, 85
        matrices.translate(0.0, 30.0, 0.0)

        drawList(matrices, hotReloadMessage, hotReload)
        drawList(matrices, duplicateMessage, duplicate)
        drawList(matrices, unsupportedMessage, unsupported)
        drawList(matrices, missingMessage, missing)

        matrices.pop()
    }

    private fun drawList(matrices: MatrixStack, title: String, list: Set<String>) {
        if (list.isNotEmpty()) {
            drawCenteredText(matrices, textRenderer, title, 0, 0, 0xFFFFFF) // 255, 255, 255
            matrices.translate(0.0, 3.0, 0.0)

            list.forEach {
                matrices.translate(0.0, textRenderer.fontHeight + 2.0, 0.0)
                drawCenteredText(matrices, textRenderer, it, 0, 0, 0xFF5555) // 255, 85, 85
            }

            matrices.translate(0.0, 30.0, 0.0)
        }
    }

    private companion object {
        const val warning = "The following plugins could not be loaded:"
        const val hotReloadMessage = "These plugins could not be hot reloaded:"
        const val duplicateMessage = "These plugins were duplicate:"
        const val unsupportedMessage = "These plugins require newer versions of KAMI Blue:"
        const val missingMessage = "These required plugins were not loaded:"
    }

}