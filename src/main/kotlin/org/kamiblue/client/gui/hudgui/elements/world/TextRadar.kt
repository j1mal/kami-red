package org.kamiblue.client.gui.hudgui.elements.world

import org.kamiblue.client.util.compat.*

import net.minecraft.entity.player.PlayerEntity
import net.minecraft.entity.effect.StatusEffects
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.gui.hudgui.LabelHud
import org.kamiblue.client.manager.managers.FriendManager
import org.kamiblue.client.module.modules.combat.AntiBot
import org.kamiblue.client.util.AsyncCachedValue
import org.kamiblue.client.util.color.ColorGradient
import org.kamiblue.client.util.color.ColorHolder
import org.kamiblue.client.util.color.DyeColors
import org.kamiblue.client.util.threads.runSafeR
import org.kamiblue.commons.utils.MathUtils

internal object TextRadar : LabelHud(
    name = "TextRadar",
    category = Category.WORLD,
    description = "List of players nearby"
) {

    private val health by setting("Health", true)
    private val ping by setting("Ping", false)
    private val combatPotion by setting("Combat StatusEffect", true)
    private val distance by setting("Distance", true)
    private val friend by setting("Friend", true)
    private val maxEntries by setting("Max Entries", 8, 4..32, 1)
    private val range by setting("Range", 64, 16..256, 2)

    private val healthColorGradient = ColorGradient(
        0.0f to ColorHolder(180, 20, 20),
        10.0f to ColorHolder(240, 220, 20),
        20.0f to ColorHolder(20, 232, 20)
    )

    private val pingColorGradient = ColorGradient(
        0f to ColorHolder(101, 101, 101),
        0.1f to ColorHolder(20, 232, 20),
        20f to ColorHolder(20, 232, 20),
        150f to ColorHolder(20, 232, 20),
        300f to ColorHolder(150, 0, 0)
    )

    private val cacheList by AsyncCachedValue(50L) {
        runSafeR {
            val list = world.players.toList().asSequence()
                .filter { it != null && !it.removed && it.health > 0.0f }
                .filter { it != player && it != mc.cameraEntity }
                .filter { !AntiBot.isBot(it) }
                .filter { friend || !FriendManager.isFriend(it.entityName) }
                .map { it to player.distanceTo(it) }
                .filter { it.second <= range }
                .sortedBy { it.second }
                .toList()

            remainingEntries = list.size - maxEntries
            list.take(maxEntries)
        } ?: emptyList()
    }
    private var remainingEntries = 0

    override fun SafeClientEvent.updateText() {
        cacheList.forEach {
            addHealth(it.first)
            addName(it.first)
            addPing(it.first)
            addPotion(it.first)
            addDist(it.second)
            displayText.currentLine++
        }
        if (remainingEntries > 0) {
            displayText.addLine("...and $remainingEntries more")
        }
    }

    private fun addHealth(player: PlayerEntity) {
        if (health) {
            val hp = MathUtils.round(player.health, 1).toString()
            displayText.add(hp, healthColorGradient.get(player.health))
        }
    }

    private fun addName(player: PlayerEntity) {
        val color = if (FriendManager.isFriend(player.entityName)) DyeColors.GREEN.color else primaryColor
        displayText.add(player.entityName, color)
    }

    private fun SafeClientEvent.addPing(player: PlayerEntity) {
        if (ping) {
            val ping = connection.getPlayerListEntry(player.uuid)?.responseTime ?: 0
            val color = pingColorGradient.get(ping.toFloat())
            displayText.add("${ping}ms", color)
        }
    }

    private fun addPotion(player: PlayerEntity) {
        if (combatPotion) {
            if (player.hasStatusEffect(StatusEffects.WEAKNESS)) displayText.add("W", secondaryColor)
            if (player.hasStatusEffect(StatusEffects.STRENGTH)) displayText.add("S", secondaryColor)
        }
    }

    private fun addDist(distIn: Float) {
        if (distance) {
            val dist = MathUtils.round(distIn, 1)
            displayText.add(dist.toString(), secondaryColor)
        }
    }
}