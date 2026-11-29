package org.kamiblue.client.event

import org.kamiblue.client.util.compat.*

import net.minecraft.client.network.ClientPlayerEntity
import net.minecraft.client.network.ClientPlayerInteractionManager
import net.minecraft.client.world.ClientWorld
import net.minecraft.client.network.ClientPlayNetworkHandler
import org.kamiblue.client.command.CommandManager
import org.kamiblue.client.util.Wrapper
import org.kamiblue.command.execute.ExecuteEvent
import org.kamiblue.command.execute.IExecuteEvent

abstract class AbstractClientEvent : Event {
    val mc = Wrapper.minecraft
    abstract val world: ClientWorld?
    abstract val player: ClientPlayerEntity?
    abstract val playerController: ClientPlayerInteractionManager?
    abstract val connection: ClientPlayNetworkHandler?
}

open class ClientEvent : AbstractClientEvent() {
    final override val world: ClientWorld? = mc.world
    final override val player: ClientPlayerEntity? = mc.player
    final override val playerController: ClientPlayerInteractionManager? = mc.interactionManager
    final override val connection: ClientPlayNetworkHandler? = mc.networkHandler
}

open class SafeClientEvent internal constructor(
    override val world: ClientWorld,
    override val player: ClientPlayerEntity,
    override val playerController: ClientPlayerInteractionManager,
    override val connection: ClientPlayNetworkHandler
) : AbstractClientEvent()

class ClientExecuteEvent(
    args: Array<String>
) : ClientEvent(), IExecuteEvent by ExecuteEvent(CommandManager, args)

class SafeExecuteEvent internal constructor(
    world: ClientWorld,
    player: ClientPlayerEntity,
    playerController: ClientPlayerInteractionManager,
    connection: ClientPlayNetworkHandler,
    event: ClientExecuteEvent
) : SafeClientEvent(world, player, playerController, connection), IExecuteEvent by event