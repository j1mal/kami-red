package org.kamiblue.client.mixin.client.entity;

import net.minecraft.entity.passive.LlamaEntity;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.movement.EntitySpeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LlamaEntity.class)
public class MixinLlamaEntity {
    @Inject(method = "canBeControlledByRider", at = @At("RETURN"), cancellable = true)
    private void kbCanBeControlled(CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && EntitySpeed.INSTANCE.isEnabled()) cir.setReturnValue(true);
    }
}
