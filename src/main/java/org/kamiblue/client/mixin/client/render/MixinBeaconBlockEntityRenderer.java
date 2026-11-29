package org.kamiblue.client.mixin.client.render;

import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BeaconBlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.NoRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconBlockEntityRenderer.class)
public class MixinBeaconBlockEntityRenderer {
    @Inject(method = "render(Lnet/minecraft/block/entity/BeaconBlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;II)V", at = @At("HEAD"), cancellable = true)
    private void kbRender(BeaconBlockEntity beacon, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay, CallbackInfo ci) {
        if (KamiMod.getReady() && NoRender.INSTANCE.isEnabled() && NoRender.INSTANCE.getBeacon().getValue()) ci.cancel();
    }
}
