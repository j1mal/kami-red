package org.kamiblue.client.event

import org.kamiblue.client.util.compat.*

import net.minecraft.client.util.math.MatrixStack
import org.kamiblue.client.KamiMod
import org.kamiblue.client.command.CommandManager
import org.kamiblue.client.event.events.*
import org.kamiblue.client.gui.mc.KamiGuiChat
import org.kamiblue.client.module.ModuleManager
import org.kamiblue.client.util.Wrapper
import org.kamiblue.client.util.graphics.KamiTessellator
import org.kamiblue.client.util.graphics.ProjectionUtils
import org.kamiblue.client.util.input.Keyboard
import org.kamiblue.client.util.input.Mouse
import org.kamiblue.client.util.text.MessageDetection
import org.lwjgl.glfw.GLFW

/**
 * Replaces the original ForgeEventProcessor. Our mixins call these hooks, which translate them into KAMI Blue events.
 */
object FabricEventProcessor {
    private val mc get() = Wrapper.minecraft
    private var prevWidth = -1
    private var prevHeight = -1

    @JvmStatic
    fun onTick(start: Boolean) {
        if (!KamiMod.ready) return
        val phase = if (start) TickEvent.Phase.START else TickEvent.Phase.END
        mc.profiler.push(if (start) "kbTickPre" else "kbTickPost")

        KamiEventBus.postProfiler(TickEvent.ClientTickEvent(phase))

        if (!start) {
            val width = mc.window.framebufferWidth
            val height = mc.window.framebufferHeight
            if (prevWidth != width || prevHeight != height) {
                prevWidth = width
                prevHeight = height
                KamiEventBus.post(ResolutionUpdateEvent(width, height))
            }
        }

        mc.profiler.pop()
    }

    /** Called at the end of world rendering, with the camera transform of the world matrix stack */
    @JvmStatic
    fun onWorldRender(matrices: MatrixStack, tickDelta: Float) {
        if (!KamiMod.ready) return
        ProjectionUtils.updateMatrix(matrices)
        KamiTessellator.worldMatrix = matrices
        KamiTessellator.prepareGL()
        KamiEventBus.post(RenderWorldEvent(matrices, tickDelta))
        KamiTessellator.releaseGL()
        KamiTessellator.worldMatrix = null
    }

    @JvmStatic
    fun onRenderHud(matrices: MatrixStack, tickDelta: Float) {
        if (!KamiMod.ready) return
        KamiEventBus.post(RenderGameOverlayEvent.Post(RenderGameOverlayEvent.ElementType.ALL, matrices, tickDelta))
    }

    /** Returns true if the element should be cancelled */
    @JvmStatic
    fun onRenderHudElementPre(type: RenderGameOverlayEvent.ElementType, matrices: MatrixStack?, tickDelta: Float): Boolean {
        if (!KamiMod.ready) return false
        val event = RenderGameOverlayEvent.Pre(type, matrices, tickDelta)
        KamiEventBus.post(event)
        return event.cancelled
    }

    @JvmStatic
    fun onKey(key: Int, scanCode: Int, action: Int, modifiers: Int) {
        if (!KamiMod.ready || key == GLFW.GLFW_KEY_UNKNOWN) return
        val pressed = action != GLFW.GLFW_RELEASE
        Keyboard.setEvent(key, pressed)

        // Only fire on initial press, like LWJGL 2 without repeat events.
        // Forge only fired KeyInputEvent in game (no screen open), keep that so binds don't fire while typing.
        if (action != GLFW.GLFW_PRESS || mc.currentScreen != null) return

        KamiEventBus.post(InputEvent.KeyInputEvent(key, scanCode, action, modifiers))
        ModuleManager.onBind(key)
    }

    /** Typed characters, used to open the KAMI Blue chat with the command prefix */
    @JvmStatic
    fun onChar(codePoint: Int) {
        if (!KamiMod.ready || mc.currentScreen != null || mc.world == null) return
        if (mc.options.keySneak.isPressed) return

        val prefix = CommandManager.prefix
        val typedChar = String(Character.toChars(codePoint))
        if (prefix.length == 1 && typedChar.equals(prefix, true)) {
            mc.openScreen(KamiGuiChat(prefix))
        }
    }

    @JvmStatic
    fun onMouseButton(button: Int, action: Int, modifiers: Int) {
        if (!KamiMod.ready) return
        Mouse.setEvent(button, action == GLFW.GLFW_PRESS)
        if (mc.currentScreen == null) {
            KamiEventBus.post(InputEvent.MouseInputEvent(button, action, modifiers))
        }
    }

    @JvmStatic
    fun onMouseScroll(amount: Double) {
        Mouse.setEvent(-1, false, (amount * 120).toInt())
    }

    /**
     * Called when the player sends a chat message.
     * @return true if the message was a KAMI Blue command and should not be sent to the server
     */
    @JvmStatic
    fun onChatSent(message: String): Boolean {
        if (!KamiMod.ready) return false
        if (MessageDetection.Command.KAMI_BLUE detect message) {
            CommandManager.runCommand(message.removePrefix(CommandManager.prefix))
            return true
        }
        return false
    }

    @JvmStatic
    fun onConnect() {
        KamiEventBus.post(ConnectionEvent.Connect())
    }

    @JvmStatic
    fun onDisconnect() {
        KamiEventBus.post(ConnectionEvent.Disconnect())
    }
}
