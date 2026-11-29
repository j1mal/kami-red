package org.kamiblue.client.mixin.client.client;

import net.minecraft.client.Keyboard;
import org.kamiblue.client.event.FabricEventProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class MixinKeyboard {
    @Inject(method = "onKey", at = @At("HEAD"))
    private void kbOnKey(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        FabricEventProcessor.onKey(key, scanCode, action, modifiers);
    }

    @Inject(method = "onChar", at = @At("HEAD"))
    private void kbOnChar(long window, int codePoint, int modifiers, CallbackInfo ci) {
        FabricEventProcessor.onChar(codePoint);
    }
}
