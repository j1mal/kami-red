package org.kamiblue.client.mixin.client.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.tag.Tag;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.movement.NoSlowDown;
import org.kamiblue.client.module.modules.movement.Velocity;
import org.kamiblue.client.module.modules.player.Freecam;
import org.kamiblue.client.module.modules.player.ViewLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, priority = Integer.MAX_VALUE)
public abstract class MixinEntity {
    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void kbPushAwayFrom(Entity other, CallbackInfo ci) {
        if (KamiMod.getReady()) Velocity.handleApplyEntityCollision((Entity) (Object) this, other, ci);
    }

    // Makes the camera guy instead of the original player turn around when we move the mouse
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void kbChangeLookDirection(double yaw, double pitch, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        Entity casted = (Entity) (Object) this;
        if (Freecam.handleTurn(casted, (float) yaw, (float) pitch, ci)) return;
        ViewLock.handleTurn(casted, (float) yaw, (float) pitch, ci);
    }

    // ESP shader mode outline color
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void kbGetTeamColorValue(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> cir) {
        if (!KamiMod.getReady()) return;
        Integer color = org.kamiblue.client.module.modules.render.ESP.getOutlineColor((Entity) (Object) this);
        if (color != null) cir.setReturnValue(color);
    }

    // Liquid push (1.12: BlockLiquid.modifyAcceleration)
    @Redirect(method = "updateMovementInFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/fluid/FluidState;getVelocity(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d kbFluidVelocity(FluidState state, BlockView world, BlockPos pos) {
        if (KamiMod.getReady() && Velocity.getCancelLiquidVelocity()) return Vec3d.ZERO;
        return state.getVelocity(world, pos);
    }

    // Soul sand / honey slowdown (1.12: BlockSoulSand.onEntityCollision)
    @Redirect(method = "getVelocityMultiplier", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getVelocityMultiplier()F"))
    private float kbVelocityMultiplier(Block block) {
        if (KamiMod.getReady() && NoSlowDown.INSTANCE.isEnabled() && NoSlowDown.INSTANCE.getSoulSand()) return 1.0f;
        return block.getVelocityMultiplier();
    }
}
