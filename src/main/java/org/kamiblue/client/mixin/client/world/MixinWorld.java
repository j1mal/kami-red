package org.kamiblue.client.mixin.client.world;

import net.minecraft.world.World;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.misc.AntiWeather;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = World.class, priority = Integer.MAX_VALUE)
public class MixinWorld {
    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void kbGetThunderGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (KamiMod.getReady() && AntiWeather.INSTANCE.isEnabled()) cir.setReturnValue(0.0f);
    }

    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void kbGetRainGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (KamiMod.getReady() && AntiWeather.INSTANCE.isEnabled()) cir.setReturnValue(0.0f);
    }
}
