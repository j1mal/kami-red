@file:Suppress("unused")

package org.kamiblue.client.event.events

import org.kamiblue.client.util.compat.*

import net.minecraft.client.input.Input
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.entity.LivingEntity
import net.minecraft.item.ItemStack
import net.minecraft.text.Text
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.world.chunk.WorldChunk
import org.kamiblue.client.event.Cancellable
import org.kamiblue.client.event.Event
import org.kamiblue.client.event.ICancellable

/*
 * Replacements for the Forge events the original 1.12.2 client subscribed to.
 * They keep the same names and properties so module code can stay close to the original;
 * they are posted from our own mixins instead of Forge's event bus.
 */

object TickEvent {
    enum class Phase { START, END }

    class ClientTickEvent(val phase: Phase) : Event
}

object InputEvent {
    /** Posted on GLFW key press/release. See [org.kamiblue.client.util.input.Keyboard] for the event state. */
    class KeyInputEvent(val key: Int, val scanCode: Int, val action: Int, val modifiers: Int) : Event

    /** Posted on mouse button press/release. See [org.kamiblue.client.util.input.Mouse] for the event state. */
    class MouseInputEvent(val button: Int, val action: Int, val modifiers: Int) : Event
}

/** Posted after the movement input has been updated from the key binds every tick */
class InputUpdateEvent(val input: Input) : Event

/** Posted when a chat message is received, before it is added to the chat hud */
class ClientChatReceivedEvent(var message: Text) : Event, ICancellable by Cancellable()

object RenderGameOverlayEvent {
    enum class ElementType {
        ALL, HELMET, PORTAL, CROSSHAIRS, BOSSHEALTH, ARMOR, HEALTH, FOOD, AIR, HOTBAR, EXPERIENCE, TEXT,
        HEALTHMOUNT, JUMPBAR, CHAT, PLAYER_LIST, DEBUG, POTION_ICONS, SUBTITLES, FPS_GRAPH, VIGNETTE
    }

    class Pre(val type: ElementType, val matrices: MatrixStack?, val tickDelta: Float) : Event, ICancellable by Cancellable()
    class Post(val type: ElementType, val matrices: MatrixStack?, val tickDelta: Float) : Event
}

class RenderBlockOverlayEvent(val overlayType: OverlayType) : Event, ICancellable by Cancellable() {
    enum class OverlayType { FIRE, BLOCK, WATER }
}

object PlayerInteractEvent {
    class LeftClickBlock(val pos: BlockPos, val face: Direction) : Event, ICancellable by Cancellable()
}

typealias LeftClickBlock = PlayerInteractEvent.LeftClickBlock

object LivingEntityUseItemEvent {
    class Tick(val entity: LivingEntity, val item: ItemStack, var duration: Int) : Event, ICancellable by Cancellable()
}

object EntityViewRenderEvent {
    class FogColors(var red: Float, var green: Float, var blue: Float) : Event
}

object ChunkEvent {
    class Unload(val chunk: WorldChunk) : Event
}

/** Note block instruments as named by Forge 1.12.2 (used by NoteBot settings) */
object NoteBlockEvent {
    enum class Instrument {
        PIANO, BASSDRUM, SNARE, CLICKS, BASSGUITAR, FLUTE, BELL, GUITAR, CHIME, XYLOPHONE
    }
}
