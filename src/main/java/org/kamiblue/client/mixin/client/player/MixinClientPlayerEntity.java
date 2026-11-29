package org.kamiblue.client.mixin.client.player;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.MovementType;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.event.FabricEventProcessor;
import org.kamiblue.client.event.KamiEventBus;
import org.kamiblue.client.event.events.InputUpdateEvent;
import org.kamiblue.client.event.events.OnUpdateWalkingPlayerEvent;
import org.kamiblue.client.event.events.PlayerMoveEvent;
import org.kamiblue.client.manager.managers.MessageManager;
import org.kamiblue.client.manager.managers.PlayerPacketManager;
import org.kamiblue.client.module.modules.chat.PortalChat;
import org.kamiblue.client.module.modules.movement.Sprint;
import org.kamiblue.client.module.modules.player.Freecam;
import org.kamiblue.client.util.math.Vec2f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class MixinClientPlayerEntity extends AbstractClientPlayerEntity {
    @Shadow @Final public ClientPlayNetworkHandler networkHandler;
    @Shadow @Final protected MinecraftClient client;
    @Shadow public Input input;
    @Shadow private double lastX;
    @Shadow private double lastBaseY;
    @Shadow private double lastZ;
    @Shadow private float lastYaw;
    @Shadow private float lastPitch;
    @Shadow private int ticksSinceLastPositionPacketSent;
    @Shadow private boolean lastSprinting;
    @Shadow private boolean lastSneaking;
    @Shadow private boolean lastOnGround;
    @Shadow private boolean autoJumpEnabled;

    @Shadow protected abstract boolean isCamera();
    @Shadow protected abstract void autoJump(float dx, float dz);

    public MixinClientPlayerEntity(ClientWorld world, GameProfile profile) {
        super(world, profile);
    }

    // PortalChat: don't close screens while in a nether portal
    @Redirect(method = "updateNausea", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;closeHandledScreen()V"))
    private void kbCloseHandledScreen(ClientPlayerEntity player) {
        if (PortalChat.INSTANCE.isDisabled()) player.closeHandledScreen();
    }

    @Redirect(method = "updateNausea", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MinecraftClient;openScreen(Lnet/minecraft/client/gui/screen/Screen;)V"))
    private void kbOpenScreen(MinecraftClient minecraft, Screen screen) {
        if (PortalChat.INSTANCE.isDisabled()) minecraft.openScreen(screen);
    }

    @Inject(method = "tickMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/Input;tick(Z)V", shift = At.Shift.AFTER))
    private void kbInputUpdate(CallbackInfo ci) {
        if (KamiMod.getReady()) KamiEventBus.INSTANCE.post(new InputUpdateEvent(this.input));
    }

    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void kbMoveHead(MovementType type, Vec3d movement, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;

        PlayerMoveEvent event = new PlayerMoveEvent(player);
        KamiEventBus.INSTANCE.post(event);

        if (event.isModified()) {
            double prevX = this.getX();
            double prevZ = this.getZ();

            super.move(type, new Vec3d(event.getX(), event.getY(), event.getZ()));
            this.autoJump((float) (this.getX() - prevX), (float) (this.getZ() - prevZ));

            ci.cancel();
        }
    }

    @ModifyArg(method = "setSprinting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;setSprinting(Z)V"), index = 0)
    private boolean kbModifySprinting(boolean sprinting) {
        if (KamiMod.getReady() && Sprint.INSTANCE.isEnabled() && Sprint.shouldSprint()) {
            return true;
        } else {
            return sprinting;
        }
    }

    // Keep updating movement and sending packets while the camera is detached
    @Inject(method = "isCamera", at = @At("RETURN"), cancellable = true)
    private void kbIsCamera(CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && Freecam.INSTANCE.isEnabled() && Freecam.INSTANCE.getCameraGuy() != null) {
            cir.setReturnValue(client.getCameraEntity() == Freecam.INSTANCE.getCameraGuy());
        }
    }

    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void kbSendChatMessage(String message, CallbackInfo ci) {
        if (FabricEventProcessor.onChatSent(message)) {
            ci.cancel();
            return;
        }
        MessageManager.INSTANCE.setLastPlayerMessage(message);
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;sendMovementPackets()V", shift = At.Shift.AFTER))
    private void kbAfterSendMovementPackets(CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        Vec3d serverSidePos = PlayerPacketManager.INSTANCE.getServerSidePosition();
        Vec2f serverSideRotation = PlayerPacketManager.INSTANCE.getPrevServerSideRotation();

        this.lastX = serverSidePos.x;
        this.lastBaseY = serverSidePos.y;
        this.lastZ = serverSidePos.z;

        this.lastYaw = serverSideRotation.getX();
        this.lastPitch = serverSideRotation.getY();
    }

    @Inject(method = "sendMovementPackets", at = @At("HEAD"), cancellable = true)
    private void kbSendMovementPacketsHead(CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        // Setup flags
        Vec3d position = new Vec3d(this.getX(), this.getBoundingBox().minY, this.getZ());
        Vec2f rotation = new Vec2f(this.yaw, this.pitch);
        boolean moving = kbIsMoving(position);
        boolean rotating = kbIsRotating(rotation);

        OnUpdateWalkingPlayerEvent event = new OnUpdateWalkingPlayerEvent(moving, rotating, position, rotation);
        KamiEventBus.INSTANCE.post(event);

        event = event.nextPhase();
        KamiEventBus.INSTANCE.post(event);

        if (event.getCancelled()) {
            ci.cancel();

            if (!event.getCancelAll()) {
                // Copy flags from event
                moving = event.isMoving();
                rotating = event.isRotating();
                position = event.getPosition();
                rotation = event.getRotation();

                kbSendSprintPacket();
                kbSendSneakPacket();
                kbSendPlayerPacket(moving, rotating, position, rotation);

                this.lastOnGround = this.onGround;
            }

            ++this.ticksSinceLastPositionPacketSent;
            this.autoJumpEnabled = this.client.options.autoJump;
        }

        event = event.nextPhase();
        KamiEventBus.INSTANCE.post(event);
    }

    private void kbSendSprintPacket() {
        boolean sprinting = this.isSprinting();

        if (sprinting != this.lastSprinting) {
            ClientCommandC2SPacket.Mode mode = sprinting ? ClientCommandC2SPacket.Mode.START_SPRINTING : ClientCommandC2SPacket.Mode.STOP_SPRINTING;
            this.networkHandler.sendPacket(new ClientCommandC2SPacket(this, mode));
            this.lastSprinting = sprinting;
        }
    }

    private void kbSendSneakPacket() {
        boolean sneaking = this.isSneaking();

        if (sneaking != this.lastSneaking) {
            ClientCommandC2SPacket.Mode mode = sneaking ? ClientCommandC2SPacket.Mode.PRESS_SHIFT_KEY : ClientCommandC2SPacket.Mode.RELEASE_SHIFT_KEY;
            this.networkHandler.sendPacket(new ClientCommandC2SPacket(this, mode));
            this.lastSneaking = sneaking;
        }
    }

    private void kbSendPlayerPacket(boolean moving, boolean rotating, Vec3d position, Vec2f rotation) {
        if (!this.isCamera()) return;

        if (this.hasVehicle()) {
            Vec3d velocity = this.getVelocity();
            this.networkHandler.sendPacket(new PlayerMoveC2SPacket.Both(velocity.x, -999.0D, velocity.z, rotation.getX(), rotation.getY(), this.onGround));
            moving = false;
        } else if (moving && rotating) {
            this.networkHandler.sendPacket(new PlayerMoveC2SPacket.Both(position.x, position.y, position.z, rotation.getX(), rotation.getY(), this.onGround));
        } else if (moving) {
            this.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionOnly(position.x, position.y, position.z, this.onGround));
        } else if (rotating) {
            this.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookOnly(rotation.getX(), rotation.getY(), this.onGround));
        } else if (this.lastOnGround != this.onGround) {
            this.networkHandler.sendPacket(new PlayerMoveC2SPacket(this.onGround));
        }

        if (moving) {
            this.ticksSinceLastPositionPacketSent = 0;
        }
    }

    private boolean kbIsMoving(Vec3d position) {
        double xDiff = position.x - this.lastX;
        double yDiff = position.y - this.lastBaseY;
        double zDiff = position.z - this.lastZ;

        return this.ticksSinceLastPositionPacketSent >= 20 || xDiff * xDiff + yDiff * yDiff + zDiff * zDiff > 9.0E-4D;
    }

    private boolean kbIsRotating(Vec2f rotation) {
        double yawDiff = rotation.getX() - this.lastYaw;
        double pitchDiff = rotation.getY() - this.lastPitch;

        return yawDiff != 0.0D || pitchDiff != 0.0D;
    }
}
