package org.kamiblue.client.gui.rgui.component

import org.kamiblue.client.util.compat.*

import org.kamiblue.client.module.modules.client.ClickGUI
import org.kamiblue.client.module.modules.client.GuiColors
import org.kamiblue.client.setting.settings.impl.number.FloatSetting
import org.kamiblue.client.setting.settings.impl.number.IntegerSetting
import org.kamiblue.client.setting.settings.impl.number.NumberSetting
import org.kamiblue.client.util.graphics.VertexHelper
import org.kamiblue.client.util.graphics.font.FontRenderAdapter
import org.kamiblue.client.util.math.Vec2f
import org.kamiblue.commons.utils.MathUtils
import org.kamiblue.client.util.input.Keyboard
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.round

class SettingSlider(val setting: NumberSetting<*>) : Slider(setting.name, 0.0, setting.description, setting.visibility) {

    private val range = (setting.range.endInclusive as Number).toDouble() - (setting.range.start as Number).toDouble()
    private val settingValueDouble get() = (setting.value as Number).toDouble()
    private val settingStep: Number = if ((setting.step as Number).toDouble() > 0.0) setting.step as Number else getDefaultStep()
    private val stepDouble = settingStep.toDouble()
    private val fineStepDouble = (setting.fineStep as Number).toDouble()
    private val places = when (setting) {
        is IntegerSetting -> 1
        is FloatSetting -> MathUtils.decimalPlaces(settingStep.toFloat())
        else -> MathUtils.decimalPlaces(settingStep.toDouble())
    }

    override val isBold
        get() = setting.isModified && ClickGUI.showModifiedInBold

    private var preDragMousePos = Vec2f(0.0f, 0.0f)

    private fun getDefaultStep() = when (setting) {
        is IntegerSetting -> range / 20
        is FloatSetting -> range / 20.0f
        else -> range / 20.0
    }

    override fun onStopListening(success: Boolean) {
        if (success) {
            componentName.toDoubleOrNull()?.let { setting.setValue(it.toString()) }
        }

        super.onStopListening(success)
        componentName = name
    }

    override fun onClick(mousePos: Vec2f, buttonId: Int) {
        super.onClick(mousePos, buttonId)
        if (buttonId == 0) {
            preDragMousePos = mousePos
            updateValue(mousePos)
        }
    }

    override fun onRelease(mousePos: Vec2f, buttonId: Int) {
        super.onRelease(mousePos, buttonId)
        if (buttonId == 1) {
            if (!listening) {
                listening = true
                componentName = setting.value.toString()
                value = 0.0
            } else {
                onStopListening(false)
            }
        } else if (buttonId == 0 && listening) {
            onStopListening(true)
        }
    }

    override fun onDrag(mousePos: Vec2f, clickPos: Vec2f, buttonId: Int) {
        super.onDrag(mousePos, clickPos, buttonId)
        if (!listening && buttonId == 0) updateValue(mousePos)
    }

    private fun updateValue(mousePos: Vec2f) {
        value = if (!Keyboard.isPressed(Keyboard.KEY_LMENU)) mousePos.x.toDouble() / width.toDouble()
        else (preDragMousePos.x + (mousePos.x - preDragMousePos.x) * 0.1) / width.toDouble()

        val step = if (Keyboard.isPressed(Keyboard.KEY_LMENU)) fineStepDouble else stepDouble
        var roundedValue = MathUtils.round(round((value * range + (setting.range.start as Number).toDouble()) / step) * step, places)
        if (abs(roundedValue) == 0.0) roundedValue = 0.0

        setting.setValue(roundedValue)
    }

    override fun onKeyInput(keyCode: Int, keyState: Boolean) {
        super.onKeyInput(keyCode, keyState)
        if (keyState) {
            when (keyCode) {
                Keyboard.KEY_RETURN, Keyboard.KEY_NUMPADENTER -> {
                    onStopListening(true)
                }
                Keyboard.KEY_BACK, Keyboard.KEY_DELETE -> {
                    componentName = componentName.substring(0, max(componentName.length - 1, 0))
                    if (componentName.isBlank()) componentName = "0"
                }
            }
        }
    }

    override fun onCharTyped(typedChar: Char) {
        super.onCharTyped(typedChar)
        if (listening && isNumber(typedChar)) {
            if (componentName == "0" && (typedChar.isDigit() || typedChar == '-')) {
                componentName = ""
            }
            componentName += typedChar
        }
    }

    private fun isNumber(char: Char) =
        char.isDigit()
            || char == '-'
            || char == '.'
            || char.equals('e', true)

    override fun onTick() {
        super.onTick()
        if (mouseState != MouseState.DRAG && !listening) {
            val min = (setting.range.start as Number).toDouble()
            var flooredValue = floor((value * range + (setting.range.start as Number).toDouble()) / stepDouble) * stepDouble
            if (abs(flooredValue) == 0.0) flooredValue = 0.0

            if (abs(flooredValue - settingValueDouble) >= stepDouble) {
                value = ((setting.value as Number).toDouble() - min) / range
            }
        }
    }

    override fun onRender(vertexHelper: VertexHelper, absolutePos: Vec2f) {
        val valueText = setting.toString()
        protectedWidth = FontRenderAdapter.getWidth(valueText, 0.75f).toDouble()

        super.onRender(vertexHelper, absolutePos)
        if (!listening) {
            val posX = (renderWidth - protectedWidth - 2.0f).toFloat()
            val posY = renderHeight - 2.0f - FontRenderAdapter.getFontHeight(0.75f)
            FontRenderAdapter.draw(valueText, posX, posY, color = GuiColors.text, scale = 0.75f)
        }
    }
}