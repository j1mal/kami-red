package org.kamiblue.client.mixin.client.render;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import org.kamiblue.client.KamiMod;
import org.kamiblue.client.module.modules.render.NoRender;
import org.kamiblue.client.module.modules.render.Xray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public class MixinBlockEntityRenderDispatcher {
    @Inject(method = "render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V", at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity> void kbRender(E blockEntity, float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers, CallbackInfo ci) {
        if (!KamiMod.getReady()) return;
        if (NoRender.INSTANCE.isEnabled() && (NoRender.INSTANCE.tryReplaceEnchantingTable(blockEntity) || NoRender.INSTANCE.getEntityList().contains(blockEntity.getClass()))) {
            ci.cancel();
        } else if (Xray.shouldReplace(blockEntity.getCachedState())) {
            ci.cancel();
        }
    }
}
