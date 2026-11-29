package org.kamiblue.client.module.modules.combat

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.Entity
import net.minecraft.entity.player.PlayerEntity
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.event.events.ConnectionEvent
import org.kamiblue.client.event.events.PlayerAttackEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.module.modules.misc.FakePlayer
import org.kamiblue.client.util.math.Vec2d
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.event.listener.listener
import kotlin.math.abs

internal object AntiBot : Module(
    name = "AntiBot",
    description = "Avoid attacking fake players",
    category = Category.COMBAT,
    alwaysListening = true
) {
    private val tabList = setting("Tab List", true)
    private val ping = setting("Ping", true)
    private val hp = setting("HP", true)
    private val sleeping = setting("Sleeping", false)
    private val hoverOnTop = setting("Hover On Top", true)
    private val ticksExists = setting("Ticks Exists", 200, 0..500, 10)

    private val botSet = HashSet<PlayerEntity>()

    init {
        listener<ConnectionEvent.Disconnect> {
            botSet.clear()
        }

        listener<PlayerAttackEvent> {
            if (isEnabled && botSet.contains(it.entity)) it.cancel()
        }

        safeListener<TickEvent.ClientTickEvent> {
            val cacheSet = HashSet<PlayerEntity>()
            for (entity in world.entities) {
                if (entity !is PlayerEntity) continue
                if (entity == player) continue
                if (!isBot(entity)) continue
                cacheSet.add(entity)
            }
            botSet.removeIf { !cacheSet.contains(it) }
            botSet.addAll(cacheSet)
        }
    }

    fun isBot(entity: Entity) = isEnabled && entity is PlayerEntity && botSet.contains(entity)

    private fun SafeClientEvent.isBot(entity: PlayerEntity) = entity.name == player.name
        || entity.entityName == FakePlayer.playerName
        || tabList.value && connection.getPlayerListEntry(entity.uuid) == null
        || ping.value && connection.getPlayerListEntry(entity.uuid)?.responseTime ?: -1 <= 0
        || hp.value && entity.health !in 0f..20f
        || sleeping.value && entity.isSleeping && !entity.onGround
        || hoverOnTop.value && hoverCheck(entity)
        || entity.age < ticksExists.value

    private fun SafeClientEvent.hoverCheck(entity: PlayerEntity): Boolean {
        val distXZ = Vec2d(entity.x, entity.z).minus(player.x, player.z).lengthSquared()
        return distXZ < 16 && entity.y - player.y > 2.0 && abs(entity.y - entity.prevY) < 0.1
    }
}
