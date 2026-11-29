package org.kamiblue.client.mixin.client.client;

import net.minecraft.client.option.KeyBinding;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.player.AutoEat;
import org.kamiblue.client.util.Wrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyBinding.class)
public class MixinKeyBinding {
    // Fixes AutoEat getting cancelled in GUIs
    @SuppressWarnings("ConstantConditions")
    @Inject(method = "isPressed", at = @At("HEAD"), cancellable = true)
    private void kbIsPressed(CallbackInfoReturnable<Boolean> cir) {
        if (KamiMod.getReady() && AutoEat.INSTANCE.isActive() && ((Object) this) == Wrapper.getMinecraft().options.keyUse) {
            cir.setReturnValue(true);
        }
    }
}
