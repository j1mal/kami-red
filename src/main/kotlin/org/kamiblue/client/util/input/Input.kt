package org.kamiblue.client.util.input

import org.kamiblue.client.util.compat.*

import net.minecraft.client.MinecraftClient
import net.minecraft.client.util.InputUtil
import org.lwjgl.glfw.GLFW

/**
 * Small LWJGL 2 style facade over GLFW so the original KAMI Blue input code keeps working on 1.16.5.
 *
 * Key codes are GLFW key codes. [KEY_NONE] (0) is used as "unbound".
 * Event state (getEventKey etc.) is set by the keyboard / mouse mixins right before the input events are posted.
 */
object Keyboard {
    const val KEY_NONE = 0
    const val KEYBOARD_SIZE = GLFW.GLFW_KEY_LAST + 1

    const val KEY_ESCAPE = GLFW.GLFW_KEY_ESCAPE
    const val KEY_BACK = GLFW.GLFW_KEY_BACKSPACE
    const val KEY_TAB = GLFW.GLFW_KEY_TAB
    const val KEY_RETURN = GLFW.GLFW_KEY_ENTER
    const val KEY_NUMPADENTER = GLFW.GLFW_KEY_KP_ENTER
    const val KEY_DELETE = GLFW.GLFW_KEY_DELETE
    const val KEY_UP = GLFW.GLFW_KEY_UP
    const val KEY_DOWN = GLFW.GLFW_KEY_DOWN
    const val KEY_LEFT = GLFW.GLFW_KEY_LEFT
    const val KEY_RIGHT = GLFW.GLFW_KEY_RIGHT
    const val KEY_PRIOR = GLFW.GLFW_KEY_PAGE_UP
    const val KEY_NEXT = GLFW.GLFW_KEY_PAGE_DOWN
    const val KEY_HOME = GLFW.GLFW_KEY_HOME
    const val KEY_END = GLFW.GLFW_KEY_END
    const val KEY_LSHIFT = GLFW.GLFW_KEY_LEFT_SHIFT
    const val KEY_RSHIFT = GLFW.GLFW_KEY_RIGHT_SHIFT
    const val KEY_LCONTROL = GLFW.GLFW_KEY_LEFT_CONTROL
    const val KEY_RCONTROL = GLFW.GLFW_KEY_RIGHT_CONTROL
    const val KEY_LMENU = GLFW.GLFW_KEY_LEFT_ALT
    const val KEY_RMENU = GLFW.GLFW_KEY_RIGHT_ALT
    const val KEY_LMETA = GLFW.GLFW_KEY_LEFT_SUPER
    const val KEY_RMETA = GLFW.GLFW_KEY_RIGHT_SUPER
    const val KEY_F3 = GLFW.GLFW_KEY_F3
    const val KEY_Y = GLFW.GLFW_KEY_Y

    private val nameToKey: Map<String, Int> by lazy {
        val map = HashMap<String, Int>()
        for (key in 0 until KEYBOARD_SIZE) {
            val name = getKeyName(key)
            if (name != "NONE" && !map.containsKey(name)) map[name] = key
        }
        map
    }

    // Event state, updated by MixinKeyboard
    private var eventKeyValue = KEY_NONE
    private var eventKeyStateValue = false
    private var eventCharacterValue = 0.toChar()

    @JvmStatic
    fun setEvent(key: Int, pressed: Boolean, char: Char = 0.toChar()) {
        eventKeyValue = key
        eventKeyStateValue = pressed
        eventCharacterValue = char
    }

    @JvmStatic fun getEventKey() = eventKeyValue
    @JvmStatic fun getEventKeyState() = eventKeyStateValue
    @JvmStatic fun getEventCharacter() = eventCharacterValue

    @JvmStatic
    fun isPressed(key: Int): Boolean {
        if (key <= KEY_NONE) return false
        val handle = MinecraftClient.getInstance().window.handle
        return InputUtil.isKeyPressed(handle, key)
    }

    @JvmStatic
    fun enableRepeatEvents(enable: Boolean) {
        MinecraftClient.getInstance().keyboard.setRepeatEvents(enable)
    }

    /** Returns an upper case name for a GLFW key code, similar to LWJGL 2 key names (e.g. "A", "F3", "LSHIFT") */
    @JvmStatic
    fun getKeyName(key: Int): String {
        if (key <= KEY_NONE) return "NONE"
        return when (key) {
            KEY_LSHIFT -> "LSHIFT"
            KEY_RSHIFT -> "RSHIFT"
            KEY_LCONTROL -> "LCONTROL"
            KEY_RCONTROL -> "RCONTROL"
            KEY_LMENU -> "LMENU"
            KEY_RMENU -> "RMENU"
            KEY_LMETA -> "LMETA"
            KEY_RMETA -> "RMETA"
            KEY_RETURN -> "RETURN"
            KEY_BACK -> "BACK"
            KEY_PRIOR -> "PRIOR"
            KEY_NEXT -> "NEXT"
            else -> {
                val glfwName = try {
                    GLFW.glfwGetKeyName(key, 0)
                } catch (e: Throwable) {
                    null
                }
                if (glfwName != null && glfwName.isNotBlank()) {
                    glfwName.uppercase()
                } else {
                    try {
                        // e.g. "key.keyboard.f3" -> "F3"
                        InputUtil.Type.KEYSYM.createFromCode(key).translationKey
                            .removePrefix("key.keyboard.")
                            .replace('.', '_')
                            .uppercase()
                    } catch (e: Throwable) {
                        "NONE"
                    }
                }
            }
        }
    }

    @JvmStatic
    fun getKeyIndex(name: String): Int {
        return nameToKey[name.uppercase()] ?: KEY_NONE
    }
}

object Mouse {
    private var eventButtonValue = -1
    private var eventButtonStateValue = false
    private var eventDWheelValue = 0

    @JvmStatic
    fun setEvent(button: Int, pressed: Boolean, wheel: Int = 0) {
        eventButtonValue = button
        eventButtonStateValue = pressed
        eventDWheelValue = wheel
    }

    @JvmStatic fun getEventButton() = eventButtonValue
    @JvmStatic fun getEventButtonState() = eventButtonStateValue
    @JvmStatic fun getEventDWheel() = eventDWheelValue

    @JvmStatic
    fun isButtonDown(button: Int): Boolean {
        val handle = MinecraftClient.getInstance().window.handle
        return GLFW.glfwGetMouseButton(handle, button) == GLFW.GLFW_PRESS
    }

    /** X in framebuffer pixels, origin left (same as LWJGL 2) */
    @JvmStatic
    fun getX(): Int {
        val mc = MinecraftClient.getInstance()
        return (mc.mouse.x * mc.window.framebufferWidth / mc.window.width.coerceAtLeast(1)).toInt()
    }

    /** Y in framebuffer pixels, origin bottom (same as LWJGL 2) */
    @JvmStatic
    fun getY(): Int {
        val mc = MinecraftClient.getInstance()
        val y = (mc.mouse.y * mc.window.framebufferHeight / mc.window.height.coerceAtLeast(1)).toInt()
        return mc.window.framebufferHeight - y - 1
    }
}

object Display {
    private var title = "Minecraft"

    @JvmStatic
    fun setTitle(newTitle: String) {
        title = newTitle
        GLFW.glfwSetWindowTitle(MinecraftClient.getInstance().window.handle, newTitle)
    }

    @JvmStatic
    fun getTitle() = title

    @JvmStatic
    fun getWidth() = MinecraftClient.getInstance().window.framebufferWidth

    @JvmStatic
    fun getHeight() = MinecraftClient.getInstance().window.framebufferHeight
}
