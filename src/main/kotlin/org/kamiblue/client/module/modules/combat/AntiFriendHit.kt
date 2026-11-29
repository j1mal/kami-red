package org.kamiblue.client.module.modules.combat

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.player.PlayerEntity
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket
import org.kamiblue.client.event.events.PacketEvent
import org.kamiblue.client.manager.managers.FriendManager
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.event.listener.listener

internal object AntiFriendHit : Module(
    name = "AntiFriendHit",
    description = "Don't hit your friends",
    category = Category.COMBAT
) {
    init {
        listener<PacketEvent.Send> {
            if (it.packet !is PlayerInteractEntityC2SPacket || it.packet.type != PlayerInteractEntityC2SPacket.InteractionType.ATTACK) return@listener
            val entity = mc.world?.let { world -> it.packet.getEntity(world) } ?: return@listener
            if (entity is PlayerEntity && FriendManager.isFriend(entity.entityName)) {
                it.cancel()
            }
        }
    }
}