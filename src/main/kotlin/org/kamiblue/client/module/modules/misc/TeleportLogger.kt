package org.kamiblue.client.module.modules.misc

import org.kamiblue.client.util.compat.*

import net.minecraft.util.math.BlockPos
import org.kamiblue.client.event.events.TickEvent
import org.kamiblue.client.manager.managers.WaypointManager
import org.kamiblue.client.module.Category
import org.kamiblue.client.module.Module
import org.kamiblue.client.util.EntityUtils.isFakeOrSelf
import org.kamiblue.client.util.text.MessageSendHelper
import org.kamiblue.client.util.threads.safeListener
import org.kamiblue.commons.utils.MathUtils

internal object TeleportLogger : Module(
    name = "TeleportLogger",
    category = Category.MISC,
    description = "Logs when a player teleports somewhere"
) {
    private val saveToWaypoints = setting("Save To Waypoints", true)
    private val remove = setting("Remove In Range", true)
    private val printAdd = setting("Print Add", true)
    private val printRemove = setting("Print Remove", true, { remove.value })
    private val minimumDistance = setting("Minimum Distance", 512, 128..2048, 128)

    private val teleportedPlayers = HashMap<String, BlockPos>()

    init {
        safeListener<TickEvent.ClientTickEvent> {
            for (worldPlayer in world.players) {
                if (worldPlayer.isFakeOrSelf) continue

                /* 8 chunk render distance * 16 */
                if (remove.value && worldPlayer.distanceTo(player) < 128) {
                    if (teleportedPlayers.contains(worldPlayer.entityName)) {
                        val removed = WaypointManager.remove(teleportedPlayers[worldPlayer.entityName]!!)
                        teleportedPlayers.remove(worldPlayer.entityName)

                        if (removed) {
                            if (printRemove.value) MessageSendHelper.sendChatMessage("$chatName Removed ${worldPlayer.entityName}, they are now ${MathUtils.round(worldPlayer.distanceTo(mc.player), 1)} blocks away")
                        } else {
                            if (printRemove.value) MessageSendHelper.sendErrorMessage("$chatName Error removing ${worldPlayer.entityName} from coords, their position wasn't saved anymore")
                        }
                    }
                    continue
                }

                if (worldPlayer.distanceTo(player) < minimumDistance.value || teleportedPlayers.containsKey(worldPlayer.entityName)) {
                    continue
                }

                val coords = logCoordinates(worldPlayer.blockPos, "${worldPlayer.entityName} Teleport Spot")
                teleportedPlayers[worldPlayer.entityName] = coords
                if (printAdd.value) MessageSendHelper.sendChatMessage("$chatName ${worldPlayer.entityName} teleported, ${getSaveText()} ${coords.x}, ${coords.y}, ${coords.z}")
            }
        }
    }

    private fun logCoordinates(coordinate: BlockPos, name: String): BlockPos {
        return if (saveToWaypoints.value) WaypointManager.add(coordinate, name).pos
        else coordinate
    }

    private fun getSaveText(): String {
        return if (saveToWaypoints.value) "saved their coordinates at"
        else "their coordinates are"
    }
}
