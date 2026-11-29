package org.kamiblue.client.gui

import org.kamiblue.client.util.compat.*

import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.text.LiteralText
import net.minecraft.client.util.Window
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.util.Identifier
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.events.RenderOverlayEvent
import org.kamiblue.client.gui.rgui.WindowComponent
import org.kamiblue.client.gui.rgui.windows.ColorPicker
import org.kamiblue.client.gui.rgui.windows.SettingWindow
import org.kamiblue.client.mixin.extension.listShaders
import org.kamiblue.client.module.modules.client.ClickGUI
import org.kamiblue.client.module.modules.client.GuiColors
import org.kamiblue.client.util.TimedFlag
import org.kamiblue.client.util.Wrapper
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.graphics.*
import org.kamiblue.client.util.graphics.font.FontRenderAdapter
import org.kamiblue.client.util.math.Vec2d
import org.kamiblue.client.util.math.Vec2f
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.client.util.input.Keyboard
import org.kamiblue.client.util.input.Mouse
import org.lwjgl.opengl.GL11.*
import java.util.*
import kotlin.collections.HashMap
import kotlin.math.min

abstract class AbstractKamiGui<S : SettingWindow<*>, E : Any> : Screen(LiteralText("KAMI Blue")) {

    protected val mc: MinecraftClient get() = Wrapper.minecraft

    open val alwaysTicking = false

    // Window
    val windowList = LinkedHashSet<WindowComponent>()
    private var lastClickedWindow: WindowComponent? = null
    private var hoveredWindow: WindowComponent? = null
        set(value) {
            if (value == field) return
            field?.onLeave(getRealMousePos())
            value?.onHover(getRealMousePos())
            field = value
        }
    private val settingMap = HashMap<E, S>()
    protected var settingWindow: S? = null

    // Mouse
    private var lastEventButton = -1
    private var lastClickPos = Vec2f(0.0f, 0.0f)

    // Searching
    protected var typedString = ""
    protected var lastTypedTime = 0L
    protected var prevStringWidth = 0.0f
    protected var stringWidth = 0.0f
        set(value) {
            prevStringWidth = renderStringPosX
            field = value
        }
    private val renderStringPosX
        get() = AnimationUtils.exponent(AnimationUtils.toDeltaTimeFloat(lastTypedTime), 250.0f, prevStringWidth, stringWidth)
    val searching
        get() = typedString.isNotEmpty()

    // PostProcessShader
    private val blurShader = ShaderHelper(Identifier("shaders/post/kawase_blur_6.json"), "final")

    // Animations
    private var displayed = TimedFlag(false)
    private val fadeMultiplier
        get() = if (displayed.value) {
            if (ClickGUI.fadeInTime > 0.0f) {
                AnimationUtils.exponentInc(AnimationUtils.toDeltaTimeFloat(displayed.lastUpdateTime), ClickGUI.fadeInTime * 1000.0f)
            } else {
                1.0f
            }
        } else {
            if (ClickGUI.fadeOutTime > 0.0f) {
                AnimationUtils.exponentDec(AnimationUtils.toDeltaTimeFloat(displayed.lastUpdateTime), ClickGUI.fadeOutTime * 1000.0f)
            } else {
                0.0f
            }
        }


    init {
        windowList.add(ColorPicker)

        safeListener<TickEvent.ClientTickEvent> { event ->
            if (event.phase != TickEvent.Phase.START) return@safeListener

            blurShader.shader?.let {
                val multiplier = ClickGUI.blur * fadeMultiplier
                for (shader in it.listShaders) {
                    shader.program.getUniformByNameOrDummy("multiplier").set(multiplier)
                }
            }

            if (displayed.value || alwaysTicking) {
                for (window in windowList) window.onTick()
            }
        }

        safeListener<RenderOverlayEvent>(-69420) {
            if (!displayed.value && fadeMultiplier > 0.0f) {
                drawGui(mc.tickDelta)
            }
        }
    }

    fun displaySettingWindow(element: E) {
        val mousePos = getRealMousePos()

        settingMap.getOrPut(element) {
            newSettingWindow(element, mousePos)
        }.apply {
            lastClickedWindow = this
            settingWindow = this
            windowList.add(this)

            val screenWidth = mc.window.framebufferWidth / ClickGUI.getScaleFactorFloat()
            val screenHeight = mc.window.framebufferHeight / ClickGUI.getScaleFactorFloat()

            posX = if (mousePos.x + this.width <= screenWidth) {
                mousePos.x
            } else {
                mousePos.x - this.width
            }

            posY = min(mousePos.y, screenHeight - this.height)

            onGuiInit()
            onDisplayed()
        }
    }

    abstract fun newSettingWindow(element: E, mousePos: Vec2f): S

    // DrawableHelper init
    open fun onDisplayed() {
        lastClickedWindow = null
        lastEventButton = -1

        displayed.value = true

        for (window in windowList) window.onDisplayed()
    }

    override fun init() {
        super.init()

        val scaledResolution = mc.window
        width = scaledResolution.scaledWidth + 16
        height = scaledResolution.scaledHeight + 16

        for (window in windowList) window.onGuiInit()
    }

    override fun removed() {
        lastClickedWindow = null
        hoveredWindow = null

        typedString = ""
        lastTypedTime = 0L

        displayed.value = false

        for (window in windowList) window.onClosed()
        updateSettingWindow()
    }
    // End of gui init


    // Mouse input
    override fun mouseMoved(mouseX: Double, mouseY: Double) {
        val mousePos = getRealMousePos()
        if (lastEventButton == -1) {
            hoveredWindow = windowList.lastOrNull { it.isInWindow(mousePos) }
        }
        hoveredWindow?.onMouseInput(mousePos)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val mousePos = getRealMousePos()
        lastClickPos = mousePos
        lastEventButton = button
        hoveredWindow = windowList.lastOrNull { it.isInWindow(mousePos) }

        hoveredWindow?.onMouseInput(mousePos)
        with(hoveredWindow) {
            this?.onClick(lastClickPos, button)
            lastClickedWindow = this
        }
        updateWindowOrder()
        updateSettingWindow()
        return true
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val mousePos = getRealMousePos()
        lastEventButton = -1

        hoveredWindow?.onMouseInput(mousePos)
        hoveredWindow?.onRelease(mousePos, button)
        updateWindowOrder()
        updateSettingWindow()
        return true
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, deltaX: Double, deltaY: Double): Boolean {
        val mousePos = getRealMousePos()
        hoveredWindow?.onDrag(mousePos, lastClickPos, button)
        return true
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, amount: Double): Boolean {
        val mousePos = getRealMousePos()
        hoveredWindow?.onMouseInput(mousePos)
        return true
    }

    private fun updateSettingWindow() {
        settingWindow?.let {
            if (lastClickedWindow != it && lastClickedWindow != ColorPicker) {
                it.onClosed()
                windowList.remove(it)
                settingWindow = null
            }
        }
    }

    private fun updateWindowOrder() {
        val cacheList = windowList.sortedBy { it.lastActiveTime }
        windowList.clear()
        windowList.addAll(cacheList)
    }
    // End of mouse input

    // Keyboard input
    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        hoveredWindow?.onKeyInput(keyCode, true)
        if (settingWindow != hoveredWindow) settingWindow?.onKeyInput(keyCode, true)

        if (settingWindow?.listeningChild == null && (keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE)) {
            typedString = ""
            lastTypedTime = 0L
            stringWidth = 0.0f
            prevStringWidth = 0.0f
        }

        if (keyCode == Keyboard.KEY_ESCAPE && settingWindow?.listeningChild != null) return true
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        hoveredWindow?.onKeyInput(keyCode, false)
        if (settingWindow != hoveredWindow) settingWindow?.onKeyInput(keyCode, false)
        return true
    }

    override fun charTyped(typedChar: Char, modifiers: Int): Boolean {
        hoveredWindow?.onCharTyped(typedChar)
        if (settingWindow != hoveredWindow) settingWindow?.onCharTyped(typedChar)
        if (settingWindow?.listeningChild != null) return true
        if (typedChar.isLetter() || typedChar == ' ') {
            typedString += typedChar
            stringWidth = FontRenderAdapter.getWidth(typedString, 2.0f)
            lastTypedTime = System.currentTimeMillis()
        }
        return true
    }
    // End of keyboard input

    // Rendering
    final override fun render(matrices: MatrixStack, mouseX: Int, mouseY: Int, partialTicks: Float) {
        drawGui(partialTicks)
    }

    fun drawGui(partialTicks: Float) {
        val scale = ClickGUI.getScaleFactorFloat()
        val scaledResolution = mc.window
        val multiplier = fadeMultiplier
        val vertexHelper = VertexHelper(GlStateUtils.useVbo())

        drawBackground(vertexHelper, partialTicks)

        GlStateUtils.rescaleKami()
        glTranslatef(0.0f, -(mc.window.framebufferHeight / scale * (1.0f - multiplier)), 0.0f)
        drawWindows(vertexHelper)

        GlStateUtils.rescaleMc()
        glTranslatef(0.0f, -(scaledResolution.scaledHeight * (1.0f - multiplier)), 0.0f)
        drawTypedString()

        GlStateUtils.depth(false)
    }

    private fun drawBackground(vertexHelper: VertexHelper, partialTicks: Float) {
        // Blur effect
        if (ClickGUI.blur > 0.0f) {
            glPushMatrix()
            blurShader.shader?.render(partialTicks)
            mc.framebuffer.beginWrite(true)
            blurShader.getFrameBuffer("final")?.draw(mc.window.framebufferWidth, mc.window.framebufferHeight, false)
            glPopMatrix()
        }

        // Darkened background
        if (ClickGUI.darkness > 0.0f) {
            GlStateUtils.rescaleActual()
            val color = ColorHolder(0, 0, 0, (ClickGUI.darkness * 255.0f * fadeMultiplier).toInt())
            RenderUtils2D.drawRectFilled(vertexHelper, posEnd = Vec2d(mc.window.framebufferWidth.toDouble(), mc.window.framebufferHeight.toDouble()), color = color)
        }
    }

    private fun drawWindows(vertexHelper: VertexHelper) {
        RenderSystem.blendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

        drawEachWindow {
            it.onRender(vertexHelper, Vec2f(it.renderPosX, it.renderPosY))
        }

        drawEachWindow {
            it.onPostRender(vertexHelper, Vec2f(it.renderPosX, it.renderPosY))
        }

        RenderSystem.blendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ZERO)
    }

    private fun drawEachWindow(renderBlock: (WindowComponent) -> Unit) {
        for (window in windowList) {
            if (!window.visible) continue
            glPushMatrix()
            glTranslatef(window.renderPosX, window.renderPosY, 0.0f)
            renderBlock(window)
            glPopMatrix()
        }
    }

    private fun drawTypedString() {
        if (typedString.isNotBlank() && System.currentTimeMillis() - lastTypedTime <= 5000L) {
            val scaledResolution = mc.window
            val posX = scaledResolution.scaledWidth / 2.0f - renderStringPosX / 2.0f
            val posY = scaledResolution.scaledHeight / 2.0f - FontRenderAdapter.getFontHeight(2.0f) / 2.0f
            val color = GuiColors.text
            color.a = AnimationUtils.halfSineDec(AnimationUtils.toDeltaTimeFloat(lastTypedTime), 5000.0f, 0.0f, 255.0f).toInt()
            FontRenderAdapter.draw(typedString, posX, posY, color = color, scale = 2.0f)
        }
    }
    // End of rendering

    override fun isPauseScreen(): Boolean {
        return false
    }

    companion object {
        fun getRealMousePos(): Vec2f {
            val scaleFactor = ClickGUI.getScaleFactorFloat()
            return Vec2f(
                Mouse.getX() / scaleFactor - 1.0f,
                (Wrapper.minecraft.window.framebufferHeight - 1 - Mouse.getY()) / scaleFactor
            )
        }
    }
}