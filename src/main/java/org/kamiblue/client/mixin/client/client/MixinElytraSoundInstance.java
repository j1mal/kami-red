package org.kamiblue.client.mixin.client.client;

import net.minecraft.client.sound.ElytraSoundInstance;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.movement.ElytraFlight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ElytraSoundInstance.class)
public class MixinElytraSoundInstance {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void kbTick(CallbackInfo ci) {
        if (KamiMod.getReady() && ElytraFlight.INSTANCE.isEnabled() && !ElytraFlight.INSTANCE.getElytraSounds()) {
            ci.cancel();
        }
    }
}
