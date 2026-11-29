package org.kamiblue.client.module.modules.combat

import org.kamiblue.client.util.compat.*

import net.minecraft.client.sound.PositionedSoundInstance
import net.minecraft.client.gui.screen.TitleScreen
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen
import net.minecraft.client.world.ClientWorld
import net.minecraft.entity.mob.CreeperEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.Items
import net.minecraft.sound.SoundEvents
import net.minecraft.text.LiteralText
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.event.SafeClientEvent
import org.kamiblue.client.gui.mc.KamiGuiDisconnected
import org.kamiblue.client.manager.managers.CombatManager
import org.kamiblue.client.manager.managers.FriendManager
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.module.modules.combat.AutoLog.Reasons.*
import org.kamiblue.client.util.EntityUtils.isFakeOrSelf
import org.kamiblue.client.util.combat.CombatUtils.scaledHealth
import org.kamiblue.client.util.items.allSlots
import org.kamiblue.client.util.items.countItem
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.commons.utils.MathUtils
import java.time.LocalTime

internal object AutoLog : Module(
    name = "AutoLog",
    description = "Automatically log when in danger or on low health",
    category = Category.COMBAT,
    alwaysListening = true
) {
    private val disableMode by setting("Disable Mode", DisableMode.ALWAYS)
    private val health by setting("Health", true)
    private val crystals by setting("Crystals", false)
    private val healthAmount by setting("Min Health", 10, 6..36, 1, { health || crystals }, description = "Applies to both the Health and Crystals option")
    private val creeper by setting("Creepers", true)
    private val creeperDistance by setting("Creeper Distance", 5, 1..10, 1, { creeper })
    private val totem by setting("Totem", false)
    private val minTotems by setting("Min Totems", 2, 1..10, 1, { totem })
    private val players by setting("Players", false)
    private val playerDistance by setting("Player Distance", 64, 32..128, 4, { players })
    private val friends by setting("Friends", false, { players })

    @Suppress("UNUSED")
    private enum class DisableMode {
        NEVER, ALWAYS, NOT_PLAYER
    }

    init {
        safeListener<TickEvent.ClientTickEvent>(-1000) {
            if (isDisabled || it.phase != TickEvent.Phase.END) return@safeListener

            when {
                health && player.scaledHealth < healthAmount -> log(HEALTH, num = player.scaledHealth)
                totem && checkTotems() -> log(TOTEM)
                crystals && checkCrystals() -> log(END_CRYSTAL)
                creeper && checkCreeper() -> {
                    /* checkCreeper() does log() */
                }
                players && checkPlayers() -> {
                    /* checkPlayer() does log() */
                }
            }
        }
    }

    private fun SafeClientEvent.checkTotems(): Boolean {
        val slots = player.allSlots
        return slots.any { it.hasStack() }
            && slots.countItem(Items.TOTEM_OF_UNDYING) < minTotems
    }

    private fun SafeClientEvent.checkCrystals(): Boolean {
        val maxSelfDamage = CombatManager.crystalMap.values.maxOfOrNull { it.selfDamage } ?: 0.0f
        return player.scaledHealth - maxSelfDamage < healthAmount
    }

    private fun SafeClientEvent.checkCreeper(): Boolean {
        for (entity in world.entities) {
            if (entity !is CreeperEntity) continue
            if (player.distanceTo(entity) > creeperDistance) continue
            log(CREEPER, MathUtils.round(entity.distanceTo(player), 2).toString())
            return true
        }
        return false
    }

    private fun SafeClientEvent.checkPlayers(): Boolean {
        for (entity in world.entities) {
            if (entity !is PlayerEntity) continue
            if (AntiBot.isBot(entity)) continue
            if (entity.isFakeOrSelf) continue
            if (player.distanceTo(entity) > playerDistance) continue
            if (!friends && FriendManager.isFriend(entity.entityName)) continue
            log(PLAYER, entity.entityName)
            return true
        }
        return false
    }

    private fun SafeClientEvent.log(reason: Reasons, additionalInfo: String = "", num: Float = 0.0f) {
        val reasonText = getReason(reason, additionalInfo, num)
        val screen = getScreen() // do this before disconnecting

        mc.soundManager.play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f))
        world.disconnect()
        mc.disconnect()

        mc.openScreen(KamiGuiDisconnected(reasonText, screen, disableMode == DisableMode.ALWAYS || (disableMode == DisableMode.NOT_PLAYER && reason != PLAYER), LocalTime.now()))
    }

    private fun getScreen() = if (mc.isIntegratedServerRunning) {
        TitleScreen()
    } else {
        MultiplayerScreen(TitleScreen())
    }

    private fun getReason(reason: Reasons, additionalInfo: String, num: Float) = when (reason) {
        HEALTH -> arrayOf("Health went below ${healthAmount}!")
        TOTEM -> arrayOf("Less then ${totemMessage(minTotems)}!")
        CREEPER -> arrayOf("Creeper came near you!", "It was $additionalInfo blocks away")
        PLAYER -> arrayOf("Player $additionalInfo came within $playerDistance blocks range!")
        END_CRYSTAL -> arrayOf("An end crystal was placed too close to you!",
            "It would have done more than ${MathUtils.round(num - healthAmount, 1)} damage!"
        )
    }

    private enum class Reasons {
        HEALTH, TOTEM, CREEPER, PLAYER, END_CRYSTAL
    }

    private fun totemMessage(amount: Int) = if (amount == 1) "one totem" else "$amount totems"
}