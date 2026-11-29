package org.kamiblue.client.mixin.client.player;

import net.minecraft.entity.player.PlayerEntity;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.movement.SafeWalk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class MixinPlayerEntitySafeWalk {
    // 1.12 temporarily set sneaking in Entity.move, 1.16 asks PlayerEntity.clipAtLedge
    @Inject(method = "clipAtLedge", at = @At("HEAD"), cancellable = true)
    private void kbClipAtLedge(CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && SafeWalk.shouldSafewalk(((PlayerEntity) (Object) this).getEntityId())) cir.setReturnValue(true);
    }
}
