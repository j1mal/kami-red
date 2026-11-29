package org.kamiblue.client.gui.mc

import org.kamiblue.client.util.compat.*

import kotlinx.coroutines.launch
import net.minecraft.client.gui.screen.ChatScreen
import net.minecraft.client.util.math.MatrixStack
import org.kamiblue.client.command.CommandManager
import org.kamiblue.client.mixin.extension.historyBuffer
import org.kamiblue.client.mixin.extension.sentHistoryCursor
import org.kamiblue.client.module.modules.client.GuiColors
import org.kamiblue.client.util.color.ColorConverter
import org.kamiblue.client.util.graphics.GlStateUtils
import org.kamiblue.client.util.graphics.RenderUtils2D
import org.kamiblue.client.util.graphics.VertexHelper
import org.kamiblue.client.util.math.Vec2d
import org.kamiblue.client.util.threads.defaultScope
import org.kamiblue.command.args.AbstractArg
import org.kamiblue.command.args.AutoComplete
import org.kamiblue.command.args.GreedyStringArg
import org.kamiblue.client.util.input.Keyboard
import kotlin.math.min

class KamiGuiChat(
    startStringIn: String,
    private val historyBufferIn: String? = null,
    private val sentHistoryCursorIn: Int? = null
) : ChatScreen(startStringIn) {

    override fun init() {
        super.init()
        historyBufferIn?.let { historyBuffer = it }
        sentHistoryCursorIn?.let { sentHistoryCursor = it }
    }

    private var predictString = ""
    private var cachePredict = ""
    private var canAutoComplete = false

    private val inputField get() = chatField

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (canAutoComplete && keyCode == Keyboard.KEY_TAB && predictString.isNotBlank()) {
            inputField.text = inputField.text + predictString
            predictString = ""
            onInputChanged()
            return true
        }

        val result = super.keyPressed(keyCode, scanCode, modifiers)
        if (client?.currentScreen === this) onInputChanged()
        return result
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        val result = super.charTyped(chr, modifiers)
        onInputChanged()
        return result
    }

    private fun onInputChanged() {
        if (!inputField.text.startsWith(CommandManager.prefix)) {
            displayNormalChatGUI()
            return
        }

        // Async offloading
        defaultScope.launch {
            cachePredict = ""
            canAutoComplete = false
            autoComplete()
            predictString = cachePredict
        }
    }

    private fun displayNormalChatGUI() {
        val history = this.historyBuffer
        val cursor = this.sentHistoryCursor
        ChatScreen(inputField.text).also {
            client?.openScreen(it)
            it.historyBuffer = history
            it.sentHistoryCursor = cursor
        }
    }

    private suspend fun autoComplete() {
        val string = inputField.text.removePrefix(CommandManager.prefix)
        val parsedArgs = runCatching { CommandManager.parseArguments(string) }.getOrNull() ?: return
        var argCount = parsedArgs.size - 1
        val inputName = parsedArgs[0]

        // If the string ends with only one space (typing the next arg), adds 1 to the arg count
        if (string.endsWith(' ') && !string.endsWith("  ")) {
            argCount += 1
        }

        // Run commandAutoComplete() and return if there are only one arg
        if (argCount == 0) {
            commandAutoComplete(inputName)
            return
        }

        val ignoredStringArg = getArgTypeForAtIndex(parsedArgs, argCount, true)
        val withStringArg = getArgTypeForAtIndex(parsedArgs, argCount, false)

        // Get available arg types for current arg index
        val args = ignoredStringArg
            ?: withStringArg
            ?: return

        val both = if (ignoredStringArg != null && withStringArg != null) {
            ignoredStringArg + withStringArg
        } else {
            args
        }

        // Get the current input string
        val inputString = parsedArgs.getOrNull(argCount)

        if (inputString.isNullOrEmpty()) {
            // If we haven't input anything yet, prints list of available arg types
            if (args.isNotEmpty()) cachePredict = both.distinct().joinToString("/")
            return
        }

        // Set cache predict to the first arg that impls AutoComplete
        // And the auto complete result isn't null
        for (arg in args) {
            if (arg !is AutoComplete) continue
            val result = arg.completeForInput(inputString)
            if (result != null) {
                cachePredict = result.substring(min(inputString.length, result.length))
                canAutoComplete = true
                break // Stop the iteration here because we get the non null result already
            }
        }
    }

    private fun commandAutoComplete(inputName: String) {
        CommandManager.getCommands().asSequence()
            .flatMap { it.allNames.asSequence() }
            .filter { it.length >= inputName.length }
            .filter { it.startsWith(inputName) }
            .minOrNull()
            ?.let {
                cachePredict = it.substring(min(inputName.length, it.length))
                canAutoComplete = true
            }
    }

    private suspend fun getArgTypeForAtIndex(parsedArgs: Array<String>, argIndex: Int, ignoreStringArg: Boolean): List<AbstractArg<*>>? {
        // Get the command for input name, map the arg trees to the count of match args
        val command = CommandManager.getCommandOrNull(parsedArgs[0]) ?: return null
        val treeMatchedCounts = command.finalArgs.mapNotNull {
            if (ignoreStringArg && it.getArgTree().getOrNull(argIndex) is GreedyStringArg) {
                null
            } else {
                it.countArgs(parsedArgs) to it
            }
        }

        // Get the max matched number of args, filter all trees that has less matched args
        // And map to the current arg in the tree if exists
        val maxMatches = treeMatchedCounts.maxOfOrNull { it.first } ?: return null
        return treeMatchedCounts.asSequence()
            .filter { it.first == maxMatches }
            .mapNotNull { it.second.getArgTree().getOrNull(argIndex) }
            .toList()
    }

    override fun render(matrices: MatrixStack, mouseX: Int, mouseY: Int, partialTicks: Float) {
        val vertexHelper = VertexHelper(GlStateUtils.useVbo())

        // Draw rect background
        val pos1 = Vec2d(2.0, height - 14.0)
        val pos2 = Vec2d(width - 2.0, height - 2.0)
        RenderUtils2D.drawRectFilled(vertexHelper, pos1, pos2, GuiColors.backGround)

        // Draw normal string
        inputField.render(matrices, mouseX, mouseY, partialTicks)

        // Draw predict string
        if (predictString.isNotBlank()) {
            val posX = (textRenderer.getWidth(inputField.text) + inputField.x + 4).toFloat()
            val posY = (inputField.y).toFloat()
            textRenderer.drawWithShadow(matrices, predictString, posX, posY, 0x808080)
        }

        // Draw outline around input field
        val pos3 = Vec2d(inputField.x - 2.0, inputField.y - 2.0)
        val pos4 = pos3.plus(inputField.width.toDouble(), inputField.height.toDouble())
        RenderUtils2D.drawRectOutline(vertexHelper, pos3, pos4, 1.5f, GuiColors.primary)
    }

}
