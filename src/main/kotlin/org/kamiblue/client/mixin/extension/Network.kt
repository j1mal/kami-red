package org.kamiblue.client.mixin.extension

import org.kamiblue.client.util.compat.*

import net.minecraft.network.packet.c2s.play.ChatMessageC2SPacket
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket
import net.minecraft.text.Text

var ChatMessageC2SPacket.packetMessage: String
    get() = this.chatMessage
    set(value) {
        this.chatMessage = value
    }

val CloseHandledScreenC2SPacket.windowID: Int
    get() = this.syncId

var PlayerMoveC2SPacket.packetX: Double
    get() = this.x
    set(value) {
        this.x = value
    }

var PlayerMoveC2SPacket.packetY: Double
    get() = this.y
    set(value) {
        this.y = value
    }

var PlayerMoveC2SPacket.packetZ: Double
    get() = this.z
    set(value) {
        this.z = value
    }

var PlayerMoveC2SPacket.packetYaw: Float
    get() = this.yaw
    set(value) {
        this.yaw = value
    }

var PlayerMoveC2SPacket.packetPitch: Float
    get() = this.pitch
    set(value) {
        this.pitch = value
    }

var PlayerMoveC2SPacket.packetOnGround: Boolean
    get() = this.onGround
    set(value) {
        this.onGround = value
    }

val PlayerMoveC2SPacket.moving: Boolean get() = this.changePosition
val PlayerMoveC2SPacket.rotating: Boolean get() = this.changeLook

var PlayerInteractEntityC2SPacket.id: Int
    get() = this.entityId
    set(value) {
        this.entityId = value
    }

var PlayerInteractEntityC2SPacket.packetAction: PlayerInteractEntityC2SPacket.InteractionType
    get() = this.type
    set(value) {
        this.type = value
    }

var GameMessageS2CPacket.textComponent: Text
    get() = this.message
    set(value) {
        this.message = value
    }

var EntityVelocityUpdateS2CPacket.packetMotionX: Int
    get() = this.velocityX
    set(value) {
        this.velocityX = value
    }

var EntityVelocityUpdateS2CPacket.packetMotionY: Int
    get() = this.velocityY
    set(value) {
        this.velocityY = value
    }

var EntityVelocityUpdateS2CPacket.packetMotionZ: Int
    get() = this.velocityZ
    set(value) {
        this.velocityZ = value
    }

var ExplosionS2CPacket.packetMotionX: Float
    get() = this.playerVelocityX
    set(value) {
        this.playerVelocityX = value
    }

var ExplosionS2CPacket.packetMotionY: Float
    get() = this.playerVelocityY
    set(value) {
        this.playerVelocityY = value
    }

var ExplosionS2CPacket.packetMotionZ: Float
    get() = this.playerVelocityZ
    set(value) {
        this.playerVelocityZ = value
    }

var PlayerPositionLookS2CPacket.rotationYaw: Float
    get() = this.yaw
    set(value) {
        this.yaw = value
    }

var PlayerPositionLookS2CPacket.rotationPitch: Float
    get() = this.pitch
    set(value) {
        this.pitch = value
    }
