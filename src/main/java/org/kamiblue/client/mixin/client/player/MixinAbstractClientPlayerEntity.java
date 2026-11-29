package org.kamiblue.client.mixin.client.player;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.client.Capes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public abstract class MixinAbstractClientPlayerEntity {
    private Identifier kbCape() {
        if (!KamiMod.getReady()) return null;
        return Capes.getCapeTexture((AbstractClientPlayerEntity) (Object) this);
    }

    @Inject(method = "canRenderCapeTexture", at = @At("HEAD"), cancellable = true)
    private void kbCanRenderCape(CallbackInfoReturnable<Boolean> cir) {
        if (kbCape() != null) cir.setReturnValue(true);
    }

    @Inject(method = "getCapeTexture", at = @At("HEAD"), cancellable = true)
    private void kbGetCapeTexture(CallbackInfoReturnable<Identifier> cir) {
        Identifier cape = kbCape();
        if (cape != null) cir.setReturnValue(cape);
    }

    @Inject(method = "canRenderElytraTexture", at = @At("HEAD"), cancellable = true)
    private void kbCanRenderElytra(CallbackInfoReturnable<Boolean> cir) {
        if (kbCape() != null) cir.setReturnValue(true);
    }

    @Inject(method = "getElytraTexture", at = @At("HEAD"), cancellable = true)
    private void kbGetElytraTexture(CallbackInfoReturnable<Identifier> cir) {
        Identifier cape = kbCape();
        if (cape != null) cir.setReturnValue(cape);
    }
}
