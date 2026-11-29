package org.kamiblue.client.mixin.client.render;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.Nametags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer<T extends Entity> {
    // Hide vanilla name tags when our Nametags draws them
    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void kbRenderLabel(T entity, Text text, MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (KamiMod.getReady() && Nametags.INSTANCE.isEnabled() && Nametags.INSTANCE.checkEntityType(entity)) ci.cancel();
    }
}
