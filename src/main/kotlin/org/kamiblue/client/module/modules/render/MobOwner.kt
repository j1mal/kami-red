package org.kamiblue.client.module.modules.render

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.passive.HorseBaseEntity
import net.minecraft.entity.passive.TameableEntity
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.manager.managers.UUIDManager
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.threads.runSafe
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.commons.utils.MathUtils.round
import kotlin.math.pow

internal object MobOwner : Module(
    name = "MobOwner",
    description = "Displays the owner of tamed mobs",
    category = Category.RENDER
) {
    private val speed = setting("Speed", true)
    private val jump = setting("Jump", true)
    private val hp = setting("Health", true)

    private const val invalidText = "Offline or invalid UUID!"

    init {
        safeListener<TickEvent.ClientTickEvent> {
            for (entity in world.entities) {
                /* Non Horse types, such as wolves */
                if (entity is TameableEntity) {
                    val owner = entity.owner
                    if (!entity.isTamed || owner == null) continue

                    entity.isCustomNameVisible = true
                    entity.customName = net.minecraft.text.LiteralText("Owner: " + owner.displayName.string + getHealth(entity))
                }

                if (entity is HorseBaseEntity) {
                    val ownerUUID = entity.ownerUuid
                    if (!entity.isTame || ownerUUID == null) continue

                    val ownerName = UUIDManager.getByUUID(ownerUUID)?.name ?: invalidText
                    entity.isCustomNameVisible = true
                    entity.customName = net.minecraft.text.LiteralText("Owner: " + ownerName + getSpeed(entity) + getJump(entity) + getHealth(entity))
                }
            }
        }

        onDisable {
            runSafe {
                for (entity in world.entities) {
                    if (entity !is HorseBaseEntity) continue

                    try {
                        entity.isCustomNameVisible = false
                    } catch (_: Exception) {
                        // Ignored
                    }
                }
            }
        }
    }

    private fun getSpeed(horse: HorseBaseEntity): String {
        return if (!speed.value) "" else " S: " + round(43.17 * horse.movementSpeed, 2)
    }

    private fun getJump(horse: HorseBaseEntity): String {
        return if (!jump.value) "" else " J: " + round(-0.1817584952 * horse.jumpStrength.pow(3.0) + 3.689713992 * horse.jumpStrength.pow(2.0) + 2.128599134 * horse.jumpStrength - 0.343930367, 2)
    }

    private fun getHealth(horse: HorseBaseEntity): String {
        return if (!hp.value) "" else " HP: " + round(horse.health, 2)
    }

    private fun getHealth(tameable: TameableEntity): String {
        return if (!hp.value) "" else " HP: " + round(tameable.health, 2)
    }
}