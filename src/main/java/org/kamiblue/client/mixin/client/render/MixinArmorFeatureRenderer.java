package org.kamiblue.client.mixin.client.render;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.ArmorHide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public abstract class MixinArmorFeatureRenderer<T extends LivingEntity, M extends BipedEntityModel<T>, A extends BipedEntityModel<T>> {
    @Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
    private void kbRenderArmor(MatrixStack matrices, VertexConsumerProvider consumers, T entity, EquipmentSlot slot, int light, A model, CallbackInfo ci) {
        if (KamiMod.getReady() && ArmorHide.INSTANCE.isEnabled() && ArmorHide.shouldHide(slot, entity)) ci.cancel();
    }
}
