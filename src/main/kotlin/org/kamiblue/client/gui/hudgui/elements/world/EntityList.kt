package org.kamiblue.client.gui.hudgui.elements.world

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.Entity
import net.minecraft.entity.*
import net.minecraft.entity.decoration.*
import net.minecraft.entity.vehicle.*
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.entity.projectile.thrown.EggEntity
import net.minecraft.entity.projectile.thrown.SnowballEntity
import net.minecraft.entity.projectile.WitherSkullEntity
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.gui.hudgui.LabelHud
import org.kamiblue.client.util.AsyncCachedValue
import org.kamiblue.client.util.EntityUtils.isHostile
import org.kamiblue.client.util.EntityUtils.isNeutral
import org.kamiblue.client.util.EntityUtils.isPassive
import org.kamiblue.client.util.items.originalName
import org.kamiblue.client.util.threads.runSafe
import java.util.*

internal object EntityList : LabelHud(
    name = "EntityList",
    category = Category.WORLD,
    description = "List of entities nearby"
) {

    private val item by setting("Items", true)
    private val passive by setting("Passive Mobs", true)
    private val neutral by setting("Neutral Mobs", true)
    private val hostile by setting("Hostile Mobs", true)
    private val maxEntries by setting("Max Entries", 8, 4..32, 1)
    private val range by setting("Range", 64, 16..256, 16, fineStep = 1)

    private val cacheMap by AsyncCachedValue(50L) {
        val map = TreeMap<String, Int>()

        runSafe {
            for (entity in world.entities.toList()) {
                if (entity == null) continue
                if (entity == player || entity == mc.cameraEntity) continue

                if (!item && entity is ItemEntity) continue
                if (!passive && entity.isPassive) continue
                if (!neutral && entity.isNeutral) continue
                if (!hostile && entity.isHostile) continue

                if (player.distanceTo(entity) > range) continue

                val name = entity.entityListName

                if (entity is ItemEntity) {
                    map[name] = map.getOrDefault(name, 0) + entity.stack.count
                } else {
                    map[name] = map.getOrDefault(name, 0) + 1
                }
            }
        }

        remainingEntries = map.size - maxEntries
        map.entries.take(maxEntries)
    }
    private var remainingEntries = 0

    override fun SafeClientEvent.updateText() {
        for ((name, count) in cacheMap) {
            displayText.add(name, primaryColor)
            displayText.addLine("x$count", secondaryColor)
        }
        if (remainingEntries > 0) {
            displayText.addLine("...and $remainingEntries more")
        }
    }

    private val Entity.entityListName: String
        get() = when (this) {
            is PlayerEntity -> {
                "Player"
            }
            is ItemEntity -> {
                this.stack.originalName
            }
            is WitherSkullEntity -> {
                "Wither skull"
            }
            is EndCrystalEntity -> {
                "End crystal"
            }
            is net.minecraft.entity.projectile.thrown.EnderPearlEntity -> {
                "Thrown ender pearl"
            }
            is AbstractMinecartEntity -> {
                "Minecart"
            }
            is ItemFrameEntity -> {
                "Item frame"
            }
            is EggEntity -> {
                "Thrown egg"
            }
            is SnowballEntity -> {
                "Thrown snowball"
            }
            else -> {
                this.name.string
            }
        }
}
