package org.kamiblue.client.module.modules.movement

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.Entity
import net.minecraft.entity.vehicle.BoatEntity
import net.minecraft.entity.passive.*
import net.minecraft.entity.mob.*
import net.minecraft.entity.mob.*
import net.minecraft.util.Hand
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.TickTimer
import org.kamiblue.client.util.TimeUnit
import org.kamiblue.client.util.threads.safeListener

internal object AutoRemount : Module(
    name = "AutoRemount",
    description = "Automatically remounts your horse",
    category = Category.MOVEMENT
) {
    private val boat by setting("Boats", true)
    private val horse by setting("Horse", true)
    private val skeletonHorse by setting("Skeleton Horse", true)
    private val donkey by setting("Donkey", true)
    private val mule by setting("Mule", true)
    private val pig by setting("Pig", true)
    private val llama by setting("Llama", true)
    private val range by setting("Range", 2.0f, 1.0f..5.0f, 0.5f)
    private val remountDelay by setting("Remount Delay", 5, 0..10, 1)

    private val remountTimer = TickTimer(TimeUnit.TICKS)

    init {
        safeListener<TickEvent.ClientTickEvent> {
            // we don't need to do anything if we're already riding.
            if (player.hasVehicle()) {
                remountTimer.reset()
                return@safeListener
            }

            if (remountTimer.tick(remountDelay)) {
                world.entities.asSequence()
                    .filter(::isValidEntity)
                    .minByOrNull { player.squaredDistanceTo(it) }
                    ?.let {
                        if (player.distanceTo(it) < range) {
                            playerController.interactEntity(player, it, Hand.MAIN_HAND)
                        }
                    }
            }
        }
    }

    private fun isValidEntity(entity: Entity): Boolean {
        return boat && entity is BoatEntity
            || entity is AnimalEntity && !entity.isBaby // FBI moment
            && (horse && entity is HorseEntity
            || skeletonHorse && entity is net.minecraft.entity.mob.SkeletonHorseEntity
            || donkey && entity is net.minecraft.entity.passive.DonkeyEntity
            || mule && entity is net.minecraft.entity.passive.MuleEntity
            || pig && entity is PigEntity && entity.isSaddled
            || llama && entity is LlamaEntity)
    }
}