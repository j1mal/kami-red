package org.kamiblue.client.mixin.client.entity;

import net.minecraft.entity.passive.PigEntity;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.movement.EntitySpeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PigEntity.class)
public class MixinPigEntity {
    @Inject(method = "canBeControlledByRider", at = @At("HEAD"), cancellable = true)
    private void kbCanBeControlled(CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && EntitySpeed.INSTANCE.isEnabled()) cir.setReturnValue(true);
    }
}
