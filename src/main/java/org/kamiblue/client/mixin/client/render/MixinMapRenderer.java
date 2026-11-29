package org.kamiblue.client.mixin.client.render;

import net.minecraft.client.render.MapRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.map.MapState;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.NoRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MapRenderer.class)
public class MixinMapRenderer {
    @Inject(method = "draw", at = @At("HEAD"), cancellable = true)
    private void kbDraw(MatrixStack matrices, VertexConsumerProvider consumers, MapState state, boolean hidePlayerIcons, int light, CallbackInfo ci) {
        if (KamiMod.getReady() && NoRender.INSTANCE.isEnabled() && NoRender.INSTANCE.getMap().getValue()) ci.cancel();
    }
}
